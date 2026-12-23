/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.v2.responder.valuemessages

import org.apache.jena.rdf.model.Resource
import zio.IO
import zio.ZIO
import zio.json.DeriveJsonDecoder
import zio.json.JsonDecoder
import zio.json.jsonField

import java.net.URI
import java.time.Instant
import java.util.UUID
import scala.language.implicitConversions
import scala.util.Try

import dsp.errors.AssertionException
import dsp.errors.BadRequestException
import dsp.errors.NotFoundException
import dsp.valueobjects.Iri
import dsp.valueobjects.UuidUtil
import org.knora.webapi.*
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.Geolocation
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex.*
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.util.*
import org.knora.webapi.messages.util.rdf.*
import org.knora.webapi.messages.util.standoff.StandoffStringUtil
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.util.standoff.XMLUtil
import org.knora.webapi.messages.v2.responder.*
import org.knora.webapi.messages.v2.responder.resourcemessages.ReadResourceV2
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.ValueContentV2.FileInfo
import org.knora.webapi.slice.admin.domain.model.Authorship
import org.knora.webapi.slice.admin.domain.model.CopyrightHolder
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.LegalInfo
import org.knora.webapi.slice.admin.domain.model.LicenseIri
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.jena.JenaConversions.given
import org.knora.webapi.slice.common.jena.ResourceOps.*
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.resources.IiifImageRequestUrl
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.util.WithAsIs

private def objectCommentOption(r: Resource): Either[String, Option[String]] = r.objectStringOption(ValueHasComment)

/**
 * Represents a successful response to a create value Request.
 *
 * @param valueIri          the IRI of the value that was created.
 * @param valueType         the type of the value that was created.
 * @param valueUUID         the value's UUID.
 * @param valueCreationDate the value's creationDate
 * @param projectADM        the project in which the value was created.
 */
case class CreateValueResponseV2(
  valueIri: ValueIri,
  valueType: SmartIri,
  valueUUID: UUID,
  valueCreationDate: Instant,
  projectADM: Project,
) extends KnoraJsonLDResponseV2
    with UpdateResultInProject {
  override def toJsonLDDocument(
    targetSchema: ApiV2Schema,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDDocument = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance

    if (targetSchema != ApiV2Complex) {
      throw AssertionException(s"CreateValueResponseV2 can only be returned in the complex schema")
    }

    JsonLDDocument(
      body = JsonLDObject(
        Map(
          JsonLDKeywords.ID   -> JsonLDString(valueIri.value),
          JsonLDKeywords.TYPE -> JsonLDString(valueType.toOntologySchema(ApiV2Complex).toString),
          ValueHasUUID        -> JsonLDString(UuidUtil.base64Encode(valueUUID)),
          ValueCreationDate   -> JsonLDUtil.datatypeValueToJsonLDObject(
            value = valueCreationDate.toString,
            datatype = OntologyConstants.Xsd.DateTimeStamp.toSmartIri,
          ),
        ),
      ),
      context = JsonLDUtil.makeContext(
        fixedPrefixes = Map(
          OntologyConstants.KnoraApi.KnoraApiOntologyLabel -> KnoraApiV2PrefixExpansion,
        ),
      ),
    )
  }
}

/**
 * Represents a successful response to an update value request.
 *
 * @param valueIri   the IRI of the value version that was created.
 * @param valueType  the type of the value that was updated.
 * @param valueUUID  the value's UUID.
 * @param projectADM the project in which the value was updated.
 */
