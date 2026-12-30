/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.ApiV2Schema
import org.knora.webapi.ApiV2Simple
import org.knora.webapi.InternalSchema
import org.knora.webapi.OntologySchema
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.DefinitionIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.OntologyOwner

@RunWith(classOf[DspZTestJUnitRunner])
class DefinitionIriConverterSpec extends ZIOSpecDefault {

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

  private val otherApiForms: List[(String, String)] = List(
    ("http://0.0.0.0:3333/ontology/00ff/images/v2", "http://www.knora.org/ontology/00FF/images"),
    ("http://0.0.0.0:3333/ontology/00ff/images/simple/v2#bild", "http://www.knora.org/ontology/00FF/images#bild"),
    ("http://api.knora.org/ontology/knora-base/v2", "http://www.knora.org/ontology/knora-base"),
    ("http://api.knora.org/ontology/knora-base/v2#Resource", "http://www.knora.org/ontology/knora-base#Resource"),
    ("http://0.0.0.0:3333/ontology/0001/anything/v2/", "http://www.knora.org/ontology/0001/anything"),
  )

  private val externalIris: List[(String, String)] = List(
    "http://api.example.org/ontology/0001/anything/v2#Thing",
    "http://0.0.0.0/ontology/0001/anything/v2#Thing",
    "https://api.example.org/ontology/0001/anything/v2",
    "http://www.w3.org/2001/XMLSchema#string",
    "http://www.w3.org/2001/XMLSchema#integer",
    "http://www.w3.org/2000/01/rdf-schema#label",
    "http://www.w3.org/2002/07/owl#Class",
    "http://www.w3.org/2002/07/owl",
    "http://example.org/t%C3%AAte",
    "https://schema.org/Person",
  ).map(iri => (iri, iri)).appended(("http://example.org/with space", "http://example.org/with%20space"))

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
    "http://0.0.0.0:3333/ontology/knora-api/v2",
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

  private val knownIris: List[DefinitionIri | ExternalIri] =
    nestedObjects(Class.forName(KnownIris.getClass.getName.stripSuffix("$"))).flatMap { obj =>
      obj.getClass.getMethods.toList
        .filter(it => it.getDeclaringClass == obj.getClass && it.getParameterCount == 0)
        .map(_.invoke(obj))
        .collect { case iri: (DefinitionIri | ExternalIri) =>
          iri
        }
    }

  private val sharedOntologyIris: List[String] = for {
    (host, version) <- List(
                         ("www.knora.org", ""),
                         ("api.knora.org", "/v2"),
                         ("api.knora.org", "/simple/v2"),
                         ("0.0.0.0:3333", "/v2"),
                         ("0.0.0.0:3333", "/simple/v2"),
                       )
    path   <- List("shared", "shared/example", "shared/0000/example", "shared/0111/example")
    entity <- List("", "#Person")
  } yield s"http://$host/ontology/$path$version$entity"

  private def readClass(iri: String): Either[String, ClassIri] = converter.read(iri).flatMap {
    case ReadIri.Entity(ontologyIri, name, _) => Right(ClassIri(ontologyIri, name))
    case other                                => Left(s"not an entity: $other")
  }

  private def schemaOf(iri: String): Either[String, OntologySchema] = converter.read(iri).flatMap {
    case ReadIri.Entity(_, _, schema) => Right(schema)
    case other                        => Left(s"not an entity: $other")
  }

  private def readOntology(iri: String): Either[String, OntologyIri] = converter.read(iri).flatMap {
    case ReadIri.Ontology(ontologyIri, _) => Right(ontologyIri)
    case other                            => Left(s"not an ontology: $other")
  }

  private def internalForm(iri: String): Either[String, String] = converter.read(iri).map {
    case ReadIri.Ontology(ontologyIri, _)     => ontologyIri.value
    case ReadIri.Entity(ontologyIri, name, _) => ClassIri(ontologyIri, name).value
    case ReadIri.External(externalIri)        => externalIri.value
  }

  private def isExternal(iri: String): Boolean = converter.read(iri) match {
    case Right(ReadIri.External(_)) => true
    case _                          => false
  }

