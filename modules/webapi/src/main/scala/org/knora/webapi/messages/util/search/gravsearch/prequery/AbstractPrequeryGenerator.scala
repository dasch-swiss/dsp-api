/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.prequery

import zio.Task
import zio.ZIO

import scala.collection.mutable
import scala.language.strictEquality

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.GravsearchQueryChecker
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlIriTranslation.resourceToSparqlIri
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlIriTranslation.toSparqlIris
import org.knora.webapi.messages.util.search.gravsearch.transformers.SparqlTransformer
import org.knora.webapi.messages.util.search.gravsearch.transformers.WhereTransformer
import org.knora.webapi.messages.util.search.gravsearch.types.*
import org.knora.webapi.messages.v2.responder.valuemessages.DateValueContentV2
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri
import org.knora.webapi.slice.search.SparqlIri
import org.knora.webapi.util.ApacheLuceneSupport.LuceneQueryString

/**
 * An abstract base class for [[WhereTransformer]] instances that generate SPARQL prequeries from Gravsearch input.
 *
 * @param typeInspectionResult  the result of running type inspection on the Gravsearch input.
 * @param querySchema           the ontology schema used in the input Gravsearch query.
 * @param searchValueMinLength  the minimum length required for a `matchFulltext` search term
 *                              (`appConfig.v2.fulltextSearch.searchValueMinLength`).
 * @param luceneScope           set when the main resource's data graphs are known, from `limitToProject` or from the
 *                              main resource's classes; scopes the Lucene lookups anchored on the main resource to
 *                              those data graphs.
 */