case class UpdateValueResponseV2(valueIri: ValueIri, valueType: SmartIri, valueUUID: UUID, projectADM: Project)
    extends KnoraJsonLDResponseV2
    with UpdateResultInProject {
  override def toJsonLDDocument(
    targetSchema: ApiV2Schema,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDDocument = {
    if (targetSchema != ApiV2Complex) {
      throw AssertionException(s"UpdateValueResponseV2 can only be returned in the complex schema")
    }

    JsonLDDocument(
      body = JsonLDObject(
        Map(
          JsonLDKeywords.ID   -> JsonLDString(valueIri.value),
          JsonLDKeywords.TYPE -> JsonLDString(valueType.toOntologySchema(ApiV2Complex).toString),
          ValueHasUUID        -> JsonLDString(UuidUtil.base64Encode(valueUUID)),
        ),
      ),
      context = JsonLDUtil.makeContext(
        fixedPrefixes = Map(
          OntologyConstants.KnoraApi.KnoraApiOntologyLabel -> KnoraApiV2PrefixExpansion,
        ),
      ),
    )
  }
}

/**
 * Requests that a value is marked as deleted. A successful response will be a [[SuccessResponseV2]].
 *
 * @param resourceIri          the IRI of the containing resource.
 * @param resourceClassIri     the IRI of the resource class.
 * @param propertyIri          the IRI of the property pointing to the value to be marked as deleted.
 * @param valueIri             the IRI of the value to be marked as deleted.
 * @param valueTypeIri         the IRI of the value class.
 * @param deleteComment        an optional comment explaining why the value is being marked as deleted.
 * @param deleteDate           an optional timestamp indicating when the value was deleted. If not supplied,
 *                             the current time will be used.
 */
case class DeleteValueV2(
  resourceIri: ResourceIri,
  resourceClassIri: ResourceClassIri,
  propertyIri: PropertyIri,
  valueIri: ValueIri,
  valueTypeIri: SmartIri,
  deleteComment: Option[String] = None,
  deleteDate: Option[Instant] = None,
  apiRequestId: UUID,
) extends ValueRemoval

trait ValueRemoval {
  def resourceIri: ResourceIri
  def resourceClassIri: ResourceClassIri
  def propertyIri: PropertyIri
  def valueIri: ValueIri
  def valueTypeIri: SmartIri
  final def shortcode: Shortcode = resourceIri.shortcode
}

case class EraseValueV2(
  resourceIri: ResourceIri,
  resourceClassIri: ResourceClassIri,
  propertyIri: PropertyIri,
  valueIri: ValueIri,
  valueTypeIri: SmartIri,
  apiRequestId: UUID,
) extends ValueRemoval

case class EraseValueHistoryV2(
  resourceIri: ResourceIri,
  resourceClassIri: ResourceClassIri,
  propertyIri: PropertyIri,
  valueIri: ValueIri,
  valueTypeIri: SmartIri,
  apiRequestId: UUID,
) extends ValueRemoval {
  def toEraseValueV2 = EraseValueV2(resourceIri, resourceClassIri, propertyIri, valueIri, valueTypeIri, apiRequestId)
}

case class GenerateSparqlForValueInNewResourceV2(
  valueContent: ValueContentV2,
  customValueIri: Option[SmartIri],
  customValueUUID: Option[UUID],
  customValueCreationDate: Option[Instant],
  permissions: String,
  orderHint: Option[Int] = None,
)

/**
 * Provides information about the deletion of a resource or value.
 *
 * @param deleteDate         the date when the resource or value was deleted.
 * @param maybeDeleteComment the reason why the resource or value was deleted.
 */
case class DeletionInfo(deleteDate: Instant, maybeDeleteComment: Option[String]) {
  def toJsonLDFields(targetSchema: ApiV2Schema): Map[IRI, JsonLDValue] = {
    if (targetSchema != ApiV2Complex) {
      throw AssertionException("DeletionInfo is available in JSON-LD only in the complex schema")
    }

    val maybeDeleteCommentStatement = maybeDeleteComment.map { deleteComment =>
      DeleteComment -> JsonLDString(deleteComment)
    }

    Map(
      IsDeleted  -> JsonLDBoolean(true),
      DeleteDate -> JsonLDObject(
        Map(
          JsonLDKeywords.TYPE  -> JsonLDString(OntologyConstants.Xsd.DateTimeStamp),
          JsonLDKeywords.VALUE -> JsonLDString(deleteDate.toString),
        ),
      ),
    ) ++ maybeDeleteCommentStatement
  }
}

/**
 * Represents a Knora value as read from the triplestore.
 */
sealed trait ReadValueV2 {

  /**
   * The IRI of the value.
   */
  def valueIri: ValueIri

  /**
   * The user that created the value.
   */
  def attachedToUser: IRI

  /**
   * The value's permissions.
   */
  def permissions: String

  /**
   * The permission that the requesting user has on the value.
   */
  def userPermission: Permission.ObjectAccess

  /**
   * The date when the value was created.
   */
  def valueCreationDate: Instant

  /**
   * The UUID shared by all the versions of this value.
   */
  def valueHasUUID: UUID

  /**
   * The content of the value.
   */
  def valueContent: ValueContentV2

  /**
   * The IRI of the previous version of this value. Not returned in API responses, but needed
   * here for testing.
   */
  def previousValueIri: Option[ValueIri]

  /**
   * If the value has been marked as deleted, information about its deletion.
   */
  def deletionInfo: Option[DeletionInfo]

  /**
   * Converts this value to the specified ontology schema.
   *
   * @param targetSchema the schema that the value should be converted to.
   */
  def toOntologySchema(targetSchema: ApiV2Schema): ReadValueV2

  /**
   * Converts this value to JSON-LD.
   *
   * @param targetSchema the target schema.
   * @return a JSON-LD representation of this value.
   */
  def toJsonLD(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance

    val valueContentAsJsonLD = valueContent.toJsonLDValue(
      targetSchema = targetSchema,
      projectADM = projectADM,
      appConfig = appConfig,
      schemaOptions = schemaOptions,
    )

    // In the complex schema, add the value's IRI and type to the JSON-LD object that represents it.
    targetSchema match {
      case ApiV2Complex =>
        // In the complex schema, the value must be represented as a JSON-LD object.
        valueContentAsJsonLD match {
          case jsonLDObject: JsonLDObject =>
            // Add the value's metadata.

            val requiredMetadata = Map(
              JsonLDKeywords.ID   -> JsonLDString(valueIri.value),
              JsonLDKeywords.TYPE -> JsonLDString(valueContent.valueType.toString),
              AttachedToUser      -> JsonLDUtil.iriToJsonLDObject(attachedToUser),
              HasPermissions      -> JsonLDString(permissions),
              UserHasPermission   -> JsonLDString(userPermission.toString),
              ValueCreationDate   -> JsonLDUtil.datatypeValueToJsonLDObject(
                value = valueCreationDate.toString,
                datatype = OntologyConstants.Xsd.DateTimeStamp.toSmartIri,
              ),
              ValueHasUUID -> JsonLDString(UuidUtil.base64Encode(valueHasUUID)),
              ArkUrl       -> JsonLDUtil.datatypeValueToJsonLDObject(
                value = stringFormatter.valueIriToArkUrl(valueIri, valueUUID = valueHasUUID),
                datatype = OntologyConstants.Xsd.Uri.toSmartIri,
              ),
              VersionArkUrl -> JsonLDUtil.datatypeValueToJsonLDObject(
                value = stringFormatter
                  .valueIriToArkUrl(valueIri, valueUUID = valueHasUUID, maybeTimestamp = Some(valueCreationDate)),
                datatype = OntologyConstants.Xsd.Uri.toSmartIri,
              ),
            )

            val valueHasCommentAsJsonLD: Option[(IRI, JsonLDValue)] = valueContent.comment.map { definedComment =>
              ValueHasComment -> JsonLDString(definedComment)
            }

            val deletionInfoAsJsonLD: Map[IRI, JsonLDValue] = deletionInfo match {
              case Some(definedDeletionInfo) => definedDeletionInfo.toJsonLDFields(ApiV2Complex)
              case None                      => Map.empty[IRI, JsonLDValue]
            }

            JsonLDObject(jsonLDObject.value ++ requiredMetadata ++ valueHasCommentAsJsonLD ++ deletionInfoAsJsonLD)

          case other =>
            throw AssertionException(
              s"Expected value $valueIri to be a represented as a JSON-LD object in the complex schema, but found $other",
            )
        }

      case ApiV2Simple => valueContentAsJsonLD
    }
  }

  /**
   * Return a `knora-base:DeletedValue` representation of the present value.
   *
   * @return A ReadValueV2 object identical to the current one (including the IRI),
   *         but with valueContent of type [[DeletedValueContentV2]].
   */
  def asDeletedValue(): ReadValueV2 =
    ReadOtherValueV2(
      valueIri = this.valueIri,
      attachedToUser = this.attachedToUser,
      permissions = this.permissions,
      userPermission = this.userPermission,
      valueCreationDate = this.valueCreationDate,
      valueHasUUID = this.valueHasUUID,
      valueContent = DeletedValueContentV2(InternalSchema),
      previousValueIri = this.previousValueIri,
      deletionInfo = this.deletionInfo,
    )

}

/**
 * A text value, or a page of standoff markup attached to a text value, as read from the triplestore.
 *
 * @param valueIri                      the IRI of the value.
 * @param attachedToUser                the user that created the value.
 * @param permissions                   the permissions that the value grants to user groups.
 * @param userPermission                the permission that the requesting user has on the value.
 * @param valueHasUUID                  the UUID shared by all the versions of this value.
 * @param valueContent                  the content of the value.
 * @param valueHasMaxStandoffStartIndex if this text value has standoff markup, the highest
 *                                      `knora-base:standoffTagHasEndIndex`
 *                                      used in its standoff tags.
 * @param previousValueIri              the IRI of the previous version of this value. Not returned in API responses, but needed
 *                                      here for testing.
 * @param deletionInfo                  if this value has been marked as deleted, provides the date when it was
 *                                      deleted and the reason why it was deleted.
 */
case class ReadTextValueV2(
  valueIri: ValueIri,
  attachedToUser: IRI,
  permissions: String,
  userPermission: Permission.ObjectAccess,
  valueCreationDate: Instant,
  valueHasUUID: UUID,
  valueContent: TextValueContentV2,
  valueHasMaxStandoffStartIndex: Option[Int],
  previousValueIri: Option[ValueIri],
  deletionInfo: Option[DeletionInfo],
) extends ReadValueV2
    with KnoraReadV2[ReadTextValueV2] {

  /**
   * Converts this value to the specified ontology schema.
   *
   * @param targetSchema the target schema.
   */
  override def toOntologySchema(targetSchema: ApiV2Schema): ReadTextValueV2 =
    copy(valueContent = valueContent.toOntologySchema(targetSchema))
}

/**
 * A link value as read from the triplestore.
 *
 * @param valueIri         the IRI of the value.
 * @param attachedToUser   the user that created the value.
 * @param permissions      the permissions that the value grants to user groups.
 * @param userPermission   the permission that the requesting user has on the value.
 * @param valueHasUUID     the UUID shared by all the versions of this value.
 * @param valueContent     the content of the value.
 * @param valueHasRefCount if this is a link value, its reference count. Not returned in API responses, but needed
 *                         here for testing.
 * @param previousValueIri the IRI of the previous version of this value. Not returned in API responses, but needed
 *                         here for testing.
 * @param deletionInfo     if this value has been marked as deleted, provides the date when it was
 *                         deleted and the reason why it was deleted.
 */
case class ReadLinkValueV2(
  valueIri: ValueIri,
  attachedToUser: IRI,
  permissions: String,
  userPermission: Permission.ObjectAccess,
  valueCreationDate: Instant,
  valueHasUUID: UUID,
  valueContent: LinkValueContentV2,
  valueHasRefCount: Int,
  previousValueIri: Option[ValueIri] = None,
  deletionInfo: Option[DeletionInfo],
) extends ReadValueV2
    with KnoraReadV2[ReadLinkValueV2] {

  /**
   * Converts this value to the specified ontology schema.
   *
   * @param targetSchema the target schema.
   */
  override def toOntologySchema(targetSchema: ApiV2Schema): ReadLinkValueV2 =
    copy(valueContent = valueContent.toOntologySchema(targetSchema))
}

/**
 * A non-text, non-link value as read from the triplestore.
 *
 * @param valueIri         the IRI of the value.
 * @param attachedToUser   the user that created the value.
 * @param permissions      the permissions that the value grants to user groups.
 * @param userPermission   the permission that the requesting user has on the value.
 * @param valueHasUUID     the UUID shared by all the versions of this value.
 * @param valueContent     the content of the value.
 * @param previousValueIri the IRI of the previous version of this value. Not returned in API responses, but needed
 *                         here for testing.
 * @param deletionInfo     if this value has been marked as deleted, provides the date when it was
 *                         deleted and the reason why it was deleted.
 */
case class ReadOtherValueV2(
  valueIri: ValueIri,
  attachedToUser: IRI,
  permissions: String,
  userPermission: Permission.ObjectAccess,
  valueCreationDate: Instant,
  valueHasUUID: UUID,
  valueContent: ValueContentV2,
  previousValueIri: Option[ValueIri],
  deletionInfo: Option[DeletionInfo],
) extends ReadValueV2
    with KnoraReadV2[ReadOtherValueV2] {

  /**
   * Converts this value to the specified ontology schema.
   *
   * @param targetSchema the target schema.
   */
  override def toOntologySchema(targetSchema: ApiV2Schema): ReadOtherValueV2 =
    copy(valueContent = valueContent.toOntologySchema(targetSchema))
}

/**
 * Represents a Knora value to be created in an existing resource.
 *
 * @param resourceIri       the resource the new value should be attached to.
 * @param resourceClassIri  the resource class that the client believes the resource belongs to.
 * @param propertyIri       the property of the new value. If the client wants to create a link, this must be a link value property.
 * @param valueContent      the content of the new value. If the client wants to create a link, this must be a [[LinkValueContentV2]].
 * @param valueIri          the optional custom IRI supplied for the value.
 * @param valueUUID         the optional custom UUID supplied for the value.
 * @param valueCreationDate the optional custom creation date supplied for the value. If not supplied,
 *                          the current time will be used.
 * @param permissions       the permissions to be given to the new value. If not provided, these will be taken from defaults.
 */
case class CreateValueV2(
  resourceIri: ResourceIri,
  resourceClassIri: SmartIri,
  propertyIri: SmartIri,
  valueContent: ValueContentV2,
  valueIri: Option[SmartIri] = None,
  valueUUID: Option[UUID] = None,
  valueCreationDate: Option[Instant] = None,
  permissions: Option[String] = None,
  valueHasOrder: Option[Int] = None,
)

/** A trait for classes representing information to be updated in a value. */
sealed trait UpdateValueV2 {

  /**
   * The IRI of the resource containing the value.
   */
  val resourceIri: ResourceIri

  /**
   * The external IRI of the resource class.
   */
  val resourceClassIri: SmartIri

  /**
   * The external IRI of the property pointing to the value.
   */
  val propertyIri: SmartIri

  /**
   * The value IRI.
   */
  val valueIri: ValueIri

  /**
   * A custom value creation date.
   */
  val valueCreationDate: Option[Instant]

  def valueType: SmartIri
}

/**
 * A new version of a value of a Knora property to be created.
 *
 * @param resourceIri        the resource that the current value version is attached to.
 * @param resourceClassIri   the resource class that the client believes the resource belongs to.
 * @param propertyIri        the property that the client believes points to the value. If the value is a link value,
 *                           this must be a link value property.
 * @param valueIri           the IRI of the value to be updated.
 * @param valueContent       the content of the new version of the value.
 * @param permissions        the permissions to be attached to the new value version.
 * @param valueCreationDate  an optional custom creation date to be attached to the new value version. If not provided,
 *                           the current time will be used.
 * @param newValueVersionIri an optional IRI to be used for the new value version. If not provided, a random IRI
 *                           will be generated.
 */
case class UpdateValueContentV2(
  resourceIri: ResourceIri,
  resourceClassIri: SmartIri,
  propertyIri: SmartIri,
  valueIri: ValueIri,
  valueContent: ValueContentV2,
  permissions: Option[String] = None,
  valueCreationDate: Option[Instant] = None,
  newValueVersionIri: Option[SmartIri] = None,
) extends UpdateValueV2 {
  override def valueType: SmartIri = valueContent.valueType
}

/**
 * New permissions for a value.
 *
 * @param resourceIri        the resource that the current value version is attached to.
 * @param resourceClassIri   the resource class that the client believes the resource belongs to.
 * @param propertyIri        the property that the client believes points to the value. If the value is a link value,
 *                           this must be a link value property.
 * @param valueIri           the IRI of the value to be updated.
 * @param valueType          the IRI of the value type.
 * @param permissions        the permissions to be attached to the new value version.
 * @param valueCreationDate  an optional custom creation date to be attached to the new value version. If not provided,
 *                           the current time will be used.
 * @param newValueVersionIri an optional IRI to be used for the new value version. If not provided, a random IRI
 *                           will be generated.
 */
case class UpdateValuePermissionsV2(
  resourceIri: ResourceIri,
  resourceClassIri: SmartIri,
  propertyIri: SmartIri,
  valueIri: ValueIri,
  valueType: SmartIri,
  permissions: String,
  valueCreationDate: Option[Instant] = None,
  newValueVersionIri: Option[SmartIri] = None,
) extends UpdateValueV2

/**
 * The IRI and content of a new value or value version whose existence in the triplestore needs to be verified.
 *
 * @param newValueIri  the IRI that was assigned to the new value.
 * @param newValueUUID the UUID attached to the new value.
 * @param valueContent the content of the new value (unescaped, as it would be read from the triplestore).
 * @param permissions  the permissions of the new value.
 * @param creationDate the new value's creation date.
 */
case class UnverifiedValueV2(
  newValueIri: ValueIri,
  newValueUUID: UUID,
  valueContent: ValueContentV2,
  permissions: String,
  creationDate: Instant,
)

/**
 * The content of the value of a Knora property.
 */
sealed trait ValueContentV2 extends KnoraContentV2[ValueContentV2] with WithAsIs[ValueContentV2] {
  protected implicit def stringFormatter: StringFormatter = StringFormatter.getGeneralInstance

  /**
   * The IRI of the value type.
   */
  def valueType: SmartIri

  /**
   * The string representation of this `ValueContentV2`.
   */
  def valueHasString: String

  /**
   * a comment on this [[ValueContentV2]], if any.
   */
  def comment: Option[String]

  /**
   * Converts this value to the specified ontology schema.
   *
   * @param targetSchema the target schema.
   */
  def toOntologySchema(targetSchema: OntologySchema): ValueContentV2

  /**
   * A representation of the `ValueContentV2` as a [[JsonLDValue]].
   *
   * @param targetSchema the API schema to be used.
   * @return a [[JsonLDValue]] that can be used to generate JSON-LD representing this value.
   */
  def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue

  /**
   * Undoes the SPARQL-escaping of strings in this [[ValueContentV2]].
   *
   * @return the same [[ValueContentV2]] with its strings unescaped.
   */
  def unescape: ValueContentV2
}

/**
 * Generates instances of value content classes (subclasses of [[ValueContentV2]]) from JSON-LD input.
 */
object ValueContentV2 {

  final case class FileInfo(filename: IRI, metadata: FileMetadataSipiResponse)

  /**
   * Given the jsonLd contains a FileValueHasFilename, it will try to fetch the FileInfo from Sipi or Dsp-Ingest.
   *
   * @param shortcode The shortcode of the project
   * @param jsonLd the jsonLd object
   * @return Some FileInfo if FileValueHasFilename found and the remote service returned the metadata.
   *         None if FileValueHasFilename is not found in the jsonLd object.
   *         Fails if the file is not found in the remote service or something goes wrong.
   */
  def getFileInfo(
    shortcode: Shortcode,
    jsonLd: JsonLDObject,
  ): ZIO[SipiService, Throwable, Option[FileInfo]] =
    fileInfoFromExternal(jsonLd.getString(FileValueHasFilename).toOption.flatten, shortcode)

  def fileInfoFromExternal(
    filenameMaybe: Option[String],
    shortcode: Shortcode,
  ): ZIO[SipiService, Throwable, Option[FileInfo]] =
    ZIO.foreach(filenameMaybe) { filename =>
      if (filename == PlaceholderIri.instance.value) ZIO.succeed(placeholderFileInfo)
      else
        for {
          sipiService <- ZIO.service[SipiService]
          assetId     <- ZIO
                       .fromEither(AssetId.fromFilename(filename))
                       .mapError(msg => BadRequestException(s"Invalid value for 'fileValueHasFilename': $msg"))
          meta <- sipiService.getFileMetadataFromDspIngest(shortcode, assetId).mapError {
                    case NotFoundException(_) =>
                      NotFoundException(
                        s"Asset '$filename' not found in dsp-ingest, make sure the old Sipi upload mechanism is not being used.",
                      )
                    case e => e
                  }
        } yield FileInfo(filename, meta)
    }

  /**
   * Synthetic [[FileInfo]] used when the client supplies the placeholder sentinel
   * `urn:dasch:placeholder` as the file reference. Skips the round-trip to DSP-ingest/Sipi
   * since no real asset exists yet. The MIME type is set to the same sentinel so
   * that downstream code can recognise it without consulting the filename.
   */
  private val placeholderFileInfo: FileInfo =
    FileInfo(
      PlaceholderIri.instance.value,
      FileMetadataSipiResponse(
        originalFilename = None,
        originalMimeType = None,
        internalMimeType = PlaceholderIri.instance.value,
        width = None,
        height = None,
        numpages = None,
        duration = None,
        fps = None,
      ),
    )
}

/**
 * Represents a Knora date value.
 *
 * @param valueHasStartJDN       the start of the date as JDN.
 * @param valueHasEndJDN         the end of the date as JDN.
 * @param valueHasStartPrecision the precision of the start date.
 * @param valueHasEndPrecision   the precision of the end date.
 * @param valueHasCalendar       the calendar of the date.
 * @param comment                a comment on this [[DateValueContentV2]], if any.
 */
case class DateValueContentV2(
  ontologySchema: OntologySchema,
  valueHasStartJDN: Int,
  valueHasEndJDN: Int,
  valueHasStartPrecision: DatePrecisionV2,
  valueHasEndPrecision: DatePrecisionV2,
  valueHasCalendar: CalendarNameV2,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.DateValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  private lazy val asCalendarDateRange: CalendarDateRangeV2 = {
    val startCalendarDate = CalendarDateV2.fromJulianDayNumber(
      julianDay = valueHasStartJDN,
      precision = valueHasStartPrecision,
      calendarName = valueHasCalendar,
    )

    val endCalendarDate = CalendarDateV2.fromJulianDayNumber(
      julianDay = valueHasEndJDN,
      precision = valueHasEndPrecision,
      calendarName = valueHasCalendar,
    )

    CalendarDateRangeV2(
      startCalendarDate = startCalendarDate,
      endCalendarDate = endCalendarDate,
    )
  }

  // We compute valueHasString instead of taking it from the triplestore, because the
  // string literal in the triplestore isn't in API v2 format.
  override lazy val valueHasString: String = asCalendarDateRange.toString

  override def toOntologySchema(targetSchema: OntologySchema): DateValueContentV2 = copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasString,
          datatype = OntologyConstants.KnoraApiV2Simple.Date.toSmartIri,
        )

      case ApiV2Complex =>
        val startCalendarDate: CalendarDateV2 = asCalendarDateRange.startCalendarDate
        val endCalendarDate: CalendarDateV2   = asCalendarDateRange.endCalendarDate

        val startDateAssertions =
          Map(DateValueHasStartYear -> JsonLDInt(startCalendarDate.year)) ++
            startCalendarDate.maybeMonth.map(month => DateValueHasStartMonth -> JsonLDInt(month)) ++
            startCalendarDate.maybeDay.map(day => DateValueHasStartDay -> JsonLDInt(day)) ++
            startCalendarDate.maybeEra.map(era => DateValueHasStartEra -> JsonLDString(era.toString))

        val endDateAssertions =
          Map(DateValueHasEndYear -> JsonLDInt(endCalendarDate.year)) ++
            endCalendarDate.maybeMonth.map(month => DateValueHasEndMonth -> JsonLDInt(month)) ++
            endCalendarDate.maybeDay.map(day => DateValueHasEndDay -> JsonLDInt(day)) ++
            endCalendarDate.maybeEra.map(era => DateValueHasEndEra -> JsonLDString(era.toString))

        JsonLDObject(
          Map(
            ValueAsString        -> JsonLDString(valueHasString),
            DateValueHasCalendar -> JsonLDString(valueHasCalendar.toString),
          ) ++ startDateAssertions ++ endDateAssertions,
        )
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[DateValueContentV2]] objects based on JSON-LD input.
 */
