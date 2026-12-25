/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.service

import org.junit.runner.RunWith
import zio.Chunk
import zio.Scope
import zio.ZIO
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants.Anything
import org.knora.webapi.slice.resourceinfo.domain.IriTestConstants.Biblio

@RunWith(classOf[DspZTestJUnitRunner])
class OntologyRepoLiveSpec extends ZIOSpecDefault {

  private val anUnknownInternalOntologyIri = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val anUnknownClassIri            = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")

  private val aKnownClassIri = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/gizmo#Gizmo")
  private val ontologyIri    = aKnownClassIri.ontologyIri

  // accessor
  private def findById(id: OntologyIri)                 = ZIO.serviceWithZIO[OntologyRepo](_.findById(id))
  private def findAll()                                 = ZIO.serviceWithZIO[OntologyRepo](_.findAll())
  private def findClassBy(classIri: ClassIri)           = ZIO.serviceWithZIO[OntologyRepo](_.findClassBy(classIri))
  private def findAllSuperClassesBy(classIri: ClassIri) =
    ZIO.serviceWithZIO[OntologyRepo](_.findAllSuperClassesBy(classIri))
  private def findAllSubclassesBy(classIri: ClassIri) =
    ZIO.serviceWithZIO[OntologyRepo](_.findAllSubclassesBy(classIri))

  val spec: Spec[TestEnvironment & Scope, Any] =
    suite("OntologyRepoLive")(
      suite("findOntologyBy(OntologyIri)")(
        test("when searching for unknown iri => return None") {
          for {
            actual <- findById(anUnknownInternalOntologyIri)
          } yield assertTrue(actual.isEmpty)
        },
        test("when searching for known iri => return Some(Ontology)") {
          val cacheData = OntologyCacheDataBuilder.builder(ontologyIri).build
          for {
            _      <- OntologyCacheFake.set(cacheData)
            actual <- findById(ontologyIri)
          } yield assertTrue(actual == cacheData.ontologies.get(ontologyIri))
        },
      ),
      suite("findClassBy(ClassIri)")(
        test("when searching for a known iri => return Some(ClassInfo)") {
          val knownClass = ClassInfoBuilder.builder(aKnownClassIri).build
          val data       = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(ontologyIri)
                .addClassInfo(knownClass),
            )
            .build
          for {
            _      <- OntologyCacheFake.set(data)
            actual <- findClassBy(aKnownClassIri)
          } yield assertTrue(actual.contains(knownClass))
        },
        test("when searching for unknown iri => return None") {
          for {
            actual <- findClassBy(anUnknownClassIri)
          } yield assertTrue(actual.isEmpty)
        },
      ),
      suite("findAll()")(
        test("given cache is Empty => return empty List") {
          for {
            actual <- findAll()
          } yield assertTrue(actual.isEmpty)
        },
        test("given cache has an ontology => return List of ontologies") {
          val ontology  = OntologyBuilder.builder(ontologyIri).build
          val cacheData = OntologyCacheDataBuilder.builder.addOntology(ontology).build
          for {
            _      <- OntologyCacheFake.set(cacheData)
            actual <- findAll()
          } yield assertTrue(actual == Chunk(ontology))
        },
      ),
      suite("findAllSubclassesBy")(
        test("findAllSubclassesBy is empty if no subclasses on class") {
          val data = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(Biblio.Ontology)
                .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Publication))
                .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Article)),
            )
          for {
            _      <- OntologyCacheFake.set(data.build)
            actual <- findAllSubclassesBy(ClassIri.unsafeFrom(Biblio.Class.Publication.value))
          } yield assertTrue(actual.isEmpty)
        },
        test("findAllSubclassesBy multiple levels up across ontologies") {
          val anythingOntologyDefinition = OntologyBuilder
            .builder(Anything.Ontology)
            .addClassInfo(ClassInfoBuilder.builder(Anything.Class.Thing))
          val biblioOntologyDefinition = OntologyBuilder
            .builder(Biblio.Ontology)
            .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Publication))
            .addClassInfo(
              ClassInfoBuilder
                .builder(Biblio.Class.Article) // subclass Article should be found
                .addSuperClass(Biblio.Class.Publication)
                .addSuperClass(Anything.Class.Thing), // no subclass of Publication; Thing should NOT be found
            )
            .addClassInfo(
              ClassInfoBuilder
                .builder(
                  Biblio.Class.JournalArticle,
                ) // subclass JournalArticle should be found, is subclass of Article which is subclass of Publication
                .addSuperClass(Biblio.Class.Article),
            )
          val data = OntologyCacheDataBuilder.builder
            .addOntology(anythingOntologyDefinition)
            .addOntology(biblioOntologyDefinition)
          for {
            _         <- OntologyCacheFake.set(data.build)
            actual    <- findAllSubclassesBy(ClassIri.unsafeFrom(Biblio.Class.Publication.value))
            actualIris = actual.map(it => InternalIri(it.classIri.value))
          } yield assertTrue(actualIris == List(Biblio.Class.Article, Biblio.Class.JournalArticle))
        },
      ),
      suite("findAllSuperClassesBy")(
        test("findAllSuperClassesBy is empty if no superclasses on class") {
          val data = OntologyCacheDataBuilder.builder
            .addOntology(
              OntologyBuilder
                .builder(Biblio.Ontology)
                .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Publication))
                .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Article)),
            )
          for {
            _      <- OntologyCacheFake.set(data.build)
            actual <- findAllSuperClassesBy(ClassIri.unsafeFrom(Biblio.Class.Article.value))
          } yield assertTrue(actual.isEmpty)
        },
        test("findAllSuperClassesBy multiple levels up across ontologies") {
          val anythingOntologyDefinition = OntologyBuilder
            .builder(Anything.Ontology)
            .addClassInfo(ClassInfoBuilder.builder(Anything.Class.Thing))
          val biblioOntologyDefinition = OntologyBuilder
            .builder(Biblio.Ontology)
            .addClassInfo(ClassInfoBuilder.builder(Biblio.Class.Publication))
            .addClassInfo(
              ClassInfoBuilder
                .builder(Biblio.Class.Article)
                .addSuperClass(Biblio.Class.Publication) // super-class Publication should be found
                .addSuperClass(Anything.Class.Thing),    // super-class Thing should be found, defined in another ontology
            )
            .addClassInfo(
              ClassInfoBuilder
                .builder(Biblio.Class.JournalArticle)
                .addSuperClass(Biblio.Class.Article), // super-class Article should be found
            )
          val data = OntologyCacheDataBuilder.builder
            .addOntology(anythingOntologyDefinition)
            .addOntology(biblioOntologyDefinition)
          for {
            _         <- OntologyCacheFake.set(data.build)
            actual    <- findAllSuperClassesBy(ClassIri.unsafeFrom(Biblio.Class.JournalArticle.value))
            actualIris = actual.map(it => InternalIri(it.classIri.value))
          } yield assertTrue(actualIris == List(Biblio.Class.Article, Anything.Class.Thing, Biblio.Class.Publication))
        },
      ),
    ).provide(OntologyRepoLive.layer, OntologyCacheFake.emptyCache)
}
