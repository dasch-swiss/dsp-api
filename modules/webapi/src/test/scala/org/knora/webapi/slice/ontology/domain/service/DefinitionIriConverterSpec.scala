/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import scala.util.Try

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.InternalSchema
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.IriConversions.ConvertibleIri
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.SmartIris
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner
import org.knora.webapi.slice.common.iri.PropertyIri

@RunWith(classOf[DspZTestJUnitRunner])
class DefinitionIriConverterSpec extends ZIOSpecDefault {

  private implicit val stringFormatter: StringFormatter = TestStringFormatter.instance

  private val converter = DefinitionIriConverter("0.0.0.0:3333")

  private def write(iri: DefinitionIri, schema: ApiV2Schema): String = converter.write(iri, schema).value

  private val apiSchemas: List[ApiV2Schema] = List(ApiV2Simple, ApiV2Complex)

  private val ontologies: List[(String, String, String)] = List(
    ("http://www.knora.org/ontology/knora-base", "http://api.knora.org/ontology/knora-api"),
    ("http://www.knora.org/ontology/knora-admin", "http://api.knora.org/ontology/knora-admin"),
    ("http://www.knora.org/ontology/salsah-gui", "http://api.knora.org/ontology/salsah-gui"),
    ("http://www.knora.org/ontology/standoff", "http://api.knora.org/ontology/standoff"),
    ("http://www.knora.org/ontology/0001/anything", "http://0.0.0.0:3333/ontology/0001/anything"),
    ("http://www.knora.org/ontology/00FF/images", "http://0.0.0.0:3333/ontology/00FF/images"),
    ("http://www.knora.org/ontology/0000/example", "http://0.0.0.0:3333/ontology/0000/example"),
  ).map((internal, api) => (internal, s"$api/simple/v2", s"$api/v2"))

  private val entityNames = List("Thing", "hasOtherThing", "hasOtherThingValue", "_a.b-c_1")

  private val entities: List[(String, String, String)] = for {
    (internal, simple, complex) <- ontologies
    name                        <- entityNames
  } yield (s"$internal#$name", s"$simple#$name", s"$complex#$name")

  private val otherAcceptedIris = List(
    "http://0.0.0.0:3333/ontology/00ff/images/v2",
    "http://0.0.0.0:3333/ontology/00ff/images/simple/v2#bild",
    "http://api.knora.org/ontology/knora-base/v2",
    "http://api.knora.org/ontology/knora-base/v2#Resource",
    "http://0.0.0.0:3333/ontology/0001/anything/v2/",
    "http://api.example.org/ontology/0001/anything/v2#Thing",
    "http://0.0.0.0/ontology/0001/anything/v2#Thing",
    "https://api.example.org/ontology/0001/anything/v2",
    "http://www.w3.org/2001/XMLSchema#string",
    "http://www.w3.org/2000/01/rdf-schema#label",
    "http://www.w3.org/2002/07/owl#Class",
    "http://www.w3.org/2002/07/owl",
    "http://example.org/with space",
    "http://example.org/t%C3%AAte",
    "https://schema.org/Person",
  )

