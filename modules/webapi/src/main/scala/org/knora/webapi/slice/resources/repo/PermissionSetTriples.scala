/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.resources.domain.PermissionSet

/** The triples of a permission set. Every writer renders sets through this, so a shared set is stored one way. */
object PermissionSetTriples {

  private def predicate(level: Permission.ObjectAccess): Iri = Iri.unsafeFrom(KnoraBase.KnoraBasePrefixExpansion + {
    level match {
      case Permission.ObjectAccess.RestrictedView => "grantsViewRestricted"
      case Permission.ObjectAccess.View           => "grantsView"
      case Permission.ObjectAccess.Modify         => "grantsModify"
      case Permission.ObjectAccess.Delete         => "grantsDelete"
      case Permission.ObjectAccess.ChangeRights   => "grantsChangeRights"
    }
  })

  def apply(set: PermissionSet): Fragment = {
    val subject = Iri.unsafeFrom(set.iri.value)
    val grants  =
      set.grants.toSeq
        .flatMap((level, principals) => principals.toSeq.map(p => (predicate(level), Iri.unsafeFrom(p.value))))
        .sortBy((pred, principal) => (pred.value, principal.value))
        .map((pred, principal) => sparql"$subject $pred $principal .")
    (sparql"$subject a ${Iri.unsafeFrom(KnoraBase.KnoraBasePrefixExpansion + "PermissionSet")} ." +: grants).joinLines
  }
}
