/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain

import org.apache.jena.query.Dataset
import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.Cardinality.*
import org.knora.webapi.slice.ontology.domain.model.CardinalitySpec.Generator.cardinalitiesGen
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.ChangeCardinalityCheckResult.CanSetCardinalityCheckResult.*
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.ontology.repo.service.PredicateRepositoryLive
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants.*
import org.knora.webapi.store.triplestore.TestDatasetBuilder.*
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class CardinalityServiceLiveSpec extends ZIOSpecDefault {
  extension (iri: String) {
    private def toOntologyIri: OntologyIri = OntologyIri.unsafeFrom(iri)
    private def toClassIri: ClassIri       = ClassIri.unsafeFrom(iri)
    private def toPropertyIri: PropertyIri = PropertyIri.unsafeFrom(iri)
  }

  private object CanSetCardinalityTestData {
    object Gens {
      case class TestIris(
        ontologyIri: OntologyIri,
        classIri: ClassIri,
        subClassIri: ClassIri,
        propertyIri: PropertyIri,
      )

      val knoraOntologiesGen: Gen[Any, TestIris] = Gen.fromZIO {
        val values = Array(
          (KnoraBase.Ontology, KnoraBase.Class.Resource, KnoraBase.Class.Annotation, KnoraBase.Property.isDeleted),
          (
            KnoraAdmin.Ontology,
            KnoraAdmin.Class.Permission,
            KnoraAdmin.Class.AdministrativePermission,
            KnoraAdmin.Property.belongsToProject,
          ),
        ).map((o, c, sc, p) =>
          (
            o.value.toOntologyIri,
            c.value.toClassIri,
            sc.value.toClassIri,
            p.value.toPropertyIri,
          ),
        )
        Random
          .nextIntBounded(values.length)
          .map(values(_))
          .map(TestIris.apply)
      }
    }

    val anythingOntologyIri: OntologyIri = "http://www.knora.org/ontology/0001/anything".toOntologyIri
    val thingIri: ClassIri               = "http://www.knora.org/ontology/0001/anything#Thing".toClassIri
    val hasValueIri: PropertyIri         = "http://www.knora.org/ontology/0001/anything#hasValue".toPropertyIri

    case class DataCreated(
      classIri: ClassIri,
      subclassIri: ClassIri,
      propertyIri: PropertyIri,
      data: OntologyCacheData,
    )

    def createOntologyWithSuperClassCardinality(cardinality: Cardinality): DataCreated = {
      val ontologyIri = anythingOntologyIri
      val classIri    = s"$ontologyIri#aClass".toClassIri
      val subClassIri = s"$ontologyIri#aSubClass".toClassIri
      val propertyIri = s"$ontologyIri#aProperty".toPropertyIri
      createOntologyWithSuperClassCardinality(cardinality, ontologyIri, classIri, subClassIri, propertyIri)
    }

    def createOntologyWithSuperClassCardinality(
      cardinality: Cardinality,
      ontologyIri: OntologyIri,
      classIri: ClassIri,
      subClassIri: ClassIri,
      propertyIri: PropertyIri,
    ): DataCreated = {
      val cardinalities = OntologyCacheDataBuilder.cardinalitiesMap(propertyIri, cardinality)
      val data          =
        OntologyCacheDataBuilder.builder
          .addOntology(
            OntologyBuilder
              .builder(ontologyIri)
              .addClassInfo(
                ClassInfoBuilder
                  .builder(classIri)
                  .addProperty(propertyIri, cardinality),
              )
              .addClassInfo(
                ClassInfoBuilder
                  .builder(subClassIri)
                  .setSuperClassIri(classIri)
                  .setInheritedCardinalities(cardinalities),
              ),
          )
          .build

      DataCreated(classIri, subClassIri, propertyIri, data)
    }

    def createOntologyWithSubClassCardinality(cardinality: Cardinality): DataCreated = {
      val ontologyIri = anythingOntologyIri
      val classIri    = s"$ontologyIri#aClass".toClassIri
      val subClassIri = s"$ontologyIri#aSubClass".toClassIri
      val propertyIri = s"$ontologyIri#aProperty".toPropertyIri
      createOntologyWithSubClassCardinality(cardinality, ontologyIri, classIri, subClassIri, propertyIri)
    }

    private def createOntologyWithSubClassCardinality(
      cardinality: Cardinality,
      ontologyIri: OntologyIri,
      classIri: ClassIri,
      subClassIri: ClassIri,
      propertyIri: PropertyIri,
    ): DataCreated = {
      val data =
        OntologyCacheDataBuilder.builder
          .addOntology(
            OntologyBuilder
              .builder(ontologyIri)
              .addClassInfo(
                ClassInfoBuilder
                  .builder(classIri),
              )
              .addClassInfo(
                ClassInfoBuilder
                  .builder(subClassIri)
                  .addSuperClass(classIri)
                  .addProperty(propertyIri, cardinality),
              ),
          )
          .build

      DataCreated(classIri, subClassIri, propertyIri, data)
    }
  }

  private val commonLayers = ZLayer.makeSome[Ref[Dataset], CardinalityService & OntologyCacheFake](
    CardinalityService.layer,
    OntologyCacheFake.emptyCache,
    OntologyRepoLive.layer,
    PredicateRepositoryLive.layer,
    TestStringFormatter.layer,
    TriplestoreServiceInMemory.layer,
  )

  override def spec: Spec[Any, Throwable] =
    suite("CardinalityServiceLive")(
      suite("canSetCardinality")(
        test("Any class/property of the Knora admin or base ontologies may never be changed") {
          check(CanSetCardinalityTestData.Gens.knoraOntologiesGen) { iris =>
            check(cardinalitiesGen()) { cardinality =>
              val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(
                cardinality,
                iris.ontologyIri,
                iris.classIri,
                iris.subClassIri,
                iris.propertyIri,
              )
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <- ZIO.serviceWithZIO[CardinalityService](
                            _.canSetCardinality(iris.classIri, iris.propertyIri, cardinality),
                          )
              } yield assertTrue(actual == Left(List(KnoraOntologyCheckFailure)))
            }
          }
        },
        test("Given no super-class or subclass exists then setting a cardinality is possible") {
          val classIri    = CanSetCardinalityTestData.thingIri
          val propertyIri = CanSetCardinalityTestData.hasValueIri
          val data        = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(CanSetCardinalityTestData.anythingOntologyIri)
                .addClassInfo(
                  ClassInfoBuilder
                    .builder(classIri)
                    .addProperty(propertyIri, ExactlyOne),
                ),
            )
            .build

          check(cardinalitiesGen()) { cardinality =>
            for {
              _      <- OntologyCacheFake.set(data)
              actual <- ZIO.serviceWithZIO[CardinalityService](_.canSetCardinality(classIri, propertyIri, cardinality))
            } yield assertTrue(actual.isRight)
          }
        },
        suite("Check super-class")(
          suite(s"Given 'ExactlyOne $ExactlyOne' Cardinality on super-class property")(
            test(
              s"""
                 |when checking new cardinalities 'AtLeastOne $AtLeastOne', 'Unbounded $Unbounded', 'ZeroOrOne $ZeroOrOne'
                 |then this is NOT possible""".stripMargin,
            ) {
              check(cardinalitiesGen(AtLeastOne, Unbounded, ZeroOrOne)) { newCardinality =>
                val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(ExactlyOne)
                for {
                  _      <- OntologyCacheFake.set(d.data)
                  actual <- ZIO.serviceWithZIO[CardinalityService](
                              _.canSetCardinality(
                                d.subclassIri,
                                d.propertyIri,
                                newCardinality,
                              ),
                            )
                } yield assertTrue(actual == Left(List(SuperClassCheckFailure(List(InternalIri(d.classIri.value))))))
              }
            },
            test(
              s"""
                 |when checking new cardinality 'ExactlyOne $ExactlyOne'
                 |then this is possible""".stripMargin,
            ) {
              val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(ExactlyOne)
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.subclassIri,
                      d.propertyIri,
                      ExactlyOne,
                    ),
                  )
              } yield assertTrue(actual.isRight)
            },
          ),
          suite(s"Given 'AtLeastOne $AtLeastOne' Cardinality on super-class property")(
            test(
              s"""
                 |when checking new cardinalities 'Unbounded $Unbounded', 'ZeroOrOne $ZeroOrOne'
                 |then this is NOT possible""".stripMargin,
            ) {
              check(cardinalitiesGen(Unbounded, ZeroOrOne)) { newCardinality =>
                val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(AtLeastOne)
                for {
                  _      <- OntologyCacheFake.set(d.data)
                  actual <-
                    ZIO.serviceWithZIO[CardinalityService](
                      _.canSetCardinality(
                        d.subclassIri,
                        d.propertyIri,
                        newCardinality,
                      ),
                    )
                } yield assertTrue(
                  actual == Left(List(SuperClassCheckFailure(superClasses = List(InternalIri(d.classIri.value))))),
                )
              }
            },
            test(
              s"""
                 |when checking new cardinalities 'AtLeastOne $AtLeastOne', 'ExactlyOne $ExactlyOne'
                 |then this is possible""".stripMargin,
            ) {
              check(cardinalitiesGen(AtLeastOne, ExactlyOne)) { newCardinality =>
                val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(AtLeastOne)
                for {
                  _      <- OntologyCacheFake.set(d.data)
                  actual <- ZIO.serviceWithZIO[CardinalityService](
                              _.canSetCardinality(
                                d.subclassIri,
                                d.propertyIri,
                                newCardinality,
                              ),
                            )
                } yield assertTrue(actual.isRight)
              }
            },
          ),
          suite(s"Given 'ZeroOrOne $ZeroOrOne' Cardinality on super-class property")(
            test(
              s"""
                 |when checking new cardinalities 'AtLeastOne $AtLeastOne', 'Unbounded $Unbounded'
                 |then this is NOT possible""".stripMargin,
            ) {
              check(cardinalitiesGen(AtLeastOne, Unbounded)) { newCardinality =>
                val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(ZeroOrOne)
                for {
                  _      <- OntologyCacheFake.set(d.data)
                  actual <- ZIO.serviceWithZIO[CardinalityService](
                              _.canSetCardinality(
                                d.subclassIri,
                                d.propertyIri,
                                newCardinality,
                              ),
                            )
                } yield assertTrue(actual == Left(List(SuperClassCheckFailure(List(InternalIri(d.classIri.value))))))
              }
            },
            test(
              s"""
                 |when checking new cardinalities 'ExactlyOne $ExactlyOne', 'ZeroOrOne $ZeroOrOne'
                 |then this is possible""".stripMargin,
            ) {
              check(cardinalitiesGen(ExactlyOne, ZeroOrOne)) { newCardinality =>
                val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(ZeroOrOne)
                for {
                  _      <- OntologyCacheFake.set(d.data)
                  actual <- ZIO.serviceWithZIO[CardinalityService](
                              _.canSetCardinality(
                                d.subclassIri,
                                d.propertyIri,
                                newCardinality,
                              ),
                            )
                } yield assertTrue(actual.isRight)
              }
            },
          ),
          test(
            s"""
               |Given 'Unbounded $Unbounded' Cardinality on super-class property'
               |when checking all cardinalities
               |then this is always possible""".stripMargin,
          ) {
            check(cardinalitiesGen()) { newCardinality =>
              val d = CanSetCardinalityTestData.createOntologyWithSuperClassCardinality(Unbounded)
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.subclassIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual.isRight)
            }
          },
        ),
        suite("Check subclass")(
          test(
            s"""
               |Given 'Unbounded $Unbounded' Cardinality on subclass property'
               |when checking $Unbounded cardinality
               |then this is possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(Unbounded)
            for {
              _      <- OntologyCacheFake.set(d.data)
              actual <-
                ZIO.serviceWithZIO[CardinalityService](
                  _.canSetCardinality(
                    d.subclassIri,
                    d.propertyIri,
                    Unbounded,
                  ),
                )
            } yield assertTrue(actual.isRight)
          },
          test(
            s"""
               |Given 'Unbounded $Unbounded' Cardinality on subclass property'
               |when checking cardinalities $AtLeastOne, $ExactlyOne, $ZeroOrOne
               |then this is NOT possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(Unbounded)
            check(cardinalitiesGen(AtLeastOne, ExactlyOne, ZeroOrOne)) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.classIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual == Left(List(SubclassCheckFailure(List(InternalIri(d.subclassIri.value))))))
            }
          },
          test(
            s"""
               |Given 'ExactlyOne $ExactlyOne' Cardinality on subclass property'
               |when checking cardinalities
               |then this is always possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(ExactlyOne)
            check(cardinalitiesGen()) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.subclassIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual.isRight)
            }
          },
          test(
            s"""
               |Given 'AtLeastOne $AtLeastOne' Cardinality on subclass property'
               |when checking cardinalities $Unbounded, $AtLeastOne
               |then this is possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(AtLeastOne)
            check(cardinalitiesGen(Unbounded, AtLeastOne)) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.subclassIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual.isRight)
            }
          },
          test(
            s"""
               |Given 'AtLeastOne $AtLeastOne' Cardinality on subclass property'
               |when checking cardinalities $ExactlyOne, $ZeroOrOne
               |then this is NOT possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(AtLeastOne)
            check(cardinalitiesGen(ExactlyOne, ZeroOrOne)) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.classIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual == Left(List(SubclassCheckFailure(List(InternalIri(d.subclassIri.value))))))
            }
          },
          test(
            s"""
               |Given 'AtLeastOne $ZeroOrOne' Cardinality on subclass property'
               |when checking cardinalities $ZeroOrOne, $Unbounded
               |then this is possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(ZeroOrOne)
            check(cardinalitiesGen(ZeroOrOne, Unbounded)) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.classIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual.isRight)
            }
          },
          test(
            s"""
               |Given 'AtLeastOne $ZeroOrOne' Cardinality on subclass property'
               |when checking cardinalities $ExactlyOne, $AtLeastOne
               |then this is NOT possible""".stripMargin,
          ) {
            val d = CanSetCardinalityTestData.createOntologyWithSubClassCardinality(ZeroOrOne)
            check(cardinalitiesGen(ExactlyOne, AtLeastOne)) { newCardinality =>
              for {
                _      <- OntologyCacheFake.set(d.data)
                actual <-
                  ZIO.serviceWithZIO[CardinalityService](
                    _.canSetCardinality(
                      d.classIri,
                      d.propertyIri,
                      newCardinality,
                    ),
                  )
              } yield assertTrue(actual == Left(List(SubclassCheckFailure(List(InternalIri(d.subclassIri.value))))))
            }
          },
        ),
      ).provide(commonLayers, emptyDataset),
      suite("canSetCardinality with property in use twice")(
        test(s"""
                |Given the previous cardinality on the class/property
                |does not include the new cardinality to be set
                |and given the property is in use
                |then this is NOT possible because the new cardinality does violate the
                |number of times the property is used on each instance
          """.stripMargin) {
          val data = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(Anything.Ontology)
                .addClassInfo(
                  ClassInfoBuilder
                    .builder(Anything.Class.Thing)
                    .addProperty(Anything.Property.hasOtherThing, Unbounded),
                ),
            )
          check(cardinalitiesGen(ZeroOrOne, ExactlyOne)) { newCardinality =>
            for {
              _      <- OntologyCacheFake.set(data.build)
              actual <-
                ZIO.serviceWithZIO[CardinalityService](
                  _.canSetCardinality(
                    Anything.Class.Thing.value.toClassIri,
                    Anything.Property.hasOtherThing.value.toPropertyIri,
                    newCardinality,
                  ),
                )
            } yield assertTrue(
              actual == Left(
                List(
                  CurrentClassFailure(
                    List(
                      Anything.Class.Thing,
                      InternalIri(value = "http://anotherThing"),
                      InternalIri(value = "http://aThing"),
                    ),
                  ),
                ),
              ),
            )
          }
        },
      ).provide(
        commonLayers,
        datasetLayerFromTurtle(s"""
                                  |@prefix rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
                                  |@prefix rdfs:        <http://www.w3.org/2000/01/rdf-schema#> .
                                  |
                                  |<http://aThing>
                                  |  a <${Anything.Class.Thing.value}> ;
                                  |  <${Anything.Property.hasOtherThing.value}> "theOther" ;
                                  |  <${Anything.Property.hasOtherThing.value}> "theOtherOther" .
                                  |
                                  | <http://anotherThing>
                                  |  a <${Anything.Class.Thing.value}> ;
                                  |  <${Anything.Property.hasOtherThing.value}> "theOther" ;
                                  |  <${Anything.Property.hasOtherThing.value}> "theOtherOther" .
                                  |
                                  |""".stripMargin),
      ),
      suite("canSetCardinality with deleted object in property reference")(
        test("given a deleted property was used") {
          val data = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(Anything.Ontology)
                .addClassInfo(
                  ClassInfoBuilder
                    .builder(Anything.Class.Thing)
                    .addProperty(Anything.Property.hasOtherThing, Unbounded),
                ),
            )
          check(cardinalitiesGen(AtLeastOne)) { newCardinality =>
            for {
              _      <- OntologyCacheFake.set(data.build)
              actual <-
                ZIO.serviceWithZIO[CardinalityService](
                  _.canSetCardinality(
                    Anything.Class.Thing.value.toClassIri,
                    Anything.Property.hasOtherThing.value.toPropertyIri,
                    newCardinality,
                  ),
                )
            } yield assertTrue(actual.isLeft)
          }
        }.provide(
          commonLayers,
          datasetLayerFromTurtle(s"""
                                    |@prefix rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
                                    |@prefix rdfs:        <http://www.w3.org/2000/01/rdf-schema#> .
                                    |@prefix knora-base:  <http://www.knora.org/ontology/knora-base#> .
                                    |
                                    |<http://aThing>
                                    |  a <${Anything.Class.Thing.value}> ;
                                    |  <${Anything.Property.hasOtherThing.value}> <http://aDeletedThing>.
                                    |
                                    |<http://aDeletedThing>
                                    |  a <${Anything.Class.Thing.value}> ;
                                    |  knora-base:isDeleted true .
                                    |
                                    |""".stripMargin),
        ),
      ),
      suite("canSetCardinality with property in use once")(
        test(s"""
                |Given the previous cardinality on the class/property
                |does not include the new cardinality to be set
                |and given the property is in use
                |then this is possible because the new cardinality does not violate the
                |number of times the property is used on the instance
          """.stripMargin) {
          val data = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(Anything.Ontology)
                .addClassInfo(
                  ClassInfoBuilder
                    .builder(Anything.Class.Thing)
                    .addProperty(Anything.Property.hasOtherThing, Unbounded),
                ),
            )
          check(cardinalitiesGen(AtLeastOne, ZeroOrOne, ExactlyOne)) { newCardinality =>
            for {
              _      <- OntologyCacheFake.set(data.build)
              actual <-
                ZIO.serviceWithZIO[CardinalityService](
                  _.canSetCardinality(
                    Anything.Class.Thing.value.toClassIri,
                    Anything.Property.hasOtherThing.value.toPropertyIri,
                    newCardinality,
                  ),
                )
            } yield assertTrue(actual.isRight)
          }
        },
      ).provide(
        commonLayers,
        datasetLayerFromTurtle(s"""
                                  |@prefix rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
                                  |@prefix rdfs:        <http://www.w3.org/2000/01/rdf-schema#> .
                                  |
                                  |<http://aThing>
                                  |  a <${Anything.Class.Thing.value}> ;
                                  |  <${Anything.Property.hasOtherThing.value}> false .
                                  |
                                  |""".stripMargin),
      ),
      suite("CardinalityServiceLive persistence check")(test(s"""
                                                                |Given a three tier subclass hierarchy
                                                                |setting required for the middle class property
                                                                |should be possible""".stripMargin) {
        val ontologyCacheData = OntologyCacheDataBuilder.builder
          .addOntology(
            OntologyBuilder
              .builder(Biblio.Ontology)
              .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Publication))
              .addClassInfo(
                ClassInfoBuilder
                  .builder(Biblio.Class.Article)
                  .addSuperClass(Biblio.Class.Publication)
                  .addProperty(Biblio.Property.hasTitle, Unbounded),
              )
              .addClassInfo(
                ClassInfoBuilder
                  .builder(Biblio.Class.JournalArticle)
                  .addSuperClass(Biblio.Class.Article)
                  .addProperty(Biblio.Property.hasTitle, AtLeastOne),
              ),
          )
          .build
        for {
          _      <- OntologyCacheFake.set(ontologyCacheData)
          result <- ZIO.serviceWithZIO[CardinalityService](
                      _.canSetCardinality(
                        Biblio.Class.Article.value.toClassIri,
                        Biblio.Property.hasTitle.value.toPropertyIri,
                        AtLeastOne,
                      ),
                    )
        } yield assertTrue(result.isRight)
      }).provide(
        commonLayers,
        datasetLayerFromTurtle(s"""
                                  |@prefix rdf:         <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
                                  |@prefix rdfs:        <http://www.w3.org/2000/01/rdf-schema#> .
                                  |
                                  |<http://aPublication>
                                  |  a <${Biblio.Class.Publication.value}> .
                                  |
                                  |<http://anArticle>
                                  |  a <${Biblio.Class.Article.value}> ;
                                  |  <${Biblio.Property.hasTitle.value}> "article title" .
                                  |
                                  |<http://aJournalArticle>
                                  |  a <${Biblio.Class.JournalArticle.value}> ;
                                  |  <${Biblio.Property.hasTitle.value}> "journal article title" .
                                  |""".stripMargin),
      ),
    )
}
