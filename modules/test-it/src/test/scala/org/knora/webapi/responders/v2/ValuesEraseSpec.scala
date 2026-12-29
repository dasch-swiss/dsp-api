/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.*
import zio.json.ast.*
import zio.test.*

import java.time.Instant
import java.util.UUID
import scala.annotation.unused
import scala.collection.SortedSet

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateResourceRequestV2
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateResourceV2
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateValueInNewResourceV2
import org.knora.webapi.messages.v2.responder.resourcemessages.DeleteOrEraseResourceRequestV2
import org.knora.webapi.messages.v2.responder.valuemessages.*
import org.knora.webapi.responders.v2.TestHelper.ResourceWithValues
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.common.ApiComplexV2JsonLdRequestParser
import org.knora.webapi.slice.common.KnoraIris.OntologyIri
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.iri.PropertyIri as DefinitionPropertyIri
import org.knora.webapi.slice.resources.repo.service.ActiveValue
import org.knora.webapi.slice.resources.repo.service.DeletedValue
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.slice.resources.repo.service.ResourcesRepo
import org.knora.webapi.slice.resources.repo.service.ValueModel
import org.knora.webapi.slice.resources.repo.service.ValueRepo
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

@RunWith(classOf[DspZTestJUnitRunner])
class ValuesEraseSpec extends E2EZSpec {
  import TestHelper.DiffLib._

