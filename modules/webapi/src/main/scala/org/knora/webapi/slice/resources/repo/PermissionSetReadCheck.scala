/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn

/**
 * The triplestore-side counterpart of `PermissionUtilADM.getUserPermissionADM` for reading: a `FILTER EXISTS` that
 * keeps `obj` only if one of its set's grants (at any level) names a principal the user holds in `project`.
 * Grants and set triples are matched only in [[PermissionSetTriples.graph]], never in another graph.
 *
 * Reserved variable names: `?permissionSetReadCheckSet`, `?permissionSetReadCheckLevel`,
 * `?permissionSetReadCheckPrincipal`. `project` is joined inside `VALUES`, so the surrounding query must bind it;
 * the check fails closed (selects nothing) when it is unbound. Without a set link only the ProjectAdminAll branch
 * can match, since a link exists exactly when `hasPermissions` does.
 */
object PermissionSetReadCheck {

  /** Empty for SystemAdmin and SystemUser, who read everything. */
  def apply(obj: Variable, project: Variable, user: User): Fragment =
    if (user.isSystemAdmin || user.isSystemUser) Fragment.empty
    else {
      val setsGraph  = Iri.unsafeFrom(PermissionSetTriples.graph.value)
      val hasSet     = Iri.unsafeFrom(KnoraBase.HasPermissionSet)
      val attachedTo = Iri.unsafeFrom(KnoraBase.AttachedToUser)
      val levels     = Permission.ObjectAccess.all.toSeq.map(PermissionSetTriples.predicate).sortBy(_.value)
      val creator    = Iri.unsafeFrom(builtIn.Creator.id.value)
      val anonymous  = user.isAnonymousUser

      // An unparsable stored IRI is dropped, which only narrows what the user can read.
      def iri(value: String): Option[Iri] = Iri.from(value).toOption

      val everywhere: Seq[Iri] =
        (builtIn.UnknownUser +: (if (anonymous) Nil else Seq(builtIn.KnownUser))).flatMap(g => iri(g.id.value))
      val perProject: Seq[(Iri, Iri)] =
        if (anonymous) Nil
        else
          (for {
            (projectIri, groups) <- user.permissions.groupsPerProject.toSeq.sortBy(_._1)
            group                <- groups.distinct.sorted
            p                    <- iri(projectIri)
            g                    <- iri(group)
          } yield (p, g))
      val adminProjects: Seq[Iri] =
        if (anonymous) Nil
        else
          user.permissions.administrativePermissionsPerProject.keys.toSeq.sorted
            .filter(user.permissions.hasProjectAdminAllPermissionFor)
            .flatMap(iri)

      val rows: Seq[Fragment] =
        everywhere.map(g => sparql"(UNDEF $g)") ++ perProject.map((p, g) => sparql"($p $g)")
      val levelList = Fragment.join(levels.map(l => sparql"$l"))
      val userIri   = if (anonymous) None else iri(user.id)

      val grantsToHeldPrincipals =
        sparql"""|{
                 |  GRAPH $setsGraph { ?permissionSetReadCheckSet ?permissionSetReadCheckLevel ?permissionSetReadCheckPrincipal }
                 |  VALUES ?permissionSetReadCheckLevel { $levelList }
                 |  VALUES ($project ?permissionSetReadCheckPrincipal) {
                 |    ${rows.joinLines}
                 |  }
                 |}"""
      val grantsToCreator = userIri.whenSome(u => sparql"""|{
                 |  GRAPH $setsGraph { ?permissionSetReadCheckSet ?permissionSetReadCheckLevel $creator }
                 |  VALUES ?permissionSetReadCheckLevel { $levelList }
                 |  $obj $attachedTo $u .
                 |}""")
      val adminOfProject =
        sparql"""|{
                 |  VALUES $project { ${Fragment.join(adminProjects.map(p => sparql"$p"))} }
                 |}""".unless(adminProjects.isEmpty)

      val linked  = Seq(grantsToHeldPrincipals, grantsToCreator).filter(_.render.nonEmpty)
      val viaLink =
        sparql"""|{
                 |  $obj $hasSet ?permissionSetReadCheckSet .
                 |  ${Fragment.join(linked, Fragment.raw("\nUNION\n"))}
                 |}"""
      val branches = Seq(viaLink, adminOfProject).filter(_.render.nonEmpty)
      sparql"""|FILTER(BOUND($project) && EXISTS {
               |  ${Fragment.join(branches, Fragment.raw("\nUNION\n"))}
               |})"""
    }
}
