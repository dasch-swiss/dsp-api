/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*

/** The predicates of a value object that the generic `?valueObject ?valueObjectProperty ?o` projection must not return. */
object ValueObjectPredicates {

  // Shared so that a new internal predicate is hidden at every projection by editing one place.
  private def filterExcluding(permissions: Seq[String]): Fragment = {
    val predicates = "knora-base:valueHasStandoff" +: (permissions :+ "knora-base:hasPermissionSet")
    Fragment.raw(predicates.map(p => s"?valueObjectProperty != $p").mkString("FILTER(", " && ", ")"))
  }

  /** For queries that read permissions through a separate pattern. */
  val withoutPermissions: Fragment = filterExcluding(Seq("knora-base:hasPermissions"))

  /** For queries that read value permissions through the generic projection. */
  val keepingPermissions: Fragment = filterExcluding(Seq.empty)
}