  override val e2eSpec: Spec[env, Any] = suite("ValuesEraseSpec")(
    test("erase an IntValue") {
      for {
        res1               <- TestHelper.createResource
        val0               <- TestHelper.createIntegerValue(res1)
        val1               <- TestHelper.updateIntegerValue(val0, res1, 666)
        activeValueVersion <- TestHelper.updateIntegerValue(val1, res1, 123)
        allValueIris       <- TestHelper.findAllPrevious(activeValueVersion.iri).map(activeValueVersion.iri +: _)
        _                  <- ZIO.fail(IllegalStateException("Not all expected values found")).when(allValueIris.size != 3)
        _                  <- TestHelper.eraseIntegerValue(activeValueVersion, res1)
        allValues          <- ZIO.foreach(allValueIris)(TestHelper.findValue).map(_.flatten)
      } yield assertTrue(allValues.isEmpty)
    },
    test("erase an IntValue's history") {
      for {
        res1               <- TestHelper.createResource
        val0               <- TestHelper.createIntegerValue(res1)
        val1               <- TestHelper.updateIntegerValue(val0, res1, 666)
        activeValueVersion <- TestHelper.updateIntegerValue(val1, res1, 123)
        previousValueIris  <- TestHelper.findAllPrevious(activeValueVersion.iri)
        _                  <- ZIO.fail(IllegalStateException("Not all expected values found")).when(previousValueIris.size != 2)
        _                  <- TestHelper.eraseIntegerValueHistory(activeValueVersion, res1)
        previousValues     <- ZIO.foreach(previousValueIris)(TestHelper.findValue).map(_.flatten)
        currentValue       <- TestHelper.findValue(activeValueVersion.iri)
      } yield assertTrue(previousValues.isEmpty, currentValue.isDefined)
    },
    test("erase an IntValue's history when minCardinality = 1") {
      def runTest(onlyHistory: Boolean) =
        for {
          ontologyIri          <- ZIO.serviceWith[TestHelper](_.ontologyIri)
          hasRequiredIntegerIri = ontologyIri.makeProperty("hasRequiredInteger").toComplexSchema
          integerValue          = IntegerValueContentV2(765)
          resourceWVals        <-
            TestHelper.createResourceWithClass(
              "ThingWithRequiredInt",
              Map(hasRequiredIntegerIri -> Seq(CreateValueInNewResourceV2(integerValue))),
            )
          requiredIntIri =
            DefinitionPropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasRequiredInteger")
          val1    = resourceWVals.values(requiredIntIri).head
          res1    = resourceWVals.resource
          val2   <- TestHelper.updateIntegerValue(val1, res1, 567, Some("hasRequiredInteger"))
          result <-
            (if (onlyHistory)
               TestHelper.eraseIntegerValueHistory(val2, res1, Some("hasRequiredInteger"))
             else
               TestHelper.eraseIntegerValue(val2, res1, Some("hasRequiredInteger"))).exit
        } yield result

      for {
        first  <- runTest(true)
        second <- runTest(false)
      } yield assertTrue(first.isSuccess && second.isFailure)
    },
    test("erase a LinkValue") {
      for {
        res1 <- TestHelper.createResource
        res2 <- TestHelper.createResource
        res3 <- TestHelper.createResource

        _ <- TestHelper.createLinkValue(res2, res3, Some("res2 to res3"))

        stInit <- ZIO.serviceWithZIO[TestHelper](_.getProjectActiveTriples())
        val1   <- TestHelper.createLinkValue(res1, res2, Some("first"))
        val2   <- TestHelper.updateLinkValue(val1, res1, res3, "updated value")

        _     <- TestHelper.eraseLinkValue(val2, res1)
        stEnd <- ZIO.serviceWithZIO[TestHelper](_.getProjectActiveTriples())

        diff =
          diffList(stInit, stEnd).map(
            _.replaceAll(""",http://rdfh.ch/0001/([^/]+)/values/([^/]+)\)""", ",http://rdfh.ch/0001/.../values/...)"),
          )

        // This triple connects the value that overrided val1, which is marked deleted, so excluded from getProjectActiveTriples.
        diffMatches =
          diff == Set(
            s"+ (${res1.iri},http://www.knora.org/ontology/0001/anything#hasOtherThingValue,http://rdfh.ch/0001/.../values/...)",
          )
      } yield assertTrue(diffMatches).label(diff.mkString("\n"))
    },
    test("erasing the history of a LinkValue keeps the link") {
      for {
        res1         <- TestHelper.createResource
        res2         <- TestHelper.createResource
        val1         <- TestHelper.createLinkValue(res1, res2, Some("first"))
        val2         <- TestHelper.updateLinkValue(val1, res1, res2, "second")
        val3         <- TestHelper.updateLinkValue(val2, res1, res2, "third")
        _            <- TestHelper.eraseLinkValueHistory(val3, res1)
        previous     <- ZIO.foreach(List(val1, val2))(v => TestHelper.findValue(v.iri)).map(_.flatten)
        current      <- TestHelper.findValue(val3.iri)
        linksToRes2  <- TestHelper.countDirectLinks(res1, res2)
        reachableOld <- TestHelper.findAllPrevious(val3.iri)
      } yield assertTrue(previous.isEmpty, reachableOld.isEmpty, current.isDefined, linksToRes2 == 1)
    },
    test("erasing a deleted LinkValue keeps the link that was created again") {
      for {
        res1        <- TestHelper.createResource
        res2        <- TestHelper.createResource
        val1        <- TestHelper.createLinkValue(res1, res2, Some("first"))
        _           <- TestHelper.deleteLinkValue(val1, res1)
        deleted     <- TestHelper.findDeletedLinkValue(res1)
        recreated   <- TestHelper.createLinkValue(res1, res2, Some("again"))
        _           <- TestHelper.eraseLinkValue(deleted, res1)
        old         <- ZIO.foreach(List(val1.iri, deleted.iri))(TestHelper.findValue).map(_.flatten)
        current     <- TestHelper.findValue(recreated.iri)
        linksToRes2 <- TestHelper.countDirectLinks(res1, res2)
      } yield assertTrue(old.isEmpty, current.isDefined, linksToRes2 == 1)
    },
    test("erasing the current LinkValue removes the link, although a deleted one describes the same link") {
      for {
        res1        <- TestHelper.createResource
        res2        <- TestHelper.createResource
        val1        <- TestHelper.createLinkValue(res1, res2, Some("first"))
        _           <- TestHelper.deleteLinkValue(val1, res1)
        deleted     <- TestHelper.findDeletedLinkValue(res1)
        recreated   <- TestHelper.createLinkValue(res1, res2, Some("again"))
        edited      <- TestHelper.updateLinkValue(recreated, res1, res2, "edited")
        _           <- TestHelper.eraseLinkValue(edited, res1)
        erased      <- ZIO.foreach(List(recreated, edited))(v => TestHelper.findValue(v.iri)).map(_.flatten)
        kept        <- TestHelper.findValue(deleted.iri)
        linksToRes2 <- TestHelper.countDirectLinks(res1, res2)
      } yield assertTrue(erased.isEmpty, kept.isDefined, linksToRes2 == 0)
    },
    test("erasing a LinkValue that names another property removes the link") {
      for {
        res1        <- TestHelper.createResource
        res2        <- TestHelper.createResource
        link        <- TestHelper.createLinkValue(res1, res2)
        _           <- TestHelper.describeWithOtherProperty(link.iri)
        _           <- TestHelper.eraseLinkValue(link, res1)
        erased      <- TestHelper.findValue(link.iri)
        linksToRes2 <- TestHelper.countDirectLinks(res1, res2)
      } yield assertTrue(erased.isEmpty, linksToRes2 == 0)
    },
    test("erasing a deleted LinkValue keeps the link of a current one that names another property") {
      for {
        res1        <- TestHelper.createResource
        res2        <- TestHelper.createResource
        first       <- TestHelper.createLinkValue(res1, res2)
        _           <- TestHelper.deleteLinkValue(first, res1)
        deleted     <- TestHelper.findDeletedLinkValue(res1)
        current     <- TestHelper.createLinkValue(res1, res2)
        _           <- TestHelper.describeWithOtherProperty(current.iri)
        _           <- TestHelper.eraseLinkValue(deleted, res1)
        linksToRes2 <- TestHelper.countDirectLinks(res1, res2)
      } yield assertTrue(linksToRes2 == 1)
    },
    test("erase a TextValue with standoff without links") {
      def createAndErase(withUpdate: Boolean) =
        for {
          res1 <- TestHelper.createResource
          res2 <- TestHelper.createResource

          textValueAsXml1 =
            s"""<?xml version="1.0" encoding="UTF-8"?><text documentType="html">This has <p>text</p></text>"""
          textValueAsXml2 =
            s"""<?xml version="1.0" encoding="UTF-8"?><text documentType="html">This has more <p>text</p></text>"""

          // these shouldn't be deleted
          _ <- TestHelper.createTextValueWithStandoff(res2, textValueAsXml1).flatMap {
                 TestHelper.updateTextValueWithStandoff(_, res2, textValueAsXml2)
               }

          stInit <- ZIO.serviceWithZIO[TestHelper](_.getProjectTriples())

          val1 <- TestHelper.createTextValueWithStandoff(res1, textValueAsXml1)
          val2 <- if (withUpdate)
                    TestHelper.updateTextValueWithStandoff(val1, res1, textValueAsXml2)
                  else
                    ZIO.succeed(val1)

          _ <- TestHelper.eraseTextValue(val2, res1)

          stEnd <- ZIO.serviceWithZIO[TestHelper](_.getProjectTriples())

          initIsEnd = stInit == stEnd
        } yield assertTrue(initIsEnd).label(diffList(stEnd, stInit).mkString("\n"))

      createAndErase(false) && createAndErase(true)
    },
    test("erase a TextValue with standoff with links should not be supported") {
      def textValueAsXml(link: Option[ResourceIri], suffix: String) = {
        val linkXml = link.map(l => s"""<a class="salsah-link" href="$l">resource</a>""").getOrElse("")
        s"""<?xml version="1.0" encoding="UTF-8"?>
            <text documentType="html">Link: $linkXml, $suffix</text>"""
      }

      for {
        res1 <- TestHelper.createResource
        res2 <- TestHelper.createResource

        val1        <- TestHelper.createTextValueWithStandoff(res1, textValueAsXml(Some(res2.iri), "123"))
        val2        <- TestHelper.updateTextValueWithStandoff(val1, res1, textValueAsXml(None, "456"))
        eraseResult <- TestHelper.eraseTextValue(val2, res1).either
      } yield assertTrue(
        eraseResult.left.toOption.map(_.getMessage) == Some("Erasing standoff text values with links is not supported"),
      )
    },
    test("editing the comment of a LinkValue keeps its position") {
      for {
        res1   <- TestHelper.createResource
        res2   <- TestHelper.createResource
        res3   <- TestHelper.createResource
        _      <- TestHelper.createLinkValue(res1, res2)
        second <- TestHelper.createLinkValue(res1, res3)
        edited <- TestHelper.updateLinkValue(second, res1, res3, "edited")
        before <- TestHelper.objectsOf(second.iri, "valueHasOrder")
        after  <- TestHelper.objectsOf(edited.iri, "valueHasOrder")
      } yield assertTrue(before == Set("1"), after == Set("1"))
    },
    test("editing the comment of a LinkValue takes a custom creation date") {
      val customDate = Instant.parse("2100-01-01T00:00:00Z")
      for {
        res1   <- TestHelper.createResource
        res2   <- TestHelper.createResource
        link   <- TestHelper.createLinkValue(res1, res2)
        edited <- TestHelper.updateLinkValue(link, res1, res2, "edited", Some(customDate))
        stored <- TestHelper.objectsOf(edited.iri, "valueCreationDate")
      } yield assertTrue(stored.map(Instant.parse) == Set(customDate))
    },
    test("erasing a soft-deleted value") {
      for {
        res1 <- TestHelper.createResource
        val0 <- TestHelper.createIntegerValue(res1)
        val1 <- TestHelper.deleteIntegerValue(val0, res1)
        _    <- TestHelper.eraseIntegerValue(val1, res1)
      } yield assertCompletes
    },
    test("erase a value from a deleted resource") {
      for {
        res1 <- TestHelper.createResource
        val0 <- TestHelper.createIntegerValue(res1)
        // Get fresh resource data after the value was created to have the current lastModificationDate
        updatedResource <- TestHelper.findActiveResource(res1.iri)
        _               <- TestHelper.deleteResource(updatedResource)
        _               <- TestHelper.eraseIntegerValue(val0, updatedResource)
      } yield assertCompletes
    },
  ).provideSomeAuto(TestHelper.layer, ValueRepo.layer)
}