  private val rejectedIris = List(
    "",
    "foo",
    "http://",
    "http://www.knora.org/ontology/0001/anything#Gemälde",
    "http://0.0.0.0:3333/ontology/0001/anything/v2#Gemälde",
    "http://example.org/ontology#Körperschaft",
    "ftp://www.knora.org/ontology/00FF/images",
    "https://www.knora.org/ontology/00FF/images",
    "https://0.0.0.0:3333/ontology/00FF/images/v2",
    "http://www.knora.org/",
    "http://api.knora.org/",
    "http://0.0.0.0:3333/",
    "http://www.knora.org/ontology",
    "http://api.knora.org/ontology",
    "http://0.0.0.0:3333/ontology",
    "http://www.knora.org/ontology/00FF/images/v2",
    "http://www.knora.org/ontology/00FF/images/simple/v2",
    "http://api.knora.org/ontology/00FF/images/v2",
    "http://api.knora.org/ontology/00FF/images/simple/v2",
    "http://api.knora.org/ontology/knora-api",
    "http://api.knora.org/ontology/v2",
    "http://api.knora.org/ontology/simple/v2",
    "http://0.0.0.0:3333/ontology/v2",
    "http://0.0.0.0:3333/ontology/0000/v2",
    "http://0.0.0.0:3333/ontology/ontology",
    "http://0.0.0.0:3333/ontology/0000/ontology",
    "http://0.0.0.0:3333/ontology/0000/simple/simple/v2",
    "http://0.0.0.0:3333/ontology/00FF/images/v2#1234",
    "http://0.0.0.0:3333/ontology/00FF/images/v2#",
    "http://0.0.0.0:3333/ontology/00FF/images/v2#t\u00eate",
    "http://0.0.0.0:3333/ontology/00FG/images/v2",
    "http://0.0.0.0:3333/ontology/images/v2",
    "http://0.0.0.0:3333/ontology/images/simple/v2",
    "http://0.0.0.0:3333/ontology/images/v2#bild",
    "http://0.0.0.0:3333/ontology/images/simple/v2#bild",
    "http://0.0.0.0:3333/ontology/shared/example/v2",
    "http://api.knora.org/ontology/shared/example/v2",
    "http://api.knora.org/ontology/shared/0111/example/simple/v2#Person",
    "http://www.knora.org/ontology/shared/example",
    "http://www.knora.org/ontology/shared/0111/example#Person",
    "http://0.0.0.0:3333/ontology/knora-api/v2",
    "http://www.knora.org/ontology/shared",
    "http://www.knora.org/ontology/0001/anything//",
    "http://www.knora.org/ontology//0001/anything",
    "http://www.knora.org/ontology/0001/foo/anything",
    "http://www.knora.org/ontology/foo/bar/knora-base",
    "http://api.knora.org/ontology/foo/bar/knora-api/v2",
    "http://0.0.0.0:3333/ontology/0001/anything/v2//",
    "http://www.knora.org/ontology/0001/anything#Thing#Thing",
    "http://www.knora.org/ontology/0001/anything?x=1",
    "http://www.w3.org/2001/XMLSchema#",
    "http://example.org/vocabulary#1234",
  )

  private def nestedObjects(clazz: Class[?]): List[AnyRef] =
    clazz.getDeclaredClasses.toList
      .filter(_.getName.endsWith("$"))
      .flatMap(nested => nested.getField("MODULE$").get(null) :: nestedObjects(nested))

  private val smartIriConstants: List[SmartIri] =
    nestedObjects(Class.forName(SmartIris.getClass.getName.stripSuffix("$"))).flatMap { obj =>
      obj.getClass.getDeclaredMethods.toList
        .filter(method => method.getReturnType == classOf[SmartIri] && method.getParameterCount == 0)
        .map(_.invoke(obj).asInstanceOf[SmartIri])
    }

  private def smartIriRejects(iri: String): Boolean = Try(iri.toSmartIri).isFailure

  private def agree(iri: DefinitionIri, smartIri: SmartIri): Boolean = {
    val internal = smartIri.toInternalSchema
    iri.toString == internal.toString &&
    iri.hashCode == internal.hashCode &&
    apiSchemas.forall(schema => write(iri, schema) == internal.toOntologySchema(schema).toString)
  }

  private def ownerAgrees(iri: OntologyIri, smartIri: SmartIri): Boolean = iri.owner match {
    case OntologyOwner.BuiltIn            => smartIri.isKnoraBuiltInDefinitionIri && smartIri.getProjectCode.isEmpty
    case OntologyOwner.Project(shortcode) => smartIri.getProjectCode.contains(shortcode.value)
  }

  private def agreesWithSmartIri(iri: String): Boolean = {
    val smartIri = iri.toSmartIri
    converter.read(iri) match {
      case Right(ReadIri.Ontology(ontologyIri, schema)) =>
        smartIri.isKnoraOntologyIri && smartIri.getOntologySchema.contains(schema) &&
        ownerAgrees(ontologyIri, smartIri) && agree(ontologyIri, smartIri)
      case Right(ReadIri.Entity(ontologyIri, name, schema)) =>
        smartIri.isKnoraEntityIri && smartIri.getOntologySchema.contains(schema) &&
        ownerAgrees(ontologyIri, smartIri) && agree(ontologyIri, smartIri.getOntologyFromEntity) &&
        agree(ClassIri(ontologyIri, name), smartIri) && agree(PropertyIri(ontologyIri, name), smartIri) &&
        agree(IndividualIri(ontologyIri, name), smartIri)
      case Right(ReadIri.External(externalIri)) =>
        !smartIri.isKnoraDefinitionIri && !smartIri.isKnoraDataIri &&
        externalIri.toString == smartIri.toString && externalIri.hashCode == smartIri.hashCode
      case Left(_) => false
    }
  }

