/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import eu.timepit.refined.types.string.NonEmptyString
import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import java.time.Instant
import java.util.UUID

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.api.v2.ontologies.ChangeOntologyMetadataRequestV2
import org.knora.webapi.slice.api.v2.ontologies.CreateClassRequestV2
import org.knora.webapi.slice.api.v2.ontologies.OntologyV2RequestParser
import org.knora.webapi.slice.common.JsonLdTestUtil.JsonLdTransformations
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.domain.LanguageCode.DE
import org.knora.webapi.slice.common.domain.LanguageCode.EN
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.domain.model.Cardinality.ZeroOrOne
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PredicateObject
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyV2RequestParserSpec extends ZIOSpecDefault {
  private val parser = ZIO.serviceWithZIO[OntologyV2RequestParser]

  private val ontologyIri  = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val lastModified = Instant.parse("2017-12-19T15:23:42.166Z")

  private val changeOntologyMetadataRequestV2Suite =
    suite("ChangeOntologyMetadataRequestV2")(
      test("should parse correct jsonLd") {
        val jsonLd: String =
          s"""
             |{
             |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
             |  "@type" : "owl:Ontology",
             |  "knora-api:lastModificationDate" : {
             |    "@type" : "xsd:dateTimeStamp",
             |    "@value" : "2017-12-19T15:23:42.166Z"
             |  },
             |  "rdfs:label" : {
             |    "@language" : "en",
             |    "@value" : "Some Label"
             |  },
             |  "rdfs:comment" : {
             |    "@language" : "en",
             |    "@value" : "Some Comment"
             |  },
             |  "@context" : {
             |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "owl" : "http://www.w3.org/2002/07/owl#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}
             |""".stripMargin

        check(JsonLdTransformations.allGen) { t =>
          for {
            uuid <- Random.nextUUID
            req  <- parser(_.changeOntologyMetadataRequestV2(t(jsonLd), uuid))
          } yield assertTrue(
            req == ChangeOntologyMetadataRequestV2(
              ontologyIri,
              Some("Some Label"),
              Some(NonEmptyString.unsafeFrom("Some Comment")),
              lastModified,
              uuid,
            ),
          )
        }
      },
      test("should parse correct jsonLd without optional fields") {
        val instant        = Instant.parse("2017-12-19T15:23:42.166Z")
        val jsonLd: String =
          s"""
             |{
             |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
             |  "@type" : "owl:Ontology",
             |  "knora-api:lastModificationDate" : {
             |    "@type" : "xsd:dateTimeStamp",
             |    "@value" : "2017-12-19T15:23:42.166Z"
             |  },
             |  "@context" : {
             |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "owl" : "http://www.w3.org/2002/07/owl#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}
             |""".stripMargin

        check(JsonLdTransformations.allGen) { t =>
          for {
            uuid <- Random.nextUUID
            req  <- parser(_.changeOntologyMetadataRequestV2(t(jsonLd), uuid))
          } yield assertTrue(
            req == ChangeOntologyMetadataRequestV2(
              ontologyIri,
              None,
              None,
              instant,
              uuid,
            ),
          )
        }
      },
    )

  private val createOntologyProject = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")

  private def createOntologyJson(isShared: String, comment: String): String =
    s"""
       |{
       |  "knora-api:ontologyName": "useless",
       |  "knora-api:attachedToProject": {
       |    "@id": "$createOntologyProject"
       |  },
       |  $isShared
       |  "rdfs:label": "Label",
       |  "rdfs:comment": "$comment",
       |  "@context": {
       |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#"
       |  }
       |}""".stripMargin

  private val createOntologySuite = suite("CreateOntologyRequestV2")(
    test("should succeed without isShared and with isShared set to false") {
      val comment = NonEmptyString.unsafeFrom("Comment")
      checkAll(Gen.fromIterable(Seq("", """"knora-api:isShared": false,"""))) { isShared =>
        for {
          uuid   <- Random.nextUUID
          actual <- parser(_.createOntologyRequestV2(createOntologyJson(isShared, comment.value), uuid))
        } yield assertTrue(
          actual == CreateOntologyRequestV2("useless", createOntologyProject, "Label", Some(comment), uuid),
        )
      }
    },
    test("should reject isShared set to true") {
      for {
        uuid   <- Random.nextUUID
        either <-
          parser(
            _.createOntologyRequestV2(createOntologyJson(""""knora-api:isShared": true,""", "Comment"), uuid),
          ).either
      } yield assertTrue(
        either == Left("Shared ontologies are not supported: leave out knora-api:isShared or set it to false"),
      )
    },
    test("should reject an empty comment") {
      for {
        uuid   <- Random.nextUUID
        either <- parser(_.createOntologyRequestV2(createOntologyJson("", ""), uuid)).either
      } yield assertTrue(either == Left("Ontology comment may not be empty"))
    },
  )

  private val classDef = ClassDefinition(
    predicates = Map(
      KnownIris.Rdf.Type -> Predicate(
        predicateIri = KnownIris.Rdf.Type,
        objects = Seq(IriObject(ExternalIri.unsafeFrom("http://www.w3.org/2002/07/owl#Class"))),
      ),
      KnownIris.Rdfs.Label -> Predicate(
        predicateIri = KnownIris.Rdfs.Label,
        objects = Seq(
          StringLiteralV2.from("An English label", LanguageCode.EN),
          StringLiteralV2.from("Ein deutsches Label", LanguageCode.DE),
        ),
      ),
      KnownIris.Rdfs.Comment -> Predicate(
        predicateIri = KnownIris.Rdfs.Comment,
        objects = Seq(
          StringLiteralV2.from("An English comment", LanguageCode.EN),
          StringLiteralV2.from("Ein deutscher Kommentar", LanguageCode.DE),
        ),
      ),
    ),
    classIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#WildThing"),
    directCardinalities = Map(
      PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasName") -> KnoraCardinalityInfo(
        ZeroOrOne,
      ),
    ),
    subClassOf = Set(ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")),
  )

  private val createClassRequest = suite("CreateClassRequest")(
    test("should parse correct jsonLd") {
      val jsonLd: String =
        s"""
           |{
           |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
           |  "@type" : "owl:Ontology",
           |  "knora-api:lastModificationDate" : {
           |    "@type" : "xsd:dateTimeStamp",
           |    "@value" : "2017-12-19T15:23:42.166Z"
           |  },
           |  "@graph" : [ {
           |    "@id" : "anything:WildThing",
           |    "@type" : "owl:Class",
           |    "rdfs:label" : [
           |      {
           |        "@language" : "en",
           |        "@value" : "An English label"
           |      },
           |      {
           |        "@language" : "de",
           |        "@value" : "Ein deutsches Label"
           |      }
           |    ],
           |    "rdfs:comment" :  [
           |      {
           |        "@language" : "en",
           |        "@value" : "An English comment"
           |      },
           |      {
           |        "@language" : "de",
           |        "@value" : "Ein deutscher Kommentar"
           |      }
           |    ],
           |    "rdfs:subClassOf" : [ {
           |      "@id" : "anything:Thing"
           |    }, {
           |      "@type": "owl:Restriction",
           |      "owl:maxCardinality": 1,
           |      "owl:onProperty": {
           |        "@id" : "anything:hasName"
           |      }
           |    } ]
           |  } ],
           |  "@context" : {
           |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "owl" : "http://www.w3.org/2002/07/owl#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}
            """.stripMargin

      check(JsonLdTransformations.allGen) { t =>
        for {
          uuid <- Random.nextUUID
          req  <- parser(_.createClassRequestV2(t(jsonLd), uuid))
        } yield assertTrue(
          req == CreateClassRequestV2(classDef, lastModified, uuid),
        )
      }
    },
    test("should allow an external subclassOf IRI") {
      val jsonLd: String =
        s"""
           |{
           |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
           |  "@type" : "owl:Ontology",
           |  "knora-api:lastModificationDate" : {
           |    "@type" : "xsd:dateTimeStamp",
           |    "@value" : "2017-12-19T15:23:42.166Z"
           |  },
           |  "@graph" : [ {
           |    "@id" : "anything:WildThing",
           |    "@type" : "owl:Class",
           |    "rdfs:subClassOf" : { "@id" : "external:Ext" }
           |  } ],
           |  "@context" : {
           |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "owl" : "http://www.w3.org/2002/07/owl#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#",
           |    "external" : "http://example.com#"
           |  }
           |}
            """.stripMargin

      check(JsonLdTransformations.allGen) { t =>
        for {
          uuid <- Random.nextUUID
          req  <- parser(_.createClassRequestV2(t(jsonLd), uuid))
        } yield assert(req.classDefinition.subClassOf.map(_.value))(hasSameElements(List("http://example.com#Ext")))
      }
    },
    test("reject a definition with an invalid class iri") {
      val jsonLd =
        s"""
           |{
           |  "@id" : "http://0.0.0.0:3333/ontology/0001/incunabula/v2",
           |  "@type" : "owl:Ontology",
           |  "knora-api:lastModificationDate" : {
           |    "@type" : "xsd:dateTimeStamp",
           |    "@value" : "2017-12-19T15:23:42.166Z"
           |  },
           |  "@graph" : [ {
           |    "@id" : "anything:WildThing",
           |    "@type" : "owl:Class",
           |    "rdfs:label" : {
           |      "@language" : "en",
           |      "@value" : "An English Label"
           |    },
           |    "rdfs:comment" : {
           |      "@language" : "en",
           |      "@value" : "An English Comment"
           |    },
           |    "rdfs:subClassOf" : [ {
           |      "@id" : "anything:Thing"
           |    }, {
           |      "@type": "owl:Restriction",
           |      "owl:maxCardinality": 1,
           |      "owl:onProperty": {
           |        "@id" : "anything:hasName"
           |      }
           |    } ]
           |  } ],
           |  "@context" : {
           |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "owl" : "http://www.w3.org/2002/07/owl#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}
               """.stripMargin
      check(JsonLdTransformations.allGen) { t =>
        for {
          uuid <- Random.nextUUID
          exit <- parser(_.createClassRequestV2(t(jsonLd), uuid)).exit
        } yield assertTrue(
          exit == Exit.fail(
            "Ontology for class '0001/anything:WildThing' does not match ontology 0001/incunabula",
          ),
        )
      }
    },
  )

  private val changeClassLabelOrCommentSuite = suite("ChangeClassLabelOrCommentRequestV2")(
    test("should update label") {
      val jsonLd: String =
        s"""
           |{
           |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
           |  "@type" : "owl:Ontology",
           |  "knora-api:lastModificationDate" : {
           |    "@type" : "xsd:dateTimeStamp",
           |    "@value" : "2017-12-19T15:23:42.166Z"
           |  },
           |  "@graph" : [ {
           |    "@id" : "anything:WildThing",
           |    "@type" : "owl:Class",
           |    "rdfs:label" : [
           |      {
           |        "@language" : "en",
           |        "@value" : "An English label"
           |      },
           |      {
           |        "@language" : "de",
           |        "@value" : "Ein deutsches Label"
           |      }
           |    ]
           |  } ],
           |  "@context" : {
           |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "owl" : "http://www.w3.org/2002/07/owl#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}
            """.stripMargin
      check(JsonLdTransformations.allGen) { t =>
        for {
          uuid   <- Random.nextUUID
          actual <- parser(_.changeClassLabelsOrCommentsRequestV2(t(jsonLd), uuid))
        } yield assertTrue(
          actual == ChangeClassLabelsOrCommentsRequestV2(
            ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#WildThing"),
            LabelOrComment.Label,
            Seq(
              StringLiteralV2.from("Ein deutsches Label", LanguageCode.DE),
              StringLiteralV2.from("An English label", LanguageCode.EN),
            ),
            lastModified,
            uuid,
          ),
        )
      }
    },
    test("should update comment") {
      val jsonLd: String =
        s"""
           |{
           |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
           |  "@type" : "owl:Ontology",
           |  "knora-api:lastModificationDate" : {
           |    "@type" : "xsd:dateTimeStamp",
           |    "@value" : "2017-12-19T15:23:42.166Z"
           |  },
           |  "@graph" : [ {
           |    "@id" : "anything:WildThing",
           |    "@type" : "owl:Class",
           |    "rdfs:comment" : [
           |      {
           |        "@language" : "en",
           |        "@value" : "An English comment"
           |      },
           |      {
           |        "@language" : "de",
           |        "@value" : "Ein deutscher Kommentar"
           |      }
           |    ]
           |  } ],
           |  "@context" : {
           |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
           |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
           |    "owl" : "http://www.w3.org/2002/07/owl#",
           |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
           |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
           |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
           |  }
           |}
            """.stripMargin
      check(JsonLdTransformations.allGen) { t =>
        for {
          uuid   <- Random.nextUUID
          actual <- parser(_.changeClassLabelsOrCommentsRequestV2(t(jsonLd), uuid))
        } yield assertTrue(
          actual == ChangeClassLabelsOrCommentsRequestV2(
            ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#WildThing"),
            LabelOrComment.Comment,
            Seq(
              StringLiteralV2.from("Ein deutscher Kommentar", LanguageCode.DE),
              StringLiteralV2.from("An English comment", LanguageCode.EN),
            ),
            lastModified,
            uuid,
          ),
        )
      }
    },
  )

  private val propertySuite = suite("property requests")(
    suite("createProperty")(
      test("should parse a valid request") {
        val jsonLd =
          s"""
             |{
             |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
             |  "@type" : "owl:Ontology",
             |  "knora-api:lastModificationDate" : {
             |    "@type" : "xsd:dateTimeStamp",
             |    "@value" : "$lastModified"
             |  },
             |  "@graph" : [ {
             |    "@id" : "anything:hasName",
             |    "@type" : "owl:ObjectProperty",
             |    "knora-api:subjectType" : {
             |      "@id" : "anything:Thing"
             |    },
             |    "knora-api:objectType" : {
             |      "@id" : "knora-api:TextValue"
             |    },
             |    "rdfs:comment" : [ {
             |      "@language" : "en",
             |      "@value" : "The name of a 'Thing'"
             |    }, {
             |      "@language" : "de",
             |      "@value" : "Der Name eines Dinges"
             |    } ],
             |    "rdfs:label" : [ {
             |      "@language" : "en",
             |      "@value" : "has name"
             |    }, {
             |      "@language" : "de",
             |      "@value" : "hat Namen"
             |    } ],
             |    "rdfs:subPropertyOf" : [ {
             |      "@id" : "knora-api:hasValue"
             |    }, {
             |      "@id" : "http://schema.org/name"
             |    } ]
             |  } ],
             |  "@context" : {
             |    "rdf" : "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
             |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
             |    "owl" : "http://www.w3.org/2002/07/owl#",
             |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
             |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
             |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
             |  }
             |}
                """.stripMargin

        val propertyDef = PropertyDefinition(
          propertyIri = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasName"),
          predicates = Map(
            KnownIris.Rdf.Type -> Predicate(
              predicateIri = KnownIris.Rdf.Type,
              objects = Seq(IriObject(ExternalIri.unsafeFrom("http://www.w3.org/2002/07/owl#ObjectProperty"))),
            ),
            KnownIris.KnoraBase.SubjectClassConstraint -> Predicate(
              predicateIri = KnownIris.KnoraBase.SubjectClassConstraint,
              objects = Seq(IriObject(ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing"))),
            ),
            KnownIris.KnoraBase.ObjectClassConstraint -> Predicate(
              predicateIri = KnownIris.KnoraBase.ObjectClassConstraint,
              objects = Seq(IriObject(ClassIri.unsafeFrom("http://www.knora.org/ontology/knora-base#TextValue"))),
            ),
            KnownIris.Rdfs.Label -> Predicate(
              predicateIri = KnownIris.Rdfs.Label,
              objects = Seq(
                StringLiteralV2.from("has name", EN),
                StringLiteralV2.from("hat Namen", DE),
              ),
            ),
            KnownIris.Rdfs.Comment -> Predicate(
              predicateIri = KnownIris.Rdfs.Comment,
              objects = Seq(
                StringLiteralV2.from("The name of a 'Thing'", EN),
                StringLiteralV2.from("Der Name eines Dinges", DE),
              ),
            ),
          ),
          subPropertyOf = Set(
            PropertyIri.unsafeFrom("http://www.knora.org/ontology/knora-base#hasValue"),
            ExternalIri.unsafeFrom("http://schema.org/name"),
          ),
        )
        check(JsonLdTransformations.allGen) { t =>
          for {
            apiRequestId <- Random.nextUUID
            actual       <- parser(_.createPropertyRequestV2(t(jsonLd), apiRequestId))
          } yield assertTrue(actual == CreatePropertyRequestV2(propertyDef, lastModified, apiRequestId))
        }
      },
    ),
  )

  private def propertyRequest(objectType: String, guiElement: String, predicate: String, guiAttributes: String*) =
    s"""
       |{
       |  "@id" : "http://0.0.0.0:3333/ontology/0001/anything/v2",
       |  "@type" : "owl:Ontology",
       |  "knora-api:lastModificationDate" : {
       |    "@type" : "xsd:dateTimeStamp",
       |    "@value" : "$lastModified"
       |  },
       |  "@graph" : [ {
       |    "@id" : "anything:hasNewProperty",
       |    "@type" : "owl:ObjectProperty",
       |    "knora-api:objectType" : { "@id" : "knora-api:$objectType" },
       |    "rdfs:label" : { "@language" : "en", "@value" : "has new property" },
       |    "rdfs:subPropertyOf" : { "@id" : "knora-api:hasValue" },
       |    "salsah-gui:guiElement" : { "@id" : "salsah-gui:$guiElement" },
       |    "$predicate" : [ ${guiAttributes.mkString(", ")} ]
       |  } ],
       |  "@context" : {
       |    "knora-api" : "http://api.knora.org/ontology/knora-api/v2#",
       |    "salsah-gui" : "http://api.knora.org/ontology/salsah-gui/v2#",
       |    "owl" : "http://www.w3.org/2002/07/owl#",
       |    "rdfs" : "http://www.w3.org/2000/01/rdf-schema#",
       |    "xsd" : "http://www.w3.org/2001/XMLSchema#",
       |    "anything" : "http://0.0.0.0:3333/ontology/0001/anything/v2#"
       |  }
       |}
       |""".stripMargin

  private def guiAttributesOnCreation(jsonLd: String) =
    parser(_.createPropertyRequestV2(jsonLd, UUID.randomUUID))
      .map(_.propertyDefinition.predicates(KnownIris.SalsahGui.GuiAttribute).objects.toSet)

  private def guiAttributesOnChange(jsonLd: String) =
    parser(_.changePropertyGuiElementRequest(jsonLd, UUID.randomUUID))
      .map(_.newGuiObject.guiAttributes.map(attribute => StringLiteralV2.from(attribute.value)))

  private val guiAttribute = "salsah-gui:guiAttribute"
  private val treeList     = "<http://rdfh.ch/lists/0001/treeList>"

  private val guiAttributesSuite =
    suite("the GUI attributes of a property, when it is created and when they are changed,")(
      suite("have one spelling")(
        Seq(
          "for a list"                 -> ("ListValue", "List", s""""hlist=$treeList"""", s"hlist=$treeList"),
          "for a list with spaces"     -> ("ListValue", "List", s"""" hlist = $treeList """", s"hlist=$treeList"),
          "for a list with a language" -> (
            "ListValue",
            "List",
            s"""{ "@language" : "en", "@value" : "hlist=$treeList" }""",
            s"hlist=$treeList",
          ),
          "for a percentage" -> ("TextValue", "Textarea", "\"width = 95%\"", "width=95%"),
          "for a number"     -> ("IntValue", "Spinbox", "\"min=0\"", "min=0"),
        ).map { case (description, (objectType, guiElement, submitted, expected)) =>
          test(description) {
            val request = propertyRequest(objectType, guiElement, guiAttribute, submitted)
            for {
              created <- guiAttributesOnCreation(request)
              changed <- guiAttributesOnChange(request)
            } yield assertTrue(
              created == Set[PredicateObject](StringLiteralV2.from(expected)),
              changed == Set(StringLiteralV2.from(expected)),
            )
          }
        }*,
      ),
      suite("are refused if they")(
        Seq(
          "name two lists" ->
            propertyRequest(
              "ListValue",
              "List",
              guiAttribute,
              s""""hlist=$treeList"""",
              """"hlist=<http://rdfh.ch/lists/0001/otherTreeList>"""",
            ),
          "name something that is not an IRI" ->
            propertyRequest("ListValue", "List", guiAttribute, """"hlist=<not an IRI>""""),
          "use the internal predicate" ->
            propertyRequest(
              "ListValue",
              "SimpleText",
              "http://www.knora.org/ontology/salsah-gui#guiAttribute",
              s""""hlist = $treeList"""",
            ),
        ).map { case (description, request) =>
          test(description) {
            for {
              created <- parser(_.createPropertyRequestV2(request, UUID.randomUUID)).exit
              changed <- parser(_.changePropertyGuiElementRequest(request, UUID.randomUUID)).exit
            } yield assertTrue(created.isFailure, changed.isFailure)
          }
        }*,
      ),
    )

  val spec =
    suite("OntologyV2RequestParser")(
      changeOntologyMetadataRequestV2Suite,
      createOntologySuite,
      createClassRequest,
      changeClassLabelOrCommentSuite,
      propertySuite,
      guiAttributesSuite,
    ).provide(OntologyV2RequestParser.layer, TestDefinitionIris.converterLayer)
}
