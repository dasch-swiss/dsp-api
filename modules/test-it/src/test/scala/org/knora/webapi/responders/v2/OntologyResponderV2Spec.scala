/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import eu.timepit.refined.types.string.NonEmptyString
import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.time.Instant
import java.util.UUID.randomUUID
import scala.language.implicitConversions

import dsp.errors.*
import dsp.valueobjects.Iri
import dsp.valueobjects.Schema
import org.knora.sparqlbuilder.sparql
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.*
import org.knora.webapi.E2EZSpec.failsWithMessageEqualTo
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateResourceRequestV2
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateResourceV2
import org.knora.webapi.messages.v2.responder.resourcemessages.CreateValueInNewResourceV2
import org.knora.webapi.messages.v2.responder.valuemessages.IntegerValueContentV2
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.api.v2.ontologies.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.ProjectAdminGrant
import org.knora.webapi.slice.common.api.TestCandidates
import org.knora.webapi.slice.common.domain.LanguageCode.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris.*
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.api.OntologyResponse
import org.knora.webapi.slice.ontology.domain.model.Cardinality.*
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.util.MutableTestIri
import org.knora.webapi.util.OntologyTestHelper

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyResponderV2Spec extends E2EZSpec { self =>

  private val ontologyCache      = ZIO.serviceWithZIO[OntologyCache]
  private val triplestoreService = ZIO.serviceWithZIO[TriplestoreService]

  private val ontologyResponder = ZIO.serviceWithZIO[OntologyResponderV2]

  extension (ontologyIri: OntologyIri) {
    private def classIri(name: String)      = ClassIri.unsafeFrom(s"$ontologyIri#$name")
    private def propertyIri(name: String)   = PropertyIri.unsafeFrom(s"$ontologyIri#$name")
    private def individualIri(name: String) = IndividualIri.unsafeFrom(s"$ontologyIri#$name")
  }

  private def getProperties(propertyIris: Set[PropertyIri], allLanguages: Boolean, requestingUser: User) =
    ZIO.serviceWithZIO[OntologyCacheHelpers](
      _.getPropertyDefinitions(propertyIris.map(RequestedEntity.internal), allLanguages, requestingUser),
    )

  private def resourcePropertiesOf(classInfo: ClassInfo): Set[PropertyRef] =
    classInfo.allCardinalities.keySet.intersect(classInfo.knoraResourceProperties.toSet[PropertyRef])

  private def grantFor(user: User, project: ProjectIri) =
    ZIO.serviceWithZIO[AuthorizationRestService](_.authorizeProjectAdminById(TestCandidates.of(user), project))

  private def createOntologyAs(req: CreateOntologyRequestV2, user: User) =
    grantFor(user, req.projectIri).flatMap(grant => ontologyResponder(_.createOntology(req, grant)))

  private def deleteOntologyAs(
    ontologyIri: OntologyIri,
    lastModificationDate: Instant,
    grantProject: ProjectIri,
  ) =
    grantFor(rootUser, grantProject).flatMap(grant =>
      ontologyResponder(_.deleteOntology(ontologyIri, lastModificationDate, randomUUID, grant)),
    )

  private def withGrant[A](user: User, project: ProjectIri)(
    f: (OntologyResponderV2, ProjectAdminGrant) => Task[A],
  ) =
    grantFor(user, project).flatMap(grant => ontologyResponder(f(_, grant)))

  private def asAnythingAdmin[A](f: (OntologyResponderV2, ProjectAdminGrant) => Task[A]) =
    withGrant(anythingAdminUser, anythingProjectIri)(f)

  private def asImagesAdmin[A](f: (OntologyResponderV2, ProjectAdminGrant) => Task[A]) =
    withGrant(imagesUser01, imagesProjectIri)(f)

  /** The anything ontology belongs to the anything project, so a grant for the images project must write nothing. */
  private def notAllowedWithGrantForAnotherProject[A](f: (OntologyResponderV2, ProjectAdminGrant) => Task[A]) =
    for {
      before <- OntologyTestHelper.lastModificationDate(anythingOntologyIri)
      exit   <- asImagesAdmin(f).exit
      after  <- OntologyTestHelper.lastModificationDate(anythingOntologyIri)
    } yield assert(exit)(failsWithA[ForbiddenException]) && assertTrue(before == after)

  override val rdfDataObjects: List[RdfDataObject] =
    List(
      RdfDataObject(
        path = "test_data/project_data/anything-data.ttl",
        name = "http://www.knora.org/data/0001/anything",
      ),
      RdfDataObject(
        path = "test_data/project_ontologies/anything-onto.ttl",
        name = "http://www.knora.org/ontology/0001/anything",
      ),
      RdfDataObject(
        path = "test_data/project_ontologies/freetest-onto.ttl",
        name = "http://www.knora.org/ontology/0001/freetest",
      ),
      RdfDataObject(
        path = "test_data/project_data/freetest-data.ttl",
        name = "http://www.knora.org/data/0001/freetest",
      ),
    )

  private val fooIri                = new MutableTestIri
  private val barIri                = new MutableTestIri
  private val IncunabulaOntologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0803/incunabula")
  private val anythingOntologyIri   = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val freeTestOntologyIri   = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/freetest")

  private val fooLastModDate      = LastModRef.make
  private val barLastModDate      = LastModRef.make
  private val anythingLastModDate = LastModRef.unsafeFrom("2017-12-19T15:23:42.166Z")
  private val freetestLastModDate = LastModRef.unsafeFrom("2012-12-12T12:12:12.12Z")

  val anythingThing: ClassIri                      = anythingOntologyIri.classIri("Thing")
  val anythingHasBoolean: PropertyIri              = anythingOntologyIri.propertyIri("hasBoolean")
  val anythingHasColor: PropertyIri                = anythingOntologyIri.propertyIri("hasColor")
  val anythingHasDate: PropertyIri                 = anythingOntologyIri.propertyIri("hasDate")
  val anythingHasDecimal: PropertyIri              = anythingOntologyIri.propertyIri("hasDecimal")
  val anythingHasGeometry: PropertyIri             = anythingOntologyIri.propertyIri("hasGeometry")
  val anythingHasGeolocation: PropertyIri          = anythingOntologyIri.propertyIri("hasGeolocation")
  val anythingHasGeoname: PropertyIri              = anythingOntologyIri.propertyIri("hasGeoname")
  val anythingHasInteger: PropertyIri              = anythingOntologyIri.propertyIri("hasInteger")
  val anythingHasInterval: PropertyIri             = anythingOntologyIri.propertyIri("hasInterval")
  val anythingHasListItem: PropertyIri             = anythingOntologyIri.propertyIri("hasListItem")
  val anythingHasName: PropertyIri                 = anythingOntologyIri.propertyIri("hasName")
  val anythingHasOtherListItem: PropertyIri        = anythingOntologyIri.propertyIri("hasOtherListItem")
  val anythingHasOtherThing: PropertyIri           = anythingOntologyIri.propertyIri("hasOtherThing")
  val anythingHasOtherThingValue: PropertyIri      = anythingOntologyIri.propertyIri("hasOtherThingValue")
  val anythingHasRegionPreview: PropertyIri        = anythingOntologyIri.propertyIri("hasRegionPreview")
  val anythingHasRichtext: PropertyIri             = anythingOntologyIri.propertyIri("hasRichtext")
  val anythingHasText: PropertyIri                 = anythingOntologyIri.propertyIri("hasText")
  val anythingHasThingDocument: PropertyIri        = anythingOntologyIri.propertyIri("hasThingDocument")
  val anythingHasThingDocumentValue: PropertyIri   = anythingOntologyIri.propertyIri("hasThingDocumentValue")
  val anythingHasThingPicture: PropertyIri         = anythingOntologyIri.propertyIri("hasThingPicture")
  val anythingHasThingPictureValue: PropertyIri    = anythingOntologyIri.propertyIri("hasThingPictureValue")
  val anythingHasTimeStamp: PropertyIri            = anythingOntologyIri.propertyIri("hasTimeStamp")
  val anythingHasUri: PropertyIri                  = anythingOntologyIri.propertyIri("hasUri")
  val anythingIsPartOfOtherThing: PropertyIri      = anythingOntologyIri.propertyIri("isPartOfOtherThing")
  val anythingIsPartOfOtherThingValue: PropertyIri = anythingOntologyIri.propertyIri("isPartOfOtherThingValue")
  val anythingHasStandoffLinkTo: PropertyIri       = KnoraBase.HasStandoffLinkTo
  val knoraApiHasDescription: PropertyIri          = KnoraBase.HasDescription
  val anythingHasStandoffLinkToValue: PropertyIri  = KnoraBase.HasStandoffLinkToValue

  private def listProperty(name: String, list: IRI): PropertyDefinition =
    validPropertyInfo.copy(
      propertyIri = anythingOntologyIri.propertyIri(name),
      predicates = validPropertyInfo.predicates ++ Seq(
        Predicate(KnoraBase.ObjectClassConstraint, Seq(IriObject(KnoraBase.ListValue))),
        Predicate(
          SalsahGui.GuiElementProp,
          Seq(IriObject(IndividualIri.unsafeFrom("http://www.knora.org/ontology/salsah-gui#List"))),
        ),
        Predicate(SalsahGui.GuiAttribute, Seq(StringLiteralV2.from(s"hlist=<$list>"))),
      ).map(predicate => predicate.predicateIri -> predicate),
    )

  private def nameList(property: String, list: IRI): ChangePropertyGuiElementRequest =
    ChangePropertyGuiElementRequest(
      propertyIri = anythingOntologyIri.propertyIri(property),
      newGuiObject = Schema.GuiObject.unsafeFrom(
        Set(Schema.GuiAttribute.unsafeFrom(s"hlist=<$list>")),
        Schema.GuiElement.make("http://www.knora.org/ontology/salsah-gui#List").toOption,
      ),
      lastModificationDate = anythingLastModDate,
      apiRequestID = randomUUID,
    )

  private val validPropertyInfo: PropertyDefinition = PropertyDefinition(
    propertyIri = anythingOntologyIri.propertyIri("hasNothingness"),
    predicates = Map(
      Rdf.Type -> Predicate(
        predicateIri = Rdf.Type,
        objects = Seq(IriObject(Owl.ObjectProperty)),
      ),
      KnoraBase.SubjectClassConstraint -> Predicate(
        predicateIri = KnoraBase.SubjectClassConstraint,
        objects = Seq(IriObject(anythingOntologyIri.classIri("Nothing"))),
      ),
      KnoraBase.ObjectClassConstraint -> Predicate(
        predicateIri = KnoraBase.ObjectClassConstraint,
        objects = Seq(IriObject(KnoraBase.BooleanValue)),
      ),
      Rdfs.Label -> Predicate(
        predicateIri = Rdfs.Label,
        objects = Seq(
          StringLiteralV2.from("has nothingness", EN),
          StringLiteralV2.from("hat Nichtsein", DE),
        ),
      ),
      Rdfs.Comment -> Predicate(
        predicateIri = Rdfs.Comment,
        objects = Seq(
          StringLiteralV2.from("Indicates whether a Nothing has nothingness", EN),
          StringLiteralV2.from("Anzeigt, ob ein Nichts Nichtsein hat", DE),
        ),
      ),
      SalsahGui.GuiElementProp -> Predicate(
        predicateIri = SalsahGui.GuiElementProp,
        objects = Seq(IriObject(SalsahGui.Ontology.individualIri("Checkbox"))),
      ),
    ),
    subPropertyOf = Set(KnoraBase.HasValue),
  )

  private val validClassInfoContentV2: ClassDefinition =
    ClassDefinition(
      classIri = anythingOntologyIri.classIri("Void"),
      predicates = Map(
        Rdf.Type -> Predicate(
          predicateIri = Rdf.Type,
          objects = Seq(IriObject(Owl.Class)),
        ),
        Rdfs.Label -> Predicate(
          predicateIri = Rdfs.Label,
          objects = Seq(StringLiteralV2.from("void", EN)),
        ),
        Rdfs.Comment -> Predicate(
          predicateIri = Rdfs.Comment,
          objects = Seq(StringLiteralV2.from("Represents a void", EN)),
        ),
      ),
      subClassOf = Set(anythingOntologyIri.classIri("Nothing")),
    )

  override val e2eSpec = suite("The ontology responder v2")(
    test("create an empty ontology called 'foo' with a project code") {
      val createReq =
        CreateOntologyRequestV2("foo", imagesProjectIri, "The foo ontology", None, randomUUID)

      for {
        response <- createOntologyAs(createReq, imagesUser01)
        metadata  = response
        _         = self.fooIri.set(metadata.ontologyIri.value)
        (_, _)    = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri.value == "http://www.knora.org/ontology/00FF/foo",
      )
    },
    test("change the label in the metadata of 'foo'") {
      val newLabel = "The modified foo ontology"

      for {
        response <-
          asImagesAdmin(
            _.changeOntologyMetadata(fooIri.asOntologyIri, Some(newLabel), None, self.fooLastModDate, randomUUID, _),
          )
        metadata                            = response
        (oldLastModDate, newFooLastModDate) = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == fooIri.asOntologyIri,
        metadata.label.contains(newLabel),
        newFooLastModDate.isAfter(oldLastModDate),
      )
    },
    test("add a comment to the metadata of 'foo' ontology") {
      val aComment = NonEmptyString.unsafeFrom("a comment")

      for {
        response <-
          asImagesAdmin(
            _.changeOntologyMetadata(fooIri.asOntologyIri, None, Some(aComment), self.fooLastModDate, randomUUID, _),
          )
        metadata                            = response
        (oldLastModDate, newFooLastModDate) = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == fooIri.asOntologyIri,
        metadata.comment.contains(aComment),
        newFooLastModDate.isAfter(oldLastModDate),
      )
    },
    test("change both the label and the comment of the 'foo' ontology") {
      val aLabel   = "a changed label"
      val aComment = NonEmptyString.unsafeFrom("a changed comment")

      for {
        response <- asImagesAdmin(
                      _.changeOntologyMetadata(
                        fooIri.asOntologyIri,
                        Some(aLabel),
                        Some(aComment),
                        self.fooLastModDate,
                        randomUUID,
                        _,
                      ),
                    )
        metadata                            = response
        (oldLastModDate, newFooLastModDate) = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == fooIri.asOntologyIri,
        metadata.label.contains(aLabel),
        metadata.comment.contains(aComment),
        newFooLastModDate.isAfter(oldLastModDate),
      )
    },
    test("change the label of 'foo' again") {
      val newLabel = "a label changed again"
      for {
        response <-
          asImagesAdmin(
            _.changeOntologyMetadata(fooIri.asOntologyIri, Some(newLabel), None, self.fooLastModDate, randomUUID, _),
          )
        metadata                            = response
        (oldLastModDate, newFooLastModDate) = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == fooIri.asOntologyIri,
        metadata.label.contains(newLabel),
        metadata.comment.contains("a changed comment"),
        newFooLastModDate.isAfter(oldLastModDate),
      )
    },
    test("delete the comment from 'foo'") {
      for {
        response <-
          asImagesAdmin(_.deleteOntologyComment(fooIri.asOntologyIri, self.fooLastModDate, randomUUID, _))
        metadata                            = response
        (oldLastModDate, newFooLastModDate) = self.fooLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == fooIri.asOntologyIri,
        metadata.label.contains("a label changed again"),
        metadata.comment.isEmpty,
        newFooLastModDate.isAfter(oldLastModDate),
      )
    },
    test("not create an ontology if the given name matches NCName pattern but is not URL safe") {
      val createReq = CreateOntologyRequestV2(
        "bär",
        imagesProjectIri,
        "The bär ontology",
        Some(NonEmptyString.unsafeFrom("some comment")),
        randomUUID,
      )
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("create an empty ontology called 'bar' with a comment") {
      val comment   = NonEmptyString.unsafeFrom("some comment")
      val createReq = CreateOntologyRequestV2(
        "bar",
        imagesProjectIri,
        "The bar ontology",
        Some(comment),
        randomUUID,
      )

      for {
        response <- createOntologyAs(createReq, imagesUser01)
        metadata  = response
        _         = self.barIri.set(metadata.ontologyIri.value)
        (_, _)    = self.barLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri.value == "http://www.knora.org/ontology/00FF/bar",
        metadata.comment.contains(comment),
        metadata.lastModificationDate.isDefined,
      )
    },
    test("change the existing comment in the metadata of 'bar' ontology") {
      val newComment = NonEmptyString.unsafeFrom("a new comment")

      for {
        response <- asImagesAdmin(
                      _.changeOntologyMetadata(
                        OntologyIri.unsafeFrom(barIri.get),
                        None,
                        Some(newComment),
                        self.barLastModDate,
                        randomUUID,
                        _,
                      ),
                    )
        metadata                               = response
        (oldBarLastModDate, newBarLastModDate) = self.barLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == barIri.asOntologyIri,
        metadata.comment.contains(newComment),
        newBarLastModDate.isAfter(oldBarLastModDate),
      )
    },
    test("not create 'foo' again") {
      val createReq =
        CreateOntologyRequestV2("foo", imagesProjectIri, "ignored", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not delete an ontology that doesn't exist") {
      deleteOntologyAs(
        OntologyIri.unsafeFrom("http://www.knora.org/ontology/1234/nonexistent"),
        self.fooLastModDate,
        imagesProjectIri,
      ).exit.map(actual => assert(actual)(failsWithA[NotFoundException]))
    },
    test("not delete the 'foo' ontology with a grant for another project") {
      for {
        exit   <- deleteOntologyAs(fooIri.asOntologyIri, self.fooLastModDate, anythingProjectIri).exit
        exists <- ontologyResponder(_.getOntologyMetadataForAllProjects)
                    .map(_.exists(_.ontologyIri == fooIri.asOntologyIri))
      } yield assert(exit)(failsWithA[ForbiddenException]) && assertTrue(exists)
    },
    test("delete the 'foo' ontology") {
      for {
        _ <- deleteOntologyAs(fooIri.asOntologyIri, self.fooLastModDate, imagesProjectIri)
        // Request the metadata of all ontologies to check that 'foo' isn't listed.
        cachedMetadataResponse <- ontologyResponder(_.getOntologyMetadataForAllProjects)
        // Reload the ontologies from the triplestore and check again.
        _                      <- ontologyCache(_.refreshCache())
        loadedMetadataResponse <- ontologyResponder(_.getOntologyMetadataForAllProjects)
      } yield assertTrue(
        !cachedMetadataResponse.exists(_.ontologyIri == fooIri.asOntologyIri),
        !loadedMetadataResponse.exists(_.ontologyIri == fooIri.asOntologyIri),
      )
    },
    test("not delete the 'anything' ontology, because it is used in data and in the 'something' ontology") {
      for {
        metadataResponse   <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        anythingLastModDate = lastModificationDate(metadataResponse, anythingOntologyIri)
        exit               <- deleteOntologyAs(anythingOntologyIri, anythingLastModDate, anythingProjectIri).exit
      } yield assertTrue(metadataResponse.size == 3) &&
        assert(exit)(
          fails(
            isSubtype[BadRequestException](
              hasMessage(containsString("<http://rdfh.ch/0001/a-thing>")) && // rdf:type anything:Thing
                hasMessage(
                  containsString("<http://rdfh.ch/0001/a-blue-thing>"),
                ) && // rdf:type anything:BlueThing, a subclass of anything:Thing
                hasMessage(
                  containsString("<http://www.knora.org/ontology/0001/something#Something>"),
                ) && // a subclass of anything:Thing in another ontology
                hasMessage(
                  containsString("<http://www.knora.org/ontology/0001/something#hasOtherSomething>"),
                ), // a subproperty of anything:hasOtherThing in another ontology
            ),
          ),
        )
    },
    test("not create an ontology called 'rdfs'") {
      val createReq =
        CreateOntologyRequestV2("rdfs", imagesProjectIri, "The rdfs ontology", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called '0000'") {
      val createReq =
        CreateOntologyRequestV2("0000", imagesProjectIri, "The 0000 ontology", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called '-foo'") {
      val createReq =
        CreateOntologyRequestV2("-foo", imagesProjectIri, "The -foo ontology", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called 'v3'") {
      val createReq =
        CreateOntologyRequestV2("v3", imagesProjectIri, "The v3 ontology", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called 'ontology'") {
      val createReq =
        CreateOntologyRequestV2("ontology", imagesProjectIri, "ignored", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called 'knora'") {
      val createReq =
        CreateOntologyRequestV2("knora", imagesProjectIri, "ignored", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called 'simple'") {
      val createReq =
        CreateOntologyRequestV2("simple", imagesProjectIri, "ignored", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create an ontology called 'shared'") {
      val createReq =
        CreateOntologyRequestV2("shared", imagesProjectIri, "ignored", None, randomUUID)
      createOntologyAs(createReq, imagesUser01).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not allow a user to change the metadata of an ontology with a grant for another project") {
      notAllowedWithGrantForAnotherProject(
        _.changeOntologyMetadata(anythingOntologyIri, Some("hijacked"), None, anythingLastModDate, randomUUID, _),
      )
    },
    test("not check the cardinalities of a class with a grant for another project") {
      val classIri         = anythingOntologyIri.classIri("Thing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
      )
      notAllowedWithGrantForAnotherProject(
        _.canDeleteCardinalitiesFromClass(
          CanDeleteCardinalitiesFromClassRequestV2(classInfoContent, anythingLastModDate, randomUUID),
          _,
        ),
      )
    },
    test("not allow a user to create a property with a grant for another project") {
      val propertyIri         = anythingOntologyIri.propertyIri("hasName")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("has name", EN),
              StringLiteralV2.from("hat Namen", DE),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("The name of a Thing", EN),
              StringLiteralV2.from("Der Name eines Dinges", DE),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue, ExternalIri.unsafeFrom("http://schema.org/name")),
      )

      for {
        metadataResponse <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        (_, _)            = self.anythingLastModDate.updateFrom(metadataResponse, anythingOntologyIri)
        result           <- notAllowedWithGrantForAnotherProject(
                    _.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _),
                  )
      } yield assertTrue(metadataResponse.size == 3) && result
    },
    test("create a property anything:hasName as a subproperty of knora-api:hasValue and schema:name") {
      for {
        metadataResponse   <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        (_, _)              = self.anythingLastModDate.updateFrom(metadataResponse, anythingOntologyIri)
        propertyIri         = anythingOntologyIri.propertyIri("hasName")
        propertyInfoContent = PropertyDefinition(
                                propertyIri = propertyIri,
                                predicates = Map(
                                  Rdf.Type -> Predicate(
                                    predicateIri = Rdf.Type,
                                    objects = Seq(IriObject(Owl.ObjectProperty)),
                                  ),
                                  KnoraBase.SubjectClassConstraint -> Predicate(
                                    predicateIri = KnoraBase.SubjectClassConstraint,
                                    objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
                                  ),
                                  KnoraBase.ObjectClassConstraint -> Predicate(
                                    predicateIri = KnoraBase.ObjectClassConstraint,
                                    objects = Seq(IriObject(KnoraBase.TextValue)),
                                  ),
                                  Rdfs.Label -> Predicate(
                                    predicateIri = Rdfs.Label,
                                    objects = Seq(
                                      StringLiteralV2.from("has name", EN),
                                      StringLiteralV2.from("hat Namen", DE),
                                    ),
                                  ),
                                  Rdfs.Comment -> Predicate(
                                    predicateIri = Rdfs.Comment,
                                    objects = Seq(
                                      StringLiteralV2.from("The name of a Thing", EN),
                                      StringLiteralV2.from("Der Name eines Dinges", DE),
                                    ),
                                  ),
                                ),
                                subPropertyOf =
                                  Set(KnoraBase.HasValue, ExternalIri.unsafeFrom("http://schema.org/name")),
                              )
        propertyCreatedResponse <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        propertyCreatedOntology                          = propertyCreatedResponse.ontology
        actualProperty                                   = propertyCreatedOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(propertyCreatedResponse)
        _                                               <- ontologyCache(_.refreshCache())
        ontologyResponseAfterRefresh                    <- getProperties(
                                          Set(propertyIri),
                                          allLanguages = true,
                                          requestingUser = anythingAdminUser,
                                        )
        ontologyAfterRefresh = ontologyResponseAfterRefresh.ontology
        readPropertyInfo     = ontologyAfterRefresh.properties.values.head
      } yield assertTrue(
        actualProperty.definition == propertyInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        ontologyResponseAfterRefresh.ontology.properties.size == 1,
        readPropertyInfo.definition == propertyInfoContent,
      )
    },
    test(
      "create a link property in the 'anything' ontology, and automatically create the corresponding link value property",
    ) {
      for {
        metadataResponse   <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        anythingLastModDate = lastModificationDate(metadataResponse, anythingOntologyIri)
        propertyIri         = anythingOntologyIri.propertyIri("hasInterestingThing")
        propertyInfoContent = PropertyDefinition(
                                propertyIri = propertyIri,
                                predicates = Map(
                                  Rdf.Type -> Predicate(
                                    predicateIri = Rdf.Type,
                                    objects = Seq(IriObject(Owl.ObjectProperty)),
                                  ),
                                  KnoraBase.SubjectClassConstraint -> Predicate(
                                    predicateIri = KnoraBase.SubjectClassConstraint,
                                    objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
                                  ),
                                  KnoraBase.ObjectClassConstraint -> Predicate(
                                    predicateIri = KnoraBase.ObjectClassConstraint,
                                    objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
                                  ),
                                  Rdfs.Label -> Predicate(
                                    predicateIri = Rdfs.Label,
                                    objects = Seq(
                                      StringLiteralV2.from("has interesting thing", EN),
                                    ),
                                  ),
                                  Rdfs.Comment -> Predicate(
                                    predicateIri = Rdfs.Comment,
                                    objects = Seq(
                                      StringLiteralV2.from("an interesting Thing", EN),
                                    ),
                                  ),
                                ),
                                subPropertyOf = Set(KnoraBase.HasLinkTo),
                              )
        createPropertyResponse <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        ontologyFromCreate                               = createPropertyResponse.ontology
        propertyFromCreate                               = ontologyFromCreate.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(createPropertyResponse)

        // Check that the link value property was created.
        linkValuePropIri       = propertyIri.toLinkValueProperty
        getPropertiesResponse <- getProperties(
                                   propertyIris = Set(linkValuePropIri),
                                   allLanguages = true,
                                   requestingUser = anythingAdminUser,
                                 )
        ontologyFromGetProperties         = getPropertiesResponse.ontology
        readPropertyInfoFromGetProperties = ontologyFromGetProperties.properties.values.head

        // Reload the ontology cache and see if we get the same result.
        _                                      <- ontologyCache(_.refreshCache())
        getPropertiesResponseAfterCacheRefresh <- getProperties(
                                                    propertyIris = Set(propertyIri),
                                                    allLanguages = true,
                                                    requestingUser = anythingAdminUser,
                                                  )
        ontologyAfterCacheRefresh = getPropertiesResponseAfterCacheRefresh.ontology
        propertyAfterCacheRefresh = ontologyAfterCacheRefresh.properties.values.head

        getLinkValuePropertiesResponse <-
          getProperties(
            propertyIris = Set(linkValuePropIri),
            allLanguages = true,
            requestingUser = anythingAdminUser,
          )
        ontologyFromLinkValue           = getLinkValuePropertiesResponse.ontology
        linkValueProperty: PropertyInfo = ontologyFromLinkValue.properties.values.head
      } yield assertTrue(
        metadataResponse.size == 3,
        propertyFromCreate.isLinkProp,
        !propertyFromCreate.isLinkValueProp,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        ontologyFromCreate.properties(propertyIri).definition == propertyInfoContent,
        ontologyFromGetProperties.properties.size == 1,
        readPropertyInfoFromGetProperties.definition.propertyIri == linkValuePropIri,
        !readPropertyInfoFromGetProperties.isLinkProp,
        readPropertyInfoFromGetProperties.isLinkValueProp,
        ontologyAfterCacheRefresh.properties.size == 1,
        propertyAfterCacheRefresh.isLinkProp,
        !propertyAfterCacheRefresh.isLinkValueProp,
        propertyAfterCacheRefresh.definition == propertyInfoContent,
        ontologyFromLinkValue.properties.size == 1,
        linkValueProperty.definition.propertyIri == linkValuePropIri,
        !linkValueProperty.isLinkProp,
        linkValueProperty.isLinkValueProp,
      )
    },
    test(
      "create a subproperty of an existing custom link property and add it to a resource class, check if the correct link and link value properties were added to the class",
    ) {
      for {
        metadataResponse <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        _                 = self.freetestLastModDate.updateFrom(metadataResponse, freeTestOntologyIri)
        // Create class freetest:ComicBook which is a subclass of freetest:Book
        comicBookClassIri         = freeTestOntologyIri.classIri("ComicBook")
        comicBookClassInfoContent = ClassDefinition(
                                      classIri = comicBookClassIri,
                                      predicates = Map(
                                        Rdf.Type -> Predicate(
                                          predicateIri = Rdf.Type,
                                          objects = Seq(IriObject(Owl.Class)),
                                        ),
                                        Rdfs.Label -> Predicate(
                                          predicateIri = Rdfs.Label,
                                          objects = Seq(StringLiteralV2.from("Comic Book", EN)),
                                        ),
                                        Rdfs.Comment -> Predicate(
                                          predicateIri = Rdfs.Comment,
                                          objects = Seq(StringLiteralV2.from("A comic book", EN)),
                                        ),
                                      ),
                                      directCardinalities = Map(),
                                      subClassOf = Set(freeTestOntologyIri.classIri("Book")),
                                    )
        createReq =
          CreateClassRequestV2(comicBookClassInfoContent, self.freetestLastModDate, randomUUID)
        createClassResponse                             <- asAnythingAdmin(_.createClass(createReq, _))
        (oldFreetestLastModDate, newFreetestLastModDate) = freetestLastModDate.updateFrom(createClassResponse)
        // Create class freetest:ComicAuthor which is a subclass of freetest:Author
        comicAuthorClassIri         = freeTestOntologyIri.classIri("ComicAuthor")
        comicAuthorClassInfoContent = ClassDefinition(
                                        classIri = comicAuthorClassIri,
                                        predicates = Map(
                                          Rdf.Type -> Predicate(
                                            predicateIri = Rdf.Type,
                                            objects = Seq(IriObject(Owl.Class)),
                                          ),
                                          Rdfs.Label -> Predicate(
                                            predicateIri = Rdfs.Label,
                                            objects = Seq(StringLiteralV2.from("Comic Author", EN)),
                                          ),
                                          Rdfs.Comment -> Predicate(
                                            predicateIri = Rdfs.Comment,
                                            objects = Seq(StringLiteralV2.from("A comic author", EN)),
                                          ),
                                        ),
                                        directCardinalities = Map(),
                                        subClassOf = Set(freeTestOntologyIri.classIri("Author")),
                                      )
        createSubClassReq =
          CreateClassRequestV2(comicAuthorClassInfoContent, self.freetestLastModDate, randomUUID)
        createSubclassResponse                                                          <- asAnythingAdmin(_.createClass(createSubClassReq, _))
        (oldLastModDateFromSubclassCreation, newFreetestLastModDateFromSubclassCreation) =
          freetestLastModDate.updateFrom(createSubclassResponse)
        // Create property freetest:hasComicBookAuthor which is a subproperty of freetest:hasAuthor and links freetest:ComicBook and freetest:ComicAuthor
        comicAuthorPropertyIri         = freeTestOntologyIri.propertyIri("hasComicAuthor")
        comicAuthorPropertyInfoContent = PropertyDefinition(
                                           propertyIri = comicAuthorPropertyIri,
                                           predicates = Map(
                                             Rdf.Type -> Predicate(
                                               predicateIri = Rdf.Type,
                                               objects = Seq(IriObject(Owl.ObjectProperty)),
                                             ),
                                             KnoraBase.SubjectClassConstraint -> Predicate(
                                               predicateIri = KnoraBase.SubjectClassConstraint,
                                               objects = Seq(IriObject(freeTestOntologyIri.classIri("ComicBook"))),
                                             ),
                                             KnoraBase.ObjectClassConstraint -> Predicate(
                                               predicateIri = KnoraBase.ObjectClassConstraint,
                                               objects = Seq(
                                                 IriObject(freeTestOntologyIri.classIri("ComicAuthor")),
                                               ),
                                             ),
                                             Rdfs.Label -> Predicate(
                                               predicateIri = Rdfs.Label,
                                               objects = Seq(
                                                 StringLiteralV2.from("Comic author", EN),
                                               ),
                                             ),
                                             Rdfs.Comment -> Predicate(
                                               predicateIri = Rdfs.Comment,
                                               objects = Seq(
                                                 StringLiteralV2.from("A comic author of a comic book", EN),
                                               ),
                                             ),
                                           ),
                                           subPropertyOf = Set(freeTestOntologyIri.propertyIri("hasAuthor")),
                                         )
        createPropertyResponse <-
          asAnythingAdmin(_.createProperty(comicAuthorPropertyInfoContent, freetestLastModDate, randomUUID, _))
        createPropertyOntology                                            = createPropertyResponse.ontology
        comicAuthorProperty                                               = createPropertyOntology.properties(comicAuthorPropertyIri)
        (lastModDateBeforePropertyCreate, lastModDateAfterPropertyCreate) =
          freetestLastModDate.updateFrom(createPropertyResponse)

        // Add new subproperty freetest:hasComicBookAuthor to class freetest:ComicBook
        msg <-
          asAnythingAdmin(
            _.addCardinalitiesToClass(
              AddCardinalitiesToClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = freeTestOntologyIri.classIri("ComicBook"),
                  directCardinalities = Map(
                    freeTestOntologyIri.propertyIri("hasComicAuthor") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = freetestLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        comicBookClass      = msg.ontology.classes(freeTestOntologyIri.classIri("ComicBook"))
        linkProperties      = comicBookClass.linkProperties
        linkValueProperties = comicBookClass.linkValueProperties

        (lastModDateBeforeSubProperty, lastModDateAfterSubProperty) = self.freetestLastModDate.updateFrom(msg)

        // Verify the cardinality of the new property and its link value where created in the subclass
        queryResult <-
          triplestoreService(_.query(Select("""
                                              |PREFIX rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                                              |PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                                              |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                                              |PREFIX freetest: <http://www.knora.org/ontology/0001/freetest#>
                                              |
                                              |SELECT ?property ?maxCardinality
                                              |WHERE {
                                              |  freetest:ComicBook rdfs:subClassOf ?restriction .
                                              |  ?restriction rdf:type owl:Restriction .
                                              |  ?restriction owl:onProperty ?property .
                                              |  ?restriction owl:maxCardinality ?maxCardinality .
                                              |}""".stripMargin)))

      } yield assertTrue(
        metadataResponse.size == 3,
        newFreetestLastModDate.isAfter(oldFreetestLastModDate),
        newFreetestLastModDateFromSubclassCreation.isAfter(oldLastModDateFromSubclassCreation),
        comicAuthorProperty.isLinkProp,
        !comicAuthorProperty.isLinkValueProp,
        createPropertyOntology.properties(comicAuthorPropertyIri).definition == comicAuthorPropertyInfoContent,
        lastModDateAfterPropertyCreate.isAfter(lastModDateBeforePropertyCreate),
        linkProperties.contains(
          freeTestOntologyIri.propertyIri("hasComicAuthor"),
        ),
        linkValueProperties.contains(
          freeTestOntologyIri.propertyIri("hasComicAuthorValue"),
        ),
        !linkProperties.contains(
          freeTestOntologyIri.propertyIri("hasAuthor"),
        ),
        !linkValueProperties.contains(
          freeTestOntologyIri.propertyIri("hasAuthorValue"),
        ),
        lastModDateAfterSubProperty.isAfter(lastModDateBeforeSubProperty),
        queryResult.results.bindings.exists(row =>
          row.rowMap.get("property").contains("http://www.knora.org/ontology/0001/freetest#hasComicAuthor")
            && row.rowMap.get("maxCardinality").contains("1"),
        ),
        queryResult.results.bindings.exists(row =>
          row.rowMap.get("property").contains("http://www.knora.org/ontology/0001/freetest#hasComicAuthorValue")
            && row.rowMap.get("maxCardinality").contains("1"),
        ),
      )
    },
    test("not create a property without an rdf:type") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property with the wrong rdf:type") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property that already exists") {
      val propertyIri         = anythingOntologyIri.propertyIri("hasInteger")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("IntValue"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property with a nonexistent Knora superproperty") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("IntValue"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(anythingOntologyIri.propertyIri("nonexistentProperty")),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property that is not a subproperty of knora-api:hasValue or knora-api:hasLinkTo") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(ExternalIri.unsafeFrom("http://xmlns.com/foaf/0.1/name")),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property that is a subproperty of both knora-api:hasValue and knora-api:hasLinkTo") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(
          anythingOntologyIri.propertyIri("hasText"),
          anythingOntologyIri.propertyIri("hasOtherThing"),
        ),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property with a knora-base:subjectType that refers to a nonexistent class") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("NonexistentClass"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property with a knora-base:objectType that refers to a nonexistent class") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(
              IriObject(
                KnoraBase.Ontology.classIri("NonexistentClass"),
              ),
            ),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a subproperty of anything:hasInteger with a knora-base:subjectType of knora-api:Representation") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("Representation"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(anythingOntologyIri.propertyIri("hasInteger")),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a file value property") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("FileValue"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasFileValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not directly create a link value property") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.LinkValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasLinkToValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not directly create a property with a knora-api:objectType of knora-api:LinkValue") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.LinkValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property with a knora-api:objectType of xsd:string") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(Xsd.String)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a property whose object type is knora-api:StillImageFileValue") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("StillImageFileValue"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test(
      "not create a property whose object type is a Knora resource class if the property isn't a subproperty of knora-api:hasLinkValue",
    ) {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a link property whose object type is knora-api:TextValue") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasLinkTo),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a subproperty of anything:hasText with a knora-api:objectType of knora-api:IntegerValue") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.Ontology.classIri("IntValue"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(anythingOntologyIri.propertyIri("hasText")),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a subproperty of anything:hasBlueThing with a knora-api:objectType of anything:Thing") {
      val propertyIri         = anythingOntologyIri.propertyIri("wrongProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Thing"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(anythingOntologyIri.propertyIri("hasBlueThing")),
      )
      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test(
      "not allow a user to change the labels of a property with a grant for another project",
    ) {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("has name", EN),
        StringLiteralV2.from("a nom", FR),
        StringLiteralV2.from("hat Namen", DE),
      )
      val changeReq = ChangePropertyLabelsOrCommentsRequestV2(
        propertyIri,
        LabelOrComment.Label,
        newObjects,
        anythingLastModDate,
        randomUUID,
      )
      notAllowedWithGrantForAnotherProject(_.changePropertyLabelsOrComments(changeReq, _))
    },
    test("change the labels of a property") {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("has name", EN),
        StringLiteralV2.from("hat Namen", DE),
        StringLiteralV2.from("a nom", FR),
      )

      val changeReq =
        ChangePropertyLabelsOrCommentsRequestV2(
          propertyIri,
          LabelOrComment.Label,
          newObjects,
          anythingLastModDate,
          randomUUID,
        )
      for {
        msg                                             <- asAnythingAdmin(_.changePropertyLabelsOrComments(changeReq, _))
        externalOntology                                 = msg.ontology
        readPropertyInfo                                 = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        readPropertyInfo.definition.predicates(Rdfs.Label).objects == newObjects,
        externalOntology.properties.size == 1,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("change the labels of a property, submitting the same labels again") {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("has name", EN),
        StringLiteralV2.from("hat Namen", DE),
        StringLiteralV2.from("a nom", FR),
      )
      val changeReq = ChangePropertyLabelsOrCommentsRequestV2(
        propertyIri,
        LabelOrComment.Label,
        newObjects,
        anythingLastModDate,
        randomUUID,
      )

      for {
        msg                                             <- asAnythingAdmin(_.changePropertyLabelsOrComments(changeReq, _))
        externalOntology                                 = msg.ontology
        readPropertyInfo                                 = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        readPropertyInfo.definition.predicates(Rdfs.Label).objects == newObjects,
        externalOntology.properties.size == 1,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "not allow a user to change the comments of a property with a grant for another project",
    ) {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("The name of a Thing", EN),
        StringLiteralV2.from(
          "Le nom d\\'une chose",
          FR,
        ), // This is SPARQL-escaped as it would be if taken from a JSON-LD request.
        StringLiteralV2.from("Der Name eines Dinges", DE),
      )

      val changeReq = ChangePropertyLabelsOrCommentsRequestV2(
        propertyIri,
        LabelOrComment.Comment,
        newObjects,
        anythingLastModDate,
        randomUUID,
      )
      notAllowedWithGrantForAnotherProject(_.changePropertyLabelsOrComments(changeReq, _))
    },
    test("change the comments of a property") {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("The name of a Thing", EN),
        StringLiteralV2.from("Der Name eines Dinges", DE),
        StringLiteralV2.from("Le nom d'une chose", FR),
      )

      for {
        msg <- asAnythingAdmin(
                 _.changePropertyLabelsOrComments(
                   ChangePropertyLabelsOrCommentsRequestV2(
                     propertyIri,
                     LabelOrComment.Comment,
                     newObjects,
                     anythingLastModDate,
                     randomUUID,
                   ),
                   _,
                 ),
               )
        externalOntology                                 = msg.ontology
        readPropertyInfo                                 = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        externalOntology.properties.size == 1,
        readPropertyInfo.definition.predicates(Rdfs.Comment).objects == newObjects,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("change the comments of a property, submitting the same comments again") {
      val propertyIri = anythingOntologyIri.propertyIri("hasName")
      val newObjects  = Seq(
        StringLiteralV2.from("The name of a Thing", EN),
        StringLiteralV2.from("Der Name eines Dinges", DE),
        StringLiteralV2.from("Le nom d'une chose", FR),
      )

      val changeReq = ChangePropertyLabelsOrCommentsRequestV2(
        propertyIri,
        LabelOrComment.Comment,
        newObjects,
        anythingLastModDate,
        randomUUID,
      )
      for {
        msg                                             <- asAnythingAdmin(_.changePropertyLabelsOrComments(changeReq, _))
        externalOntology                                 = msg.ontology
        readPropertyInfo                                 = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        readPropertyInfo.definition.predicates(Rdfs.Comment).objects == newObjects,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the comment of a property that has a comment") {
      val propertyIri = freeTestOntologyIri.propertyIri("hasPropertyWithComment")
      for {
        msg <-
          asAnythingAdmin(_.deletePropertyComment(propertyIri, freetestLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        readPropertyInfo                                 = externalOntology.properties(propertyIri)
        (oldFreeTestLastModDate, newFreeTestLastModDate) = self.freetestLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        !readPropertyInfo.definition.predicates.contains(Rdfs.Comment),
        newFreeTestLastModDate.isAfter(oldFreeTestLastModDate),
      )
    },
    test("not update the ontology when trying to delete a comment of a property that has no comment") {
      val propertyIri = freeTestOntologyIri.propertyIri("hasPropertyWithoutComment")
      for {
        msg <-
          asAnythingAdmin(_.deletePropertyComment(propertyIri, freetestLastModDate, randomUUID, _))
        externalOntology                            = msg.ontology
        readPropertyInfo                            = externalOntology.properties(propertyIri)
        (oldFreeTestModDate, newFreeTestLatModDate) = self.freetestLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        !readPropertyInfo.definition.predicates.contains(Rdfs.Comment),
        // the ontology was not changed and thus should not have a new last modification date
        oldFreeTestModDate == newFreeTestLatModDate,
      )
    },
    test("delete the comment of a class that has a comment") {
      val classIri = freeTestOntologyIri.classIri("BookWithComment")
      for {
        msg                                             <- asAnythingAdmin(_.deleteClassComment(classIri, freetestLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldFreeTestLastModDate, newFreeTestLastModDate) = self.freetestLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        !readClassInfo.definition.predicates.contains(Rdfs.Comment),
        newFreeTestLastModDate.isAfter(oldFreeTestLastModDate),
      )
    },
    test("not update the ontology when trying to delete a comment of a class that has no comment") {
      val classIri = freeTestOntologyIri.classIri("BookWithoutComment")
      for {
        msg                                             <- asAnythingAdmin(_.deleteClassComment(classIri, freetestLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldFreeTestLastModDate, newFreeTestLastModDate) = self.freetestLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        !readClassInfo.definition.predicates.contains(Rdfs.Comment),
        // the ontology was not changed and thus should not have a new last modification date
        newFreeTestLastModDate == oldFreeTestLastModDate,
      )
    },
    test("delete the comment of a link property and remove the comment of the link value property as well") {
      val linkPropertyIri = freeTestOntologyIri.propertyIri("hasLinkPropertyWithComment")
      val linkValueIri    = linkPropertyIri.toLinkValueProperty

      for {
        // delete the comment of the link property
        msg                                             <- asAnythingAdmin(_.deletePropertyComment(linkPropertyIri, freetestLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        propertyReadPropertyInfo                         = externalOntology.properties(linkPropertyIri)
        (oldFreeTestLastModDate, newFreeTestLastModDate) = self.freetestLastModDate.updateFrom(msg)
        // check that the comment of the link value property was deleted as well
        getPropertiesResponse <- getProperties(
                                   propertyIris = Set(linkValueIri),
                                   allLanguages = true,
                                   requestingUser = anythingAdminUser,
                                 )
        ontologyFromGetProperties = getPropertiesResponse.ontology
        linkValueReadPropertyInfo = ontologyFromGetProperties.properties(linkValueIri)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        newFreeTestLastModDate.isAfter(oldFreeTestLastModDate),
        !propertyReadPropertyInfo.definition.predicates.contains(Rdfs.Comment),
        !linkValueReadPropertyInfo.definition.predicates.contains(Rdfs.Comment),
      )
    },
    test("not allow a user to create a class with a grant for another project") {
      val classIri         = anythingOntologyIri.classIri("WildThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("wild thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A thing that is wild", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName")    -> KnoraCardinalityInfo(ZeroOrOne),
          anythingOntologyIri.propertyIri("hasInteger") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(20),
          ),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )

      notAllowedWithGrantForAnotherProject(
        _.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _),
      )
    },
    test("not allow a user to create a class with cardinalities both on property P and on a subproperty of P") {
      val classIri         = anythingOntologyIri.classIri("InvalidThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("invalid thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A thing that is invalid", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasOtherThing") -> KnoraCardinalityInfo(ExactlyOne),
          anythingOntologyIri.propertyIri("hasBlueThing")  -> KnoraCardinalityInfo(
            cardinality = ExactlyOne,
          ),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not allow the user to submit a direct cardinality on anything:hasInterestingThingValue") {
      val classIri         = anythingOntologyIri.classIri("WildThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("wild thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A thing that is wild", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasInterestingThingValue") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class if rdfs:label is missing") {
      val invalid =
        validClassInfoContentV2.copy(predicates = validClassInfoContentV2.predicates - Rdfs.Label)
      val req = CreateClassRequestV2(invalid, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.createClass(req, _)).exit.map(actual =>
        assert(actual)(failsWithMessageEqualTo[BadRequestException](s"Missing ${Rdfs.Label}")),
      )
    },
    test("not create a class if rdfs:label does not have a language code") {
      val invalid: ClassDefinition =
        validClassInfoContentV2.copy(predicates =
          validClassInfoContentV2.predicates.updated(
            Rdfs.Label,
            Predicate(
              Rdfs.Label,
              Seq(StringLiteralV2.unsafeFrom("without language code", None)),
            ),
          ),
        )
      val req = CreateClassRequestV2(invalid, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.createClass(req, _)).exit.map(actual =>
        assert(actual)(
          failsWithMessageEqualTo[BadRequestException](
            s"All values of ${Rdfs.Label} must be string literals with a language code",
          ),
        ),
      )
    },
    test("not create a class if rdfs:comment does not have a language code") {
      val invalid: ClassDefinition =
        validClassInfoContentV2.copy(predicates =
          validClassInfoContentV2.predicates.updated(
            Rdfs.Comment,
            Predicate(
              Rdfs.Comment,
              Seq(StringLiteralV2.unsafeFrom("without language code", None)),
            ),
          ),
        )
      val req = CreateClassRequestV2(invalid, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.createClass(req, _)).exit.map(actual =>
        assert(actual)(
          failsWithMessageEqualTo[BadRequestException](
            s"All values of ${Rdfs.Comment} must be string literals with a language code",
          ),
        ),
      )
    },
    test(
      "create a class anything:CardinalityThing with cardinalities on anything:hasInterestingThing and anything:hasInterestingThingValue",
    ) {
      val classIri         = anythingOntologyIri.classIri("CardinalityThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("thing with cardinalities", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A thing that has cardinalities", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasInterestingThing") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )
      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        Set(
          anythingOntologyIri.propertyIri("hasInterestingThing"),
          anythingOntologyIri.propertyIri("hasInterestingThingValue"),
        ).subsetOf(resourcePropertiesOf(readClassInfo)),
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "create classes anything:wholeThing and anything:partThing with a isPartOf relation and its corresponding value property",
    ) {
      // Create class partThing
      val partThingClassIri = anythingOntologyIri.classIri("partThing")
      val partThing         = ClassDefinition(
        classIri = partThingClassIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("Thing as part", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Thing that is part of something else", EN)),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
      )

      val createPartThingClassReq = CreateClassRequestV2(partThing, anythingLastModDate, randomUUID)
      for {
        msg   <- asAnythingAdmin(_.createClass(createPartThingClassReq, _))
        (_, _) = self.anythingLastModDate.updateFrom(msg)
        // Create class wholeThing
        wholeThingClassIri         = anythingOntologyIri.classIri("wholeThing")
        wholeThingClassInfoContent = ClassDefinition(
                                       classIri = wholeThingClassIri,
                                       predicates = Map(
                                         Rdf.Type -> Predicate(
                                           predicateIri = Rdf.Type,
                                           objects = Seq(IriObject(Owl.Class)),
                                         ),
                                         Rdfs.Label -> Predicate(
                                           predicateIri = Rdfs.Label,
                                           objects = Seq(StringLiteralV2.from("Thing as a whole", EN)),
                                         ),
                                         Rdfs.Comment -> Predicate(
                                           predicateIri = Rdfs.Comment,
                                           objects = Seq(StringLiteralV2.from("A thing that has multiple parts", EN)),
                                         ),
                                       ),
                                       subClassOf = Set(KnoraBase.Resource),
                                     )
        createWholeThingClassReq =
          CreateClassRequestV2(wholeThingClassInfoContent, anythingLastModDate, randomUUID)
        createWholeThingClassResponse <- asAnythingAdmin(_.createClass(createWholeThingClassReq, _))
        (_, _)                         = self.anythingLastModDate.updateFrom(createWholeThingClassResponse)

        // Create property partOf with subject partThing and object wholeThing
        partOfPropertyIri         = anythingOntologyIri.propertyIri("partOf")
        partOfPropertyInfoContent = PropertyDefinition(
                                      propertyIri = partOfPropertyIri,
                                      predicates = Map(
                                        Rdf.Type -> Predicate(
                                          predicateIri = Rdf.Type,
                                          objects = Seq(IriObject(Owl.ObjectProperty)),
                                        ),
                                        KnoraBase.SubjectClassConstraint -> Predicate(
                                          predicateIri = KnoraBase.SubjectClassConstraint,
                                          objects = Seq(IriObject(anythingOntologyIri.classIri("partThing"))),
                                        ),
                                        KnoraBase.ObjectClassConstraint -> Predicate(
                                          predicateIri = KnoraBase.ObjectClassConstraint,
                                          objects = Seq(IriObject(anythingOntologyIri.classIri("wholeThing"))),
                                        ),
                                        Rdfs.Label -> Predicate(
                                          predicateIri = Rdfs.Label,
                                          objects = Seq(
                                            StringLiteralV2.from("is part of", EN),
                                            StringLiteralV2.from("ist Teil von", DE),
                                          ),
                                        ),
                                        Rdfs.Comment -> Predicate(
                                          predicateIri = Rdfs.Comment,
                                          objects = Seq(
                                            StringLiteralV2.from("Represents a part of a whole relation", EN),
                                            StringLiteralV2.from("Repräsentiert eine Teil-Ganzes-Beziehung", DE),
                                          ),
                                        ),
                                        SalsahGui.GuiElementProp -> Predicate(
                                          predicateIri = SalsahGui.GuiElementProp,
                                          objects = Seq(
                                            IriObject(
                                              SalsahGui.Ontology.individualIri("Searchbox"),
                                            ),
                                          ),
                                        ),
                                      ),
                                      subPropertyOf = Set(KnoraBase.IsPartOf),
                                    )

        createPropertyPartOfResponse <-
          asAnythingAdmin(_.createProperty(partOfPropertyInfoContent, anythingLastModDate, randomUUID, _))
        (lastModDateBeforeCreatePropertyPartOf, lastModDateAfterCreatePropertyPartOf) =
          self.anythingLastModDate.updateFrom(createPropertyPartOfResponse)
        ontologyFromCreatePropertyPartOf = createPropertyPartOfResponse.ontology
        propertyPartOf                   = ontologyFromCreatePropertyPartOf.properties(partOfPropertyIri)

        // Check that the corresponding partOfValue was created
        partOfValuePropertyIri = anythingOntologyIri.propertyIri("partOfValue")
        propertyReadResponse  <-
          getProperties(Set(partOfValuePropertyIri), true, anythingAdminUser)
        ontologyFromPropertyRead = propertyReadResponse.ontology
        propertyFromPropertyRead = ontologyFromPropertyRead.properties(partOfValuePropertyIri)
      } yield assertTrue(
        ontologyFromCreatePropertyPartOf.properties.size == 1,
        // check that partOf is a subproperty of knora-api:isPartOf
        propertyPartOf.definition.subPropertyOf.contains(KnoraBase.IsPartOf),
        lastModDateAfterCreatePropertyPartOf.isAfter(lastModDateBeforeCreatePropertyPartOf),
        ontologyFromPropertyRead.properties.size == 1,
        // check that partOfValue is a subproperty of knora-api:isPartOfValue
        propertyFromPropertyRead.definition.subPropertyOf.contains(KnoraBase.IsPartOfValue),
      )
    },
    test("change the metadata of the 'anything' ontology") {
      val newLabel = "The modified anything ontology"
      for {
        response <-
          asAnythingAdmin(
            _.changeOntologyMetadata(anythingOntologyIri, Some(newLabel), None, anythingLastModDate, randomUUID, _),
          )
        metadata                                         = response
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        metadata.ontologyIri == anythingOntologyIri,
        metadata.label.contains(newLabel),
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the class anything:CardinalityThing") {
      val classIri = anythingOntologyIri.classIri("CardinalityThing")
      for {
        response <-
          asAnythingAdmin(
            _.deleteClass(classIri = classIri, lastModificationDate = anythingLastModDate, apiRequestID = randomUUID, _),
          )
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test(
      "create a class anything:WildThing that is a subclass of anything:Thing, with a direct cardinality for anything:hasName, overriding the cardinality for anything:hasInteger",
    ) {
      val classIri         = anythingOntologyIri.classIri("WildThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("wild thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A thing that is wild", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName")    -> KnoraCardinalityInfo(ZeroOrOne),
          anythingOntologyIri.propertyIri("hasInteger") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(20),
          ),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )
      val expectedProperties: Set[PropertyRef] = Set(
        anythingHasBoolean,
        anythingHasColor,
        anythingHasDate,
        anythingHasDecimal,
        anythingHasGeometry,
        anythingHasGeolocation,
        anythingHasGeoname,
        anythingHasInteger,
        anythingHasInterval,
        anythingHasListItem,
        anythingHasName,
        anythingHasOtherListItem,
        anythingHasOtherThing,
        anythingHasOtherThingValue,
        anythingHasRegionPreview,
        anythingHasRichtext,
        anythingHasText,
        anythingHasThingDocument,
        anythingHasThingDocumentValue,
        anythingHasThingPicture,
        anythingHasThingPictureValue,
        anythingHasTimeStamp,
        anythingHasUri,
        anythingIsPartOfOtherThing,
        anythingIsPartOfOtherThingValue,
        anythingHasStandoffLinkTo,
        knoraApiHasDescription,
        anythingHasStandoffLinkToValue,
      )
      val expectedAllBaseClasses: Seq[ClassRef] = Seq(
        anythingOntologyIri.classIri("WildThing"),
        anythingThing,
        KnoraBase.Resource,
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.allBaseClasses == expectedAllBaseClasses,
        readClassInfo.definition == classInfoContent,
        !readClassInfo.inheritedCardinalities.keySet.contains(anythingHasInteger),
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("not allow inherited property to be deleted on subclass") {
      val classIri         = anythingOntologyIri.classIri("SubThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("sub thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("A subclass thing of thing", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )
      val expectedProperties: Set[PropertyRef] = Set(
        anythingHasBoolean,
        anythingHasColor,
        anythingHasDate,
        anythingHasDecimal,
        anythingHasGeometry,
        anythingHasGeolocation,
        anythingHasGeoname,
        anythingHasInteger,
        anythingHasInterval,
        anythingHasListItem,
        anythingHasName,
        anythingHasOtherListItem,
        anythingHasOtherThing,
        anythingHasOtherThingValue,
        anythingHasRegionPreview,
        anythingHasRichtext,
        anythingHasText,
        anythingHasThingDocument,
        anythingHasThingDocumentValue,
        anythingHasThingPicture,
        anythingHasThingPictureValue,
        anythingHasTimeStamp,
        anythingHasUri,
        anythingIsPartOfOtherThing,
        anythingIsPartOfOtherThingValue,
        anythingHasStandoffLinkTo,
        knoraApiHasDescription,
        anythingHasStandoffLinkToValue,
      )
      val expectedAllBaseClasses: Seq[ClassRef] = Seq(
        anythingOntologyIri.classIri("SubThing"),
        anythingThing,
        KnoraBase.Resource,
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        readClassInfo                                    = msg.ontology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
        classInfoContentWithCardinalityToDeleteDontAllow =
          ClassDefinition(
            classIri = classIri,
            predicates = Map(
              Rdf.Type -> Predicate(
                predicateIri = Rdf.Type,
                objects = Seq(IriObject(Owl.Class)),
              ),
              Rdfs.Label -> Predicate(
                predicateIri = Rdfs.Label,
                objects = Seq(StringLiteralV2.from("sub thing", EN)),
              ),
              Rdfs.Comment -> Predicate(
                predicateIri = Rdfs.Comment,
                objects = Seq(StringLiteralV2.from("A subclass thing of thing", EN)),
              ),
            ),
            directCardinalities = Map(
              anythingOntologyIri.propertyIri("hasInteger") -> KnoraCardinalityInfo(ZeroOrOne),
            ),
            subClassOf = Set(anythingOntologyIri.classIri("Thing")),
          )
        canDeleteResponse <- asAnythingAdmin(
                               _.canDeleteCardinalitiesFromClass(
                                 CanDeleteCardinalitiesFromClassRequestV2(
                                   classDefinition = classInfoContentWithCardinalityToDeleteDontAllow,
                                   lastModificationDate = anythingLastModDate,
                                   apiRequestID = randomUUID,
                                 ),
                                 _,
                               ),
                             )
      } yield assertTrue(
        readClassInfo.allBaseClasses == expectedAllBaseClasses,
        readClassInfo.definition == classInfoContent,
        readClassInfo.inheritedCardinalities.keySet.contains(anythingHasInteger),
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        !canDeleteResponse.canDo.value,
      )
    },
    test("allow direct property to be deleted on subclass") {
      val classIri         = anythingOntologyIri.classIri("OtherSubThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("other sub thing", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Another subclass thing of thing", EN)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )
      val expectedProperties: Set[PropertyRef] = Set(
        anythingHasBoolean,
        anythingHasColor,
        anythingHasDate,
        anythingHasDecimal,
        anythingHasGeometry,
        anythingHasGeolocation,
        anythingHasGeoname,
        anythingHasInteger,
        anythingHasInterval,
        anythingHasListItem,
        anythingHasName,
        anythingHasOtherListItem,
        anythingHasOtherThing,
        anythingHasOtherThingValue,
        anythingHasRegionPreview,
        anythingHasRichtext,
        anythingHasText,
        anythingHasThingDocument,
        anythingHasThingDocumentValue,
        anythingHasThingPicture,
        anythingHasThingPictureValue,
        anythingHasTimeStamp,
        anythingHasUri,
        anythingIsPartOfOtherThing,
        anythingIsPartOfOtherThingValue,
        anythingHasStandoffLinkTo,
        knoraApiHasDescription,
        anythingHasStandoffLinkToValue,
      )
      val expectedAllBaseClasses: Seq[ClassRef] = Seq(
        anythingOntologyIri.classIri("OtherSubThing"),
        anythingThing,
        KnoraBase.Resource,
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
        readClassInfo                                    = msg.ontology.classes(classIri)

        classInfoContentWithCardinalityToDeleteAllow =
          ClassDefinition(
            classIri = classIri,
            predicates = Map(
              Rdf.Type -> Predicate(
                predicateIri = Rdf.Type,
                objects = Seq(IriObject(Owl.Class)),
              ),
              Rdfs.Label -> Predicate(
                predicateIri = Rdfs.Label,
                objects = Seq(StringLiteralV2.from("other sub thing", EN)),
              ),
              Rdfs.Comment -> Predicate(
                predicateIri = Rdfs.Comment,
                objects = Seq(StringLiteralV2.from("Another subclass thing of thing", EN)),
              ),
            ),
            directCardinalities = Map(
              anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne),
            ),
            subClassOf = Set(anythingOntologyIri.classIri("Thing")),
          )
        canDeleteResponse <-
          asAnythingAdmin(
            _.canDeleteCardinalitiesFromClass(
              CanDeleteCardinalitiesFromClassRequestV2(
                classDefinition = classInfoContentWithCardinalityToDeleteAllow,
                lastModificationDate = anythingLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
      } yield assertTrue(
        readClassInfo.allBaseClasses == expectedAllBaseClasses,
        readClassInfo.definition == classInfoContent,
        !readClassInfo.inheritedCardinalities.keySet.contains(anythingHasName),
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        canDeleteResponse.canDo.value,
      )
    },
    test("create a class anything:Nothing with no properties") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("nothing", EN),
              StringLiteralV2.from("Nichts", DE),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("Represents nothing", EN),
              StringLiteralV2.from("Stellt nichts dar", DE),
            ),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
      )
      val expectedProperties = Set(
        anythingHasStandoffLinkTo,
        knoraApiHasDescription,
        anythingHasStandoffLinkToValue,
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition == classInfoContent,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "not allow a user to change the labels of a class with a grant for another project",
    ) {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("nothing", EN),
        StringLiteralV2.from("rien", FR),
      )
      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Label,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )
      notAllowedWithGrantForAnotherProject(_.changeClassLabelsOrComments(changeReq, _))
    },
    test("change the labels of a class") {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("nothing", EN),
        StringLiteralV2.from("rien", FR),
      )

      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Label,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )
      for {
        response                                        <- asAnythingAdmin(_.changeClassLabelsOrComments(changeReq, _))
        externalOntology                                 = response.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.predicates(Rdfs.Label).objects == newObjects,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("change the labels of a class, submitting the same labels again") {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("nothing", EN),
        StringLiteralV2.from("rien", FR),
      )
      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Label,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )

      for {
        response                                        <- asAnythingAdmin(_.changeClassLabelsOrComments(changeReq, _))
        externalOntology                                 = response.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.predicates(Rdfs.Label).objects == newObjects,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "not allow a user to change the comments of a class with a grant for another project",
    ) {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("Represents nothing", EN),
        StringLiteralV2.from("ne représente rien", FR),
      )
      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Comment,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )
      notAllowedWithGrantForAnotherProject(_.changeClassLabelsOrComments(changeReq, _))
    },
    test("change the comments of a class") {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("Represents nothing", EN),
        StringLiteralV2.from("ne représente rien", FR),
      )
      // Make an unescaped copy of the new comments, because this is how we will receive them in the API response.
      val newObjectsUnescaped = newObjects.map { lit =>
        StringLiteralV2.from(Iri.fromSparqlEncodedString(lit.value), lit.language)
      }
      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Comment,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )

      for {
        response                                <- asAnythingAdmin(_.changeClassLabelsOrComments(changeReq, _))
        externalOntology                         = response.ontology
        readClassInfo                            = externalOntology.classes(classIri)
        (oldLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.predicates(Rdfs.Comment).objects == newObjectsUnescaped,
        newAnythingLastModDate.isAfter(oldLastModDate),
      )
    },
    test("change the comments of a class, submitting the same comments again") {
      val classIri   = anythingOntologyIri.classIri("Nothing")
      val newObjects = Seq(
        StringLiteralV2.from("Represents nothing", EN),
        StringLiteralV2.from("ne représente rien", FR),
      )
      // Make an unescaped copy of the new comments, because this is how we will receive them in the API response.
      val newObjectsUnescaped = newObjects.map { lit =>
        StringLiteralV2.from(Iri.fromSparqlEncodedString(lit.value), lit.language)
      }
      val changeReq = ChangeClassLabelsOrCommentsRequestV2(
        classIri = classIri,
        predicateToUpdate = LabelOrComment.Comment,
        newObjects = newObjects,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )

      for {
        response                                <- asAnythingAdmin(_.changeClassLabelsOrComments(changeReq, _))
        externalOntology                         = response.ontology
        readClassInfo                            = externalOntology.classes(classIri)
        (oldLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.predicates(Rdfs.Comment).objects == newObjectsUnescaped,
        newAnythingLastModDate.isAfter(oldLastModDate),
      )
    },
    test("not create a class with the wrong rdf:type") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class that already exists") {
      val classIri         = anythingOntologyIri.classIri("Thing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class with a nonexistent base class") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("NonexistentClass")),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class that is not a subclass of knora-api:Resource") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        subClassOf = Set(ExternalIri.unsafeFrom("http://xmlns.com/foaf/0.1/Person")),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class with a cardinality for a Knora property that doesn't exist") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        directCardinalities =
          Map(anythingOntologyIri.propertyIri("nonexistentProperty") -> KnoraCardinalityInfo(ZeroOrOne)),
        subClassOf = Set(KnoraBase.Resource),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[NotFoundException]))
    },
    test("not create a class that has a cardinality for anything:hasInteger but is not a subclass of anything:Thing") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        directCardinalities = Map(anythingOntologyIri.propertyIri("hasInteger") -> KnoraCardinalityInfo(ZeroOrOne)),
        subClassOf = Set(KnoraBase.Resource),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("create a subclass of anything:Thing that has cardinality 1 for anything:hasBoolean") {
      val classIri         = anythingOntologyIri.classIri("RestrictiveThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("restrictive thing", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("A more restrictive Thing", EN),
            ),
          ),
        ),
        directCardinalities = Map(anythingOntologyIri.propertyIri("hasBoolean") -> KnoraCardinalityInfo(ExactlyOne)),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition == classInfoContent,
        readClassInfo.allCardinalities(anythingOntologyIri.propertyIri("hasBoolean")).cardinality == ExactlyOne,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("not create a subclass of anything:Thing that has cardinality 0-n for anything:hasBoolean") {
      val classIri         = anythingOntologyIri.classIri("WrongClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        directCardinalities = Map(anythingOntologyIri.propertyIri("hasBoolean") -> KnoraCardinalityInfo(Unbounded)),
        subClassOf = Set(anythingOntologyIri.classIri("Thing")),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("reject a request to delete a link value property directly") {
      val hasInterestingThingValue = anythingOntologyIri.propertyIri("hasInterestingThingValue")
      asAnythingAdmin(
        _.deleteProperty(
          propertyIri = hasInterestingThingValue,
          lastModificationDate = anythingLastModDate,
          apiRequestID = randomUUID,
          _,
        ),
      ).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("delete a link property and automatically delete the corresponding link value property") {
      val linkPropIri = anythingOntologyIri.propertyIri("hasInterestingThing")

      for {
        msg                                             <- asAnythingAdmin(_.deleteProperty(linkPropIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
        // Reload the ontology cache and see if we get the same result.
        _ <- ontologyCache(_.refreshCache())
        // Check that both properties were deleted.
        exit            <- getProperties(Set(linkPropIri), true, anythingAdminUser).exit
        linkValuePropIri = linkPropIri.toLinkValueProperty
        exit2           <- getProperties(Set(linkValuePropIri), true, anythingAdminUser).exit
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate)) &&
        assert(exit)(failsWithA[NotFoundException]) &&
        assert(exit2)(failsWithA[NotFoundException])
    },
    test("not create a property if rdfs:label is missing") {
      val invalid = validPropertyInfo.copy(predicates = validPropertyInfo.predicates - Rdfs.Label)
      asAnythingAdmin(_.createProperty(invalid, anythingLastModDate, randomUUID, _)).exit.map(actual =>
        assert(actual)(failsWithMessageEqualTo[BadRequestException](s"Missing ${Rdfs.Label}")),
      )
    },
    test("not create a property if rdfs:label is missing a language") {
      val invalid =
        validPropertyInfo.copy(predicates =
          validPropertyInfo.predicates.updated(
            Rdfs.Label,
            Predicate(Rdfs.Label, List(StringLiteralV2.unsafeFrom("foo", None))),
          ),
        )
      asAnythingAdmin(_.createProperty(invalid, anythingLastModDate, randomUUID, _)).exit.map(actual =>
        assert(actual)(
          failsWithMessageEqualTo[BadRequestException](
            s"All values of ${Rdfs.Label} must be string literals with a language code",
          ),
        ),
      )
    },
    test("not create a property if rdfs:comment is missing a language") {
      val invalid =
        validPropertyInfo.copy(predicates =
          validPropertyInfo.predicates.updated(
            Rdfs.Comment,
            Predicate(Rdfs.Comment, List(StringLiteralV2.unsafeFrom("foo", None))),
          ),
        )
      asAnythingAdmin(_.createProperty(invalid, anythingLastModDate, randomUUID, _)).exit.map(actual =>
        assert(actual)(
          failsWithMessageEqualTo[BadRequestException](
            s"All values of ${Rdfs.Comment} must be string literals with a language code",
          ),
        ),
      )
    },
    suite("given a property that names a list")(
      suite("not create or change it if the list")(
        Seq(
          "does not exist"          -> "http://rdfh.ch/lists/0001/no-such-list",
          "is not a root node"      -> "http://rdfh.ch/lists/0001/treeList01",
          "is not a valid list IRI" -> "http://example.org/list",
        ).map { case (description, list) =>
          test(description) {
            for {
              created <- asAnythingAdmin(
                           _.createProperty(listProperty("hasNewListItem", list), anythingLastModDate, randomUUID, _),
                         ).exit
              changed <- asAnythingAdmin(_.changePropertyGuiElement(nameList("hasListItem", list), _)).exit
              message  = s"<$list> is not the root node of an existing list."
            } yield assert(created)(failsWithMessageEqualTo[BadRequestException](message)) &&
              assert(changed)(failsWithMessageEqualTo[BadRequestException](message))
          }
        }*,
      ),
      test("create it if the list belongs to another project, and change it to a list of its own") {
        for {
          _ <- ZIO.serviceWithZIO[TriplestoreService](
                 _.query(
                   Update(
                     sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                              |INSERT DATA {
                              |  GRAPH <http://www.knora.org/data/00FF/images> {
                              |    <http://rdfh.ch/lists/00FF/73d0ec0302> a knora-base:ListNode ;
                              |      knora-base:isRootNode true ;
                              |      knora-base:attachedToProject <http://rdfh.ch/projects/00FF> .
                              |  }
                              |}""".render,
                   ),
                 ),
               )
          created <- asAnythingAdmin(
                       _.createProperty(
                         listProperty("hasNewListItem", "http://rdfh.ch/lists/00FF/73d0ec0302"),
                         anythingLastModDate,
                         randomUUID,
                         _,
                       ),
                     )
          _        = self.anythingLastModDate.updateFrom(created)
          changed <- asAnythingAdmin(
                       _.changePropertyGuiElement(nameList("hasNewListItem", "http://rdfh.ch/lists/0001/treeList"), _),
                     )
          _        = self.anythingLastModDate.updateFrom(changed)
          deleted <-
            asAnythingAdmin(
              _.deleteProperty(anythingOntologyIri.propertyIri("hasNewListItem"), anythingLastModDate, randomUUID, _),
            )
          _ = self.anythingLastModDate.updateFrom(deleted)
        } yield assertTrue(
          changed.ontology.properties.head._2.definition.listRootNode.contains("http://rdfh.ch/lists/0001/treeList"),
        )
      },
    ),
    test("create a property anything:hasNothingness with knora-api:subjectType anything:Nothing") {
      val propertyIri         = anythingOntologyIri.propertyIri("hasNothingness")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Nothing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.BooleanValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("has nothingness", EN),
              StringLiteralV2.from("hat Nichtsein", DE),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("Indicates whether a Nothing has nothingness", EN),
              StringLiteralV2.from("Anzeigt, ob ein Nichts Nichtsein hat", DE),
            ),
          ),
          SalsahGui.GuiElementProp -> Predicate(
            predicateIri = SalsahGui.GuiElementProp,
            objects = Seq(IriObject(SalsahGui.Ontology.individualIri("Checkbox"))),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )

      for {
        msg <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        property.definition == propertyInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("change the salsah-gui:guiElement and salsah-gui:guiAttribute of anything:hasNothingness") {
      val propertyIri = anythingOntologyIri.propertyIri("hasNothingness")
      val guiElement  =
        Schema.GuiElement
          .make("http://www.knora.org/ontology/salsah-gui#SimpleText")
          .fold(e => throw e.head, v => Some(v))
      val guiAttributes = Set("size=80").map(Schema.GuiAttribute.unsafeFrom)
      val guiObject     = Schema.GuiObject.unsafeFrom(guiAttributes, guiElement)

      val changeReq = ChangePropertyGuiElementRequest(
        propertyIri = propertyIri,
        newGuiObject = guiObject,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )
      for {
        response        <- asAnythingAdmin(_.changePropertyGuiElement(changeReq, _))
        externalOntology = response.ontology
        property         = externalOntology.properties(propertyIri)
        // Check that the salsah-gui:guiElement from the message is as expected
        guiElementPropComplex = property.definition.predicates(
                                  SalsahGui.GuiElementProp,
                                )
        guiElementPropComplexExpected = Predicate(
                                          predicateIri = SalsahGui.GuiElementProp,
                                          objects = Seq(
                                            IriObject(
                                              SalsahGui.Ontology.individualIri("SimpleText"),
                                            ),
                                          ),
                                        )
        guiAttributeComplex         = property.definition.predicates(SalsahGui.GuiAttribute)
        guiAttributeComplexExpected = Predicate(
                                        predicateIri = SalsahGui.GuiAttribute,
                                        objects = Seq(StringLiteralV2.from("size=80")),
                                      )
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        guiElementPropComplex == guiElementPropComplexExpected,
        guiAttributeComplex == guiAttributeComplexExpected,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the salsah-gui:guiElement and salsah-gui:guiAttribute of anything:hasNothingness") {
      val propertyIri                             = anythingOntologyIri.propertyIri("hasNothingness")
      val guiElement                              = None
      val guiAttributes: Set[Schema.GuiAttribute] = Set.empty
      val guiObject                               = Schema.GuiObject.unsafeFrom(guiAttributes, guiElement)
      val changeReq                               = ChangePropertyGuiElementRequest(
        propertyIri = propertyIri,
        newGuiObject = guiObject,
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )

      for {
        response                                        <- asAnythingAdmin(_.changePropertyGuiElement(changeReq, _))
        externalOntology                                 = response.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        !property.definition.predicates.contains(SalsahGui.GuiElementProp),
        !property.definition.predicates.contains(SalsahGui.GuiAttribute),
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("not create a property called anything:Thing, because that IRI is already used for a class") {
      val propertyIri         = anythingOntologyIri.propertyIri("Thing")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Nothing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.BooleanValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )

      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class called anything:hasNothingness, because that IRI is already used for a property") {
      val classIri         = anythingOntologyIri.classIri("hasNothingness")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("wrong class", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid class definition", EN),
            ),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
      )

      asAnythingAdmin(_.createClass(CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID), _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("create a class anything:Void as a subclass of anything:Nothing") {
      val classIri         = anythingOntologyIri.classIri("Void")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("void", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents a void", EN)),
          ),
        ),
        subClassOf = Set(anythingOntologyIri.classIri("Nothing")),
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition == classInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("add a cardinality=1 to the class anything:Nothing which has a subclass") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(ExactlyOne),
        ),
      )

      val addReq =
        AddCardinalitiesToClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.addCardinalitiesToClass(addReq, _))
        externalOntology                                 = msg.ontology
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)

        deleteReq = DeleteCardinalitiesFromClassRequestV2(
                      classDefinition = classInfoContent,
                      lastModificationDate = anythingLastModDate,
                      apiRequestID = randomUUID,
                    )
        deleteCardinalitiesResponse                                      <- asAnythingAdmin(_.deleteCardinalitiesFromClass(deleteReq, _))
        (anythingLastModDateBeforeDelete, anythingLastModDateAfterDelete) =
          self.anythingLastModDate.updateFrom(deleteCardinalitiesResponse)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        anythingLastModDateAfterDelete.isAfter(anythingLastModDateBeforeDelete),
      )
    },
    test("not allow a user to delete a class with a grant for another project") {
      val classIri = anythingOntologyIri.classIri("Void")
      notAllowedWithGrantForAnotherProject(_.deleteClass(classIri, anythingLastModDate, randomUUID, _))
    },
    test("delete the class anything:Void") {
      val classIri = anythingOntologyIri.classIri("Void")
      for {
        response                                        <- asAnythingAdmin(_.deleteClass(classIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test(
      "not allow a user to add a cardinality to a class with a grant for another project",
    ) {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )

      notAllowedWithGrantForAnotherProject(
        _.addCardinalitiesToClass(
          AddCardinalitiesToClassRequestV2(classInfoContent, anythingLastModDate, randomUUID),
          _,
        ),
      )
    },
    test(
      "create a link property, anything:hasOtherNothing, and add a cardinality for it to the class anything:Nothing",
    ) {
      val classIri            = anythingOntologyIri.classIri("Nothing")
      val propertyIri         = anythingOntologyIri.propertyIri("hasOtherNothing")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(classIri)),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(classIri)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("has other nothing", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("Indicates whether a Nothing has another Nothing", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasLinkTo),
      )

      for {
        msg <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
        classInfoContent                                 = ClassDefinition(
                             classIri = classIri,
                             predicates = Map(
                               Rdf.Type -> Predicate(
                                 predicateIri = Rdf.Type,
                                 objects = Seq(IriObject(Owl.Class)),
                               ),
                             ),
                             directCardinalities = Map(
                               propertyIri -> KnoraCardinalityInfo(cardinality = ZeroOrOne, guiOrder = Some(0)),
                             ),
                           )

        expectedDirectCardinalities = Map(
                                        propertyIri -> KnoraCardinalityInfo(
                                          cardinality = ZeroOrOne,
                                          guiOrder = Some(0),
                                        ),
                                        propertyIri.toLinkValueProperty -> KnoraCardinalityInfo(
                                          cardinality = ZeroOrOne,
                                          guiOrder = Some(0),
                                        ),
                                      )
        expectedProperties = Set(
                               KnoraBase.HasStandoffLinkTo,
                               knoraApiHasDescription,
                               KnoraBase.HasStandoffLinkToValue,
                               propertyIri,
                               propertyIri.toLinkValueProperty,
                             )
        expectedAllBaseClasses: Seq[ClassRef] = Seq(
                                                  anythingOntologyIri.classIri("Nothing"),
                                                  KnoraBase.Resource,
                                                )
        addCardinalitiesResponse <- asAnythingAdmin(
                                      _.addCardinalitiesToClass(
                                        AddCardinalitiesToClassRequestV2(
                                          classInfoContent,
                                          anythingLastModDate,
                                          randomUUID,
                                        ),
                                        _,
                                      ),
                                    )
        ontologyFromAddCardinalities                                                     = addCardinalitiesResponse.ontology
        classInfoFromAddCardinalties                                                     = ontologyFromAddCardinalities.classes(classIri)
        (lastModDateBeforeAddCardinalities, newAnythingLastModDateAfterAddCardinalities) =
          self.anythingLastModDate.updateFrom(addCardinalitiesResponse)
      } yield assertTrue(
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
        ontologyFromAddCardinalities.classes.size == 1,
        classInfoFromAddCardinalties.allBaseClasses == expectedAllBaseClasses,
        classInfoFromAddCardinalties.definition.directCardinalities == expectedDirectCardinalities,
        resourcePropertiesOf(classInfoFromAddCardinalties) == expectedProperties,
        newAnythingLastModDateAfterAddCardinalities.isAfter(lastModDateBeforeAddCardinalities),
      )
    },
    test("not add an 0-n cardinality for a boolean property") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
            cardinality = Unbounded,
            guiOrder = Some(0),
          ),
        ),
      )

      asAnythingAdmin(
        _.addCardinalitiesToClass(
          AddCardinalitiesToClassRequestV2(classInfoContent, anythingLastModDate, randomUUID),
          _,
        ),
      ).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("add a cardinality for the property anything:hasNothingness to the class anything:Nothing") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )
      val expectedDirectCardinalities = Map(
        anythingOntologyIri.propertyIri("hasOtherNothing") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        anythingOntologyIri.propertyIri("hasOtherNothingValue") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
      )
      val expectedProperties = Set(
        KnoraBase.HasStandoffLinkTo,
        knoraApiHasDescription,
        KnoraBase.HasStandoffLinkToValue,
        anythingOntologyIri.propertyIri("hasOtherNothing"),
        anythingOntologyIri.propertyIri("hasOtherNothingValue"),
        anythingOntologyIri.propertyIri("hasNothingness"),
      )

      for {
        msg <- asAnythingAdmin(
                 _.addCardinalitiesToClass(
                   AddCardinalitiesToClassRequestV2(
                     classInfoContent,
                     anythingLastModDate,
                     randomUUID,
                   ),
                   _,
                 ),
               )
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == expectedDirectCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "not add a minCardinality>0 for property anything:hasName to class anything:BlueThing, because the class is used in data",
    ) {
      val classIri         = anythingOntologyIri.classIri("BlueThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(AtLeastOne),
        ),
      )

      val addRequest =
        AddCardinalitiesToClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.addCardinalitiesToClass(addRequest, _)).exit.map(actual =>
        assert(actual)(failsWithA[BadRequestException]),
      )
    },
    test(
      "add a maxCardinality=1 for property anything:hasName to class anything:BlueThing even though the class is used in data",
    ) {
      val classIri         = anythingOntologyIri.classIri("BlueThing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne),
        ),
      )

      val addRequest =
        AddCardinalitiesToClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.addCardinalitiesToClass(addRequest, _))
        externalOntology                                 = msg.ontology
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(externalOntology.classes.size == 1, newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("create a property anything:hasEmptiness with knora-api:subjectType anything:Nothing") {
      val propertyIri         = anythingOntologyIri.propertyIri("hasEmptiness")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(anythingOntologyIri.classIri("Nothing"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.BooleanValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("has emptiness", EN),
              StringLiteralV2.from("hat Leerheit", DE),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("Indicates whether a Nothing has emptiness", EN),
              StringLiteralV2.from("Anzeigt, ob ein Nichts Leerheit hat", DE),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )

      for {
        msg <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        property.definition == propertyInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("add a cardinality for the property anything:hasEmptiness to the class anything:Nothing") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(1),
          ),
        ),
      )
      val expectedDirectCardinalities = Map(
        anythingOntologyIri.propertyIri("hasOtherNothing") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        anythingOntologyIri.propertyIri("hasOtherNothingValue") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(1),
        ),
      )
      val expectedProperties = Set(
        KnoraBase.HasStandoffLinkTo,
        knoraApiHasDescription,
        KnoraBase.HasStandoffLinkToValue,
        anythingOntologyIri.propertyIri("hasOtherNothing"),
        anythingOntologyIri.propertyIri("hasOtherNothingValue"),
        anythingOntologyIri.propertyIri("hasNothingness"),
        anythingOntologyIri.propertyIri("hasEmptiness"),
      )
      val addReq = AddCardinalitiesToClassRequestV2(
        classInfoContent,
        anythingLastModDate,
        randomUUID,
      )

      for {
        msg                                             <- asAnythingAdmin(_.addCardinalitiesToClass(addReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == expectedDirectCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "not allow a user to change the cardinalities of a class with a grant for another project",
    ) {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )

      val replaceReq =
        ReplaceClassCardinalitiesRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      notAllowedWithGrantForAnotherProject(_.replaceClassCardinalities(replaceReq, _))
    },
    test("change the GUI order of the cardinalities of the class anything:Nothing") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasOtherNothing") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(1),
          ),
          anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(2),
          ),
          anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(3),
          ),
        ),
      )
      val expectedCardinalities = Map(
        anythingOntologyIri.propertyIri("hasOtherNothing") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(1),
        ),
        anythingOntologyIri.propertyIri("hasOtherNothingValue") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(1),
        ),
        anythingOntologyIri.propertyIri("hasNothingness") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(2),
        ),
        anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(3),
        ),
      )

      val changeReq = ChangeGuiOrderRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        response                                        <- asAnythingAdmin(_.changeGuiOrder(changeReq, _))
        externalOntology                                 = response.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == expectedCardinalities,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test(
      "change the cardinalities of the class anything:Nothing, removing anything:hasOtherNothing and anything:hasNothingness and leaving anything:hasEmptiness",
    ) {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasEmptiness") -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )
      val expectedProperties = Set(
        KnoraBase.HasStandoffLinkTo,
        knoraApiHasDescription,
        KnoraBase.HasStandoffLinkToValue,
        anythingOntologyIri.propertyIri("hasEmptiness"),
      )
      val expectedAllBaseClasses: Seq[ClassRef] = Seq(
        anythingOntologyIri.classIri("Nothing"),
        KnoraBase.Resource,
      )

      val replaceReq =
        ReplaceClassCardinalitiesRequestV2(classInfoContent, anythingLastModDate, randomUUID)

      for {
        response                                        <- asAnythingAdmin(_.replaceClassCardinalities(replaceReq, _))
        externalOntology                                 = response.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.allBaseClasses == expectedAllBaseClasses,
        readClassInfo.definition.directCardinalities == classInfoContent.directCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("not delete the class anything:Nothing, because the property anything:hasEmptiness refers to it") {
      val classIri = anythingOntologyIri.classIri("Nothing")
      asAnythingAdmin(_.deleteClass(classIri, anythingLastModDate, randomUUID, _)).exit.map(actual =>
        assert(actual)(failsWithA[BadRequestException]),
      )
    },
    test("delete the property anything:hasNothingness") {
      val hasNothingness = anythingOntologyIri.propertyIri("hasNothingness")
      for {
        msg                                             <- asAnythingAdmin(_.deleteProperty(hasNothingness, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("not delete the property anything:hasEmptiness, because the class anything:Nothing refers to it") {
      val hasNothingness = anythingOntologyIri.propertyIri("hasEmptiness")
      asAnythingAdmin(_.deleteProperty(hasNothingness, anythingLastModDate, randomUUID, _)).exit.map(actual =>
        assert(actual)(failsWithA[BadRequestException]),
      )
    },
    test(
      "not allow a user to remove all cardinalities from a class with a grant for another project",
    ) {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri,
        Map(Rdf.Type -> Predicate(Rdf.Type, Seq(IriObject(Owl.Class)))),
      )
      val replaceReq =
        ReplaceClassCardinalitiesRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      notAllowedWithGrantForAnotherProject(_.replaceClassCardinalities(replaceReq, _))
    },
    test("remove all cardinalities from the class anything:Nothing") {
      val classIri         = anythingOntologyIri.classIri("Nothing")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
      )
      val expectedProperties = Set(
        KnoraBase.HasStandoffLinkTo,
        knoraApiHasDescription,
        KnoraBase.HasStandoffLinkToValue,
      )

      for {
        response <- asAnythingAdmin(
                      _.replaceClassCardinalities(
                        ReplaceClassCardinalitiesRequestV2(
                          classDefinition = classInfoContent,
                          lastModificationDate = anythingLastModDate,
                          apiRequestID = randomUUID,
                        ),
                        _,
                      ),
                    )
        externalOntology                                 = response.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == classInfoContent.directCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("not delete the property anything:hasEmptiness with the wrong knora-api:lastModificationDate") {
      val hasEmptiness = anythingOntologyIri.propertyIri("hasEmptiness")
      asAnythingAdmin(_.deleteProperty(hasEmptiness, anythingLastModDate.minusSeconds(60), randomUUID, _)).exit.map(
        actual => assert(actual)(failsWithA[EditConflictException]),
      )
    },
    test("not allow a user to delete a property with a grant for another project") {
      val hasEmptiness = anythingOntologyIri.propertyIri("hasEmptiness")
      notAllowedWithGrantForAnotherProject(_.deleteProperty(hasEmptiness, anythingLastModDate, randomUUID, _))
    },
    test("delete the properties anything:hasOtherNothing and anything:hasEmptiness") {
      val hasOtherNothing = anythingOntologyIri.propertyIri("hasOtherNothing")
      val hasEmptiness    = anythingOntologyIri.propertyIri("hasEmptiness")

      for {
        msg                                                              <- asAnythingAdmin(_.deleteProperty(hasOtherNothing, anythingLastModDate, randomUUID, _))
        (lastModDateBeforeDeleteProperty, lastModDateAfterDeleteProperty) = self.anythingLastModDate.updateFrom(msg)
        // prop2
        deleteHasEmptinessResponse <-
          asAnythingAdmin(_.deleteProperty(hasEmptiness, anythingLastModDate, randomUUID, _))
        (lastModDateBeforeDeleteHasEmptiness, lastModDateAfterDeleteHasEmptiness) =
          self.anythingLastModDate.updateFrom(deleteHasEmptinessResponse)
      } yield assertTrue(
        lastModDateAfterDeleteProperty.isAfter(lastModDateBeforeDeleteProperty),
        lastModDateAfterDeleteHasEmptiness.isAfter(lastModDateBeforeDeleteHasEmptiness),
      )
    },
    test("delete the class anything:Nothing") {
      val classIri = anythingOntologyIri.classIri("Nothing")
      for {
        response                                        <- asAnythingAdmin(_.deleteClass(classIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("not create a class whose base class is in an ontology of another project") {
      val classIri         = anythingOntologyIri.classIri("InvalidClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("invalid class", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents an invalid class", EN)),
          ),
        ),
        subClassOf = Set(IncunabulaOntologyIri.classIri("book")),
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.createClass(createReq, _)).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a class with a cardinality on a property defined in an ontology of another project") {
      val classIri         = anythingOntologyIri.classIri("InvalidClass")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("invalid class", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents an invalid class", EN)),
          ),
        ),
        subClassOf = Set(KnoraBase.Resource),
        directCardinalities = Map(IncunabulaOntologyIri.propertyIri("description") -> KnoraCardinalityInfo(ZeroOrOne)),
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      asAnythingAdmin(_.createClass(createReq, _)).exit.map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create a subproperty of a property defined in an ontology of another project") {
      val propertyIri         = anythingOntologyIri.propertyIri("invalidProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("invalid property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(IncunabulaOntologyIri.propertyIri("description")),
      )

      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create property with a subject type defined in an ontology of another project") {
      val propertyIri         = anythingOntologyIri.propertyIri("invalidProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(IncunabulaOntologyIri.classIri("book"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("invalid property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )

      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("not create property with an object type defined in an ontology of another project") {
      val propertyIri         = anythingOntologyIri.propertyIri("invalidProperty")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(IncunabulaOntologyIri.classIri("book"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(
              StringLiteralV2.from("invalid property", EN),
            ),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(
              StringLiteralV2.from("An invalid property definition", EN),
            ),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasLinkTo),
      )

      asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _)).exit
        .map(actual => assert(actual)(failsWithA[BadRequestException]))
    },
    test("create a class anything:AnyAuthor1 as a subclass of freetest:Author") {
      val classIri         = anythingOntologyIri.classIri("AnyAuthor1")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("any author", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents any author", EN)),
          ),
        ),
        subClassOf = Set(freeTestOntologyIri.classIri("Author")),
      )
      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)

      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition == classInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the class anything:AnyAuthor1") {
      val classIri = anythingOntologyIri.classIri("AnyAuthor1")
      for {
        response                                        <- asAnythingAdmin(_.deleteClass(classIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("create a class anything:AnyAuthor2 with a cardinality on freetest:hasName") {
      val classIri         = anythingOntologyIri.classIri("AnyAuthor2")
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("any author", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents any author", EN)),
          ),
        ),
        subClassOf = Set(freeTestOntologyIri.classIri("Author")),
        directCardinalities = Map(freeTestOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne)),
      )
      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        msg                                             <- asAnythingAdmin(_.createClass(createReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition == classInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the class anything:AnyAuthor2") {
      val classIri = anythingOntologyIri.classIri("AnyAuthor2")
      for {
        response                                        <- asAnythingAdmin(_.deleteClass(classIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(response)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("create a property anything:hasAnyName with base property freetest:hasName") {
      val propertyIri         = anythingOntologyIri.propertyIri("hasAnyName")
      val propertyInfoContent = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.TextValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("has any name", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents any name", EN)),
          ),
        ),
        subPropertyOf = Set(freeTestOntologyIri.propertyIri("hasName")),
      )

      for {
        msg <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        property.definition == propertyInfoContent,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the property anything:hasAnyName") {
      val propertyIri = anythingOntologyIri.propertyIri("hasAnyName")
      for {
        msg                                             <- asAnythingAdmin(_.deleteProperty(propertyIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("create a property anything:AuthorHasBoolean with subject type freetest:Author") {
      val propertyIri  = anythingOntologyIri.propertyIri("AuthorHasBoolean")
      val propertyInfo = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.SubjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.SubjectClassConstraint,
            objects = Seq(IriObject(freeTestOntologyIri.classIri("Author"))),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(KnoraBase.BooleanValue)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("has boolean", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Represents a boolean", EN)),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasValue),
      )

      for {
        msg                                             <- asAnythingAdmin(_.createProperty(propertyInfo, anythingLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        property.definition == propertyInfo,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the property anything:AuthorHasBoolean") {
      val propertyIri = anythingOntologyIri.propertyIri("AuthorHasBoolean")
      for {
        msg                                             <- asAnythingAdmin(_.deleteProperty(propertyIri, anythingLastModDate, randomUUID, _))
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(newAnythingLastModDate.isAfter(oldAnythingLastModDate))
    },
    test("create a property anything:hasFreetestAuthor with object type freetest:Author") {
      val propertyIri  = anythingOntologyIri.propertyIri("hasFreetestAuthor")
      val propertyInfo = PropertyDefinition(
        propertyIri = propertyIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.ObjectProperty)),
          ),
          KnoraBase.ObjectClassConstraint -> Predicate(
            predicateIri = KnoraBase.ObjectClassConstraint,
            objects = Seq(IriObject(freeTestOntologyIri.classIri("Author"))),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("has freetest author", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("Has an author from the freetest ontology", EN)),
          ),
        ),
        subPropertyOf = Set(KnoraBase.HasLinkTo),
      )

      for {
        msg                                             <- asAnythingAdmin(_.createProperty(propertyInfo, anythingLastModDate, randomUUID, _))
        externalOntology                                 = msg.ontology
        property                                         = externalOntology.properties(propertyIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.properties.size == 1,
        property.definition == propertyInfo,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("delete the property anything:hasFreetestAuthor") {
      val propertyIri = anythingOntologyIri.propertyIri("hasFreetestAuthor")
      for {
        msg                          <- asAnythingAdmin(_.deleteProperty(propertyIri, anythingLastModDate, randomUUID, _))
        (lastModBefore, lastModAfter) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(lastModAfter.isAfter(lastModBefore))
    },
    test("create a class with several cardinalities, then remove one of the cardinalities") {
      // Create a class with no cardinalities.
      val createReq = CreateClassRequestV2(
        classDefinition = ClassDefinition(
          predicates = Map(
            Rdfs.Label -> Predicate(
              predicateIri = Rdfs.Label,
              objects = Vector(
                StringLiteralV2.from(
                  value = "test class",
                  language = EN,
                ),
              ),
            ),
            Rdfs.Comment -> Predicate(
              predicateIri = Rdfs.Comment,
              objects = Vector(
                StringLiteralV2.from(
                  value = "A test class",
                  language = EN,
                ),
              ),
            ),
            Rdf.Type -> Predicate(
              predicateIri = Rdf.Type,
              objects = Vector(IriObject(Owl.Class)),
            ),
          ),
          classIri = anythingOntologyIri.classIri("TestClass"),
          subClassOf = Set(KnoraBase.Resource),
        ),
        lastModificationDate = anythingLastModDate,
        apiRequestID = randomUUID,
      )
      for {
        createClassResponse                                        <- asAnythingAdmin(_.createClass(createReq, _))
        (lastModDateBeforeCreateClass, lastModDateAfterCreateClass) =
          self.anythingLastModDate.updateFrom(createClassResponse)

        // Create a text property.
        createPropertyResponse <-
          asAnythingAdmin(
            _.createProperty(
              propertyDefinition = PropertyDefinition(
                propertyIri = anythingOntologyIri.propertyIri("testTextProp"),
                predicates = Map(
                  Rdfs.Label -> Predicate(
                    predicateIri = Rdfs.Label,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "test text property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.SubjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.SubjectClassConstraint,
                    objects = Vector(IriObject(anythingOntologyIri.classIri("TestClass"))),
                  ),
                  Rdfs.Comment -> Predicate(
                    predicateIri = Rdfs.Comment,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "A test text property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.ObjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.ObjectClassConstraint,
                    objects = Vector(
                      IriObject(KnoraBase.TextValue),
                    ),
                  ),
                  Rdf.Type -> Predicate(
                    predicateIri = Rdf.Type,
                    objects = Vector(IriObject(Owl.ObjectProperty)),
                  ),
                ),
                subPropertyOf = Set(KnoraBase.HasValue),
              ),
              lastModificationDate = anythingLastModDate,
              apiRequestID = randomUUID,
              _,
            ),
          )
        (lastModDateBeforeCreateProperty, lastModDateAfterCreateProperty) =
          self.anythingLastModDate.updateFrom(createPropertyResponse)

        // Create an integer property.
        createIntegerPropertyResponse <-
          asAnythingAdmin(
            _.createProperty(
              propertyDefinition = PropertyDefinition(
                propertyIri = anythingOntologyIri.propertyIri("testIntProp"),
                predicates = Map(
                  Rdfs.Label -> Predicate(
                    predicateIri = Rdfs.Label,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "test int property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.SubjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.SubjectClassConstraint,
                    objects = Vector(IriObject(anythingOntologyIri.classIri("TestClass"))),
                  ),
                  Rdfs.Comment -> Predicate(
                    predicateIri = Rdfs.Comment,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "A test int property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.ObjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.ObjectClassConstraint,
                    objects = Vector(
                      IriObject(KnoraBase.Ontology.classIri("IntValue")),
                    ),
                  ),
                  Rdf.Type -> Predicate(
                    predicateIri = Rdf.Type,
                    objects = Vector(IriObject(Owl.ObjectProperty)),
                  ),
                ),
                subPropertyOf = Set(KnoraBase.HasValue),
              ),
              lastModificationDate = anythingLastModDate,
              apiRequestID = randomUUID,
              _,
            ),
          )
        (lastModDateBeforeCreateIntegerProp, lastModDateAfterCreateIntegerProp) =
          self.anythingLastModDate.updateFrom(createIntegerPropertyResponse)

        // Create a link property.
        createLinkPropertyResponse <-
          asAnythingAdmin(
            _.createProperty(
              propertyDefinition = PropertyDefinition(
                propertyIri = anythingOntologyIri.propertyIri("testLinkProp"),
                predicates = Map(
                  Rdfs.Label -> Predicate(
                    predicateIri = Rdfs.Label,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "test link property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.SubjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.SubjectClassConstraint,
                    objects = Vector(IriObject(anythingOntologyIri.classIri("TestClass"))),
                  ),
                  Rdfs.Comment -> Predicate(
                    predicateIri = Rdfs.Comment,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "A test link property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.ObjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.ObjectClassConstraint,
                    objects = Vector(IriObject(anythingOntologyIri.classIri("TestClass"))),
                  ),
                  Rdf.Type -> Predicate(
                    predicateIri = Rdf.Type,
                    objects = Vector(IriObject(Owl.ObjectProperty)),
                  ),
                ),
                subPropertyOf = Set(KnoraBase.HasLinkTo),
              ),
              lastModificationDate = anythingLastModDate,
              apiRequestID = randomUUID,
              _,
            ),
          )
        (lastModDateBeforeCreateLinkProperty, lastModDateAfterCreateLinkProperty) =
          self.anythingLastModDate.updateFrom(createLinkPropertyResponse)

        // Add cardinalities to the class.
        addCardinalitiesResponse <-
          asAnythingAdmin(
            _.addCardinalitiesToClass(
              AddCardinalitiesToClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = anythingOntologyIri.classIri("TestClass"),
                  directCardinalities = Map(
                    anythingOntologyIri.propertyIri("testTextProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                    anythingOntologyIri.propertyIri("testIntProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                    anythingOntologyIri.propertyIri("testLinkProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = anythingLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        (lastModDateBeforeAddCardinalities, lastModDateAfterAddCardinalities) =
          self.anythingLastModDate.updateFrom(addCardinalitiesResponse)

        // Remove the link value cardinality from the class.
        replaceCardinalitiesResponse <-
          asAnythingAdmin(
            _.replaceClassCardinalities(
              ReplaceClassCardinalitiesRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = anythingOntologyIri.classIri("TestClass"),
                  directCardinalities = Map(
                    anythingOntologyIri.propertyIri("testTextProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                    anythingOntologyIri.propertyIri("testIntProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = anythingLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        (lastModDateBeforeReplaceCardinalities, lastModDateAfterReplaceCardinalities) =
          self.anythingLastModDate.updateFrom(replaceCardinalitiesResponse)

        // Check that the correct blank nodes were stored for the cardinalities.
        actual <- triplestoreService(
                    _.query(
                      Select(
                        """PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                          |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                          |
                          |SELECT ?cardinalityProp
                          |WHERE {
                          |  <http://www.knora.org/ontology/0001/anything#TestClass> rdfs:subClassOf ?restriction .
                          |  FILTER isBlank(?restriction)
                          |  ?restriction owl:onProperty ?cardinalityProp .
                          |}""".stripMargin,
                      ),
                    ),
                  )
      } yield assertTrue(
        lastModDateAfterCreateClass.isAfter(lastModDateBeforeCreateClass),
        lastModDateAfterCreateProperty.isAfter(lastModDateBeforeCreateProperty),
        lastModDateAfterCreateIntegerProp.isAfter(lastModDateBeforeCreateIntegerProp),
        lastModDateAfterCreateLinkProperty.isAfter(lastModDateBeforeCreateLinkProperty),
        lastModDateAfterAddCardinalities.isAfter(lastModDateBeforeAddCardinalities),
        lastModDateAfterReplaceCardinalities.isAfter(lastModDateBeforeReplaceCardinalities),
        actual.getColOrThrow("cardinalityProp").sorted == Seq(
          "http://www.knora.org/ontology/0001/anything#testIntProp",
          "http://www.knora.org/ontology/0001/anything#testTextProp",
        ),
      )
    },
    test(
      "create a class with two cardinalities, use one in data, and allow only removal of the cardinality for the property not used in data",
    ) {
      for {
        // Create a class with no cardinalities.
        createClassResponse <-
          asAnythingAdmin(
            _.createClass(
              CreateClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdfs.Label -> Predicate(
                      predicateIri = Rdfs.Label,
                      objects = Vector(
                        StringLiteralV2.from(
                          value = "A Blue Free Test class",
                          language = EN,
                        ),
                      ),
                    ),
                    Rdfs.Comment -> Predicate(
                      predicateIri = Rdfs.Comment,
                      objects = Vector(
                        StringLiteralV2.from(
                          value = "A Blue Free Test class used for testing cardinalities",
                          language = EN,
                        ),
                      ),
                    ),
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = freeTestOntologyIri.classIri("BlueFreeTestClass"),
                  subClassOf = Set(KnoraBase.Resource),
                ),
                lastModificationDate = freetestLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        (lastModDateBeforeCreateClass, lastModDateAfterCreateClass) =
          self.freetestLastModDate.updateFrom(createClassResponse)

        // Create a text property.
        createTextPropertyResponse <-
          asAnythingAdmin(
            _.createProperty(
              propertyDefinition = PropertyDefinition(
                propertyIri = freeTestOntologyIri.propertyIri("hasBlueTestTextProp"),
                predicates = Map(
                  Rdfs.Label -> Predicate(
                    predicateIri = Rdfs.Label,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "blue test text property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.SubjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.SubjectClassConstraint,
                    objects = Vector(
                      IriObject(freeTestOntologyIri.classIri("BlueFreeTestClass")),
                    ),
                  ),
                  Rdfs.Comment -> Predicate(
                    predicateIri = Rdfs.Comment,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "A blue test text property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.ObjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.ObjectClassConstraint,
                    objects = Vector(
                      IriObject(KnoraBase.TextValue),
                    ),
                  ),
                  Rdf.Type -> Predicate(
                    predicateIri = Rdf.Type,
                    objects = Vector(IriObject(Owl.ObjectProperty)),
                  ),
                ),
                subPropertyOf = Set(KnoraBase.HasValue),
              ),
              lastModificationDate = freetestLastModDate,
              apiRequestID = randomUUID,
              _,
            ),
          )
        (lastModDateBeforeCreateTextProperty, lastModDateAfterCreateTextProperty) =
          self.freetestLastModDate.updateFrom(createTextPropertyResponse)

        // Create an integer property.
        createIntegerPropertyResponse <-
          asAnythingAdmin(
            _.createProperty(
              propertyDefinition = PropertyDefinition(
                propertyIri = freeTestOntologyIri.propertyIri("hasBlueTestIntProp"),
                predicates = Map(
                  Rdfs.Label -> Predicate(
                    predicateIri = Rdfs.Label,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "blue test integer property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.SubjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.SubjectClassConstraint,
                    objects = Vector(
                      IriObject(freeTestOntologyIri.classIri("BlueFreeTestClass")),
                    ),
                  ),
                  Rdfs.Comment -> Predicate(
                    predicateIri = Rdfs.Comment,
                    objects = Vector(
                      StringLiteralV2.from(
                        value = "A blue test integer property",
                        language = EN,
                      ),
                    ),
                  ),
                  KnoraBase.ObjectClassConstraint -> Predicate(
                    predicateIri = KnoraBase.ObjectClassConstraint,
                    objects = Vector(
                      IriObject(KnoraBase.Ontology.classIri("IntValue")),
                    ),
                  ),
                  Rdf.Type -> Predicate(
                    predicateIri = Rdf.Type,
                    objects = Vector(IriObject(Owl.ObjectProperty)),
                  ),
                ),
                subPropertyOf = Set(KnoraBase.HasValue),
              ),
              lastModificationDate = freetestLastModDate,
              apiRequestID = randomUUID,
              _,
            ),
          )
        (lastModDateBeforeCreateIntegerProperty, lastModDateAfterCreateIntegerProperty) =
          self.freetestLastModDate.updateFrom(createIntegerPropertyResponse)

        // Add cardinalities to the class.
        addCardinalitiesResponse <-
          asAnythingAdmin(
            _.addCardinalitiesToClass(
              AddCardinalitiesToClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = freeTestOntologyIri.classIri("BlueFreeTestClass"),
                  directCardinalities = Map(
                    freeTestOntologyIri.propertyIri("hasBlueTestTextProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                    freeTestOntologyIri.propertyIri("hasBlueTestIntProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = freetestLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        (lastModeDateBeforeAddCardinalities, lastModeDateAfterAddCardinalities) =
          self.freetestLastModDate.updateFrom(addCardinalitiesResponse)

        // Create a resource of #BlueTestClass using only #hasBlueTestIntProp.
        resourceIri = ResourceIri.makeNew(anythingProject.shortcode).value
        inputValues = Map(
                        "http://0.0.0.0:3333/ontology/0001/freetest/v2#hasBlueTestIntProp".toSmartIri -> Seq(
                          CreateValueInNewResourceV2(
                            valueContent = IntegerValueContentV2(
                              ontologySchema = ApiV2Complex,
                              valueHasInteger = 5,
                              comment = Some("this is the number five"),
                            ),
                            permissions = Some("CR knora-admin:Creator|V http://rdfh.ch/groups/0001/thing-searcher"),
                          ),
                        ),
                      )
        inputResource = CreateResourceV2(
                          resourceIri = Some(ResourceIri.unsafeFrom(resourceIri)),
                          resourceClassIri =
                            "http://0.0.0.0:3333/ontology/0001/freetest/v2#BlueFreeTestClass".toSmartIri,
                          label = "my blue test class thing instance",
                          values = inputValues,
                          projectADM = anythingProject,
                        )
        _ <- ZIO.serviceWithZIO[ResourcesResponderV2](
               _.createResource(
                 CreateResourceRequestV2(
                   createResource = inputResource,
                   requestingUser = anythingAdminUser,
                   apiRequestID = randomUUID,
                 ),
               ),
             )

        // Successfully check if the cardinality can be deleted
        canDeleteResponse <-
          asAnythingAdmin(
            _.canDeleteCardinalitiesFromClass(
              CanDeleteCardinalitiesFromClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = freeTestOntologyIri.classIri("BlueFreeTestClass"),
                  directCardinalities = Map(
                    freeTestOntologyIri.propertyIri("hasBlueTestTextProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = freetestLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )

        // Successfully remove the (unused) text value cardinality from the class.
        deleteCardinalitiesResponse <-
          asAnythingAdmin(
            _.deleteCardinalitiesFromClass(
              DeleteCardinalitiesFromClassRequestV2(
                classDefinition = ClassDefinition(
                  predicates = Map(
                    Rdf.Type -> Predicate(
                      predicateIri = Rdf.Type,
                      objects = Vector(IriObject(Owl.Class)),
                    ),
                  ),
                  classIri = freeTestOntologyIri.classIri("BlueFreeTestClass"),
                  directCardinalities = Map(
                    freeTestOntologyIri.propertyIri("hasBlueTestTextProp") -> KnoraCardinalityInfo(
                      cardinality = ZeroOrOne,
                    ),
                  ),
                ),
                lastModificationDate = freetestLastModDate,
                apiRequestID = randomUUID,
              ),
              _,
            ),
          )
        (lastModBeforeDeleteCardinalities, lastModAfterDeleteCardinalities) =
          self.freetestLastModDate.updateFrom(deleteCardinalitiesResponse)

        // Check that the correct blank nodes were stored for the cardinalities.
        actual <-
          triplestoreService(
            _.query(
              Select(
                """PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
                  |PREFIX owl: <http://www.w3.org/2002/07/owl#>
                  |
                  |SELECT ?cardinalityProp
                  |WHERE {
                  |  <http://www.knora.org/ontology/0001/freetest#BlueFreeTestClass> rdfs:subClassOf ?restriction .
                  |  FILTER isBlank(?restriction)
                  |  ?restriction owl:onProperty ?cardinalityProp .
                  |}""".stripMargin,
              ),
            ),
          )
      } yield assertTrue(
        lastModDateAfterCreateClass.isAfter(lastModDateBeforeCreateClass),
        lastModDateAfterCreateTextProperty.isAfter(lastModDateBeforeCreateTextProperty),
        lastModDateAfterCreateIntegerProperty.isAfter(lastModDateBeforeCreateIntegerProperty),
        lastModeDateAfterAddCardinalities.isAfter(lastModeDateBeforeAddCardinalities),
        canDeleteResponse.canDo.value,
        lastModAfterDeleteCardinalities.isAfter(lastModBeforeDeleteCardinalities),
        actual.getColOrThrow("cardinalityProp").sorted == Seq(
          "http://www.knora.org/ontology/0001/freetest#hasBlueTestIntProp",
        ),
      )
    },
    test("create a class anything:FoafPerson as a subclass of foaf:Person") {
      // create the class anything:FoafPerson
      val classIri                          = anythingOntologyIri.classIri("FoafPerson")
      val classInfoContent: ClassDefinition = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
          Rdfs.Label -> Predicate(
            predicateIri = Rdfs.Label,
            objects = Seq(StringLiteralV2.from("FOAF person", EN)),
          ),
          Rdfs.Comment -> Predicate(
            predicateIri = Rdfs.Comment,
            objects = Seq(StringLiteralV2.from("FOAF person with reference to foaf:Person", EN)),
          ),
        ),
        subClassOf = Set(
          KnoraBase.Resource,
          ExternalIri.unsafeFrom("http://xmlns.com/foaf/0.1/Person"),
        ),
        directCardinalities = Map(freeTestOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(ZeroOrOne)),
      )

      val createReq = CreateClassRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        createClassResponse          <- asAnythingAdmin(_.createClass(createReq, _))
        ontologyFromCreateClass       = createClassResponse.ontology
        classInfoFromCreateClass      = ontologyFromCreateClass.classes(classIri)
        (lastModBefore, lastModAfter) = self.anythingLastModDate.updateFrom(createClassResponse)
      } yield assertTrue(
        ontologyFromCreateClass.classes.size == 1,
        classInfoFromCreateClass.definition == classInfoContent,
        lastModAfter.isAfter(lastModBefore),
      )
    },
    test("create a property anything:hasFoafName as a subproperty of foaf:name") {
      // get the class IRI for anything:FoafPerson
      val classIri = anythingOntologyIri.classIri("FoafPerson")

      for {
        metadataResponse   <- ontologyResponder(_.getOntologyMetadataForProjects(Set(anythingProjectIri)))
        anythingLastModDate = lastModificationDate(metadataResponse, anythingOntologyIri)

        // create the property anything:hasFoafName
        propertyIri                             = anythingOntologyIri.propertyIri("hasFoafName")
        propertyInfoContent: PropertyDefinition = PropertyDefinition(
                                                    propertyIri = propertyIri,
                                                    predicates = Map(
                                                      Rdf.Type -> Predicate(
                                                        predicateIri = Rdf.Type,
                                                        objects = Seq(IriObject(Owl.ObjectProperty)),
                                                      ),
                                                      KnoraBase.SubjectClassConstraint -> Predicate(
                                                        predicateIri = KnoraBase.SubjectClassConstraint,
                                                        objects = Seq(IriObject(classIri)),
                                                      ),
                                                      KnoraBase.ObjectClassConstraint -> Predicate(
                                                        predicateIri = KnoraBase.ObjectClassConstraint,
                                                        objects = Seq(IriObject(KnoraBase.TextValue)),
                                                      ),
                                                      Rdfs.Label -> Predicate(
                                                        predicateIri = Rdfs.Label,
                                                        objects = Seq(
                                                          StringLiteralV2.from("has foaf name", EN),
                                                          StringLiteralV2.from("hat foaf Namen", DE),
                                                        ),
                                                      ),
                                                      Rdfs.Comment -> Predicate(
                                                        predicateIri = Rdfs.Comment,
                                                        objects = Seq(
                                                          StringLiteralV2
                                                            .from("The foaf name of something", EN),
                                                          StringLiteralV2.from(
                                                            "Der foaf Name eines Dinges",
                                                            DE,
                                                          ),
                                                        ),
                                                      ),
                                                    ),
                                                    subPropertyOf = Set(
                                                      KnoraBase.HasValue,
                                                      ExternalIri.unsafeFrom("http://xmlns.com/foaf/0.1/name"),
                                                    ),
                                                  )

        createPropertyResponse <-
          asAnythingAdmin(_.createProperty(propertyInfoContent, anythingLastModDate, randomUUID, _))
        ontologyFromCreateProperty                                        = createPropertyResponse.ontology
        property                                                          = ontologyFromCreateProperty.properties(propertyIri)
        (lastModDateBeforeCreateProperty, lastModDateAfterCreateProperty) =
          self.anythingLastModDate.updateFrom(createPropertyResponse)
      } yield assertTrue(
        metadataResponse.size == 3,
        property.definition == propertyInfoContent,
        lastModDateAfterCreateProperty.isAfter(lastModDateBeforeCreateProperty),
      )
    },
    test("add property anything:hasFoafName to the class anything:FoafPerson") {
      // get the class IRI for anything:FoafPerson
      val classIri    = anythingOntologyIri.classIri("FoafPerson")
      val propertyIri = anythingOntologyIri.propertyIri("hasFoafName")
      // add a cardinality for the property anything:hasFoafName to the class anything:FoafPerson
      val classWithNewCardinalityInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          propertyIri -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )
      // check if cardinality was added correctly
      val expectedDirectCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = Map(
        propertyIri -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
          guiOrder = Some(0),
        ),
        freeTestOntologyIri.propertyIri("hasName") -> KnoraCardinalityInfo(
          cardinality = ZeroOrOne,
        ),
      )
      val expectedProperties: Set[PropertyRef] = Set(
        KnoraBase.HasStandoffLinkTo,
        knoraApiHasDescription,
        KnoraBase.HasStandoffLinkToValue,
        freeTestOntologyIri.propertyIri("hasName"),
        propertyIri,
      )

      val addReq = AddCardinalitiesToClassRequestV2(
        classWithNewCardinalityInfoContent,
        anythingLastModDate,
        randomUUID,
      )
      for {
        msg                                             <- asAnythingAdmin(_.addCardinalitiesToClass(addReq, _))
        externalOntology                                 = msg.ontology
        readClassInfo                                    = externalOntology.classes(classIri)
        (oldAnythingLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(msg)
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == expectedDirectCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedProperties,
        newAnythingLastModDate.isAfter(oldAnythingLastModDate),
      )
    },
    test("remove all properties from class anything:FoafPerson") {
      // get the class IRI for anything:FoafPerson
      val classIri    = anythingOntologyIri.classIri("FoafPerson")
      val propertyIri = anythingOntologyIri.propertyIri("hasFoafName")
      // check if cardinalities on class anything:FoafPerson can be removed
      val classInfoContentWithCardinalityToDeleteAllow: ClassDefinition = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          propertyIri -> KnoraCardinalityInfo(
            cardinality = ZeroOrOne,
            guiOrder = Some(0),
          ),
        ),
      )

      for {
        response <- asAnythingAdmin(
                      _.canDeleteCardinalitiesFromClass(
                        CanDeleteCardinalitiesFromClassRequestV2(
                          classDefinition = classInfoContentWithCardinalityToDeleteAllow,
                          lastModificationDate = anythingLastModDate,
                          apiRequestID = randomUUID,
                        ),
                        _,
                      ),
                    )
        // remove cardinalities on the class anything:FoafPerson
        classChangeInfoContent = ClassDefinition(
                                   classIri = classIri,
                                   predicates = Map(
                                     Rdf.Type -> Predicate(
                                       predicateIri = Rdf.Type,
                                       objects = Seq(IriObject(Owl.Class)),
                                     ),
                                   ),
                                 )
        replaceResponse <- asAnythingAdmin(
                             _.replaceClassCardinalities(
                               ReplaceClassCardinalitiesRequestV2(
                                 classDefinition = classChangeInfoContent,
                                 lastModificationDate = anythingLastModDate,
                                 apiRequestID = randomUUID,
                               ),
                               _,
                             ),
                           )

        // check if cardinalities were removed correctly
        externalOntology                         = replaceResponse.ontology
        readClassInfo                            = externalOntology.classes(classIri)
        (oldLastModDate, newAnythingLastModDate) = self.anythingLastModDate.updateFrom(replaceResponse)
        expectedPropertiesAfterDeletion          =
          Set(KnoraBase.HasStandoffLinkTo, KnoraBase.HasStandoffLinkToValue, knoraApiHasDescription)
      } yield assertTrue(
        response.canDo.value,
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities == classChangeInfoContent.directCardinalities,
        resourcePropertiesOf(readClassInfo) == expectedPropertiesAfterDeletion,
        newAnythingLastModDate.isAfter(oldLastModDate),
      )
    },
    test("change the GUI order of a cardinality in a base class, and update its subclass in the ontology cache") {
      val classIri         = anythingOntologyIri.classIri("Thing")
      val newCardinality   = KnoraCardinalityInfo(cardinality = Unbounded, guiOrder = Some(100))
      val classInfoContent = ClassDefinition(
        classIri = classIri,
        predicates = Map(
          Rdf.Type -> Predicate(
            predicateIri = Rdf.Type,
            objects = Seq(IriObject(Owl.Class)),
          ),
        ),
        directCardinalities = Map(
          anythingOntologyIri.propertyIri("hasText") -> newCardinality,
        ),
      )

      val changeReq = ChangeGuiOrderRequestV2(classInfoContent, anythingLastModDate, randomUUID)
      for {
        response              <- asAnythingAdmin(_.changeGuiOrder(changeReq, _))
        externalOntology       = response.ontology
        readClassInfo          = externalOntology.classes(classIri)
        metadata               = externalOntology.metadata
        newAnythingLastModDate = metadata.lastModificationDate.getOrElse(
                                   throw AssertionException(s"${metadata.ontologyIri} has no last modification date"),
                                 )
      } yield assertTrue(
        externalOntology.classes.size == 1,
        readClassInfo.definition.directCardinalities(
          anythingOntologyIri.propertyIri("hasText"),
        ) == newCardinality,
        newAnythingLastModDate.isAfter(anythingLastModDate),
      )
    },
  )
}
private def lastModificationDate(r: Set[OntologyMetadata], ontologyIri: OntologyIri): Instant =
  r.find(_.ontologyIri == ontologyIri)
    .flatMap(_.lastModificationDate)
    .getOrElse(throw IllegalStateException(s"$ontologyIri has no last modification date"))

case class LastModRef(private var value: Instant) {
  private def set(newValue: Instant): Instant =
    this.value = newValue
    this.value

  def updateFrom(r: OntologyResponse): (Instant, Instant) = updateFrom(r.ontology.metadata)

  def updateFrom(r: Set[OntologyMetadata], ontologyIri: OntologyIri): (Instant, Instant) = {
    val oldValue = value
    (oldValue, set(lastModificationDate(r, ontologyIri)))
  }

  def updateFrom(r: OntologyMetadata): (Instant, Instant) = {
    val oldValue = value
    val newValue = r.lastModificationDate
      .getOrElse(throw AssertionException(s"${r.ontologyIri} has no last modification date"))
    (oldValue, set(newValue))
  }
}
object LastModRef {
  given Conversion[LastModRef, Instant]              = _.value
  given Conversion[LastModRef, LastModificationDate] = value => LastModificationDate.from(value.value)
  def make: LastModRef                               = LastModRef(Instant.now)
  def unsafeFrom(dateTime: String): LastModRef       = LastModRef(Instant.parse(dateTime))
}
