/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.sharedtestdata.SharedTestDataADM
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.resources.contract.DescriptionValuesContract
import org.knora.webapi.slice.resources.contract.DescriptionValuesContractSuite
import org.knora.webapi.slice.resources.contract.DescriptionValuesFixture
import org.knora.webapi.slice.resources.contract.SeedText
import org.knora.webapi.slice.resources.contract.SeedValue
import org.knora.webapi.slice.resources.contract.SeedVersion
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/** The shared contract cases against the triplestore-backed contract, over the data graph of project 0001. */
@RunWith(classOf[DspZTestJUnitRunner])
class DescriptionValuesContractLiveSpec extends E2EZSpec {

  private val dataGraph   = "http://www.knora.org/data/0001/anything"
  private val kb          = "http://www.knora.org/ontology/knora-base#"
  private val rdf         = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"
  private val user        = "http://rdfh.ch/users/root"
  private val standard    = "http://rdfh.ch/standoff/mappings/StandardMapping"
  private val permissions =
    "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser"

  private def literal(text: String): String =
    text.flatMap(c => if (c < ' ') f"\\u${c.toInt}%04X" else c.toString)

  private def valueTriples(v: SeedValue, index: Int): String = {
    val iri        = s"<${v.iri.value}>"
    val (tpe, str) = v.text match {
      case SeedText.Plain(text)        => ("TextValue", text)
      case SeedText.StandardMapping(t) => ("TextValue", t)
      case SeedText.CustomMapping(_)   => ("TextValue", "custom")
      case SeedText.NonText            => ("IntValue", "1")
    }
    val mapping = v.text match {
      case SeedText.StandardMapping(_) => s"$iri <${kb}valueHasMapping> <$standard> ."
      case SeedText.CustomMapping(m)   => s"$iri <${kb}valueHasMapping> <$m> ."
      case _                           => ""
    }
    val link = v.version match {
      case SeedVersion.Current         => s"<${v.resource.value}> <${v.property.toInternalSchema.toIri}> $iri ."
      case SeedVersion.EarlierOf(head) => s"<${head.value}> <${kb}previousValue> $iri ."
    }
    val uuid = f"seed$index%017dAAAA".take(22)
    s"""$link
       |$iri <${rdf}type> <$kb$tpe> ;
       |  <${kb}valueHasString> "${literal(str)}" ;
       |  <${kb}valueHasOrder> ${v.order} ;
       |  <${kb}valueHasUUID> "$uuid" ;
       |  <${kb}hasPermissions> "$permissions" ;
       |  <${kb}attachedToUser> <$user> ;
       |  <${kb}valueCreationDate> "2026-11-01T10:00:00Z"^^<http://www.w3.org/2001/XMLSchema#dateTime> ;
       |  <${kb}isDeleted> ${v.deleted} .
       |$mapping""".stripMargin
  }

  private def seed(fx: DescriptionValuesFixture): Update = {
    val resources = fx.resources
      .map(r => s"<${r.iri.value}> <${rdf}type> <${r.resourceClass.toInternalSchema.toIri}> .")
      .mkString("\n")
    val values = fx.values.zipWithIndex.map { case (v, i) => valueTriples(v, i) }.mkString("\n")
    Update(s"""DROP SILENT GRAPH <$dataGraph> ;
              |INSERT DATA { GRAPH <$dataGraph> {
              |$resources
              |$values
              |} }""".stripMargin)
  }

  private def prepare(
    fx: DescriptionValuesFixture,
  ): ZIO[TriplestoreService & KnoraProjectService & StandoffMappingService, Throwable, DescriptionValuesContract] =
    for {
      triplestore <- ZIO.service[TriplestoreService]
      projects    <- ZIO.service[KnoraProjectService]
      mappings    <- ZIO.service[StandoffMappingService]
      _           <- triplestore.query(seed(fx))
    } yield DescriptionValuesContractLive(projects, triplestore, mappings)

  override val e2eSpec: Spec[env, Any] =
    DescriptionValuesContractSuite.tests(
      Shortcode.unsafeFrom("0001"),
      prepare,
      SharedTestDataADM.rootUser,
      SharedTestDataADM.anythingUser1,
    )
}