object DateValueContentV2 {

  /**
   * Parses a string representing a date range in API v2 simple format.
   *
   * @param dateStr the string to be parsed.
   * @return a [[DateValueContentV2]] representing the date range.
   */
  def parse(dateStr: String): DateValueContentV2 = {
    val dateRange: CalendarDateRangeV2 = CalendarDateRangeV2.parse(dateStr)
    val (startJDN: Int, endJDN: Int)   = dateRange.toJulianDayRange

    DateValueContentV2(
      ontologySchema = ApiV2Simple,
      valueHasStartJDN = startJDN,
      valueHasEndJDN = endJDN,
      valueHasStartPrecision = dateRange.startCalendarDate.precision,
      valueHasEndPrecision = dateRange.endCalendarDate.precision,
      valueHasCalendar = dateRange.startCalendarDate.calendarName,
    )
  }

  def from(r: Resource): Either[String, DateValueContentV2] =
    for {
      startYear  <- r.objectInt(DateValueHasStartYear)
      startMonth <- r.objectIntOption(DateValueHasStartMonth)
      startDay   <- r.objectIntOption(DateValueHasStartDay)
      startEra   <- r.objectStringOption(DateValueHasStartEra, DateEraV2.fromString)

      endYear  <- r.objectInt(DateValueHasEndYear)
      endMonth <- r.objectIntOption(DateValueHasEndMonth)
      endDay   <- r.objectIntOption(DateValueHasEndDay)
      endEra   <- r.objectStringOption(DateValueHasEndEra, DateEraV2.fromString)

      calendarName <- r.objectString(DateValueHasCalendar, CalendarNameV2.fromString)

      dateRange <- CalendarDateRangeV2.fromComponents(
                     calendarName,
                     startYear,
                     startMonth,
                     startDay,
                     startEra,
                     endYear,
                     endMonth,
                     endDay,
                     endEra,
                   )
      startEnd          <- Try(dateRange.toJulianDayRange).toEither.left.map(_.getMessage)
      (startJdn, endJdn) = startEnd

      comment <- objectCommentOption(r)
    } yield DateValueContentV2(
      ApiV2Complex,
      startJdn,
      endJdn,
      dateRange.startCalendarDate.precision,
      dateRange.endCalendarDate.precision,
      calendarName,
      comment,
    )
}

/**
 * Represents a [[StandoffTagV2]] for a standoff tag of a certain type (standoff tag class) that is about to be created in the triplestore.
 *
 * @param standoffNode           the standoff node to be created.
 * @param standoffTagInstanceIri the standoff node's IRI.
 * @param startParentIri         the IRI of the parent of the start tag.
 * @param endParentIri           the IRI of the parent of the end tag, if any.
 */
case class CreateStandoffTagV2InTriplestore(
  standoffNode: StandoffTagV2,
  standoffTagInstanceIri: IRI,
  startParentIri: Option[IRI] = None,
  endParentIri: Option[IRI] = None,
)

enum TextValueType {
  case UnformattedText
  case FormattedText
  case CustomFormattedText(mappingIri: InternalIri)
  case UndefinedTextType
}

object TextValueType {

  /**
   * The internal `knora-base:hasTextValueType` IRI a write path emits for a text value. The three write paths share
   * this one mapping: the v2 add-value path (InsertValueQueryBuilder), the v2 resource-create path (ResourcesRepoLive)
   * and the v3 bulk-import path (OntologyTransformer). So an imported text value and a create-path text value hold the
   * same marker, and a divergence fails a build, not a review. The read path (this file's JSON-LD response) stays
   * separate: it emits external `knora-api` IRIs and keeps `UndefinedTextType`, which no write path can produce. See
   * docs/development/text-value-type-parity.md.
   */
  def hasTextValueTypeIri(textValueType: TextValueType): String =
    textValueType match {
      case UnformattedText        => OntologyConstants.KnoraBase.UnformattedText
      case FormattedText          => OntologyConstants.KnoraBase.FormattedText
      case CustomFormattedText(_) => OntologyConstants.KnoraBase.CustomFormattedText
      case UndefinedTextType      =>
        throw new IllegalArgumentException(s"Cannot persist knora-base:hasTextValueType for $textValueType")
    }
}

/**
 * Represents a Knora text value, or a page of standoff markup that will be included in a text value.
 *
 * @param maybeValueHasString the string representation of this text value, if available.
 * @param standoff            the standoff markup attached to the text value, if any.
 * @param mappingIri          the IRI of the [[MappingXMLtoStandoff]] used by default with the text value, if any.
 * @param mapping             the [[MappingXMLtoStandoff]] used by default with the text value, if any.
 * @param comment             a comment on this [[TextValueContentV2]], if any.
 * @param storedXml           the XML stored with the text value, if any. Set only by `ConstructResponseUtilV2` in serve
 *                            mode (`StandoffSelection.OnlyWithoutStoredXml`) when the value has `knora-base:valueHasXml`.
 *                            A served value has this field set and an empty `standoff`; it must not reach a write path.
 *                            Internal reads, including the history comparison of value versions, never set it.
 *                            It takes precedence over XML rebuilt from `standoff`.
 */