  private def readClass(iri: String): Either[String, ClassIri] = converter.read(iri).flatMap {
    case ReadIri.Entity(ontologyIri, name, _) => Right(ClassIri(ontologyIri, name))
    case other                                => Left(s"not an entity: $other")
  }

  private def readOntology(iri: String): Either[String, OntologyIri] = converter.read(iri).flatMap {
    case ReadIri.Ontology(ontologyIri, _) => Right(ontologyIri)
    case other                            => Left(s"not an ontology: $other")
  }

  private def isExternal(iri: String): Boolean = converter.read(iri) match {
    case Right(ReadIri.External(_)) => true
    case _                          => false
  }

  private val paritySuite = suite("agrees with SmartIri on")(
    test("ontologies in all three schemas") {
      val iris = ontologies.flatMap((internal, simple, complex) => List(internal, simple, complex))
      assertTrue(iris.filterNot(agreesWithSmartIri).isEmpty)
    },
    test("entities in all three schemas") {
      val iris = entities.flatMap((internal, simple, complex) => List(internal, simple, complex))
      assertTrue(iris.filterNot(agreesWithSmartIri).isEmpty)
    },
    test("every source and target of the renamed entities") {
      val iris = OntologyConstants.CorrespondingIris.values.flatten.flatMap((from, to) => List(from, to)).toSet
      assertTrue(iris.size > 80, iris.filterNot(agreesWithSmartIri).isEmpty)
    },
    test("every constant in SmartIris") {
      val iris = smartIriConstants.map(_.toString)
      assertTrue(iris.size > 140, iris.filterNot(agreesWithSmartIri).isEmpty)
    },
    test("lower-case shortcodes in API IRIs, foreign hosts, and other vocabularies") {
      assertTrue(otherAcceptedIris.filterNot(agreesWithSmartIri).isEmpty)
    },
    test("the IRIs it rejects") {
      assertTrue(
        rejectedIris.filterNot(smartIriRejects).isEmpty,
        rejectedIris.filter(converter.read(_).isRight).isEmpty,
      )
    },
    test("the order and the iteration order of sets") {
      val smartIris = (smartIriConstants.map(_.toString) ++ entities.map(_._1))
        .map(_.toSmartIri)
        .filter(_.isKnoraInternalEntityIri)
        .distinct
      val classIris = smartIris.flatMap(iri => readClass(iri.toString).toOption)
      assertTrue(
        classIris.size == smartIris.size,
        classIris.sorted.map(_.toString) == smartIris.sorted.map(_.toString),
        classIris.toSet.toList.map(_.toString) == smartIris.toSet.toList.map(_.toString),
      )
    },
  )

