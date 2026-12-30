/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search

import scala.language.strictEquality

import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.search.DataGraphs
import org.knora.webapi.slice.search.QueryIri
import org.knora.webapi.slice.search.SparqlIri

sealed trait SparqlGenerator[+I <: StringValue] {
  def asText: String

  final def toSparql(using I <:< SparqlIri): String = asText
}

/**
 * Represents something that can be the subject, predicate, or object of a triple pattern in a query.
 */
sealed trait Entity[+I <: StringValue] extends Expression[I]

/**
 * Represents something that can be returned by a SELECT query.
 */
trait SelectQueryColumn extends Entity[Nothing]

/**
 * Represents a variable in a query.
 *
 * @param variableName the name of the variable.
 */
case class QueryVariable(variableName: String) extends SelectQueryColumn {
  override def asText: String = s"?$variableName"

  override def getVariables: Set[QueryVariable] = Set(this)
}

/**
 * Represents a GROUP_CONCAT statement that combines several values into one, separated by a character.
 *
 * @param inputVariable      the variable to be concatenated.
 * @param separator          the separator to be used when concatenating the single results.
 * @param outputVariableName the name of the variable representing the concatenated result.
 */
case class GroupConcat(inputVariable: QueryVariable, separator: Char, outputVariableName: String)
    extends SelectQueryColumn {

  val outputVariable: QueryVariable = QueryVariable(outputVariableName)

  override def asText: String =
    s"""(GROUP_CONCAT(DISTINCT(IF(BOUND(${inputVariable.asText}), STR(${inputVariable.asText}), "")); SEPARATOR='$separator') AS ${outputVariable.asText})"""

  override def getVariables: Set[QueryVariable] = Set(inputVariable)
}

object GroupConcat {
  val Separator: Char = '\u001F'
}

/**
 * Represents a COUNT statement that counts how many instances/rows are returned for [[inputVariable]].
 *
 * @param inputVariable      the variable to count.
 * @param distinct           indicates whether DISTINCT has to be used inside COUNT.
 * @param outputVariableName the name of the variable representing the result.
 */
case class Count(inputVariable: QueryVariable, distinct: Boolean, outputVariableName: String)
    extends SelectQueryColumn {

  val outputVariable: QueryVariable = QueryVariable(outputVariableName)

  private val distinctAsStr: String = if (distinct) {
    "DISTINCT"
  } else {
    ""
  }

  override def asText: String =
    s"(COUNT($distinctAsStr ${inputVariable.asText}) AS ${outputVariable.asText})"

  override def getVariables: Set[QueryVariable] = Set(inputVariable, outputVariable)
}

/**
 * Represents an IRI in a query.
 *
 * @param iri the IRI.
 */
case class IriRef[+I <: StringValue](iri: I, propertyPathOperator: Option[Char] = None) extends Entity[I] {

  override def asText: String =
    if (propertyPathOperator.nonEmpty) {
      s"<$iri>${propertyPathOperator.get}"
    } else {
      s"<$iri>"
    }

  override def getVariables: Set[QueryVariable] = Set.empty
}

/**
 * Represents a literal value with an XSD type.
 *
 * @param value    the raw (SPARQL-unescaped) literal value; rendering escapes it.
 * @param datatype the value's XSD type IRI.
 */
case class XsdLiteral[+I <: StringValue](value: String, datatype: I) extends Entity[I] {
  override def asText: String = {
    // We use xsd:dateTimeStamp in Gravsearch, but xsd:dateTime in the triplestore.
    val transformedDatatype = if (datatype.value == OntologyConstants.Xsd.DateTimeStamp) {
      OntologyConstants.Xsd.DateTime
    } else {
      datatype.value
    }

    "\"" + SparqlStringLiteral.escape(value) + s"\"^^<$transformedDatatype>"
  }

  override def getVariables: Set[QueryVariable] = Set.empty
}

