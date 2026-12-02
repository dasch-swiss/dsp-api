/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import zio.*

import org.knora.webapi.slice.resources.domain.PermissionSet
import org.knora.webapi.store.triplestore.api.TriplestoreService

/** What [[PermissionSetConsistency]] found; [[isConsistent]] is true when nothing is wrong. */
final case class PermissionSetConsistencyReport(
  mismatched: List[PermissionSetConsistency.Mismatch],
  literalsWithoutLink: Long,
  linksWithoutLiteral: Long,
) {
  def isConsistent: Boolean = mismatched.isEmpty && literalsWithoutLink == 0 && linksWithoutLiteral == 0
}

/**
 * Checks that an object has a permission-set link if and only if it has a permissions literal, and that the linked
 * set is the one of the literal.
 */
final class PermissionSetConsistency(triplestore: TriplestoreService) {

  def check: Task[PermissionSetConsistencyReport] =
    for {
      pairs  <- triplestore.query(PermissionSetConsistencyQuery.selectPairs)
      counts <- triplestore.query(PermissionSetConsistencyQuery.countOneSided)
      row     = counts.results.bindings.headOption.map(_.rowMap)
      count   = (name: String) => row.flatMap(_.get(name)).fold(0L)(_.toLong)
    } yield PermissionSetConsistencyReport(
      pairs.results.bindings
        .map(_.rowMap)
        .flatMap(r => PermissionSetConsistency.mismatch(r("literal"), r("set")))
        .toList,
      count("withoutLink"),
      count("withoutLiteral"),
    )
}

object PermissionSetConsistency {

  /** A literal whose objects are linked to a set that is not the literal's. `expected` is empty for an unparseable literal. */
  final case class Mismatch(literal: String, linked: String, expected: Option[String])

  private[repo] def mismatch(literal: String, linked: String): Option[Mismatch] =
    PermissionSet.from(literal) match {
      case Right(set) if set.iri.value == linked => None
      case Right(set)                            => Some(Mismatch(literal, linked, Some(set.iri.value)))
      case Left(_)                               => Some(Mismatch(literal, linked, None))
    }

  val layer: URLayer[TriplestoreService, PermissionSetConsistency] = ZLayer.derive[PermissionSetConsistency]
}