  private val readWriteSuite = suite("reads and writes")(
    test("an ontology in every schema") {
      val actual = ontologies.map { (internal, simple, complex) =>
        List(internal, simple, complex).map(converter.read)
      }
      val expected = ontologies.map { (internal, _, _) =>
        val iri = readOntology(internal)
        List(InternalSchema, ApiV2Simple, ApiV2Complex).map(schema => iri.map(ReadIri.Ontology(_, schema)))
      }
      val written = ontologies.map((internal, _, _) =>
        readOntology(internal).map(iri => (iri.toString, write(iri, ApiV2Simple), write(iri, ApiV2Complex))),
      )
      assertTrue(actual == expected, written == ontologies.map(Right(_)))
    },
    test("an entity in every schema") {
      val written =
        for {
          (internal, simple, complex) <- entities
          iri                         <- List(internal, simple, complex)
        } yield readClass(iri).map(it => (it.toString, write(it, ApiV2Simple), write(it, ApiV2Complex)))
      assertTrue(written == entities.flatMap(it => List(Right(it), Right(it), Right(it))))
    },
    test("an individual in every schema") {
      val simple     = "http://api.knora.org/ontology/salsah-gui/simple/v2#SimpleText"
      val complex    = "http://api.knora.org/ontology/salsah-gui/v2#SimpleText"
      val individual = IndividualIri.from("http://www.knora.org/ontology/salsah-gui#SimpleText")
      assertTrue(
        individual.map(write(_, ApiV2Simple)) == Right(simple),
        individual.map(write(_, ApiV2Complex)) == Right(complex),
        converter.read(simple) == individual.map(it => ReadIri.Entity(it.ontologyIri, it.name, ApiV2Simple)),
        converter.read(complex) == individual.map(it => ReadIri.Entity(it.ontologyIri, it.name, ApiV2Complex)),
      )
    },
    test("every renamed entity as its counterpart") {
      val wrong = for {
        ((from, to), iris) <- OntologyConstants.CorrespondingIris.toList
        (source, target)   <- iris
        iri                 = readClass(source)
        actual              = to match {
                   case InternalSchema      => iri.map(_.toString)
                   case schema: ApiV2Schema => iri.map(write(_, schema))
                 }
        if actual != Right(target)
      } yield (from, to, source, actual)
      assertTrue(wrong.isEmpty)
    },
    test("an entity as an API IRI with its schema, but as an external IRI where its written form is one") {
      val textValue = readClass(OntologyConstants.KnoraBase.TextValue)
      assertTrue(
        textValue.map(converter.write(_, ApiV2Complex)).map {
          case apiIri: ApiIri => Some((apiIri.value, apiIri.schema))
          case _              => None
        } == Right(Some((OntologyConstants.KnoraApiV2Complex.TextValue, ApiV2Complex))),
        textValue.map(converter.write(_, ApiV2Simple)) == ExternalIri.from(OntologyConstants.Xsd.String),
      )
    },
    test("back as an external IRI exactly what it has written as one") {
      val iris = OntologyConstants.CorrespondingIris.collect { case ((InternalSchema, _), renamed) =>
        renamed.keys
      }.flatten.toList.distinct.flatMap(readClass(_).toOption)
      val written = for {
        iri    <- iris
        schema <- apiSchemas
      } yield converter.write(iri, schema)
      val wrong = written.filterNot {
        case externalIri: ExternalIri => converter.read(externalIri.value) == Right(ReadIri.External(externalIri))
        case apiIri: ApiIri           => !isExternal(apiIri.value)
      }
      assertTrue(written.exists(_.isInstanceOf[ExternalIri]), wrong.isEmpty)
    },
    test("an external IRI as it is") {
      assertTrue(
        converter.read(OntologyConstants.Xsd.String) ==
          ExternalIri.from(OntologyConstants.Xsd.String).map(ReadIri.External(_)),
        isExternal("http://api.example.org/ontology/0001/anything/v2#Thing"),
      )
    },
    test("back what it has written, except for the entities that share their written form with another one") {
      val iris =
        (smartIriConstants.map(_.toString) ++ entities.map(_._1) ++ OntologyConstants.CorrespondingIris.collect {
          case ((InternalSchema, _), renamed) => renamed.keys
        }.flatten).prepended(OntologyConstants.KnoraBase.ListNode).distinct.flatMap(readClass(_).toOption).distinct

      def notReadBack(schema: ApiV2Schema): Set[String] =
        iris.filterNot(iri => readClass(write(iri, schema)) == Right(iri)).map(_.toString).toSet

      val base = OntologyConstants.KnoraBase
      assertTrue(
        notReadBack(ApiV2Simple) == Set(
          base.TextValue,
          base.IntValue,
          base.BooleanValue,
          base.UriValue,
          base.DecimalValue,
          base.TimeValue,
          base.StillImageFileValue,
          base.StillImageExternalFileValue,
          base.StillImageVectorFileValue,
          base.MovingImageFileValue,
          base.AudioFileValue,
          base.DDDFileValue,
          base.TextFileValue,
          base.DocumentFileValue,
          base.ArchiveFileValue,
          base.ObjectDatatypeConstraint,
          base.ListNode,
        ),
        notReadBack(ApiV2Complex) == Set(
          base.ObjectDatatypeConstraint,
          OntologyConstants.KnoraAdmin.KnoraProject,
          OntologyConstants.KnoraAdmin.User,
        ),
      )
    },
  )

