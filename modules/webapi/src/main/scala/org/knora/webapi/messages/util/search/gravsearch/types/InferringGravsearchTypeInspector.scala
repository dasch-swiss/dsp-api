/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.types

import zio.Task
import zio.ZIO
import zio.ZLayer

import scala.annotation.tailrec
import scala.language.strictEquality
import scala.util.matching.Regex

import dsp.errors.AssertionException
import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ApiRef
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.ontology.api.ApiClass
import org.knora.webapi.slice.ontology.api.ApiEntities
import org.knora.webapi.slice.ontology.api.ApiEntityService
import org.knora.webapi.slice.ontology.api.ApiProperty
import org.knora.webapi.slice.ontology.api.ApiVocabulary
import org.knora.webapi.slice.ontology.repo.service.OntologyCache
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri

/**
 * A Gravsearch type inspector that infers types, relying on information from the relevant ontologies.
 */
final class InferringGravsearchTypeInspector(
  apiEntityService: ApiEntityService,
  ontologyCache: OntologyCache,
  queryTraverser: QueryTraverser,
) {

  // The maximum number of type inference iterations.
  private val MAX_ITERATIONS = 50

  /**
   * Represents an inference rule in a pipeline. Each rule in the pipeline tries to determine type information
   * about a typeable entity, then calls the next rule in the pipeline.
   *
   * @param nextRule the next rule in the pipeline.
   */
  private abstract class InferenceRule(protected val nextRule: Option[InferenceRule]) {

    /**
     * Attempts to determine the type of a single entity. Each implementation must end by calling
     * `runNextRule`.
     *
     * @param entityToType       the entity whose type needs to be determined.
     * @param intermediateResult the current intermediate type inference result.
     * @param entityInfo         information about Knora ontology entities mentioned in the Gravsearch query.
     * @param usageIndex         an index of entity usage in the query.
     * @return the types that the rule inferred for the entity, or an empty set if no type could be determined.
     */
    def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult

    /**
     * Runs the next rule in the pipeline.
     *
     * @param entityToType       the entity whose type needs to be determined.
     * @param intermediateResult this rule's intermediate result.
     * @param entityInfo         information about Knora ontology entities mentioned in the Gravsearch query.
     * @param usageIndex         an index of entity usage in the query.
     * @return the types that the rule inferred for the entity, or an empty set if no type could be determined.
     */
    protected def runNextRule(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult =
      // Is there another rule in the pipeline?
      nextRule match {
        case Some(rule) =>
          // Yes. Run that rule.
          rule.infer(
            entityToType = entityToType,
            intermediateResult = intermediateResult,
            entityInfo = entityInfo,
            usageIndex = usageIndex,
          )

        case None =>
          // No. Return the result we have.
          intermediateResult
      }
  }

  /**
   * Infers the type of an entity if there is an `rdf:type` statement about it.
   */
  private class InferTypeOfSubjectOfRdfTypePredicate(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {

      // Has this entity been used as a subject?
      val inferredTypes: Set[GravsearchEntityTypeInfo] = usageIndex.subjectIndex.get(entityToType) match {
        case Some(statements) =>
          // Yes. If it's been used with the predicate rdf:type with an IRI object, collect those objects.
          val rdfTypes: Set[QueryIri] = statements.collect {
            case StatementPattern(_, IriRef(predIri, _), IriRef(objIri, _))
                if predIri.value == OntologyConstants.Rdf.Type =>
              objIri
          }

          rdfTypes.flatMap { rdfType =>
            // Is this type a Knora entity?
            rdfType match {
              case entity: QueriedEntity =>
                // Yes. Has the ontology responder provided a class definition for it?
                entityInfo.classes.get(entity.apiIri) match {
                  case Some(classDef) =>
                    // Yes. Is it a resource class?
                    if (classDef.isResourceClass) {
                      // Yes. Use that class as the inferred type.
                      val inferredType = NonPropertyTypeInfo(classDef.iri, isResourceType = true)
                      Some(inferredType)
                    } else if (classDef.isStandoffClass) {
                      val inferredType =
                        NonPropertyTypeInfo(classDef.iri, isStandoffTagType = true)
                      Some(inferredType)
                    } else {

                      // It's not a resource class or standoff class. Is it valid in a type inspection result?
                      if (GravsearchTypeInspectionUtil.GravsearchValueTypeIris.contains(entity.value)) {
                        // Yes. Return it.
                        val inferredType = NonPropertyTypeInfo(entity.apiIri, isValueType = true)
                        Some(inferredType)
                      } else {
                        // No. This must mean it's not allowed in Gravsearch queries.
                        throw GravsearchException(s"Type not allowed in Gravsearch queries: $entityToType")
                      }
                    }

                  case None =>
                    // The ontology responder hasn't provided a definition of this class.
                    // This should have caused an error earlier from the ontology responder.
                    throw AssertionException(s"No information found about class ${IriRef(rdfType).toString}")
                }
              case externalIri: ExternalIri
                  if GravsearchTypeInspectionUtil.GravsearchValueTypeIris.contains(externalIri.value) =>
                // This isn't a Knora entity. If it's valid in a type inspection result, return it.

                val inferredType = NonPropertyTypeInfo(externalIri, isValueType = true)
                Some(inferredType)
              case _: ExternalIri | _: DataIri => None
            }
          }

        case None =>
          // This entity hasn't been used as a subject, so this rule isn't relevant.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, inferredTypes),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers the `knora-api:objectType` of a property if the property's IRI is used as a predicate.
   */
  private class InferTypeOfPropertyFromItsIri(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {

      // Is this entity an IRI?
      val inferredTypes: Set[GravsearchEntityTypeInfo] = entityToType match {
        case TypeableIri(entity: QueriedEntity) =>
          // Yes. Is it a Knora property IRI?
          if (usageIndex.knoraPropertyIris.contains(entity.apiIri)) {
            // Yes. Has the ontology responder provided information about it?
            entityInfo.properties.get(entity.apiIri) match {
              case Some(readPropertyInfo: ApiProperty) =>
                // Yes. Try to infer its knora-api:objectType from the provided information.
                val inferredObjectTypes: Set[GravsearchEntityTypeInfo] = InferenceRuleUtil
                  .readPropertyInfoToObjectType(readPropertyInfo, entityInfo, usageIndex.querySchema)
                  .toSet
                inferredObjectTypes

              case None =>
                // The ontology responder hasn't provided a definition of this property. This should have caused
                // an error earlier from the ontology responder.
                throw AssertionException(s"No information found about property $entity")
            }
          } else {
            // The IRI isn't a Knora property IRI, so this rule isn't relevant.
            Set.empty[GravsearchEntityTypeInfo]
          }

        case _ =>
          // This entity isn't an IRI, so this rule isn't relevant.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, inferredTypes),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers an entity's type if the entity is used as the object of a statement and the predicate's
   * `knora-api:objectType` is known.
   */
  private class InferTypeOfObjectFromPredicate(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {
      // for standoff links it is necessary to refine the determined types first. TODO: why in this rule and not in all rules?
      val updatedIntermediateResult: IntermediateTypeInspectionResult = refineDeterminedTypes(
        intermediateResult = intermediateResult,
        entityInfo = entityInfo,
      )

      /**
       * Performs the inference for this rule on a set of statements.
       */
      def inferFromStatements(statements: Set[StatementPattern[QueryIri]]): Set[GravsearchEntityTypeInfo] =
        statements.flatMap { statement =>
          // Is the predicate typeable?
          GravsearchTypeInspectionUtil.maybeTypeableEntity(statement.pred) match {
            case Some(typeablePred: TypeableEntity) =>
              // Yes. Do we have its types?
              updatedIntermediateResult.entities.get(typeablePred) match {
                case Some(entityTypes: Set[GravsearchEntityTypeInfo]) =>
                  // Yes. Use the knora-api:objectType of each PropertyTypeInfo.
                  entityTypes.flatMap {
                    case propertyTypeInfo: PropertyTypeInfo =>
                      val inferredType: GravsearchEntityTypeInfo = propertyTypeInfo.toNonPropertyTypeInfo
                      Some(inferredType)
                    case _ =>
                      None
                  }

                case _ =>
                  // We don't have the predicate's type.
                  Set.empty[GravsearchEntityTypeInfo]
              }
            case None =>
              // The predicate isn't typeable.
              Set.empty[GravsearchEntityTypeInfo]
          }
        }

      // Has this entity been used as the object of one or more statements?
      usageIndex.objectIndex.get(entityToType) match {
        case Some(statements: Set[StatementPattern[QueryIri]]) =>
          // Yes. Try to infer type information from the predicate of each of those statements.
          // To keep track of which types are inferred from IRIs representing properties, and which ones
          // are inferred from variables representing properties, partition the statements into ones whose
          // predicates are IRIs and ones whose predicates are variables.

          val (statementsWithPropertyIris, statementsWithVariablesAsPredicates) = statements.partition { statement =>
            statement.pred match {
              case _: IriRef[QueryIri] => true
              case _                   => false
            }
          }

          // Separately infer types from statements whose predicates are IRIs and statements whose
          // predicates are variables.

          val typesInferredFromPropertyIris: Set[GravsearchEntityTypeInfo] = inferFromStatements(
            statementsWithPropertyIris,
          )
          val typesInferredFromVariablesAsPredicates: Set[GravsearchEntityTypeInfo] = inferFromStatements(
            statementsWithVariablesAsPredicates,
          )

          // If any types were inferred from statements whose predicates are IRIs, update the
          // intermediate type inspection result with that information.

          val intermediateResultWithTypesInferredFromPropertyIris = if (typesInferredFromPropertyIris.nonEmpty) {
            updatedIntermediateResult.addTypes(
              entityToType,
              typesInferredFromPropertyIris,
              inferredFromPropertyIri = true,
            )
          } else {
            updatedIntermediateResult
          }

          val intermediateResultWithTypesInferredFromVariablesAsPredicates =
            intermediateResultWithTypesInferredFromPropertyIris.addTypes(
              entityToType,
              typesInferredFromVariablesAsPredicates,
            )

          runNextRule(
            entityToType = entityToType,
            intermediateResult = intermediateResultWithTypesInferredFromVariablesAsPredicates,
            entityInfo = entityInfo,
            usageIndex = usageIndex,
          )

        case None =>
          // This entity hasn't been used as a statement object, so this rule isn't relevant.
          runNextRule(
            entityToType = entityToType,
            intermediateResult = updatedIntermediateResult,
            entityInfo = entityInfo,
            usageIndex = usageIndex,
          )
      }
    }
  }

  /**
   * Infers an entity's type if the entity is used as the subject of a statement in which the predicate is a
   * property IRI whose `knora-api:subjectType` is known.
   */
  private class InferTypeOfSubjectFromPredicateIri(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {

      // Has this entity been used as the subject of one or more statements?
      val inferredTypes: Set[GravsearchEntityTypeInfo] = usageIndex.subjectIndex.get(entityToType) match {
        case Some(statements) =>
          // Yes. Try to infer type information from the predicate of each of those statements.
          statements.flatMap { statement =>
            // Is the predicate a Knora IRI, and not a type annotation predicate?
            statement.pred match {
              case IriRef(predicate: QueriedEntity, _)
                  if !GravsearchTypeInspectionUtil.TypeAnnotationProperties.allTypeAnnotationIris
                    .contains(predicate.value) =>
                // Yes. Has the ontology responder provided a property definition for it?
                entityInfo.properties.get(predicate.apiIri) match {
                  case Some(readPropertyInfo: ApiProperty) =>
                    // Yes. Try to get the property's knora-api:subjectType from that definition,
                    // and infer that type as the type of the entity.
                    InferenceRuleUtil
                      .readPropertyInfoToSubjectType(readPropertyInfo, entityInfo, usageIndex.querySchema)
                      .map(_.toNonPropertyTypeInfo)

                  case None =>
                    // The ontology responder hasn't provided a definition of this property. This should have caused
                    // an error earlier from the ontology responder.
                    throw AssertionException(s"No information found about property $predicate")
                }
              case _ =>
                // The predicate isn't a Knora IRI, or is a type annotation predicate, so this rule isn't relevant.
                None
            }
          }

        case None =>
          // This entity hasn't been used as a subject, so this rule isn't relevant.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, inferredTypes, inferredFromPropertyIri = true),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers the `knora-api:objectType` of a property variable or IRI if it's used with an object whose type is known.
   */
  private class InferTypeOfPredicateFromObject(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {
      // for standoff links it is necessary to refine the types first. TODO: why in this rule and not in all rules?
      val updatedIntermediateResult: IntermediateTypeInspectionResult = refineDeterminedTypes(
        intermediateResult = intermediateResult,
        entityInfo = entityInfo,
      )

      // Has this entity been used as a predicate?
      val inferredTypes: Set[GravsearchEntityTypeInfo] = usageIndex.predicateIndex.get(entityToType) match {
        case Some(statements) =>
          // Yes. Try to infer its knora-api:objectType from the object of each of those statements.
          statements.flatMap { statement =>
            // Is the object typeable?
            GravsearchTypeInspectionUtil.maybeTypeableEntity(statement.obj) match {
              case Some(typeableObj: TypeableEntity) =>
                // Yes. Do we have its types?
                updatedIntermediateResult.entities.get(typeableObj) match {
                  case Some(entityTypes: Set[GravsearchEntityTypeInfo]) =>
                    // Yes. Use those types.

                    val alreadyInferredPropertyTypes: Set[PropertyTypeInfo] =
                      updatedIntermediateResult.entities.getOrElse(entityToType, Set.empty).collect {
                        case propertyTypeInfo: PropertyTypeInfo => propertyTypeInfo
                      }

                    entityTypes.flatMap {
                      case nonPropertyTypeInfo: NonPropertyTypeInfo =>
                        // Is this type a subclass of an object type that we already have for this property,
                        // which we may have got from the property's definition in an ontology?
                        val baseClassesOfInferredType: Set[ApiRef] =
                          entityInfo.classes.get(nonPropertyTypeInfo.typeIri) match {
                            case Some(classDef) => classDef.allBaseClasses.toSet
                            case None           => Set.empty
                          }

                        val isSubclassOfAlreadyInferredType: Boolean = alreadyInferredPropertyTypes.exists {
                          (alreadyInferredType: PropertyTypeInfo) =>
                            baseClassesOfInferredType.contains(alreadyInferredType.objectTypeIri)
                        }

                        if (!isSubclassOfAlreadyInferredType) {
                          // No. Use the inferred type.
                          val inferredType: GravsearchEntityTypeInfo = nonPropertyTypeInfo.toPropertyTypeInfo
                          Some(inferredType)
                        } else {
                          // Yes. Don't infer the more specific type for the property.
                          None
                        }

                      case _ =>
                        None
                    }
                  case _ =>
                    // We don't have the object's type.
                    Set.empty[GravsearchEntityTypeInfo]
                }

              case None =>
                // The object isn't typeable.
                Set.empty[GravsearchEntityTypeInfo]
            }
          }

        case None =>
          // This entity hasn't been used as a predicate, so this rule isn't relevant.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = updatedIntermediateResult.addTypes(entityToType, inferredTypes),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers the types of entities if their type was already determined by examining a FILTER expression when
   * constructing the usage index.
   */
  private class InferTypeOfEntityFromKnownTypeInFilter(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {
      // Do we have one or more types for this entity from a FILTER?
      val typesFromFilters: Set[GravsearchEntityTypeInfo] = usageIndex.typedEntitiesInFilters.get(entityToType) match {
        case Some(typesFromFilters: Set[ApiRef]) =>
          // Yes. Return those types.
          typesFromFilters.map { (typeFromFilter: ApiRef) =>
            val isValueType       = GravsearchTypeInspectionUtil.GravsearchValueTypeIris.contains(typeFromFilter.toString)
            val isStandoffTagType = typeFromFilter.toString == OntologyConstants.KnoraApiV2Complex.StandoffTag
            val isResourceType    = !(isValueType || isStandoffTagType)
            val inferredType      = NonPropertyTypeInfo(
              typeFromFilter,
              isResourceType = isResourceType,
              isValueType = isValueType,
              isStandoffTagType = isStandoffTagType,
            )
            inferredType
          }

        case None =>
          // We don't have a type for this entity from a FILTER.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, typesFromFilters),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers a variable's type if it has been compared with a property IRI in a FILTER expression.
   */
  private class InferTypeOfVariableFromComparisonWithPropertyIriInFilter(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {

      val typesFromComparisons: Set[GravsearchEntityTypeInfo] = entityToType match {
        // Is this entity a variable?
        case variableToType: TypeableVariable =>
          // Yes. Has it been used as a predicate?
          usageIndex.predicateIndex.get(entityToType) match {
            case Some(_) =>
              // Yes. Has it been compared with one or more Knora property IRIs in a FILTER?
              usageIndex.knoraPropertyVariablesInFilters.get(variableToType) match {
                case Some(propertyIris: Set[ApiIri]) =>
                  // Yes.
                  propertyIris.flatMap { (propertyIri: ApiIri) =>
                    // Has the ontology responder provided a definition of this property?
                    entityInfo.properties.get(propertyIri) match {
                      case Some(readPropertyInfo: ApiProperty) =>
                        // Yes. Try to determine the property's knora-api:objectType from that definition.
                        InferenceRuleUtil
                          .readPropertyInfoToObjectType(readPropertyInfo, entityInfo, usageIndex.querySchema)
                          .toSet

                      case None =>
                        // The ontology responder hasn't provided a definition of this property. This should have caused
                        // an error earlier from the ontology responder.
                        throw AssertionException(s"No information found about property $propertyIri")
                    }
                  }

                case None =>
                  // The variable hasn't been compared with an IRI in a FILTER.
                  Set.empty[GravsearchEntityTypeInfo]
              }

            case None =>
              // The variable hasn't been used as a predicate.
              Set.empty[GravsearchEntityTypeInfo]
          }

        case _ =>
          // The entity isn't a variable.
          Set.empty[GravsearchEntityTypeInfo]
      }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, typesFromComparisons),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Infers the type of a variable or IRI that has been compared with another variable or IRI in a FILTER expression.
   */
  private class InferTypeOfEntityFromComparisonWithOtherEntityInFilter(nextRule: Option[InferenceRule])
      extends InferenceRule(nextRule = nextRule) {
    override def infer(
      entityToType: TypeableEntity,
      intermediateResult: IntermediateTypeInspectionResult,
      entityInfo: ApiEntities,
      usageIndex: UsageIndex,
    ): IntermediateTypeInspectionResult = {
      // Has this entity been compared with one or more other entities in a FILTER?
      val typesFromComparisons: Set[GravsearchEntityTypeInfo] =
        usageIndex.entitiesComparedInFilters.get(entityToType) match {
          case Some(comparedEntities: Set[TypeableEntity]) =>
            // Yes. Get the types that have been inferred for those entities, if any.
            comparedEntities.flatMap(comparedEntity => intermediateResult.entities(comparedEntity))

          case None =>
            // This entity hasn't been compared with other entities in a FILTER.
            Set.empty[GravsearchEntityTypeInfo]
        }

      runNextRule(
        entityToType = entityToType,
        intermediateResult = intermediateResult.addTypes(entityToType, typesFromComparisons),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Utility functions for type inference rules.
   */
  private object InferenceRuleUtil {

    /**
     * Returns knora-api:Resource in the specified schema.
     *
     * @param querySchema the ontology schema that the query is written in.
     */
    def getResourceTypeIriForSchema(querySchema: ApiV2Schema): ApiRef =
      querySchema match {
        case ApiV2Simple  => KnownIris.KnoraApiV2Simple.Resource
        case ApiV2Complex => KnownIris.KnoraApiV2Complex.Resource
      }

    /**
     * Returns knora-api:File (if the simple schema is given) or knora-api:FileValue (if the complex schema is given).
     *
     * @param querySchema the ontology schema that the query is written in.
     */
    private def getFileTypeForSchema(querySchema: ApiV2Schema): ApiRef =
      querySchema match {
        case ApiV2Simple  => KnownIris.KnoraApiV2Simple.File
        case ApiV2Complex => KnownIris.KnoraApiV2Complex.FileValue
      }

    /**
     * Given a [[ApiProperty]], returns the IRI of the inferred `knora-api:subjectType` of the property, if any.
     *
     * @param readPropertyInfo the property definition.
     * @param querySchema      the query schema.
     * @return the IRI of the inferred `knora-api:subjectType` of the property, or `None` if it could not inferred.
     */
    def readPropertyInfoToSubjectType(
      readPropertyInfo: ApiProperty,
      entityInfo: ApiEntities,
      querySchema: ApiV2Schema,
    ): Option[PropertyTypeInfo] =
      // Get the knora-api:subjectType that the ontology responder provided.
      readPropertyInfo
        .iriObjects(ApiVocabulary.of(ApiV2Simple).subjectType)
        .headOption
        .orElse(
          readPropertyInfo
            .iriObjects(ApiVocabulary.of(ApiV2Complex).subjectType)
            .headOption,
        ) match {
        case Some(subjectType: ApiRef) =>
          val subjectTypeStr = subjectType.toString

          // Is it a resource class?
          if (readPropertyInfo.isResourceProp) {
            // Yes. Use it.
            Some(PropertyTypeInfo(subjectType, objectIsResourceType = true))
          } else if (
            subjectTypeStr == OntologyConstants.KnoraApiV2Complex.Value || OntologyConstants.KnoraApiV2Complex.ValueBaseClasses
              .contains(subjectTypeStr)
          ) {
            // If it's knora-api:Value or one of the knora-api:ValueBase classes, don't use it.
            None
          } else if (OntologyConstants.KnoraApiV2Complex.FileValueClasses.contains(subjectTypeStr)) {
            // If it's a file value class, return the representation of file values in the specified schema.
            Some(PropertyTypeInfo(getFileTypeForSchema(querySchema), objectIsValueType = true))
          } else {
            // It's not any of those types. Is it a standoff class?
            val isStandoffClass: Boolean = entityInfo.classes.get(subjectType) match {
              case Some(classDef) => classDef.isStandoffClass
              case None           => false
            }

            if (isStandoffClass) {
              // Yes. Return it as a standoff tag type.
              Some(PropertyTypeInfo(subjectType, objectIsStandoffTagType = true))
            } else if (GravsearchTypeInspectionUtil.GravsearchValueTypeIris.contains(subjectTypeStr)) {
              // It's not any of those. If it's a value type, return it.
              Some(PropertyTypeInfo(subjectType, objectIsValueType = true))
            } else {
              // It's not valid in a type inspection result. This must mean it's not allowed in Gravsearch queries.
              throw GravsearchException(
                s"Type not allowed in Gravsearch queries: ${readPropertyInfo.iri} knora-api:subjectType $subjectType",
              )
            }
          }

        case None =>
          // Subject type of the predicate is not known but this is a resource property?
          if (readPropertyInfo.isResourceProp) {
            // Yes. Infer knora-api:subjectType knora-api:Resource.
            Some(PropertyTypeInfo(getResourceTypeIriForSchema(querySchema), objectIsResourceType = true))
          } else None
      }

    /**
     * Given a [[ApiProperty]], returns the IRI of the inferred `knora-api:objectType` of the property, if any.
     *
     * @param readPropertyInfo the property definition.
     * @param querySchema      the ontology schema that the query is written in.
     * @return the IRI of the inferred `knora-api:objectType` of the property, or `None` if it could not inferred.
     */
    def readPropertyInfoToObjectType(
      readPropertyInfo: ApiProperty,
      entityInfo: ApiEntities,
      querySchema: ApiV2Schema,
    ): Option[PropertyTypeInfo] =
      // Is this a file value property?
      if (readPropertyInfo.isFileValueProp) {
        // Yes, return the representation of file values in the specified schema.
        Some(PropertyTypeInfo(getFileTypeForSchema(querySchema), objectIsValueType = true))
      } else {
        // It's not a link property. Get the knora-api:objectType that the ontology responder provided.
        readPropertyInfo
          .iriObjects(ApiVocabulary.of(ApiV2Simple).objectType)
          .headOption
          .orElse(
            readPropertyInfo
              .iriObjects(ApiVocabulary.of(ApiV2Complex).objectType)
              .headOption,
          ) match {
          case Some(objectType: ApiRef) =>
            val objectTypeStr = objectType.toString

            // Is it knora-api:Value?
            if (objectTypeStr == OntologyConstants.KnoraApiV2Complex.Value) {
              // Yes. Don't use it.
              None
            } else {
              // No. Is it a standoff class?
              val isStandoffClass: Boolean = entityInfo.classes.get(objectType) match {
                case Some(classDef) => classDef.isStandoffClass
                case None           => false
              }

              if (isStandoffClass) {
                // Yes. Return it as a standoff tag type.
                Some(PropertyTypeInfo(objectType, objectIsStandoffTagType = true))
              } else if (readPropertyInfo.isLinkProp) { // No. Is this a link property?
                // Yes. Return it as a resource type.
                Some(PropertyTypeInfo(objectType, objectIsResourceType = true))
              } else if (GravsearchTypeInspectionUtil.GravsearchValueTypeIris.contains(objectTypeStr)) {
                // It's not any of those. If it's a value type, return it.
                Some(PropertyTypeInfo(objectType, objectIsValueType = true))
              } else {
                // No. This must mean it's not allowed in Gravsearch queries.
                throw GravsearchException(
                  s"Type not allowed in Gravsearch queries: ${readPropertyInfo.iri} knora-api:objectType $objectType",
                )
              }
            }

          case None => None
        }
      }
  }

  // The inference rule pipeline for the first iteration. Includes rules that cannot return additional
  // information if they are run more than once. It's important that InferTypeOfPropertyFromItsIri
  // is run before InferTypeOfPredicateFromObject, so that the latter doesn't add a subtype of a type
  // already added by the former.
  private val firstIterationRulePipeline = new InferTypeOfSubjectOfRdfTypePredicate(
    Some(
      new InferTypeOfPropertyFromItsIri(
        Some(
          new InferTypeOfSubjectFromPredicateIri(
            Some(
              new InferTypeOfEntityFromKnownTypeInFilter(
                Some(
                  new InferTypeOfVariableFromComparisonWithPropertyIriInFilter(
                    Some(new InferTypeOfObjectFromPredicate(Some(new InferTypeOfPredicateFromObject(None)))),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    ),
  )

  // The inference rule pipeline for subsequent iterations. Excludes rules that cannot return additional
  // information if they are run more than once.
  private val subsequentIterationRulePipeline = new InferTypeOfObjectFromPredicate(
    Some(new InferTypeOfPredicateFromObject(Some(new InferTypeOfEntityFromComparisonWithOtherEntityInFilter(None)))),
  )

  /**
   * An index of entity usage in a Gravsearch query.
   *
   * @param knoraClassIris                  the Knora class IRIs that are used in the query.
   * @param otherClassIris                  the other rdf:type object IRIs used in the query that are not type
   *                                        annotations, e.g. foaf:Person.
   * @param knoraPropertyIris               the Knora property IRIs that are used in the query.
   * @param subjectIndex                    a map of all statement subjects to the statements they occur in.
   * @param predicateIndex                  map of all statement predicates to the statements they occur in.
   * @param objectIndex                     a map of all statement objects to the statements they occur in.
   * @param knoraPropertyVariablesInFilters a map of query variables to Knora property IRIs that they are compared to in
   *                                        FILTER expressions.
   * @param typedEntitiesInFilters          a map of entities to types found for them in FILTER expressions.
   * @param entitiesComparedInFilters       variables or IRIs that are compared to other variables or IRIs in FILTER expressions.
   */
  case class UsageIndex(
    knoraClassIris: Set[ApiIri] = Set.empty,
    otherClassIris: Set[DataIri | ExternalIri] = Set.empty,
    knoraPropertyIris: Set[ApiIri] = Set.empty,
    subjectIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = Map.empty,
    predicateIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = Map.empty,
    objectIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = Map.empty,
    knoraPropertyVariablesInFilters: Map[TypeableVariable, Set[ApiIri]] = Map.empty,
    typedEntitiesInFilters: Map[TypeableEntity, Set[ApiRef]] = Map.empty,
    entitiesComparedInFilters: Map[TypeableEntity, Set[TypeableEntity]] = Map.empty,
    querySchema: ApiV2Schema,
  )

  /**
   * Given the WHERE clause from a parsed Gravsearch query, returns information about the types found in the query.
   *
   * @param previousResult the result of previous type inspection.
   * @param whereClause    the Gravsearch WHERE clause.
   * @param requestingUser the requesting user.
   * @return the result returned by the pipeline.
   */
  def inspectTypes(
    previousResult: IntermediateTypeInspectionResult,
    whereClause: WhereClause[QueryIri],
  ): Task[IntermediateTypeInspectionResult] =

    for {
      // get index of entity usage in the query and ontology information about all the Knora class and property IRIs mentioned in the query
      t            <- getUsageIndexAndEntityInfos(whereClause)
      usageIndex    = t._1
      allEntityInfo = t._2

      // The inference rules reject invalid queries by throwing GravsearchException; it must stay a typed
      // failure (a 400), while any other exception remains a defect.
      sanitizedResults <- ZIO.attempt {
                            // Iterate over the inference rules until no new type information can be inferred.
                            val intermediateResult = doIterations(
                              iterationNumber = 1,
                              intermediateResult = previousResult,
                              entityInfo = allEntityInfo,
                              usageIndex = usageIndex,
                            )

                            // refine the determined types before sending to the next inspector
                            val refinedIntermediateResult = refineDeterminedTypes(intermediateResult, allEntityInfo)

                            // sanitize the inconsistent resource types inferred for an entity
                            sanitizeInconsistentResourceTypes(
                              refinedIntermediateResult,
                              usageIndex.querySchema,
                              entityInfo = allEntityInfo,
                            )
                          }.refineOrDie { case e: GravsearchException => e }
    } yield sanitizedResults

  /**
   * Get index of entity usage in the where clause of query and all ontology information about all the Knora class and property IRIs mentioned in the query.
   *
   * @param whereClause    the query where clause.
   * @param requestingUser the user requesting the query.
   * @return a tuple containing the usage index and all entity information acquired from the ontology.
   */
  def getUsageIndexAndEntityInfos(whereClause: WhereClause[QueryIri]): Task[(UsageIndex, ApiEntities)] =
    for {
      // Make an index of entity usage in the query.
      usageIndex <- ZIO.attempt(makeUsageIndex(whereClause))
      _          <- checkOtherClassIris(usageIndex.otherClassIris)

      initialEntityInfo <- apiEntityService.findEntities(
                             classes = usageIndex.knoraClassIris,
                             properties = usageIndex.knoraPropertyIris,
                           )

      subjectAndObjectTypes: Set[ApiIri] =
        initialEntityInfo.properties.toSet.flatMap { (propertyIri: ApiIri, propertyDef: ApiProperty) =>
          val vocabulary = ApiVocabulary.of(propertyIri.schema)
          Seq(vocabulary.subjectType, vocabulary.objectType)
            .flatMap(propertyDef.iriObjects(_).headOption)
            .collect { case apiIri: ApiIri => apiIri }
        }

      additionalEntityInfo <- apiEntityService.findEntities(classes = subjectAndObjectTypes)

      // Add the additional classes to the usage index.
      usageIndexWithAdditionalClasses = usageIndex.copy(
                                          knoraClassIris = usageIndex.knoraClassIris ++ subjectAndObjectTypes,
                                        )

      // Combine all the entity info into one object.
      allEntityInfo =
        initialEntityInfo.copy(classes = initialEntityInfo.classes ++ additionalEntityInfo.classes)

    } yield (usageIndexWithAdditionalClasses, allEntityInfo)

  /**
   * Gets the iri of the type information.
   *
   * @param typeInfo a GravsearchEntityTypeInfo.
   * @return the IRI of the typeInfo as a [[ApiRef]].
   */
  private def iriOfGravsearchTypeInfo(typeInfo: GravsearchEntityTypeInfo): ApiRef =
    typeInfo match {
      case propertyTypeInfo: PropertyTypeInfo       => propertyTypeInfo.objectTypeIri
      case nonPropertyTypeInfo: NonPropertyTypeInfo => nonPropertyTypeInfo.typeIri
    }

  /**
   * Sanitize determined results. If there were multiple resource types, replace with common base class
   *
   * @param lastResults this type inspection results.
   * @param querySchema the ontology schema that the query is written in.
   */
  def sanitizeInconsistentResourceTypes(
    lastResults: IntermediateTypeInspectionResult,
    querySchema: ApiV2Schema,
    entityInfo: ApiEntities,
  ): IntermediateTypeInspectionResult = {

    /**
     * Given a set of classes, this method finds a common base class.
     *
     * @param typesToBeChecked a set of classes.
     * @param defaultBaseClassIri the default base class IRI if none is found.
     * @return the IRI of a common base class.
     */
    def findCommonBaseClass(
      typesToBeChecked: Set[GravsearchEntityTypeInfo],
      defaultBaseClassIri: ApiRef,
    ): ApiRef = {
      val baseClassesOfFirstType: Seq[ApiRef] =
        entityInfo.classes.get(iriOfGravsearchTypeInfo(typesToBeChecked.head)) match {
          case Some(classDef: ApiClass) => classDef.allBaseClasses
          case _                        => Seq.empty[ApiRef]
        }

      if (baseClassesOfFirstType.nonEmpty) {
        val commonBaseClasses: Seq[ApiRef] = typesToBeChecked.tail.foldLeft(baseClassesOfFirstType) { (acc, aType) =>
          // get class info of the type Iri
          val baseClassesOfType: Seq[ApiRef] = entityInfo.classes.get(iriOfGravsearchTypeInfo(aType)) match {
            case Some(classDef: ApiClass) => classDef.allBaseClasses
            case _                        => Seq.empty[ApiRef]
          }

          // find the common base classes
          baseClassesOfType.intersect(acc)
        }

        if (commonBaseClasses.nonEmpty) {
          // returns the most specific common base class.
          commonBaseClasses.head
        } else {
          defaultBaseClassIri
        }
      } else {
        defaultBaseClassIri
      }
    }

    /**
     * Replaces inconsistent types with a common base class.
     */
    def replaceInconsistentTypes(
      acc: IntermediateTypeInspectionResult,
      typedEntity: TypeableEntity,
      typesToBeChecked: Set[GravsearchEntityTypeInfo],
      newType: GravsearchEntityTypeInfo,
    ): IntermediateTypeInspectionResult = {
      val withoutInconsistentTypes: IntermediateTypeInspectionResult = typesToBeChecked.foldLeft(acc) {
        (sanitizeResults: IntermediateTypeInspectionResult, currType: GravsearchEntityTypeInfo) =>
          sanitizeResults.removeType(entity = typedEntity, typeToRemove = currType)
      }

      withoutInconsistentTypes.addTypes(entity = typedEntity, entityTypes = Set(newType))
    }

    // get inconsistent types
    val inconsistentEntities: Map[TypeableEntity, Set[GravsearchEntityTypeInfo]] =
      lastResults.entitiesWithInconsistentTypes

    // Try replacing the inconsistent types
    inconsistentEntities.keySet.foldLeft(lastResults) { (acc, typedEntity) =>
      // all inconsistent types
      val typesToBeChecked: Set[GravsearchEntityTypeInfo] = inconsistentEntities.getOrElse(typedEntity, Set.empty)

      // Are all inconsistent types NonPropertyTypeInfo representing resource classes?
      if (
        typesToBeChecked.forall {
          case nonPropertyTypeInfo: NonPropertyTypeInfo => nonPropertyTypeInfo.isResourceType
          case _                                        => false
        }
      ) {
        // Yes. Remove inconsistent types and replace with a common base class.
        val commonBaseClassIri: ApiRef =
          findCommonBaseClass(typesToBeChecked, InferenceRuleUtil.getResourceTypeIriForSchema(querySchema))
        val newResourceType = NonPropertyTypeInfo(commonBaseClassIri, isResourceType = true)
        replaceInconsistentTypes(
          acc = acc,
          typedEntity = typedEntity,
          typesToBeChecked = typesToBeChecked,
          newType = newResourceType,
        )
      } else if (
        typesToBeChecked.forall {
          case nonPropertyTypeInfo: NonPropertyTypeInfo => nonPropertyTypeInfo.isStandoffTagType
          case _                                        => false
        }
      ) {
        // No, they're NonPropertyTypeInfo representing standoff tag classes.
        // Yes. Remove inconsistent types and replace with a common base class.
        val commonBaseClassIri: ApiRef =
          findCommonBaseClass(typesToBeChecked, KnownIris.KnoraApiV2Complex.StandoffTag)
        val newStandoffTagType = NonPropertyTypeInfo(commonBaseClassIri, isStandoffTagType = true)
        replaceInconsistentTypes(
          acc = acc,
          typedEntity = typedEntity,
          typesToBeChecked = typesToBeChecked,
          newType = newStandoffTagType,
        )
      } else if (
        typesToBeChecked.forall {
          case nonPropertyTypeInfo: PropertyTypeInfo => nonPropertyTypeInfo.objectIsResourceType
          case _                                     => false
        }
      ) {
        // No, they're PropertyTypeInfo types with object types representing resource classes.
        // Remove inconsistent types and replace with a common base class.
        val commonBaseClassIri: ApiRef =
          findCommonBaseClass(typesToBeChecked, InferenceRuleUtil.getResourceTypeIriForSchema(querySchema))
        val newObjectType = PropertyTypeInfo(commonBaseClassIri, objectIsResourceType = true)
        replaceInconsistentTypes(
          acc = acc,
          typedEntity = typedEntity,
          typesToBeChecked = typesToBeChecked,
          newType = newObjectType,
        )

      } else if (
        typesToBeChecked.forall {
          case nonPropertyTypeInfo: PropertyTypeInfo => nonPropertyTypeInfo.objectIsStandoffTagType
          case _                                     => false
        }
      ) {
        // No, they're PropertyTypeInfo types with object types representing standoff tag classes.
        // Remove inconsistent types and replace with a common base class.
        val commonBaseClassIri: ApiRef =
          findCommonBaseClass(typesToBeChecked, KnownIris.KnoraApiV2Complex.StandoffTag)
        val newObjectType = PropertyTypeInfo(commonBaseClassIri, objectIsStandoffTagType = true)
        replaceInconsistentTypes(
          acc = acc,
          typedEntity = typedEntity,
          typesToBeChecked = typesToBeChecked,
          newType = newObjectType,
        )
      } else {
        // None of the above. Don't touch the determined inconsistent types, later an error is returned for this.
        acc
      }
    }
  }

  /**
   * Make sure that the most specific type is stored for each typeable entity.
   *
   * @param intermediateResult this rule's intermediate result.
   * @param entityInfo         information about Knora ontology entities mentioned in the Gravsearch query.
   */
  def refineDeterminedTypes(
    intermediateResult: IntermediateTypeInspectionResult,
    entityInfo: ApiEntities,
  ): IntermediateTypeInspectionResult = {

    /**
     * Returns `true` if the specified type is a base class of any of the other types in a set.
     */
    def typeInBaseClasses(currType: GravsearchEntityTypeInfo, allTypes: Set[GravsearchEntityTypeInfo]): Boolean = {
      val currTypeIri = iriOfGravsearchTypeInfo(currType)

      allTypes.exists(aType =>
        entityInfo.classes.get(iriOfGravsearchTypeInfo(aType)) match {
          case Some(classDef: ApiClass) =>
            classDef.allBaseClasses.exists(_ == currTypeIri)
          case _ => false
        },
      )
    }

    // iterate over all typeable entities, refine determined types for it by keeping only the specific types.
    intermediateResult.entities.keySet.foldLeft(intermediateResult) {
      (acc: IntermediateTypeInspectionResult, typedEntity: TypeableEntity) =>
        val types: Set[GravsearchEntityTypeInfo] = intermediateResult.entities.getOrElse(typedEntity, Set.empty)

        types.foldLeft(acc) { (refinedResults: IntermediateTypeInspectionResult, currType: GravsearchEntityTypeInfo) =>
          // Is the type a base class of any other type?
          if (typeInBaseClasses(currType = currType, allTypes = types - currType)) {
            // Yes. Remove it.
            refinedResults.removeType(entity = typedEntity, typeToRemove = currType)
          } else refinedResults
        }
    }
  }

  /**
   * Runs all the inference rules repeatedly until no new type information can be found.
   *
   * @param iterationNumber    the current iteration number.
   * @param intermediateResult the current intermediate result.
   * @param entityInfo         information about Knora ontology entities mentioned in the Gravsearch query.
   * @param usageIndex         an index of entity usage in the query.
   * @return a new intermediate result.
   */
  @tailrec
  private def doIterations(
    iterationNumber: Int,
    intermediateResult: IntermediateTypeInspectionResult,
    entityInfo: ApiEntities,
    usageIndex: UsageIndex,
  ): IntermediateTypeInspectionResult = {
    if (iterationNumber > MAX_ITERATIONS) {
      throw GravsearchException(s"Too many type inference iterations")
    }

    // Run an iteration of type inference and get its result.
    val iterationResult: IntermediateTypeInspectionResult =
      intermediateResult.entities.keySet.foldLeft(intermediateResult) {
        case (acc: IntermediateTypeInspectionResult, entityToType: TypeableEntity) =>
          val pipeline: InferenceRule = if (iterationNumber == 1) {
            firstIterationRulePipeline
          } else {
            subsequentIterationRulePipeline
          }

          pipeline.infer(
            entityToType = entityToType,
            intermediateResult = acc,
            entityInfo = entityInfo,
            usageIndex = usageIndex,
          )
      }

    // If no new type information was found, stop.
    if (iterationResult == intermediateResult) {
      intermediateResult
    } else {
      doIterations(
        iterationNumber = iterationNumber + 1,
        intermediateResult = refineDeterminedTypes(intermediateResult = iterationResult, entityInfo = entityInfo),
        entityInfo = entityInfo,
        usageIndex = usageIndex,
      )
    }
  }

  /**
   * Creates a usage index from a Gravsearch WHERE clause.
   */
  private class UsageIndexCollectingWhereVisitor extends WhereVisitor[UsageIndex] {

    /**
     * Collects information for the usage index from statements.
     *
     * @param statementPattern the pattern to be visited.
     * @param usageIndex       the usage index being constructed.
     * @return an updated usage index.
     */
    override def visitStatementInWhere(
      statementPattern: StatementPattern[QueryIri],
      usageIndex: UsageIndex,
    ): UsageIndex = {
      // Index the statement by subject.
      val subjectIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = addStatementIndexEntry(
        statementEntity = statementPattern.subj,
        statementPattern = statementPattern,
        statementIndex = usageIndex.subjectIndex,
      )

      // Index the statement by predicate.
      val predicateIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = addStatementIndexEntry(
        statementEntity = statementPattern.pred,
        statementPattern = statementPattern,
        statementIndex = usageIndex.predicateIndex,
      )

      // Index the statement by object.
      val objectIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]] = addStatementIndexEntry(
        statementEntity = statementPattern.obj,
        statementPattern = statementPattern,
        statementIndex = usageIndex.objectIndex,
      )

      val isRdfType = statementPattern.pred match {
        case IriRef(predIri, _) => predIri.value == OntologyConstants.Rdf.Type
        case _                  => false
      }

      val (knoraClassIris, otherClassIris): (Set[ApiIri], Set[DataIri | ExternalIri]) = statementPattern.obj match {
        case IriRef(entity: QueriedEntity, _) if isRdfType =>
          (usageIndex.knoraClassIris + entity.apiIri, usageIndex.otherClassIris)
        case IriRef(iri: (DataIri | ExternalIri), _)
            if isRdfType && !GravsearchTypeInspectionUtil.GravsearchAnnotationTypeIris.contains(iri.value) =>
          (usageIndex.knoraClassIris, usageIndex.otherClassIris + iri)
        case _ => (usageIndex.knoraClassIris, usageIndex.otherClassIris)
      }

      // If the statement's predicate is a Knora property, and isn't a type annotation predicate or a Gravsearch option predicate,
      // add it to the set of Knora property IRIs.
      val knoraPropertyIris: Set[ApiIri] = usageIndex.knoraPropertyIris ++ (statementPattern.pred match {
        case IriRef(predIri: QueriedEntity, _)
            if !(GravsearchTypeInspectionUtil.TypeAnnotationProperties.allTypeAnnotationIris.contains(
              predIri.value,
            ) ||
              GravsearchTypeInspectionUtil.GravsearchOptionIris.contains(predIri.value)) =>
          Some(predIri.apiIri)

        case _ => None
      })

      usageIndex.copy(
        knoraClassIris = knoraClassIris,
        otherClassIris = otherClassIris,
        knoraPropertyIris = knoraPropertyIris,
        subjectIndex = subjectIndex,
        predicateIndex = predicateIndex,
        objectIndex = objectIndex,
      )
    }

    /**
     * Given a statement pattern and an entity contained in it, checks whether the entity is typeable, and makes an index
     * entry if so.
     *
     * @param statementEntity  the entity (subject, predicate, or object).
     * @param statementPattern the statement pattern.
     * @param statementIndex   an accumulator for a statement index.
     * @return an updated index entry.
     */
    private def addStatementIndexEntry(
      statementEntity: Entity[QueryIri],
      statementPattern: StatementPattern[QueryIri],
      statementIndex: Map[TypeableEntity, Set[StatementPattern[QueryIri]]],
    ): Map[TypeableEntity, Set[StatementPattern[QueryIri]]] =
      GravsearchTypeInspectionUtil.maybeTypeableEntity(statementEntity) match {
        case Some(typeableEntity) =>
          val currentPatterns: Set[StatementPattern[QueryIri]] = statementIndex.getOrElse(typeableEntity, Set.empty)
          statementIndex + (typeableEntity -> (currentPatterns + statementPattern))

        case None => statementIndex
      }

    /**
     * Collects information for the usage index from filters.
     *
     * @param filterPattern the pattern to be visited.
     * @param usageIndex    the usage index being constructed.
     * @return an updated usage index.
     */
    override def visitFilter(filterPattern: FilterPattern[QueryIri], usageIndex: UsageIndex): UsageIndex =
      visitFilterExpression(filterPattern.expression, usageIndex)

    /**
     * Indexes two entities that are compared in a FILTER expression.
     *
     * @param leftQueryVariable the query variable that is the left argument of the comparison.
     * @param rightEntity       the query variable or IRI that is the right argument of the comparison.
     * @param usageIndex        the usage index being constructed.
     * @return an an updated usage index.
     */
    private def addEntityComparisonIndexEntry(
      leftQueryVariable: QueryVariable,
      rightEntity: Entity[QueryIri],
      usageIndex: UsageIndex,
    ): UsageIndex = {
      val leftTypeableVariable = TypeableVariable(leftQueryVariable.variableName)

      val rightTypeableEntity: TypeableEntity = GravsearchTypeInspectionUtil.maybeTypeableEntity(rightEntity) match {
        case Some(typeableEntity) => typeableEntity
        case None                 =>
          throw GravsearchException(s"Entity ${rightEntity.asText} is not valid in a comparison expression")
      }

      val currentComparisonsForLeftVariable: Set[TypeableEntity] =
        usageIndex.entitiesComparedInFilters.getOrElse(leftTypeableVariable, Set.empty)
      val currentComparisonsForRightEntity: Set[TypeableEntity] =
        usageIndex.entitiesComparedInFilters.getOrElse(rightTypeableEntity, Set.empty)

      usageIndex.copy(
        entitiesComparedInFilters = usageIndex.entitiesComparedInFilters +
          (leftTypeableVariable -> (currentComparisonsForLeftVariable + rightTypeableEntity)) +
          (rightTypeableEntity  -> (currentComparisonsForRightEntity + leftTypeableVariable)),
      )
    }

    /**
     * Visits a [[CompareExpression]] in a [[FilterPattern]].
     *
     * @param compareExpression the comparison expression to be visited.
     * @param usageIndex        the usage index being constructed.
     * @return an updated usage index.
     */
    private def visitCompareExpression(
      compareExpression: CompareExpression[QueryIri],
      usageIndex: UsageIndex,
    ): UsageIndex =
      compareExpression match {
        case CompareExpression(
              leftQueryVariable: QueryVariable,
              operator: CompareExpressionOperator.Value,
              rightEntity: (IriRef[QueryIri] | XsdLiteral[QueryIri] | SelectQueryColumn),
            ) =>
          rightEntity match {
            case xsdLiteral: XsdLiteral[QueryIri] =>
              val literalType = QueryIri
                .toApiRef(xsdLiteral.datatype)
                .getOrElse(throw GravsearchException(s"Invalid datatype in a comparison: ${xsdLiteral.asText}"))
              // A variable is compared to an XSD literal. Index the variable and the literal's type.
              val typeableVariable                        = TypeableVariable(leftQueryVariable.variableName)
              val currentVarTypesFromFilters: Set[ApiRef] =
                usageIndex.typedEntitiesInFilters.getOrElse(typeableVariable, Set.empty)

              usageIndex.copy(
                typedEntitiesInFilters =
                  usageIndex.typedEntitiesInFilters + (typeableVariable -> (currentVarTypesFromFilters + literalType)),
              )

            case IriRef(property: QueriedEntity, _) =>
              // A variable is compared to a Knora ontology entity IRI, which must be a property IRI.
              // Index the property IRI in usageIndex.knoraPropertyVariablesInFilters.

              if (operator != CompareExpressionOperator.EQUALS) {
                throw GravsearchException(s"A Knora property IRI can be compared only with the equals operator")
              }

              val typeableVariable         = TypeableVariable(leftQueryVariable.variableName)
              val currentIris: Set[ApiIri] =
                usageIndex.knoraPropertyVariablesInFilters.getOrElse(typeableVariable, Set.empty)

              usageIndex.copy(
                knoraPropertyIris = usageIndex.knoraPropertyIris + property.apiIri,
                knoraPropertyVariablesInFilters =
                  usageIndex.knoraPropertyVariablesInFilters + (typeableVariable -> (currentIris + property.apiIri)),
              )

            case rightQueryVariable: QueryVariable =>
              // Two variables are compared. Index them both in usageIndex.entitiesComparedInFilters.
              addEntityComparisonIndexEntry(
                leftQueryVariable = leftQueryVariable,
                rightEntity = rightQueryVariable,
                usageIndex = usageIndex,
              )

            case rightIriRef: IriRef[QueryIri] =>
              // A variable is compared with an IRI, which must be a resource IRI.
              // Index them both in usageIndex.entitiesComparedInFilters.

              if (ResourceIri.from(rightIriRef.iri.value).isLeft) {
                throw GravsearchException(
                  s"IRI ${rightIriRef.asText}, used in a comparison, is not a Knora resource IRI",
                )
              }

              addEntityComparisonIndexEntry(
                leftQueryVariable = leftQueryVariable,
                rightEntity = rightIriRef,
                usageIndex = usageIndex,
              )

            case _ => throw GravsearchException(s"An invalid `rightEntity` with value: $rightEntity was used.")
          }

        case _ =>
          val usageIndexFromLeft = visitFilterExpression(compareExpression.leftArg, usageIndex)
          visitFilterExpression(compareExpression.rightArg, usageIndexFromLeft)
      }

    /**
     * Visits a [[FunctionCallExpression]] in a [[FilterPattern]].
     *
     * @param functionCallExpression the function call to be visited.
     * @param usageIndex             the usage index being constructed.
     * @return an updated usage index.
     */
    private def visitFunctionCallExpression(
      functionCallExpression: FunctionCallExpression[QueryIri],
      usageIndex: UsageIndex,
    ): UsageIndex =
      functionCallExpression.functionIri.iri.value match {
        case OntologyConstants.KnoraApiV2Simple.MatchTextFunction =>
          // The first argument is a variable representing a string.
          val textVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentTextVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(textVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (textVar -> (currentTextVarTypesFromFilters + KnownIris.Xsd.String)),
          )

        case OntologyConstants.KnoraApiV2Complex.MatchTextFunction =>
          // The first argument is a variable representing a text value.
          val textVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentTextVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(textVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (textVar -> (currentTextVarTypesFromFilters + KnownIris.KnoraApiV2Complex.TextValue)),
          )

        case OntologyConstants.KnoraApiV2Simple.MatchLabelFunction =>
          // The first argument is a variable representing a resource.
          val resourceVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentResourceVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(resourceVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (resourceVar -> (currentResourceVarTypesFromFilters + KnownIris.KnoraApiV2Simple.Resource)),
          )

        case OntologyConstants.KnoraApiV2Complex.MatchLabelFunction =>
          // The first argument is a variable representing a resource.
          val resourceVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentResourceVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(resourceVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (resourceVar -> (currentResourceVarTypesFromFilters + KnownIris.KnoraApiV2Complex.Resource)),
          )

        case OntologyConstants.KnoraApiV2Simple.MatchFulltextFunction =>
          val resourceVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentResourceVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(resourceVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (resourceVar -> (currentResourceVarTypesFromFilters + KnownIris.KnoraApiV2Simple.Resource)),
          )

        case OntologyConstants.KnoraApiV2Complex.MatchFulltextFunction =>
          val resourceVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentResourceVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(resourceVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (resourceVar -> (currentResourceVarTypesFromFilters + KnownIris.KnoraApiV2Complex.Resource)),
          )

        case OntologyConstants.KnoraApiV2Complex.MatchTextInStandoffFunction =>
          // The first argument is a variable representing a text value.
          val textVar                                     = TypeableVariable(functionCallExpression.getArgAsQueryVar(0).variableName)
          val currentTextVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(textVar, Set.empty)

          // The second argument is a variable representing a standoff tag.
          val standoffTagVar                                  = TypeableVariable(functionCallExpression.getArgAsQueryVar(1).variableName)
          val currentStandoffVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(standoffTagVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters +
              (textVar        -> (currentTextVarTypesFromFilters + KnownIris.KnoraApiV2Complex.TextValue)) +
              (standoffTagVar -> (currentStandoffVarTypesFromFilters + KnownIris.KnoraApiV2Complex.StandoffTag)),
          )

        case OntologyConstants.KnoraApiV2Complex.StandoffLinkFunction =>
          if (functionCallExpression.args.size != 3)
            throw GravsearchException(
              s"Three arguments are expected for ${functionCallExpression.functionIri.asText}",
            )

          // The first and third arguments are variables or IRIs representing resources.
          val resourceEntitiesAndTypes: Seq[(TypeableEntity, Set[ApiRef])] =
            Seq(functionCallExpression.args.head, functionCallExpression.args(2)).flatMap { entity =>
              GravsearchTypeInspectionUtil.maybeTypeableEntity(entity)
            }.map { typeableEntity =>
              val currentVarTypesFromFilters: Set[ApiRef] =
                usageIndex.typedEntitiesInFilters.getOrElse(typeableEntity, Set.empty)
              typeableEntity -> (currentVarTypesFromFilters + KnownIris.KnoraApiV2Complex.Resource)
            }

          // The second argument is a variable representing a standoff tag.
          val standoffTagVar                                  = TypeableVariable(functionCallExpression.getArgAsQueryVar(1).variableName)
          val currentStandoffVarTypesFromFilters: Set[ApiRef] =
            usageIndex.typedEntitiesInFilters.getOrElse(standoffTagVar, Set.empty)

          usageIndex.copy(
            typedEntitiesInFilters = usageIndex.typedEntitiesInFilters ++ resourceEntitiesAndTypes +
              (standoffTagVar -> (currentStandoffVarTypesFromFilters + KnownIris.KnoraApiV2Complex.StandoffTag)),
          )

        case OntologyConstants.KnoraApiV2Complex.ToSimpleDateFunction =>
          // The function knora-api:toSimpleDate can take either a knora-api:DateValue or a knora-api:StandoffTag,
          // so we don't infer the type of its argument.
          usageIndex

        case _ => throw GravsearchException(s"Unrecognised function: ${functionCallExpression.functionIri.asText}")
      }

    /**
     * Collects information for the usage index from filter expressions.
     *
     * @param filterExpression the filter expression to be visited.
     * @param usageIndex       the usage index being constructed.
     * @return an updated usage index.
     */
    private def visitFilterExpression(filterExpression: Expression[QueryIri], usageIndex: UsageIndex): UsageIndex =
      filterExpression match {
        case compareExpression: CompareExpression[QueryIri] =>
          visitCompareExpression(compareExpression = compareExpression, usageIndex = usageIndex)

        case functionCallExpression: FunctionCallExpression[QueryIri] =>
          visitFunctionCallExpression(functionCallExpression = functionCallExpression, usageIndex = usageIndex)

        case andExpression: AndExpression[QueryIri] =>
          val usageIndexFromLeft = visitFilterExpression(andExpression.leftArg, usageIndex)
          visitFilterExpression(filterExpression = andExpression.rightArg, usageIndex = usageIndexFromLeft)

        case orExpression: OrExpression[QueryIri] =>
          val usageIndexFromLeft = visitFilterExpression(orExpression.leftArg, usageIndex)
          visitFilterExpression(filterExpression = orExpression.rightArg, usageIndex = usageIndexFromLeft)

        case _ => usageIndex
      }
  }

  /**
   * Makes an index of entity usage in the query.
   *
   * @param whereClause the WHERE clause in the query.
   * @return an index of entity usage in the query.
   */
  private def makeUsageIndex(whereClause: WhereClause[QueryIri]): UsageIndex =
    // Traverse the query, collecting information for the usage index.
    queryTraverser.visitWherePatterns(
      patterns = whereClause.patterns,
      whereVisitor = new UsageIndexCollectingWhereVisitor,
      initialAcc = UsageIndex(
        querySchema = whereClause.querySchema.getOrElse(throw AssertionException(s"WhereClause has no querySchema")),
      ),
    )

  /**
   * Rejects an rdf:type object that is not a DSP class unless a class of this server's ontologies has it as a base
   * class (e.g. foaf:Person): any other such class IRI would leave the subject typed only as a resource, and the
   * query would run and silently match nothing.
   */
  private def checkOtherClassIris(otherClassIris: Set[DataIri | ExternalIri]): Task[Unit] =
    // classToSubclassLookup is keyed by every base class of a cached class, external ones such as foaf:Person included.
    ontologyCache.getCacheData.flatMap { cacheData =>
      ZIO.foreachDiscard(otherClassIris.find {
        case externalIri: ExternalIri => !cacheData.classToSubclassLookup.contains(externalIri)
        case _: DataIri               => true
      }) { classIri =>
        ZIO.fail(GravsearchException(InferringGravsearchTypeInspector.notAClassOfThisServer(classIri)))
      }
    }
}
object InferringGravsearchTypeInspector {
  val layer = ZLayer.derive[InferringGravsearchTypeInspector]

  // A DSP ontology class IRI on any host: /ontology/[<shortcode>/]<name>[/simple]/v2#<class>.
  // Only correct as "another server" because this server's class IRIs are Knora entity IRIs and never get here.
  private val DspOntologyClassIriOfAnyHost: Regex =
    """^https?://[^/]+/ontology/(?:\p{XDigit}{4}/)?[^/#]+(?:/simple)?/v2#.+$""".r

  private def notAClassOfThisServer(classIri: DataIri | ExternalIri): String =
    if (DspOntologyClassIriOfAnyHost.matches(classIri.value))
      s"Class <$classIri> belongs to an ontology of another server: an ontology IRI contains the host of " +
        "the server that serves it, so use the class IRI of this server's ontology"
    else s"Class <$classIri> is not a class of this server's ontologies"
}