extension (resource: ActiveResource) {
  def submittedClassIri: ResourceClassIri =
    ResourceClassIri.unsafeFrom(TestStringFormatter.instance.toSmartIri(resource.resourceClassIri.value))
  def submittedProperty(name: String): PropertyIri =
    OntologyIri
      .unsafeFrom(TestStringFormatter.instance.toSmartIri(resource.resourceClassIri.ontologyIri.value))
      .makeProperty(name)
}

final case class TestHelper(
  knoraProjectService: KnoraProjectService,
  projectService: ProjectService,
  resourceRepo: ResourcesRepo,
  resourcesResponderV2: ResourcesResponderV2,
  valueRepo: ValueRepo,
  valuesResponder: ValuesResponderV2,
  triplestoreService: TriplestoreService,
  requestParser: ApiComplexV2JsonLdRequestParser,
)(implicit
  val sf: StringFormatter,
) {
  import org.knora.webapi.messages.IriConversions.ConvertibleIri

  def toSmartIri(iri: String): SmartIri = iri.toSmartIri

  def getProjectTriples(
    selectForGraph: String => String = graph => s"""
      SELECT * WHERE {
        GRAPH <$graph> {
          ?s ?p ?o .
          FILTER(?p != knora-base:lastModificationDate) .
        }
      }
      """,
  ): Task[SortedSet[TestHelper.Triple]] = for {
    prj  <- projectService.findByShortcode(shortcode).someOrFail(IllegalStateException("Project not found"))
    query = s"""
      PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
      PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
      PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>

      ${selectForGraph(ProjectService.projectDataNamedGraphV2(prj).value)}
    """
    // _ <- Console.printLine(s"query = $query")
    r <- triplestoreService.query(Select(query))
  } yield SortedSet.from(r.results.bindings.map(x => (x.rowMap("s"), x.rowMap("p"), x.rowMap("o"))).toSet)

  def getProjectActiveTriples() = getProjectTriples(graph => s"""
    SELECT DISTINCT ?s ?p ?o
    WHERE {
      ?rc rdf:type ?c .
      ?c rdfs:subClassOf knora-base:Resource .
      ?vt rdfs:subClassOf *knora-base:Value .
      {
        GRAPH <$graph> {
          ?r rdf:type ?c .
          ?r ?svp ?v.
          BIND(?r as ?s).
          BIND(?svp as ?p).
          BIND(?v as ?o).
        }
      } UNION {
        GRAPH <$graph> {
          ?r rdf:type ?c .
          ?r ?svp ?v.
          ?v a ?vt .
          ?v ?vp ?vo .
          ?v knora-base:isDeleted false .
          BIND(?v as ?s).
          BIND(?vp as ?p).
          BIND(?vo as ?o).
        }
      }
      FILTER(?p != knora-base:lastModificationDate) .
    }
    """)

  def printAll: Task[Unit] = getProjectTriples().map(_.size).flatMap(Console.printLine(_))

  def findValue(valueIri: ValueIri): Task[Option[ValueModel]] = valueRepo.findById(valueIri)

  def createLinkValue(
    left: ActiveResource,
    right: ActiveResource,
    comment: Option[String] = None,
  ): ZIO[Any, Throwable, ActiveValue] =
    val propertyIri = left.submittedProperty("hasOtherThingValue")
    for {
      uuid     <- Random.nextUUID
      createVal = CreateValueV2(
                    left.iri,
                    left.submittedClassIri.toComplexSchema,
                    propertyIri.toComplexSchema,
                    LinkValueContentV2(right.iri, comment = comment),
                  )
      value <- valuesResponder.createValueV2(createVal, rootUser, uuid)
      value <- valueRepo
                 .findActiveById(value.valueIri)
                 .someOrFail(IllegalStateException("Value not found"))
    } yield value

  def updateLinkValue(
    value: ActiveValue,
    resource: ActiveResource,
    linkedResource: ActiveResource,
    newComment: String,
    creationDate: Option[Instant] = None,
  ): ZIO[Any, Throwable, ActiveValue] =
    val hasOtherThingValue = resource.submittedProperty("hasOtherThingValue")
    val update             = UpdateValueContentV2(
      resource.iri,
      resource.submittedClassIri.toComplexSchema,
      hasOtherThingValue.toComplexSchema,
      value.iri,
      LinkValueContentV2(linkedResource.iri, comment = Some(newComment)),
      valueCreationDate = creationDate,
    )
    for {
      response <- valuesResponder.updateValueV2(update, rootUser, UUID.randomUUID())
      updated  <- valueRepo
                   .findActiveById(response.valueIri)
                   .someOrFail(IllegalStateException("Value not found"))
    } yield updated

  def createIntegerValue(resource: ActiveResource): Task[ActiveValue] =
    val hasInteger = resource.submittedProperty("hasInteger")
    for {
      uuid     <- Random.nextUUID
      createVal = CreateValueV2(
                    resource.iri,
                    resource.submittedClassIri.toComplexSchema,
                    hasInteger.toComplexSchema,
                    IntegerValueContentV2(1, None),
                  )
      value <- valuesResponder.createValueV2(createVal, rootUser, uuid)
      value <- valueRepo
                 .findActiveById(value.valueIri)
                 .someOrFail(IllegalStateException("Value not found"))
    } yield value

  def createRequiredIntegerValue(resource: ActiveResource): Task[ActiveValue] =
    val hasInteger = resource.submittedProperty("hasRequiredInteger")
    for {
      uuid     <- Random.nextUUID
      createVal = CreateValueV2(
                    resource.iri,
                    resource.submittedClassIri.toComplexSchema,
                    hasInteger.toComplexSchema,
                    IntegerValueContentV2(1, None),
                  )
      value <- valuesResponder.createValueV2(createVal, rootUser, uuid)
      value <- valueRepo
                 .findActiveById(value.valueIri)
                 .someOrFail(IllegalStateException("Value not found"))
    } yield value

  def updateIntegerValue(
    value: ActiveValue,
    resource: ActiveResource,
    newValue: Int,
    propName: Option[String] = None,
  ): ZIO[Any, Throwable, ActiveValue] =
    val hasInteger = resource.submittedProperty(propName.getOrElse("hasInteger"))
    val update     = UpdateValueContentV2(
      resource.iri,
      resource.submittedClassIri.toComplexSchema,
      hasInteger.toComplexSchema,
      value.iri,
      IntegerValueContentV2(newValue, None),
    )
    for {
      response <- valuesResponder.updateValueV2(update, rootUser, UUID.randomUUID())
      updated  <- valueRepo
                   .findActiveById(response.valueIri)
                   .someOrFail(IllegalStateException("Value not found"))
    } yield updated

  def deleteIntegerValue(value: ActiveValue, resource: ActiveResource): ZIO[Any, Throwable, ValueModel] =
    val delete = DeleteValueV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty("hasInteger"),
      value.iri,
      value.valueClass.value.toSmartIri,
      None,
      None,
      UUID.randomUUID(),
    )
    for {
      _       <- valuesResponder.deleteValueV2(delete, rootUser)
      deleted <- valueRepo.findById(value.iri).someOrFail(IllegalStateException("Deleted value not found"))
    } yield deleted

  def eraseIntegerValue(
    value: ValueModel,
    resource: ActiveResource,
    propName: Option[String] = None,
  ): ZIO[Any, Throwable, Unit] =
    val erase = EraseValueV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty(propName.getOrElse("hasInteger")),
      value.iri,
      value.valueClass.value.toSmartIri,
      UUID.randomUUID(),
    )
    for {
      project <-
        knoraProjectService.findByShortcode(resource.shortcode).someOrFail(IllegalStateException("Project not found"))
      _ <- valuesResponder.eraseValue(erase, rootUser, project)
    } yield ()

  def createTextValueWithStandoff(resource: ActiveResource, textValueAsXml: String): Task[ActiveValue] =
    val jsonLd = Json.Obj(
      "@id"              -> Json.Str(resource.iri.toString),
      "@type"            -> Json.Str(ontologyIri.makeClass("Thing").toComplexSchema.toIri),
      "anything:hasText" -> Json.Obj(
        "@type"                         -> Json.Str("knora-api:TextValue"),
        "knora-api:textValueAsXml"      -> Json.Str(textValueAsXml),
        "knora-api:textValueHasMapping" -> Json.Obj(
          "@id" -> Json.Str("http://rdfh.ch/standoff/mappings/StandardMapping"),
        ),
      ),
      "@context" -> Json.Obj(
        "knora-api" -> Json.Str("http://api.knora.org/ontology/knora-api/v2#"),
        "anything"  -> Json.Str(s"${ontologyIri.toComplexSchema.toIri}#"),
      ),
    )

    for {
      createVal <- requestParser.createValueV2FromJsonLd(jsonLd).mapError(Throwable(_))
      uuid      <- Random.nextUUID
      value     <- valuesResponder.createValueV2(createVal, rootUser, uuid)
      value     <- valueRepo
                 .findActiveById(value.valueIri)
                 .someOrFail(IllegalStateException("Value not found"))
    } yield value

  def updateTextValueWithStandoff(
    value: ActiveValue,
    resource: ActiveResource,
    textValueAsXml: String,
  ): Task[ActiveValue] =
    val jsonLd = Json.Obj(
      "@id"              -> Json.Str(resource.iri.toString),
      "@type"            -> Json.Str(ontologyIri.makeClass("Thing").toComplexSchema.toIri),
      "anything:hasText" -> Json.Obj(
        "@id"                           -> Json.Str(value.iri.value),
        "@type"                         -> Json.Str("knora-api:TextValue"),
        "knora-api:textValueAsXml"      -> Json.Str(textValueAsXml),
        "knora-api:textValueHasMapping" -> Json.Obj(
          "@id" -> Json.Str("http://rdfh.ch/standoff/mappings/StandardMapping"),
        ),
      ),
      "@context" -> Json.Obj(
        "knora-api" -> Json.Str("http://api.knora.org/ontology/knora-api/v2#"),
        "anything"  -> Json.Str(s"${ontologyIri.toComplexSchema.toIri}#"),
      ),
    )
    for {
      updateVal <- requestParser.updateValueV2fromJsonLd(jsonLd).mapError(Throwable(_))
      uuid      <- Random.nextUUID
      value     <- valuesResponder.updateValueV2(updateVal, rootUser, uuid)
      value     <- valueRepo
                 .findActiveById(value.valueIri)
                 .someOrFail(IllegalStateException("Value not found"))
    } yield value

  def eraseTextValue(value: ActiveValue, resource: ActiveResource): ZIO[Any, Throwable, Unit] =
    val erase = EraseValueV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty("hasText"),
      value.iri,
      value.valueClass.value.toSmartIri,
      UUID.randomUUID(),
    )
    for {
      project <-
        knoraProjectService.findByShortcode(resource.shortcode).someOrFail(IllegalStateException("Project not found"))
      _ <- valuesResponder.eraseValue(erase, rootUser, project)
    } yield ()

  def eraseLinkValue(value: ValueModel, resource: ActiveResource): ZIO[Any, Throwable, Unit] =
    val erase = EraseValueV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty("hasOtherThingValue"),
      value.iri,
      value.valueClass.value.toSmartIri,
      UUID.randomUUID(),
    )
    for {
      project <-
        knoraProjectService.findByShortcode(resource.shortcode).someOrFail(IllegalStateException("Project not found"))
      _ <- valuesResponder.eraseValue(erase, rootUser, project)
    } yield ()

  def eraseLinkValueHistory(value: ActiveValue, resource: ActiveResource): ZIO[Any, Throwable, Unit] =
    val erase = EraseValueHistoryV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty("hasOtherThingValue"),
      value.iri,
      value.valueClass.value.toSmartIri,
      UUID.randomUUID(),
    )
    for {
      project <-
        knoraProjectService.findByShortcode(resource.shortcode).someOrFail(IllegalStateException("Project not found"))
      _ <- valuesResponder.eraseValueHistory(erase, rootUser, project)
    } yield ()

  def eraseIntegerValueHistory(
    value: ActiveValue,
    resource: ActiveResource,
    propName: Option[String] = None,
  ): ZIO[Any, Throwable, Unit] =
    val erase = EraseValueHistoryV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty(propName.getOrElse("hasInteger")),
      value.iri,
      value.valueClass.value.toSmartIri,
      UUID.randomUUID(),
    )
    for {
      project <-
        knoraProjectService.findByShortcode(resource.shortcode).someOrFail(IllegalStateException("Project not found"))
      _ <- valuesResponder.eraseValueHistory(erase, rootUser, project)
    } yield ()

  def findAllPrevious(valueIri: ValueIri): Task[Seq[ValueIri]] = valueRepo.findAllPrevious(valueIri)

  def deleteLinkValue(value: ActiveValue, resource: ActiveResource): ZIO[Any, Throwable, ValueModel] =
    val delete = DeleteValueV2(
      resource.iri,
      resource.submittedClassIri,
      resource.submittedProperty("hasOtherThingValue"),
      value.iri,
      value.valueClass.value.toSmartIri,
      None,
      None,
      UUID.randomUUID(),
    )
    for {
      _       <- valuesResponder.deleteValueV2(delete, rootUser)
      deleted <- valueRepo.findById(value.iri).someOrFail(IllegalStateException("Deleted value not found"))
    } yield deleted

  def findDeletedLinkValue(resource: ActiveResource): Task[DeletedValue] =
    for {
      values <- resourceRepo.findValues(resource.iri)
      iris    =
        resource.ontologyIri.makeProperty("hasOtherThingValue").fold(_ => Seq.empty, values.getOrElse(_, Seq.empty))
      deleted <- ZIO.foreach(iris)(valueRepo.findDeletedById).map(_.flatten)
      value   <- ZIO.fromOption(deleted.headOption).orElseFail(IllegalStateException("Deleted link value not found"))
    } yield value

  def objectsOf(valueIri: ValueIri, knoraBaseProperty: String): Task[Set[String]] =
    getProjectTriples().map(_.toSet.collect {
      case (s, p, o) if s == valueIri.value && p == s"http://www.knora.org/ontology/knora-base#$knoraBaseProperty" => o
    })

  def describeWithOtherProperty(linkValue: ValueIri): Task[Unit] =
    val predicate = "http://www.w3.org/1999/02/22-rdf-syntax-ns#predicate"
    triplestoreService.query(
      Update(
        s"""DELETE { GRAPH ?g { <${linkValue.value}> <$predicate> ?p } }
           |INSERT { GRAPH ?g { <${linkValue.value}> <$predicate> <http://www.knora.org/ontology/knora-base#isSequenceOf> } }
           |WHERE { GRAPH ?g { <${linkValue.value}> <$predicate> ?p } }""".stripMargin,
      ),
    )

  def countDirectLinks(from: ActiveResource, to: ActiveResource): Task[Int] =
    getProjectTriples().map(_.count { case (s, p, o) =>
      s == from.iri.value && p == "http://www.knora.org/ontology/0001/anything#hasOtherThing" && o == to.iri.value
    })

  val shortcode   = Shortcode.unsafeFrom("0001")
  val ontologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything".toSmartIri)

  def createResource: Task[ActiveResource] = for {
    prj      <- projectService.findByShortcode(shortcode).someOrFail(IllegalStateException("Project not found"))
    uuid     <- Random.nextUUID
    createRes = CreateResourceV2(None, ontologyIri.makeClass("Thing").smartIri, "label", Map.empty, prj, None, None)
    createReq = CreateResourceRequestV2(createRes, rootUser, uuid)
    res      <- resourcesResponderV2.createResource(createReq)
    created  <- resourceRepo
                 .findActiveById(res.resources.head.resourceIri)
                 .someOrFail(IllegalStateException("Resource not found"))
  } yield created

  def createResourceWithClass(
    className: String,
    values: Map[SmartIri, Seq[CreateValueInNewResourceV2]] = Map.empty,
  ): Task[ResourceWithValues] = for {
    prj      <- projectService.findByShortcode(shortcode).someOrFail(IllegalStateException("Project not found"))
    uuid     <- Random.nextUUID
    createRes = CreateResourceV2(None, ontologyIri.makeClass(className).smartIri, "label", values, prj, None, None)
    createReq = CreateResourceRequestV2(createRes, rootUser, uuid)
    resource <- resourcesResponderV2.createResource(createReq).map(_.resources.head)
    created  <- resourceRepo
                 .findActiveById(resource.resourceIri)
                 .someOrFail(IllegalStateException("Resource not found"))
    values <- ZIO
                .foreach(resource.values.toList) { (s, vs) =>
                  ZIO
                    .foreach(vs) { v =>
                      valueRepo
                        .findActiveById(v.valueIri)
                        .someOrFail(IllegalStateException("Value not found"))
                    }
                    .map((s, _))
                }
                .map(_.toMap)
  } yield ResourceWithValues(created, values)

  def findActiveResource(resourceIri: ResourceIri): Task[ActiveResource] = for {
    resource <- resourceRepo
                  .findActiveById(resourceIri)
                  .someOrFail(IllegalStateException("Resource not found"))
  } yield resource

  def deleteResource(resource: ActiveResource): Task[Unit] = for {
    uuid     <- Random.nextUUID
    deleteReq = DeleteOrEraseResourceRequestV2(
                  resourceIri = resource.iri,
                  resourceClassIri = resource.submittedClassIri.toComplexSchema,
                  maybeDeleteComment = Some("Test deletion for value erase test"),
                  maybeLastModificationDate = resource.lastModificationDate,
                  requestingUser = rootUser,
                  apiRequestID = uuid,
                )
    _ <- resourcesResponderV2.markResourceAsDeletedV2(deleteReq)
  } yield ()

  def findValues(iri: ResourceIri): Task[Map[DefinitionPropertyIri, Seq[ValueIri]]] = resourceRepo.findValues(iri)

  def findLinks(iri: ResourceIri): Task[Map[DefinitionPropertyIri, Seq[ResourceIri]]] = resourceRepo.findLinks(iri)
}