  private val readSuite = suite("reads")(
    test("the owner of an ontology in all three schemas") {
      val wrong = for {
        (internal, simple, complex) <- ontologies
        iri                         <- List(internal, simple, complex)
        expected                     = internal.split('/').toList.drop(4) match {
                     case code :: _ :: Nil => OntologyOwner.Project(Shortcode.unsafeFrom(code))
                     case _                => OntologyOwner.BuiltIn
                   }
        actual = readOntology(iri).map(_.owner)
        if actual != Right(expected)
      } yield (iri, actual)
      assertTrue(wrong.isEmpty)
    },
    test("lower-case shortcodes, the internal name of a built-in ontology and a trailing slash in API IRIs") {
      val wrong = otherApiForms.filter((iri, expected) => internalForm(iri) != Right(expected))
      assertTrue(wrong.isEmpty)
    },
    test("foreign hosts and other vocabularies as external IRIs, escaped where necessary") {
      val wrong = externalIris.filter((iri, expected) =>
        converter.read(iri) != ExternalIri.from(iri).map(ReadIri.External(_)) || internalForm(iri) != Right(expected),
      )
      assertTrue(wrong.isEmpty)
    },
    test("every constant in KnownIris as itself") {
      val wrong = knownIris.filter(iri => internalForm(iri.value) != Right(iri.value))
      assertTrue(knownIris.size > 140, wrong.isEmpty)
    },
    test("no IRI that is wrong or belongs to a schema that its host does not have") {
      assertTrue(rejectedIris.filter(converter.read(_).isRight).isEmpty)
    },
    test("no IRI of a shared ontology or of its entities, in every schema and with or without shortcode") {
      assertTrue(sharedOntologyIris.size == 40, sharedOntologyIris.filter(converter.read(_).isRight).isEmpty)
    },
    test("entities whose order and order of iteration in sets are those of their strings") {
      val iris      = (knownIris.collect { case iri: DefinitionIri => iri.value } ++ entities.map(_._1)).distinct
      val classIris = iris.flatMap(readClass(_).toOption)
      val strings   = classIris.map(_.value)
      assertTrue(
        classIris.size > 100,
        classIris.sorted.map(_.value) == strings.sorted,
        classIris.toSet.toList.map(_.value) == strings.toSet.toList,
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
      val schemas = entities.map((internal, simple, complex) => List(internal, simple, complex).map(schemaOf))
      assertTrue(
        written == entities.flatMap(it => List(Right(it), Right(it), Right(it))),
        schemas == entities.map(_ => List(InternalSchema, ApiV2Simple, ApiV2Complex).map(Right(_))),
      )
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
        (knownIris.map(_.value) ++ entities.map(_._1) ++ OntologyConstants.CorrespondingIris.collect {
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

  private val specialCaseSuite = suite("in special cases")(
    test("rejects data IRIs") {
      val iris = List(
        "http://rdfh.ch/0001/a-thing",
        "http://rdfh.ch/0001/a-thing/values/abc",
        "http://rdfh.ch/0001/a-thing/values/abc/standoff/3",
        "http://rdfh.ch/projects/0001",
        "http://rdfh.ch/Ef9heHjPWDS7dMR_gGax2Q",
        "http://www.knora.org/data/0001/anything",
      )
      assertTrue(iris.filter(converter.read(_).isRight).isEmpty)
    },
    test("rejects an internal IRI that names neither an owner nor a built-in ontology") {
      assertTrue(converter.read("http://www.knora.org/ontology/images").isLeft)
    },
    test("rejects a built-in name for a project ontology") {
      val iris = List(
        "http://www.knora.org/ontology/0001/knora-base",
        "http://api.knora.org/ontology/0001/knora-api/v2",
      )
      assertTrue(iris.filter(converter.read(_).isRight).isEmpty)
    },
    test("rejects the API name knora-api in an internal IRI") {
      assertTrue(converter.read("http://www.knora.org/ontology/knora-api#Resource").isLeft)
    },
    test("writes the shortcode of an internal IRI in upper case") {
      assertTrue(
        internalForm("http://www.knora.org/ontology/00ff/images#bild") ==
          Right("http://www.knora.org/ontology/00FF/images#bild"),
      )
    },
    test("drops a trailing slash of an internal IRI") {
      assertTrue(
        internalForm("http://www.knora.org/ontology/0001/anything/") ==
          Right("http://www.knora.org/ontology/0001/anything"),
      )
    },
    test("recognises a renamed entity in an unusual form of the ontology IRI") {
      val iris = List(
        "http://api.knora.org/ontology/knora-api/v2/#valueAsString",
        "http://api.knora.org/ontology/knora-base/v2#valueAsString",
      )
      assertTrue(iris.forall(internalForm(_) == Right(OntologyConstants.KnoraBase.ValueHasString)))
    },
    test("writes an API IRI with the internal name of a renamed entity in its renamed form") {
      assertTrue(
        readClass("http://api.knora.org/ontology/knora-api/v2#valueHasString").map(write(_, ApiV2Complex)) ==
          Right(OntologyConstants.KnoraApiV2Complex.ValueAsString),
      )
    },
    test("converts from one API schema to the other") {
      assertTrue(
        readOntology("http://0.0.0.0:3333/ontology/0001/anything/simple/v2").map(write(_, ApiV2Complex)) ==
          Right("http://0.0.0.0:3333/ontology/0001/anything/v2"),
      )
    },
    test("reads the three forms of an IRI as equal") {
      val (internal, simple, complex) = entities.last
      assertTrue(Set(internal, simple, complex).map(readClass) == Set(ClassIri.from(internal)))
    },
  )

  private val urlPathSuite = suite("ontologyAtUrlPath")(
    test("puts a built-in ontology on the central host and any other on the host of the project ontologies") {
      val paths = List(
        "/ontology/knora-api/v2",
        "/ontology/knora-api/simple/v2",
        "/ontology/standoff/v2",
        "/ontology/0001/anything/v2",
        "/ontology/00ff/images/simple/v2",
      )
      assertTrue(
        paths.map(converter.ontologyAtUrlPath) == List(
          Some("http://api.knora.org/ontology/knora-api/v2"),
          Some("http://api.knora.org/ontology/knora-api/simple/v2"),
          Some("http://api.knora.org/ontology/standoff/v2"),
          Some("http://0.0.0.0:3333/ontology/0001/anything/v2"),
          Some("http://0.0.0.0:3333/ontology/00ff/images/simple/v2"),
        ),
      )
    },
    test("leaves it to reading to refuse a path that has the form of an ontology's path but names none") {
      val paths = List(
        "/ontology/anything/v2",
        "/ontology/0001/knora-api/v2",
        "/ontology/simple/v2",
        "/ontology/0001/simple/v2",
        "/ontology/0001/owl/v2",
      )
      val iris = paths.flatMap(converter.ontologyAtUrlPath)
      assertTrue(iris.size == paths.size, iris.filter(converter.read(_).isRight).isEmpty)
    },
    test("knows no other path") {
      val paths = List(
        "",
        "/ontology/v2",
        "/ontology/0001/anything",
        "/ontology/0001/anything/v3",
        "/ontology/0001/anything/v2/",
        "/ontology/0001/anything/v2/x",
        "/ontology/0001/anything/v2#Thing",
        "/ontology/00G1/anything/v2",
        "/ontology/0001/1x/v2",
        "/ontology/0001/0803/anything/v2",
        "/v2/ontology/0001/anything/v2",
      )
      assertTrue(paths.flatMap(converter.ontologyAtUrlPath).isEmpty)
    },
  )

  private val layerSuite = suite("layer")(
    test("takes the host of the project ontologies from the external host and port of the configuration") {
      for {
        converter <- ZIO.service[DefinitionIriConverter]
      } yield assertTrue(
        readClass("http://www.knora.org/ontology/0001/anything#Thing").map(converter.write(_, ApiV2Complex).value) ==
          Right("http://api.example.org/ontology/0001/anything/v2#Thing"),
      )
    },
  ).provide(
    AppConfig.layer >>> ZLayer.fromFunction((config: AppConfig) =>
      config.copy(knoraApi = config.knoraApi.copy(externalHost = "api.example.org", externalPort = 443)),
    ),
    DefinitionIriConverter.layer,
  )

  override val spec: Spec[Any, Any] =
    suite("DefinitionIriConverter")(readSuite, readWriteSuite, specialCaseSuite, urlPathSuite, layerSuite)
}
