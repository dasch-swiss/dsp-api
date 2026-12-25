/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.repo.service

import org.apache.jena.query.QueryFactory
import org.junit.runner.RunWith
import zio.Chunk
import zio.NonEmptyChunk
import zio.ZIO
import zio.test.Gen
import zio.test.Spec
import zio.test.TestAspect
import zio.test.ZIOSpecDefault
import zio.test.assertTrue
import zio.test.check

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.slice.admin.AdminConstants
import org.knora.webapi.slice.admin.domain.model.Authorship
import org.knora.webapi.slice.admin.domain.model.CopyrightHolder
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Description
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Keyword
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Logo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Longname
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.SelfJoin
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortname
import org.knora.webapi.slice.admin.domain.model.LicenseIri
import org.knora.webapi.slice.admin.domain.model.RestrictedView
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraProjectRepoLiveSpec extends ZIOSpecDefault {

  // The golden-pinned strings below are the verbatim output of the RDF4J SparqlBuilder implementation
  // these queries were migrated from; only the layout differs, so they are compared in parsed form.
  private def canonical(sparql: String): String = {
    val query = QueryFactory.create(sparql)
    query.getPrefixMapping.clearNsPrefixMap()
    query.toString
  }

  private val someProject = KnoraProject(
    ProjectIri.unsafeFrom("http://rdfh.ch/projects/1234"),
    Shortname.unsafeFrom("project1"),
    Shortcode.unsafeFrom("1234"),
    Some(Longname.unsafeFrom("Project 1")),
    NonEmptyChunk(Description.unsafeFrom("A project", Some("en"))),
    List(Keyword.unsafeFrom("project1")),
    Some(Logo.unsafeFrom("logo.png")),
    SelfJoin.CannotJoin,
    Some(RestrictedView.default),
    Set("foo", "bar").map(CopyrightHolder.unsafeFrom),
    Set(LicenseIri.CC_BY_4_0, LicenseIri.CC_BY_NC_4_0),
    Some(LicenseIri.CC_BY_4_0),
    Some(CopyrightHolder.unsafeFrom("University of Basel")),
    List("Hilma af Klint", "Lotte Reiniger").map(Authorship.unsafeFrom), // read back sorted by value
  )

  private val someProjectTrig =
    s"""|@prefix owl: <http://www.w3.org/2002/07/owl#> .
        |@prefix knora-base: <http://www.knora.org/ontology/knora-base#> .
        |@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
        |@prefix xsd: <http://www.w3.org/2001/XMLSchema#> .
        |
        |<${AdminConstants.adminDataNamedGraph.value}> {
        |  <http://rdfh.ch/projects/1234> a knora-admin:knoraProject ;
        |    knora-admin:projectShortcode "1234" ;
        |    knora-admin:projectShortname "project1" ;
        |    knora-admin:projectLongname "Project 1" ;
        |    knora-admin:projectDescription "A project"@en ;
        |    knora-admin:projectKeyword "project1" ;
        |    knora-admin:projectLogo "logo.png" ;
        |    knora-admin:hasSelfJoinEnabled false ;
        |    knora-admin:projectRestrictedViewSize "!128,128" ;
        |    knora-admin:hasAllowedCopyrightHolder "foo", "bar" ;
        |    knora-admin:hasEnabledLicense <${LicenseIri.CC_BY_4_0}>, <${LicenseIri.CC_BY_NC_4_0}> ;
        |    knora-admin:hasDataLicense <${LicenseIri.CC_BY_4_0}> ;
        |    knora-admin:hasDataCopyrightHolder "University of Basel" ;
        |    knora-admin:hasDefaultDataAuthorship "Lotte Reiniger", "Hilma af Klint" .
        |}
        |""".stripMargin

  private val KnoraProjectRepo = ZIO.serviceWithZIO[KnoraProjectRepo]
  private val builtInProjects  = org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo.builtIn.all

  override def spec: Spec[Any, Any] = suite("KnoraProjectRepoLive")(
    suite("save")(
      test("save a project") {
        for {
          saved   <- KnoraProjectRepo(_.save(someProject))
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project == someProject, saved == someProject)
      },
      test("die for built in projects") {
        check(Gen.fromIterable(builtInProjects)) { project =>
          for {
            exit <- KnoraProjectRepo(_.save(project)).exit
          } yield assertTrue(exit.isFailure)
        }
      },
    ) @@ TestAspect.sequential @@ TestAspect.before(ZIO.serviceWith[CacheManager](_.clearAll())),
    suite("findAll")(
      test("return all projects if some exist") {
        for {
          _        <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(
          projects.sortBy(_.id.value) == (Chunk(someProject) ++ builtInProjects).sortBy(_.id.value),
        )
      },
      test("return all built in projects") {
        for {
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(projects.sortBy(_.id.value) == builtInProjects.sortBy(_.id.value))
      },
      test("skip a subject missing a required property, log the skip, and still return the valid ones") {
        val brokenTrig =
          s"""|@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
              |
              |<${AdminConstants.adminDataNamedGraph.value}> {
              |  <http://rdfh.ch/projects/missingShortname> a knora-admin:knoraProject ;
              |    knora-admin:projectShortcode "9999" ;
              |    knora-admin:projectDescription "Broken project"@en ;
              |    knora-admin:hasSelfJoinEnabled false .
              |}
              |""".stripMargin
        for {
          _        <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig + brokenTrig)
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(
          projects.sortBy(_.id.value) == (Chunk(someProject) ++ builtInProjects).sortBy(_.id.value),
        )
      },
      test("skip a subject with a malformed required value, log the skip, and still return the valid ones") {
        val brokenTrig =
          s"""|@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
              |
              |<${AdminConstants.adminDataNamedGraph.value}> {
              |  <http://rdfh.ch/projects/malformedShortcode> a knora-admin:knoraProject ;
              |    knora-admin:projectShortcode "not-a-shortcode" ;
              |    knora-admin:projectShortname "brokenproject" ;
              |    knora-admin:projectDescription "Broken project"@en ;
              |    knora-admin:hasSelfJoinEnabled false .
              |}
              |""".stripMargin
        for {
          _        <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig + brokenTrig)
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(
          projects.sortBy(_.id.value) == (Chunk(someProject) ++ builtInProjects).sortBy(_.id.value),
        )
      },
      test("not return a foreign-class subject in the same named graph") {
        // The whole-subject CONSTRUCT dropped per-property enumeration, so the `?s a <resourceClass>` anchor
        // is now solely responsible for excluding subjects of other classes.
        val foreignClassTrig =
          s"""|@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
              |
              |<${AdminConstants.adminDataNamedGraph.value}> {
              |  <http://rdfh.ch/groups/9999> a knora-admin:UserGroup ;
              |    knora-admin:groupName "not a project" .
              |}
              |""".stripMargin
        for {
          _        <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig + foreignClassTrig)
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(
          projects.sortBy(_.id.value) == (Chunk(someProject) ++ builtInProjects).sortBy(_.id.value),
          !projects.exists(_.id.value == "http://rdfh.ch/groups/9999"),
        )
      },
      test("map a subject with an extra unrelated predicate and a second rdf:type correctly") {
        // Whole-subject fetch over-fetches: an unrelated predicate and a second rdf:type on the same subject
        // must survive into the model without breaking `getResourcesRdfType` or the mapper.
        val extraPredicateTrig =
          s"""|@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
              |@prefix knora-base: <http://www.knora.org/ontology/knora-base#> .
              |
              |<${AdminConstants.adminDataNamedGraph.value}> {
              |  <http://rdfh.ch/projects/1234> knora-base:unrelatedPredicate "unrelated value" ;
              |    a knora-base:Resource .
              |}
              |""".stripMargin
        for {
          _        <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig + extraPredicateTrig)
          projects <- KnoraProjectRepo(_.findAll())
        } yield assertTrue(
          projects.sortBy(_.id.value) == (Chunk(someProject) ++ builtInProjects).sortBy(_.id.value),
        )
      },
    ),
    suite("findBy ...")(
      suite("findById")(
        test("return project if it exists") {
          for {
            _      <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
            actual <- KnoraProjectRepo(_.findById(ProjectIri.unsafeFrom("http://rdfh.ch/projects/1234")))
                        .someOrFail(Exception("Project not found"))
          } yield assertTrue(actual == someProject)
        },
        test("return None if project does not exist") {
          for {
            project <- KnoraProjectRepo(_.findById(ProjectIri.unsafeFrom("http://rdfh.ch/projects/unknown-project")))
          } yield assertTrue(project.isEmpty)
        },
        test("should find all built in projects") {
          check(Gen.fromIterable(builtInProjects)) { project =>
            for {
              actual <- KnoraProjectRepo(_.findById(project.id)).someOrFail(Exception("Project not found"))
            } yield assertTrue(actual == project)
          }
        },
      ),
      suite("find by Shortcode")(
        test("return project if it exists") {
          for {
            _      <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
            actual <- KnoraProjectRepo(_.findByShortcode(Shortcode.unsafeFrom("1234")))
                        .someOrFail(Exception("Project not found"))
          } yield assertTrue(actual == someProject)
        },
        test("return None if project does not exist") {
          for {
            project <- KnoraProjectRepo(_.findByShortcode(Shortcode.unsafeFrom("1234")))
          } yield assertTrue(project.isEmpty)
        },
        test("return None for the blocked shortcode 0000") {
          for {
            project <- KnoraProjectRepo(_.findByShortcode(Shortcode.unsafeFrom("0000")))
          } yield assertTrue(project.isEmpty)
        },
        test("should find all built in projects") {
          check(Gen.fromIterable(builtInProjects)) { project =>
            for {
              actual <- KnoraProjectRepo(_.findByShortcode(project.shortcode))
                          .someOrFail(Exception("Project not found"))
            } yield assertTrue(actual == project)
          }
        },
      ),
      suite("find by Shortname")(
        test("return project if it exists") {
          for {
            _      <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
            actual <- KnoraProjectRepo(_.findByShortname(Shortname.unsafeFrom("project1")))
                        .someOrFail(Exception("Project not found"))
          } yield assertTrue(actual == someProject)
        },
        test("return None if project does not exist") {
          for {
            project <- KnoraProjectRepo(_.findByShortname(Shortname.unsafeFrom("project1")))
          } yield assertTrue(project.isEmpty)
        },
        test("should find all built in projects") {
          check(Gen.fromIterable(builtInProjects)) { project =>
            for {
              actual <-
                KnoraProjectRepo(_.findByShortname(project.shortname)).someOrFail(Exception("Project not found"))
            } yield assertTrue(actual == project)
          }
        },
      ),
    ),
    suite("restrictedView")(
      test("resolve to None when neither predicate is stored, and write neither predicate back") {
        val noSettingTrig = someProjectTrig.replace(
          """knora-admin:projectRestrictedViewSize "!128,128" ;""",
          "",
        )
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(noSettingTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
          _       <- ZIO.serviceWith[CacheManager](_.clearAll())
          _       <- KnoraProjectRepo(_.save(project))
          _       <- ZIO.serviceWith[CacheManager](_.clearAll())
          reread  <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.restrictedView.isEmpty, reread.restrictedView.isEmpty)
      },
      test("resolve a stored size to Some(Size)") {
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.restrictedView.contains(RestrictedView.Size.unsafeFrom("!128,128")))
      },
      // `admin-data.ttl` holds projects carrying both predicates; the size wins, and that precedence is
      // asserted here rather than left to fall out of the mapper's `orElse`.
      test("prefer the size when a project stores both a size and a watermark") {
        val bothTrig = someProjectTrig.replace(
          """knora-admin:projectRestrictedViewSize "!128,128" ;""",
          """knora-admin:projectRestrictedViewSize "!512,512" ;
            |    knora-admin:projectRestrictedViewWatermark true ;""".stripMargin,
        )
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(bothTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.restrictedView.contains(RestrictedView.Size.unsafeFrom("!512,512")))
      },
      test("resolve a lone watermark false to None") {
        val watermarkFalseTrig = someProjectTrig.replace(
          """knora-admin:projectRestrictedViewSize "!128,128" ;""",
          "knora-admin:projectRestrictedViewWatermark false ;",
        )
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(watermarkFalseTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.restrictedView.isEmpty)
      },
      test("resolve a lone watermark true to Some(Watermark)") {
        val watermarkTrueTrig = someProjectTrig.replace(
          """knora-admin:projectRestrictedViewSize "!128,128" ;""",
          "knora-admin:projectRestrictedViewWatermark true ;",
        )
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(watermarkTrueTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.restrictedView.contains(RestrictedView.Watermark.On))
      },
    ) @@ TestAspect.sequential @@ TestAspect.before(ZIO.serviceWith[CacheManager](_.clearAll())),
    suite("resourceDescriptionsEnabled")(
      test("read as off when the project stores no setting") {
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(someProjectTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(!project.resourceDescriptionsEnabled)
      },
      test("read a stored true as on") {
        val enabledTrig = someProjectTrig.replace(
          "knora-admin:hasSelfJoinEnabled false ;",
          """knora-admin:hasSelfJoinEnabled false ;
            |    knora-admin:hasResourceDescriptionsEnabled true ;""".stripMargin,
        )
        for {
          _       <- TriplestoreServiceInMemory.setDataSetFromTriG(enabledTrig)
          project <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(project.resourceDescriptionsEnabled)
      },
      test("switch on and off again through save") {
        for {
          _   <- KnoraProjectRepo(_.save(someProject.copy(resourceDescriptionsEnabled = true)))
          _   <- ZIO.serviceWith[CacheManager](_.clearAll())
          on  <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
          _   <- KnoraProjectRepo(_.save(on.copy(resourceDescriptionsEnabled = false)))
          _   <- ZIO.serviceWith[CacheManager](_.clearAll())
          off <- KnoraProjectRepo(_.findById(someProject.id)).someOrFail(Exception("Project not found"))
        } yield assertTrue(on.resourceDescriptionsEnabled, !off.resourceDescriptionsEnabled)
      },
    ) @@ TestAspect.sequential @@ TestAspect.before(ZIO.serviceWith[CacheManager](_.clearAll())),
    suite("findByPatternQuery")(
      // Pins the generated SPARQL. The selective pattern must precede the OPTIONAL blocks: OPTIONALs are
      // left-joins evaluated in document order, so a trailing pattern makes the triplestore compute them
      // for every entity of the class first (DEV-6796, prod tile-loading regression).
      test("place the selective pattern before the OPTIONAL blocks") {
        for {
          repo <- ZIO.service[KnoraProjectRepoLive]
          query = repo.findByPatternQuery(
                    sparql"""${Variable("s")} knora-admin:projectShortcode ${Literal.string("1234")} .""",
                  )
          expected =
            """PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
              |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
              |CONSTRUCT { ?s a knora-admin:knoraProject ;
              |    knora-admin:hasSelfJoinEnabled ?n0 ;
              |    knora-admin:projectDescription ?n1 ;
              |    knora-admin:projectShortcode ?n2 ;
              |    knora-admin:projectShortname ?n3 ;
              |    knora-admin:projectKeyword ?n4 ;
              |    knora-admin:projectLogo ?n5 ;
              |    knora-admin:projectLongname ?n6 ;
              |    knora-admin:projectRestrictedViewSize ?n7 ;
              |    knora-admin:projectRestrictedViewWatermark ?n8 ;
              |    knora-admin:hasAllowedCopyrightHolder ?n9 ;
              |    knora-admin:hasEnabledLicense ?n10 ;
              |    knora-admin:hasDataLicense ?n11 ;
              |    knora-admin:hasDataCopyrightHolder ?n12 ;
              |    knora-admin:hasDefaultDataAuthorship ?n13 ;
              |    knora-admin:hasResourceDescriptionsEnabled ?n14 . }
              |WHERE { GRAPH <http://www.knora.org/data/admin> { ?s knora-admin:projectShortcode "1234" .
              |?s a knora-admin:knoraProject ;
              |    knora-admin:hasSelfJoinEnabled ?n0 ;
              |    knora-admin:projectDescription ?n1 ;
              |    knora-admin:projectShortcode ?n2 ;
              |    knora-admin:projectShortname ?n3 .
              |OPTIONAL { ?s knora-admin:projectKeyword ?n4 . }
              |OPTIONAL { ?s knora-admin:projectLogo ?n5 . }
              |OPTIONAL { ?s knora-admin:projectLongname ?n6 . }
              |OPTIONAL { ?s knora-admin:projectRestrictedViewSize ?n7 . }
              |OPTIONAL { ?s knora-admin:projectRestrictedViewWatermark ?n8 . }
              |OPTIONAL { ?s knora-admin:hasAllowedCopyrightHolder ?n9 . }
              |OPTIONAL { ?s knora-admin:hasEnabledLicense ?n10 . }
              |OPTIONAL { ?s knora-admin:hasDataLicense ?n11 . }
              |OPTIONAL { ?s knora-admin:hasDataCopyrightHolder ?n12 . }
              |OPTIONAL { ?s knora-admin:hasDefaultDataAuthorship ?n13 . }
              |OPTIONAL { ?s knora-admin:hasResourceDescriptionsEnabled ?n14 . } } }
              |""".stripMargin
        } yield assertTrue(canonical(query.sparql) == canonical(expected))
      },
    ),
    suite("findAllQuery")(
      // Golden-pins the whole-subject findAll SPARQL: no per-property enumeration, no OPTIONALs.
      test("build a whole-subject CONSTRUCT scoped to the named graph") {
        for {
          repo    <- ZIO.service[KnoraProjectRepoLive]
          query    = repo.findAllQuery
          expected =
            """CONSTRUCT { ?s ?p ?o . }
              |WHERE { GRAPH <http://www.knora.org/data/admin> { ?s a <http://www.knora.org/ontology/knora-admin#knoraProject> ;
              |    ?p ?o . } }
              |""".stripMargin
        } yield assertTrue(canonical(query.sparql) == canonical(expected))
      },
    ),
  ).provide(
    KnoraProjectRepoLive.layer,
    TriplestoreServiceInMemory.emptyLayer,
    CacheManager.layer,
    TestStringFormatter.layer,
  )
}
