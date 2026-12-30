/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology

import zio.*

import scala.language.strictEquality

import dsp.errors.BadRequestException
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.responders.admin.PermissionsResponder
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.ontology.api.RequestIris

/**
 * Supplies the object-access permission string for an imported resource or value, matching the single-resource create
 * path. The import transformer needs two things that both reach the triplestore in production: the default DOAP for a
 * resource class or property, and the reformatting of a payload-supplied permission string. Both go through this one
 * narrow trait so [[OntologyTransformerSpec]] can substitute an in-memory double and stay triplestore-free. Injecting
 * the concrete [[PermissionUtilADM]] instead would pull `GroupService` and its triplestore graph into that spec.
 */
trait DoapResolver {

  /** The default object-access permission string for a resource of the given class. */
  def resourceDoap(project: KnoraProject, user: User, resourceClassIri: String): Task[String]

  /** The default object-access permission string for a value of the given property on the given resource class. */
  def valueDoap(project: KnoraProject, user: User, resourceClassIri: String, propertyIri: String): Task[String]

  /** Reformats a payload-supplied permission literal byte-identically to the create path. */
  def validate(permissionLiteral: String): Task[String]
}

final class DoapResolverLive(
  permissionsResponder: PermissionsResponder,
  permissionUtil: PermissionUtilADM,
  iris: RequestIris,
) extends DoapResolver {

  override def resourceDoap(project: KnoraProject, user: User, resourceClassIri: String): Task[String] =
    for {
      classIri <- readClass(resourceClassIri)
      doap     <- permissionsResponder.newResourceDefaultObjectAccessPermissions(project.id, classIri, user)
    } yield doap.permissionLiteral

  override def valueDoap(
    project: KnoraProject,
    user: User,
    resourceClassIri: String,
    propertyIri: String,
  ): Task[String] =
    for {
      classIri <- readClass(resourceClassIri)
      property <- ZIO
                    .fromEither(iris.propertyWithSchema(propertyIri))
                    .mapBoth(_ => BadRequestException(s"Invalid property IRI: $propertyIri"), (iri, _) => iri)
      doap <- permissionsResponder.newValueDefaultObjectAccessPermissions(project.id, classIri, property, user)
    } yield doap.permissionLiteral

  private def readClass(iri: String): Task[ClassIri] =
    ZIO
      .fromEither(iris.classWithSchema(iri))
      .mapBoth(_ => BadRequestException(s"Invalid resource class IRI: $iri"), (classIri, _) => classIri)

  override def validate(permissionLiteral: String): Task[String] =
    permissionUtil.validatePermissions(permissionLiteral)
}

object DoapResolverLive {
  val layer: URLayer[PermissionsResponder & PermissionUtilADM & RequestIris, DoapResolver] =
    ZLayer.derive[DoapResolverLive]
}