case class TextValueContentV2(
  ontologySchema: OntologySchema,
  maybeValueHasString: Option[String],
  textValueType: TextValueType,
  valueHasLanguage: Option[String] = None,
  standoff: Seq[StandoffTagV2] = Vector.empty,
  mappingIri: Option[StandoffMappingIri] = None,
  mapping: Option[MappingXMLtoStandoff] = None,
  xslt: Option[String] = None,
  comment: Option[String] = None,
  storedXml: Option[String] = None,
) extends ValueContentV2 { self =>

  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.TextValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  /**
   * True for a value served from its stored XML: `storedXml` is set and `standoff` is empty (see the class Scaladoc).
   */
  def isServedFromStore: Boolean = storedXml.isDefined && standoff.isEmpty

  /**
   * Returns the IRIs of any resources that are target of standoff link tags in this text value.
   * Fails for a value served from the store, like [[standoffLinkTagIriAttributes]].
   */
  def standoffLinkTagTargetResourceIris: Either[AssertionException, Set[IRI]] =
    standoffLinkTagIriAttributes.map(_.map(_.value))

  /**
   * Returns the IRI attributes representing the target IRIs of any standoff links in this text value.
   * Fails for a value served from the store, whose standoff was not loaded. The failure is typed, not a defect, so
   * that each caller must handle the served state instead of computing empty link targets.
   */
  def standoffLinkTagIriAttributes: Either[AssertionException, Set[StandoffTagIriAttributeV2]] =
    if (isServedFromStore) {
      val mapping = mappingIri.map(m => s"with mapping <${m.value}>").getOrElse("without a mapping")
      Left(
        AssertionException(
          s"Text value $mapping was read with the serve-stored-XML option, which only StoredXmlServing adds to a client read, so its standoff was not loaded and its standoff links cannot be computed; read it without that option to write it",
        ),
      )
    } else {
      Right(
        standoff.foldLeft(Set.empty[StandoffTagIriAttributeV2]) { case (acc, standoffTag: StandoffTagV2) =>
          if (standoffTag.dataType.contains(StandoffDataTypeClasses.StandoffLinkTag)) {
            val iriAttributes: Set[StandoffTagIriAttributeV2] = standoffTag.attributes.collect {
              case iriAttribute: StandoffTagIriAttributeV2 => iriAttribute
            }.toSet

            acc ++ iriAttributes
          } else {
            acc
          }
        },
      )
    }

  override def valueHasString: String =
    maybeValueHasString.getOrElse(throw AssertionException("Text value has no valueHasString"))

  /**
   * The content of the text value without standoff, suitable for returning in API responses. This removes
   * INFORMATION SEPARATOR TWO, which is used only internally.
   */
  private lazy val valueHasStringWithoutStandoff: String =
    valueHasString.replace(StringFormatter.INFORMATION_SEPARATOR_TWO.toString, "")

  /**
   * The maximum start index in the standoff attached to this [[TextValueContentV2]]. This is used
   * only when writing a text value to the triplestore.
   */
  lazy val computedMaxStandoffStartIndex: Option[Int] = if (standoff.nonEmpty) {
    Some(standoff.map(_.startIndex).max)
  } else {
    None
  }

  /**
   * The XML representation of the standoff markup attached to this [[TextValueContentV2]], rendered from
   * `maybeValueHasString` and `standoff` via the same mapping used at read time. This is used
   * only when writing a text value to the triplestore. `None` for unformatted text, whose SHACL shape rejects
   * `valueHasXml`.
   *
   * Forcing this value CAN THROW `NotFoundException` if a standoff class in [[standoff]] is not covered by
   * [[mapping]]. Callers must force it inside an effect wrapper.
   */
  lazy val computedValueHasXml: Option[String] =
    if (standoff.isEmpty || textValueType == TextValueType.UnformattedText) None
    else
      for {
        str <- maybeValueHasString
        m   <- mapping
      } yield StandoffTagUtilV2.convertStandoffTagV2ToXML(str, standoff, m)

  override def toOntologySchema(targetSchema: OntologySchema): TextValueContentV2 = copy(ontologySchema = targetSchema)

  private def missingMapping: BadRequestException =
    BadRequestException("Cannot render standoff as XML without a mapping")

  /**
   * The XML returned as `textValueAsXml` and used as the XSLT input: the stored XML if present, otherwise the XML
   * rebuilt from the standoff via the mapping.
   */
  private def xmlToRender: String =
    storedXml.getOrElse {
      val definedMapping = mapping.getOrElse(throw missingMapping)
      StandoffTagUtilV2.convertStandoffTagV2ToXML(
        utf8str = valueHasString,
        standoff = standoff,
        mappingXMLtoStandoff = definedMapping,
      )
    }

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        valueHasLanguage match {
          case Some(lang) =>
            // In the simple schema, if this text value specifies a language, return it using a JSON-LD
            // @language key as per <https://json-ld.org/spec/latest/json-ld/#string-internationalization>.
            JsonLDUtil.objectWithLangToJsonLDObject(
              obj = valueHasStringWithoutStandoff,
              lang = lang,
            )

          case None => JsonLDString(valueHasStringWithoutStandoff)
        }

      case ApiV2Complex =>
        val renderStandoffAsXml: Boolean =
          (standoff.nonEmpty || storedXml.isDefined) && SchemaOptions.renderMarkupAsXml(
            targetSchema = targetSchema,
            schemaOptions = schemaOptions,
          )

        // Read path: maps to external knora-api IRIs, not the internal knora-base IRIs of the write paths
        // (TextValueType.hasTextValueTypeIri). It is the only path that reaches UndefinedTextType, so it maps that
        // case rather than failing. See docs/development/text-value-type-parity.md.
        val textValueTypeIri = textValueType match
          case TextValueType.UnformattedText        => UnformattedText
          case TextValueType.FormattedText          => FormattedText
          case TextValueType.CustomFormattedText(_) => CustomFormattedText
          case TextValueType.UndefinedTextType      => UndefinedTextType

        // Should we render standoff as XML?
        val objectMap: Map[IRI, JsonLDValue] = if (renderStandoffAsXml) {
          val definedMappingIri = mappingIri.getOrElse(throw missingMapping)
          val renderedXml       = xmlToRender

          // check if there is an XSL transformation
          xslt match {
            case Some(definedXslt) =>
              val xmlTransformed: String = XMLUtil.applyXSLTransformation(
                xml = renderedXml,
                xslt = definedXslt,
              )

              // the xml was converted to HTML
              Map(
                TextValueAsHtml     -> JsonLDString(xmlTransformed),
                TextValueAsXml      -> JsonLDString(renderedXml),
                TextValueHasMapping -> JsonLDUtil.iriToJsonLDObject(
                  definedMappingIri,
                ),
              )

            case None =>
              Map(
                TextValueAsXml      -> JsonLDString(renderedXml),
                TextValueHasMapping -> JsonLDUtil.iriToJsonLDObject(
                  definedMappingIri,
                ),
              )
          }
        } else {
          // We're not rendering standoff as XML. Return the text without markup.
          Map(ValueAsString -> JsonLDString(valueHasStringWithoutStandoff))
        }

        val objectMapWithType = objectMap + (HasTextValueType -> JsonLDUtil.iriToJsonLDObject(textValueTypeIri))

        // In the complex schema, if this text value specifies a language, return it using the predicate
        // knora-api:textValueHasLanguage.
        val objectMapWithLanguage: Map[IRI, JsonLDValue] = valueHasLanguage match {
          case Some(lang) =>
            objectMapWithType + (TextValueHasLanguage -> JsonLDString(lang))
          case None =>
            objectMapWithType
        }

        JsonLDObject(objectMapWithLanguage)
    }

  /**
   * A convenience method that creates an IRI for each [[StandoffTagV2]] and resolves internal references to standoff node Iris.
   *
   * @return a list of [[CreateStandoffTagV2InTriplestore]] each representing a [[StandoffTagV2]] object
   *         along with is standoff tag class and IRI that is going to identify it in the triplestore.
   */
  def prepareForSparqlInsert(valueIri: IRI): Seq[CreateStandoffTagV2InTriplestore] = {
    // A served value has no standoff, so it would silently insert none. The function is pure and returns no Either,
    // so it throws the AssertionException of the accessors.
    standoffLinkTagIriAttributes.left.foreach(failure => throw failure)
    if (standoff.nonEmpty) {
      // create an IRI for each standoff tag
      // internal references to XML ids are not resolved yet
      val standoffTagsWithOriginalXMLIDs: Seq[CreateStandoffTagV2InTriplestore] = standoff.map {
        (standoffNode: StandoffTagV2) =>
          CreateStandoffTagV2InTriplestore(
            standoffNode = standoffNode,
            standoffTagInstanceIri = StandoffStringUtil.makeRandomStandoffTagIri(
              valueIri = valueIri,
              startIndex = standoffNode.startIndex,
            ), // generate IRI for new standoff node
          )
      }

      // collect all the standoff tags that contain XML ids and
      // map the XML ids to standoff node Iris
      val iDsToStandoffNodeIris: Map[IRI, IRI] = standoffTagsWithOriginalXMLIDs.filter {
        (standoffTag: CreateStandoffTagV2InTriplestore) =>
          // filter those tags out that have an XML id
          standoffTag.standoffNode.originalXMLID.isDefined
      }.map { (standoffTagWithID: CreateStandoffTagV2InTriplestore) =>
        // return the XML id as a key and the standoff IRI as the value
        standoffTagWithID.standoffNode.originalXMLID.get -> standoffTagWithID.standoffTagInstanceIri
      }.toMap

      // Map the start index of each tag to its IRI, so we can resolve references to parent tags as references to
      // tag IRIs. We only care about start indexes here, because only hierarchical tags can be parents, and
      // hierarchical tags don't have end indexes.
      val startIndexesToStandoffNodeIris: Map[Int, IRI] = standoffTagsWithOriginalXMLIDs.map { tagWithIndex =>
        tagWithIndex.standoffNode.startIndex -> tagWithIndex.standoffTagInstanceIri
      }.toMap

      // resolve the original XML ids to standoff Iris every the `StandoffTagInternalReferenceAttributeV2`
      val standoffTagsWithNodeReferences: Seq[CreateStandoffTagV2InTriplestore] = standoffTagsWithOriginalXMLIDs.map {
        (standoffTag: CreateStandoffTagV2InTriplestore) =>
          // resolve original XML ids to standoff node Iris for `StandoffTagInternalReferenceAttributeV2`
          val attributesWithStandoffNodeIriReferences: Seq[StandoffTagAttributeV2] =
            standoffTag.standoffNode.attributes.map {
              case refAttr: StandoffTagInternalReferenceAttributeV2 =>
                // resolve the XML id to the corresponding standoff node IRI
                refAttr.copy(value = iDsToStandoffNodeIris(refAttr.value))
              case attr => attr
            }

          val startParentIndex: Option[Int] = standoffTag.standoffNode.startParentIndex
          val endParentIndex: Option[Int]   = standoffTag.standoffNode.endParentIndex

          // return standoff tag with updated attributes
          standoffTag.copy(
            standoffNode = standoffTag.standoffNode.copy(attributes = attributesWithStandoffNodeIriReferences),
            // If there's a start parent index, get its IRI, otherwise None
            startParentIri = startParentIndex.map(startIndexesToStandoffNodeIris(_)),
            // If there's an end parent index, get its IRI, otherwise None
            endParentIri = endParentIndex.map(startIndexesToStandoffNodeIris(_)),
          )
      }

      standoffTagsWithNodeReferences
    } else {
      Seq.empty[CreateStandoffTagV2InTriplestore]
    }
  }

  override def unescape: ValueContentV2 = {
    // Unescape the text in standoff string attributes.
    val unescapedStandoff = standoff.map { standoffTag =>
      standoffTag.copy(
        attributes = standoffTag.attributes.map {
          case stringAttribute: StandoffTagStringAttributeV2 =>
            stringAttribute.copy(value = Iri.fromSparqlEncodedString(stringAttribute.value))

          case other => other
        },
      )
    }

    copy(
      maybeValueHasString = maybeValueHasString.map(str => Iri.fromSparqlEncodedString(str)),
      standoff = unescapedStandoff,
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )
  }
}

/**
 * Constructs [[TextValueContentV2]] objects based on JSON-LD input.
 */
object TextValueContentV2 {
  private def getTextValue(
    maybeValueAsString: Option[IRI],
    maybeTextValueAsXml: Option[String],
    maybeValueHasLanguage: Option[IRI],
    maybeMappingResponse: Option[GetMappingResponseV2],
    comment: Option[String],
  ) =
    (maybeValueAsString, maybeTextValueAsXml, maybeMappingResponse) match {
      case (Some(valueAsString), None, None) => // Text without standoff.
        ZIO.succeed(
          TextValueContentV2(
            ontologySchema = ApiV2Complex,
            maybeValueHasString = Some(valueAsString),
            valueHasLanguage = maybeValueHasLanguage,
            textValueType = TextValueType.UnformattedText,
            comment = comment,
          ),
        )

      case (None, Some(textValueAsXml), Some(mappingResponse)) =>
        for {
          textWithStandoffTags <- ZIO.attempt(
                                    StandoffTagUtilV2.convertXMLtoStandoffTagV2(
                                      textValueAsXml,
                                      mappingResponse,
                                      acceptStandoffLinksToClientIDs = false,
                                    ),
                                  )

          textType =
            if (mappingResponse.mappingIri.value == OntologyConstants.KnoraBase.StandardMapping) {
              TextValueType.FormattedText
            } else {
              TextValueType.CustomFormattedText(InternalIri(mappingResponse.mappingIri.value))
            }
        } yield TextValueContentV2(
          ontologySchema = ApiV2Complex,
          maybeValueHasString = Some(textWithStandoffTags.text),
          textValueType = textType,
          valueHasLanguage = maybeValueHasLanguage,
          standoff = textWithStandoffTags.standoffTagV2,
          mappingIri = Some(mappingResponse.mappingIri),
          mapping = Some(mappingResponse.mapping),
          comment = comment,
        )

      case _ =>
        ZIO.fail(
          BadRequestException(
            s"Invalid combination of knora-api:valueHasString, knora-api:textValueAsXml, and/or knora-api:textValueHasMapping",
          ),
        )
    }

