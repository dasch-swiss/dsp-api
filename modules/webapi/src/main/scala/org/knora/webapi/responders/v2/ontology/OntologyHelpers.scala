/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2.ontology

import eu.timepit.refined.types.string.NonEmptyString
import zio.*
import zio.prelude.Validation

import java.time.Instant
import scala.language.strictEquality
import scala.util.Try

import dsp.constants.SalsahGui
import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.SmartIris
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.util.rdf.VariableResultsRow
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.*
import org.knora.webapi.messages.v2.responder.standoffmessages.StandoffDataTypeClasses
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.Cardinality.*
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IndividualDefinition
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData

object OntologyHelpers {

  def checkOntologyIriForUpdate(ontologyIri: OntologyIri): IO[BadRequestException, Unit] =
    ZIO
      .fail(BadRequestException(s"Ontology ${ontologyIri.shortName} cannot be modified via the Knora API"))
      .when(ontologyIri.isBuiltIn)
      .unit

  private def orInconsistent[A](result: Either[String, A]): A =
    result.fold(msg => throw InconsistentRepositoryDataException(msg), identity)

  private def propertyIris(refs: Iterable[PropertyRef]): Set[PropertyIri] =
    refs.collect { case propertyIri: PropertyIri => propertyIri }.toSet

  /**
   * Constructs a map of property IRIs to [[PropertyInfo]] instances, based on property definitions loaded from the
   * triplestore.
   *
   * @param propertyDefs                 a map of property IRIs to property definitions.
   * @param allSubPropertyOfRelations    a map of property IRIs to all their base properties.
   * @param allKnoraResourceProps        a set of the IRIs of all Knora resource properties.
   * @param allLinkProps                 a set of the IRIs of all link properties.
   * @param allLinkValueProps            a set of the IRIs of link value properties.
   * @param allFileValueProps            a set of the IRIs of all file value properties.
   * @return a map of property IRIs to [[PropertyInfo]] instances.
   */
  def makeReadPropertyInfos(
    propertyDefs: Map[PropertyIri, PropertyDefinition],
    allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
    allKnoraResourceProps: Set[PropertyIri],
    allLinkProps: Set[PropertyIri],
    allLinkValueProps: Set[PropertyIri],
    allFileValueProps: Set[PropertyIri],
  ): Map[PropertyIri, PropertyInfo] =
    propertyDefs.map { case (propertyIri, propertyDef) =>
      val ontologyIri = propertyIri.ontologyIri

      val isResourceProp = allKnoraResourceProps.contains(propertyIri)
      val isValueProp    =
        allSubPropertyOfRelations(propertyIri).contains(KnownIris.KnoraBase.HasValue)
      val isLinkProp      = allLinkProps.contains(propertyIri)
      val isLinkValueProp = allLinkValueProps.contains(propertyIri)
      val isFileValueProp = allFileValueProps.contains(propertyIri)

      // If the property is defined in a project-specific ontology and is a Knora resource property (a subproperty of knora-base:hasValue or knora-base:hasLinkTo), do the following checks.
      if (!propertyIri.isBuiltIn && isResourceProp) {
        // The property must be a subproperty of knora-base:hasValue or knora-base:hasLinkTo, but not both.
        if (isValueProp && isLinkProp) {
          throw InconsistentRepositoryDataException(
            s"Property $propertyIri cannot be a subproperty of both knora-base:hasValue and knora-base:hasLinkTo",
          )
        }

        // It can't be a subproperty of knora-base:hasFileValue.
        if (isFileValueProp) {
          throw InconsistentRepositoryDataException(
            s"Property $propertyIri cannot be a subproperty of knora-base:hasFileValue",
          )
        }

        // Each of its base properties that has a Knora IRI must also be a Knora resource property.
        for (baseProperty <- propertyIris(propertyDef.subPropertyOf)) {
          if (!allKnoraResourceProps.contains(baseProperty)) {
            throw InconsistentRepositoryDataException(
              s"Property $propertyIri is a subproperty of knora-base:hasValue or knora-base:hasLinkTo, but its base property $baseProperty is not",
            )
          }
        }

        // It must have an rdfs:label.
        if (!propertyDef.predicates.contains(KnownIris.Rdfs.Label)) {
          throw InconsistentRepositoryDataException(s"Property $propertyIri has no rdfs:label")
        }
      }

      // A property is editable if it's in a built-in ontology and marked with knora-base:isEditable,
      // or if it's a resource property in a project-specific ontology.
      val isEditable = if (ontologyIri.isBuiltIn) {
        propertyDef.predicates
          .get(KnownIris.KnoraBase.IsEditable)
          .flatMap(_.objects.headOption) match {
          case Some(booleanLiteral: BooleanLiteralV2) => booleanLiteral.value
          case _                                      => false
        }
      } else {
        isResourceProp
      }

      val propertyEntityInfo = PropertyInfo(
        definition = propertyDef,
        isResourceProp = isResourceProp,
        isEditable = isEditable,
        isLinkProp = isLinkProp,
        isLinkValueProp = isLinkValueProp,
        isFileValueProp = isFileValueProp,
        isStandoffInternalReferenceProperty = allSubPropertyOfRelations(propertyIri).contains(
          KnownIris.KnoraBase.StandoffTagHasInternalReference,
        ),
      )

      propertyIri -> propertyEntityInfo
    }

  /**
   * Constructs a map of class IRIs to [[ClassInfo]] instances, based on class definitions loaded from the
   * triplestore.
   *
   * @param classDefs                         a map of class IRIs to class definitions.
   * @param directClassCardinalities          a map of the cardinalities defined directly on each class. Each resource class
   *                                          IRI points to a map of property IRIs to [[KnoraCardinalityInfo]] objects.
   * @param classCardinalitiesWithInheritance a map of the cardinalities defined directly on each class or inherited from
   *                                          base classes. Each class IRI points to a map of property IRIs to
   *                                          [[KnoraCardinalityInfo]] objects.
   * @param allSubClassOfRelations            a map of class IRIs to all their base classes.
   * @param allSubPropertyOfRelations         a map of property IRIs to all their base properties.
   * @param allPropertyDefs                   a map of property IRIs to property definitions.
   * @param allKnoraResourceProps             a set of the IRIs of all Knora resource properties.
   * @param allLinkProps                      a set of the IRIs of all link properties.
   * @param allLinkValueProps                 a set of the IRIs of link value properties.
   * @param allFileValueProps                 a set of the IRIs of all file value properties.
   * @return a map of resource class IRIs to their definitions.
   */
  def makeReadClassInfos(
    classDefs: Map[ClassIri, ClassDefinition],
    directClassCardinalities: Map[ClassRef, Map[PropertyRef, KnoraCardinalityInfo]],
    classCardinalitiesWithInheritance: Map[ClassRef, Map[PropertyRef, KnoraCardinalityInfo]],
    allSubClassOfRelations: Map[ClassRef, Seq[ClassRef]],
    allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
    allPropertyDefs: Map[PropertyRef, PropertyDefinition],
    allKnoraResourceProps: Set[PropertyIri],
    allLinkProps: Set[PropertyIri],
    allLinkValueProps: Set[PropertyIri],
    allFileValueProps: Set[PropertyIri],
  ): Map[ClassIri, ClassInfo] = {
    classDefs.map { case (classIri, classDef) =>
      val ontologyIri = classIri.ontologyIri

      // Get the OWL cardinalities for the class.
      val allOwlCardinalitiesForClass: Map[PropertyRef, KnoraCardinalityInfo] =
        classCardinalitiesWithInheritance(classIri)
      val allPropertyRefsForCardinalitiesInClass: Set[PropertyRef] = allOwlCardinalitiesForClass.keys.toSet
      val allPropertyIrisForCardinalitiesInClass: Set[PropertyIri] =
        propertyIris(allPropertyRefsForCardinalitiesInClass)

      // Identify the Knora resource properties, link properties, link value properties, and file value properties in the cardinalities.
      val knoraResourcePropsInClass = allPropertyIrisForCardinalitiesInClass.filter(allKnoraResourceProps)
      val linkPropsInClass          = allPropertyIrisForCardinalitiesInClass.filter(allLinkProps)
      val linkValuePropsInClass     = allPropertyIrisForCardinalitiesInClass.filter(allLinkValueProps)
      val fileValuePropsInClass     = allPropertyIrisForCardinalitiesInClass.filter(allFileValueProps)

      // Make sure there is a link value property for each link property.

      val missingLinkValueProps = linkPropsInClass.map(_.toLinkValueProperty) -- linkValuePropsInClass

      if (missingLinkValueProps.nonEmpty) {
        throw InconsistentRepositoryDataException(
          s"Resource class $classIri has cardinalities for one or more link properties without corresponding link value properties. The missing (or incorrectly defined) property or properties: ${missingLinkValueProps
              .mkString(", ")}",
        )
      }

      // Make sure there is a link property for each link value property.

      val missingLinkProps = linkValuePropsInClass.map(it => orInconsistent(it.toLinkProperty)) -- linkPropsInClass

      if (missingLinkProps.nonEmpty) {
        throw InconsistentRepositoryDataException(
          s"Resource class $classIri has cardinalities for one or more link value properties without corresponding link properties. The missing (or incorrectly defined) property or properties: ${missingLinkProps
              .mkString(", ")}",
        )
      }