  private val differenceSuite = suite("differs from SmartIri: it")(
    test("rejects data IRIs, which SmartIri accepts") {
      val iris = List(
        "http://rdfh.ch/0001/a-thing",
        "http://rdfh.ch/0001/a-thing/values/abc",
        "http://rdfh.ch/0001/a-thing/values/abc/standoff/3",
        "http://rdfh.ch/projects/0001",
        "http://www.knora.org/data/0001/anything",
      )
      assertTrue(iris.forall(_.toSmartIri.isKnoraDataIri), iris.filter(converter.read(_).isRight).isEmpty)
    },
    test("rejects an internal IRI that names neither an owner nor a built-in ontology, which SmartIri accepts") {
      val iri = "http://www.knora.org/ontology/images"
      assertTrue(iri.toSmartIri.isKnoraOntologyIri, converter.read(iri).isLeft)
    },
    test("rejects a built-in name for a project ontology, which SmartIri takes for a built-in ontology") {
      val iris = List(
        "http://www.knora.org/ontology/0001/knora-base",
        "http://api.knora.org/ontology/0001/knora-api/v2",
      )
      assertTrue(iris.forall(_.toSmartIri.isKnoraBuiltInDefinitionIri), iris.filter(converter.read(_).isRight).isEmpty)
    },
    test("rejects the API name knora-api in an internal IRI, which SmartIri accepts") {
      val iri = "http://www.knora.org/ontology/knora-api#Resource"
      assertTrue(iri.toSmartIri.isKnoraInternalEntityIri, converter.read(iri).isLeft)
    },
    test("writes the shortcode of an internal IRI in upper case, while SmartIri keeps the lower case") {
      val iri = "http://www.knora.org/ontology/00ff/images#bild"
      assertTrue(
        iri.toSmartIri.toInternalSchema.toString == iri,
        readClass(iri).map(_.toString) == Right("http://www.knora.org/ontology/00FF/images#bild"),
      )
    },
    test("drops a trailing slash of an internal IRI, while SmartIri keeps it") {
      val iri = "http://www.knora.org/ontology/0001/anything/"
      assertTrue(
        iri.toSmartIri.toInternalSchema.toString == iri,
        readOntology(iri).map(_.toString) == Right("http://www.knora.org/ontology/0001/anything"),
      )
    },
    test("recognises a renamed entity in an unusual form of the ontology IRI, which SmartIri does not") {
      val iris = List(
        "http://api.knora.org/ontology/knora-api/v2/#valueAsString",
        "http://api.knora.org/ontology/knora-base/v2#valueAsString",
      )
      assertTrue(
        iris.forall(
          _.toSmartIri.toInternalSchema.toString == "http://www.knora.org/ontology/knora-base#valueAsString",
        ),
        iris.forall(readClass(_).map(_.toString) == Right(OntologyConstants.KnoraBase.ValueHasString)),
      )
    },
    test("writes an API IRI with the internal name of a renamed entity in its renamed form, while SmartIri keeps it") {
      val iri = "http://api.knora.org/ontology/knora-api/v2#valueHasString"
      assertTrue(
        iri.toSmartIri.toOntologySchema(ApiV2Complex).toString == iri,
        readClass(iri).map(write(_, ApiV2Complex)) == Right(OntologyConstants.KnoraApiV2Complex.ValueAsString),
      )
    },
    test("converts from one API schema to the other, which SmartIri refuses") {
      val simple  = "http://0.0.0.0:3333/ontology/0001/anything/simple/v2"
      val complex = "http://0.0.0.0:3333/ontology/0001/anything/v2"
      assertTrue(
        Try(simple.toSmartIri.toOntologySchema(ApiV2Complex)).isFailure,
        readOntology(simple).map(write(_, ApiV2Complex)) == Right(complex),
      )
    },
    test("reads the three forms of an IRI as equal, while SmartIri compares strings") {
      val (internal, simple, complex) = entities.last
      assertTrue(
        Set(internal, simple, complex).map(_.toSmartIri).size == 3,
        Set(internal, simple, complex).map(readClass).size == 1,
      )
    },
  )

  private val layerSuite = suite("layer")(
    test("takes the host of the project ontologies from the same configuration as StringFormatter.live") {
      val iri = "http://www.knora.org/ontology/0001/anything#Thing"
      for {
        converter <- ZIO.service[DefinitionIriConverter]
        formatter <- ZIO.service[StringFormatter]
      } yield assertTrue(
        readClass(iri).map(converter.write(_, ApiV2Complex).value) ==
          Right("http://api.example.org/ontology/0001/anything/v2#Thing"),
        readClass(iri).map(converter.write(_, ApiV2Complex).value) ==
          Right(formatter.toSmartIri(iri).toComplexSchema.toString),
      )
    },
  ).provide(
    AppConfig.layer >>> ZLayer.fromFunction((config: AppConfig) =>
      config.copy(knoraApi = config.knoraApi.copy(externalHost = "api.example.org", externalPort = 443)),
    ),
    DefinitionIriConverter.layer,
    StringFormatter.live,
  )

  override val spec: Spec[Any, Any] =
    suite("DefinitionIriConverter")(paritySuite, readWriteSuite, differenceSuite, layerSuite)
}
