/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import org.junit.runner.RunWith
import zio.test.*

import scala.compiletime.testing.typeCheckErrors

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.ontology.domain.model.OntologyName

@RunWith(classOf[DspZTestJUnitRunner])
class DefinitionIrisSpec extends ZIOSpecDefault {

  private val code0001 = Shortcode.unsafeFrom("0001")
  private val code0111 = Shortcode.unsafeFrom("0111")

  private def ontology(owner: OntologyOwner, name: String): Either[String, OntologyIri] =
    OntologyIri.from(owner, OntologyName.unsafeFrom(name))

  private val anything = ontology(OntologyOwner.Project(code0001), "anything")

  private val ontologyIriSuite = suite("OntologyIri")(
    test("has the internal IRI as its string") {
      assertTrue(
        ontology(OntologyOwner.BuiltIn, "knora-base").map(_.toString) ==
          Right("http://www.knora.org/ontology/knora-base"),
        anything.map(_.toString) == Right("http://www.knora.org/ontology/0001/anything"),
      )
    },
    test("exists for the built-in owner only with the internal name of a built-in ontology") {
      val names    = List("knora-base", "knora-admin", "salsah-gui", "standoff", "knora-api", "anything")
      val accepted = names.filter(ontology(OntologyOwner.BuiltIn, _).isRight)
      assertTrue(accepted == List("knora-base", "knora-admin", "salsah-gui", "standoff"))
    },
    test("does not exist for a project with the name of a built-in ontology") {
      val names    = List("knora-base", "knora-admin", "salsah-gui", "standoff", "knora-api")
      val accepted = names.filter(ontology(OntologyOwner.Project(code0001), _).isRight)
      assertTrue(accepted.isEmpty)
    },
  )

  private val entityIriSuite = suite("ClassIri, PropertyIri and IndividualIri")(
    test("are made from an ontology and a name") {
      assertTrue(
        anything.flatMap(_.makeClass("Thing")).map(_.toString) ==
          Right("http://www.knora.org/ontology/0001/anything#Thing"),
        anything.flatMap(_.makeProperty("hasText")).map(_.toString) ==
          Right("http://www.knora.org/ontology/0001/anything#hasText"),
        ontology(OntologyOwner.BuiltIn, "salsah-gui").flatMap(_.makeIndividual("SimpleText")).map(_.toString) ==
          Right("http://www.knora.org/ontology/salsah-gui#SimpleText"),
        anything.flatMap(_.makeClass("Thing")).map(_.ontologyIri) == anything,
      )
    },
    test("are not made from an invalid name") {
      val invalid  = List("", "1234", "a b", "a#b", "a/b", "-a", "\u00e4", "a\n")
      val accepted =
        invalid.filter(name =>
          anything.exists(iri =>
            List(iri.makeClass(name), iri.makeProperty(name), iri.makeIndividual(name)).exists(_.isRight),
          ),
        )
      assertTrue(accepted.isEmpty)
    },
    test("are never equal to each other") {
      val iris: List[Either[String, Any]] = List(
        anything.flatMap(_.makeClass("name")),
        anything.flatMap(_.makeProperty("name")),
        anything.flatMap(_.makeIndividual("name")),
      )
      assertTrue(iris.forall(_.isRight), iris.toSet.size == 3)
    },
    test("are equal if their parts are") {
      assertTrue(
        anything.flatMap(_.makeClass("Thing")) == anything.flatMap(_.makeClass("Thing")),
        anything.flatMap(_.makeClass("Thing")) != anything.flatMap(_.makeClass("BlueThing")),
        anything.flatMap(_.makeProperty("hasText")) !=
          ontology(OntologyOwner.Project(code0111), "anything").flatMap(_.makeProperty("hasText")),
      )
    },
    test("have the hash code of their string") {
      val iris = anything.toOption.toList ++
        anything.flatMap(_.makeClass("Thing")).toOption ++
        anything.flatMap(_.makeProperty("hasText")).toOption ++
        anything.flatMap(_.makeIndividual("Individual")).toOption
      assertTrue(iris.size == 4, iris.forall(iri => iri.hashCode == iri.toString.hashCode))
    },
    test("are ordered by their string, also when mixed") {
      val iris: List[DefinitionIri] = List(
        anything.flatMap(_.makeProperty("hasText")).toOption,
        ontology(OntologyOwner.Project(code0111), "example").toOption,
        anything.flatMap(_.makeClass("Thing")).toOption,
        ontology(OntologyOwner.BuiltIn, "knora-base").toOption,
        anything.toOption,
      ).flatten
      val classes: List[ClassIri] = List("C", "A", "B").flatMap(n => anything.flatMap(_.makeClass(n)).toOption)
      assertTrue(
        iris.size == 5,
        iris.sorted.map(_.toString) == iris.map(_.toString).sorted,
        classes.sorted.map(_.name.value) == List("A", "B", "C"),
      )
    },
  )

  private val shortNameSuite = suite("The short name")(
    test("names the owner, the ontology and the entity, without a hostname") {
      val iris = List(
        "http://www.knora.org/ontology/0001/anything",
        "http://www.knora.org/ontology/0001/anything#Thing",
      )
      val shortNames = iris.map(iri => OntologyIri.from(iri).orElse(ClassIri.from(iri)).map(_.shortName))
      assertTrue(
        shortNames == List(
          Right("0001/anything"),
          Right("0001/anything:Thing"),
        ),
      )
    },
    test("uses the names of the complex API schema for built-in definitions") {
      val iris = List("knora-base#hasValue", "knora-base#objectClassConstraint", "salsah-gui#guiOrder")
      assertTrue(
        iris.map(it => PropertyIri.from(s"http://www.knora.org/ontology/$it").map(_.shortName)) ==
          List(Right("knora-api:hasValue"), Right("knora-api:objectType"), Right("salsah-gui:guiOrder")),
      )
    },
    test("of an external IRI is the whole IRI") {
      assertTrue(ExternalIri.from("https://schema.org/name").map(_.shortName) == Right("https://schema.org/name"))
    },
  )

