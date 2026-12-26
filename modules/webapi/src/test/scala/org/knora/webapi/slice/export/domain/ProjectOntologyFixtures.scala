/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.KnownIris.KnoraBase.ObjectClassConstraint
import org.knora.webapi.slice.common.iri.KnownIris.SalsahGui.GuiAttribute
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo

/** Builders for the `Ontology` inputs of `ProjectOntologyShapes.generate`. */
object ProjectOntologyFixtures {

  def ontology(ontologyIri: String, classes: Seq[ClassInfo], props: Seq[PropertyInfo]): Ontology =
    Ontology(
      OntologyMetadata(OntologyIri.unsafeFrom(ontologyIri.stripSuffix("#"))),
      classes.map(c => c.classIri -> c).toMap,
      props.map(p => p.propertyIri -> p).toMap,
    )

  /** The cardinalities that every resource class inherits from `knora-base:Resource`. */
  val resourceInheritedCardinalities: Map[String, Cardinality] = {
    import Cardinality.*
    Map(
      "http://www.w3.org/2000/01/rdf-schema#label"          -> ExactlyOne,
      KnoraBase.IsDeleted                                   -> ExactlyOne,
      KnoraBase.AttachedToUser                              -> ExactlyOne,
      KnoraBase.AttachedToProject                           -> ExactlyOne,
      KnoraBase.HasPermissions                              -> ExactlyOne,
      KnoraBase.CreationDate                                -> ExactlyOne,
      KnoraBase.LastModificationDate                        -> ZeroOrOne,
      KnoraBase.DeleteDate                                  -> ZeroOrOne,
      KnoraBase.DeletedBy                                   -> ZeroOrOne,
      KnoraBase.DeleteComment                               -> ZeroOrOne,
      KnoraBase.HasStandoffLinkTo                           -> Unbounded,
      KnoraBase.HasStandoffLinkToValue                      -> Unbounded,
      KnoraBase.HasResourceAuthorship                       -> Unbounded,
      KnoraBase.KnoraBasePrefixExpansion + "hasDescription" -> Unbounded,
    )
  }

  def resourceClass(
    classIri: String,
    direct: Map[String, Cardinality] = Map.empty,
    inherited: Map[String, Cardinality] = Map.empty,
    resourceProps: Set[String] = Set.empty,
  ): ClassInfo = {
    def card(m: Map[String, Cardinality]) = m.map((k, v) => PropertyRef.unsafeFrom(k) -> KnoraCardinalityInfo(v))
    ClassInfo(
      ClassDefinition(ClassIri.unsafeFrom(classIri), directCardinalities = card(direct)),
      allBaseClasses = Seq(ClassIri.unsafeFrom(classIri)),
      isResourceClass = true,
      inheritedCardinalities = card(inherited),
      knoraResourceProperties = resourceProps.map(PropertyIri.unsafeFrom),
    )
  }

  def property(
    propIri: String,
    objectClass: Option[String],
    isLinkValueProp: Boolean = false,
    guiAttributes: Seq[String] = Seq.empty,
  ): PropertyInfo = {
    val constraint = objectClass.map(c => Predicate(ObjectClassConstraint, Seq(IriObject(ClassRef.unsafeFrom(c)))))
    val gui        =
      Option.when(guiAttributes.nonEmpty)(Predicate(GuiAttribute, guiAttributes.map(PlainStringLiteralV2.apply)))
    val predicates = (constraint ++ gui).map(it => it.predicateIri -> it).toMap
    PropertyInfo(
      PropertyDefinition(PropertyIri.unsafeFrom(propIri), predicates),
      isResourceProp = true,
      isLinkValueProp = isLinkValueProp,
    )
  }
}