object TestHelper {
  val layer = ZLayer.derive[TestHelper]

  def createLinkValue(
    left: ActiveResource,
    right: ActiveResource,
    comment: Option[String] = None,
  ): ZIO[TestHelper, Throwable, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.createLinkValue(left, right, comment))

  def updateLinkValue(
    value: ActiveValue,
    resource: ActiveResource,
    linkedResource: ActiveResource,
    newComment: String,
    creationDate: Option[Instant] = None,
  ): ZIO[TestHelper, Throwable, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.updateLinkValue(value, resource, linkedResource, newComment, creationDate))

  def eraseLinkValue(value: ValueModel, resource: ActiveResource): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.eraseLinkValue(value, resource))

  def eraseLinkValueHistory(value: ActiveValue, resource: ActiveResource): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.eraseLinkValueHistory(value, resource))

  def ensureLinkWasRemoved(res1: ActiveResource, @unused res2: ActiveResource): ZIO[TestHelper, Throwable, Unit] =
    for {
      links <- findLinks(res1.iri)
      _     <- ZIO.fail(IllegalStateException(s"Link was not removed: $links")).when(links.nonEmpty)
    } yield ()

  def deleteIntegerValue(value: ActiveValue, resource: ActiveResource): ZIO[TestHelper, Throwable, ValueModel] =
    ZIO.serviceWithZIO[TestHelper](_.deleteIntegerValue(value, resource))

  def findDeletedLinkValue(resource: ActiveResource): ZIO[TestHelper, Throwable, DeletedValue] =
    ZIO.serviceWithZIO[TestHelper](_.findDeletedLinkValue(resource))

  def objectsOf(valueIri: ValueIri, knoraBaseProperty: String): ZIO[TestHelper, Throwable, Set[String]] =
    ZIO.serviceWithZIO[TestHelper](_.objectsOf(valueIri, knoraBaseProperty))

  def describeWithOtherProperty(linkValue: ValueIri): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.describeWithOtherProperty(linkValue))

  def countDirectLinks(from: ActiveResource, to: ActiveResource): ZIO[TestHelper, Throwable, Int] =
    ZIO.serviceWithZIO[TestHelper](_.countDirectLinks(from, to))

  def deleteLinkValue(value: ActiveValue, resource: ActiveResource): ZIO[TestHelper, Throwable, ValueModel] =
    ZIO.serviceWithZIO[TestHelper](_.deleteLinkValue(value, resource))

  def createIntegerValue(resource: ActiveResource): RIO[TestHelper, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.createIntegerValue(resource))

  def createRequiredIntegerValue(resource: ActiveResource): RIO[TestHelper, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.createRequiredIntegerValue(resource))

  def updateIntegerValue(
    value: ActiveValue,
    resource: ActiveResource,
    newValue: Int,
    propName: Option[String] = None,
  ): ZIO[TestHelper, Throwable, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.updateIntegerValue(value, resource, newValue, propName))

  def eraseIntegerValue(
    value: ValueModel,
    resource: ActiveResource,
    propName: Option[String] = None,
  ): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.eraseIntegerValue(value, resource, propName))

  def eraseIntegerValueHistory(
    value: ActiveValue,
    resource: ActiveResource,
    propName: Option[String] = None,
  ): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.eraseIntegerValueHistory(value, resource, propName))

  def createResourceWithClass(
    className: String,
    values: Map[SmartIri, Seq[CreateValueInNewResourceV2]] = Map.empty,
  ): ZIO[TestHelper, Throwable, ResourceWithValues] =
    ZIO.serviceWithZIO[TestHelper](_.createResourceWithClass(className, values))

  def findValue(valueIri: ValueIri): ZIO[TestHelper, Throwable, Option[ValueModel]] =
    ZIO.serviceWithZIO[TestHelper](_.findValue(valueIri))

  def findValues(iri: ResourceIri): ZIO[TestHelper, Throwable, Map[DefinitionPropertyIri, Seq[ValueIri]]] =
    ZIO.serviceWithZIO[TestHelper](_.findValues(iri))

  def findLinks(iri: ResourceIri): ZIO[TestHelper, Throwable, Map[DefinitionPropertyIri, Seq[ResourceIri]]] =
    ZIO.serviceWithZIO[TestHelper](_.findLinks(iri))

  def createResource: ZIO[TestHelper, Throwable, ActiveResource] =
    ZIO.serviceWithZIO[TestHelper](_.createResource)

  def createTextValueWithStandoff(
    resource: ActiveResource,
    textValueAsXml: String,
  ): ZIO[TestHelper, Throwable, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.createTextValueWithStandoff(resource, textValueAsXml))

  def updateTextValueWithStandoff(
    value: ActiveValue,
    resource: ActiveResource,
    textValueAsXml: String,
  ): ZIO[TestHelper, Throwable, ActiveValue] =
    ZIO.serviceWithZIO[TestHelper](_.updateTextValueWithStandoff(value, resource, textValueAsXml))

  def eraseTextValue(value: ActiveValue, resource: ActiveResource): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.eraseTextValue(value, resource))

  def findAllPrevious(valueIri: ValueIri): ZIO[TestHelper, Throwable, Seq[ValueIri]] =
    ZIO.serviceWithZIO[TestHelper](_.findAllPrevious(valueIri))

  def findActiveResource(resourceIri: ResourceIri): ZIO[TestHelper, Throwable, ActiveResource] =
    ZIO.serviceWithZIO[TestHelper](_.findActiveResource(resourceIri))

  def deleteResource(resource: ActiveResource): ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.deleteResource(resource))

  final case class ResourceWithValues(resource: ActiveResource, values: Map[DefinitionPropertyIri, Seq[ActiveValue]])

  type Triple = (String, String, String)

  def printAll: ZIO[TestHelper, Throwable, Unit] =
    ZIO.serviceWithZIO[TestHelper](_.printAll)

  object DiffLib {
    def diff[A](a: SortedSet[A], b: SortedSet[A]): (SortedSet[A], SortedSet[A]) =
      (a.diff(b), b.diff(a))

    def diffList[A](a: SortedSet[A], b: SortedSet[A]): SortedSet[String] = {
      val (aa, bb) = diff(a, b)
      aa.map(a => s"- ${a}") ++ bb.map(b => s"+ ${b}")
    }

    if (diffList(SortedSet(1), SortedSet(2)) != SortedSet("- 1", "+ 2"))
      throw new Exception(s"!!! diffList(SortedSet(1), SortedSet(2)) != ${diffList(SortedSet(1), SortedSet(2))}")
  }
}
