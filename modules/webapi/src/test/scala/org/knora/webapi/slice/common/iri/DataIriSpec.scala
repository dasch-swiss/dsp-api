/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.iri

import org.junit.runner.RunWith
import zio.test.*

import scala.language.strictEquality

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo.builtIn.SystemProject

@RunWith(classOf[DspZTestJUnitRunner])
class DataIriSpec extends ZIOSpecDefault {

  private def shortcodeOf(iri: String): Option[String] = DataIri.unsafeFrom(iri).shortcode.map(_.value)

  override def spec: Spec[TestEnvironment, Any] = suite("DataIri")(
    test("accepts the IRIs of data and of data graphs") {
      val iris = List(
        "http://rdfh.ch/0001/a-thing",
        "http://rdfh.ch/Ef9heHjPWDS7dMR_gGax2Q",
        "http://rdfh.ch/lists/0001/treeList",
        "http://rdfh.ch/projects/0001",
        "http://www.knora.org/data/0001/anything",
      )
      assertTrue(iris.forall(iri => DataIri.from(iri).map(_.value).contains(iri)))
    },
    test("rejects definition IRIs, external IRIs and the empty text") {
      val others = List(
        "http://www.knora.org/ontology/0001/anything#Thing",
        "http://0.0.0.0:3333/ontology/0001/anything/v2#Thing",
        "http://xmlns.com/foaf/0.1/Person",
        "",
      )
      assertTrue(others.forall(DataIri.from(_).isLeft))
    },
    test("never holds a character that ends an IRI in SPARQL") {
      assertTrue(DataIri.from("http://rdfh.ch/0001/a> . ?s ?p ?o").forall(iri => !iri.value.exists("<> ".contains(_))))
    },
    test("knows the project of a resource, a value and a standoff tag, in upper case") {
      assertTrue(
        shortcodeOf("http://rdfh.ch/082a/a-thing").contains(Shortcode.unsafeFrom("082A").value),
        shortcodeOf("http://rdfh.ch/0001/a-thing/values/a-value").contains("0001"),
        shortcodeOf("http://rdfh.ch/0001/a-thing/values/a-value/standoff/3").contains("0001"),
      )
    },
    test("made from a project equals the one read from a query, and the system project keeps its IRI") {
      val project = "http://rdfh.ch/projects/0001"
      assertTrue(
        DataIri.from(project).contains(DataIri.fromProject(ProjectIri.unsafeFrom(project))),
        DataIri.fromProject(SystemProject.id).value == "http://www.knora.org/ontology/knora-admin#SystemProject",
      )
    },
    test("knows no project for a list node, a project or a user") {
      assertTrue(
        shortcodeOf("http://rdfh.ch/lists/0001/treeList").isEmpty,
        shortcodeOf("http://rdfh.ch/projects/0001").isEmpty,
        shortcodeOf("http://rdfh.ch/users/root").isEmpty,
      )
    },
  )
}
