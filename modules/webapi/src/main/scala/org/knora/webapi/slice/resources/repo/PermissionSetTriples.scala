/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.NamedGraphs.DataNamedGraphStart
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.domain.PermissionSet

/** The triples of a permission set. Every writer renders sets through this, so a shared set is stored one way. */
object PermissionSetTriples {

  /** The graph that holds every permission set. */
  val graph: InternalIri = InternalIri(s"$DataNamedGraphStart/permissionsets")

  private def predicate(level: Permission.ObjectAccess): Iri = Iri.unsafeFrom(level match {
    case Permission.ObjectAccess.RestrictedView => KnoraBase.GrantsViewRestricted
    case Permission.ObjectAccess.View           => KnoraBase.GrantsView
    case Permission.ObjectAccess.Modify         => KnoraBase.GrantsModify
    case Permission.ObjectAccess.Delete         => KnoraBase.GrantsDelete
    case Permission.ObjectAccess.ChangeRights   => KnoraBase.GrantsChangeRights
  })

  def apply(set: PermissionSet): Fragment = {
    val subject = Iri.unsafeFrom(set.iri.value)
    val grants  =
      set.grants.toSeq
        .flatMap((level, principals) => principals.toSeq.map(p => (predicate(level), Iri.unsafeFrom(p.value))))
        .sortBy((pred, principal) => (pred.value, principal.value))
        .map((pred, principal) => sparql"$subject $pred $principal .")
    (sparql"$subject a ${Iri.unsafeFrom(KnoraBase.PermissionSet)} ." +: grants).joinLines
  }

  /** An `INSERT DATA` of the sets' triples into [[graph]]; shared sets are written once. */
  def insertData(sets: Iterable[PermissionSet]): Fragment = {
    val triples = sets.toSeq.distinctBy(_.iri).map(apply).joinLines
    sparql"INSERT DATA { GRAPH ${Iri.unsafeFrom(graph.value)} { $triples } }"
  }

  /** `operation` followed by the sets' insert, so object and sets are written in one update request. */
  def appendTo(operation: String, sets: Iterable[PermissionSet]): String =
    List(Fragment.raw(s"$operation ;"), insertData(sets)).joinLines.render
}
