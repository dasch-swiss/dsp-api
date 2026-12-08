/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.repo.rdf

import org.eclipse.rdf4j.model.Namespace
import org.eclipse.rdf4j.model.impl.SimpleNamespace
import org.eclipse.rdf4j.sparqlbuilder.rdf.Iri
import org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf
import org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf.iri

import org.knora.webapi.messages.OntologyConstants.KnoraAdmin.KnoraAdminPrefixExpansion
import org.knora.webapi.messages.OntologyConstants.KnoraBase.KnoraBasePrefixExpansion
import org.knora.webapi.slice.admin.AdminConstants.adminDataNamedGraph
import org.knora.webapi.slice.admin.AdminConstants.permissionsDataNamedGraph

object Vocabulary {
  object KnoraAdmin {
    private val ka    = KnoraAdminPrefixExpansion
    val NS: Namespace = new SimpleNamespace("knora-admin", KnoraAdminPrefixExpansion)

    // resource class IRIs
    val User: Iri         = Rdf.iri(ka, "User")
    val UserGroup: Iri    = Rdf.iri(ka, "UserGroup")
    val KnoraProject: Iri = Rdf.iri(ka, "knoraProject")

    // known instances
    val SystemProject: Iri = Rdf.iri(ka, "SystemProject")
    val KnownUser: Iri     = Rdf.iri(ka, "KnownUser")

    // property IRIs
    val username: Iri              = Rdf.iri(ka, "username")
    val email: Iri                 = Rdf.iri(ka, "email")
    val givenName: Iri             = Rdf.iri(ka, "givenName")
    val familyName: Iri            = Rdf.iri(ka, "familyName")
    val status: Iri                = Rdf.iri(ka, "status")
    val preferredLanguage: Iri     = Rdf.iri(ka, "preferredLanguage")
    val password: Iri              = Rdf.iri(ka, "password")
    val isInProject: Iri           = Rdf.iri(ka, "isInProject")
    val isInGroup: Iri             = Rdf.iri(ka, "isInGroup")
    val isInSystemAdminGroup: Iri  = Rdf.iri(ka, "isInSystemAdminGroup")
    val isInProjectAdminGroup: Iri = Rdf.iri(ka, "isInProjectAdminGroup")
    val hasSelfJoinEnabled: Iri    = Rdf.iri(ka, "hasSelfJoinEnabled")

    // user group properties
    val belongsToProject: Iri  = Rdf.iri(ka, "belongsToProject")
    val groupName: Iri         = Rdf.iri(ka, "groupName")
    val groupDescriptions: Iri = Rdf.iri(ka, "groupDescriptions")

    // project properties
    val projectRestrictedViewSize: Iri      = Rdf.iri(ka, "projectRestrictedViewSize")
    val projectRestrictedViewWatermark: Iri = Rdf.iri(ka, "projectRestrictedViewWatermark")
    val projectDescription: Iri             = Rdf.iri(ka, "projectDescription")
    val projectKeyword: Iri                 = Rdf.iri(ka, "projectKeyword")
    val projectLogo: Iri                    = Rdf.iri(ka, "projectLogo")
    val projectLongname: Iri                = Rdf.iri(ka, "projectLongname")
    val projectShortcode: Iri               = Rdf.iri(ka, "projectShortcode")
    val projectShortname: Iri               = Rdf.iri(ka, "projectShortname")
    val hasAllowedCopyrightHolder: Iri      = Rdf.iri(ka, "hasAllowedCopyrightHolder")
    val hasEnabledLicense: Iri              = Rdf.iri(ka, "hasEnabledLicense")
    val hasDataLicense: Iri                 = Rdf.iri(ka, "hasDataLicense")
    val hasDataCopyrightHolder: Iri         = Rdf.iri(ka, "hasDataCopyrightHolder")
    val hasDefaultDataAuthorship: Iri       = Rdf.iri(ka, "hasDefaultDataAuthorship")

    // permission properties
    val AdministrativePermission: Iri      = Rdf.iri(ka, "AdministrativePermission")
    val DefaultObjectAccessPermission: Iri = Rdf.iri(ka, "DefaultObjectAccessPermission")
    val forProject: Iri                    = Rdf.iri(ka, "forProject")
    val forGroup: Iri                      = Rdf.iri(ka, "forGroup")
    val forProperty: Iri                   = Rdf.iri(ka, "forProperty")
    val forResourceClass: Iri              = Rdf.iri(ka, "forResourceClass")
  }

  object KnoraBase {
    private val kb = KnoraBasePrefixExpansion

    val NS: Namespace = new SimpleNamespace("knora-base", kb)

    val Resource: Iri       = iri(kb + "Resource")
    val isMainResource: Iri = iri(kb + "isMainResource")

