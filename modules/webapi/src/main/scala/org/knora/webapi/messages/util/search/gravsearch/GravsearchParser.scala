/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch

import org.eclipse.rdf4j
import org.eclipse.rdf4j.query.MalformedQueryException
import org.eclipse.rdf4j.query.algebra
import org.eclipse.rdf4j.query.parser.QueryParser
import org.eclipse.rdf4j.query.parser.sparql.*

import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*
import scala.language.strictEquality

import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.search.QueriedEntity
import org.knora.webapi.slice.search.QueryIri

/**
 * Parses a Gravsearch query. The syntax that is accepted is that of a SPARQL CONSTRUCT query, with some restrictions:
 *
 * - The query must be a CONSTRUCT query.
 * - It must use no internal ontologies.
 * - The CONSTRUCT clause may contain only quad patterns.
 * - The WHERE clause may contain only quad patterns, FILTER, and UNION.
 * - A UNION may not contain a nested UNION or OPTIONAL.
 * - The value assigned in a BIND must be a Knora data IRI.
 */
object GravsearchParser {
  // This implementation uses the RDF4J SPARQL parser.
  private val sparqlParserFactory       = new SPARQLParserFactory()
  private val sparqlParser: QueryParser = sparqlParserFactory.getParser

  /**
   * Given a string representation of a Gravsearch query, returns a [[ConstructQuery]].
   *
   * @param query the Gravsearch string to be parsed.
   * @return a [[ConstructQuery]].
   */
  def parseQuery(query: String, converter: DefinitionIriConverter): ConstructQuery[QueryIri] = {
    val visitor = new ConstructQueryModelVisitor(converter)

    val parsedQuery =
      try {
        sparqlParser.parseQuery(query, OntologyConstants.KnoraApiV2Simple.KnoraApiV2PrefixExpansion)
      } catch {
        case malformed: MalformedQueryException =>
          throw GravsearchException(s"Invalid search query: ${malformed.getMessage}")
      }

    parsedQuery.getTupleExpr.visit(visitor)
    visitor.makeConstructQuery
  }

  // The regex flags Jena accepts, with the java.util.regex flags it compiles them to.
  private val regexFlags: Map[Char, Int] = Map(
    's' -> Pattern.DOTALL,
    'm' -> Pattern.MULTILINE,
    'i' -> (Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE),
    'x' -> Pattern.COMMENTS,
    'q' -> Pattern.LITERAL,
  )

  /**
   * Rejects a regex() pattern or flags that the triplestore would refuse. Fuseki compiles the pattern with
   * java.util.regex (Jena's default regex implementation), so an invalid one otherwise surfaces as a triplestore
   * error instead of a bad request.
   */
  private def validateRegex(pattern: String, flags: Option[String]): Unit = {
    val flagChars = flags.getOrElse("")
    flagChars.find(!regexFlags.contains(_)).foreach { _ =>
      throw GravsearchException(
        s"""Invalid regular expression flags "$flagChars": only the flags 's', 'm', 'i', 'x' and 'q' are supported""",
      )
    }
    val mask = flagChars.map(regexFlags).foldLeft(0)(_ | _)
    try { val _ = Pattern.compile(pattern, mask) }
    catch {
      case e: PatternSyntaxException =>
        val position = if (e.getIndex >= 0) s" near index ${e.getIndex}" else ""
        throw GravsearchException(s"""Invalid regular expression "$pattern": ${e.getDescription}$position""")
    }
  }

