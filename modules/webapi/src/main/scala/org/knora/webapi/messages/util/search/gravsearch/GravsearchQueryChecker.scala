/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch

import zio.*

import dsp.errors.AssertionException
import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchEntityTypeInfo
import org.knora.webapi.messages.util.search.gravsearch.types.GravsearchTypeInspectionResult
import org.knora.webapi.messages.util.search.gravsearch.types.NonPropertyTypeInfo
import org.knora.webapi.messages.util.search.gravsearch.types.PropertyTypeInfo

object GravsearchQueryChecker {

  /**
   * Checks that the correct schema is used in a statement pattern and that the predicate is allowed in Gravsearch.
   * If the statement is in the CONSTRUCT clause in the complex schema, non-property variables may refer only to resources or Knora values.
   *
   * @param statementPattern     the statement pattern to be checked.
   * @param querySchema          the API v2 ontology schema used in the query.
   * @param typeInspectionResult the type inspection result.
   * @param inConstructClause    `true` if the statement is in the CONSTRUCT clause.
   */
  def checkStatement(
    statementPattern: StatementPattern,
    querySchema: ApiV2Schema,
    typeInspectionResult: GravsearchTypeInspectionResult,
    inConstructClause: Boolean = false,
  ): Unit = {
    // Check each entity in the statement.
    for (entity <- Seq(statementPattern.subj, statementPattern.pred, statementPattern.obj)) {
      entity match {
        case iriRef: IriRef =>
          if (iriRef.iri.isApiV2Schema(querySchema)) iriRef.iri
          else throw GravsearchException(s"${iriRef.toSparql} is not in the correct schema")

          if (inConstructClause && iriRef.iri.toString.contains('#')) {
            iriRef.iri.getOntologyFromEntity.toString match {
              case OntologyConstants.Rdf.RdfOntologyIri | OntologyConstants.Rdfs.RdfsOntologyIri |
                  OntologyConstants.Owl.OwlOntologyIri =>
                throw GravsearchException(s"${iriRef.toSparql} is not allowed in a CONSTRUCT clause")

              case _ => ()
            }
          }

        case queryVar: QueryVariable =>
          // If the entity is a variable and its type is a Knora IRI, check that the type IRI is in the query schema.
          typeInspectionResult.getTypeOfEntity(entity) match {
            case Some(typeInfo: GravsearchEntityTypeInfo) =>
              typeInfo match {
                case propertyTypeInfo: PropertyTypeInfo =>
                  if (propertyTypeInfo.objectTypeIri.isApiV2Schema(querySchema)) propertyTypeInfo.objectTypeIri
                  else throw GravsearchException(s"${entity.toSparql} is not in the correct schema")

                case nonPropertyTypeInfo: NonPropertyTypeInfo =>
                  if (nonPropertyTypeInfo.typeIri.isApiV2Schema(querySchema)) nonPropertyTypeInfo.typeIri
                  else throw GravsearchException(s"${entity.toSparql} is not in the correct schema")

                  // If it's a variable that doesn't represent a property, and we're using the complex schema and the statement
                  // is in the CONSTRUCT clause, check that it refers to a resource or value.
                  if (inConstructClause && querySchema == ApiV2Complex) {
                    if (!(nonPropertyTypeInfo.isResourceType || nonPropertyTypeInfo.isValueType)) {
                      throw GravsearchException(s"${queryVar.toSparql} is not allowed in a CONSTRUCT clause")
                    }
                  }
              }

            case None => ()
          }

        case xsdLiteral: XsdLiteral =>
          val literalOK: Boolean = if (inConstructClause) {
            // The only literal allowed in the CONSTRUCT clause is the boolean object of knora-api:isMainResource .
            if (xsdLiteral.datatype.toString == OntologyConstants.Xsd.Boolean) {
              isMainResourcePredicate(statementPattern.pred)
            } else {
              false
            }
          } else {
            true
          }

          if (!literalOK) {
            throw GravsearchException(s"Statement not allowed in CONSTRUCT clause: ${statementPattern.toSparql.trim}")
          }

        case _ => ()
      }
    }

    // Check that the predicate is allowed in a Gravsearch query.
    statementPattern.pred match {
      case iriRef: IriRef =>
        if (forbiddenPredicates.contains(iriRef.iri.toString)) {
          throw GravsearchException(s"Predicate ${iriRef.iri.toSparql} cannot be used in a Gravsearch query")
        }

      case _ => ()
    }
  }

  /**
   * Checks that the correct schema is used in a CONSTRUCT clause, that all the predicates used are allowed in Gravsearch,
   * and that in the complex schema, non-property variables refer only to resources or Knora values.
   *
   * @param constructClause      the CONSTRUCT clause to be checked.
   * @param typeInspectionResult the type inspection result.
   */
  def checkConstructClause(
    constructClause: ConstructClause,
    typeInspectionResult: GravsearchTypeInspectionResult,
  ): Task[Unit] =
    for {
      querySchema <-
        ZIO
          .fromOption(constructClause.querySchema)
          .orElseFail(AssertionException(s"ConstructClause has no QuerySchema"))
      _ <- ZIO.attempt(
             for (statementPattern <- constructClause.statements) {
               checkStatement(
                 statementPattern = statementPattern,
                 querySchema = querySchema,
                 typeInspectionResult = typeInspectionResult,
                 inConstructClause = true,
               )
             },
           )
    } yield ()