    val Value              = iri(kb + "Value")
    val TextValue: Iri     = iri(kb + "TextValue")
    val linkValue: Iri     = iri(kb + "LinkValue")
    val FileValue: Iri     = iri(kb + "FileValue")
    val hasValue: Iri      = iri(kb + "hasValue")
    val previousValue: Iri = iri(kb + "previousValue")

    // list properties
    val ListNode: Iri         = iri(kb + "ListNode")
    val hasRootNode: Iri      = iri(kb + "hasRootNode")
    val hasSubListNode: Iri   = iri(kb + "hasSubListNode")
    val isRootNode: Iri       = iri(kb + "isRootNode")
    val listNodeName: Iri     = iri(kb + "listNodeName")
    val listNodePosition: Iri = iri(kb + "listNodePosition")

    val isDeleted: Iri              = iri(kb + "isDeleted")
    val attachedToUser: Iri         = iri(kb + "attachedToUser")
    val attachedToProject: Iri      = iri(kb + "attachedToProject")
    val isShared: Iri               = iri(kb + "isShared")
    val hasPermissions: Iri         = iri(kb + "hasPermissions")
    val PermissionSet: Iri          = iri(kb + "PermissionSet")
    val hasPermissionSet: Iri       = iri(kb + "hasPermissionSet")
    val grantsChangeRights: Iri     = iri(kb + "grantsChangeRights")
    val grantsDelete: Iri           = iri(kb + "grantsDelete")
    val grantsModify: Iri           = iri(kb + "grantsModify")
    val grantsView: Iri             = iri(kb + "grantsView")
    val grantsViewRestricted: Iri   = iri(kb + "grantsViewRestricted")
    val creationDate: Iri           = iri(kb + "creationDate")
    val lastModificationDate: Iri   = iri(kb + "lastModificationDate")
    val hasLinkTo: Iri              = iri(kb + "hasLinkTo")
    val hasStandoffLinkTo: Iri      = iri(kb + "hasStandoffLinkTo")
    val hasStandoffLinkToValue: Iri = iri(kb + "hasStandoffLinkToValue")
    val deleteDate: Iri             = iri(kb + "deleteDate")
    val deletedBy: Iri              = iri(kb + "deletedBy")
    val deleteComment: Iri          = iri(kb + "deleteComment")

    val valueHasString: Iri    = iri(kb + "valueHasString")
    val valueHasUUID: Iri      = iri(kb + "valueHasUUID")
    val valueHasComment: Iri   = iri(kb + "valueHasComment")
    val valueHasOrder: Iri     = iri(kb + "valueHasOrder")
    val valueCreationDate: Iri = iri(kb + "valueCreationDate")

    val valueHasInteger: Iri               = iri(kb + "valueHasInteger")
    val valueHasBoolean: Iri               = iri(kb + "valueHasBoolean")
    val valueHasDecimal: Iri               = iri(kb + "valueHasDecimal")
    val valueHasUri: Iri                   = iri(kb + "valueHasUri")
    val valueHasStartJDN: Iri              = iri(kb + "valueHasStartJDN")
    val valueHasEndJDN: Iri                = iri(kb + "valueHasEndJDN")
    val valueHasStartPrecision: Iri        = iri(kb + "valueHasStartPrecision")
    val valueHasEndPrecision: Iri          = iri(kb + "valueHasEndPrecision")
    val valueHasCalendar: Iri              = iri(kb + "valueHasCalendar")
    val valueHasColor: Iri                 = iri(kb + "valueHasColor")
    val valueHasGeometry: Iri              = iri(kb + "valueHasGeometry")
    val valueHasListNode: Iri              = iri(kb + "valueHasListNode")
    val valueHasIntervalStart: Iri         = iri(kb + "valueHasIntervalStart")
    val valueHasIntervalEnd: Iri           = iri(kb + "valueHasIntervalEnd")
    val valueHasTimeStamp: Iri             = iri(kb + "valueHasTimeStamp")
    val valueHasGeonameCode: Iri           = iri(kb + "valueHasGeonameCode")
    val valueHasGeolocation: Iri           = iri(kb + "valueHasGeolocation")
    val valueHasRefCount: Iri              = iri(kb + "valueHasRefCount")
    val valueHasLanguage: Iri              = iri(kb + "valueHasLanguage")
    val valueHasMapping: Iri               = iri(kb + "valueHasMapping")
    val valueHasMaxStandoffStartIndex: Iri = iri(kb + "valueHasMaxStandoffStartIndex")
    val valueHasXml: Iri                   = iri(kb + "valueHasXml")
    val valueHasStandoff: Iri              = iri(kb + "valueHasStandoff")
    val hasCopyrightHolder: Iri            = iri(kb + "hasCopyrightHolder")
    val hasAuthorship: Iri                 = iri(kb + "hasAuthorship")
    val hasLicense: Iri                    = iri(kb + "hasLicense")
    val hasResourceAuthorship: Iri         = iri(kb + "hasResourceAuthorship")