  private def objectSparqlStringOption(r: Resource, property: String): Either[String, Option[String]] = for {
    str <- r.objectStringOption(property)
    iri <- str match
             case Some(s) if s.strip.isEmpty => Right(None)
             case None                       => Right(None)
             case Some(s)                    => Right(Some(s))
  } yield iri

  def from(r: Resource): ZIO[StandoffMappingService, IRI, TextValueContentV2] = for {
    standoffMappingService <- ZIO.service[StandoffMappingService]
    rawValueAsString       <- ZIO.fromEither(r.objectStringOption(ValueAsString))
    maybeValueAsString      = rawValueAsString.filterNot(_.isBlank)
    maybeValueHasLanguage  <- ZIO.fromEither(objectSparqlStringOption(r, TextValueHasLanguage))
    maybeTextValueAsXml    <- ZIO.fromEither(r.objectStringOption(TextValueAsXml))
    comment                <- ZIO.fromEither(objectCommentOption(r))
    mappingIriOption       <- ZIO.fromEither(r.objectUriOption(TextValueHasMapping))
    maybeMappingIri        <- ZIO.foreach(mappingIriOption)(s => ZIO.fromEither(StandoffMappingIri.from(s)))
    maybeMappingResponse   <- ZIO
                              .foreach(maybeMappingIri)(standoffMappingService.getMappingV2)
                              .mapError(_.getMessage)
    _ <- ZIO
           .fail("Text value must not be empty: knora-api:valueAsString is blank")
           .when(rawValueAsString.exists(_.isBlank) && maybeTextValueAsXml.isEmpty)
    textValue <-
      getTextValue(maybeValueAsString, maybeTextValueAsXml, maybeValueHasLanguage, maybeMappingResponse, comment)
        .mapError(_.getMessage)
  } yield textValue
}

/**
 * Represents a Knora integer value.
 *
 * @param valueHasInteger the integer value.
 * @param comment         a comment on this [[IntegerValueContentV2]], if any.
 */
case class IntegerValueContentV2(ontologySchema: OntologySchema, valueHasInteger: Int, comment: Option[String] = None)
    extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.IntValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override lazy val valueHasString: String = valueHasInteger.toString

  override def toOntologySchema(targetSchema: OntologySchema): IntegerValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple => JsonLDInt(valueHasInteger)

      case ApiV2Complex =>
        JsonLDObject(Map(IntValueAsInt -> JsonLDInt(valueHasInteger)))

    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[IntegerValueContentV2]] objects based on JSON-LD input.
 */
object IntegerValueContentV2 {
  def from(r: Resource): Either[String, IntegerValueContentV2] =
    for {
      intValue <- r.objectInt(IntValueAsInt)
      comment  <- objectCommentOption(r)
    } yield IntegerValueContentV2(ApiV2Complex, intValue, comment)
}

/**
 * import org.knora.webapi.slice.common.ResourceOps.*
 * Represents a Knora decimal value.
 *
 * @param valueHasDecimal the decimal value.
 * @param comment         a comment on this [[DecimalValueContentV2]], if any.
 */
case class DecimalValueContentV2(
  ontologySchema: OntologySchema,
  valueHasDecimal: BigDecimal,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.DecimalValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override lazy val valueHasString: String = ValuesValidator.canonicalDecimal(valueHasDecimal)

  override def toOntologySchema(targetSchema: OntologySchema): DecimalValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val decimalValueAsJsonLDObject = JsonLDUtil.datatypeValueToJsonLDObject(
      value = valueHasDecimal.toString,
      datatype = OntologyConstants.Xsd.Decimal.toSmartIri,
    )

    targetSchema match {
      case ApiV2Simple => decimalValueAsJsonLDObject

      case ApiV2Complex =>
        JsonLDObject(Map(DecimalValueAsDecimal -> decimalValueAsJsonLDObject))
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[DecimalValueContentV2]] objects based on JSON-LD input.
 */
object DecimalValueContentV2 {
  def from(r: Resource): Either[String, DecimalValueContentV2] =
    for {
      decimalValue <- r.objectBigDecimal(DecimalValueAsDecimal)
      comment      <- objectCommentOption(r)
    } yield DecimalValueContentV2(ApiV2Complex, decimalValue, comment)
}

/**
 * Represents a Boolean value.
 *
 * @param valueHasBoolean the Boolean value.
 * @param comment         a comment on this [[BooleanValueContentV2]], if any.
 */
case class BooleanValueContentV2(
  ontologySchema: OntologySchema,
  valueHasBoolean: Boolean,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.BooleanValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override lazy val valueHasString: String = valueHasBoolean.toString

  override def toOntologySchema(targetSchema: OntologySchema): BooleanValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple => JsonLDBoolean(valueHasBoolean)

      case ApiV2Complex =>
        JsonLDObject(Map(BooleanValueAsBoolean -> JsonLDBoolean(valueHasBoolean)))
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[BooleanValueContentV2]] objects based on JSON-LD input.
 */
object BooleanValueContentV2 {
  def from(r: Resource): Either[String, BooleanValueContentV2] = for {
    bool    <- r.objectBoolean(BooleanValueAsBoolean)
    comment <- objectCommentOption(r)
  } yield BooleanValueContentV2(ApiV2Complex, bool, comment)
}

/**
 * Represents a Knora geometry value (a 2D-shape).
 *
 * @param valueHasGeometry JSON representing a 2D geometrical shape.
 * @param comment          a comment on this [[GeomValueContentV2]], if any.
 */
case class GeomValueContentV2(ontologySchema: OntologySchema, valueHasGeometry: String, comment: Option[String] = None)
    extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.GeomValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = valueHasGeometry

  override def toOntologySchema(targetSchema: OntologySchema): GeomValueContentV2 = copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasGeometry,
          datatype = OntologyConstants.KnoraApiV2Simple.Geom.toSmartIri,
        )

      case ApiV2Complex =>
        JsonLDObject(Map(GeometryValueAsGeometry -> JsonLDString(valueHasGeometry)))
    }

  override def unescape: ValueContentV2 =
    copy(
      valueHasGeometry = Iri.fromSparqlEncodedString(valueHasGeometry),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )
}

/**
 * Constructs [[GeomValueContentV2]] objects based on JSON-LD input.
 */
object GeomValueContentV2 {
  def from(r: Resource): Either[String, GeomValueContentV2] = for {
    geomStr <- r.objectString(GeometryValueAsGeometry)
    geom    <- ValuesValidator.validateGeometryString(geomStr).toRight(s"Invalid geometry string: $geomStr")
    comment <- objectCommentOption(r)
  } yield GeomValueContentV2(ApiV2Complex, geom, comment)

  final case class Point(x: Double, y: Double)
  // Models the region geometry stored as a JSON string in `knora-base:valueHasGeometry`, e.g.
  //   rectangle/polygon: {"points":[{"x":0.1,"y":0.1},{"x":0.3,"y":0.4}],"type":"rectangle",...}
  //   circle (ellipse):  {"points":[{"x":0.34,"y":0.45}],"radius":{"x":0.05,"y":0.03},"type":"circle",...}
  // Only the keys the region-preview read surface needs are modelled:
  //   - `geomType`: the shape type ("rectangle", "polygon", "circle", ...). Its JSON key is `type`, which
  //     `DeriveJsonDecoder` cannot use as a Scala field name, hence the `@jsonField("type")` rename.
  //   - `points`: the shape's vertices. For a rectangle/polygon these are the corners; for a circle it is the
  //     single centre point. The bounding box is derived from these (plus `radius` for a circle).
  //   - `radius`: present only for a circle/ellipse — the x/y radii (as fractions) around the centre point.
  // zio-json silently ignores the other geometry keys (status, lineColor, lineWidth, ...) we do not need.
  // The class is public so `ReadResourcesServiceLive` can reuse it when augmenting the preview on read.
  final case class GeomShape(
    @jsonField("type") geomType: Option[String],
    points: List[Point],
    radius: Option[Point] = None,
  )

  private given JsonDecoder[Point]     = DeriveJsonDecoder.gen[Point]
  private given JsonDecoder[GeomShape] = DeriveJsonDecoder.gen[GeomShape]

  def parsePoints(valueHasGeometry: String): Either[String, List[Point]] =
    parseShape(valueHasGeometry).map(_.points)

  def parseShape(valueHasGeometry: String): Either[String, GeomShape] =
    JsonDecoder[GeomShape].decodeJson(valueHasGeometry)
}

/**
 * Represents a Knora time interval value.
 *
 * @param valueHasIntervalStart the start of the time interval.
 * @param valueHasIntervalEnd   the end of the time interval.
 * @param comment               a comment on this [[IntervalValueContentV2]], if any.
 */
case class IntervalValueContentV2(
  ontologySchema: OntologySchema,
  valueHasIntervalStart: BigDecimal,
  valueHasIntervalEnd: BigDecimal,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.IntervalValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override lazy val valueHasString: String =
    s"${ValuesValidator.canonicalDecimal(valueHasIntervalStart)} - ${ValuesValidator.canonicalDecimal(valueHasIntervalEnd)}"

  override def toOntologySchema(targetSchema: OntologySchema): IntervalValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasString,
          datatype = OntologyConstants.KnoraApiV2Simple.Interval.toSmartIri,
        )

      case ApiV2Complex =>
        JsonLDObject(
          Map(
            IntervalValueHasStart ->
              JsonLDUtil.datatypeValueToJsonLDObject(
                value = valueHasIntervalStart.toString,
                datatype = OntologyConstants.Xsd.Decimal.toSmartIri,
              ),
            IntervalValueHasEnd ->
              JsonLDUtil.datatypeValueToJsonLDObject(
                value = valueHasIntervalEnd.toString,
                datatype = OntologyConstants.Xsd.Decimal.toSmartIri,
              ),
          ),
        )
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[IntervalValueContentV2]] objects based on JSON-LD input.
 */
object IntervalValueContentV2 {
  def from(r: Resource): Either[String, IntervalValueContentV2] = for {
    intervalValueHasStart <- r.objectBigDecimal(IntervalValueHasStart)
    intervalValueHasEnd   <- r.objectBigDecimal(IntervalValueHasEnd)
    comment               <- objectCommentOption(r)
  } yield IntervalValueContentV2(ApiV2Complex, intervalValueHasStart, intervalValueHasEnd, comment)

}

/**
 * Represents a Knora timestamp value.
 *
 * @param valueHasTimeStamp the timestamp.
 * @param comment           a comment on this [[TimeValueContentV2]], if any.
 */
case class TimeValueContentV2(
  ontologySchema: OntologySchema,
  valueHasTimeStamp: Instant,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.TimeValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override lazy val valueHasString: String = s"$valueHasTimeStamp"

  override def toOntologySchema(targetSchema: OntologySchema): TimeValueContentV2 = copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasTimeStamp.toString,
          datatype = OntologyConstants.Xsd.DateTimeStamp.toSmartIri,
        )

      case ApiV2Complex =>
        JsonLDObject(
          Map(
            TimeValueAsTimeStamp ->
              JsonLDUtil.datatypeValueToJsonLDObject(
                value = valueHasTimeStamp.toString,
                datatype = OntologyConstants.Xsd.DateTimeStamp.toSmartIri,
              ),
          ),
        )
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[TimeValueContentV2]] objects based on JSON-LD input.
 */
