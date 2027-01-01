/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.sparqlbuilder.*

object DirectLinkPatterns {

  def directLinkOf(linkValue: ValidIri | Variable, target: ValidIri | Variable): Fragment =
    sparql"""|$linkValue rdf:predicate ?linkProp .
             |?linkSource ?linkValueProp $linkValue ;
             |  ?directLinkProp $target .
             |FILTER(?directLinkProp = ?linkProp || STR(?linkValueProp) = CONCAT(STR(?directLinkProp), "Value"))"""

  def otherCurrentLinkValue(linkValue: ValidIri | Variable, target: ValidIri | Variable): Fragment =
    sparql"""|?linkSource ?otherLinkValueProp ?otherLinkValue .
             |?otherLinkValue rdf:object $target ;
             |  rdf:predicate ?otherLinkProp ;
             |  knora-base:isDeleted ?otherIsDeleted .
             |FILTER(?otherLinkValue != $linkValue && ?otherIsDeleted = false)
             |FILTER(?directLinkProp = ?otherLinkProp || STR(?otherLinkValueProp) = CONCAT(STR(?directLinkProp), "Value"))"""
}