    val internalFilename: Iri = iri(kb + "internalFilename")
    val internalMimeType: Iri = iri(kb + "internalMimeType")
    val originalFilename: Iri = iri(kb + "originalFilename")
    val originalMimeType: Iri = iri(kb + "originalMimeType")
    val dimX: Iri             = iri(kb + "dimX")
    val dimY: Iri             = iri(kb + "dimY")
    val externalUrl: Iri      = iri(kb + "externalUrl")
    val pageCount: Iri        = iri(kb + "pageCount")

    val standoffTagHasStartIndex: Iri        = iri(kb + "standoffTagHasStartIndex")
    val standoffTagHasEndIndex: Iri          = iri(kb + "standoffTagHasEndIndex")
    val standoffTagHasStartParent: Iri       = iri(kb + "standoffTagHasStartParent")
    val standoffTagHasEndParent: Iri         = iri(kb + "standoffTagHasEndParent")
    val standoffTagHasOriginalXMLID: Iri     = iri(kb + "standoffTagHasOriginalXMLID")
    val standoffTagHasInternalReference: Iri = iri(kb + "standoffTagHasInternalReference")
    val targetHasOriginalXMLID: Iri          = iri(kb + "targetHasOriginalXMLID")
    val standoffTagHasUUID: Iri              = iri(kb + "standoffTagHasUUID")
    val standoffTagHasStart: Iri             = iri(kb + "standoffTagHasStart")
    val standoffTagHasEnd: Iri               = iri(kb + "standoffTagHasEnd")

    val hasTextValueType: Iri  = iri(kb + "hasTextValueType")
    val isRegionPreviewOf: Iri = iri(kb + "isRegionPreviewOf")

    val UnformattedText: Iri     = iri(kb + "UnformattedText")
    val FormattedText: Iri       = iri(kb + "FormattedText")
    val CustomFormattedText: Iri = iri(kb + "CustomFormattedText")
    val UndefinedTextType: Iri   = iri(kb + "UndefinedTextType")

    val subjectClassConstraint: Iri = iri(kb + "subjectClassConstraint")
    val objectClassConstraint: Iri  = iri(kb + "objectClassConstraint")

    // mapping classes
    val XMLToStandoffMapping: Iri         = iri(kb + "XMLToStandoffMapping")
    val MappingElement: Iri               = iri(kb + "MappingElement")
    val MappingXMLAttribute: Iri          = iri(kb + "MappingXMLAttribute")
    val MappingStandoffDataTypeClass: Iri = iri(kb + "MappingStandoffDataTypeClass")

    // mapping properties
    val hasMappingElement: Iri                  = iri(kb + "hasMappingElement")
    val mappingHasDefaultXSLTransformation: Iri = iri(kb + "mappingHasDefaultXSLTransformation")
    val mappingHasXMLTagname: Iri               = iri(kb + "mappingHasXMLTagname")
    val mappingHasXMLNamespace: Iri             = iri(kb + "mappingHasXMLNamespace")
    val mappingHasXMLClass: Iri                 = iri(kb + "mappingHasXMLClass")
    val mappingHasStandoffClass: Iri            = iri(kb + "mappingHasStandoffClass")
    val mappingElementRequiresSeparator: Iri    = iri(kb + "mappingElementRequiresSeparator")
    val mappingHasXMLAttribute: Iri             = iri(kb + "mappingHasXMLAttribute")
    val mappingHasXMLAttributename: Iri         = iri(kb + "mappingHasXMLAttributename")
    val mappingHasStandoffProperty: Iri         = iri(kb + "mappingHasStandoffProperty")
    val mappingHasStandoffDataTypeClass: Iri    = iri(kb + "mappingHasStandoffDataTypeClass")
  }

  object NamedGraphs {
    val dataAdmin: Iri       = Rdf.iri(adminDataNamedGraph.value)
    val dataPermissions: Iri = Rdf.iri(permissionsDataNamedGraph.value)
  }

  object SalsahGui {
    val salsahGuiPrefixExpansion = "http://www.knora.org/ontology/salsah-gui#"
    val NS: Namespace            = new SimpleNamespace("salsah-gui", salsahGuiPrefixExpansion)

    val guiOrder: Iri     = Rdf.iri(salsahGuiPrefixExpansion, "guiOrder")
    val guiElement: Iri   = Rdf.iri(salsahGuiPrefixExpansion, "guiElement")
    val guiAttribute: Iri = Rdf.iri(salsahGuiPrefixExpansion, "guiAttribute")
  }
}