/**
 * The object of a Jena `text:query` statement: `("term" limit)`. Every Gravsearch `text:query` object is
 * one of these, because without the limit Jena silently caps the lookup at 10,000 hits.
 *
 * @param term  the raw (SPARQL-unescaped) Lucene query string; rendering escapes it.
 * @param limit the maximum number of Lucene hits.
 */
final case class LuceneQueryArgs(term: String, limit: Int) extends Entity[SparqlIri] {
  override def asText: String = s"(\"${SparqlStringLiteral.escape(term)}\" $limit)"

  override def getVariables: Set[QueryVariable] = Set.empty
}

/**
 * The shared escape for text embedded in a generated SPARQL string literal. [[XsdLiteral]], [[RegexFunction]]
 * and [[LuceneQueryArgs]] apply it when rendering, so the AST always holds raw values and callers never pre-escape.
 */
object SparqlStringLiteral {

  /**
   * Escapes `\`, `"`, LF and CR so that `s` can be embedded in a double-quoted SPARQL string literal.
   * The backslash must be replaced first, or the backslashes inserted for the others would be re-escaped.
   */
  def escape(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")
}

/**
 * Represents a statement pattern or block pattern in a query.
 */
sealed trait QueryPattern[+I <: StringValue] extends SparqlGenerator[I] derives CanEqual

/**
 * Represents a statement pattern in a query.
 *
 * @param subj       the subject of the statement.
 * @param pred       the predicate of the statement.
 * @param obj        the object of the statement.
 */
case class StatementPattern[+I <: StringValue](subj: Entity[I], pred: Entity[I], obj: Entity[I])
    extends QueryPattern[I] {
  override def asText: String = s"${subj.asText} ${pred.asText} ${obj.asText} .\n"
}

/**
 * Represents a BIND command in a query.
 *
 * @param variable   the variable in the BIND.
 * @param expression the expression to be bound to the variable.
 */
case class BindPattern[+I <: StringValue](variable: QueryVariable, expression: Expression[I]) extends QueryPattern[I] {
  override def asText: String =
    s"BIND(${expression.asText} AS ${variable.asText})\n"
}

/**
 * Represents the supported logical operators in a [[CompareExpression]].
 */
object CompareExpressionOperator extends Enumeration {
  given CanEqual[Value, Value] = CanEqual.derived

  val EQUALS: CompareExpressionOperator.Value = Value("=")

  val GREATER_THAN: CompareExpressionOperator.Value = Value(">")

  val GREATER_THAN_OR_EQUAL_TO: CompareExpressionOperator.Value = Value(">=")

  val LESS_THAN: CompareExpressionOperator.Value = Value("<")

  val LESS_THAN_OR_EQUAL_TO: CompareExpressionOperator.Value = Value("<=")

  val NOT_EQUALS: CompareExpressionOperator.Value = Value("!=")

  val valueMap: Map[String, Value] = values.map(v => (v.toString, v)).toMap

  /**
   * Given the name of a value in this enumeration, returns the value. If the value is not found, the provided error function is called.
   *
   * @param name     the name of the value.
   * @param errorFun the function to be called in case of an error.
   * @return the requested value.
   */
  def lookup(name: String, errorFun: => Nothing): Value =
    valueMap.get(name) match {
      case Some(value) => value
      case None        => errorFun
    }
}

/**
 * Represents an expression that can be used in a FILTER.
 */
sealed trait Expression[+I <: StringValue] extends SparqlGenerator[I] derives CanEqual {

