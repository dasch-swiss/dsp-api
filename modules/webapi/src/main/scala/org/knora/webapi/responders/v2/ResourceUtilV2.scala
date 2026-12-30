/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import zio.*

import dsp.errors.BadRequestException
import dsp.errors.ForbiddenException
import dsp.errors.NotFoundException
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.IRI
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.messages.v2.responder.resourcemessages.ReadResourceV2
import org.knora.webapi.messages.v2.responder.valuemessages.ReadValueV2
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.resources.repo.GetListNodeQuery
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.triplestore.api.TriplestoreService

/**
 * Utility functions for working with Knora resources and their values.
 */
final case class ResourceUtilV2(
  triplestore: TriplestoreService,
  sipiService: SipiService,
  converter: DefinitionIriConverter,
) {

  /**
   * Checks that a user has the specified permission on a resource.
   *
   * @param resourceInfo     the resource to be updated.
   * @param permissionNeeded the necessary Permission.ObjectAccess,
   * @param requestingUser   the requesting user.
   */
  def checkResourcePermission(
    resourceInfo: ReadResourceV2,
    permissionNeeded: Permission.ObjectAccess,
    requestingUser: User,
  ): IO[ForbiddenException, Unit] = {
    val maybeUserPermission: Option[Permission.ObjectAccess] = PermissionUtilADM.getUserPermissionADM(
      entityCreator = resourceInfo.attachedToUser,
      entityProject = resourceInfo.projectADM.id.value,
      entityPermissionLiteral = resourceInfo.permissions,
      requestingUser = requestingUser,
    )

    val hasRequiredPermission: Boolean = maybeUserPermission.exists(_ >= permissionNeeded)

    ZIO
      .fail(
        ForbiddenException(
          s"User ${requestingUser.email} does not have ${permissionNeeded.token} on resource <${resourceInfo.resourceIri}>",
        ),
      )
      .when(!hasRequiredPermission)
      .unit
  }

  /**
   * Checks that a user has the specified permission on a value.
   *
   * @param resourceInfo     the resource containing the value.
   * @param valueInfo        the value to be updated.
   * @param permissionNeeded the necessary Permission.ObjectAccess,
   * @param requestingUser   the requesting user.
   */
  def checkValuePermission(
    resourceInfo: ReadResourceV2,
    valueInfo: ReadValueV2,
    permissionNeeded: Permission.ObjectAccess,
    requestingUser: User,
  ): IO[ForbiddenException, Unit] = {
    val maybeUserPermission: Option[Permission.ObjectAccess] = PermissionUtilADM.getUserPermissionADM(
      entityCreator = valueInfo.attachedToUser,
      entityProject = resourceInfo.projectADM.id.value,
      entityPermissionLiteral = valueInfo.permissions,
      requestingUser = requestingUser,
    )

    val hasRequiredPermission: Boolean = maybeUserPermission.exists(_ >= permissionNeeded)

    ZIO
      .fail(
        ForbiddenException(
          s"User ${requestingUser.email} does not have ${permissionNeeded.token} on value <${valueInfo.valueIri}>",
        ),
      )
      .when(!hasRequiredPermission)
      .unit
  }

  def checkListNode(nodeIri: IRI, properties: Iterable[PropertyDefinition]): Task[Unit] =
    for {
      listIri    <- ZIO.fromEither(ListIri.from(nodeIri)).mapError(e => BadRequestException(s"<$nodeIri>: $e"))
      statements <- triplestore.query(GetListNodeQuery.build(listIri)).map(_.statements.values.flatten.toMap)
      _          <- ZIO
             .fail(NotFoundException(s"<$nodeIri> does not exist or is not a ListNode."))
             .when(statements.isEmpty)
      _ <- ZIO
             .fail(BadRequestException(s"<$nodeIri> is a root node. Root nodes cannot be set as values."))
             .when(statements.contains(OntologyConstants.KnoraBase.IsRootNode))
      _ <- ZIO.foreachDiscard(properties)(property =>
             ZIO.foreachDiscard(property.listRootNode)(root =>
               ZIO
                 .fail(
                   BadRequestException(
                     s"<$nodeIri> does not belong to the list <$root>, which the property " +
                       s"<${converter.write(property.propertyIri, ApiV2Complex)}> names.",
                   ),
                 )
                 .unless(statements.get(OntologyConstants.KnoraBase.HasRootNode).contains(root)),
             ),
           )
    } yield ()
}

object ResourceUtilV2 {
  val layer = ZLayer.derive[ResourceUtilV2]
}