object TimeValueContentV2 {
  def from(r: Resource): Either[String, TimeValueContentV2] = for {
    timeStamp <- r.objectInstant(TimeValueAsTimeStamp)
    comment   <- objectCommentOption(r)
  } yield TimeValueContentV2(ApiV2Complex, timeStamp, comment)
}

/**
 * Represents a value pointing to a Knora hierarchical list node.
 *
 * @param valueHasListNode the IRI of the hierarchical list node pointed to.
 * @param listNodeLabel    the label of the hierarchical list node pointed to.
 * @param comment          a comment on this [[HierarchicalListValueContentV2]], if any.
 */
case class HierarchicalListValueContentV2(
  ontologySchema: OntologySchema,
  valueHasListNode: IRI,
  listNodeLabel: Option[String],
  comment: Option[String],
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.ListValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = valueHasListNode

  override def toOntologySchema(targetSchema: OntologySchema): HierarchicalListValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        listNodeLabel match {
          case Some(labelStr) =>
            JsonLDUtil.datatypeValueToJsonLDObject(
              value = labelStr,
              datatype = OntologyConstants.KnoraApiV2Simple.ListNode.toSmartIri,
            )
          case None =>
            throw AssertionException("Can't convert list value to simple schema because it has no list node label")

        }

      case ApiV2Complex =>
        JsonLDObject(
          Map(
            ListValueAsListNode -> JsonLDUtil.iriToJsonLDObject(valueHasListNode),
          ),
        )
    }

  override def unescape: ValueContentV2 =
    copy(
      listNodeLabel = listNodeLabel.map(labelStr => Iri.fromSparqlEncodedString(labelStr)),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )
}

/**
 * Constructs [[HierarchicalListValueContentV2]] objects based on JSON-LD input.
 */
object HierarchicalListValueContentV2 {
  def from(r: Resource, converter: IriConverter): IO[String, HierarchicalListValueContentV2] = for {
    comment  <- ZIO.fromEither(objectCommentOption(r))
    listNode <- ZIO.fromEither(r.objectUri(ListValueAsListNode))
    _        <- ZIO
           .fail(s"List node IRI <$listNode> is not a Knora data IRI")
           .unlessZIO(converter.isKnoraDataIri(listNode).mapError(_.getMessage))
  } yield HierarchicalListValueContentV2(ApiV2Complex, listNode, None, comment)
}

/**
 * Represents a Knora color value.
 *
 * @param valueHasColor a hexadecimal string containing the RGB color value
 * @param comment       a comment on this [[ColorValueContentV2]], if any.
 */
case class ColorValueContentV2(ontologySchema: OntologySchema, valueHasColor: String, comment: Option[String] = None)
    extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.ColorValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = valueHasColor

  override def toOntologySchema(targetSchema: OntologySchema): ColorValueContentV2 = copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasColor,
          datatype = OntologyConstants.KnoraApiV2Simple.Color.toSmartIri,
        )

      case ApiV2Complex =>
        JsonLDObject(Map(ColorValueAsColor -> JsonLDString(valueHasColor)))
    }

  override def unescape: ValueContentV2 =
    copy(
      valueHasColor = Iri.fromSparqlEncodedString(valueHasColor),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )

}

/**
 * Constructs [[ColorValueContentV2]] objects based on JSON-LD input.
 */
object ColorValueContentV2 {
  def from(r: Resource): Either[IRI, ColorValueContentV2] = for {
    color   <- r.objectString(ColorValueAsColor)
    comment <- objectCommentOption(r)
  } yield ColorValueContentV2(ApiV2Complex, color, comment)
}

/**
 * Represents a Knora URI value.
 *
 * @param valueHasUri the URI value.
 * @param comment     a comment on this [[UriValueContentV2]], if any.
 */
case class UriValueContentV2(ontologySchema: OntologySchema, valueHasUri: String, comment: Option[String] = None)
    extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.UriValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = valueHasUri

  override def toOntologySchema(targetSchema: OntologySchema): UriValueContentV2 = copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val uriAsJsonLDObject = JsonLDUtil.datatypeValueToJsonLDObject(
      value = valueHasUri,
      datatype = OntologyConstants.Xsd.Uri.toSmartIri,
    )

    targetSchema match {
      case ApiV2Simple => uriAsJsonLDObject

      case ApiV2Complex =>
        JsonLDObject(Map(UriValueAsUri -> uriAsJsonLDObject))
    }
  }

  override def unescape: ValueContentV2 =
    copy(
      valueHasUri = Iri.fromSparqlEncodedString(valueHasUri),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )

}

/**
 * Constructs [[UriValueContentV2]] objects based on JSON-LD input.
 */
object UriValueContentV2 {
  def from(r: Resource): Either[String, UriValueContentV2] = for {
    uri     <- r.objectDataType(UriValueAsUri, OntologyConstants.Xsd.Uri)
    comment <- objectCommentOption(r)
  } yield UriValueContentV2(ApiV2Complex, uri, comment)
}

/**
 * Represents a Knora geoname value.
 *
 * @param valueHasGeonameCode the geoname code.
 * @param comment             a comment on this [[GeonameValueContentV2]], if any.
 */
case class GeonameValueContentV2(
  ontologySchema: OntologySchema,
  valueHasGeonameCode: String,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.GeonameValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = valueHasGeonameCode

  override def toOntologySchema(targetSchema: OntologySchema): GeonameValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasGeonameCode,
          datatype = OntologyConstants.KnoraApiV2Simple.Geoname.toSmartIri,
        )

      case ApiV2Complex =>
        JsonLDObject(
          Map(GeonameValueAsGeonameCode -> JsonLDString(valueHasGeonameCode)),
        )
    }

  override def unescape: ValueContentV2 =
    copy(
      valueHasGeonameCode = Iri.fromSparqlEncodedString(valueHasGeonameCode),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )

}

/**
 * Constructs [[GeonameValueContentV2]] objects based on JSON-LD input.
 */
object GeonameValueContentV2 {
  def from(r: Resource): Either[String, GeonameValueContentV2] = for {
    geonameCode <- r.objectString(GeonameValueAsGeonameCode)
    comment     <- objectCommentOption(r)
  } yield GeonameValueContentV2(ApiV2Complex, geonameCode, comment)
}

/**
 * Represents a geolocation value: a geographic location as an OGC GeoSPARQL 1.1 `wktLiteral`.
 *
 * Holds the **stored literal** rather than parsed ordinates, so that a value reads back exactly as it
 * was written, and so that a geometry this release does not yet accept — a line or an area —
 * survives a round trip untouched.
 *
 * @param valueHasGeolocation the stored literal, always CRS-tagged, e.g.
 *                            `<http://www.opengis.net/def/crs/OGC/1.3/CRS84> POINT(8.55 47.37)`.
 * @param comment             a comment on this [[GeolocationValueContentV2]], if any.
 */
case class GeolocationValueContentV2(
  ontologySchema: OntologySchema,
  valueHasGeolocation: String,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.GeolocationValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  /**
   * The bare space-separated coordinates, without the CRS prefix or the geometry wrapper. The Fuseki
   * text index tokenizes on whitespace only, so storing the whole literal here would index
   * `POINT(8.55 47.37)` as `point(8.55` and `47.37)`, and a search for `47.37` would match nothing.
   */
  override def valueHasString: String = Geolocation.decompose(valueHasGeolocation).coordinates

  override def toOntologySchema(targetSchema: OntologySchema): GeolocationValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple =>
        JsonLDUtil.datatypeValueToJsonLDObject(
          value = valueHasGeolocation,
          datatype = OntologyConstants.KnoraApiV2Simple.Geolocation.toSmartIri,
        )

      case ApiV2Complex =>
        // The parts are derived on read, so that a client dispatches on a declared shape instead of
        // parsing the literal itself. A part that cannot be derived is omitted rather than guessed.
        val parts   = Geolocation.decompose(valueHasGeolocation)
        val derived = Map(
          GeolocationValueHasCrs         -> parts.crs,
          GeolocationValueHasShape       -> parts.shape,
          GeolocationValueHasCoordinates -> parts.coordinates,
          GeolocationValueHasVerticalCrs -> parts.verticalCrs,
        ).collect { case (predicate, value) if value.nonEmpty => predicate -> JsonLDString(value) }
        JsonLDObject(
          Map(GeolocationValueAsGeolocation -> JsonLDString(valueHasGeolocation)) ++ derived,
        )
    }

  override def unescape: ValueContentV2 =
    copy(
      valueHasGeolocation = Iri.fromSparqlEncodedString(valueHasGeolocation),
      comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)),
    )
}

/**
 * Constructs [[GeolocationValueContentV2]] objects based on JSON-LD input.
 */
object GeolocationValueContentV2 {
  def from(r: Resource): Either[String, GeolocationValueContentV2] = for {
    submitted   <- r.objectString(GeolocationValueAsGeolocation)
    geolocation <- ValuesValidator.validateGeolocation(submitted)
    comment     <- objectCommentOption(r)
    // Stored with the CRS prefix made explicit, so no stored value is ambiguous, and with the
    // ordinates exactly as submitted, so decimal precision survives.
  } yield GeolocationValueContentV2(ApiV2Complex, geolocation.toStoredLiteral, comment)
}

/**
 * Represents the basic metadata stored about any file value.
 */
case class FileValueV2(
  internalFilename: String,
  internalMimeType: String,
  originalFilename: Option[String] = None,
  originalMimeType: Option[String] = None,
  copyrightHolder: Option[CopyrightHolder] = None,
  authorship: Option[List[Authorship]] = None,
  licenseIri: Option[LicenseIri] = None,
) {

  /**
   * Names of the FileValue fields whose value is the placeholder sentinel
   * (`urn:dasch:placeholder`). Covers all four sentinel-bearing fields:
   * `internalFilename`, `copyrightHolder`, `authorship`, and `licenseIri`.
   * Empty when no field is a placeholder. Consumed by the parser-level gate
   * (`ApiComplexV2JsonLdRequestParser.ensurePlaceholderAllowed`), the single
   * enforcement point for the `allow-placeholder` deployment policy on
   * write paths.
   */
  def placeholderFields: List[String] = {
    val sentinel  = PlaceholderIri.instance.value
    val filename  = Option.when(internalFilename == sentinel)("internalFilename")
    val copyright = copyrightHolder.find(_.value == sentinel).map(_ => "copyrightHolder")
    val authors   = authorship.flatMap(_.find(_.value == sentinel)).map(_ => "authorship")
    val license   = licenseIri.find(_.value == sentinel).map(_ => "licenseIri")
    filename.toList ++ copyright.toList ++ authors.toList ++ license.toList
  }
}
object FileValueV2 {

  def makeNew(r: Resource, info: FileInfo): Either[String, FileValueV2] = {
    val meta = info.metadata
    for {
      copyrightHolder <- r.objectStringOption(HasCopyrightHolder, CopyrightHolder.from)
      authorship      <- r.objectStringListOption(HasAuthorship, Authorship.from)
      licenseIri      <- r.objectUriOption(HasLicense, LicenseIri.from)
    } yield FileValueV2(
      info.filename,
      meta.internalMimeType,
      meta.originalFilename,
      meta.originalMimeType,
      copyrightHolder,
      authorship,
      licenseIri,
    )
  }
}

/**
 * A trait for case classes representing different types of file values.
 */
sealed trait FileValueContentV2 extends ValueContentV2 {

  /**
   * The basic metadata about the file value.
   */
  def fileValue: FileValueV2