  /**
   * Returns the set of query variables used in this expression.
   */
  def getVariables: Set[QueryVariable]
}

/**
 * Represents a comparison expression in a FILTER.
 *
 * @param leftArg  the left argument.
 * @param operator the operator.
 * @param rightArg the right argument.
 */
case class CompareExpression[+I <: StringValue](
  leftArg: Expression[I],
  operator: CompareExpressionOperator.Value,
  rightArg: Expression[I],
) extends Expression[I] {
  override def asText: String = s"(${leftArg.asText} $operator ${rightArg.asText})"

  override def getVariables: Set[QueryVariable] = leftArg.getVariables ++ rightArg.getVariables
}

/**
 * Represents an AND expression in a filter.
 *
 * @param leftArg  the left argument.
 * @param rightArg the right argument.
 */
case class AndExpression[+I <: StringValue](leftArg: Expression[I], rightArg: Expression[I]) extends Expression[I] {
  override def asText: String = s"(${leftArg.asText} && ${rightArg.asText})"

  override def getVariables: Set[QueryVariable] = leftArg.getVariables ++ rightArg.getVariables
}

/**
 * Represents an OR expression in a filter.
 *
 * @param leftArg  the left argument.
 * @param rightArg the right argument.
 */
case class OrExpression[+I <: StringValue](leftArg: Expression[I], rightArg: Expression[I]) extends Expression[I] {
  override def asText: String = s"(${leftArg.asText} || ${rightArg.asText})"

  override def getVariables: Set[QueryVariable] = leftArg.getVariables ++ rightArg.getVariables
}

/**
 * A trait representing arithmetic operators.
 */
sealed trait ArithmeticOperator

/**
 * Represents the plus operator.
 */
case object PlusOperator extends ArithmeticOperator {
  override def toString = "+"
}

/**
 * Represents the minus operator.
 */
case object MinusOperator extends ArithmeticOperator {
  override def toString = "-"
}

/**
 * Represents an integer literal.
 */
case class IntegerLiteral(value: Int) extends Expression[Nothing] {
  override def asText: String = value.toString

  override def getVariables: Set[QueryVariable] = Set.empty
}

/**
 * Represents an arithmetic expression.
 */
case class ArithmeticExpression[+I <: StringValue](
  leftArg: Expression[I],
  operator: ArithmeticOperator,
  rightArg: Expression[I],
) extends Expression[I] {
  override def asText: String = s"""${leftArg.asText} $operator ${rightArg.asText}"""

  override def getVariables: Set[QueryVariable] = leftArg.getVariables ++ rightArg.getVariables
}

/**
 * Represents a regex function in a query (in a FILTER).
 *
 * @param textExpr the expression representing the text value or string literal to be checked against the provided pattern.
 * @param pattern  the raw (SPARQL-unescaped) REGEX pattern; rendering escapes it.
 * @param modifier the raw REGEX flags, if any; rendering escapes them.
 */
case class RegexFunction[+I <: StringValue](textExpr: Expression[I], pattern: String, modifier: Option[String])
    extends Expression[I] {
  override def asText: String = {
    val escapedPattern = SparqlStringLiteral.escape(pattern)
    modifier match {
      case Some(modifierStr) =>
        s"""regex(${textExpr.asText}, "$escapedPattern", "${SparqlStringLiteral.escape(modifierStr)}")"""

      case None =>
        s"""regex(${textExpr.asText}, "$escapedPattern")"""
    }
  }

  override def getVariables: Set[QueryVariable] = textExpr.getVariables
}

/**
 * Represents a lang function in  a query (in a FILTER).
 *
 * @param textValueVar the variable representing the text value to be restricted to the specified language.
 */
case class LangFunction(textValueVar: QueryVariable) extends Expression[Nothing] {
  override def asText: String = s"""lang(${textValueVar.asText})"""

  override def getVariables: Set[QueryVariable] = Set(textValueVar)
}

/**
 * Represents the SPARQL `substr` function.
 *
 * @param textLiteralVar   the variable containing the string literal from which a substring is to be taken.
 * @param startExpression  an expression representing the 1-based index of the first character of the substring.
 * @param lengthExpression the length of the substring.
 */
case class SubStrFunction[+I <: StringValue](
  textLiteralVar: QueryVariable,
  startExpression: Expression[I],
  lengthExpression: Expression[I],
) extends Expression[I] {
  override def asText: String =
    s"""substr(${textLiteralVar.asText}, ${startExpression.asText}, ${lengthExpression.asText})"""

  override def getVariables: Set[QueryVariable] = Set(textLiteralVar)
}

/**
 * Represents the SPARQL `str` function.
 *
 * @param textLiteralVar the variable containing the string literal possibly with a language tag from which the string is to be taken.
 */
case class StrFunction(textLiteralVar: QueryVariable) extends Expression[Nothing] {
  override def asText: String = s"""str(${textLiteralVar.asText})"""

  override def getVariables: Set[QueryVariable] = Set(textLiteralVar)
}

/**
 * Represents a function call in a filter.
 *
 * @param functionIri the IRI of the function.
 * @param args        the arguments passed to the function.
 */
case class FunctionCallExpression[+I <: StringValue](functionIri: IriRef[I], args: Seq[Entity[I]])
    extends Expression[I] {
  override def asText: String = s"<${functionIri.iri}>(${args.map(_.asText).mkString(", ")})"

  /**
   * Gets the argument at the given position as a [[QueryVariable]].
   * Throws a [[GravsearchException]] no argument exists at the given position or if it is not a [[QueryVariable]].
   *
   * @param pos the argument to be returned from [[args]].
   * @return a [[QueryVariable]].
   */
  def getArgAsQueryVar(pos: Int): QueryVariable = {

    if (args.size <= pos)
      throw GravsearchException(
        s"Not enough arguments given for call of $functionIri. ${args.size} are given, argument at position $pos is requested (0-based index)",
      )

    args(pos) match {
      case queryVar: QueryVariable => queryVar

      case other => throw GravsearchException(s"Variable required as function argument: $other")
    }

  }

  /**
   * Gets the argument at the given position as a [[XsdLiteral]] of the given datatype.
   * Throws a [[GravsearchException]] no argument exists at the given position or if it is not a [[XsdLiteral]] of the requested datatype.
   *
   * @param pos         the argument to be returned from [[args]].
   * @param xsdDatatype the argeument's datatype.
   * @return an [[XsdLiteral]].
   */
  def getArgAsLiteral(pos: Int, xsdDatatype: ExternalIri): XsdLiteral[I] = {

    if (args.size <= pos)
      throw GravsearchException(
        s"Not enough arguments given for call of $functionIri. ${args.size} are given, argument at position $pos is requested (0-based index)",
      )

    args(pos) match {
      case literal: XsdLiteral[I] if literal.datatype.value == xsdDatatype.value => literal

      case other => throw GravsearchException(s"Literal of type $xsdDatatype required as function argument: $other")

    }

  }

  override def getVariables: Set[QueryVariable] = args.toSet.flatMap((arg: Entity[I]) => arg.getVariables)
}

/**
 * @param args the candidate expressions, evaluated in order; COALESCE returns the first bound one.
 */
case class CoalesceFunction[+I <: StringValue](args: Seq[Entity[I]]) extends Expression[I] {
  override def asText: String = s"COALESCE(${args.map(_.asText).mkString(", ")})"

  override def getVariables: Set[QueryVariable] = args.toSet.flatMap((arg: Entity[I]) => arg.getVariables)
}

/**
 * Represents a FILTER pattern in a query.
 *
 * @param expression the expression in the FILTER.
 */
case class FilterPattern[+I <: StringValue](expression: Expression[I]) extends QueryPattern[I] {
  override def asText: String = s"FILTER(${expression.asText})\n"
}

/**
 * Represents VALUES in a query.
 *
 * @param variable the variable that the values will be assigned to.
 * @param values   the IRIs that will be assigned to the variable.
 */
case class ValuesPattern(variable: QueryVariable, values: Set[IriRef[SparqlIri]]) extends QueryPattern[SparqlIri] {
  // Sorted to keep the rendered query byte-stable for the golden snapshots, independent of Set iteration order.
  override def asText: String =
    s"VALUES ${variable.asText} { ${values.toSeq.map(_.asText).sorted.mkString(" ")} }\n"
}

/**
 * Represents a UNION in the WHERE clause of a query.
 *
 * @param blocks the blocks of patterns contained in the UNION.
 */
case class UnionPattern[+I <: StringValue](blocks: Seq[Seq[QueryPattern[I]]]) extends QueryPattern[I] {
  override def asText: String = {
    val blocksAsStrings = blocks.map { (block: Seq[QueryPattern[I]]) =>
      val queryPatternStrings: Seq[String] = block.map { (queryPattern: QueryPattern[I]) =>
        queryPattern.asText
      }

      queryPatternStrings.mkString
    }

    "{\n" + blocksAsStrings.mkString("} UNION {\n") + "}\n"
  }
}

/**
 * Represents an OPTIONAL in the WHERE clause of a query.
 *
 * @param patterns the patterns in the OPTIONAL block.
 */
case class OptionalPattern[+I <: StringValue](patterns: Seq[QueryPattern[I]]) extends QueryPattern[I] {
  override def asText: String = {
    val queryPatternStrings: Seq[String] = patterns.map { (queryPattern: QueryPattern[I]) =>
      queryPattern.asText
    }

    "OPTIONAL {\n" + queryPatternStrings.mkString + "}\n"
  }
}

/**
 * Represents a FILTER NOT EXISTS in a query.
 *
 * @param patterns the patterns contained in the FILTER NOT EXISTS.
 */
case class FilterNotExistsPattern[+I <: StringValue](patterns: Seq[QueryPattern[I]]) extends QueryPattern[I] {
  override def asText: String = s"FILTER NOT EXISTS {\n ${patterns.map(_.asText).mkString}\n}\n"
}

/**
 * Represents a MINUS in a query.
 *
 * @param patterns the patterns contained in the MINUS.
 */
case class MinusPattern[+I <: StringValue](patterns: Seq[QueryPattern[I]]) extends QueryPattern[I] {
  override def asText: String = s"MINUS {\n ${patterns.map(_.asText).mkString}\n}\n"
}

/**
 * Represents a fully opaque group of patterns, rendered verbatim as `{ ... }`. Every traversal pass
 * (the [[org.knora.webapi.messages.util.search.gravsearch.transformers.OntologyInferencer]]
 * inference pass, and [[org.knora.webapi.messages.util.search.gravsearch.transformers.PrequeryPatternOrdering]])
 * treats a `GroupPattern` as an opaque leaf and passes it through unchanged. Used to emit hand-proven SPARQL
 * shapes whose interior must survive unmodified, e.g. the `matchFulltext` function's expansion.
 *
 * @param patterns the patterns contained in the group, rendered verbatim in document order.
 */
case class GroupPattern(patterns: Seq[QueryPattern[SparqlIri]]) extends QueryPattern[SparqlIri] {
  override def asText: String = "{\n" + patterns.map(_.asText).mkString + "}\n"
}

/**
 * A subquery `{ SELECT DISTINCT ?variable WHERE { ... } }`. Like [[GroupPattern]] it is opaque to every pass, and by
 * convention it is only emitted inside a [[GroupPattern]], e.g. to deduplicate the `matchFulltext` Lucene hits before they are joined.
 * Its patterns may include a [[GraphPattern]].
 *
 * @param variable the single projected variable.
 * @param patterns the subquery's WHERE patterns, rendered verbatim in document order.
 */
case class SubSelectPattern(variable: QueryVariable, patterns: Seq[QueryPattern[SparqlIri]])
    extends QueryPattern[SparqlIri] {
  override def asText: String =
    s"{\nSELECT DISTINCT ${variable.asText} WHERE {\n" + patterns.map(_.asText).mkString + "}\n}\n"
}

/**
 * `GRAPH <graph> { statement }`: evaluates one statement against named data graphs instead of the union graph. One
 * graph renders as that single block; several render as a UNION of such blocks, one per graph, around the same
 * statement, the shape [[DataGraphs.scope]] renders for sparql-builder queries; change both. Wraps only the Lucene
 * `text:query` statement of a project-scoped fulltext lookup, and the constructor rejects any other statement
 * (`docs/adr/0012-graph-scoped-lucene-text-lookups.md`): every other pattern stays on the union graph, because
 * ontology-backed patterns (`rdf:type`, `rdfs:subClassOf*`) match nothing inside a project data graph.
 *
 * Opaque like [[GroupPattern]], so
 * inference never expands the wrapped statement. Unlike a [[SubSelectPattern]] it exposes the bindings of its
 * statement: [[org.knora.webapi.messages.util.search.gravsearch.transformers.PrequeryPatternOrdering]] ranks it exactly
 * as it ranks the bare statement, whatever the number of graphs.
 *
 * @param graphs    the data graphs the statement is evaluated against.
 * @param statement the single wrapped statement.
 */
case class GraphPattern(graphs: DataGraphs, statement: StatementPattern[SparqlIri]) extends QueryPattern[SparqlIri] {
  require(
    statement.pred match {
      case IriRef(pred, None) => pred.value == OntologyConstants.Fuseki.luceneQueryPredicate
      case _                  => false
    },
    s"GraphPattern wraps only a Lucene text:query statement, got: ${statement.asText}",
  )

  override def asText: String = {
    val blocks = graphs.iris.map(iri => s"GRAPH ${iri.render} {\n${statement.asText}}\n")
    if (blocks.size == 1) blocks.head else "{\n" + blocks.mkString("} UNION {\n") + "}\n"
  }
}

object GraphPattern {