      // Make sure that the cardinality for each link property is the same as the cardinality for the corresponding link value property.
      for (linkProp <- linkPropsInClass) {
        val linkValueProp: PropertyIri                     = linkProp.toLinkValueProperty
        val linkPropCardinality: KnoraCardinalityInfo      = allOwlCardinalitiesForClass(linkProp)
        val linkValuePropCardinality: KnoraCardinalityInfo = allOwlCardinalitiesForClass(linkValueProp)

        if (!linkPropCardinality.equalsWithoutGuiOrder(linkValuePropCardinality)) {
          throw InconsistentRepositoryDataException(
            s"In class $classIri, the cardinality for $linkProp is different from the cardinality for $linkValueProp",
          )
        }
      }

      // The class's direct cardinalities.
      val directCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = directClassCardinalities(classIri)

      val directCardinalityPropertyIris = directCardinalities.keySet
      val allBaseClasses: Seq[ClassRef] = allSubClassOfRelations(classIri)
      val isKnoraResourceClass          = allBaseClasses.exists(_ == KnownIris.KnoraBase.Resource)
      val isStandoffClass               = allBaseClasses.exists(_ == KnownIris.KnoraBase.StandoffTag)
      val isValueClass                  =
        !(isKnoraResourceClass || isStandoffClass) && allBaseClasses.exists(_ == KnownIris.KnoraBase.Value)

      // If the class is defined in project-specific ontology, do the following checks.
      if (!ontologyIri.isBuiltIn) {
        // It must be either a resource class or a standoff class, but not both.
        if (!(isKnoraResourceClass ^ isStandoffClass)) {
          throw InconsistentRepositoryDataException(
            s"Class $classIri must be a subclass either of knora-base:Resource or of knora-base:StandoffTag (but not both)",
          )
        }

        // All its cardinalities must be on properties that are defined.
        val cardinalitiesOnMissingProps = directCardinalityPropertyIris.filterNot(allPropertyDefs.keySet)

        if (cardinalitiesOnMissingProps.nonEmpty) {
          throw InconsistentRepositoryDataException(
            s"Class $classIri has one or more cardinalities on undefined properties: ${cardinalitiesOnMissingProps
                .mkString(", ")}",
          )
        }

        // It cannot have cardinalities both on property P and on a subproperty of P.

        val maybePropertyAndSubproperty: Option[(PropertyRef, PropertyRef)] =
          OntologyHelpers.findPropertyAndSubproperty(
            propertyIris = allPropertyRefsForCardinalitiesInClass,
            subPropertyOfRelations = allSubPropertyOfRelations,
          )

        maybePropertyAndSubproperty match {
          case Some((basePropertyIri, propertyIri)) =>
            throw InconsistentRepositoryDataException(
              s"Class $classIri has a cardinality on property $basePropertyIri and on its subproperty $propertyIri",
            )

          case None => ()
        }

        if (isKnoraResourceClass) {
          // If it's a resource class, all its directly defined cardinalities must be on Knora resource properties, not including knora-base:resourceProperty or knora-base:hasValue.

          val cardinalitiesOnInvalidProps = directCardinalityPropertyIris -- allKnoraResourceProps

          if (cardinalitiesOnInvalidProps.nonEmpty) {
            throw InconsistentRepositoryDataException(
              s"Resource class $classIri has one or more cardinalities on properties that are not Knora resource properties: ${cardinalitiesOnInvalidProps
                  .mkString(", ")}",
            )
          }

          Set(KnownIris.KnoraBase.ResourceProperty, KnownIris.KnoraBase.HasValue).foreach { invalidProp =>
            if (directCardinalityPropertyIris.contains(invalidProp)) {
              throw InconsistentRepositoryDataException(
                s"Class $classIri has a cardinality on property $invalidProp, which is not allowed",
              )
            }
          }

          // Check for invalid cardinalities on boolean properties.
          OntologyHelpers.checkForInvalidBooleanCardinalities(
            classIri = classIri,
            directCardinalities = directCardinalities,
            allPropertyDefs = allPropertyDefs,
            errorFun = { (msg: String) => throw InconsistentRepositoryDataException(msg) },
          )

          // All its base classes with Knora IRIs must also be resource classes.
          for (case baseClass: ClassIri <- classDef.subClassOf) {
            if (!allSubClassOfRelations(baseClass).exists(_ == KnownIris.KnoraBase.Resource)) {
              throw InconsistentRepositoryDataException(
                s"Class $classIri is a subclass of knora-base:Resource, but its base class $baseClass is not",
              )
            }
          }