abstract class AbstractPrequeryGenerator(
  constructClause: ConstructClause[QueryIri],
  typeInspectionResult: GravsearchTypeInspectionResult,
  querySchema: ApiV2Schema,
  searchValueMinLength: Int,
  luceneScope: Option[LuceneScope],
) extends WhereTransformer[QueryIri] {

  /**
   * Returns the columns to be specified in the SELECT query.
   */
  def getSelectColumns: Task[Seq[SelectQueryColumn]]

  /**
   * Returns the variables that the query result rows are grouped by (aggregating rows into one).
   * Variables returned by the SELECT query must either be present in the GROUP BY statement
   * or be transformed by an aggregation function in SPARQL.
   * This method will be called by [[QueryTraverser]] after the whole input query has been traversed.
   *
   * @param orderByCriteria the criteria used to sort the query results. They have to be included in the GROUP BY statement, otherwise they are unbound.
   * @return a list of variables that the result rows are grouped by.
   */
  def getGroupBy(orderByCriteria: TransformedOrderBy): Task[Seq[QueryVariable]]

  /**
   * Returns the criteria, if any, that should be used in the ORDER BY clause of the SELECT query. This method will be called
   * by [[QueryTraverser]] after the whole input query has been traversed.
   *
   * @param inputOrderBy the ORDER BY criteria in the input query.
   * @return the ORDER BY criteria, if any.
   */
  def getOrderBy(inputOrderBy: Seq[OrderCriterion]): Task[TransformedOrderBy]

  /**
   * Returns the limit representing the maximum amount of result rows returned by the SELECT query.
   *
   * @return the LIMIT, if any.
   */
  def getLimit: Task[Int]

  /**
   * Returns the OFFSET to be used in the SELECT query.
   * Provided the OFFSET submitted in the input query, calculates the actual offset in result rows depending on LIMIT.
   *
   * @param inputQueryOffset the OFFSET provided in the input query.
   * @return the OFFSET.
   */
  def getOffset(inputQueryOffset: Long, limit: Int): Task[Long]

  // a Set containing all `TypeableEntity` (keys of `typeInspectionResult`) that have already been processed
  // in order to prevent duplicates
  private val processedTypeInformationKeysWhereClause = mutable.Set.empty[TypeableEntity]

  // suffix appended to variables that are returned by a SPARQL aggregation function.
  protected val groupConcatVariableSuffix = "__Concat"

  /**
   * A container for a generated variable representing a value literal.
   *
   * @param variable     the generated variable.
   * @param useInOrderBy if `true`, the generated variable can be used in ORDER BY.
   */
  private case class GeneratedQueryVariable(variable: QueryVariable, useInOrderBy: Boolean) derives CanEqual

  // Variables that are created when processing filter statements or for a value object var used as a sort criterion.
  // They represent the value of a literal pointed to by a value object. There is a stack of collections of these
  // variables, with an element for the top level of the WHERE clause, and an element for each level of UNION blocks,
  // because we can't assume that variables at the top level will be bound in a UNION block.
  private var valueVariablesAutomaticallyGenerated: List[Map[QueryVariable, Set[GeneratedQueryVariable]]] =
    List(Map.empty[QueryVariable, Set[GeneratedQueryVariable]])

  // Variables that point to actual literals; the only case currently would be rdfs:label
  private var literalVariables: Set[QueryVariable] = Set.empty

  // Variables mentioned in the UNION block that is currently being processed, so we can ensure that a variable
  // is bound before it is used in a FILTER. This is a stack of sets, with one element per level of union blocks.
  private var variablesInUnionBlocks: List[Set[QueryVariable]] = List.empty

  // variables the represent resource metadata
  private val resourceMetadataVariables = mutable.Set.empty[QueryVariable]

  // The query can set this to false to disable inference.
  var useInference = true

  /**
   * Transforms a [[org.knora.webapi.messages.util.search.StatementPattern]] in a WHERE clause into zero or more query patterns.
   *
   * @param statementPattern           the statement to be transformed.
   * @param inputOrderBy               the ORDER BY clause in the input query.
   * @param limitInferenceToOntologies ignored parameter in this implementation.
   * @return the result of the transformation.
   */
  override def transformStatementInWhere(
    statementPattern: StatementPattern[QueryIri],
    inputOrderBy: Seq[OrderCriterion],
    limitInferenceToOntologies: Option[Set[OntologyIri]] = None,
  ): Task[Seq[QueryPattern[SparqlIri]]] =
    // Include any statements needed to meet the user's search criteria, but not statements that would be needed for permission checking or
    // other information about the matching resources or values.
    processStatementPatternFromWhereClause(statementPattern = statementPattern, inputOrderBy = inputOrderBy)

  /**
   * Runs optimisations that take a Gravsearch query as input. An optimisation needs to be run here if
   * it uses the type inspection result that refers to the Gravsearch query.
   *
   * @param patterns the query patterns to be optimised.
   * @return the optimised query patterns.
   */
  override def optimiseQueryPatterns(patterns: Seq[QueryPattern[QueryIri]]): Task[Seq[QueryPattern[QueryIri]]] =
    ZIO.attempt(GravsearchQueryOptimisation.optimiseQueryPatterns(patterns, typeInspectionResult))

  override def transformOther(pattern: QueryPattern[QueryIri]): Task[Seq[QueryPattern[SparqlIri]]] =
    pattern match {
      case BindPattern(variable, expression) =>
        ZIO.succeed(Seq(BindPattern(variable, toSparqlIris(expression))))
      case other => ZIO.fail(AssertionException(s"Not a pattern that is transformed on its own: ${other.asText}"))
    }

  /**
   * Transforms a [[org.knora.webapi.messages.util.search.FilterPattern]] in a WHERE clause into zero or more statement patterns.
   *
   * @param filterPattern the filter to be transformed.
   * @return the result of the transformation.
   */
  override def transformFilter(filterPattern: FilterPattern[QueryIri]): Task[Seq[QueryPattern[SparqlIri]]] =
    ZIO.attempt {
      val filterExpression: TransformedFilterPattern =
        transformFilterPattern(filterPattern.expression, typeInspectionResult = typeInspectionResult, isTopLevel = true)

      filterExpression.expression match {
        case Some(expression) => filterExpression.additionalPatterns :+ FilterPattern(expression)

        case None => filterExpression.additionalPatterns // no FILTER expression given
      }

    }

  /**
   * When we enter a UNION block, pushes an empty collection of generated variables on to the stack
   * valueVariablesAutomaticallyGenerated.
   */
  override def enteringUnionBlock(): Task[Unit] = ZIO.attempt {
    valueVariablesAutomaticallyGenerated = Map
      .empty[QueryVariable, Set[GeneratedQueryVariable]] :: valueVariablesAutomaticallyGenerated

    variablesInUnionBlocks = Set.empty[QueryVariable] :: variablesInUnionBlocks
  }

  /**
   * When we leave a UNION block, pops that block's collection of generated variables off the
   * stack valueVariablesAutomaticallyGenerated.
   */
  override def leavingUnionBlock(): Task[Unit] = ZIO.attempt {
    valueVariablesAutomaticallyGenerated = valueVariablesAutomaticallyGenerated.tail

    variablesInUnionBlocks = variablesInUnionBlocks.tail
  }

  private def inUnionBlock: Boolean =
    variablesInUnionBlocks.nonEmpty

  /**
   * Saves a generated variable representing a value literal, if it hasn't been saved already.
   *
   * @param valueVar     the variable representing the value.
   * @param generatedVar the generated variable representing the value literal.
   * @param useInOrderBy if `true`, the generated variable can be used in ORDER BY.
   * @return `true` if the generated variable was saved, `false` if it had already been saved.
   */
  private def addGeneratedVariableForValueLiteral(
    valueVar: QueryVariable,
    generatedVar: QueryVariable,
    useInOrderBy: Boolean = true,
  ): Boolean = {
    val currentGeneratedVarsForBlock: Map[QueryVariable, Set[GeneratedQueryVariable]] =
      valueVariablesAutomaticallyGenerated.head

    val currentGeneratedVarsForValueVar: Set[GeneratedQueryVariable] =
      currentGeneratedVarsForBlock.getOrElse(valueVar, Set.empty[GeneratedQueryVariable])

    val newGeneratedVarsForBlock =
      if (
        !currentGeneratedVarsForValueVar.exists(currentGeneratedVar => currentGeneratedVar.variable == generatedVar)
      ) {
        currentGeneratedVarsForBlock + (valueVar -> (currentGeneratedVarsForValueVar + GeneratedQueryVariable(
          generatedVar,
          useInOrderBy,
        )))
      } else {
        currentGeneratedVarsForBlock
      }

    valueVariablesAutomaticallyGenerated = newGeneratedVarsForBlock :: valueVariablesAutomaticallyGenerated.tail

    newGeneratedVarsForBlock != currentGeneratedVarsForBlock
  }

  /**
   * Gets a saved generated variable representing a value literal, for use in ORDER BY.
   *
   * @param valueVar the variable representing the value.
   * @return a generated variable that represents a value literal and can be used in ORDER BY, or `None` if no such variable has been saved.
   */
  protected def getGeneratedVariableForValueLiteralInOrderBy(valueVar: QueryVariable): Option[QueryVariable] =
    valueVariablesAutomaticallyGenerated.head.get(valueVar) match {
      case Some(generatedVars: Set[GeneratedQueryVariable]) =>
        val generatedVarsForOrderBy: Set[QueryVariable] = generatedVars.filter(_.useInOrderBy).map(_.variable)

        if (generatedVarsForOrderBy.size > 1) {
          throw AssertionException(
            s"More than one variable was generated for the literal values of ${valueVar.asText} and marked for use in ORDER BY: ${generatedVarsForOrderBy.map(_.asText).mkString(", ")}",
          )
        }

        generatedVarsForOrderBy.headOption

      case None => Some(valueVar).filter(literalVariables.contains)
    }

  // Generated statements for date literals, so we don't generate the same statements twice.
  private val generatedDateStatements = mutable.Set.empty[StatementPattern[SparqlIri]]

  // Variables generated to represent marked-up text in standoff, so we don't generate the same variables twice.
  private val standoffMarkedUpVariables = mutable.Set.empty[QueryVariable]

  /**
   * The variable in the CONSTRUCT clause that represents the main resource.
   */
  val mainResourceVariable: QueryVariable =
    GravsearchQueryChecker.mainResourceVariable(constructClause).fold(error => throw error, identity)

  /**
   * Creates additional statements for a non property type (e.g., a resource).
   *
   * @param nonPropertyTypeInfo type information about non property type.
   * @param inputEntity         the [[Entity]] to make the statements about.
   * @return a sequence of [[QueryPattern]] representing the additional statements.
   */
  private def createAdditionalStatementsForNonPropertyType(
    nonPropertyTypeInfo: NonPropertyTypeInfo,
    inputEntity: Entity[SparqlIri],
  ): Seq[QueryPattern[SparqlIri]] =
    if (nonPropertyTypeInfo.isResourceType) {

      // inputEntity is either source or target of a linking property
      // create additional statements in order to query permissions and other information for a resource

      Seq(
        StatementPattern(
          subj = inputEntity,
          pred = IriRef(KnownIris.KnoraBase.IsDeleted),
          obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
        ),
      )
    } else {
      // inputEntity is target of a value property
      // properties are handled by `convertStatementForPropertyType`, no processing needed here

      Seq.empty[QueryPattern[SparqlIri]]
    }

  /**
   * Generates statements matching a `knora-base:LinkValue`.
   *
   * @param linkSource the resource that is the source of the link.
   * @param linkPred   the link predicate.
   * @param linkTarget the resource that is the target of the link.
   * @return statements matching the `knora-base:LinkValue` that describes the link.
   */
  private def generateStatementsForLinkValue(
    linkSource: Entity[SparqlIri],
    linkPred: QueryVariable | PropertyIri,
    linkTarget: Entity[SparqlIri],
  ): Seq[StatementPattern[SparqlIri]] = {
    // Generate a variable name representing the link value
    val linkValueObjVar: QueryVariable = SparqlTransformer.createUniqueVariableFromStatementForLinkValue(
      baseStatement = StatementPattern(
        subj = linkSource,
        pred = linkPred match {
          case variable: QueryVariable => variable
          case property: PropertyIri   => IriRef(property)
        },
        obj = linkTarget,
      ),
    )

    // create an Entity that connects the subject of the linking property with the link value object
    val linkValueProp: Entity[SparqlIri] = linkPred match {
      case linkingPropQueryVar: QueryVariable =>
        // Generate a variable name representing the link value property
        // in case FILTER patterns are given restricting the linking property's possible IRIs, the same variable will recreated when processing FILTER patterns
        createLinkValuePropertyVariableFromLinkingPropertyVariable(linkingPropQueryVar)

      case property: PropertyIri =>
        // convert the given linking property IRI to the corresponding link value property IRI
        // only matches the linking property's link value
        IriRef(property.toLinkValueProperty)
    }

    // Add statements that represent the link value's properties for the given linking property.
    // Do not check for the predicate, because inference would not work.
    // Instead, linkValueProp restricts the link value objects to be returned.
    // No need to check rdf:subject, because it has to be linkSource. But we have to check
    // rdf:object, because there could be different link values representing links from the
    // same source with the same property but with different targets.
    Seq(
      StatementPattern(subj = linkSource, pred = linkValueProp, obj = linkValueObjVar),
      StatementPattern(
        subj = linkValueObjVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.LinkValue),
      ),
      StatementPattern(
        subj = linkValueObjVar,
        pred = IriRef(KnownIris.KnoraBase.IsDeleted),
        obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
      ),
      StatementPattern(
        subj = linkValueObjVar,
        pred = IriRef(KnownIris.Rdf.Object),
        obj = linkTarget,
      ),
    )
  }

  private def convertStatementForPropertyType(inputOrderBy: Seq[OrderCriterion])(
    propertyTypeInfo: PropertyTypeInfo,
    statementPattern: StatementPattern[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): Seq[QueryPattern[SparqlIri]] = {

    /**
     * Ensures that if the object of a statement is a variable, and is used in the ORDER BY clause of the input query, the subject of the statement
     * is the main resource. Throws an exception otherwise.
     *
     * @param objectVar the variable that is the object of the statement.
     */
    def checkSubjectInOrderBy(objectVar: QueryVariable): Unit =
      statementPattern.subj match {
        case subjectVar: QueryVariable =>
          if (
            mainResourceVariable != subjectVar && inputOrderBy.exists(criterion => criterion.queryVariable == objectVar)
          ) {
            throw GravsearchException(
              s"Variable ${objectVar.asText} is used in ORDER BY, but does not represent a value of the main resource",
            )
          }

        case _ => ()
      }

    /**
     * Transforms a statement pointing to a list node so it matches also any of its subnodes.
     *
     * @return transformed statements.
     */
    def handleListNode(): Seq[StatementPattern[SparqlIri]] = {

      if (querySchema == ApiV2Simple) {
        throw GravsearchException("the method 'handleListNode' only works for the complex schema")
      }

      val listNodeStatement = toSparqlIris(statementPattern)

      // variable representing the list node to match for
      val listNodeVar: QueryVariable = SparqlTransformer.createUniqueVariableFromStatement(
        baseStatement = listNodeStatement,
        suffix = "listNodeVar",
      )

      // transforms the statement given in the input query so the list node and any of its subnodes are matched
      Seq(
        statementPatternToInternalSchema(statementPattern, typeInspectionResult).copy(obj = listNodeVar),
        StatementPattern(
          subj = listNodeStatement.obj,
          pred = IriRef(iri = KnownIris.KnoraBase.HasSubListNode, propertyPathOperator = Some('*')),
          obj = listNodeVar,
        ),
      )

    }

    val maybeSubjectType: Option[NonPropertyTypeInfo] =
      typeInspectionResult.getTypeOfEntity(statementPattern.subj) match {
        case Some(nonPropertyTypeInfo: NonPropertyTypeInfo) => Some(nonPropertyTypeInfo)
        case _                                              => None
      }

    // Is the subject of the statement a resource?
    if (maybeSubjectType.exists(_.isResourceType)) {
      // Yes. Is the object of the statement also a resource?
      if (propertyTypeInfo.objectIsResourceType) {
        // Yes. This is a link property. Make sure that the object is either an IRI or a variable (cannot be a literal).
        statementPattern.obj match {
          case _: IriRef[QueryIri]      => ()
          case objectVar: QueryVariable => checkSubjectInOrderBy(objectVar)
          case other                    =>
            throw GravsearchException(
              s"Object of a linking statement must be an IRI or a variable, but ${other.asText} given.",
            )
        }

        val linkPred = statementPattern.pred match {
          case variable: QueryVariable          => variable
          case IriRef(entity: QueriedEntity, _) => entity.asProperty
          case other                            =>
            throw GravsearchException(
              s"${other.asText} cannot be used between two resources, because it is not a link property",
            )
        }

        // Generate statement patterns to match the link value.
        val linkStatement       = toSparqlIris(statementPattern)
        val linkValueStatements = generateStatementsForLinkValue(
          linkSource = linkStatement.subj,
          linkPred = linkPred,
          linkTarget = linkStatement.obj,
        )

        // Add the input statement, which uses the link property, to the generated statements about the link value.
        statementPatternToInternalSchema(statementPattern, typeInspectionResult) +: linkValueStatements

      } else {
        // The subject is a resource, but the object isn't, so this isn't a link property.
        // Is the property a resource metadata property?
        statementPattern.pred match {
          case iriRef: IriRef[QueryIri]
              if GravsearchTypeInspectionUtil.ResourceMetadataPropertyAxioms.contains(iriRef.iri) =>
            // Yes. Store the variable if provided.
            val maybeObjectVar: Option[QueryVariable] = statementPattern.obj match {
              case queryVar: QueryVariable =>
                checkSubjectInOrderBy(queryVar)
                Some(queryVar)

              case _ => None
            }

            resourceMetadataVariables ++= maybeObjectVar

            // Just convert the statement pattern to the internal schema
            Seq(statementPatternToInternalSchema(statementPattern, typeInspectionResult))

          case _ =>
            //  The property is not a resource metadata property. Make sure the object is a variable.
            val objectVar: QueryVariable = statementPattern.obj match {
              case queryVar: QueryVariable =>
                checkSubjectInOrderBy(queryVar)
                queryVar

              case other =>
                throw GravsearchException(
                  s"Object of a value property statement must be a QueryVariable, but ${other.asText} given.",
                )
            }

            // Does the variable refer to a Knora value object? We assume it does if the query just uses the
            // simple schema. If the query uses the complex schema, check whether the property's object type is a
            // Knora API v2 value class.

            val objectVarIsValueObject = querySchema == ApiV2Simple ||
              OntologyConstants.KnoraApiV2Complex.ValueClasses.contains(propertyTypeInfo.objectTypeIri.value)

            if (objectVarIsValueObject) {
              // The variable refers to a value object.

              // Convert the statement to the internal schema, and add a statement to check that the value object is not marked as deleted.
              val valueObjectIsNotDeleted: StatementPattern[SparqlIri] = StatementPattern(
                subj = objectVar,
                pred = IriRef(KnownIris.KnoraBase.IsDeleted),
                obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
              )

              // check if the object var is used as a sort criterion
              val objectVarAsSortCriterionMaybe = inputOrderBy.find(criterion => criterion.queryVariable == objectVar)

              val orderByStatement: Option[QueryPattern[SparqlIri]] = if (objectVarAsSortCriterionMaybe.nonEmpty) {
                // it is used as a sort criterion, create an additional statement to get the literal value

                val criterion = objectVarAsSortCriterionMaybe.get

                val propertyIri: PropertyIri = typeInspectionResult.getTypeOfEntity(criterion.queryVariable) match {
                  case Some(nonPropertyTypeInfo: NonPropertyTypeInfo) =>
                    valueTypesToValuePredsForOrderBy
                      .getOrElse(
                        nonPropertyTypeInfo.typeIri.value,
                        throw GravsearchException(s"${criterion.queryVariable.asText} cannot be used in ORDER BY"),
                      )

                  case Some(_) =>
                    throw GravsearchException(
                      s"Variable ${criterion.queryVariable.asText} represents a property, and therefore cannot be used in ORDER BY",
                    )

                  case None =>
                    throw GravsearchException(s"No type information found for ${criterion.queryVariable.asText}")
                }

                // Generate the variable name.
                val variableForLiteral: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
                  criterion.queryVariable,
                  propertyIri.value,
                )

                // put the generated variable into a collection so it can be reused in `NonTriplestoreSpecificGravsearchToPrequeryGenerator.getOrderBy`
                // set to true when the variable already exists
                val variableForLiteralExists =
                  !addGeneratedVariableForValueLiteral(criterion.queryVariable, variableForLiteral)

                if (!variableForLiteralExists) {
                  // Generate a statement to get the literal value
                  val statementPatternForSortCriterion = StatementPattern(
                    subj = criterion.queryVariable,
                    pred = IriRef(propertyIri),
                    obj = variableForLiteral,
                  )
                  Some(statementPatternForSortCriterion)
                } else {
                  // statement has already been created
                  None
                }
              } else {
                // it is not a sort criterion
                None
              }

              Seq(
                statementPatternToInternalSchema(statementPattern, typeInspectionResult),
                valueObjectIsNotDeleted,
              ) ++ orderByStatement
            } else {
              // The variable doesn't refer to a value object. Just convert the statement pattern to the internal schema.
              Seq(statementPatternToInternalSchema(statementPattern, typeInspectionResult))
            }
        }
      }
    } else {
      // The subject isn't a resource, so it must be a value object or standoff node. Is the query in the complex schema?
      if (querySchema == ApiV2Complex) {
        // Yes. If the subject is a standoff tag and the object is a resource, that's an error, because the client
        // has to use the knora-api:standoffLink function instead.
        if (maybeSubjectType.exists(_.isStandoffTagType) && propertyTypeInfo.objectIsResourceType) {
          throw GravsearchException(
            s"Invalid statement pattern (use the knora-api:standoffLink function instead): ${statementPattern.asText.trim}",
          )
        } else {
          // Is the object of the statement a list node?
          propertyTypeInfo.objectTypeIri match {
            case typeIri if typeIri.value == OntologyConstants.KnoraApiV2Complex.ListNode =>
              // Yes, transform statement so it also matches any of the subnodes of the given node
              handleListNode()
            case _ =>
              // No, just convert the statement pattern to the internal schema.
              Seq(statementPatternToInternalSchema(statementPattern, typeInspectionResult))
          }

        }
      } else {
        // The query is in the simple schema, so the statement is invalid.
        throw GravsearchException(s"Invalid statement pattern: ${statementPattern.asText.trim}")
      }
    }
  }

  /**
   * Processes Gravsearch options.
   *
   * @param statementPattern the statement specifying the option to be set.
   */
  private def processGravsearchOption(statementPattern: StatementPattern[QueryIri]): Unit =
    statementPattern.pred match {
      case iriRef: IriRef[QueryIri] if OntologyConstants.KnoraApi.UseInferenceIris.contains(iriRef.iri.value) =>
        useInference = statementPattern.obj match {
          case xsdLiteral: XsdLiteral[QueryIri] if xsdLiteral.datatype.value == OntologyConstants.Xsd.Boolean =>
            xsdLiteral.value.toBoolean

          case other => throw GravsearchException(s"Invalid object for knora-api:useInference: ${other.asText}")
        }

      case other => throw GravsearchException(s"Invalid predicate for knora-api:GravsearchOptions: ${other.asText}")
    }

  /**
   * If we're in a UNION block, records any variables that are used in the specified statement,
   * so we can make sure that they're defined before they're used in a FILTER pattern.
   *
   * @param statementPattern the statement pattern being processed.
   */
  private def recordVariablesInUnionBlock(statementPattern: StatementPattern[QueryIri]): Unit = {
    def entityAsVariable(entity: Entity[QueryIri]): Option[QueryVariable] =
      entity match {
        case queryVariable: QueryVariable => Some(queryVariable)
        case _                            => None
      }

    // Are we in a UNION block?
    variablesInUnionBlocks match {
      case variablesInCurrentBlock :: tail =>
        // Yes. Collect any variables in the statement.
        val newVariablesInCurrentBlock: Set[QueryVariable] =
          variablesInCurrentBlock ++ entityAsVariable(statementPattern.subj) ++
            entityAsVariable(statementPattern.pred) ++
            entityAsVariable(statementPattern.obj)

        // Record them.
        variablesInUnionBlocks = newVariablesInCurrentBlock :: tail

      case Nil =>
        // No. Nothing to do here.
        ()
    }
  }

  private def recordLiteralVariables(statementPattern: StatementPattern[QueryIri]): Unit =
    statementPattern match {
      case StatementPattern(_, IriRef(pred, None), obj: QueryVariable) if pred.value == OntologyConstants.Rdfs.Label =>
        literalVariables += obj
      case _ => ()
    }

  private def processStatementPatternFromWhereClause(
    statementPattern: StatementPattern[QueryIri],
    inputOrderBy: Seq[OrderCriterion],
  ): Task[Seq[QueryPattern[SparqlIri]]] = ZIO.attempt(
    // Does this statement set a Gravsearch option?
    statementPattern.subj match {
      case iriRef: IriRef[QueryIri] if OntologyConstants.KnoraApi.GravsearchOptionsIris.contains(iriRef.iri.value) =>
        // Yes. Process the option.
        processGravsearchOption(statementPattern)
        Seq.empty[QueryPattern[SparqlIri]]

      case _ =>
        // No. look at the statement's subject, predicate, and object and generate additional statements if needed based on the given type information.
        // transform the originally given statement if necessary when processing the predicate

        // check if there exists type information for the given statement's subject
        val additionalStatementsForSubj: Seq[QueryPattern[SparqlIri]] = checkForNonPropertyTypeInfoForEntity(
          entity = statementPattern.subj,
          typeInspectionResult = typeInspectionResult,
          processedTypeInfo = processedTypeInformationKeysWhereClause,
          conversionFuncForNonPropertyType = createAdditionalStatementsForNonPropertyType,
        )

        // check if there exists type information for the given statement's object
        val additionalStatementsForObj: Seq[QueryPattern[SparqlIri]] = checkForNonPropertyTypeInfoForEntity(
          entity = statementPattern.obj,
          typeInspectionResult = typeInspectionResult,
          processedTypeInfo = processedTypeInformationKeysWhereClause,
          conversionFuncForNonPropertyType = createAdditionalStatementsForNonPropertyType,
        )

        // Add additional statements based on the whole input statement, e.g. to deal with the value object or the link value, and transform the original statement.
        val additionalStatementsForWholeStatement: Seq[QueryPattern[SparqlIri]] = checkForPropertyTypeInfoForStatement(
          statementPattern = statementPattern,
          typeInspectionResult = typeInspectionResult,
          conversionFuncForPropertyType = convertStatementForPropertyType(inputOrderBy),
        )

        // If we're in a UNION block, record any variables that are used in the statement,
        // so we can make sure that they're defined before they're used in a FILTER pattern.
        recordVariablesInUnionBlock(statementPattern)

        recordLiteralVariables(statementPattern)

        additionalStatementsForSubj ++ additionalStatementsForWholeStatement ++ additionalStatementsForObj
    },
  )

  /**
   * Creates additional statements for a given [[Entity]] based on type information using `conversionFuncForNonPropertyType`
   * for a non property type (e.g., a resource).
   *
   * @param entity                           the entity to be taken into consideration (a statement's subject or object).
   * @param typeInspectionResult             type information.
   * @param processedTypeInfo                the keys of type information that have already been looked at.
   * @param conversionFuncForNonPropertyType the function to use to create additional statements.
   * @return a sequence of [[QueryPattern]] representing the additional statements.
   */
  private def checkForNonPropertyTypeInfoForEntity(
    entity: Entity[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    processedTypeInfo: mutable.Set[TypeableEntity],
    conversionFuncForNonPropertyType: (NonPropertyTypeInfo, Entity[SparqlIri]) => Seq[QueryPattern[SparqlIri]],
  ): Seq[QueryPattern[SparqlIri]] = {
    val typesNotYetProcessed = typeInspectionResult.copy(entities = typeInspectionResult.entities -- processedTypeInfo)

    typesNotYetProcessed.getTypeOfEntity(entity) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) =>
        // add a TypeableEntity for subject to prevent duplicates
        processedTypeInfo += GravsearchTypeInspectionUtil.toTypeableEntity(entity)
        conversionFuncForNonPropertyType(nonPropInfo, resourceToSparqlIri(entity))

      case Some(other) => throw AssertionException(s"NonPropertyTypeInfo expected for $entity, got $other")

      case None => Seq.empty[QueryPattern[SparqlIri]]
    }
  }

  /**
   * Converts the given statement based on the given type information using `conversionFuncForPropertyType`.
   *
   * @param statementPattern              the statement to be converted.
   * @param typeInspectionResult          type information.
   * @param conversionFuncForPropertyType the function to use for the conversion.
   * @return a sequence of [[QueryPattern]] representing the converted statement.
   */
  private def checkForPropertyTypeInfoForStatement(
    statementPattern: StatementPattern[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    conversionFuncForPropertyType: (
      PropertyTypeInfo,
      StatementPattern[QueryIri],
      GravsearchTypeInspectionResult,
    ) => Seq[QueryPattern[SparqlIri]],
  ): Seq[QueryPattern[SparqlIri]] =
    typeInspectionResult.getTypeOfEntity(statementPattern.pred) match {
      case Some(propInfo: PropertyTypeInfo) =>
        // process type information for the predicate into additional statements
        conversionFuncForPropertyType(propInfo, statementPattern, typeInspectionResult)

      case Some(other) =>
        throw AssertionException(s"PropertyTypeInfo expected for ${statementPattern.pred}, got $other")

      case None =>
        // no type information given and thus no further processing needed, just return the originally given statement (e.g., rdf:type), converted to the internal schema.
        Seq(statementPatternToInternalSchema(statementPattern, typeInspectionResult))
    }

  // A Map of knora-api value types (both complex and simple) to the corresponding knora-base value predicates
  // that point to literals. This is used only for generating additional statements for ORDER BY clauses, so it only needs to include
  // types that have a meaningful order.
  private val valueTypesToValuePredsForOrderBy: Map[IRI, PropertyIri] = Map(
    OntologyConstants.KnoraApiV2Complex.BooleanValue -> KnownIris.KnoraBase.ValueHasBoolean,
    OntologyConstants.KnoraApiV2Complex.ColorValue   -> KnownIris.KnoraBase.ValueHasColor,
    OntologyConstants.KnoraApiV2Complex.DateValue    -> KnownIris.KnoraBase.ValueHasStartJDN,
    OntologyConstants.KnoraApiV2Complex.DecimalValue -> KnownIris.KnoraBase.ValueHasDecimal,
    OntologyConstants.KnoraApiV2Complex.GeonameValue -> KnownIris.KnoraBase.ValueHasGeonameCode,
    OntologyConstants.KnoraApiV2Complex.IntValue     -> KnownIris.KnoraBase.ValueHasInteger,
    OntologyConstants.KnoraApiV2Complex.TextValue    -> KnownIris.KnoraBase.ValueHasString,
    OntologyConstants.KnoraApiV2Complex.TimeValue    -> KnownIris.KnoraBase.ValueHasTimeStamp,
    OntologyConstants.KnoraApiV2Complex.UriValue     -> KnownIris.KnoraBase.ValueHasUri,
    OntologyConstants.KnoraApiV2Simple.Color         -> KnownIris.KnoraBase.ValueHasColor,
    OntologyConstants.KnoraApiV2Simple.Date          -> KnownIris.KnoraBase.ValueHasStartJDN,
    OntologyConstants.KnoraApiV2Simple.Geoname       -> KnownIris.KnoraBase.ValueHasGeonameCode,
    OntologyConstants.Xsd.Boolean                    -> KnownIris.KnoraBase.ValueHasBoolean,
    OntologyConstants.Xsd.Decimal                    -> KnownIris.KnoraBase.ValueHasDecimal,
    OntologyConstants.Xsd.Integer                    -> KnownIris.KnoraBase.ValueHasInteger,
    OntologyConstants.Xsd.String                     -> KnownIris.KnoraBase.ValueHasString,
    OntologyConstants.Xsd.Uri                        -> KnownIris.KnoraBase.ValueHasUri,
  )

  /**
   * Calls [[GravsearchQueryChecker.checkStatement]], then converts the specified statement pattern to the internal schema.
   *
   * @param statementPattern     the statement pattern to be converted.
   * @param typeInspectionResult the type inspection result.
   * @return the converted statement pattern.
   */
  private def statementPatternToInternalSchema(
    statementPattern: StatementPattern[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): StatementPattern[SparqlIri] = {
    GravsearchQueryChecker.checkStatement(
      statementPattern = statementPattern,
      querySchema = querySchema,
      typeInspectionResult = typeInspectionResult,
    )

    toSparqlIris(statementPattern)
  }

  /**
   * Given a variable representing a linking property, creates a variable representing the corresponding link value property.
   *
   * @param linkingPropertyQueryVariable variable representing a linking property.
   * @return variable representing the corresponding link value property.
   */
  private def createLinkValuePropertyVariableFromLinkingPropertyVariable(
    linkingPropertyQueryVariable: QueryVariable,
  ): QueryVariable =
    SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = linkingPropertyQueryVariable,
      propertyIri = OntologyConstants.KnoraBase.HasLinkToValue,
    )

  /**
   * Represents a transformed Filter expression and additional statement patterns that possibly had to be created during transformation.
   *
   * @param expression         the transformed FILTER expression. In some cases, a given FILTER expression is replaced by additional statements, but
   *                           only if it is the top-level expression in the FILTER.
   * @param additionalPatterns additionally created query patterns.
   */
  private case class TransformedFilterPattern(
    expression: Option[Expression[SparqlIri]],
    additionalPatterns: Seq[QueryPattern[SparqlIri]] = Seq.empty[QueryPattern[SparqlIri]],
  )

  /**
   * Handles query variables that represent properties in a [[FilterPattern]].
   *
   * @param queryVar           the query variable to be handled.
   * @param comparisonOperator the comparison operator used in the filter pattern.
   * @param iriRef             the IRI the property query variable is restricted to.
   * @return a [[TransformedFilterPattern]].
   */
  private def handlePropertyIriQueryVar(
    queryVar: QueryVariable,
    comparisonOperator: CompareExpressionOperator.Value,
    iriRef: IriRef[QueryIri],
  ) = {
    if (!QueryIri.isInSchema(iriRef.iri, querySchema))
      throw GravsearchException(s"Invalid schema for IRI: ${iriRef.asText}")

    // make sure that the comparison operator is a CompareExpressionOperator.EQUALS
    if (comparisonOperator != CompareExpressionOperator.EQUALS)
      throw GravsearchException(
        s"Comparison operator in a CompareExpression for a property type must be ${CompareExpressionOperator.EQUALS}, but '$comparisonOperator' given (for negations use 'FILTER NOT EXISTS')",
      )

    TransformedFilterPattern(
      Some(CompareExpression(queryVar, comparisonOperator, toSparqlIris(iriRef))),
    )
  }

  /**
   * Handles query variables that represent a list node label in a [[FilterPattern]].
   *
   * @param queryVar               the query variable to be handled.
   * @param comparisonOperator     the comparison operator used in the filter pattern.
   * @param literalValueExpression the label to match against.
   */
  private def handleListQueryVar(
    queryVar: QueryVariable,
    comparisonOperator: CompareExpressionOperator.Value,
    literalValueExpression: Expression[QueryIri],
  ): TransformedFilterPattern = {

    // make sure that the expression is a literal of the expected type
    val nodeLabel: String = literalValueExpression match {
      case xsdLiteral: XsdLiteral[QueryIri]
          if xsdLiteral.datatype.value == OntologyConstants.KnoraApiV2Simple.ListNode =>
        xsdLiteral.value

      case _ =>
        throw GravsearchException(s"Invalid type for literal ${OntologyConstants.KnoraApiV2Simple.ListNode}")
    }

    val validComparisonOperators = Set(CompareExpressionOperator.EQUALS)

    // check if comparison operator is supported
    if (!validComparisonOperators.contains(comparisonOperator))
      throw GravsearchException(
        s"Invalid operator '$comparisonOperator' in expression (allowed operators in this context are ${validComparisonOperators
            .map(op => "'" + op + "'")
            .mkString(", ")})",
      )

    // Generate a variable name representing the list node pointed to by the list value object
    val listNodeVar: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = queryVar,
      propertyIri = OntologyConstants.KnoraBase.ValueHasListNode,
    )

    // Generate variable name representing the label of the list node pointed to
    val listNodeLabel: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = queryVar,
      propertyIri = OntologyConstants.Rdfs.Label,
    )

    TransformedFilterPattern(
      // use the SPARQL-STR function because the list node label has a language tag
      Some(
        CompareExpression(
          StrFunction(listNodeLabel),
          comparisonOperator,
          XsdLiteral(nodeLabel, KnownIris.Xsd.String),
        ),
      ), // compares the provided literal to the value object's literal value
      Seq(
        // connects the query variable with the list node label
        StatementPattern(
          subj = queryVar,
          pred = IriRef(KnownIris.KnoraBase.ValueHasListNode),
          listNodeVar,
        ),
        StatementPattern(
          subj = listNodeVar,
          pred = IriRef(KnownIris.Rdfs.Label),
          obj = listNodeLabel,
        ),
      ),
    )
  }

  /**
   * Handles query variables that represent literals in a [[FilterPattern]].
   *
   * @param queryVar                 the query variable to be handled.
   * @param comparisonOperator       the comparison operator used in the filter pattern.
   * @param literalValueExpression   the literal provided in the [[FilterPattern]] as an [[Expression]].
   * @param xsdType                  valid xsd types of the literal.
   * @param valueHasProperty         the property of the value object pointing to the literal (in the internal schema).
   * @param validComparisonOperators a set of valid comparison operators, if to be restricted.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleLiteralQueryVar(
    queryVar: QueryVariable,
    comparisonOperator: CompareExpressionOperator.Value,
    literalValueExpression: Expression[QueryIri],
    xsdType: Set[IRI],
    valueHasProperty: PropertyIri,
    validComparisonOperators: Set[CompareExpressionOperator.Value] = Set.empty[CompareExpressionOperator.Value],
  ): TransformedFilterPattern = {

    // make sure that the expression is a literal of the expected type
    val literal: XsdLiteral[QueryIri] = literalValueExpression match {
      case xsdLiteral: XsdLiteral[QueryIri] if xsdType(xsdLiteral.datatype.value) => xsdLiteral

      case other =>
        throw GravsearchException(
          s"Invalid right argument ${other.asText} in comparison (allowed types in this context are ${xsdType.map(iri => s"<$iri>").mkString(", ")})",
        )
    }

    // check if comparison operator is supported for given type
    if (validComparisonOperators.nonEmpty && !validComparisonOperators(comparisonOperator))
      throw GravsearchException(
        s"Invalid operator '$comparisonOperator' in expression (allowed operators in this context are ${validComparisonOperators
            .map(op => "'" + op + "'")
            .mkString(", ")})",
      )

    // Does the variable refer to resource metadata?
    if (resourceMetadataVariables.contains(queryVar)) {
      // Yes. Leave the expression as is.
      TransformedFilterPattern(
        Some(CompareExpression(queryVar, comparisonOperator, toSparqlIris(literal))),
        Seq.empty,
      )
    } else {
      // The variable does not refer to resource metadata.
      // Generate a variable name representing the literal attached to the value object.
      val valueObjectLiteralVar: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
        base = queryVar,
        propertyIri = valueHasProperty.value,
      )

      // Add a statement to assign the literal to a variable, which we'll use in the transformed FILTER expression,
      // if that statement hasn't been added already.

      val statementToAddForValueHas: Seq[StatementPattern[SparqlIri]] =
        if (addGeneratedVariableForValueLiteral(queryVar, valueObjectLiteralVar)) {
          Seq(
            // connects the query variable with the value object (internal structure: values are represented as objects)
            StatementPattern(
              subj = queryVar,
              pred = IriRef(valueHasProperty),
              valueObjectLiteralVar,
            ),
          )
        } else {
          Seq.empty[StatementPattern[SparqlIri]]
        }

      TransformedFilterPattern(
        Some(
          CompareExpression(valueObjectLiteralVar, comparisonOperator, toSparqlIris(literal)),
        ), // compares the provided literal to the value object's literal value
        statementToAddForValueHas,
      )
    }
  }

  /**
   * Handles query variables that represent a date in a [[FilterPattern]].
   *
   * @param queryVar            the query variable to be handled.
   * @param comparisonOperator  the comparison operator used in the filter pattern.
   * @param dateValueExpression the date literal provided in the [[FilterPattern]] as an [[Expression]].
   * @return a [[TransformedFilterPattern]].
   */
  private def handleDateQueryVar(
    queryVar: QueryVariable,
    comparisonOperator: CompareExpressionOperator.Value,
    dateValueExpression: Expression[QueryIri],
  ): TransformedFilterPattern = {

    // make sure that the right argument is a string literal (dates are represented as knora date strings in knora-api simple)
    val dateStringLiteral: XsdLiteral[QueryIri] = dateValueExpression match {
      case dateStrLiteral: XsdLiteral[QueryIri]
          if dateStrLiteral.datatype.value == OntologyConstants.KnoraApiV2Simple.Date =>
        dateStrLiteral

      case other => throw GravsearchException(s"Invalid right argument ${other.asText} in date comparison")
    }

    // validate Knora date string
    val dateStr: String = ValuesValidator
      .validateDate(dateStringLiteral.value)
      .getOrElse(
        throw BadRequestException(s"${dateStringLiteral.value} is not a valid date string"),
      )

    // Convert it to Julian Day Numbers.
    val dateValueContent = DateValueContentV2.parse(dateStr)

    // Generate a variable name representing the period's start
    val dateValueHasStartVar = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = queryVar,
      propertyIri = OntologyConstants.KnoraBase.ValueHasStartJDN,
    )

    // sort dates by their period's start (in the prequery)
    // is set to `true` if the date value object var is a sort criterion and has been handled already
    val dateValVarExists: Boolean = !addGeneratedVariableForValueLiteral(queryVar, dateValueHasStartVar)

    // Generate a variable name representing the period's end
    val dateValueHasEndVar = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = queryVar,
      propertyIri = OntologyConstants.KnoraBase.ValueHasEndJDN,
    )

    // connects the value object with the periods start variable
    // only generate a new statement if it has not already been created when handling the sort criteria
    val dateValStartStatementOption: Option[StatementPattern[SparqlIri]] = if (!dateValVarExists) {
      Some(
        StatementPattern(
          subj = queryVar,
          pred = IriRef(KnownIris.KnoraBase.ValueHasStartJDN),
          obj = dateValueHasStartVar,
        ),
      )
    } else {
      None
    }

    // connects the value object with the periods end variable
    val dateValEndStatement = StatementPattern(
      subj = queryVar,
      pred = IriRef(KnownIris.KnoraBase.ValueHasEndJDN),
      obj = dateValueHasEndVar,
    )

    // process filter expression based on given comparison operator
    comparisonOperator match {

      case CompareExpressionOperator.EQUALS =>
        // any overlap in considered as equality
        val leftArgFilter = CompareExpression(
          XsdLiteral(dateValueContent.valueHasStartJDN.toString, KnownIris.Xsd.Integer),
          CompareExpressionOperator.LESS_THAN_OR_EQUAL_TO,
          dateValueHasEndVar,
        )

        val rightArgFilter = CompareExpression(
          XsdLiteral(dateValueContent.valueHasEndJDN.toString, KnownIris.Xsd.Integer),
          CompareExpressionOperator.GREATER_THAN_OR_EQUAL_TO,
          dateValueHasStartVar,
        )

        val filter = AndExpression(leftArgFilter, rightArgFilter)

        val statementsToAdd = (dateValStartStatementOption.toSeq :+ dateValEndStatement).filterNot(statement =>
          generatedDateStatements.contains(statement),
        )
        generatedDateStatements ++= statementsToAdd

        TransformedFilterPattern(
          Some(filter),
          statementsToAdd,
        )

      case CompareExpressionOperator.NOT_EQUALS =>
        // no overlap in considered as inequality (negation of equality)
        val leftArgFilter = CompareExpression(
          XsdLiteral(dateValueContent.valueHasStartJDN.toString, KnownIris.Xsd.Integer),
          CompareExpressionOperator.GREATER_THAN,
          dateValueHasEndVar,
        )

        val rightArgFilter = CompareExpression(
          XsdLiteral(dateValueContent.valueHasEndJDN.toString, KnownIris.Xsd.Integer),
          CompareExpressionOperator.LESS_THAN,
          dateValueHasStartVar,
        )

        val filter = OrExpression(leftArgFilter, rightArgFilter)

        val statementsToAdd = (dateValStartStatementOption.toSeq :+ dateValEndStatement).filterNot(statement =>
          generatedDateStatements.contains(statement),
        )
        generatedDateStatements ++= statementsToAdd

        TransformedFilterPattern(
          Some(filter),
          statementsToAdd,
        )

      case CompareExpressionOperator.LESS_THAN =>
        // period ends before indicated period
        val filter = CompareExpression(
          dateValueHasEndVar,
          CompareExpressionOperator.LESS_THAN,
          XsdLiteral(dateValueContent.valueHasStartJDN.toString, KnownIris.Xsd.Integer),
        )

        val statementsToAdd = (dateValStartStatementOption.toSeq :+ dateValEndStatement).filterNot(statement =>
          generatedDateStatements.contains(statement),
        ) // dateValStartStatement may be used as ORDER BY statement
        generatedDateStatements ++= statementsToAdd

        TransformedFilterPattern(
          Some(filter),
          statementsToAdd,
        )

      case CompareExpressionOperator.LESS_THAN_OR_EQUAL_TO =>
        // period ends before indicated period or equals it (any overlap)
        val filter = CompareExpression(
          dateValueHasStartVar,
          CompareExpressionOperator.LESS_THAN_OR_EQUAL_TO,
          XsdLiteral(dateValueContent.valueHasEndJDN.toString, KnownIris.Xsd.Integer),
        )

        val statementToAdd =
          if (
            dateValStartStatementOption.nonEmpty && !generatedDateStatements.contains(dateValStartStatementOption.get)
          ) {
            generatedDateStatements += dateValStartStatementOption.get
            Seq(dateValStartStatementOption.get)
          } else {
            Seq.empty[StatementPattern[SparqlIri]]
          }

        TransformedFilterPattern(
          Some(filter),
          statementToAdd,
        )

      case CompareExpressionOperator.GREATER_THAN =>
        // period starts after end of indicated period
        val filter = CompareExpression(
          dateValueHasStartVar,
          CompareExpressionOperator.GREATER_THAN,
          XsdLiteral(dateValueContent.valueHasEndJDN.toString, KnownIris.Xsd.Integer),
        )

        val statementToAdd =
          if (
            dateValStartStatementOption.nonEmpty && !generatedDateStatements.contains(dateValStartStatementOption.get)
          ) {
            generatedDateStatements += dateValStartStatementOption.get
            Seq(dateValStartStatementOption.get)
          } else {
            Seq.empty[StatementPattern[SparqlIri]]
          }

        TransformedFilterPattern(
          Some(filter),
          statementToAdd,
        )

      case CompareExpressionOperator.GREATER_THAN_OR_EQUAL_TO =>
        // period starts after indicated period or equals it (any overlap)
        val filter = CompareExpression(
          dateValueHasEndVar,
          CompareExpressionOperator.GREATER_THAN_OR_EQUAL_TO,
          XsdLiteral(dateValueContent.valueHasStartJDN.toString, KnownIris.Xsd.Integer),
        )

        val statementsToAdd = (dateValStartStatementOption.toSeq :+ dateValEndStatement).filterNot(statement =>
          generatedDateStatements.contains(statement),
        ) // dateValStartStatement may be used as ORDER BY statement
        generatedDateStatements ++= statementsToAdd

        TransformedFilterPattern(
          Some(filter),
          statementsToAdd,
        )

      case other => throw GravsearchException(s"Invalid operator '$other' in date comparison")

    }

  }

  /**
   * Handles a [[FilterPattern]] containing a query variable.
   *
   * @param queryVar             the query variable.
   * @param compareExpression    the filter pattern's compare expression.
   * @param typeInspectionResult the type inspection results.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleQueryVar(
    queryVar: QueryVariable,
    compareExpression: CompareExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): TransformedFilterPattern = {

    typeInspectionResult.getTypeOfEntity(queryVar) match {
      case Some(typeInfo) =>
        // Does queryVar represent a property?
        typeInfo match {
          case _: PropertyTypeInfo =>
            // Yes. The right argument must be an IRI restricting the property variable to a certain property.
            compareExpression.rightArg match {
              case iriRef: IriRef[QueryIri] =>
                handlePropertyIriQueryVar(
                  queryVar = queryVar,
                  comparisonOperator = compareExpression.operator,
                  iriRef = iriRef,
                )

              case other =>
                throw GravsearchException(
                  s"Invalid right argument ${other.asText} in comparison (expected a property IRI)",
                )
            }

          case nonPropInfo: NonPropertyTypeInfo =>
            // queryVar doesn't represent a property. Does it represent a resource?
            if (nonPropInfo.isResourceType) {
              // Yes. If the right argument is a variable or IRI, keep the expression as is. We know that the types of the
              // arguments are consistent, because this already been checked during type inspection.
              compareExpression.rightArg match {
                case _: QueryVariable | _: IriRef[QueryIri] =>
                  TransformedFilterPattern(Some(toSparqlIris(compareExpression)))
                case other =>
                  throw GravsearchException(
                    s"Invalid right argument ${other.asText} in comparison (expected a variable or IRI representing a resource)",
                  )
              }
            } else if (querySchema == ApiV2Simple) { // The left operand doesn't represent a resource. Is the query using the API v2 simple schema?
              // Yes. Depending on the value type, transform the given Filter pattern.
              // Add an extra level by getting the value literal from the value object.
              // If queryVar refers to a value object as a literal, for the value literal an extra variable has to be created, taking its type into account.
              nonPropInfo.typeIri.value match {

                case OntologyConstants.Xsd.Integer =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(OntologyConstants.Xsd.Integer),
                    valueHasProperty = KnownIris.KnoraBase.ValueHasInteger,
                  )

                case OntologyConstants.Xsd.Decimal =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(
                      OntologyConstants.Xsd.Decimal,
                      OntologyConstants.Xsd.Integer,
                    ), // an integer literal is also valid
                    valueHasProperty = KnownIris.KnoraBase.ValueHasDecimal,
                  )

                case OntologyConstants.Xsd.DateTimeStamp =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(OntologyConstants.Xsd.DateTimeStamp),
                    valueHasProperty = KnownIris.KnoraBase.ValueHasTimeStamp,
                  )

                case OntologyConstants.Xsd.Boolean =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(OntologyConstants.Xsd.Boolean),
                    valueHasProperty = KnownIris.KnoraBase.ValueHasBoolean,
                    validComparisonOperators =
                      Set(CompareExpressionOperator.EQUALS, CompareExpressionOperator.NOT_EQUALS),
                  )

                case OntologyConstants.Xsd.String =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(OntologyConstants.Xsd.String),
                    valueHasProperty = KnownIris.KnoraBase.ValueHasString,
                    validComparisonOperators =
                      Set(CompareExpressionOperator.EQUALS, CompareExpressionOperator.NOT_EQUALS),
                  )

                case OntologyConstants.Xsd.Uri =>
                  handleLiteralQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                    xsdType = Set(OntologyConstants.Xsd.Uri),
                    valueHasProperty = KnownIris.KnoraBase.ValueHasUri,
                    validComparisonOperators =
                      Set(CompareExpressionOperator.EQUALS, CompareExpressionOperator.NOT_EQUALS),
                  )

                case OntologyConstants.KnoraApiV2Simple.Date =>
                  handleDateQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    dateValueExpression = compareExpression.rightArg,
                  )

                case OntologyConstants.KnoraApiV2Simple.ListNode =>
                  handleListQueryVar(
                    queryVar = queryVar,
                    comparisonOperator = compareExpression.operator,
                    literalValueExpression = compareExpression.rightArg,
                  )

                case other => throw NotImplementedException(s"Value type $other not supported in FilterExpression")
              }
            } else {
              // The query is using the complex schema. Keep the expression as it is.
              TransformedFilterPattern(Some(toSparqlIris(compareExpression)))
            }
        }

      case None =>
        throw GravsearchException(s"No type information found about ${queryVar.asText}")
    }
  }

  /**
   * Handles the use of the SPARQL lang function in a [[FilterPattern]].
   *
   * @param langFunctionCall     the lang function call to be handled.
   * @param compareExpression    the filter pattern's compare expression.
   * @param typeInspectionResult the type inspection results.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleLangFunctionCall(
    langFunctionCall: LangFunction,
    compareExpression: CompareExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): TransformedFilterPattern = {

    if (querySchema == ApiV2Complex) {
      throw GravsearchException(
        s"The lang function is not allowed in a Gravsearch query that uses the API v2 complex schema",
      )
    }

    // make sure that the query variable represents a text value
    typeInspectionResult.getTypeOfEntity(langFunctionCall.textValueVar) match {
      case Some(typeInfo) =>
        typeInfo match {

          case nonPropInfo: NonPropertyTypeInfo =>
            nonPropInfo.typeIri.value match {

              case OntologyConstants.Xsd.String => () // xsd:string is expected

              case _ => throw GravsearchException(s"${langFunctionCall.textValueVar.asText} must be an xsd:string")
            }

          case _ => throw GravsearchException(s"${langFunctionCall.textValueVar.asText} must be an xsd:string")
        }

      case None =>
        throw GravsearchException(s"No type information found about ${langFunctionCall.textValueVar.asText}")
    }

    // comparison operator must be '=' or '!='
    if (
      !Set(CompareExpressionOperator.EQUALS, CompareExpressionOperator.NOT_EQUALS).contains(compareExpression.operator)
    )
      throw GravsearchException(s"Comparison operator must be '=' or '!=' for use with a 'lang' function call")

    val langLiteral: XsdLiteral[QueryIri] = compareExpression.rightArg match {
      case strLiteral: XsdLiteral[QueryIri] if strLiteral.datatype.value == OntologyConstants.Xsd.String => strLiteral

      case _ =>
        throw GravsearchException(
          s"Right argument of comparison statement must be a string literal for use with 'lang' function call",
        )
    }

    // Generate a variable name representing the language of the text value
    val textValHasLanguage: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      langFunctionCall.textValueVar,
      OntologyConstants.KnoraBase.ValueHasLanguage,
    )

    // Add a statement to assign the literal to a variable, which we'll use in the transformed FILTER expression,
    // if that statement hasn't been added already.
    val statementToAddForValueHasLanguage =
      if (
        addGeneratedVariableForValueLiteral(
          valueVar = langFunctionCall.textValueVar,
          generatedVar = textValHasLanguage,
          useInOrderBy = false,
        )
      ) {
        Seq(
          // connects the value object with the value language code
          StatementPattern(
            subj = langFunctionCall.textValueVar,
            pred = IriRef(KnownIris.KnoraBase.ValueHasLanguage),
            textValHasLanguage,
          ),
        )
      } else {
        Seq.empty[StatementPattern[SparqlIri]]
      }

    TransformedFilterPattern(
      Some(CompareExpression(textValHasLanguage, compareExpression.operator, toSparqlIris(langLiteral))),
      statementToAddForValueHasLanguage,
    )

  }

  /**
   * Handles the use of the SPARQL regex function in a [[FilterPattern]].
   *
   * @param regexFunctionCall    the regex function call to be handled.
   * @param typeInspectionResult the type inspection results.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleRegexFunctionCall(
    regexFunctionCall: RegexFunction[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): TransformedFilterPattern =
    // If the query uses the API v2 complex schema, leave the function call as it is.
    if (querySchema == ApiV2Complex) {
      TransformedFilterPattern(Some(toSparqlIris(regexFunctionCall)))
    } else {
      // If the query uses only the simple schema, transform the function call.

      // Make sure that the first argument of the regex function is a query variable.
      val regexQueryVar: QueryVariable = regexFunctionCall.textExpr match {
        case queryVar: QueryVariable => queryVar
        case _                       => throw GravsearchException(s"First argument of regex function must be a variable")
      }

      // make sure that the query variable (first argument of regex function) represents string literal
      typeInspectionResult.getTypeOfEntity(regexQueryVar) match {
        case Some(typeInfo) =>
          typeInfo match {

            case nonPropInfo: NonPropertyTypeInfo =>
              nonPropInfo.typeIri.value match {

                case OntologyConstants.Xsd.String =>
                  () // xsd:string is expected, TODO: should also xsd:anyUri be allowed?

                case _ => throw GravsearchException(s"${regexQueryVar.asText} must be of type xsd:string")
              }

            case _ => throw GravsearchException(s"${regexQueryVar.asText} must be of type NonPropertyTypeInfo")
          }

        case None =>
          throw GravsearchException(s"No type information found about ${regexQueryVar.asText}")
      }

      // Does the variable refer to resource metadata?
      if (resourceMetadataVariables.contains(regexQueryVar)) {
        // Yes. Leave the expression as is.
        TransformedFilterPattern(
          Some(RegexFunction(regexQueryVar, regexFunctionCall.pattern, regexFunctionCall.modifier)),
          Seq.empty,
        )
      } else {
        // No, it refers to a TextValue. Generate a variable name representing the string literal.
        val textValHasString: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
          base = regexQueryVar,
          propertyIri = OntologyConstants.KnoraBase.ValueHasString,
        )

        // Add a statement to assign the literal to a variable, which we'll use in the transformed FILTER expression,
        // if that statement hasn't been added already.
        val statementToAddForValueHasString: Seq[StatementPattern[SparqlIri]] =
          if (addGeneratedVariableForValueLiteral(regexQueryVar, textValHasString)) {
            Seq(
              // connects the value object with the value literal
              StatementPattern(
                subj = regexQueryVar,
                pred = IriRef(KnownIris.KnoraBase.ValueHasString),
                textValHasString,
              ),
            )
          } else {
            Seq.empty[StatementPattern[SparqlIri]]
          }

        TransformedFilterPattern(
          Some(RegexFunction(textValHasString, regexFunctionCall.pattern, regexFunctionCall.modifier)),
          statementToAddForValueHasString,
        )

      }
    }

  /**
   * Handles the function `knora-api:matchText` in the simple schema.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchTextFunctionInSimpleSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Complex) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the complex schema; use <${OntologyConstants.KnoraApiV2Complex.MatchTextFunction}> instead",
      )
    }

    // The match function must be the top-level expression, otherwise boolean logic won't work properly.
    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    // two arguments are expected: the first must be a variable representing a string value,
    // the second must be a string literal

    if (functionCallExpression.args.size != 2)
      throw GravsearchException(s"Two arguments are expected for ${functionIri.asText}")

    // a QueryVariable expected to represent a text value
    val textValueVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(textValueVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) =>
        nonPropInfo.typeIri.value match {

          case OntologyConstants.Xsd.String => () // xsd:string is expected, TODO: should also xsd:anyUri be allowed?

          case _ => throw GravsearchException(s"${textValueVar.asText} must be an xsd:string")
        }

      case _ => throw GravsearchException(s"${textValueVar.asText} must be an xsd:string")
    }

    val searchTerm: XsdLiteral[QueryIri] =
      functionCallExpression.getArgAsLiteral(1, xsdDatatype = KnownIris.Xsd.String)

    // Replace the filter with a Lucene statement.
    TransformedFilterPattern(
      None, // FILTER has been replaced by statements
      lucenePattern(textValueVar, searchTerm.value, valueDataGraphs(textValueVar)),
    )
  }

  /**
   * Handles the function `knora-api:matchText` in the complex schema.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchTextFunctionInComplexSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the simple schema; use <${OntologyConstants.KnoraApiV2Simple.MatchTextFunction}> instead",
      )
    }

    // The match function must be the top-level expression, otherwise boolean logic won't work properly.
    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    // two arguments are expected: the first must be a variable representing a text value,
    // the second must be a string literal

    if (functionCallExpression.args.size != 2)
      throw GravsearchException(s"Two arguments are expected for ${functionIri.asText}")

    // a QueryVariable expected to represent a text value
    val textValueVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(textValueVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) =>
        nonPropInfo.typeIri.value match {

          case OntologyConstants.KnoraApiV2Complex.TextValue => ()

          case _ => throw GravsearchException(s"${textValueVar.asText} must be a knora-api:TextValue")
        }

      case _ => throw GravsearchException(s"${textValueVar.asText} must be a knora-api:TextValue")
    }

    val searchTerm: XsdLiteral[QueryIri] =
      functionCallExpression.getArgAsLiteral(1, xsdDatatype = KnownIris.Xsd.String)

    // Replace the filter with a Lucene statement.
    TransformedFilterPattern(
      None, // FILTER has been replaced by statements
      lucenePattern(textValueVar, searchTerm.value, valueDataGraphs(textValueVar)),
    )
  }

  /**
   * Handles the function `knora-api:matchTextInStandoff`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchTextInStandoffFunction(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the simple schema",
      )
    }

    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    // Three arguments are expected:
    // 1. a variable representing the text value
    // 2. a variable representing the standoff tag
    // 3. a string literal containing space-separated search terms

    if (functionCallExpression.args.size != 3)
      throw GravsearchException(s"Three arguments are expected for ${functionIri.asText}")

    // a QueryVariable expected to represent a text value
    val textValueVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(textValueVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) =>
        nonPropInfo.typeIri.value match {

          case OntologyConstants.KnoraApiV2Complex.TextValue => ()

          case _ => throw GravsearchException(s"${textValueVar.asText} must be a knora-api:TextValue")
        }

      case _ => throw GravsearchException(s"${textValueVar.asText} must be a knora-api:TextValue")
    }

    val textValHasString: QueryVariable = SparqlTransformer.createUniqueVariableNameFromEntityAndProperty(
      base = textValueVar,
      propertyIri = OntologyConstants.KnoraBase.ValueHasString,
    )

    // Generate a statement to assign the literal to a variable, if that statement hasn't been added already.
    val valueHasStringStatement = if (addGeneratedVariableForValueLiteral(textValueVar, textValHasString)) {
      Some(
        StatementPattern(
          subj = textValueVar,
          pred = IriRef(KnownIris.KnoraBase.ValueHasString),
          textValHasString,
        ),
      )
    } else {
      None
    }

    // A string literal representing the search terms.
    val searchTermStr: XsdLiteral[QueryIri] =
      functionCallExpression.getArgAsLiteral(pos = 2, xsdDatatype = KnownIris.Xsd.String)

    val searchTerms: LuceneQueryString = LuceneQueryString(searchTermStr.value)

    // Generate a Lucene statement, to assert that text value contains the search terms.
    val luceneStatement = lucenePattern(
      textValueVar,
      searchTermStr.value,
      valueDataGraphs(textValueVar),
    )

    // Generate query patterns to assign the text in the standoff tag to a variable, if we
    // haven't done so already.

    // A variable representing the standoff tag.
    val standoffTagVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 1)

    val startVariable = QueryVariable(standoffTagVar.variableName + "__start")
    val endVariable   = QueryVariable(standoffTagVar.variableName + "__end")

    val markedUpPatternsToAdd: Seq[QueryPattern[SparqlIri]] = if (!standoffMarkedUpVariables.contains(startVariable)) {
      standoffMarkedUpVariables += startVariable

      Seq(
        // ?standoffTag knora-base:standoffTagHasStart ?standoffTag__start .
        StatementPattern(
          standoffTagVar,
          IriRef(KnownIris.KnoraBase.StandoffTagHasStart),
          startVariable,
        ),
        // ?standoffTag knora-base:standoffTagHasEnd ?standoffTag__end .
        StatementPattern(
          standoffTagVar,
          IriRef(KnownIris.KnoraBase.StandoffTagHasEnd),
          endVariable,
        ),
      )
    } else {
      Seq.empty[QueryPattern[SparqlIri]]
    }

    // Generate a FILTER pattern for each search term, using the regex function to assert that the text in the
    // standoff tag contains the term:
    // FILTER REGEX(SUBSTR(?textValueStr, ?standoffTag__start + 1, ?standoffTag__end - ?standoffTag__start), 'term', "i")
    // TODO: each term is read as a regex, not as Lucene syntax (a phrase's quotes stay in the pattern).
    val regexFilters: Seq[FilterPattern[SparqlIri]] = searchTerms.getSingleTerms.map { (term: String) =>
      FilterPattern(
        expression = RegexFunction(
          textExpr = SubStrFunction(
            textLiteralVar = textValHasString,
            startExpression = ArithmeticExpression(
              leftArg = startVariable,
              operator = PlusOperator,
              rightArg = IntegerLiteral(1),
            ),
            lengthExpression = ArithmeticExpression(
              leftArg = endVariable,
              operator = MinusOperator,
              rightArg = startVariable,
            ),
          ),
          pattern = term,
          modifier = Some("i"),
        ),
      )
    }

    TransformedFilterPattern(
      expression = None, // The expression has been replaced by additional patterns.
      additionalPatterns = valueHasStringStatement.toSeq ++ luceneStatement ++ markedUpPatternsToAdd ++ regexFilters,
    )
  }

  /**
   * Checks that the query is in the simple schema, then calls `handleMatchLabelFunction`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchLabelFunctionInSimpleSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Complex) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the complex schema; use <${OntologyConstants.KnoraApiV2Complex.MatchLabelFunction}> instead",
      )
    }

    handleMatchLabelFunction(
      functionCallExpression = functionCallExpression,
      typeInspectionResult = typeInspectionResult,
      isTopLevel = isTopLevel,
    )
  }

  /**
   * Checks that the query is in the complex schema, then calls `handleMatchLabelFunction`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchLabelFunctionInComplexSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the simple schema; use <${OntologyConstants.KnoraApiV2Simple.MatchLabelFunction}> instead",
      )
    }

    handleMatchLabelFunction(
      functionCallExpression = functionCallExpression,
      typeInspectionResult = typeInspectionResult,
      isTopLevel = isTopLevel,
    )
  }

  /**
   * Handles the function `knora-api:matchLabel` in either schema.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchLabelFunction(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    // The matchLabel function must be the top-level expression, otherwise boolean logic won't work properly.
    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    // Two arguments are expected:
    // 1. a variable representing a resource
    // 2. a string literal

    if (functionCallExpression.args.size != 2)
      throw GravsearchException(s"Two arguments are expected for ${functionIri.asText}")

    // A QueryVariable expected to represent a resource.
    val resourceVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(resourceVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) if nonPropInfo.isResourceType => ()
      case _                                                                    => throw GravsearchException(s"${resourceVar.asText} must be a knora-api:Resource")
    }

    // Add an optional statement to assign the literal to a variable, which we can pass to LuceneQueryPattern,
    // if that statement hasn't been added already.

    val searchTerm: XsdLiteral[QueryIri] =
      functionCallExpression.getArgAsLiteral(1, xsdDatatype = KnownIris.Xsd.String)

    // Replace the filter with a Lucene search statement.
    TransformedFilterPattern(
      None, // The FILTER has been replaced by statements.
      lucenePattern(resourceVar, searchTerm.value, resourceDataGraphs(resourceVar)),
    )
  }

  /** With `dataGraphs`, the `text:query` statement alone is wrapped in a [[GraphPattern]] over them. */
  private def lucenePattern(
    subj: QueryVariable,
    queryString: String,
    dataGraphs: Option[DataGraphs],
  ): Seq[QueryPattern[SparqlIri]] = {
    val lookup = StatementPattern(
      subj = subj, // In Fuseki, an index entry is associated with an entity that has a literal.
      pred = IriRef(KnownIris.Fuseki.LuceneQuery),
      obj = LuceneQueryArgs(queryString, OntologyConstants.Fuseki.luceneHitLimit),
    )
    Seq(GraphPattern.scoped(lookup, dataGraphs))
  }

  /*
   * The data graphs a Lucene lookup is scoped to: only with a [[LuceneScope]], and only for a lookup anchored on the
   * main resource. A lookup anchored elsewhere stays unscoped, since links may cross projects. Every Lucene-backed
   * function picks one of the two: `resourceDataGraphs` for a resource-anchored lookup, `valueDataGraphs` for a
   * value-anchored one.
   */
  private def resourceDataGraphs(resourceVar: QueryVariable): Option[DataGraphs] =
    luceneScope.filter(_ => resourceVar == mainResourceVariable).map(_.dataGraphs)

  private def valueDataGraphs(valueVar: QueryVariable): Option[DataGraphs] =
    luceneScope.filter(_ => mainResourceAnchoredValues.contains(valueVar)).map(_.dataGraphs)

  // Read from the input WHERE, never from state filled during generation, which is incomplete at a FILTER.
  private lazy val mainResourceAnchoredValues: Set[QueryVariable] =
    luceneScope.fold(Set.empty[QueryVariable])(scope =>
      LuceneScope.mainResourceAnchoredValues(scope.inputWhere, mainResourceVariable),
    )

  // Fixed suffix for the internal variables introduced by the matchFulltext expansion. A fixed suffix
  // is safe because at most one matchFulltext call is allowed per query (D5 below), so there is never
  // more than one expansion whose internal variables could collide.
  private val matchFulltextVariableSuffix = "__matchFulltext"

  // The lookup of the query's single permitted matchFulltext call; once set, a second call is rejected: the
  // performance spike for DEV-6715 measured a second call at 17-38s, since Jena substitution-joins the second
  // block, re-running its Lucene lookups per candidate row of the first.
  private var recordedMatchFulltextLookup: Option[MatchFulltextLookup] = None

  /**
   * The query's `matchFulltext` lookup, if it has one; the caller runs the prequery behind the fulltext breadth guard
   * with it. Complete only once the whole query has been traversed.
   */
  def matchFulltextLookup: Option[MatchFulltextLookup] = recordedMatchFulltextLookup

  /**
   * Checks that the query is in the simple schema, then calls `handleMatchFulltextFunction`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchFulltextFunctionInSimpleSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Complex) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the complex schema; use <${OntologyConstants.KnoraApiV2Complex.MatchFulltextFunction}> instead",
      )
    }

    handleMatchFulltextFunction(
      functionCallExpression = functionCallExpression,
      typeInspectionResult = typeInspectionResult,
      isTopLevel = isTopLevel,
    )
  }

  /**
   * Checks that the query is in the complex schema, then calls `handleMatchFulltextFunction`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchFulltextFunctionInComplexSchema(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the simple schema; use <${OntologyConstants.KnoraApiV2Simple.MatchFulltextFunction}> instead",
      )
    }

    handleMatchFulltextFunction(
      functionCallExpression = functionCallExpression,
      typeInspectionResult = typeInspectionResult,
      isTopLevel = isTopLevel,
    )
  }

  /**
   * Handles the function `knora-api:matchFulltext` in either schema. Replaces the FILTER with an
   * index-anchored expansion giving exact match-semantics parity with `GET /v2/search/{term}`:
   * the resource variable is bound only to resources for which the fulltext index matches the
   * resource's label, one of its text values, one of its value comments, or a list node (including
   * sub-nodes) referenced by one of its list values.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleMatchFulltextFunction(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    // The matchFulltext function must be the top-level expression, otherwise boolean logic won't work properly.
    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    if (recordedMatchFulltextLookup.isDefined) {
      throw GravsearchException(s"Function ${functionIri.asText} may only be used once per query")
    }

    // Two arguments are expected:
    // 1. a variable representing a resource
    // 2. a string literal search term

    if (functionCallExpression.args.size != 2)
      throw GravsearchException(s"Two arguments are expected for ${functionIri.asText}")

    // A QueryVariable expected to represent a resource.
    val resourceVar: QueryVariable = functionCallExpression.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(resourceVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) if nonPropInfo.isResourceType => ()
      case _                                                                    => throw GravsearchException(s"${resourceVar.asText} must be a knora-api:Resource")
    }

    val searchTerm: String =
      functionCallExpression.getArgAsLiteral(1, xsdDatatype = KnownIris.Xsd.String).value

    // Mirrors the fulltext endpoint's own search-string validation (SearchResponderV2.validateSearchString).
    if (searchTerm.isEmpty || searchTerm.contains("\r")) {
      throw GravsearchException(s"Invalid search string for ${functionIri.asText}: '$searchTerm'")
    }
    if (searchTerm.length < searchValueMinLength) {
      throw GravsearchException(
        s"A search value for ${functionIri.asText} is expected to have at least length of $searchValueMinLength, but '$searchTerm' given of length ${searchTerm.length}.",
      )
    }

    recordedMatchFulltextLookup = Some(
      MatchFulltextLookup(LuceneQueryString(searchTerm), resourceDataGraphs(resourceVar)),
    )

    // Replace the filter with the fulltext-index-anchored expansion.
    TransformedFilterPattern(
      None, // The FILTER has been replaced by statements.
      Seq(matchFulltextExpansion(resourceVar, searchTerm)),
    )
  }

  /**
   * Builds the fulltext-index-anchored expansion for `matchFulltext`, mirroring the WHERE core of
   * [[org.knora.webapi.slice.search.repo.SearchFulltextQuery]]: a deduplicated Lucene hit anchors the match, and
   * two OPTIONAL blocks resolve it to a containing resource — either the resource that owns the matched value (a
   * text value or a value comment; the match may also be the resource itself via its label, handled by the final
   * COALESCE fallback), or the resource that references the matched list node (including sub-nodes) via a list
   * value. COALESCE picks whichever resolved.
   *
   * Resource-ness and value-ness are probed with `knora-base:creationDate` / `knora-base:valueCreationDate`
   * instead of walking `rdfs:subClassOf*` per Lucene hit, exactly as `SearchFulltextQuery` does (DEV-6864; see the
   * comment there for why the substitutions are exact). On stage this made the prequery 3-12x faster with identical
   * results (DEV-7491).
   *
   * TODO(DEV-6850): the creationDate / valueCreationDate probes are a stopgap, shared with `SearchFulltextQuery` and
   * `SearchQueries.selectCountByLabel`; replace all three with DEV-6850's shared resource / value guard.
   *
   * The whole block is wrapped in an opaque [[GroupPattern]] so it survives unmodified: its `BIND` would otherwise
   * be hoisted above the `OPTIONAL`s it depends on by the optimizer passes. See
   * docs/05-internals/design/api-v2/gravsearch.md for the full rationale.
   *
   * With a [[LuceneScope]] and `resourceVar` the main resource, only the Lucene statement goes into the scope's
   * data graphs (see [[matchFulltextLuceneLookup]]); the branches, the `BIND` and the `creationDate` probe stay on the
   * union graph. With `limitToProject`, the main resource's `attachedToProject` stays too: it is what restricts a
   * lookup anchored elsewhere, which is left unscoped because links may cross projects.
   *
   * @param resourceVar the user's resource variable, bound by the group's closing `BIND`.
   * @param searchTerm  the raw (unescaped) Lucene query string, exactly as passed to `matchFulltext`.
   */
  private def matchFulltextExpansion(resourceVar: QueryVariable, searchTerm: String): GroupPattern = {
    val matchVar          = matchFulltextVar("match")
    val containingResVar  = matchFulltextVar("containingRes")
    val resWithListValVar = matchFulltextVar("resWithListVal")
    val dataGraphs        = resourceDataGraphs(resourceVar)

    val bindResource = BindPattern(
      variable = resourceVar,
      // Falls back to the match itself, which covers a direct label hit (the resource is its own label's subject).
      expression = CoalesceFunction(Seq(containingResVar, resWithListValVar, matchVar)),
    )

    GroupPattern(
      Seq(
        matchFulltextLuceneLookup(matchVar, searchTerm, dataGraphs),
        matchFulltextValueBranch(matchVar, containingResVar),
        matchFulltextListBranch(matchVar, resWithListValVar),
        bindResource,
        matchFulltextIsResource(resourceVar),
      ),
    )
  }

  private def matchFulltextVar(name: String): QueryVariable = QueryVariable(name + matchFulltextVariableSuffix)

  private def matchFulltextIsNotDeleted(subj: QueryVariable): FilterNotExistsPattern[SparqlIri] =
    SparqlTransformer.notDeletedFilter(subj)

  /**
   * The Lucene lookup, deduplicated so that a subject matching through several literals is joined only once.
   * With `dataGraphs`, the `text:query` statement alone is wrapped in a [[GraphPattern]] over them, inside the
   * subselect, so the index returns only those graphs' hits; nothing else may go into the GRAPH block, since
   * ontology-backed patterns match nothing in a data graph.
   */
  private def matchFulltextLuceneLookup(
    matchVar: QueryVariable,
    searchTerm: String,
    dataGraphs: Option[DataGraphs],
  ): SubSelectPattern = {
    val lookup = StatementPattern(
      subj = matchVar,
      pred = IriRef(KnownIris.Fuseki.LuceneQuery),
      obj = LuceneQueryArgs(searchTerm, OntologyConstants.Fuseki.luceneHitLimit),
    )
    SubSelectPattern(matchVar, Seq(GraphPattern.scoped(lookup, dataGraphs)))
  }

  /** A text value or value comment containing the match, and the resource that owns it. */
  private def matchFulltextValueBranch(
    matchVar: QueryVariable,
    containingResVar: QueryVariable,
  ): OptionalPattern[SparqlIri] = {
    def notOfDirectType(typeIri: ClassIri): QueryPattern[SparqlIri] = FilterNotExistsPattern(
      Seq(StatementPattern(matchVar, IriRef(KnownIris.Rdf.Type), IriRef(typeIri))),
    )

    OptionalPattern(
      Seq(
        StatementPattern(
          subj = matchVar,
          pred = IriRef(KnownIris.KnoraBase.ValueCreationDate),
          obj = matchFulltextVar("valueCreationDate"),
        ),
        notOfDirectType(KnownIris.KnoraBase.LinkValue),
        notOfDirectType(KnownIris.KnoraBase.ListValue),
        // No `?prop rdfs:subPropertyOf* knora-base:hasValue`: the subjects it excluded (previousValue links,
        // standoff references) have no creationDate, so matchFulltextIsResource already drops them.
        StatementPattern(subj = containingResVar, pred = matchFulltextVar("prop"), obj = matchVar),
        matchFulltextIsNotDeleted(matchVar),
      ),
    )
  }

  /** A list node (or one of its sub-nodes) containing the match, and the resource referencing it via a list value. */
  private def matchFulltextListBranch(
    matchVar: QueryVariable,
    resWithListValVar: QueryVariable,
  ): OptionalPattern[SparqlIri] = {
    val subNodeVar = matchFulltextVar("subNode")
    val listValVar = matchFulltextVar("listVal")
    val predVar    = matchFulltextVar("pred")

    OptionalPattern(
      Seq(
        StatementPattern(
          subj = matchVar,
          pred = IriRef(KnownIris.Rdf.Type),
          obj = IriRef(KnownIris.KnoraBase.ListNode),
        ),
        StatementPattern(
          subj = matchVar,
          pred = IriRef(KnownIris.KnoraBase.HasSubListNode, propertyPathOperator = Some('*')),
          obj = subNodeVar,
        ),
        StatementPattern(
          subj = listValVar,
          pred = IriRef(KnownIris.KnoraBase.ValueHasListNode),
          obj = subNodeVar,
        ),
        StatementPattern(subj = resWithListValVar, pred = predVar, obj = listValVar),
        matchFulltextIsNotDeleted(matchVar),
      ),
    )
  }

  /** Every resource, and nothing else, has a `knora-base:creationDate`. */
  private def matchFulltextIsResource(resourceVar: QueryVariable): StatementPattern[SparqlIri] =
    StatementPattern(
      subj = resourceVar,
      pred = IriRef(KnownIris.KnoraBase.CreationDate),
      obj = matchFulltextVar("resourceCreationDate"),
    )

  /**
   * Handles the function `knora-api:StandoffLink`.
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleStandoffLinkFunction(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionIri.asText} cannot be used in a Gravsearch query written in the simple schema",
      )
    }

    if (!isTopLevel) {
      throw GravsearchException(s"Function ${functionIri.asText} must be the top-level expression in a FILTER")
    }

    // Three arguments are expected:
    // 1. a variable or IRI representing the resource that is the source of the link
    // 2. a variable representing the standoff link tag
    // 3. a variable or IRI representing the resource that is the target of the link

    if (functionCallExpression.args.size != 3)
      throw GravsearchException(s"Three arguments are expected for ${functionIri.asText}")

    // A variable or IRI representing the resource that is the source of the link.
    val linkSourceEntity = functionCallExpression.args.head match {
      case queryVar: QueryVariable  => queryVar
      case iriRef: IriRef[QueryIri] => iriRef
      case _                        => throw GravsearchException(s"The first argument of ${functionIri.asText} must be a variable or IRI")
    }

    typeInspectionResult.getTypeOfEntity(linkSourceEntity) match {
      case Some(nonPropertyTypeInfo: NonPropertyTypeInfo) if nonPropertyTypeInfo.isResourceType => ()
      case _                                                                                    =>
        throw GravsearchException(s"The first argument of ${functionIri.asText} must represent a knora-api:Resource")
    }

    // A variable representing the standoff link tag.
    val standoffTagVar = functionCallExpression.getArgAsQueryVar(pos = 1)

    typeInspectionResult.getTypeOfEntity(standoffTagVar) match {
      case Some(nonPropertyTypeInfo: NonPropertyTypeInfo) if nonPropertyTypeInfo.isStandoffTagType => ()

      case _ =>
        throw GravsearchException(
          s"The second argument of ${functionIri.asText} must represent a knora-api:StandoffTag",
        )
    }

    val linkTargetEntity = functionCallExpression.args(2) match {
      case queryVar: QueryVariable  => queryVar
      case iriRef: IriRef[QueryIri] => iriRef
      case _                        => throw GravsearchException(s"The third argument of ${functionIri.asText} must be a variable or IRI")
    }

    val linkSource = resourceToSparqlIri(linkSourceEntity)
    val linkTarget = resourceToSparqlIri(linkTargetEntity)

    val statementsForTargetResource: Seq[QueryPattern[SparqlIri]] =
      typeInspectionResult.getTypeOfEntity(linkTargetEntity) match {
        case Some(nonPropertyTpeInfo: NonPropertyTypeInfo) if nonPropertyTpeInfo.isResourceType =>
          // process the entity representing the target of the link
          createAdditionalStatementsForNonPropertyType(nonPropertyTpeInfo, linkTarget)

        case _ =>
          throw GravsearchException(s"The third argument of ${functionIri.asText} must represent a knora-api:Resource")
      }

    val hasStandoffLinkTo = KnownIris.KnoraBase.HasStandoffLinkTo

    // Generate statements linking the source resource and the standoff tag to the target resource.
    val linkStatements = Seq(
      StatementPattern(subj = linkSource, pred = IriRef(hasStandoffLinkTo), obj = linkTarget),
      StatementPattern(
        subj = standoffTagVar,
        pred = IriRef(KnownIris.KnoraBase.StandoffTagHasLink),
        obj = linkTarget,
      ),
    )

    // Generate statements matching the link value that describes the standoff link between the source and target resources.
    val statementsForLinkValue: Seq[StatementPattern[SparqlIri]] = generateStatementsForLinkValue(
      linkSource = linkSource,
      linkPred = hasStandoffLinkTo,
      linkTarget = linkTarget,
    )

    TransformedFilterPattern(
      None, // FILTER has been replaced with statements
      linkStatements ++ statementsForLinkValue ++ statementsForTargetResource,
    )
  }

  /**
   * Handles a Gravsearch-specific function call in a [[FilterPattern]].
   *
   * @param functionCallExpression the function call to be handled.
   * @param typeInspectionResult   the type inspection results.
   * @param isTopLevel             if `true`, this is the top-level expression in the `FILTER`.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleKnoraFunctionCall(
    functionCallExpression: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    val functionIri = functionCallExpression.functionIri

    // Get a Scala function that implements the Gravsearch function.
    val functionFunction
      : (FunctionCallExpression[QueryIri], GravsearchTypeInspectionResult, Boolean) => TransformedFilterPattern =
      functionIri.iri.value match {
        case OntologyConstants.KnoraApiV2Simple.MatchTextFunction            => handleMatchTextFunctionInSimpleSchema
        case OntologyConstants.KnoraApiV2Complex.MatchTextFunction           => handleMatchTextFunctionInComplexSchema
        case OntologyConstants.KnoraApiV2Simple.MatchLabelFunction           => handleMatchLabelFunctionInSimpleSchema
        case OntologyConstants.KnoraApiV2Complex.MatchLabelFunction          => handleMatchLabelFunctionInComplexSchema
        case OntologyConstants.KnoraApiV2Simple.MatchFulltextFunction        => handleMatchFulltextFunctionInSimpleSchema
        case OntologyConstants.KnoraApiV2Complex.MatchFulltextFunction       => handleMatchFulltextFunctionInComplexSchema
        case OntologyConstants.KnoraApiV2Complex.MatchTextInStandoffFunction => handleMatchTextInStandoffFunction
        case OntologyConstants.KnoraApiV2Complex.StandoffLinkFunction        => handleStandoffLinkFunction
        case OntologyConstants.KnoraApiV2Complex.ToSimpleDateFunction        =>
          throw GravsearchException(s"Function ${functionIri.asText} must be used in a comparison expression")

        case _ => throw NotImplementedException(s"Function ${functionCallExpression.functionIri} not found")
      }

    // Call the Scala function.
    functionFunction(
      functionCallExpression,
      typeInspectionResult,
      isTopLevel,
    )
  }

  /**
   * Handles the `knora-api:toSimpleDate` function in a comparison.
   *
   * @param filterCompare        the comparison expression.
   * @param functionCallExpr     the function call expression.
   * @param typeInspectionResult the type inspection result.
   * @return a [[TransformedFilterPattern]].
   */
  private def handleToSimpleDateFunction(
    filterCompare: CompareExpression[QueryIri],
    functionCallExpr: FunctionCallExpression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): TransformedFilterPattern = {
    if (querySchema == ApiV2Simple) {
      throw GravsearchException(
        s"Function ${functionCallExpr.functionIri.asText} cannot be used in a query written in the simple schema",
      )
    }

    if (functionCallExpr.args.size != 1)
      throw GravsearchException(s"One argument is expected for ${functionCallExpr.functionIri.asText}")

    // One argument is expected: a QueryVariable representing something that belongs to a subclass of knora-api:DateBase.
    val dateBaseVar: QueryVariable = functionCallExpr.getArgAsQueryVar(pos = 0)

    typeInspectionResult.getTypeOfEntity(dateBaseVar) match {
      case Some(nonPropInfo: NonPropertyTypeInfo) =>
        if (
          !(nonPropInfo.isStandoffTagType || nonPropInfo.typeIri.value == OntologyConstants.KnoraApiV2Complex.DateValue)
        ) {
          throw GravsearchException(
            s"${dateBaseVar.asText} must represent a knora-api:DateValue or a knora-api:StandoffDateTag",
          )
        }

      case _ =>
        throw GravsearchException(
          s"${dateBaseVar.asText} must represent a knora-api:DateValue or a knora-api:StandoffDateTag",
        )
    }

    handleDateQueryVar(
      queryVar = dateBaseVar,
      comparisonOperator = filterCompare.operator,
      dateValueExpression = filterCompare.rightArg,
    )
  }

  /**
   * Transforms a Filter expression provided in the input query (knora-api simple) into a knora-base compliant Filter expression.
   *
   * @param filterExpression     the `FILTER` expression to be transformed.
   * @param typeInspectionResult the results of type inspection.
   * @param isTopLevel `true` if this is the top-level expression in the filter.
   * @return a [[TransformedFilterPattern]].
   */
  private def transformFilterPattern(
    filterExpression: Expression[QueryIri],
    typeInspectionResult: GravsearchTypeInspectionResult,
    isTopLevel: Boolean,
  ): TransformedFilterPattern = {
    // Are we looking at a top-level filter expression in a UNION block?
    if (isTopLevel && inUnionBlock) {
      // Yes. Make sure that all the variables used in the FILTER have already been bound in the same block.
      val unboundVariables: Set[QueryVariable] = filterExpression.getVariables -- variablesInUnionBlocks.head

      if (unboundVariables.nonEmpty) {
        throw GravsearchException(
          s"One or more variables used in a filter have not been bound in the same UNION block: ${unboundVariables.map(_.asText).mkString(", ")}",
        )
      }
    }

    filterExpression match {

      case filterCompare: CompareExpression[QueryIri] =>
        // left argument of a CompareExpression must be a QueryVariable or a function call
        filterCompare.leftArg match {

          case queryVar: QueryVariable =>
            handleQueryVar(
              queryVar = queryVar,
              compareExpression = filterCompare,
              typeInspectionResult = typeInspectionResult,
            )

          case functionCallExpr: FunctionCallExpression[QueryIri]
              if functionCallExpr.functionIri.iri.value == OntologyConstants.KnoraApiV2Complex.ToSimpleDateFunction =>
            handleToSimpleDateFunction(
              filterCompare = filterCompare,
              functionCallExpr = functionCallExpr,
              typeInspectionResult = typeInspectionResult,
            )

          case lang: LangFunction =>
            handleLangFunctionCall(
              langFunctionCall = lang,
              compareExpression = filterCompare,
              typeInspectionResult = typeInspectionResult,
            )

          case other => throw GravsearchException(s"Invalid left argument ${other.asText} in comparison")
        }

      case filterOr: OrExpression[QueryIri] =>
        // recursively call this method for both arguments
        val filterExpressionLeft: TransformedFilterPattern =
          transformFilterPattern(filterOr.leftArg, typeInspectionResult, isTopLevel = false)
        val filterExpressionRight: TransformedFilterPattern =
          transformFilterPattern(filterOr.rightArg, typeInspectionResult, isTopLevel = false)

        // recreate Or expression and include additional statements
        TransformedFilterPattern(
          Some(
            OrExpression(
              filterExpressionLeft.expression.getOrElse(
                throw DataConversionException("Expression was expected from previous FILTER conversion, but None given"),
              ),
              filterExpressionRight.expression.getOrElse(
                throw DataConversionException("Expression was expected from previous FILTER conversion, but None given"),
              ),
            ),
          ),
          filterExpressionLeft.additionalPatterns ++ filterExpressionRight.additionalPatterns,
        )

      case filterAnd: AndExpression[QueryIri] =>
        // recursively call this method for both arguments
        val filterExpressionLeft: TransformedFilterPattern =
          transformFilterPattern(filterAnd.leftArg, typeInspectionResult, isTopLevel = false)
        val filterExpressionRight: TransformedFilterPattern =
          transformFilterPattern(filterAnd.rightArg, typeInspectionResult, isTopLevel = false)

        // recreate And expression and include additional statements
        TransformedFilterPattern(
          Some(
            AndExpression(
              filterExpressionLeft.expression.getOrElse(
                throw DataConversionException("Expression was expected from previous FILTER conversion, but None given"),
              ),
              filterExpressionRight.expression.getOrElse(
                throw DataConversionException("Expression was expected from previous FILTER conversion, but None given"),
              ),
            ),
          ),
          filterExpressionLeft.additionalPatterns ++ filterExpressionRight.additionalPatterns,
        )

      case regexFunction: RegexFunction[QueryIri] =>
        handleRegexFunctionCall(regexFunctionCall = regexFunction, typeInspectionResult = typeInspectionResult)

      case functionCall: FunctionCallExpression[QueryIri] =>
        handleKnoraFunctionCall(functionCallExpression = functionCall, typeInspectionResult, isTopLevel = isTopLevel)

      case other => throw NotImplementedException(s"$other not supported as FilterExpression")
    }

  }
}