  private def isMainResourcePredicate(entity: Entity): Boolean =
    entity match {
      case IriRef(iri, _) =>
        val iriStr = iri.toString
        iriStr == OntologyConstants.KnoraApiV2Simple.IsMainResource ||
        iriStr == OntologyConstants.KnoraApiV2Complex.IsMainResource
      case _ => false
    }

  /**
   * Validates the shape of a `knora-api:isMainResource` statement and returns the variable it marks.
   * The object must be the boolean literal `true` and the subject a variable.
   */
  private def markedMainResourceVariable(
    statementPattern: StatementPattern,
  ): Either[GravsearchException, QueryVariable] =
    statementPattern.obj match {
      case XsdLiteral(value, datatype)
          if datatype.toString == OntologyConstants.Xsd.Boolean && value.toBooleanOption.contains(true) =>
        statementPattern.subj match {
          case queryVariable: QueryVariable => Right(queryVariable)
          case _                            => Left(GravsearchException("The subject of knora-api:isMainResource must be a variable"))
        }
      case _ => Left(GravsearchException("The object of knora-api:isMainResource can only be true"))
    }

  /**
   * Returns the variable that the CONSTRUCT clause marks with `knora-api:isMainResource true`.
   * Exactly one such variable is required.
   */
  def mainResourceVariable(constructClause: ConstructClause): Either[GravsearchException, QueryVariable] =
    constructClause.statements
      .filter(statementPattern => isMainResourcePredicate(statementPattern.pred))
      .map(markedMainResourceVariable)
      .foldLeft[Either[GravsearchException, Set[QueryVariable]]](Right(Set.empty)) { (acc, marked) =>
        acc.flatMap(vars => marked.map(vars + _))
      }
      .flatMap { vars =>
        if (vars.isEmpty) Left(GravsearchException("CONSTRUCT clause contains no knora-api:isMainResource"))
        else if (vars.size > 1)
          Left(GravsearchException("CONSTRUCT clause contains more than one knora-api:isMainResource"))
        else Right(vars.head)
      }

  // Not QueryTraverser.visitWherePatterns: it does not descend into GroupPattern, SubSelectPattern or GraphPattern,
  // so it would let a nested statement through.
  private def containsMainResourceStatement(patterns: Seq[QueryPattern]): Boolean =
    patterns.exists {
      case statementPattern: StatementPattern                                                   => isMainResourcePredicate(statementPattern.pred)
      case GraphPattern(_, statementPattern)                                                    => isMainResourcePredicate(statementPattern.pred)
      case UnionPattern(blocks)                                                                 => blocks.exists(containsMainResourceStatement)
      case OptionalPattern(nested)                                                              => containsMainResourceStatement(nested)
      case FilterNotExistsPattern(nested)                                                       => containsMainResourceStatement(nested)
      case MinusPattern(nested)                                                                 => containsMainResourceStatement(nested)
      case GroupPattern(nested)                                                                 => containsMainResourceStatement(nested)
      case SubSelectPattern(_, nested)                                                          => containsMainResourceStatement(nested)
      case _: FilterPattern | _: BindPattern | _: ValuesPattern | _: PermissionReadCheckPattern => false
    }

  /**
   * Removes `knora-api:isMainResource` statements from the WHERE clause, where they would match no stored data: only
   * the CONSTRUCT clause designates the main resource. A statement is removed only if it is at the top level of the
   * WHERE clause and marks the same variable as the CONSTRUCT clause; any other use is rejected.
   */
  def removeMainResourceStatementsFromWhereClause(
    query: ConstructQuery,
  ): Either[GravsearchException, ConstructQuery] = {
    val topLevelStatements = query.whereClause.patterns.collect {
      case statementPattern: StatementPattern if isMainResourcePredicate(statementPattern.pred) => statementPattern
    }
    val otherPatterns = query.whereClause.patterns.filterNot(topLevelStatements.contains)

    def checkMarksSameVariable(constructVariable: QueryVariable)(
      statementPattern: StatementPattern,
    ): Option[GravsearchException] =
      markedMainResourceVariable(statementPattern) match {
        case Left(error)                                                => Some(error)
        case Right(whereVariable) if whereVariable == constructVariable => None
        case Right(whereVariable)                                       =>
          Some(
            GravsearchException(
              s"knora-api:isMainResource in the WHERE clause marks ${whereVariable.toSparql}, " +
                s"but the CONSTRUCT clause marks ${constructVariable.toSparql} as the main resource",
            ),
          )
      }

    if (containsMainResourceStatement(otherPatterns))
      Left(
        GravsearchException(
          "knora-api:isMainResource can only be used at the top level of the WHERE clause, " +
            "not inside a nested block such as OPTIONAL, UNION, MINUS or FILTER NOT EXISTS",
        ),
      )
    else if (topLevelStatements.isEmpty) Right(query)
    else if (otherPatterns.isEmpty)
      Left(GravsearchException("The WHERE clause contains no statements other than knora-api:isMainResource"))
    else
      for {
        constructVariable <- mainResourceVariable(query.constructClause)
        _                 <- topLevelStatements.flatMap(checkMarksSameVariable(constructVariable)).headOption.toLeft(())
      } yield query.copy(whereClause = query.whereClause.copy(patterns = otherPatterns))
  }