          // It must have an rdfs:label.
          if (!classDef.predicates.contains(KnownIris.Rdfs.Label)) {
            throw InconsistentRepositoryDataException(s"Class $classIri has no rdfs:label")
          }
        } else {
          // If it's a standoff class, none of its cardinalities must be on Knora resource properties.

          val cardinalitiesOnInvalidProps = propertyIris(directCardinalityPropertyIris).filter(allKnoraResourceProps)

          if (cardinalitiesOnInvalidProps.nonEmpty) {
            throw InconsistentRepositoryDataException(
              s"Standoff class $classIri has one or more cardinalities on properties that are Knora resource properties: ${cardinalitiesOnInvalidProps
                  .mkString(", ")}",
            )
          }

          // All its base classes with Knora IRIs must also be standoff classes.
          for (case baseClass: ClassIri <- classDef.subClassOf) {
            if (isStandoffClass && !allSubClassOfRelations(baseClass).exists(_ == KnownIris.KnoraBase.StandoffTag)) {
              throw InconsistentRepositoryDataException(
                s"Class $classIri is a subclass of knora-base:StandoffTag, but its base class $baseClass is not",
              )
            }
          }
        }
      }

      // Each class must be a subclass of all the classes that are subject class constraints of the properties in its cardinalities.
      OntologyHelpers.checkSubjectClassConstraintsViaCardinalities(
        internalClassDef = classDef,
        allBaseClassIris = allBaseClasses.toSet,
        allClassCardinalityKnoraPropertyDefs =
          allPropertyDefs.view.filterKeys(allOwlCardinalitiesForClass.keySet).toMap,
        errorFun = { msg => throw InconsistentRepositoryDataException(msg) },
      )

      val inheritedCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = allOwlCardinalitiesForClass.filterNot {
        case (propertyIri, _) => directCardinalityPropertyIris.contains(propertyIri)
      }

      // Get the class's standoff data type, if any. A standoff class that has a datatype is a subclass of one of the classes
      // in StandoffDataTypeClasses.

      val standoffDataType: Set[ClassRef] = allSubClassOfRelations(classIri).toSet
        .filter(iri => StandoffDataTypeClasses.valueMap.contains(iri.toString))

      if (standoffDataType.size > 1) {
        throw InconsistentRepositoryDataException(
          s"Class $classIri is a subclass of more than one standoff datatype: ${standoffDataType.mkString(", ")}",
        )
      }

      // A class can be instantiated if it's in a built-in ontology and marked with knora-base:canBeInstantiated, or if it's
      // a resource class in a project-specific ontology.
      val canBeInstantiated = if (ontologyIri.isBuiltIn) {
        classDef.predicates
          .get(KnownIris.KnoraBase.CanBeInstantiated)
          .flatMap(_.objects.headOption) match {
          case Some(booleanLiteral: BooleanLiteralV2) => booleanLiteral.value
          case _                                      => false
        }
      } else {
        isKnoraResourceClass
      }

      val readClassInfo = ClassInfo(
        definition = classDef,
        allBaseClasses = allBaseClasses,
        isResourceClass = isKnoraResourceClass,
        isStandoffClass = isStandoffClass,
        isValueClass = isValueClass,
        canBeInstantiated = canBeInstantiated,
        inheritedCardinalities = inheritedCardinalities,
        knoraResourceProperties = knoraResourcePropsInClass,
        linkProperties = linkPropsInClass,
        linkValueProperties = linkValuePropsInClass,
        fileValueProperties = fileValuePropsInClass,
        standoffDataType = standoffDataType.headOption match {
          case Some(dataType) =>
            Some(
              StandoffDataTypeClasses.lookup(
                dataType.toString,
                throw InconsistentRepositoryDataException(s"$dataType is not a valid standoff datatype"),
              ),
            )

          case None => None
        },
      )

      classIri -> readClassInfo
    }
  }

  /**
   * Given a map of predicate IRIs to predicate objects describing an entity, returns a map of property IRIs to [[Predicate]]
   * objects that can be used to construct a definition.
   *
   * @param entityDefMap a map of predicate IRIs to predicate objects.
   * @return a map of property IRIs to [[Predicate]] objects.
   */
  private def getEntityPredicatesFromConstructResponse(
    entityDefMap: Map[PropertyRef, Seq[LiteralV2]],
  ): Map[PropertyRef, Predicate] =
    entityDefMap.map { case (predicateIri, predObjs) =>
      val predicateInfo = Predicate(
        predicateIri = predicateIri,
        objects = predObjs.map {
          case IriLiteralV2(iriStr) =>
            // We use xsd:dateTime in the triplestore (because it is supported in SPARQL), but we return
            // the more restrictive xsd:dateTimeStamp in the API.
            if (iriStr == OntologyConstants.Xsd.DateTime) {
              IriObject(KnownIris.Xsd.DateTimeStamp)
            } else {
              orInconsistent(Predicate.iriObject(predicateIri, iriStr))
            }

          case ontoLiteral: (StringLiteralV2 | BooleanLiteralV2) => ontoLiteral

          case other =>
            throw InconsistentRepositoryDataException(s"Predicate $predicateIri has an invalid object: $other")
        },
      )

      predicateIri -> predicateInfo
    }

  /**
   * Converts a SPARQL CONSTRUCT response to a [[ClassDefinition]].
   *
   * @param classIri          the IRI of the class to be read.
   * @param constructResponse the SPARQL CONSTRUCT response to be read.
   * @return a [[ClassDefinition]] representing a class definition.
   */
  def constructResponseToClassDefinition(
    classIri: ClassIri,
    constructResponse: SparqlExtendedConstructResponse,
  ): ClassDefinition = {
    val statements = constructResponse.statements

    // Get the statements whose subject is the class.
    val classDefMap = byProperty(statements(IriSubjectV2(classIri.toString)))

    // Get the IRIs of the class's base classes.

    val subClassOfObjects: Seq[LiteralV2] =
      classDefMap.getOrElse(KnownIris.Rdfs.SubClassOf, Seq.empty[LiteralV2])

    val subClassOf: Set[ClassRef] = subClassOfObjects.collect { case iriLiteral: IriLiteralV2 =>
      orInconsistent(ClassRef.from(iriLiteral.value))
    }.toSet

    // Get the blank nodes representing cardinalities.

    val restrictionBlankNodeIDs: Set[BlankNodeLiteralV2] = subClassOfObjects.collect {
      case blankNodeLiteral: BlankNodeLiteralV2 => blankNodeLiteral
    }.toSet

    val directCardinalities: Map[PropertyRef, KnoraCardinalityInfo] = restrictionBlankNodeIDs.map { blankNodeID =>
      val blankNode = byProperty(
        statements.getOrElse(
          BlankNodeSubjectV2(blankNodeID.value),
          throw InconsistentRepositoryDataException(
            s"Blank node '${blankNodeID.value}' not found in construct query result",
          ),
        ),
      )

      val blankNodeTypeObjs: Seq[LiteralV2] = blankNode.getOrElse(
        KnownIris.Rdf.Type,
        throw InconsistentRepositoryDataException(s"Blank node '${blankNodeID.value}' has no rdf:type"),
      )

      blankNodeTypeObjs match {
        case Seq(IriLiteralV2(OntologyConstants.Owl.Restriction)) => ()
        case _                                                    =>
          throw InconsistentRepositoryDataException(s"Blank node '${blankNodeID.value}' is not an owl:Restriction")
      }

      val onPropertyObjs: Seq[LiteralV2] = blankNode.getOrElse(
        KnownIris.Owl.OnProperty,
        throw InconsistentRepositoryDataException(s"Blank node '${blankNodeID.value}' has no owl:onProperty"),
      )

      val propertyIri: PropertyRef = onPropertyObjs match {
        case Seq(propertyIri: IriLiteralV2) => orInconsistent(PropertyRef.from(propertyIri.value))
        case other                          => throw InconsistentRepositoryDataException(s"Invalid object for owl:onProperty: $other")
      }

      val owlCardinalityPreds: Set[PropertyRef] = blankNode.keySet.filter { predicate =>
        OntologyConstants.Owl.cardinalityOWLRestrictions(predicate.toString)
      }

      if (owlCardinalityPreds.size != 1) {
        throw InconsistentRepositoryDataException(
          s"Expected one cardinality predicate in blank node '${blankNodeID.value}', got ${owlCardinalityPreds.size}",
        )
      }

      val owlCardinalityIri = owlCardinalityPreds.head

      val owlCardinalityValue: Int = blankNode(owlCardinalityIri) match {
        case Seq(IntLiteralV2(intVal)) => intVal
        case other                     =>
          throw InconsistentRepositoryDataException(
            s"Expected one integer object for predicate $owlCardinalityIri in blank node '${blankNodeID.value}', got $other",
          )
      }

      val guiOrder: Option[Int] = blankNode.get(KnownIris.SalsahGui.GuiOrder) match {
        case Some(Seq(IntLiteralV2(intVal))) => Some(intVal)
        case None                            => None
        case other                           =>
          throw InconsistentRepositoryDataException(
            s"Expected one integer object for predicate ${SalsahGui.GuiOrder} in blank node '${blankNodeID.value}', got $other",
          )
      }

      // salsah-gui:guiElement and salsah-gui:guiAttribute aren't allowed here.

      if (blankNode.contains(KnownIris.SalsahGui.GuiElementProp)) {
        throw InconsistentRepositoryDataException(
          s"Class $classIri contains salsah-gui:guiElement in an owl:Restriction",
        )
      }

      if (blankNode.contains(KnownIris.SalsahGui.GuiAttribute)) {
        throw InconsistentRepositoryDataException(
          s"Class $classIri contains salsah-gui:guiAttribute in an owl:Restriction",
        )
      }

      propertyIri -> owlCardinality2KnoraCardinality(
        propertyIri = propertyIri.toString,
        owlCardinality = OwlCardinalityInfo(
          owlCardinalityIri = owlCardinalityIri.toString,
          owlCardinalityValue = owlCardinalityValue,
          guiOrder = guiOrder,
        ),
      )
    }.toMap

    // Get any other predicates of the class.

    val otherPreds: Map[PropertyRef, Predicate] = getEntityPredicatesFromConstructResponse(
      classDefMap -
        KnownIris.Rdfs.SubClassOf -
        KnownIris.Owl.OneOf -
        KnownIris.Owl.EquivalentClass,
    )

    ClassDefinition(
      classIri = classIri,
      subClassOf = subClassOf,
      predicates = otherPreds,
      directCardinalities = directCardinalities,
    )
  }

  /**
   * Extracts class definitions from a SPARQL CONSTRUCT response.
   *
   * @param classIris         the IRIs of the classes to be read.
   * @param constructResponse the SPARQL CONSTRUCT response to be read.
   * @return a map of class IRIs to class definitions.
   */
  def constructResponseToClassDefinitions(
    classIris: Set[ClassIri],
    constructResponse: SparqlExtendedConstructResponse,
  ): Map[ClassIri, ClassDefinition] =
    classIris.map(classIri => classIri -> constructResponseToClassDefinition(classIri, constructResponse)).toMap

  private def byProperty(statements: Map[SmartIri, Seq[LiteralV2]]): Map[PropertyRef, Seq[LiteralV2]] =
    statements.map((predicateIri, objects) => orInconsistent(PropertyRef.from(predicateIri.toString)) -> objects)

  def getEntityIrisFromOntologyGraphs[A <: EntityIri](
    ontologyGraphs: Iterable[OntologyGraph],
    entityTypes: Set[IRI],
    makeIri: String => Either[String, A],
  ): Map[OntologyIri, Set[A]] = {
    val entityTypesAsIriLiterals = entityTypes.map(entityType => IriLiteralV2(entityType))

    ontologyGraphs.map { ontologyGraph =>
      val entityIrisInGraph: Set[A] =
        ontologyGraph.constructResponse.statements.foldLeft(Set.empty[A]) {
          case (acc, (subjectIri: IriSubjectV2, subjectStatements)) =>
            val subjectTypeLiterals: Seq[IriLiteralV2] = subjectStatements
              .getOrElse(
                SmartIris.Rdf.Type,
                throw InconsistentRepositoryDataException(s"Subject $subjectIri has no rdf:type"),
              )
              .collect { case iriLiteral: IriLiteralV2 =>
                iriLiteral
              }

            if (subjectTypeLiterals.exists(entityTypesAsIriLiterals.contains)) {
              acc + orInconsistent(makeIri(subjectIri.value))
            } else {
              acc
            }

          case (acc, _) => acc
        }

      ontologyGraph.ontologyIri -> entityIrisInGraph
    }.toMap
  }

  /**
   * Given all the `rdfs:subPropertyOf` relations between properties, calculates all the inverse relations.
   *
   * @param allSubPropertiesOfRelations all the `rdfs:subPropertyOf` relations between properties.
   * @return a map of IRIs of properties to sets of the IRIs of their subproperties.
   */
  def calculateSuperPropertiesOfRelations(
    allSubPropertiesOfRelations: Map[PropertyRef, Set[PropertyRef]],
  ): Map[PropertyRef, Set[PropertyRef]] =
    allSubPropertiesOfRelations.toVector.flatMap { case (subProp, baseProps) =>
      baseProps.map { baseProp =>
        baseProp -> subProp
      }
    }
      .groupBy(_._1)
      .map { case (baseProp, basePropAndSubProps) =>
        baseProp -> basePropAndSubProps.map(_._2).toSet
      }

  /**
   * Given all the `rdfs:subClassOf` relations between classes, calculates all the inverse relations.
   *
   * @param allSubClassOfRelations all the `rdfs:subClassOf` relations between classes.
   * @return a map of IRIs of resource classes to sets of the IRIs of their subclasses.
   */
  def calculateSuperClassOfRelations(
    allSubClassOfRelations: Map[ClassRef, Seq[ClassRef]],
  ): Map[ClassRef, Set[ClassRef]] =
    allSubClassOfRelations.toVector.flatMap { case (subClass, baseClasses) =>
      baseClasses.map { baseClass =>
        baseClass -> subClass
      }
    }
      .groupBy(_._1)
      .map { case (baseClass, baseClassAndSubClasses) =>
        baseClass -> baseClassAndSubClasses.map(_._2).toSet
      }

  /**
   * Given the triplestore's response to [[org.knora.webapi.slice.ontology.repo.GetAllOntologiesMetadataQuery]],
   * constructs a map of ontology IRIs to ontology metadata for the ontology cache.
   *
   * @param allOntologyMetadataResponse the triplestore's response to [[org.knora.webapi.slice.ontology.repo.GetAllOntologiesMetadataQuery]].
   * @return a map of ontology IRIs to ontology metadata.
   */
  def buildOntologyMetadata(
    allOntologyMetadataResponse: SparqlSelectResult,
  ): Map[OntologyIri, OntologyMetadata] =
    allOntologyMetadataResponse.results.bindings.groupBy(_.rowMap("ontologyGraph")).map {
      case (ontologyGraph: IRI, rows: Seq[VariableResultsRow]) =>
        val ontologyIri = rows.head.rowMap("ontologyIri")

        if (ontologyIri != ontologyGraph) {
          throw InconsistentRepositoryDataException(
            s"Ontology $ontologyIri must be stored in named graph $ontologyIri, but it is in $ontologyGraph",
          )
        }

        val typedOntologyIri = orInconsistent(OntologyIri.from(ontologyIri))

        val ontologyMetadataMap: Map[IRI, String] = rows.map { row =>
          val pred =
            row.rowMap.getOrElse(
              "ontologyPred",
              throw InconsistentRepositoryDataException(s"Empty predicate in ontology $ontologyIri"),
            )
          val obj = row.rowMap.getOrElse(
            "ontologyObj",
            throw InconsistentRepositoryDataException(s"Empty object for predicate $pred in ontology $ontologyIri"),
          )
          pred -> obj
        }.toMap

        val projectIri = ProjectIri.unsafeFrom(
          ontologyMetadataMap
            .getOrElse(
              OntologyConstants.KnoraBase.AttachedToProject,
              throw InconsistentRepositoryDataException(s"Ontology $ontologyIri has no knora-base:attachedToProject"),
            ),
        )

        val ontologyLabel: String =
          ontologyMetadataMap.getOrElse(OntologyConstants.Rdfs.Label, typedOntologyIri.name.value)

        val ontologyComment = ontologyMetadataMap
          .get(OntologyConstants.Rdfs.Comment)
          .map(s => NonEmptyString.unsafeFrom(s))
        val lastModificationDate: Option[Instant] = ontologyMetadataMap
          .get(OntologyConstants.KnoraBase.LastModificationDate)
          .map(instant =>
            ValuesValidator
              .xsdDateTimeStampToInstant(instant)
              .getOrElse(throw InconsistentRepositoryDataException(s"Invalid UTC instant: $instant")),
          )
        val ontologyVersion: Option[String] = ontologyMetadataMap.get(OntologyConstants.KnoraBase.OntologyVersion)

        typedOntologyIri -> OntologyMetadata(
          ontologyIri = typedOntologyIri,
          projectIri = Some(projectIri),
          label = Some(ontologyLabel),
          comment = ontologyComment,
          lastModificationDate = lastModificationDate,
          ontologyVersion = ontologyVersion,
        )
    }

  /**
   * Given the definition of a link property, returns the definition of the corresponding link value property.
   *
   * @param internalPropertyDef the definition of the the link property, in the internal schema.
   * @return the definition of the corresponding link value property.
   */
  def linkPropertyDefToLinkValuePropertyDef(
    internalPropertyDef: PropertyDefinition,
  ): PropertyDefinition = {
    val linkValuePropIri = internalPropertyDef.propertyIri.toLinkValueProperty

    val newPredicates: Map[PropertyRef, Predicate] =
      (internalPropertyDef.predicates - KnownIris.KnoraBase.ObjectClassConstraint) +
        (KnownIris.KnoraBase.ObjectClassConstraint -> Predicate(
          predicateIri = KnownIris.KnoraBase.ObjectClassConstraint,
          objects = Seq(IriObject(KnownIris.KnoraBase.LinkValue)),
        ))

    val subPropertyOf: PropertyIri = internalPropertyDef.subPropertyOf match {
      case subProps if subProps.contains(KnownIris.KnoraBase.IsPartOf) =>
        KnownIris.KnoraBase.IsPartOfValue
      case subProps if subProps.contains(KnownIris.KnoraBase.HasLinkTo) =>
        KnownIris.KnoraBase.HasLinkToValue
      case subProps if subProps.contains(KnownIris.KnoraBase.IsSegmentOf) =>
        KnownIris.KnoraBase.IsSegmentOfValue
      case subProps if subProps.contains(KnownIris.KnoraBase.IsAudioSegmentOf) =>
        KnownIris.KnoraBase.IsAudioSegmentOfValue
      case subProps if subProps.contains(KnownIris.KnoraBase.IsVideoSegmentOf) =>
        KnownIris.KnoraBase.IsVideoSegmentOfValue
      case subProps if subProps.size == 1 => // if subPropertyOf is neither isPartOf nor HasLinkTo it inherits from a custom link property
        internalPropertyDef.subPropertyOf.head match {
          case superProperty: PropertyIri => superProperty.toLinkValueProperty
          case superProperty: ExternalIri =>
            throw BadRequestException(
              s"Can't create link value property ${linkValuePropIri.shortName} from ${superProperty.shortName}",
            )
        }
      case _ =>
        throw BadRequestException(
          s"Can't create link value property ${linkValuePropIri.shortName}. Probably because it has several super properties.",
        )
    }

    internalPropertyDef.copy(
      propertyIri = linkValuePropIri,
      predicates = newPredicates,
      subPropertyOf = Set(subPropertyOf),
    )
  }

  /**
   * Checks whether a property is a subproperty of `knora-base:hasLinkTo`.
   *
   * @param propertyRef the property IRI.
   * @param cacheData   the ontology cache.
   * @return `true` if the property is a subproperty of `knora-base:hasLinkTo`.
   */
  def isLinkProp(propertyRef: PropertyRef, cacheData: OntologyCacheData): Boolean =
    findProperty(propertyRef, cacheData).exists(_.isLinkProp)

  /**
   * Checks whether a property is a subproperty of `knora-base:hasLinkToValue`.
   *
   * @param propertyRef the property IRI.
   * @param cacheData   the ontology cache.
   * @return `true` if the property is a subproperty of `knora-base:hasLinkToValue`.
   */
  def isLinkValueProp(propertyRef: PropertyRef, cacheData: OntologyCacheData): Boolean =
    findProperty(propertyRef, cacheData).exists(_.isLinkValueProp)

  /**
   * Checks whether a property is a subproperty of `knora-base:hasFileValue`.
   *
   * @param propertyRef the property IRI.
   * @param cacheData   the ontology cache.
   * @return `true` if the property is a subproperty of `knora-base:hasFileValue`.
   */
  def isFileValueProp(propertyRef: PropertyRef, cacheData: OntologyCacheData): Boolean =
    findProperty(propertyRef, cacheData).exists(_.isFileValueProp)

  /**
   * Checks for invalid cardinalities on boolean properties.
   *
   * @param classIri            the class IRI.
   * @param directCardinalities the cardinalities directly defined on the class.
   * @param allPropertyDefs     all property definitions.
   */
  private def checkForInvalidBooleanCardinalities(
    classIri: ClassIri,
    directCardinalities: Map[PropertyRef, KnoraCardinalityInfo],
    allPropertyDefs: Map[PropertyRef, PropertyDefinition],
    errorFun: String => Nothing,
  ): Unit = {
    // A cardinality on a property with a boolean object must be 1 or 0-1.

    val invalidCardinalitiesOnBooleanProps: Set[PropertyRef] = directCardinalities.filter {
      case (propertyIri, knoraCardinalityInfo) =>
        val propertyObjectClassConstraint = allPropertyDefs(propertyIri)
          .firstClass(KnownIris.KnoraBase.ObjectClassConstraint)
          .getOrElse(
            errorFun(s"Property ${propertyIri.shortName} has no ${KnownIris.KnoraBase.ObjectClassConstraint.shortName}"),
          )

        propertyObjectClassConstraint == KnownIris.KnoraBase.BooleanValue &&
        !(knoraCardinalityInfo.cardinality == ExactlyOne || knoraCardinalityInfo.cardinality == ZeroOrOne)
    }.keySet

    if (invalidCardinalitiesOnBooleanProps.nonEmpty) {
      errorFun(
        s"Class ${classIri.shortName} has one or more invalid cardinalities on boolean properties: ${invalidCardinalitiesOnBooleanProps
            .map(_.shortName)
            .mkString(", ")}",
      )
    }
  }

  /**
   * Given a set of property IRIs, determines whether the set contains a property P and a subproperty of P.
   *
   * @param propertyIris           the set of property IRIs.
   * @param subPropertyOfRelations all the subproperty relations in the triplestore.
   * @return a property and its subproperty, if found.
   */
  private def findPropertyAndSubproperty(
    propertyIris: Set[PropertyRef],
    subPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
  ): Option[(PropertyRef, PropertyRef)] =
    propertyIris.flatMap { propertyIri =>
      val maybeBasePropertyIri: Option[PropertyRef] = (propertyIris - propertyIri).find { otherPropertyIri =>
        subPropertyOfRelations.get(propertyIri).exists { baseProperties =>
          baseProperties.contains(otherPropertyIri)
        }
      }

      maybeBasePropertyIri.map { basePropertyIri =>
        (basePropertyIri, propertyIri)
      }
    }.headOption

  /**
   * Checks that a class is a subclass of all the classes that are subject class constraints of the Knora resource properties in its cardinalities.
   *
   * @param internalClassDef                     the class definition.
   * @param allBaseClassIris                     the IRIs of all the class's base classes.
   * @param allClassCardinalityKnoraPropertyDefs the definitions of all the Knora resource properties on which the class has cardinalities (whether directly defined
   *                                             or inherited).
   * @param errorFun                             a function that throws an exception. It will be called with an error message argument if the cardinalities are invalid.
   */
  private def checkSubjectClassConstraintsViaCardinalities(
    internalClassDef: ClassDefinition,
    allBaseClassIris: Set[ClassRef],
    allClassCardinalityKnoraPropertyDefs: Map[PropertyRef, PropertyDefinition],
    errorFun: String => Nothing,
  ): Unit =
    allClassCardinalityKnoraPropertyDefs.foreach { case (propertyIri, propertyDef) =>
      propertyDef.predicates.get(KnownIris.KnoraBase.SubjectClassConstraint) match {
        case Some(subjectClassConstraintPred) =>
          val subjectClassConstraint = subjectClassConstraintPred.singleClass.getOrElse(
            throw InconsistentRepositoryDataException(
              s"Property $propertyIri has an invalid object for ${OntologyConstants.KnoraBase.SubjectClassConstraint}",
            ),
          )

          if (!allBaseClassIris.contains(subjectClassConstraint)) {
            val hasOrWouldInherit = if (internalClassDef.directCardinalities.contains(propertyIri)) {
              "has"
            } else {
              "would inherit"
            }

            errorFun(
              s"Class ${internalClassDef.classIri.shortName} $hasOrWouldInherit a cardinality for property ${propertyIri.shortName}, but is not a subclass of that property's ${KnownIris.KnoraBase.SubjectClassConstraint.shortName}, ${subjectClassConstraint.shortName}",
            )
          }

        case None => ()
      }
    }

  /**
   * Before creating a new class or adding cardinalities to an existing class, checks the validity of the
   * cardinalities directly defined on the class. Adds link value properties for the corresponding
   * link properties.
   *
   * @param internalClassDef        the internal definition of the class.
   * @param allBaseClassIris        the IRIs of all the class's base classes, including the class itself.
   * @param cacheData               the ontology cache.
   * @param existingLinkPropsToKeep the link properties that are already defined on the class and that
   *                                will be kept after the update.
   * @return A Validation containing either a Throwable or the updated class definition, and the cardinalities resulting from inheritance.
   */
  def checkCardinalitiesBeforeAddingAndIfNecessaryAddLinkValueProperties(
    internalClassDef: ClassDefinition,
    allBaseClassIris: Set[ClassRef],
    cacheData: OntologyCacheData,
    existingLinkPropsToKeep: Set[PropertyIri] = Set.empty,
  ): Validation[Throwable, (ClassDefinition, Map[PropertyRef, KnoraCardinalityInfo])] = {
    for {
      // If the class has cardinalities, check that the properties are already defined as Knora properties.
      propertyDefsForDirectCardinalities <- {
        Validation
          .validateAll(internalClassDef.directCardinalities.keySet.map { propertyIri =>
            if (
              propertyIri.toString == OntologyConstants.KnoraBase.ResourceProperty || propertyIri.toString == OntologyConstants.KnoraBase.HasValue
            )
              Validation.fail(
                BadRequestException(
                  s"Invalid property for cardinality: ${propertyIri.shortName} - must not use this built-in property directly.",
                ),
              )
            else
              findProperty(propertyIri, cacheData).filter(_.isResourceProp) match {
                case Some(propertyInfo) => Validation.succeed(propertyInfo)
                case None               =>
                  Validation.fail(
                    NotFoundException(
                      s"Invalid property for cardinality: ${propertyIri.shortName} - not found in ontology cache.",
                    ),
                  )
              }
          }.toList)
          .map(_.toSet)
      }

      existingLinkValuePropsToKeep          = existingLinkPropsToKeep.map(_.toLinkValueProperty)
      newLinkPropsInClass: Set[PropertyIri] = propertyDefsForDirectCardinalities
                                                .filter(_.isLinkProp)
                                                .map(_.definition.propertyIri) -- existingLinkPropsToKeep
      newLinkValuePropsInClass: Set[PropertyIri] = propertyDefsForDirectCardinalities
                                                     .filter(_.isLinkValueProp)
                                                     .map(_.definition.propertyIri) -- existingLinkValuePropsToKeep

      // Don't allow link value prop cardinalities to be included in the request.
      _ <- if (newLinkValuePropsInClass.nonEmpty) {
             Validation.fail(
               BadRequestException(
                 s"In class ${internalClassDef.classIri.shortName}, cardinalities have been submitted for one or more link value properties: ${newLinkValuePropsInClass
                     .map(_.shortName)
                     .mkString(", ")}. Just submit the link properties, and the link value properties will be included automatically.",
               ),
             )
           } else {
             Validation.succeed(())
           }

      // Add a link value prop cardinality for each new link prop cardinality.

      linkValuePropCardinalitiesToAdd <-
        Validation.fromTry(Try(newLinkPropsInClass.map { linkPropIri =>
          val linkValuePropIri = linkPropIri.toLinkValueProperty

          // Ensure that the link value prop exists.
          cacheData
            .ontologies(linkValuePropIri.ontologyIri)
            .properties
            .getOrElse(
              linkValuePropIri,
              throw NotFoundException(s"Link value property ${linkValuePropIri.shortName} not found"),
            )

          linkValuePropIri -> internalClassDef.directCardinalities(linkPropIri)
        }.toMap))

      classDefWithAddedLinkValueProps: ClassDefinition =
        internalClassDef.copy(
          directCardinalities = internalClassDef.directCardinalities ++ linkValuePropCardinalitiesToAdd,
        )

      // Determine the strictest cardinality the class inherits. If the ontology of the base class can't be found, it's assumed to be an external ontology (p.ex. foaf).

      cardinalitiesAvailableToInherit: Map[PropertyRef, KnoraCardinalityInfo] =
        getStrictestCardinalitiesFromClasses(classDefWithAddedLinkValueProps.subClassOf, cacheData)

      // Check that the cardinalities directly defined on the class are compatible with any inheritable
      // cardinalities, and let directly-defined cardinalities override cardinalities in base classes.

      cardinalitiesForClassWithInheritance <-
        Validation.fromTry(
          Try(
            overrideCardinalities(
              classIri = internalClassDef.classIri,
              thisClassCardinalities = classDefWithAddedLinkValueProps.directCardinalities,
              inheritableCardinalities = cardinalitiesAvailableToInherit,
              allSubPropertyOfRelations = cacheData.subPropertyOfRelations,
              errorFun = { msg => throw BadRequestException(msg) },
            ),
          ),
        )

      // Check that the class is a subclass of all the classes that are subject class constraints of the Knora resource properties in its cardinalities.

      knoraResourcePropertyInfosInCardinalities =
        cardinalitiesForClassWithInheritance.keys.toSeq.flatMap(findProperty(_, cacheData)).filter(_.isResourceProp)

      allClassCardinalityKnoraPropertyDefs: Map[PropertyRef, PropertyDefinition] =
        knoraResourcePropertyInfosInCardinalities.map(it => it.propertyIri -> it.definition).toMap

      _ <- Validation.fromTry(
             Try(
               checkSubjectClassConstraintsViaCardinalities(
                 internalClassDef = classDefWithAddedLinkValueProps,
                 allBaseClassIris = allBaseClassIris,
                 allClassCardinalityKnoraPropertyDefs = allClassCardinalityKnoraPropertyDefs,
                 errorFun = { msg => throw BadRequestException(msg) },
               ),
             ),
           )

      // It cannot have cardinalities both on property P and on a subproperty of P.

      _ <- findPropertyAndSubproperty(
             propertyIris = cardinalitiesForClassWithInheritance.keySet,
             subPropertyOfRelations = cacheData.subPropertyOfRelations,
           ) match {
             case Some((basePropertyIri, propertyIri)) =>
               Validation.fail(
                 BadRequestException(
                   s"Class ${classDefWithAddedLinkValueProps.classIri.shortName} has a cardinality on property ${basePropertyIri.shortName} and on its subproperty ${propertyIri.shortName}",
                 ),
               )

             case None => Validation.succeed(())
           }

      // Check for invalid cardinalities on boolean properties.
      _ <- Validation.fromTry(
             Try(
               checkForInvalidBooleanCardinalities(
                 classIri = internalClassDef.classIri,
                 directCardinalities = internalClassDef.directCardinalities,
                 allPropertyDefs = cacheData.allPropertyDefs,
                 errorFun = { msg => throw BadRequestException(msg) },
               ),
             ),
           )
    } yield (classDefWithAddedLinkValueProps, cardinalitiesForClassWithInheritance)
  }

  /**
   * Given a set of class IRIs, determines the strictest cardinality for each referenced property. It is possible that the strictest
   * cardinality is stricter than all the used ones.
   * This method is used to check if an inherited property of a class uses a cardinality that is compatible with the cardinalities
   * of the class' super class.
   *
   * @param classes the set of class IRIs.
   * @param cache   the ontology cache data. It is needed to get the class definitions from the cache
   * @return a map with the property IRIs and their respective cardinality definitions
   */
  def getStrictestCardinalitiesFromClasses(
    classes: Set[ClassRef],
    cache: OntologyCacheData,
  ): Map[PropertyRef, KnoraCardinalityInfo] = {
    def findCardinalitiesForClass(classRef: ClassRef): Map[PropertyRef, KnoraCardinalityInfo] = classRef match {
      case classIri: ClassIri =>
        cache.ontologies
          .get(classIri.ontologyIri)
          .flatMap(_.classes.get(classIri))
          .map(_.allCardinalities)
          .getOrElse(Map.empty)
      case _: ExternalIri => Map.empty
    }

    classes.foldLeft(Map.empty[PropertyRef, KnoraCardinalityInfo]) { (acc, classIri) =>
      val additionalCardinalities = findCardinalitiesForClass(classIri).flatMap { case (iri, next) =>
        acc.get(iri) match {
          case Some(previous) =>
            val intersectionCardinality = previous.cardinality.getIntersection(next.cardinality)
            intersectionCardinality.map(it => (iri, KnoraCardinalityInfo(it, previous.guiOrder)))
          case _ => Some(iri, next)
        }
      }
      acc ++ additionalCardinalities
    }
  }

  /**
   * Given the cardinalities directly defined on a given class, and the cardinalities that it could inherit (directly
   * or indirectly) from its base classes, combines the two, filtering out the base class cardinalities ones that are overridden
   * by cardinalities defined directly on the given class. Checks that if a directly defined cardinality overrides an inheritable one,
   * the directly defined one is at least as restrictive as the inheritable one.
   *
   * @param classIri                  the class IRI.
   * @param thisClassCardinalities    the cardinalities directly defined on a given resource class.
   * @param inheritableCardinalities  the cardinalities that the given resource class could inherit from its base classes.
   * @param allSubPropertyOfRelations a map in which each property IRI points to the full set of its base properties.
   * @param errorFun                  a function that throws an exception. It will be called with an error message argument if the cardinalities are invalid.
   * @return a map in which each key is the IRI of a property that has a cardinality in the resource class (or that it inherits
   *         from its base classes), and each value is the cardinality on the property.
   */
  def overrideCardinalities(
    classIri: ClassRef,
    thisClassCardinalities: Map[PropertyRef, KnoraCardinalityInfo],
    inheritableCardinalities: Map[PropertyRef, KnoraCardinalityInfo],
    allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
    errorFun: String => Nothing,
  ): Map[PropertyRef, KnoraCardinalityInfo] = {
    // A map of directly defined properties to the base class properties they can override.
    val overrides: Map[PropertyRef, Set[PropertyRef]] = thisClassCardinalities.map {
      case (thisClassProp, thisClassCardinality) =>
        // For each directly defined cardinality, get its base properties, if available.
        // If the class has a cardinality for a non-Knora property like rdfs:label (which can happen only
        // if it's a built-in class), we won't have any information about the base properties of that property.
        val basePropsOfThisClassProp: Set[PropertyRef] =
          allSubPropertyOfRelations.getOrElse(thisClassProp, Set.empty[PropertyRef])

        val overriddenBaseProps: Set[PropertyRef] = inheritableCardinalities.foldLeft(Set.empty[PropertyRef]) {
          case (acc, (baseClassProp, baseClassCardinality)) =>
            // Can the directly defined cardinality override the inheritable one?
            if (thisClassProp == baseClassProp || basePropsOfThisClassProp.contains(baseClassProp)) {
              // Yes. Is the directly defined one at least as restrictive as the inheritable one?

              if (thisClassCardinality.cardinality.isNotIncludedIn(baseClassCardinality.cardinality)) {
                // No. Throw an exception.
                errorFun(
                  s"In class ${classIri.shortName}, the directly defined cardinality '${thisClassCardinality.cardinality.toString}' on ${thisClassProp.shortName} is not compatible with the inherited or allowed cardinality '${baseClassCardinality.cardinality.toString}' on ${baseClassProp.shortName}, because it is less restrictive",
                )
              } else {
                // Yes. Filter out the inheritable one, because the directly defined one overrides it.
                acc + baseClassProp
              }
            } else {
              // No. Let the class inherit the inheritable cardinality.
              acc
            }
        }

        thisClassProp -> overriddenBaseProps
    }

    // A map of base class properties to the directly defined properties that can override them.
    val reverseOverrides: Map[PropertyRef, Set[PropertyRef]] = overrides.toVector.flatMap {
      // Unpack the sets to make an association list.
      case (thisClassProp, baseClassProps) =>
        baseClassProps.map(baseClassProp => thisClassProp -> baseClassProp)
    }.map {
      // Reverse the direction of the association list.
      case (thisClassProp, baseClassProp) =>
        baseClassProp -> thisClassProp
    }.groupBy {
      // Group by base class prop to make a map.
      case (baseClassProp, _) => baseClassProp
    }.map {
      // Make sets of directly defined props.
      case (baseClassProp, thisClassProps) =>
        baseClassProp -> thisClassProps.map { case (_, thisClassProp) =>
          thisClassProp
        }.toSet
    }

    // Are there any base class properties that are overridden by more than one directly defined property,
    // and do any of those base properties have cardinalities that could cause conflicts between the cardinalities
    // on the directly defined cardinalities?
    reverseOverrides.foreach { case (baseClassProp, thisClassProps) =>
      if (thisClassProps.size > 1) {
        val overriddenCardinality: KnoraCardinalityInfo = inheritableCardinalities(baseClassProp)

        if (overriddenCardinality.cardinality == ExactlyOne || overriddenCardinality.cardinality == ZeroOrOne) {
          errorFun(
            s"In class ${classIri.shortName}, there is more than one cardinality that would override the inherited cardinality $overriddenCardinality on ${baseClassProp.shortName}",
          )
        }
      }
    }

    thisClassCardinalities ++ inheritableCardinalities.filterNot { case (basePropIri, _) =>
      reverseOverrides.contains(basePropIri)
    }
  }

  /**
   * Checks whether a class IRI refers to a Knora internal resource class.
   *
   * @param classRef the class IRI.
   * @return `true` if the class IRI refers to a Knora resource class, or `false` if the class
   *         does not exist or is not a Knora internal resource class.
   */
  def isResourceClass(classRef: ClassRef, cacheData: OntologyCacheData): Boolean = classRef match {
    case classIri: ClassIri =>
      cacheData.ontologies(classIri.ontologyIri).classes.get(classIri).exists(_.isResourceClass)
    case _: ExternalIri => false
  }

  def findProperty(propertyRef: PropertyRef, cacheData: OntologyCacheData): Option[PropertyInfo] =
    propertyRef match {
      case propertyIri: PropertyIri => cacheData.ontologies(propertyIri.ontologyIri).properties.get(propertyIri)
      case _: ExternalIri           => None
    }

  /**
   * Checks whether a property is a subproperty of `knora-base:resourceProperty`.
   *
   * @param propertyRef the property IRI.
   * @param cacheData   the ontology cache.
   * @return `true` if the property is a subproperty of `knora-base:resourceProperty`.
   */
  def isKnoraResourceProperty(propertyRef: PropertyRef, cacheData: OntologyCacheData): Boolean =
    findProperty(propertyRef, cacheData).exists(_.isResourceProp)

  /**
   * Represents the contents of a named graph representing an ontology.
   *
   * @param ontologyIri       the ontology IRI, which is also the IRI of the named graph.
   * @param constructResponse the triplestore's response to a CONSTRUCT query that gets the contents of the named graph.
   */
  case class OntologyGraph(ontologyIri: OntologyIri, constructResponse: SparqlExtendedConstructResponse)

  /**
   * Extracts property definitions from a SPARQL CONSTRUCT response.
   *
   * @param propertyIris      the IRIs of the properties to be read.
   * @param constructResponse the SPARQL construct response to be read.
   * @return a map of property IRIs to property definitions.
   */
  def constructResponseToPropertyDefinitions(
    propertyIris: Set[PropertyIri],
    constructResponse: SparqlExtendedConstructResponse,
  ): Map[PropertyIri, PropertyDefinition] =
    propertyIris.map { propertyIri =>
      propertyIri -> OntologyHelpers.constructResponseToPropertyDefinition(
        propertyIri = propertyIri,
        constructResponse = constructResponse,
      )
    }.toMap

  /**
   * Converts a SPARQL CONSTRUCT response to a [[PropertyDefinition]].
   *
   * @param propertyIri       the IRI of the property to be read.
   * @param constructResponse the SPARQL CONSTRUCT response to be read.
   * @return a [[PropertyDefinition]] representing a property definition.
   */
  def constructResponseToPropertyDefinition(
    propertyIri: PropertyIri,
    constructResponse: SparqlExtendedConstructResponse,
  ): PropertyDefinition = {
    val statements = constructResponse.statements

    // Get the statements whose subject is the property.
    val propertyDefMap = byProperty(statements(IriSubjectV2(propertyIri.toString)))

    val subPropertyOf: Set[PropertyRef] = propertyDefMap.get(KnownIris.Rdfs.SubPropertyOf) match {
      case Some(baseProperties) =>
        baseProperties.map {
          case iriLiteral: IriLiteralV2 => orInconsistent(PropertyRef.from(iriLiteral.value))
          case other                    => throw InconsistentRepositoryDataException(s"Unexpected object for rdfs:subPropertyOf: $other")
        }.toSet

      case None => Set.empty
    }

    val otherPreds: Map[PropertyRef, Predicate] = OntologyHelpers.getEntityPredicatesFromConstructResponse(
      propertyDefMap - KnownIris.Rdfs.SubPropertyOf,
    )

    // salsah-gui:guiOrder isn't allowed here.
    if (otherPreds.contains(KnownIris.SalsahGui.GuiOrder)) {
      throw InconsistentRepositoryDataException(s"Property $propertyIri contains salsah-gui:guiOrder")
    }

    val propertyDef = PropertyDefinition(
      propertyIri = propertyIri,
      subPropertyOf = subPropertyOf,
      predicates = otherPreds,
    )

    if (!propertyIri.isBuiltIn && propertyDef.rdfTypes.exists(_ == KnownIris.Owl.TransitiveProperty)) {
      throw InconsistentRepositoryDataException(
        s"Project-specific property $propertyIri cannot be an owl:TransitiveProperty",
      )
    }

    propertyDef
  }

  /**
   * Given a class loaded from the triplestore, recursively adds its inherited cardinalities to the cardinalities it defines
   * directly. A cardinality for a subproperty in a subclass overrides a cardinality for a base property in
   * a base class.
   *
   * @param classIri                  the IRI of the class whose properties are to be computed.
   * @param directSubClassOfRelations a map of the direct `rdfs:subClassOf` relations defined on each class.
   * @param allSubPropertyOfRelations a map in which each property IRI points to the full set of its base properties.
   * @param directClassCardinalities  a map of the cardinalities defined directly on each class.
   * @return a map in which each key is the IRI of a property that has a cardinality in the class (or that it inherits
   *         from its base classes), and each value is the cardinality on the property.
   */
  def inheritCardinalitiesInLoadedClass(
    classIri: ClassRef,
    directSubClassOfRelations: Map[ClassRef, Set[ClassRef]],
    allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]],
    directClassCardinalities: Map[ClassRef, Map[PropertyRef, KnoraCardinalityInfo]],
  ): Map[PropertyRef, KnoraCardinalityInfo] = {
    // Recursively get properties that are available to inherit from base classes. If we have no information about
    // a class, that could mean that it isn't a subclass of knora-base:Resource (e.g. it's something like
    // foaf:Person), in which case we assume that it has no base classes.
    val cardinalitiesAvailableToInherit: Map[PropertyRef, KnoraCardinalityInfo] = directSubClassOfRelations
      .getOrElse(classIri, Set.empty[ClassRef])
      .foldLeft(Map.empty[PropertyRef, KnoraCardinalityInfo]) { case (acc, baseClass) =>
        acc ++ inheritCardinalitiesInLoadedClass(
          classIri = baseClass,
          directSubClassOfRelations = directSubClassOfRelations,
          allSubPropertyOfRelations = allSubPropertyOfRelations,
          directClassCardinalities = directClassCardinalities,
        )
      }

    // Get the properties that have cardinalities defined directly on this class. Again, if we have no information
    // about a class, we assume that it has no cardinalities.
    val thisClassCardinalities: Map[PropertyRef, KnoraCardinalityInfo] =
      directClassCardinalities.getOrElse(classIri, Map.empty[PropertyRef, KnoraCardinalityInfo])

    // Combine the cardinalities defined directly on this class with the ones that are available to inherit.
    OntologyHelpers.overrideCardinalities(
      classIri = classIri,
      thisClassCardinalities = thisClassCardinalities,
      inheritableCardinalities = cardinalitiesAvailableToInherit,
      allSubPropertyOfRelations = allSubPropertyOfRelations,
      (msg: String) => throw InconsistentRepositoryDataException(msg),
    )
  }

  /**
   * Reads OWL named individuals from a SPARQL CONSTRUCT response.
   *
   * @param individualIris    the IRIs of the named individuals to be read.
   * @param constructResponse the SPARQL CONSTRUCT response.
   * @return a map of individual IRIs to named individuals.
   */
  def constructResponseToIndividuals(
    individualIris: Set[IndividualIri],
    constructResponse: SparqlExtendedConstructResponse,
  ): Map[IndividualIri, IndividualDefinition] =
    individualIris.map { individualIri =>
      individualIri -> constructResponseToIndividual(
        individualIri = individualIri,
        constructResponse = constructResponse,
      )
    }.toMap

  /**
   * Reads an OWL named individual from a SPARQL CONSTRUCT response.
   *
   * @param individualIri     the IRI of the individual to be read.
   * @param constructResponse the SPARQL CONSTRUCT response.
   * @return an [[IndividualDefinition]] representing the named individual.
   */
  private def constructResponseToIndividual(
    individualIri: IndividualIri,
    constructResponse: SparqlExtendedConstructResponse,
  ): IndividualDefinition = {
    val statements = constructResponse.statements

    // Get the statements whose subject is the individual.
    val individualMap = byProperty(statements(IriSubjectV2(individualIri.toString)))

    val predicates: Map[PropertyRef, Predicate] =
      OntologyHelpers.getEntityPredicatesFromConstructResponse(individualMap)

    IndividualDefinition(
      individualIri = individualIri,
      predicates = predicates,
    )
  }
}
