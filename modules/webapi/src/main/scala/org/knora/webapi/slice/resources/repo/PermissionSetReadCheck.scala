/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraGroupRepo.builtIn

/**
 * The triplestore-side counterpart of `PermissionUtilADM.getUserPermissionADM` for reading: a `FILTER EXISTS` that
 * keeps `obj` only if one of its set's grants (at any level) names a principal the user holds in `project`.
 * Grants and set triples are matched only in [[PermissionSetTriples.graph]], never in another graph. The level is
 * left open: that graph holds only grants and `rdf:type` triples, and a principal is never a class. Listing the five
 * levels in `VALUES` made whole-class counts about 2.5 times slower.
 *
 * Reserved variable names: `?permissionSetReadCheckSet`, `?permissionSetReadCheckLevel`,
 * `?permissionSetReadCheckPrincipal`. `project` is joined inside `VALUES`, so the surrounding query must bind it;
 * the check fails closed (selects nothing) when it is unbound. Without a set link only the ProjectAdminAll branch
 * can match, since a link exists exactly when `hasPermissions` does.
 */
object PermissionSetReadCheck {

  /**
   * [[apply]] preceded by the binding of `project` from `owner`'s `knora-base:attachedToProject`, for queries that
   * do not otherwise bind it. Empty, binding included, for SystemAdmin and SystemUser.
   */
  def withOwnerProject(obj: Variable, owner: Variable, project: Variable, user: User): Fragment =
    sparql"""|$owner ${Iri.unsafeFrom(KnoraBase.AttachedToProject)} $project .
             |${apply(obj, project, user)}""".unless(isUnchecked(user))

  /** SystemAdmin and SystemUser read everything, so no check is needed. */
  def isUnchecked(user: User): Boolean = user.isSystemAdmin || user.isSystemUser

  /** Empty for SystemAdmin and SystemUser, who read everything. */
  def apply(obj: Variable, project: Variable, user: User): Fragment =
    if (isUnchecked(user)) Fragment.empty
    else {
      val setsGraph  = Iri.unsafeFrom(PermissionSetTriples.graph.value)
      val hasSet     = Iri.unsafeFrom(KnoraBase.HasPermissionSet)
      val attachedTo = Iri.unsafeFrom(KnoraBase.AttachedToUser)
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
      val userIri = if (anonymous) None else iri(user.id)

      val grantsToHeldPrincipals =
        sparql"""|{
                 |  GRAPH $setsGraph { ?permissionSetReadCheckSet ?permissionSetReadCheckLevel ?permissionSetReadCheckPrincipal }
                 |  VALUES ($project ?permissionSetReadCheckPrincipal) {
                 |    ${rows.joinLines}
                 |  }
                 |}"""
      val grantsToCreator = userIri.whenSome(u => sparql"""|{
                 |  GRAPH $setsGraph { ?permissionSetReadCheckSet ?permissionSetReadCheckLevel $creator }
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
