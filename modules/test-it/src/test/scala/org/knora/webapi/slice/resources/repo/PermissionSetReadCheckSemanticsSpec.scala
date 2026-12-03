/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.nio.file.Files
import java.nio.file.Paths
import scala.jdk.CollectionConverters.*

import org.knora.sparqlbuilder.Variable
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionADM
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionsDataADM
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.admin.domain.service.KnoraUserRepo
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * Runs [[PermissionSetReadCheck]] on the triplestore against the 61 distinct dev permission sets and compares the
 * visible objects with `PermissionUtilADM.getUserPermissionADM` for each kind of user.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetReadCheckSemanticsSpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = Nil

  private val kb         = "http://www.knora.org/ontology/knora-base#"
  private val dataGraph  = "http://www.knora.org/data/0001/permreadcheck"
  private val projectP   = "http://rdfh.ch/projects/0001"
  private val projectQ   = "http://rdfh.ch/projects/0002"
  private val creator    = "http://rdfh.ch/users/read-check-creator"
  private val valueMaker = "http://rdfh.ch/users/read-check-value-creator"
  private val member     = builtIn.ProjectMember.id.value
  private val projAdmin  = builtIn.ProjectAdmin.id.value

  private val devLiterals: List[String] = {
    val path = Paths.get("modules/webapi/src/test/resources/permission-sets/dev-permission-literals.tsv")
    Files
      .readAllLines(path)
      .asScala
      .drop(1)
      .filter(_.nonEmpty)
      .map(_.split('\t').head.stripPrefix("\"").stripSuffix("\""))
      .toList
  }

  private val sets: List[(PermissionSet, String)] =
    devLiterals.map(l => PermissionSet.unsafeFrom(l) -> l).distinctBy(_._1.iri)

  private val customGroups: List[String] =
    sets.flatMap(_._1.grants.values.flatten.map(_.value)).distinct.filterNot(_.contains("knora-admin#")).sorted

  /** (object IRI, its creator, its literal, its set): resources are created by `creator`, values by `valueMaker`. */
  private final case class Obj(iri: String, creator: String, literal: String, set: PermissionSet)

  private val resources      = sets.zipWithIndex.map((s, i) => Obj(s"http://rdfh.ch/read-check/res$i", creator, s._2, s._1))
  private val values         = sets.zipWithIndex.map((s, i) => Obj(s"http://rdfh.ch/read-check/val$i", valueMaker, s._2, s._1))
  private val forgedLinkOnly = "http://rdfh.ch/read-check/forged-link"
  private val forgedExtra    = "http://rdfh.ch/read-check/forged-extra"
  private val unlinked       = "http://rdfh.ch/read-check/unlinked"
  private val creatorOnly    = sets.collectFirst { case (s, l) if l == "CR knora-admin:Creator" => s }.get

  private def user(
    id: String,
    groups: Map[String, Seq[String]] = Map.empty,
    admin: Map[String, Set[Permission.Administrative]] = Map.empty,
  ): User =
    User(
      id = id,
      username = "u",
      email = "u@example.com",
      givenName = "u",
      familyName = "u",
      status = true,
      lang = "en",
      permissions = PermissionsDataADM(groups, admin.view.mapValues(_.map(PermissionADM.from)).toMap),
    )

  private val adminAll: Set[Permission.Administrative] = Set(Permission.Administrative.ProjectAdminAll)

  private val users: List[(String, User)] =
    List(
      "anonymous"                 -> user(KnoraUserRepo.builtIn.AnonymousUser.id.value),
      "known"                     -> user("http://rdfh.ch/users/known"),
      "member of P"               -> user("http://rdfh.ch/users/mp", Map(projectP -> Seq(member))),
      "member of another project" -> user(
        "http://rdfh.ch/users/mq",
        Map(projectQ -> (member +: customGroups.take(3))),
      ),
      "creator"                    -> user(creator),
      "value creator"              -> user(valueMaker, Map(projectP -> Seq(member))),
      "ProjectAdmin without all"   -> user("http://rdfh.ch/users/pa", Map(projectP -> Seq(member, projAdmin))),
      "group with ProjectAdminAll" -> user(
        "http://rdfh.ch/users/ga",
        Map(projectP -> Seq("http://rdfh.ch/groups/0001/g")),
        Map(projectP -> adminAll),
      ),
      "ProjectAdminAll on Q only" -> user(
        "http://rdfh.ch/users/gq",
        Map(projectP -> Seq(member)),
        Map(projectQ -> adminAll),
      ),
      "SystemAdmin" -> user(
        "http://rdfh.ch/users/sa",
        Map(KnoraProjectRepo.builtIn.SystemProject.id.value -> Seq(builtIn.SystemAdmin.id.value)),
      ),
      "SystemUser" -> user(KnoraUserRepo.builtIn.SystemUser.id.value),
    ) ++ customGroups.map(g =>
      s"member of $g" -> user(s"http://rdfh.ch/users/g-${g.hashCode}", Map(projectP -> Seq(member, g))),
    )

  private def update(sparql: String) = ZIO.serviceWithZIO[TriplestoreService](_.query(Update(sparql)))

  private def objectTriples(o: Obj, extra: String = "") =
    s"""<${o.iri}> <${kb}hasPermissions> "${o.literal}" ;
       |  <${kb}hasPermissionSet> <${o.set.iri.value}> ;
       |  <${kb}attachedToUser> <${o.creator}> $extra.""".stripMargin

  private val load = {
    val resourceTriples = resources.map(objectTriples(_, s"; <${kb}attachedToProject> <$projectP> ")).mkString("\n")
    val valueTriples    = values
      .zip(resources)
      .map { (v, r) =>
        objectTriples(v) + s"\n<${r.iri}> <${kb}hasValue> <${v.iri}> ."
      }
      .mkString("\n")
    // Grants written next to the objects, outside the sets graph, must never count.
    val forged =
      s"""<$forgedLinkOnly> <${kb}hasPermissionSet> <http://rdfh.ch/permissionsets/v1/00000000000000000000000000000000> ;
         |  <${kb}attachedToProject> <$projectP> .
         |<http://rdfh.ch/permissionsets/v1/00000000000000000000000000000000> <${kb}grantsView> <${builtIn.UnknownUser.id.value}> .
         |<$forgedExtra> <${kb}hasPermissionSet> <${creatorOnly.iri.value}> ;
         |  <${kb}attachedToProject> <$projectP> .
         |<${creatorOnly.iri.value}> <${kb}grantsView> <${builtIn.UnknownUser.id.value}> , <${builtIn.KnownUser.id.value}> .""".stripMargin
    val unlinkedTriples =
      s"""<$unlinked> <${kb}hasPermissions> "V knora-admin:UnknownUser" ;
         |  <${kb}attachedToUser> <$creator> ;
         |  <${kb}attachedToProject> <$projectP> .""".stripMargin
    update(s"DROP SILENT GRAPH <$dataGraph>") *>
      update(
        PermissionSetTriples.withSets(
          s"INSERT DATA { GRAPH <$dataGraph> { $resourceTriples\n$valueTriples\n$forged\n$unlinkedTriples } }",
          sets.map(_._1),
        ),
      )
  }

  private def visible(u: User, valuesOnly: Boolean): ZIO[TriplestoreService, Throwable, Set[String]] =
    select(
      u,
      if (valuesOnly) s"?res <${kb}attachedToProject> ?proj ; <${kb}hasValue> ?obj ."
      else s"?obj <${kb}attachedToProject> ?proj .",
    )

  private def select(u: User, body: String): ZIO[TriplestoreService, Throwable, Set[String]] = {
    val check = PermissionSetReadCheck(Variable("obj"), Variable("proj"), u).render
    ZIO
      .serviceWithZIO[TriplestoreService](_.query(Select(s"SELECT ?obj WHERE { $body $check }")))
      .map(_.getCol("obj").filter(_.startsWith("http://rdfh.ch/read-check/")).toSet)
  }

  private def expected(u: User, objs: List[Obj]): Set[String] =
    objs
      .filter(o => PermissionUtilADM.getUserPermissionADM(o.creator, projectP, o.literal, u).isDefined)
      .map(_.iri)
      .toSet

  private def readsEverywhere(u: User): Boolean =
    u.isSystemAdmin || u.isSystemUser || u.permissions.hasProjectAdminAllPermissionFor(projectP)

  /** Objects without a set link: only the ProjectAdminAll branch (or no check at all) can match them. */
  private def expectedWithoutLink(u: User): Set[String] =
    if (readsEverywhere(u)) Set(unlinked, forgedLinkOnly, forgedExtra) else Set.empty

  override val e2eSpec: Spec[env, Any] = suite("PermissionSetReadCheck semantics")(
    test("the dev data yields 61 distinct sets") {
      load.as(assertTrue(sets.size == 61))
    },
    test("for every kind of user the check selects what getUserPermissionADM grants") {
      ZIO
        .foreach(users) { (name, u) =>
          for {
            res  <- visible(u, valuesOnly = false)
            vals <- visible(u, valuesOnly = true)
          } yield (
            name,
            res == expected(u, resources) ++ expectedWithoutLink(u),
            vals == expected(u, values),
          )
        }
        .map { results =>
          val failed = results.filter((_, r, v) => !(r && v)).map(_._1)
          assertTrue(failed.isEmpty, results.size == users.size)
        }
    },
    test("an unbound project variable selects nothing, unless the user is not checked") {
      ZIO
        .foreach(users) { (name, u) =>
          select(u, s"?obj <${kb}hasPermissions> ?literal .").map(name -> _)
        }
        .map { results =>
          val (unchecked, checked) = results.partition((n, _) => n == "SystemAdmin" || n == "SystemUser")
          assertTrue(checked.forall(_._2.isEmpty), unchecked.forall(_._2.nonEmpty))
        }
    },
    test("a grant written outside the sets graph never makes an object visible") {
      val untrusted = List("anonymous", "known", "member of P").map(n => users.find(_._1 == n).get._2)
      ZIO.foreach(untrusted)(visible(_, valuesOnly = false)).map { seen =>
        assertTrue(seen.forall(s => !s.contains(forgedLinkOnly) && !s.contains(forgedExtra)))
      }
    },
  )
}
