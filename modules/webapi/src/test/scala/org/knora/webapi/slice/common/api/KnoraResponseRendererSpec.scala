/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.api

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.InconsistentRepositoryDataException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.api.admin.model.ProjectGetResponse
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris

@RunWith(classOf[DspZTestJUnitRunner])
class KnoraResponseRendererSpec extends ZIOSpecDefault {

  private def project(ontologies: String*): Project = Project(
    id = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001"),
    shortname = Shortname.unsafeFrom("anything"),
    shortcode = Shortcode.unsafeFrom("0001"),
    longname = None,
    description = Seq.empty,
    keywords = Seq.empty,
    logo = None,
    ontologies = ontologies,
    selfjoin = SelfJoin.CannotJoin,
    allowedCopyrightHolders = Set.empty,
    enabledLicenses = Set.empty,
  )

  private def toExternal(ontologies: String*): RIO[KnoraResponseRenderer, Seq[String]] =
    ZIO.serviceWithZIO[KnoraResponseRenderer](
      _.toExternal(ProjectGetResponse(project(ontologies*))).map(_.project.ontologies),
    )

  override val spec = suite("KnoraResponseRenderer")(
    test("writes the ontologies of a project in the complex schema and keeps their order") {
      toExternal("http://www.knora.org/ontology/0001/something", "http://www.knora.org/ontology/0001/anything").map(
        actual =>
          assertTrue(
            actual == Seq(
              "http://0.0.0.0:3333/ontology/0001/something/v2",
              "http://0.0.0.0:3333/ontology/0001/anything/v2",
            ),
          ),
      )
    },
    test("fails for stored data that names no ontology") {
      val wrong = List("http://www.knora.org/ontology/0001/anything#Thing", "http://rdfh.ch/0001/a-thing")
      ZIO
        .foreach(wrong)(toExternal(_).exit)
        .map(actual =>
          assertTrue(
            actual == wrong.map(iri =>
              Exit.fail(InconsistentRepositoryDataException(s"<$iri> is not the IRI of an ontology of a project")),
            ),
          ),
        )
    },
  ).provide(KnoraResponseRenderer.layer, TestDefinitionIris.converterLayer, AppConfig.layer)
}