  /**
   * `true` if the asset reference (`internalFilename`) is the placeholder
   * sentinel (`urn:dasch:placeholder`) — i.e. no real file exists on Sipi /
   * dsp-ingest yet. Does NOT consider `copyrightHolder` or `authorship`; for
   * "are any FileValue fields placeholders?" use
   * [[FileValueV2.placeholderFields]].
   */
  def hasPlaceholderAsset: Boolean = fileValue.internalFilename == PlaceholderIri.instance.value

  /**
   * Computes the file URL: returns the placeholder sentinel as-is when this is a
   * placeholder file value, otherwise evaluates `makeUrl` to build the normal Sipi
   * URL. Used so that placeholders render as `urn:dasch:placeholder` rather than a
   * non-resolvable `<sipi>/<shortcode>/urn:dasch:placeholder/...` URL.
   */
  protected def fileUrlOrPlaceholder(makeUrl: => String): String =
    if (hasPlaceholderAsset) PlaceholderIri.instance.value else makeUrl

  def toJsonLDValueInSimpleSchema(fileUrl: String): JsonLDObject = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance

    JsonLDUtil.datatypeValueToJsonLDObject(
      value = fileUrl,
      datatype = OntologyConstants.KnoraApiV2Simple.File.toSmartIri,
    )
  }

  def toJsonLDObjectMapInComplexSchema(fileUrl: String): Map[IRI, JsonLDValue] = {
    def mkJsonLdString: StringValue => JsonLDString           = sv => JsonLDString(sv.value)
    def mkJsonLdStringArray: List[StringValue] => JsonLDArray = values => JsonLDArray(values.map(mkJsonLdString))
    def mkJsLdId: StringValue => JsonLDObject                 = str => JsonLDObject(Map("@id" -> JsonLDString(str.value)))
    val knownValues: Map[IRI, JsonLDValue]                    = Map(
      FileValueHasFilename -> JsonLDString(fileValue.internalFilename),
      FileValueAsUrl       -> JsonLDUtil.datatypeValueToJsonLDObject(
        value = fileUrl,
        datatype = OntologyConstants.Xsd.Uri.toSmartIri,
      ),
    )

    val copyrightHolder = fileValue.copyrightHolder.map(mkJsonLdString).map((HasCopyrightHolder, _))
    val authorship      = fileValue.authorship.map(mkJsonLdStringArray).map((HasAuthorship, _))
    val licenseIri      = fileValue.licenseIri.map(mkJsLdId).map((HasLicense, _))
    knownValues ++ copyrightHolder ++ authorship ++ licenseIri
  }
}

/**
 * Represents image file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param dimX      the width of the image in pixels.
 * @param dimY      the height of the image in pixels.
 * @param comment   a comment on this `StillImageFileValueContentV2`, if any.
 */
case class StillImageFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  dimX: Int,
  dimY: Int,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.StillImageFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): StillImageFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  def makeFileUrl(projectADM: Project, url: String): String =
    fileUrlOrPlaceholder(
      s"${StillImageFileValueContentV2.serviceId(url, projectADM.shortcode, fileValue.internalFilename)}/full/max/0/default.jpg",
    )

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = makeFileUrl(projectADM, appConfig.sipi.externalBaseUrl)

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(
          toJsonLDObjectMapInComplexSchema(fileUrl) ++ Map(
            StillImageFileValueHasDimX        -> JsonLDInt(dimX),
            StillImageFileValueHasDimY        -> JsonLDInt(dimY),
            StillImageFileValueHasIIIFBaseUrl -> JsonLDUtil
              .datatypeValueToJsonLDObject(
                value = s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}",
                datatype = OntologyConstants.Xsd.Uri.toSmartIri,
              ),
          ) ++ Option.when(!hasPlaceholderAsset)(
            StillImageFileValueHasIIIFImageService -> JsonLDUtil.datatypeValueToJsonLDObject(
              value = StillImageFileValueContentV2
                .serviceId(appConfig.sipi.externalBaseUrl, projectADM.shortcode, fileValue.internalFilename),
              datatype = OntologyConstants.Xsd.Uri.toSmartIri,
            ),
          ),
        )
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[StillImageFileValueContentV2]] objects based on JSON-LD input.
 */
object StillImageFileValueContentV2 {

  /**
   * The id of the IIIF Image API service for a still image: `{externalBaseUrl}/{shortcode}/{internalFilename}`.
   * It equals the `id` in Sipi's `info.json` for that image as long as Sipi sees the public host and scheme
   * named by `externalBaseUrl`, which in a deployment is the reverse proxy's job.
   *
   * @param externalBaseUrl  the public Sipi base URL, without a trailing slash, as every other Sipi URL assumes.
   * @param shortcode        the shortcode of the project the file belongs to.
   * @param internalFilename the internal filename of the image.
   */
  def serviceId(externalBaseUrl: String, shortcode: Shortcode, internalFilename: String): String =
    s"$externalBaseUrl/${shortcode.value}/$internalFilename"

  def from(r: Resource, fileInfo: FileInfo): Either[String, StillImageFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    meta       = fileInfo.metadata
    fileValue <- FileValueV2.makeNew(r, fileInfo)
  } yield StillImageFileValueContentV2(
    ApiV2Complex,
    fileValue,
    meta.width.getOrElse(0),
    meta.height.getOrElse(0),
    comment,
  )
}

/**
 * Represents the external image file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment   a comment on this `StillImageFileValueContentV2`, if any.
 */
case class StillImageExternalFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  externalUrl: IiifImageRequestUrl,
  comment: Option[IRI] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.StillImageExternalFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): StillImageExternalFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  def makeFileUrl: String = externalUrl.value.toString

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(makeFileUrl)

      case ApiV2Complex =>
        JsonLDObject(
          toJsonLDObjectMapInComplexSchema(makeFileUrl) ++ Map(
            StillImageFileValueHasIIIFBaseUrl -> JsonLDUtil.makeUriObject {
              val uri = externalUrl.value.toURI
              if (uri.getPort == -1) URI.create(s"${uri.getScheme}://${uri.getHost}").toURL
              else URI.create(s"${uri.getScheme}://${uri.getHost}:${uri.getPort}").toURL
            },
            StillImageFileValueHasExternalUrl -> JsonLDUtil.makeUriObject(externalUrl.value),
          ),
        )
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[StillImageFileValueContentV2]] objects based on JSON-LD input.
 */
object StillImageExternalFileValueContentV2 {
  // Placeholder metadata persisted for external IIIF file values (no real ingest asset). The import pipeline's
  // OntologyTransformer.emitExternalFileValue reads this same value to stay in parity with the create path.
  val fakeInfo: FileInfo = FileInfo(
    "internalFilename",
    FileMetadataSipiResponse(
      Some("originalFilename"),
      Some("originalMimeType"),
      "internalMimeType",
      None,
      None,
      None,
      None,
      None,
    ),
  )
  def from(r: Resource): Either[String, StillImageExternalFileValueContentV2] = for {
    externalUrlStr <- r.objectString(StillImageFileValueHasExternalUrl)
    iifUrl         <- IiifImageRequestUrl.from(externalUrlStr)
    comment        <- objectCommentOption(r)
    fileValue      <- FileValueV2.makeNew(r, fakeInfo)
  } yield StillImageExternalFileValueContentV2(ApiV2Complex, fileValue, iifUrl, comment)
}

/**
 * Represents vector image file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment   a comment on this `StillImageVectorFileValueContentV2`, if any.
 */
case class StillImageVectorFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.StillImageVectorFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): StillImageVectorFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(toJsonLDObjectMapInComplexSchema(fileUrl))
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[StillImageVectorFileValueContentV2]] objects based on JSON-LD input.
 */
object StillImageVectorFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, StillImageVectorFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
  } yield StillImageVectorFileValueContentV2(ApiV2Complex, fileValue, comment)
}

/**
 * Represents document file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param pageCount the number of pages in the document.
 * @param dimX      the width of the document in pixels.
 * @param dimY      the height of the document in pixels.
 * @param comment   a comment on this `DocumentFileValueContentV2`, if any.
 */
case class DocumentFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  pageCount: Option[Int],
  dimX: Option[Int],
  dimY: Option[Int],
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.DocumentFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): DocumentFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(
          toJsonLDObjectMapInComplexSchema(
            fileUrl,
          ),
        )
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Represents archive file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment   a comment on this `ArchiveFileValueContentV2`, if any.
 */
case class ArchiveFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.ArchiveFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): ArchiveFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple  => toJsonLDValueInSimpleSchema(fileUrl)
      case ApiV2Complex =>
        JsonLDObject(
          toJsonLDObjectMapInComplexSchema(
            fileUrl,
          ),
        )
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[DocumentFileValueContentV2]] objects based on JSON-LD input.
 */
object DocumentFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, DocumentFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
    meta       = info.metadata
  } yield DocumentFileValueContentV2(ApiV2Complex, fileValue, meta.numpages, meta.width, meta.height, comment)
}

/**
 * Constructs [[ArchiveFileValueContentV2]] objects based on JSON-LD input.
 */
object ArchiveFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, ArchiveFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
  } yield ArchiveFileValueContentV2(ApiV2Complex, fileValue, comment)
}

/**
 * Represents text file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment   a comment on this [[TextFileValueContentV2]], if any.
 */
case class TextFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.TextFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): TextFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(toJsonLDObjectMapInComplexSchema(fileUrl))
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[TextFileValueContentV2]] objects based on JSON-LD input.
 */
object TextFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, TextFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
  } yield TextFileValueContentV2(ApiV2Complex, fileValue, comment)
}

/**
 * Represents audio file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment a comment on this [[AudioFileValueContentV2]], if any.
 */
case class AudioFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.AudioFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): AudioFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(toJsonLDObjectMapInComplexSchema(fileUrl))
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[AudioFileValueContentV2]] objects based on JSON-LD input.
 */
object AudioFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, AudioFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
  } yield AudioFileValueContentV2(ApiV2Complex, fileValue, comment)
}

/**
 * Represents video file metadata.
 *
 * @param fileValue the basic metadata about the file value.
 * @param comment a comment on this [[MovingImageFileValueContentV2]], if any.
 */
case class MovingImageFileValueContentV2(
  ontologySchema: OntologySchema,
  fileValue: FileValueV2,
  comment: Option[String] = None,
) extends FileValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.MovingImageFileValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = fileValue.internalFilename

  override def toOntologySchema(targetSchema: OntologySchema): MovingImageFileValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    val fileUrl: String = fileUrlOrPlaceholder(
      s"${appConfig.sipi.externalBaseUrl}/${projectADM.shortcode}/${fileValue.internalFilename}/file",
    )

    targetSchema match {
      case ApiV2Simple => toJsonLDValueInSimpleSchema(fileUrl)

      case ApiV2Complex =>
        JsonLDObject(
          toJsonLDObjectMapInComplexSchema(fileUrl),
        )
    }
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[MovingImageFileValueContentV2]] objects based on JSON-LD input.
 */
object MovingImageFileValueContentV2 {
  def from(r: Resource, info: FileInfo): Either[String, MovingImageFileValueContentV2] = for {
    comment   <- objectCommentOption(r)
    fileValue <- FileValueV2.makeNew(r, info)
  } yield MovingImageFileValueContentV2(ApiV2Complex, fileValue, comment)
}

/**
 * Represents a Knora link value.
 *
 * @param referredResourceIri    the IRI of resource that this link value refers to (either the source
 *                               of an incoming link, or the target of an outgoing link).
 * @param referredResourceExists `true` if the referred resource already exists, `false` if it is being created in the
 *                               same transaction.
 * @param isIncomingLink         indicates if it is an incoming link.
 * @param nestedResource         information about the nested resource, if given.
 * @param comment                a comment on the link.
 */