  private val comparisonSuite = {
    import scala.language.strictEquality

    val cls: ClassIri         = ClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#Resource")
    val clsRef: ClassRef      = cls
    val property: PropertyIri = PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasValue")

    suite("Comparing definition IRIs")(
      test("compiles for the same kind") {
        val errors = typeCheckErrors("clsRef == cls") ++ typeCheckErrors("Option(cls) == Option(clsRef)")
        assertTrue(errors.isEmpty, clsRef == cls)
      },
      test("does not compile for different kinds or a string") {
        val errors = List(
          typeCheckErrors("cls == property"),
          typeCheckErrors("clsRef == property"),
          typeCheckErrors("cls == cls.ontologyIri"),
          typeCheckErrors("cls == cls.value"),
          typeCheckErrors("Option(cls) == Option(property)"),
          typeCheckErrors("List(cls).exists(_ == property)"),
        )
        assertTrue(property.value.nonEmpty, errors.forall(_.exists(_.message.contains("cannot be compared"))))
      },
    )
  }

  private val internalIriSuite = suite("An internal IRI, without a hostname or a converter,")(
    test("is read as the type that the caller names") {
      assertTrue(
        OntologyIri.from("http://www.knora.org/ontology/0001/anything") == anything,
        ClassIri.from("http://www.knora.org/ontology/0001/anything#Thing") == anything.flatMap(_.makeClass("Thing")),
        PropertyIri.from("http://www.knora.org/ontology/0001/anything#hasText") ==
          anything.flatMap(_.makeProperty("hasText")),
        IndividualIri.from("http://www.knora.org/ontology/salsah-gui#SimpleText") ==
          ontology(OntologyOwner.BuiltIn, "salsah-gui").flatMap(_.makeIndividual("SimpleText")),
      )
    },
    test("is refused as an ontology if it has an entity name, and as an entity if it has none") {
      val ontologyIri = "http://www.knora.org/ontology/0001/anything"
      val entityIri   = "http://www.knora.org/ontology/0001/anything#name"
      assertTrue(
        OntologyIri.from(entityIri).isLeft,
        ClassIri.from(ontologyIri).isLeft,
        PropertyIri.from(ontologyIri).isLeft,
        IndividualIri.from(ontologyIri).isLeft,
      )
    },
    test("is the only form that is read") {
      val iris = List(
        "http://api.knora.org/ontology/knora-api/v2#Resource",
        "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
        "http://www.knora.org/ontology/0001/anything/v2#Thing",
        "https://www.knora.org/ontology/0001/anything#Thing",
        "http://www.w3.org/2000/01/rdf-schema#label",
        "http://rdfh.ch/0001/a-thing",
        "anything#Thing",
        "",
      )
      assertTrue(iris.filter(ClassIri.from(_).isRight).isEmpty)
    },
  )

  private val linkSuite = suite("PropertyIri of a link")(
    test("converts to the link value property and back") {
      val link      = anything.flatMap(_.makeProperty("hasOtherThing"))
      val linkValue = anything.flatMap(_.makeProperty("hasOtherThingValue"))
      assertTrue(
        link.isRight,
        link.map(_.toLinkValueProperty) == linkValue,
        linkValue.flatMap(_.toLinkProperty) == link,
      )
    },
    test("does not convert to a link property if the name does not end with 'Value' or is nothing else") {
      val names     = List("hasOtherThing", "Value", "hasValues")
      val converted = names.filter(name => anything.flatMap(_.makeProperty(name)).flatMap(_.toLinkProperty).isRight)
      assertTrue(converted.isEmpty)
    },
  )

  private val externalIriSuite = suite("ExternalIri")(
    test("is made from an IRI of another vocabulary") {
      val iris = List(
        "http://www.w3.org/2001/XMLSchema#string",
        "http://www.w3.org/2000/01/rdf-schema#label",
        "https://schema.org/Person",
      )
      assertTrue(iris.map(ExternalIri.from(_).map(_.toString)) == iris.map(Right(_)))
    },
    test("is not made from a definition IRI, a data IRI or an invalid IRI") {
      val iris = List(
        "http://www.knora.org/ontology/0001/anything#Thing",
        "http://api.knora.org/ontology/knora-api/v2#Resource",
        "http://rdfh.ch/0001/a-thing",
        "foo",
        "",
        "http://example.org/vocabulary#1234",
      )
      assertTrue(iris.filter(ExternalIri.from(_).isRight).isEmpty)
    },
    test("has the hash code of its string and is ordered by it") {
      val iris = List("https://schema.org/Person", "http://example.org/b", "http://example.org/a")
        .flatMap(ExternalIri.from(_).toOption)
      assertTrue(
        iris.size == 3,
        iris.forall(iri => iri.hashCode == iri.toString.hashCode),
        iris.sorted.map(_.toString) == iris.map(_.toString).sorted,
      )
    },
    test("can be made from an IRI on the host of the project ontologies, because only the converter knows that host") {
      assertTrue(ExternalIri.from("http://0.0.0.0:3333/ontology/0001/anything/v2#Thing").isRight)
    },
  )

  override val spec: Spec[Any, Nothing] =
    suite("Definition IRIs")(
      ontologyIriSuite,
      entityIriSuite,
      shortNameSuite,
      comparisonSuite,
      internalIriSuite,
      linkSuite,
      externalIriSuite,
    )
}
