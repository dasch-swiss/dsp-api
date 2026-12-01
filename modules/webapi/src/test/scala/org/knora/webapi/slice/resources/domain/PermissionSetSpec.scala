/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.domain

import org.junit.runner.RunWith
import zio.Scope
import zio.test.Spec
import zio.test.TestEnvironment
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import scala.io.Source
import scala.util.Using

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.admin.domain.model.Permission

@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetSpec extends ZIOSpecDefault {

  private val admin = "http://www.knora.org/ontology/knora-admin#"

  private val devLiterals: List[String] = {
    val path   = "/permission-sets/dev-permission-literals.tsv"
    val stream = Option(getClass.getResourceAsStream(path)).getOrElse(sys.error(s"Missing test resource $path"))
    Using.resource(Source.fromInputStream(stream, "UTF-8")) {
      _.getLines().drop(1).filter(_.nonEmpty).map(_.split('\t').head.stripPrefix("\"").stripSuffix("\"")).toList
    }
  }

  private def set(literal: String): PermissionSet = PermissionSet.unsafeFrom(literal)
  private def principal(iri: String): Principal   = Principal.unsafeFrom(iri)

  val spec: Spec[TestEnvironment & Scope, Nothing] = suite("PermissionSet")(
    test("all dev literals parse, yield 61 distinct IRIs and round-trip through toLiteral") {
      val parsed = devLiterals.map(PermissionSet.from)
      val sets   = parsed.collect { case Right(s) => s }
      assertTrue(
        devLiterals.size == 76,
        sets.size == 76,
        sets.map(_.iri).distinct.size == 61,
        sets.forall(s => PermissionSet.from(s.toLiteral) == Right(s)),
      )
    },
    test("part order, group order and prefix form do not change the IRI") {
      val a = set("V knora-admin:KnownUser,knora-admin:UnknownUser|CR knora-admin:ProjectAdmin")
      val b = set(s"CR ${admin}ProjectAdmin|V knora-admin:UnknownUser,${admin}KnownUser")
      assertTrue(a == b, a.iri == b.iri)
    },
    test("a principal granted at every level differs from one granted at CR only") {
      val all = set(
        "CR knora-admin:ProjectAdmin|D knora-admin:ProjectAdmin|M knora-admin:ProjectAdmin|" +
          "V knora-admin:ProjectAdmin|RV knora-admin:ProjectAdmin",
      )
      assertTrue(all.iri != set("CR knora-admin:ProjectAdmin").iri)
    },
    test("a duplicate level merges its principals") {
      val s = set("V knora-admin:KnownUser|V knora-admin:UnknownUser")
      assertTrue(
        s.grants == Map(
          Permission.ObjectAccess.View -> Set(principal(admin + "KnownUser"), principal(admin + "UnknownUser")),
        ),
      )
    },
    test("from rejects an unknown token, a part without principals and an empty literal") {
      assertTrue(
        PermissionSet.from("X knora-admin:KnownUser").isLeft,
        PermissionSet.from("V ").isLeft,
        PermissionSet.from("").isLeft,
      )
    },
    test("the IRI of a fixed literal is stable") {
      val s =
        set("CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser")
      assertTrue(s.iri.value == "http://rdfh.ch/permissionsets/v1/d356d2fd7983b349163878ae7969b981")
    },
    test("withGrant and without round-trip") {
      val base  = set("V knora-admin:KnownUser")
      val extra = principal(admin + "ProjectAdmin")
      val grown = base.withGrant(extra, Permission.ObjectAccess.ChangeRights)
      assertTrue(
        grown == set("CR knora-admin:ProjectAdmin|V knora-admin:KnownUser"),
        grown.without(extra) == Right(base),
        base.without(principal(admin + "KnownUser")).isLeft,
      )
    },
    test("Principal expands the knora-admin short form and rejects separators and invalid IRIs") {
      assertTrue(
        principal("knora-admin:ProjectAdmin") == principal(admin + "ProjectAdmin"),
        set("V knora-admin:KnownUser").withGrant(principal("knora-admin:UnknownUser"), Permission.ObjectAccess.View) ==
          set("V knora-admin:KnownUser,knora-admin:UnknownUser"),
        Principal.from("http://rdfh.ch/groups/0001/a,b").isLeft,
        Principal.from("http://rdfh.ch/groups/0001/a|b").isLeft,
        Principal.from("http://rdfh.ch/groups/0001/a<b").isLeft,
        Principal.from("not-an-iri").isLeft,
      )
    },
    test("PermissionSetIri rejects a malformed IRI") {
      assertTrue(
        PermissionSetIri.from("http://rdfh.ch/permissionsets/v1/xyz").isLeft,
        PermissionSetIri.from("http://rdfh.ch/permissionsets/v1/" + "A" * 32).isLeft,
        PermissionSetIri.from("http://rdfh.ch/permissionsets/v1/" + "a" * 32).isRight,
      )
    },
  )
}
