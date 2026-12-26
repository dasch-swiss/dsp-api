/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import scala.language.strictEquality

import dsp.errors.AssertionException
import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.SparqlIri

object SparqlTransformer {

  /**
   * Creates a syntactically valid variable base name, based on the given entity.
   *
   * @param entity the entity to be used to create a base name for a variable.
   * @return a base name for a variable.
   * @see [[createInferenceVariable]], which does not reuse this method because it is lossy (distinct
   *      inputs can escape to the same string) and gives no `VARNAME` guarantee for any entity kind.
   */
  def escapeEntityForVariable(entity: Entity[SparqlIri]): String = {
    val entityStr = entity match {
      case QueryVariable(varName)       => varName
      case IriRef(iriLiteral, _)        => iriLiteral.value
      case XsdLiteral(stringLiteral, _) => stringLiteral
      case _: LuceneQueryArgs           =>
        throw GravsearchException(s"A text:query object cannot name a variable: ${entity.asText}")
      case _ => throw GravsearchException(s"A unique variable name could not be made for ${entity.asText}")
    }

    entityStr
      .replaceAll("[:/.#-]", "")
      .replaceAll("\\s", "") // TODO: check if this is complete and if it could lead to collision of variable names
  }

  /**
   * Creates a unique variable name from the given entity and the local part of a property IRI.
   *
   * @param base        the entity to use to create the variable base name.
   * @param propertyIri the IRI of the property whose local part will be used to form the unique name.
   * @return a unique variable.
   */
  def createUniqueVariableNameFromEntityAndProperty(base: Entity[SparqlIri], propertyIri: IRI): QueryVariable = {
    val propertyHashIndex = propertyIri.lastIndexOf('#')

    if (propertyHashIndex > 0) {
      val propertyName = propertyIri.substring(propertyHashIndex + 1)
      QueryVariable(escapeEntityForVariable(base) + "__" + escapeEntityForVariable(QueryVariable(propertyName)))
    } else {
      throw AssertionException(s"Invalid property IRI: $propertyIri")
    }
  }

  /**
   * Creates a unique variable name representing the `rdf:type` of an entity with a given base class.
   *
   * @param base         the entity to use to create the variable base name.
   * @param baseClassIri a base class of the entity's type.
   * @return a unique variable.
   */
  def createUniqueVariableNameForEntityAndBaseClass(
    base: Entity[SparqlIri],
    baseClassIri: IriRef[SparqlIri],
  ): QueryVariable =
    QueryVariable(escapeEntityForVariable(base) + "__subClassOf__" + escapeEntityForVariable(baseClassIri))

  /**
   * Create a unique variable from a whole statement.
   *
   * @param baseStatement the statement to be used to create the variable base name.
   * @param suffix        the suffix to be appended to the base name.
   * @return a unique variable.
   */
  def createUniqueVariableFromStatement(baseStatement: StatementPattern[SparqlIri], suffix: String): QueryVariable =
    QueryVariable(
      escapeEntityForVariable(baseStatement.subj) + "__" + escapeEntityForVariable(
        baseStatement.pred,
      ) + "__" + escapeEntityForVariable(baseStatement.obj) + "__" + suffix,
    )

  /**
   * Create a unique variable name from a whole statement for a link value.
   *
   * @param baseStatement the statement to be used to create the variable base name.
   * @return a unique variable for a link value.
   */
  def createUniqueVariableFromStatementForLinkValue(baseStatement: StatementPattern[SparqlIri]): QueryVariable =
    createUniqueVariableFromStatement(baseStatement, "LinkValue")

  /**
   * Creates a deterministic, content-derived variable name for a `VALUES` block introduced during
   * ontology inference, replacing the `scala.util.Random` fallback previously used for this purpose.
   *
   * Do not substitute [[escapeEntityForVariable]] here: it is lossy (e.g. `.../ab#cd` and `.../abc#d`
   * escape alike), and a collision would merge two unrelated `VALUES` blocks and empty the result set.
   * See `docs/05-internals/design/api-v2/gravsearch.md` § "Determinism for Snapshot Testing" for the
   * full rationale.
   *
   * @param statement the statement pattern that requires an inference variable.
   * @param kind       a short discriminator (e.g. `"resTypes"`, `"subProp"`) distinguishing the
   *                   different `VALUES` blocks that can be derived from the same statement.
   * @return a deterministic, content-derived variable.
   */
  def createInferenceVariable(statement: StatementPattern[SparqlIri], kind: String): QueryVariable = {
    val rawBase = statement.subj match {
      case QueryVariable(varName) => varName
      case IriRef(iri, _)         =>
        val iriStr        = iri.value
        val lastSeparator = math.max(iriStr.lastIndexOf('#'), iriStr.lastIndexOf('/'))
        if (lastSeparator >= 0) iriStr.substring(lastSeparator + 1) else iriStr
      case other => other.toSparql
    }
    val base = rawBase.replaceAll("[^A-Za-z0-9_]", "")
    val hash = f"${statement.toSparql.hashCode}%08x"
    QueryVariable(s"${base}__${kind}__$hash")
  }

  /**
   * Builds the canonical `FILTER NOT EXISTS { subj knora-base:isDeleted true }` guard for the given
   * subject. Shared by [[optimiseIsDeletedWithFilter]] (which rewrites `isDeleted false` statements)
   * and the `matchFulltext` expansion in
   * [[org.knora.webapi.messages.util.search.gravsearch.prequery.AbstractPrequeryGenerator]], so both
   * emit the same AST shape and a change to how deletion is represented lives in one place.
   */
  def notDeletedFilter(subj: Entity[SparqlIri]): FilterNotExistsPattern[SparqlIri] =
    FilterNotExistsPattern(
      Seq(
        StatementPattern(
          subj = subj,
          pred = IriRef(KnownIris.KnoraBase.IsDeleted),
          obj = XsdLiteral(value = "true", datatype = KnownIris.Xsd.Boolean),
        ),
      ),
    )

  /**
   * Optimises a query by replacing `knora-base:isDeleted false` with a `FILTER NOT EXISTS` pattern
   * placed at the end of the block.
   *
   * @param patterns the block of patterns to be optimised.
   * @return the result of the optimisation.
   */
  def optimiseIsDeletedWithFilter(patterns: Seq[QueryPattern[SparqlIri]]): Seq[QueryPattern[SparqlIri]] = {
    // Separate the knora-base:isDeleted statements from the rest of the block.
    val (isDeletedPatterns: Seq[QueryPattern[SparqlIri]], otherPatterns: Seq[QueryPattern[SparqlIri]]) =
      patterns.partition {
        case StatementPattern(
              _,
              IriRef(KnownIris.KnoraBase.IsDeleted, _),
              XsdLiteral("false", KnownIris.Xsd.Boolean),
            ) =>
          true
        case _ => false
      }

    // Replace the knora-base:isDeleted statements with FILTER NOT EXISTS patterns.
    val filterPatterns: Seq[FilterNotExistsPattern[SparqlIri]] = isDeletedPatterns.collect {
      case statementPattern: StatementPattern[SparqlIri] => notDeletedFilter(statementPattern.subj)
    }

    otherPatterns ++ filterPatterns
  }
}