  /** The Lucene `lookup`, wrapped in a [[GraphPattern]] when data graphs are given. */
  def scoped(lookup: StatementPattern[SparqlIri], dataGraphs: Option[DataGraphs]): QueryPattern[SparqlIri] =
    dataGraphs.fold[QueryPattern[SparqlIri]](lookup)(GraphPattern(_, lookup))
}

/**
 * Represents a CONSTRUCT clause in a query.
 *
 * @param statements  the statements in the CONSTRUCT clause.
 * @param querySchema if this is a Gravsearch query, represents the Knora API v2 ontology schema used in the query.
 */
case class ConstructClause[+I <: StringValue](
  statements: Seq[StatementPattern[I]],
  querySchema: Option[ApiV2Schema] = None,
) extends SparqlGenerator[I] {
  override def asText: String = "CONSTRUCT {\n" + statements.map(_.asText).mkString + "} "
}

/**
 * Represents a WHERE clause in a query.
 *
 * @param patterns         the patterns in the WHERE clause.
 * @param positiveEntities if this is a Gravsearch query, contains the entities that are used in positive contexts
 *                         in the WHERE clause, i.e. not in MINUS or FILTER NOT EXISTS.
 * @param querySchema      if this is a Gravsearch query, represents the Knora API v2 ontology schema used in the query.
 */
case class WhereClause[+I <: StringValue](
  patterns: Seq[QueryPattern[I]],
  positiveEntities: Set[Entity[QueryIri]] = Set.empty,
  querySchema: Option[ApiV2Schema] = None,
) extends SparqlGenerator[I] {
  override def asText: String = "WHERE {\n" + patterns.map(_.asText).mkString + "}\n"
}

/**
 * Represents a criterion to order by.
 *
 * @param queryVariable the variable used for ordering.
 * @param isAscending   indicates if the order is ascending or descending.
 */
case class OrderCriterion(queryVariable: QueryVariable, isAscending: Boolean) extends SparqlGenerator[Nothing] {
  override def asText: String =
    if (isAscending) {
      s"ASC(${queryVariable.asText})"
    } else {
      s"DESC(${queryVariable.asText})"
    }
}

/**
 * Represents a FROM clause.
 *
 * @param defaultGraph the graph to be used as the default graph in the query.
 */
case class FromClause(defaultGraph: IriRef[SparqlIri]) extends SparqlGenerator[SparqlIri] {
  override def asText: String = s"FROM ${defaultGraph.asText}\n"
}

/**
 * Represents a SPARQL CONSTRUCT query.
 *
 * @param constructClause the CONSTRUCT clause.
 * @param fromClause      the FROM clause, if any.
 * @param whereClause     the WHERE clause.
 * @param orderBy         the variables that the results should be ordered by.
 * @param offset          if this is a Gravsearch query, represents the OFFSET specified in the query.
 * @param querySchema     if this is a Gravsearch query, represents the Knora API v2 ontology schema used in the query.
 */
case class ConstructQuery[+I <: StringValue](
  constructClause: ConstructClause[I],
  fromClause: Option[FromClause] = None,
  whereClause: WhereClause[I],
  orderBy: Seq[OrderCriterion] = Seq.empty[OrderCriterion],
  offset: Long = 0,
  querySchema: Option[ApiV2Schema] = None,
) extends SparqlGenerator[I] {
  override def asText: String = {
    val stringBuilder = new StringBuilder

    stringBuilder
      .append(constructClause.asText)
      .append(fromClause.map(_.asText).getOrElse(""))
      .append(whereClause.asText)

    if (orderBy.nonEmpty) {
      val _ = stringBuilder.append("ORDER BY ").append(orderBy.map(_.asText).mkString(" ")).append("\n")
    }

    if (offset > 0) {
      val _ = stringBuilder.append("OFFSET ").append(offset)
    }

    stringBuilder.toString
  }
}

/**
 * Represents a SPARQL SELECT query.
 *
 * @param variables   the variables to be returned by the query.
 * @param useDistinct indicates if DISTINCT should be used.
 * @param fromClause  the FROM clause, if any.
 * @param whereClause the WHERE clause.
 * @param orderBy     the variables that the results should be ordered by.
 * @param limit       the maximum number of result rows to be returned.
 * @param offset      the offset to be used (limit of the previous query + 1 to do paging).
 */
case class SelectQuery(
  variables: Seq[SelectQueryColumn],
  useDistinct: Boolean = true,
  fromClause: Option[FromClause] = None,
  whereClause: WhereClause[SparqlIri],
  groupBy: Seq[QueryVariable] = Seq.empty[QueryVariable],
  orderBy: Seq[OrderCriterion] = Seq.empty[OrderCriterion],
  limit: Option[Int] = None,
  offset: Long = 0,
) extends SparqlGenerator[SparqlIri] {
  override def asText: String = {
    val stringBuilder = new StringBuilder

    stringBuilder.append("SELECT ")

    if (useDistinct) {
      stringBuilder.append("DISTINCT ")

    }

    stringBuilder
      .append(variables.map(_.asText).mkString(" "))
      .append("\n")
      .append(fromClause.map(_.asText).getOrElse(""))
      .append(whereClause.asText)

    if (groupBy.nonEmpty) {
      val _ = stringBuilder.append("GROUP BY ").append(groupBy.map(_.asText).mkString(" ")).append("\n")
    }

    if (orderBy.nonEmpty) {
      val _ = stringBuilder.append("ORDER BY ").append(orderBy.map(_.asText).mkString(" ")).append("\n")
    }

    if (offset > 0) {
      val _ = stringBuilder.append("OFFSET ").append(offset).append("\n")
    }

    if (limit.nonEmpty) {
      val _ = stringBuilder.append(s"LIMIT ${limit.get}").append("\n")
    }

    stringBuilder.toString
  }
}