  /**
   * An RDF4J [[algebra.QueryModelVisitor]] that converts a [[ParsedQuery]] into a [[ConstructQuery]].
   *
   * @param isInNegation Indicates if the element currently processed is in a context of negation (FILTER NOT EXISTS or MINUS).
   */
  class ConstructQueryModelVisitor(converter: DefinitionIriConverter, isInNegation: Boolean = false)
      extends algebra.QueryModelVisitor[GravsearchException] {

    // Represents a statement pattern in the CONSTRUCT clause. Each string could be a variable name or a parser-generated
    // constant. These constants can be replaced by their values only after valueConstants is populated.
    private case class ConstructStatementWithConstants(subj: String, pred: String, obj: String)

    // A map of parser-generated constants to literal values.
    private val valueConstants: collection.mutable.Map[String, algebra.ValueConstant] =
      collection.mutable.Map.empty[String, algebra.ValueConstant]

    // A sequence of statement patterns in the CONSTRUCT clause, possibly using parser-generated constants.
    private val constructStatementsWithConstants: collection.mutable.ArrayBuffer[ConstructStatementWithConstants] =
      collection.mutable.ArrayBuffer.empty[ConstructStatementWithConstants]

    // A sequence of statement patterns in the WHERE clause.
    private val wherePatterns: collection.mutable.ArrayBuffer[QueryPattern[QueryIri]] =
      collection.mutable.ArrayBuffer.empty[QueryPattern[QueryIri]]

    // A sequence of `OrderCriterion` representing the Order By statement.
    private val orderBy: collection.mutable.ArrayBuffer[OrderCriterion] =
      collection.mutable.ArrayBuffer.empty[OrderCriterion]

    // The OFFSET specified in the input query.
    private var offset: Long = 0

    // Entities mentioned positively (i.e. not only in a FILTER NOT EXISTS or MINUS) in the WHERE clause.
    private val positiveEntities: collection.mutable.Set[Entity[QueryIri]] =
      collection.mutable.Set.empty[Entity[QueryIri]]

    private val schemas: collection.mutable.Set[ApiV2Schema] = collection.mutable.Set.empty[ApiV2Schema]

    /**
     * After this visitor has visited the parse tree, this method returns a [[ConstructQuery]] representing
     * the query that was parsed.
     *
     * @return a [[ConstructQuery]].
     */
    def makeConstructQuery: ConstructQuery[QueryIri] = {

      /**
       * Given a source name used in an [[algebra.ProjectionElem]], checks whether it's the name of a constant whose
       * literal value was saved when the [[algebra.ExtensionElem]] nodes were processed. If so, returns a [[algebra.Var]] representing
       * the literal value. Otherwise, returns an [[algebra.Var]] representing the name itself. The resulting [[algebra.Var]] can be
       * passed to `makeStatementPatternSubject`, `makeStatementPatternPredicate`, or `makeStatementPatternObject`.
       *
       * @param sourceName the source name.
       * @return an [[algebra.Var]] representing the name or its literal value.
       */
      def nameToVar(sourceName: String): algebra.Var =
        valueConstants.get(sourceName) match {
          case Some(valueConstant) => algebra.Var.of(sourceName, valueConstant.getValue(), false, true)
          case None                => algebra.Var.of(sourceName, null, false, false)
        }

      // Convert each ConstructStatementWithConstants to a StatementPattern for use in the CONSTRUCT clause.
      val constructStatements: Seq[StatementPattern[QueryIri]] = constructStatementsWithConstants.toVector.map {
        (constructStatementWithConstant: ConstructStatementWithConstants) =>
          StatementPattern(
            subj = makeEntityFromVar(nameToVar(constructStatementWithConstant.subj)),
            pred = makeEntityFromVar(nameToVar(constructStatementWithConstant.pred)),
            obj = makeEntityFromVar(nameToVar(constructStatementWithConstant.obj)),
          )
      }

      val querySchema = if (schemas.contains(ApiV2Complex)) {
        ApiV2Complex
      } else {
        ApiV2Simple
      }

      ConstructQuery(
        constructClause = ConstructClause(statements = constructStatements, querySchema = Some(querySchema)),
        whereClause = WhereClause(
          patterns = getWherePatterns,
          positiveEntities = positiveEntities.toSet,
          querySchema = Some(querySchema),
        ),
        orderBy = orderBy.toSeq,
        offset = offset,
        querySchema = Some(querySchema),
      )
    }

    /**
     * Returns the WHERE patterns found in the query.
     */
    private def getWherePatterns: Seq[QueryPattern[QueryIri]] =
      wherePatterns.toSeq

    private def unsupported(node: algebra.QueryModelNode): Unit =
      throw GravsearchException(s"SPARQL feature not supported in Gravsearch query: $node")

    private def readIri(iri: String): QueryIri =
      QueryIri.read(iri, converter).fold(msg => throw GravsearchException(msg), identity)

    private def readIriAndSchema(iri: String): QueryIri = {
      val queryIri = readIri(iri)
      queryIri match {
        case entity: QueriedEntity       => schemas += entity.schema
        case _: DataIri | _: ExternalIri => ()
      }
      queryIri
    }

    private def makeIri(rdf4jIri: rdf4j.model.IRI): IriRef[QueryIri] = {
      val iriRef = IriRef(readIriAndSchema(rdf4jIri.stringValue))

      if (!isInNegation) {
        positiveEntities += iriRef
      }

      iriRef
    }

    override def meet(node: algebra.Slice): Unit = {
      if (node.hasLimit) {
        throw GravsearchException("LIMIT not supported in Gravsearch query")
      }

      node.getArg.visit(this)

      if (node.hasOffset) {
        offset = node.getOffset
      } else {
        throw GravsearchException(s"Invalid OFFSET: ${node.getOffset}")
      }
    }

    /**
     * Converts an RDF4J [[algebra.Var]] into an [[Entity]].
     *
     * @param objVar the [[algebra.Var]] to be converted.
     * @return a [[Entity]].
     */
    private def makeEntityFromVar(objVar: algebra.Var): Entity[QueryIri] =
      if (objVar.isAnonymous || objVar.isConstant) {
        makeEntityFromValue(objVar.getValue)
      } else {
        makeQueryVariable(objVar.getName)
      }

    /**
     * Converts an [[rdf4j.model.Value]] into an [[Entity]].
     *
     * @param value the value to be converted.
     * @return a [[Entity]].
     */
    private def makeEntityFromValue(value: rdf4j.model.Value): Entity[QueryIri] =
      value match {
        case iri: rdf4j.model.IRI => makeIri(iri)

        case literal: rdf4j.model.Literal =>
          XsdLiteral(value = literal.stringValue, datatype = readIriAndSchema(literal.getDatatype.stringValue))

        case other => throw GravsearchException(s"Unsupported Value: $other with class ${other.getClass.getName}")
      }

    private def makeQueryVariable(variableName: String): QueryVariable = {
      val queryVar = if (variableName.contains("__")) {
        throw GravsearchException(s"Invalid variable name: $variableName")
      } else {
        QueryVariable(variableName)
      }

      if (!isInNegation) {
        positiveEntities += queryVar
      }

      queryVar
    }

    override def meet(node: algebra.StatementPattern): Unit = {
      val subj: Entity[QueryIri] = makeEntityFromVar(node.getSubjectVar)
      val pred: Entity[QueryIri] = makeEntityFromVar(node.getPredicateVar)
      val obj: Entity[QueryIri]  = makeEntityFromVar(node.getObjectVar)

      if (Option(node.getContextVar).nonEmpty) {
        throw GravsearchException("Named graphs are not supported in search queries")
      }

      wherePatterns.append(StatementPattern(subj = subj, pred = pred, obj = obj))
    }

    override def meet(node: algebra.Str): Unit =
      unsupported(node)

    override def meet(node: algebra.Sum): Unit =
      unsupported(node)

    /**
     * Checks the contents of a block patterns to prevent nested blocks.
     *
     * @param patterns the patterns inside the block.
     * @return the same patterns.
     */
    private def checkBlockPatterns(patterns: Seq[QueryPattern[QueryIri]]): Seq[QueryPattern[QueryIri]] = {
      for (pattern <- patterns) {
        pattern match {
          case _: UnionPattern[QueryIri] | _: OptionalPattern[QueryIri] =>
            throw GravsearchException(s"Nested blocks are not allowed in search queries, found $pattern")
          case _ => ()
        }
      }

      patterns
    }

    override def meet(node: algebra.Union): Unit = {
      // Get the block of query patterns on the left side of the UNION.
      val leftPatterns: Seq[QueryPattern[QueryIri]] = node.getLeftArg match {
        case _: algebra.Union => throw GravsearchException("Nested UNIONs are not allowed in search queries")

        case otherLeftArg =>
          val leftArgVisitor = new ConstructQueryModelVisitor(converter, isInNegation = isInNegation)
          otherLeftArg.visit(leftArgVisitor)
          positiveEntities ++= leftArgVisitor.positiveEntities
          schemas ++= leftArgVisitor.schemas
          checkBlockPatterns(leftArgVisitor.getWherePatterns)
      }

      // Get the block(s) of query patterns on the right side of the UNION.
      val rightPatterns: Seq[Seq[QueryPattern[QueryIri]]] = node.getRightArg match {
        case rightArgUnion: algebra.Union =>
          // If the right arg is also a UNION, recursively get its blocks. This represents a sequence of
          // UNIONs rather than a nested UNION.
          val rightArgVisitor = new ConstructQueryModelVisitor(converter, isInNegation = isInNegation)
          rightArgUnion.visit(rightArgVisitor)
          positiveEntities ++= rightArgVisitor.positiveEntities
          schemas ++= rightArgVisitor.schemas
          val rightWherePatterns = rightArgVisitor.getWherePatterns

          if (rightWherePatterns.size > 1) {
            throw GravsearchException(s"Right argument of UNION is not a UnionPattern as expected: $rightWherePatterns")
          }

          rightWherePatterns.head match {
            case rightUnionPattern: UnionPattern[QueryIri] => rightUnionPattern.blocks
            case other                                     =>
              throw GravsearchException(s"Right argument of UNION is not a UnionPattern as expected: $other")
          }

        case otherRightArg =>
          val rightArgVisitor = new ConstructQueryModelVisitor(converter, isInNegation = isInNegation)
          otherRightArg.visit(rightArgVisitor)
          positiveEntities ++= rightArgVisitor.positiveEntities
          schemas ++= rightArgVisitor.schemas
          Seq(checkBlockPatterns(rightArgVisitor.getWherePatterns))
      }

      wherePatterns.append(UnionPattern(Seq(leftPatterns) ++ rightPatterns))
    }

    override def meet(node: algebra.ValueConstant): Unit =
      unsupported(node)

    override def meet(node: algebra.ListMemberOperator): Unit =
      unsupported(node)

    override def meet(node: algebra.Var): Unit =
      unsupported(node)

    override def meet(node: algebra.ZeroLengthPath): Unit =
      unsupported(node)

    override def meet(node: algebra.Regex): Unit =
      unsupported(node)

    override def meet(node: algebra.Reduced): Unit =
      node.visitChildren(this)

    override def meet(node: algebra.ProjectionElemList): Unit = {
      // A ProjectionElemList represents the patterns in the CONSTRUCT clause. They're represented using
      // parser-generated constants instead of literal values, so for now we just have to store them that way.
      // Later, once we have the values of the constants, we will be able to build the CONSTRUCT clause.

      var subj: Option[String] = None
      var pred: Option[String] = None
      var obj: Option[String]  = None

      for (projectionElem: algebra.ProjectionElem <- node.getElements.asScala) {
        val sourceName: String         = projectionElem.getName
        val targetName: Option[String] = projectionElem.getProjectionAlias.toScala

        if (targetName.contains(sourceName)) {
          throw GravsearchException(s"SELECT queries are not allowed in search, please use a CONSTRUCT query instead")
        }

        projectionElem.getProjectionAlias.toScala match {
          case Some(value) =>
            value match {
              case "subject"   => subj = Some(sourceName)
              case "predicate" => pred = Some(sourceName)
              case "object"    => obj = Some(sourceName)
              case _           =>
                GravsearchException(s"SELECT queries are not allowed in search, please use a CONSTRUCT query instead")
            }
          case None =>
            GravsearchException(s"Alias the projection element value should be mapped to was empty.")
        }
      }

      if (subj.isEmpty || pred.isEmpty || obj.isEmpty) {
        throw GravsearchException(s"Incomplete ProjectionElemList: $node")
      }

      constructStatementsWithConstants.append(
        ConstructStatementWithConstants(subj = subj.get, pred = pred.get, obj = obj.get),
      )
    }

    override def meet(node: algebra.ProjectionElem): Unit =
      unsupported(node)

    override def meet(node: algebra.Projection): Unit =
      node.visitChildren(this)

    override def meet(node: algebra.OrderElem): Unit = {
      // Ignored, because it's handled in meet(algebra.Order)
    }

    override def meet(node: algebra.Order): Unit = {
      for (orderElem: algebra.OrderElem <- node.getElements.asScala) {
        val expression: algebra.ValueExpr = orderElem.getExpr
        val ascending                     = orderElem.isAscending

        val queryVariable: QueryVariable = expression match {
          case objVar: algebra.Var =>
            makeEntityFromVar(objVar) match {
              case queryVar: QueryVariable => queryVar
              case _                       => throw GravsearchException(s"Entity $objVar not allowed in ORDER BY")
            }

          case _ => throw GravsearchException(s"Expression $expression not allowed in ORDER BY")
        }

        orderBy.append(OrderCriterion(queryVariable = queryVariable, isAscending = ascending))
      }

      node.visitChildren(this)
    }

    override def meet(node: algebra.Or): Unit = {
      // Do nothing, because this is handled elsewhere.
    }

    override def meet(node: algebra.Not): Unit =
      unsupported(node)

    override def meet(node: algebra.Namespace): Unit =
      unsupported(node)

    override def meet(node: algebra.MultiProjection): Unit =
      node.visitChildren(this)

    override def meet(move: algebra.Move): Unit =
      unsupported(move)

    override def meet(node: algebra.Coalesce): Unit =
      unsupported(node)

    override def meet(node: algebra.Compare): Unit = {
      // Do nothing, because this is handled elsewhere.
    }

    @deprecated("'org.eclipse.rdf4j.query.algebra.CompareAll' is deprecated and marked for removal")
    override def meet(node: algebra.CompareAll): Unit =
      unsupported(node)

    override def meet(node: algebra.IsLiteral): Unit =
      unsupported(node)

    override def meet(node: algebra.IsNumeric): Unit =
      unsupported(node)

    override def meet(node: algebra.IsResource): Unit =
      unsupported(node)

    override def meet(node: algebra.IsURI): Unit =
      unsupported(node)

    override def meet(node: algebra.SameTerm): Unit =
      unsupported(node)

    override def meet(modify: algebra.Modify): Unit =
      unsupported(modify)

    override def meet(node: algebra.Min): Unit =
      unsupported(node)

    override def meet(node: algebra.Max): Unit =
      unsupported(node)

    override def meet(node: algebra.ExtensionElem): Unit =
      node.getExpr match {
        case valueConstant: algebra.ValueConstant =>
          if (node.getName.startsWith("_const_")) {
            // This is a parser-generated constant used in the CONSTRUCT clause. Just save it so we can
            // build the CONSTRUCT clause correctly later.
            val _ = valueConstants.put(node.getName, valueConstant)
          } else {
            // It's a BIND. Accept it if it refers to a Knora data IRI.
            valueConstant.getValue match {
              case iri: rdf4j.model.IRI =>
                val variable                   = makeQueryVariable(node.getName)
                val iriValue: IriRef[QueryIri] = makeIri(iri)

                iriValue.iri match {
                  case _: DataIri                        => ()
                  case _: ExternalIri | _: QueriedEntity =>
                    throw GravsearchException(s"Unsupported IRI in BIND: ${iriValue.iri}")
                }

                val bindPattern = BindPattern(
                  variable = variable,
                  expression = iriValue,
                )

                wherePatterns.append(bindPattern)

              case other => throw GravsearchException(s"Unsupported value in BIND: $other")
            }
          }

        case _ => ()
      }

    override def meet(node: algebra.Extension): Unit =
      node.visitChildren(this)

    override def meet(node: algebra.Exists): Unit =
      unsupported(node)

    override def meet(node: algebra.EmptySet): Unit =
      unsupported(node)

    override def meet(node: algebra.Distinct): Unit =
      unsupported(node)

    override def meet(node: algebra.Difference): Unit = {
      // Visit the nodes that the MINUS applies to.
      node.getLeftArg.visit(this)

      // Get the patterns inside the MINUS.
      val subQueryVisitor = new ConstructQueryModelVisitor(converter, isInNegation = true)
      node.getRightArg.visit(subQueryVisitor)
      wherePatterns.append(MinusPattern(subQueryVisitor.getWherePatterns))
      schemas ++= subQueryVisitor.schemas
    }

    override def meet(deleteData: algebra.DeleteData): Unit =
      unsupported(deleteData)

    override def meet(node: algebra.Datatype): Unit =
      unsupported(node)

    override def meet(clear: algebra.Clear): Unit =
      unsupported(clear)

    override def meet(node: algebra.Bound): Unit =
      unsupported(node)

    override def meet(node: algebra.BNodeGenerator): Unit =
      unsupported(node)

    override def meet(node: algebra.BindingSetAssignment): Unit =
      unsupported(node)

    override def meet(node: algebra.Avg): Unit =
      unsupported(node)

    override def meet(node: algebra.ArbitraryLengthPath): Unit =
      unsupported(node)

    override def meet(node: algebra.And): Unit = {
      // Do nothing, because this is handled elsewhere.
    }

    override def meet(add: algebra.Add): Unit =
      unsupported(add)

    override def meet(node: algebra.QueryRoot): Unit =
      node.visitChildren(this)

    override def meet(node: algebra.DescribeOperator): Unit =
      throw GravsearchException(s"DESCRIBE queries are not allowed in search, please use a CONSTRUCT query instead")

    override def meet(copy: algebra.Copy): Unit =
      unsupported(copy)

    override def meet(node: algebra.Count): Unit =
      unsupported(node)

    override def meet(create: algebra.Create): Unit =
      unsupported(create)

    override def meet(node: algebra.Sample): Unit =
      unsupported(node)

    override def meet(node: algebra.Service): Unit =
      unsupported(node)

    override def meet(node: algebra.SingletonSet): Unit =
      node.visitChildren(this)

    @deprecated("'org.eclipse.rdf4j.query.algebra.CompareAny' is deprecated and marked for removal")
    override def meet(node: algebra.CompareAny): Unit =
      unsupported(node)

    private def makeFilterExpression(valueExpr: algebra.ValueExpr): Expression[QueryIri] = {
      valueExpr match {
        case compare: algebra.Compare =>
          val leftArg  = makeFilterExpression(compare.getLeftArg)
          val rightArg = makeFilterExpression(compare.getRightArg)
          val operator = compare.getOperator.getSymbol

          CompareExpression(
            leftArg = leftArg,
            operator = CompareExpressionOperator.lookup(
              operator,
              throw GravsearchException(s"Operator $operator is not supported in a CompareExpression"),
            ),
            rightArg = rightArg,
          )

        case and: algebra.And =>
          val leftArg  = makeFilterExpression(and.getLeftArg)
          val rightArg = makeFilterExpression(and.getRightArg)

          AndExpression(
            leftArg = leftArg,
            rightArg = rightArg,
          )

        case or: algebra.Or =>
          val leftArg  = makeFilterExpression(or.getLeftArg)
          val rightArg = makeFilterExpression(or.getRightArg)

          OrExpression(
            leftArg = leftArg,
            rightArg = rightArg,
          )

        case valueConstant: algebra.ValueConstant => makeEntityFromValue(valueConstant.getValue)

        case sparqlVar: algebra.Var => makeEntityFromVar(sparqlVar)

        case functionCall: algebra.FunctionCall =>
          val functionIri = IriRef(readIri(functionCall.getURI))

          val args: Seq[Entity[QueryIri]] = functionCall.getArgs.asScala
            .map(arg => makeFilterExpression(arg))
            .map {
              case entity: (IriRef[QueryIri] | XsdLiteral[QueryIri] | SelectQueryColumn) => entity
              case other                                                                 => throw GravsearchException(s"Unsupported argument in function: $other")
            }
            .toSeq

          FunctionCallExpression(
            functionIri = functionIri,
            args = args,
          )

        case regex: algebra.Regex =>
          // first argument representing the text value to be checked
          val textValueArg: algebra.ValueExpr = regex.getArg

          val textValueVar: QueryVariable = textValueArg match {
            case objVar: algebra.Var =>
              makeEntityFromVar(objVar) match {
                case queryVar: QueryVariable => queryVar
                case _                       =>
                  throw GravsearchException(
                    s"Entity $objVar not allowed in regex function as the first argument, a variable is required",
                  )
              }
            case other =>
              throw GravsearchException(
                s"$other is not allowed in regex function as first argument, a variable is required",
              )
          }

          // second argument representing the REGEX pattern to be used to perform the check
          val patternArg: algebra.ValueExpr = regex.getPatternArg

          val pattern: String = patternArg match {
            case valConstant: algebra.ValueConstant =>
              valConstant.getValue.stringValue()
            case other =>
              throw GravsearchException(
                s"$other not allowed in regex function as the second argument, a string is expected",
              )

          }

          // third argument representing the modifier to be used with when applying the REGEX pattern
          val modifier: Option[String] = Option(regex.getFlagsArg) match {
            case Some(valConstant: algebra.ValueConstant) => Some(valConstant.getValue.stringValue())
            case None                                     => None
            case other                                    =>
              throw GravsearchException(
                s"$other not allowed in regex function as the third argument, a string is expected",
              )

          }

          validateRegex(pattern, modifier)

          RegexFunction(
            textExpr = textValueVar,
            pattern = pattern,
            modifier = modifier,
          )

        case lang: algebra.Lang =>
          val textValueVar = lang.getArg match {
            case objVar: algebra.Var =>
              makeEntityFromVar(objVar) match {
                case queryVar: QueryVariable => queryVar
                case _                       =>
                  throw GravsearchException(
                    s"Entity $objVar not allowed in lang function as an argument, a variable is required",
                  )
              }
            case other =>
              throw GravsearchException(
                s"$other is not allowed in lang function as an argument, a variable is required",
              )
          }

          LangFunction(textValueVar)

        case other => throw GravsearchException(s"Unsupported FILTER expression: ${other.getClass}")
      }
    }

    override def meet(node: algebra.Filter): Unit = {
      def makeFilterNotExists(not: algebra.Not): FilterNotExistsPattern[QueryIri] =
        not.getArg match {
          case exists: algebra.Exists =>
            val subQueryVisitor = new ConstructQueryModelVisitor(converter, isInNegation = true)
            exists.getSubQuery.visit(subQueryVisitor)
            schemas ++= subQueryVisitor.schemas
            FilterNotExistsPattern(subQueryVisitor.getWherePatterns)

          case _ => throw GravsearchException(s"Unsupported NOT expression: $not")
        }

      // Visit the nodes that the filter applies to.
      node.getArg.visit(this)

      // Is this a FILTER with an expression, or a FILTER NOT EXISTS?
      val filterQueryPattern: QueryPattern[QueryIri] = node.getCondition match {
        case not: algebra.Not =>
          // It's a FILTER NOT EXISTS.
          makeFilterNotExists(not)

        case other =>
          // It's a FILTER with an expression.
          FilterPattern(expression = makeFilterExpression(other))
      }

      // Add the FILTER.
      wherePatterns.append(filterQueryPattern)
    }

    override def meet(node: algebra.FunctionCall): Unit =
      unsupported(node)

    override def meet(node: algebra.Group): Unit =
      unsupported(node)

    override def meet(node: algebra.GroupConcat): Unit =
      unsupported(node)

    override def meet(node: algebra.GroupElem): Unit =
      unsupported(node)

    override def meet(node: algebra.If): Unit =
      unsupported(node)

    override def meet(node: algebra.In): Unit =
      unsupported(node)

    override def meet(insertData: algebra.InsertData): Unit =
      unsupported(insertData)

    override def meet(node: algebra.Intersection): Unit =
      unsupported(node)

    override def meet(node: algebra.IRIFunction): Unit =
      unsupported(node)

    override def meet(node: algebra.IsBNode): Unit =
      unsupported(node)

    override def meet(node: algebra.MathExpr): Unit =
      unsupported(node)

    override def meet(node: algebra.LocalName): Unit =
      unsupported(node)

    override def meet(load: algebra.Load): Unit =
      unsupported(load)

    override def meet(node: algebra.LeftJoin): Unit = {
      // Visit the nodes that aren't in the OPTIONAL.
      node.getLeftArg.visit(this)

      // Visit the nodes that are in the OPTIONAL.
      val rightArgVisitor = new ConstructQueryModelVisitor(converter, isInNegation = isInNegation)
      node.getRightArg.visit(rightArgVisitor)

      // If the OPTIONAL has a condition, construct a FILTER to represent the condition.
      val filterPattern = if (node.hasCondition) {
        Some(FilterPattern(makeFilterExpression(node.getCondition)))
      } else {
        None
      }

      positiveEntities ++= rightArgVisitor.positiveEntities
      schemas ++= rightArgVisitor.schemas
      wherePatterns.append(OptionalPattern(rightArgVisitor.getWherePatterns ++ filterPattern))
    }

    override def meet(node: algebra.LangMatches): Unit =
      unsupported(node)

    override def meet(node: algebra.Lang): Unit =
      unsupported(node)

    // RDF 1.2 directional language-tagged strings (added in RDF4J 6).
    override def meet(node: algebra.LangDir): Unit =
      unsupported(node)

    override def meet(node: algebra.StrLangDir): Unit =
      unsupported(node)

    override def meet(node: algebra.HasLang): Unit =
      unsupported(node)

    override def meet(node: algebra.HasLangDir): Unit =
      unsupported(node)

    override def meet(node: algebra.Label): Unit =
      unsupported(node)

    override def meet(node: algebra.Join): Unit =
      // Successive statements are connected by Joins.
      node.visitChildren(this)

    override def meet(node: algebra.AggregateFunctionCall): Unit =
      unsupported(node)

    override def meetOther(node: algebra.QueryModelNode): Unit =
      unsupported(node)
  }

}