case class LinkValueContentV2(
  ontologySchema: OntologySchema,
  referredResourceIri: ResourceIri,
  referredResourceExists: Boolean = true,
  isIncomingLink: Boolean = false,
  nestedResource: Option[ReadResourceV2] = None,
  comment: Option[String] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.LinkValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = referredResourceIri.value

  override def toOntologySchema(targetSchema: OntologySchema): LinkValueContentV2 = {
    val convertedNestedResource = nestedResource.map { nested =>
      val targetApiSchema: ApiV2Schema = targetSchema match {
        case apiSchema: ApiV2Schema => apiSchema
        case _                      => throw AssertionException(s"Can't convert a nested resource to $targetSchema")
      }

      nested.toOntologySchema(targetApiSchema)
    }

    copy(
      ontologySchema = targetSchema,
      nestedResource = convertedNestedResource,
    )
  }

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue =
    targetSchema match {
      case ApiV2Simple => JsonLDUtil.iriToJsonLDObject(referredResourceIri.value)

      case ApiV2Complex =>
        // check if the referred resource has to be included in the JSON response
        val objectMap: Map[IRI, JsonLDValue] = nestedResource match {
          case Some(targetResource: ReadResourceV2) =>
            // include the nested resource in the response
            val referredResourceAsJsonLDValue: JsonLDObject = targetResource.toJsonLD(
              targetSchema = targetSchema,
              appConfig = appConfig,
              schemaOptions = schemaOptions,
            )

            // check whether the nested resource is the target or the source of the link
            if (!isIncomingLink) {
              Map(LinkValueHasTarget -> referredResourceAsJsonLDValue)
            } else {
              Map(LinkValueHasSource -> referredResourceAsJsonLDValue)
            }
          case None =>
            // check whether it is an outgoing or incoming link
            if (!isIncomingLink) {
              Map(
                LinkValueHasTargetIri -> JsonLDUtil.iriToJsonLDObject(
                  referredResourceIri.value,
                ),
              )
            } else {
              Map(
                LinkValueHasSourceIri -> JsonLDUtil.iriToJsonLDObject(
                  referredResourceIri.value,
                ),
              )
            }
        }

        JsonLDObject(objectMap)
    }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[LinkValueContentV2]] objects based on JSON-LD input.
 */
object LinkValueContentV2 {
  def from(r: Resource, converter: IriConverter): IO[String, LinkValueContentV2] =
    for {
      targetIri <- ZIO.fromEither(r.objectUri(LinkValueHasTargetIri))
      comment   <- ZIO.fromEither(objectCommentOption(r))
      _         <- ZIO
             .fail(s"Link target IRI <$targetIri> is not a Knora data IRI")
             .unlessZIO(converter.isKnoraDataIri(targetIri).mapError(_.getMessage))
      resourceIri <- ZIO.fromEither(ResourceIri.from(targetIri))
    } yield LinkValueContentV2(ApiV2Complex, referredResourceIri = resourceIri, comment = comment)
}

/**
 * Identity of the still image a region preview ultimately points at, projected as a bounded
 * `{ "@id", "@type", "rdfs:label" }` reference (never the full still-image resource).
 *
 * @param iri              the still image resource IRI.
 * @param label            the still image's `rdfs:label`.
 * @param resourceClassIri the still image's resource class IRI (needed to render `@type`).
 */
final case class FullImageIdentity(iri: String, label: String, resourceClassIri: SmartIri)

/**
 * The region's bounding box as IIIF percentages in the range 0..100, pre-scaled to 6 decimals so the
 * numbers stay byte-identical to the crop selector.
 */
final case class HighlightBox(x: BigDecimal, y: BigDecimal, w: BigDecimal, h: BigDecimal)

/**
 * Represents a region preview value, which directly references a Region resource without link-value reification.
 *
 * Only `regionIri` and `comment` are stored; the geometry/image-derived fields (region label + class, crop URL,
 * thumbnail URL, highlight box, full-image identity, legal info) are all computed on read in
 * `ReadResourcesServiceLive` and default to absent. On read the region reference (`isRegionPreviewOf`) is
 * expanded into a bounded `{ @id, @type, rdfs:label }` reference, mirroring the full-image reference.
 * `cropUrl` and `highlightBox` are the region's tight, axis-aligned bounding box and are computed for any
 * geometry (rectangle/polygon from the vertices, circle/ellipse from centre ± radius); like `thumbnailUrl`,
 * `fullImage`, and `legalInfo` they are present whenever the region carries a geometry.
 *
 * @param ontologySchema         the ontology schema.
 * @param regionIri              the IRI of the Region resource this value points to.
 * @param comment                a comment on this [[RegionPreviewValueContentV2]], if any.
 * @param regionLabel            the region's `rdfs:label`, computed at read time.
 * @param regionResourceClassIri the region's resource class IRI (for the `@type` of the bounded reference),
 *                               computed at read time.
 * @param cropUrl                IIIF URL of the region's bounding-box crop (any geometry), computed at read time.
 * @param thumbnailUrl           IIIF URL of the full-page thumbnail, computed at read time.
 * @param highlightBox           the region's bounding box as percentages (any geometry), computed at read time.
 * @param color                  the region's color (its knora-base:hasColor), computed at read time; geometry-independent.
 * @param fullImage              identity of the still image the region is part of, computed at read time.
 * @param legalInfo              the still image's copyright/authorship/license metadata, computed at read time.
 */
case class RegionPreviewValueContentV2(
  ontologySchema: OntologySchema,
  regionIri: ResourceIri,
  comment: Option[String] = None,
  regionLabel: Option[String] = None,
  regionResourceClassIri: Option[SmartIri] = None,
  cropUrl: Option[String] = None,
  thumbnailUrl: Option[String] = None,
  highlightBox: Option[HighlightBox] = None,
  color: Option[String] = None,
  fullImage: Option[FullImageIdentity] = None,
  legalInfo: Option[LegalInfo] = None,
) extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.RegionPreviewValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def valueHasString: String = regionIri.value

  override def toOntologySchema(targetSchema: OntologySchema): RegionPreviewValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    val xsdAnyURI                                 = OntologyConstants.Xsd.Uri.toSmartIri
    val xsdDecimal                                = OntologyConstants.Xsd.Decimal.toSmartIri

    def mkString(sv: StringValue): JsonLDString           = JsonLDString(sv.value)
    def mkStringArray(vs: List[StringValue]): JsonLDArray = JsonLDArray(vs.map(mkString))
    def mkId(sv: StringValue): JsonLDObject               = JsonLDObject(Map("@id" -> JsonLDString(sv.value)))

    // Bounded reference to the still image: only `@id`, `@type`, and `rdfs:label`. Never the whole resource
    // (unlike LinkValueContentV2, which embeds its full target).
    def fullImageJsonLd(fi: FullImageIdentity): JsonLDObject =
      JsonLDObject(
        Map(
          "@id"                        -> JsonLDString(fi.iri),
          "@type"                      -> JsonLDString(fi.resourceClassIri.toOntologySchema(targetSchema).toString),
          OntologyConstants.Rdfs.Label -> JsonLDString(fi.label),
        ),
      )

    // Dedicated region-preview predicates (hasFullImage*), distinct from FileValue's legal predicates: the
    // metadata describes the linked still image, not this value. The JSON-LD shapes mirror FileValueContentV2.
    def legalInfoJsonLd(li: LegalInfo): List[(IRI, JsonLDValue)] =
      li.copyrightHolder.map(mkString).map((HasFullImageCopyrightHolder, _)).toList ++
        li.authorship.map(mkStringArray).map((HasFullImageAuthorship, _)).toList ++
        li.licenseIri.map(mkId).map((HasFullImageLicense, _)).toList

    // On read (complex schema) the region reference is expanded into a bounded { @id, @type, rdfs:label }
    // reference, mirroring the full-image reference above; @type/label come from the region resource resolved
    // on read. In the simple schema, and on the write path (which only reads @id), it stays a bare { @id }.
    val regionRef: JsonLDValue =
      if (targetSchema == ApiV2Complex)
        JsonLDObject(
          Map[IRI, JsonLDValue]("@id" -> JsonLDString(regionIri.value))
            ++ regionResourceClassIri.map(c => "@type" -> JsonLDString(c.toOntologySchema(targetSchema).toString))
            ++ regionLabel.map(l => OntologyConstants.Rdfs.Label -> JsonLDString(l)),
        )
      else JsonLDUtil.iriToJsonLDObject(regionIri.value)

    val target: Map[IRI, JsonLDValue] = Map(IsRegionPreviewOf -> regionRef)

    // Computed fields are complex-schema only. crop/thumbnail render as xsd:anyURI typed literals (not bare
    // JsonLDString) to match the served anyURI declaration, mirroring FileValueAsUrl.
    val computed: Map[IRI, JsonLDValue] =
      if (targetSchema == ApiV2Complex) {
        val fields: List[(IRI, JsonLDValue)] =
          cropUrl.map(url => HasPreviewUrl -> JsonLDUtil.datatypeValueToJsonLDObject(url, xsdAnyURI)).toList ++
            thumbnailUrl
              .map(url => HasThumbnailUrl -> JsonLDUtil.datatypeValueToJsonLDObject(url, xsdAnyURI))
              .toList ++
            highlightBox.toList.flatMap(b =>
              List(
                HasHighlightBoxX -> JsonLDUtil
                  .datatypeValueToJsonLDObject(b.x.bigDecimal.toPlainString, xsdDecimal),
                HasHighlightBoxY -> JsonLDUtil
                  .datatypeValueToJsonLDObject(b.y.bigDecimal.toPlainString, xsdDecimal),
                HasHighlightBoxW -> JsonLDUtil
                  .datatypeValueToJsonLDObject(b.w.bigDecimal.toPlainString, xsdDecimal),
                HasHighlightBoxH -> JsonLDUtil.datatypeValueToJsonLDObject(
                  b.h.bigDecimal.toPlainString,
                  xsdDecimal,
                ),
              ),
            ) ++
            // A plain hex string, emitted as a bare JsonLDString like ColorValueContentV2's colorValueAsColor
            // (not an anyURI/decimal typed literal).
            color.map(c => HasPreviewColor -> JsonLDString(c)).toList ++
            fullImage.map(fi => HasFullImage -> fullImageJsonLd(fi)).toList ++
            legalInfo.toList.flatMap(legalInfoJsonLd)
        fields.toMap
      } else Map.empty

    JsonLDObject(target ++ computed)
  }

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))
}

/**
 * Constructs [[RegionPreviewValueContentV2]] objects based on JSON-LD input.
 */
object RegionPreviewValueContentV2 {
  def from(r: Resource): Either[String, RegionPreviewValueContentV2] =
    for {
      regionIriStr <- r.objectUri(IsRegionPreviewOf)
      comment      <- objectCommentOption(r)
      regionIri    <- ResourceIri.from(regionIriStr)
    } yield RegionPreviewValueContentV2(ApiV2Complex, regionIri, comment = comment)
}

/**
 * Generic representation of a deleted value.
 *
 * @param ontologySchema the ontology schema
 * @param comment        optional comment
 */
case class DeletedValueContentV2(ontologySchema: OntologySchema, comment: Option[String] = None)
    extends ValueContentV2 {
  override def valueType: SmartIri = {
    implicit val stringFormatter: StringFormatter = StringFormatter.getGeneralInstance
    OntologyConstants.KnoraBase.DeletedValue.toSmartIri.toOntologySchema(ontologySchema)
  }

  override def toOntologySchema(targetSchema: OntologySchema): DeletedValueContentV2 =
    copy(ontologySchema = targetSchema)

  override def toJsonLDValue(
    targetSchema: ApiV2Schema,
    projectADM: Project,
    appConfig: AppConfig,
    schemaOptions: Set[Rendering],
  ): JsonLDValue = JsonLDObject(Map(OntologyConstants.KnoraBase.DeletedValue -> JsonLDString("DeletedValue")))

  override def unescape: ValueContentV2 =
    copy(comment = comment.map(commentStr => Iri.fromSparqlEncodedString(commentStr)))

  override def valueHasString: String = "Deleted Value"
}
