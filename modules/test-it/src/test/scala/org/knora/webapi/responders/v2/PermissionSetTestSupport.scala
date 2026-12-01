/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import zio.*

import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.slice.resources.repo.PermissionSetTriples
import org.knora.webapi.slice.resources.repo.service.ResourceModel.ActiveResource
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select

/** Reads permission literals, links and sets back from the triplestore, for the permission-set write specs. */
object PermissionSetTestSupport {
  val kb = "http://www.knora.org/ontology/knora-base#"

  private val tokenOfPredicate: Map[String, String] =
    ObjectAccess.all.map(level => PermissionSetTriples.predicate(level).value -> level.token).toMap

  def select(query: String): RIO[TestHelper, Seq[Map[String, String]]] =
    ZIO.serviceWithZIO[TestHelper](_.triplestoreService.query(Select(query))).map(_.results.bindings.map(_.rowMap))

  def objectsOf(subject: String, predicate: String): RIO[TestHelper, Set[String]] =
    select(s"SELECT ?o WHERE { GRAPH ?g { <$subject> <$predicate> ?o } }").map(_.map(_("o")).toSet)

  def literalsOf(subject: String): RIO[TestHelper, Set[String]] = objectsOf(subject, kb + "hasPermissions")

  def linksOf(subject: String): RIO[TestHelper, Set[String]] = objectsOf(subject, kb + "hasPermissionSet")

  /** The canonical grants read back from the stored triples of a set. */
  def storedCanonical(set: String): RIO[TestHelper, String] =
    select(s"SELECT ?p ?o WHERE { GRAPH <${PermissionSetTriples.graph.value}> { <$set> ?p ?o } }").map(
      _.flatMap(row => tokenOfPredicate.get(row("p")).map(token => s"$token ${row("o")}")).sorted.mkString("\n"),
    )

  private def checkSet(literals: Set[String], links: Set[String]): RIO[TestHelper, Boolean] =
    for {
      expected <-
        ZIO.foreach(literals.headOption)(l => ZIO.fromEither(PermissionSet.from(l)).mapError(IllegalStateException(_)))
      stored <- ZIO.foreach(links.headOption)(storedCanonical)
    } yield literals.size == 1 && links.size == 1 &&
      expected.map(_.iri.value) == links.headOption &&
      expected.map(_.canonical) == stored

  /** The object has one literal and one link, and the linked set stores exactly the grants of the literal. */
  def checkLinked(subject: String): RIO[TestHelper, Boolean] =
    for {
      literals <- literalsOf(subject)
      links    <- linksOf(subject)
      ok       <- checkSet(literals, links)
    } yield ok

  /** As [[checkLinked]], except that an object without a literal must have no link either. */
  def consistent(subject: String): RIO[TestHelper, Boolean] =
    for {
      literals <- literalsOf(subject)
      links    <- linksOf(subject)
      ok       <- if (literals.isEmpty) ZIO.succeed(links.isEmpty) else checkSet(literals, links)
    } yield ok

  /** Every value of the resource, with all its previous versions. */
  def chainOf(resource: ActiveResource): RIO[TestHelper, Set[String]] =
    select(
      s"""SELECT DISTINCT ?s WHERE {
         |  GRAPH ?g { <${resource.iri.value}> ?p ?v . ?v <${kb}previousValue>* ?s . ?s <${kb}isDeleted> ?d }
         |}""".stripMargin,
    ).map(_.map(_("s")).toSet)

  /** The versions in the resource's value chains that are marked deleted. */
  def deletedVersionsOf(resource: ActiveResource): RIO[TestHelper, Set[String]] =
    select(
      s"""SELECT DISTINCT ?s WHERE {
         |  GRAPH ?g { <${resource.iri.value}> ?p ?v . ?v <${kb}previousValue>* ?s . ?s <${kb}isDeleted> true }
         |}""".stripMargin,
    ).map(_.map(_("s")).toSet)

  def chainConsistent(resource: ActiveResource): RIO[TestHelper, Boolean] =
    chainOf(resource).flatMap(ZIO.foreach(_)(consistent)).map(_.forall(identity))
}
