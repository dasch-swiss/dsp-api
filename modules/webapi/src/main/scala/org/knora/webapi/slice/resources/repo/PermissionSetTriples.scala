/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.domain.model.Permission.ObjectAccess
import org.knora.webapi.slice.resources.domain.PermissionSet

/**
 * The triples of a permission set, shared by every writer so that all of them store a set identically.
 * Writing them for a set that already exists changes nothing, since the IRI follows from the grants.
 */
object PermissionSetTriples {

  private val kb = "http://www.knora.org/ontology/knora-base#"

  def predicate(level: ObjectAccess): Iri = Iri.unsafeFrom(kb + predicateName(level))

  private def predicateName(level: ObjectAccess): String = level match {
    case ObjectAccess.RestrictedView => "grantsViewRestricted"
    case ObjectAccess.View           => "grantsView"
    case ObjectAccess.Modify         => "grantsModify"
    case ObjectAccess.Delete         => "grantsDelete"
    case ObjectAccess.ChangeRights   => "grantsChangeRights"
  }

  def apply(set: PermissionSet): Fragment = {
    val subject = Iri.unsafeFrom(set.iri.value)
    val grants  =
      set.grants.toSeq
        .flatMap((level, principals) => principals.toSeq.map(p => (predicate(level).value, p.value)))
        .sorted
        .map((pred, principal) => sparql"$subject ${Iri.unsafeFrom(pred)} ${Iri.unsafeFrom(principal)} .")
    (sparql"$subject a ${Iri.unsafeFrom(kb + "PermissionSet")} ." +: grants).joinLines
  }
}