  // The read check's own variables (`PermissionSetReadCheck`); a user variable of that name would be joined with them.
  // Names with `__`, which the generated project variables use, are already rejected by the parser.
  private def isReservedVariableName(name: String): Boolean = name.startsWith("permissionSetReadCheck")

  private def variablesIn(patterns: Seq[QueryPattern]): Set[QueryVariable] =
    patterns.flatMap {
      case StatementPattern(subj, pred, obj)  => Seq(subj, pred, obj).flatMap(_.getVariables)
      case FilterPattern(expression)          => expression.getVariables
      case BindPattern(variable, expression)  => expression.getVariables + variable
      case ValuesPattern(variable, _)         => Set(variable)
      case UnionPattern(blocks)               => blocks.flatMap(variablesIn)
      case OptionalPattern(nested)            => variablesIn(nested)
      case FilterNotExistsPattern(nested)     => variablesIn(nested)
      case MinusPattern(nested)               => variablesIn(nested)
      case GroupPattern(nested)               => variablesIn(nested)
      case SubSelectPattern(variable, nested) => variablesIn(nested) + variable
      case GraphPattern(_, statementPattern)  => variablesIn(Seq(statementPattern))
      case _: PermissionReadCheckPattern      => Set.empty[QueryVariable]
    }.toSet

  /** Rejects a query that uses a variable name reserved for the generated read checks. */
  def checkNoReservedVariableNames(query: ConstructQuery): Either[GravsearchException, Unit] =
    (variablesIn(query.constructClause.statements) ++ variablesIn(query.whereClause.patterns) ++
      query.orderBy.map(_.queryVariable)).find(v => isReservedVariableName(v.variableName)) match {
      case Some(variable) =>
        Left(GravsearchException(s"The variable name ${variable.toSparql} is reserved and cannot be used"))
      case None => Right(())
    }

  // A set of predicates that aren't allowed in Gravsearch.
  val forbiddenPredicates: Set[IRI] = Set(
    OntologyConstants.KnoraApiV2Complex.AttachedToUser,
    OntologyConstants.KnoraApiV2Complex.HasPermissions,
    OntologyConstants.KnoraApiV2Complex.CreationDate,
    OntologyConstants.KnoraApiV2Complex.LastModificationDate,
    OntologyConstants.KnoraApiV2Complex.Result,
    OntologyConstants.KnoraApiV2Complex.IsEditable,
    OntologyConstants.KnoraApiV2Complex.IsLinkProperty,
    OntologyConstants.KnoraApiV2Complex.IsLinkValueProperty,
    OntologyConstants.KnoraApiV2Complex.IsInherited,
    OntologyConstants.KnoraApiV2Complex.OntologyName,
    OntologyConstants.KnoraApiV2Complex.MappingHasName,
    OntologyConstants.KnoraApiV2Complex.HasIncomingLinkValue,
    OntologyConstants.KnoraApiV2Complex.DateValueHasStartYear,
    OntologyConstants.KnoraApiV2Complex.DateValueHasEndYear,
    OntologyConstants.KnoraApiV2Complex.DateValueHasStartMonth,
    OntologyConstants.KnoraApiV2Complex.DateValueHasEndMonth,
    OntologyConstants.KnoraApiV2Complex.DateValueHasStartDay,
    OntologyConstants.KnoraApiV2Complex.DateValueHasEndDay,
    OntologyConstants.KnoraApiV2Complex.DateValueHasStartEra,
    OntologyConstants.KnoraApiV2Complex.DateValueHasEndEra,
    OntologyConstants.KnoraApiV2Complex.DateValueHasCalendar,
    OntologyConstants.KnoraApiV2Complex.TextValueAsHtml,
    OntologyConstants.KnoraApiV2Complex.TextValueAsXml,
    OntologyConstants.KnoraApiV2Complex.GeometryValueAsGeometry,
    OntologyConstants.KnoraApiV2Complex.LinkValueHasTarget,
    OntologyConstants.KnoraApiV2Complex.LinkValueHasTargetIri,
    OntologyConstants.KnoraApiV2Complex.FileValueAsUrl,
    OntologyConstants.KnoraApiV2Complex.FileValueHasFilename,
    OntologyConstants.KnoraApiV2Complex.StillImageFileValueHasIIIFBaseUrl,
  )
}
