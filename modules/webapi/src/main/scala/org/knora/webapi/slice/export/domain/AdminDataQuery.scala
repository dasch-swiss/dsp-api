/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.admin.AdminConstants.adminDataNamedGraph
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Construct

object AdminDataQuery {

  /**
   * Project members who are also system admins are included in the export. The
   * `isInSystemAdminGroup` flag is rewritten to false later by AdminModelScoping.clearSystemAdminFlag
   * so the exported package does not carry the source instance's system-admin membership.
   */
  def build(project: ProjectIri): Construct = buildWithReferencedUsers(project, Set.empty)

  /**
   * Adds a UNION branch for users referenced by attachedToUser in the project's data graph. With an
   * empty set of referenced users the branch is omitted and the query is identical to [[build]].
   */
  def buildWithReferencedUsers(project: ProjectIri, referencedUserIris: Set[UserIri]): Construct = {
    val adminGraph = Iri.unsafeFrom(adminDataNamedGraph.value)
    val user       = Variable("user")
    // Sorted so that the rendered VALUES rows are deterministic for a given set of users.
    val userIris = referencedUserIris.toList.sortBy(_.value)

    Construct(
      sparql"""|PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
               |
               |CONSTRUCT {
               |  $project ?projectPred ?projectObj .
               |  $user ?userPred ?userObj .
               |  ?group ?groupPred ?groupObj .
               |}
               |WHERE {
               |  GRAPH $adminGraph {
               |    {
               |      $project a knora-admin:knoraProject ;
               |        ?projectPred ?projectObj .
               |    } UNION {
               |      $user a knora-admin:User ;
               |        ?userPred ?userObj ;
               |        knora-admin:isInProject $project .
               |    }${Option
          .when(userIris.nonEmpty)(sparql"""| UNION {
                                            |      $user a knora-admin:User ;
                                            |        ?userPred ?userObj .
                                            |      ${Fragments.values(user, userIris)}
                                            |    }""")
          .whenSome(identity)} UNION {
               |      ?group a knora-admin:UserGroup ;
               |        ?groupPred ?groupObj ;
               |        knora-admin:belongsToProject $project .
               |    }
               |  }
               |}""".render,
    )
  }
}
