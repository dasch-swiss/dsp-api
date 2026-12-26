/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search

import scala.language.strictEquality

import org.knora.webapi.*
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.SparqlIri

object FullTextMainQueryGenerator {

  /**
   * Constants for fulltext query.
   *
   * These constants are used to create SPARQL CONSTRUCT queries to be executed by the triplestore and to process the results that are returned.
   */
  object FullTextSearchConstants {

    // SPARQL variable representing the concatenated IRIs of value objects matching the search criteria
    val valueObjectConcatVar: QueryVariable = QueryVariable("valueObjectConcat")

    // SPARQL variable representing the resources matching the search criteria
    val resourceVar: QueryVariable = QueryVariable("resource")

    // SPARQL variable representing the predicates of a resource
    val resourcePropVar: QueryVariable = QueryVariable("resourceProp")

    // SPARQL variable representing the objects of a resource
    val resourceObjectVar: QueryVariable = QueryVariable("resourceObj")

    // SPARQL variable representing the property pointing to a value object from a resource
    val resourceValueProp: QueryVariable = QueryVariable("resourceValueProp")

    // SPARQL variable representing the value objects of a resource
    val resourceValueObject: QueryVariable = QueryVariable("resourceValueObject")

    // SPARQL variable representing the predicates of a value object
    val resourceValueObjectProp: QueryVariable = QueryVariable("resourceValueObjectProp")

    // SPARQL variable representing the objects of a value object
    val resourceValueObjectObj: QueryVariable = QueryVariable("resourceValueObjectObj")

    // SPARQL variable representing the standoff nodes of a (text) value object
    val standoffNodeVar: QueryVariable = QueryVariable("standoffNode")

    // SPARQL variable representing the predicates of a standoff node of a (text) value object
    val standoffPropVar: QueryVariable = QueryVariable("standoffProp")

    // SPARQL variable representing the objects of a standoff node of a (text) value object
    val standoffValueVar: QueryVariable = QueryVariable("standoffValue")

    // SPARQL variable representing the start index of a standoff node.
    val standoffStartIndexVar: QueryVariable = QueryVariable("startIndex")
  }

  /**
   * Creates a CONSTRUCT query for the given resource and value object IRIs.
   *
   * @param resourceIris    the IRIs of the resources to be queried.
   * @param valueObjectIris the IRIs of the value objects to be queried.
   * @param standoffSelection which standoff to query for text values; must be the selection used to construct the response.
   * @return a [[ConstructQuery]].
   */
  def createMainQuery(
    resourceIris: Set[DataIri],
    valueObjectIris: Set[DataIri],
    standoffSelection: StandoffSelection,
  ): ConstructQuery[SparqlIri] = {
    import FullTextSearchConstants.*

    // WHERE patterns for the resources: check that the resource are a knora-base:Resource and that it is not marked as deleted
    val wherePatternsForResources: Seq[QueryPattern[SparqlIri]] = Seq(
      ValuesPattern(
        resourceVar,
        resourceIris.map(iri => IriRef(iri)),
      ), // a ValuePattern that binds the resource IRIs to the resource variable
      StatementPattern(
        subj = resourceVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.Resource),
      ),
      StatementPattern(
        subj = resourceVar,
        pred = IriRef(KnownIris.KnoraBase.IsDeleted),
        obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
      ),
      StatementPattern(subj = resourceVar, pred = resourcePropVar, obj = resourceObjectVar),
    )

    //  mark resources as the main resource and a knora-base:Resource in CONSTRUCT clause and return direct assertions about resources
    val constructPatternsForResources: Seq[StatementPattern[SparqlIri]] = Seq(
      StatementPattern(
        subj = resourceVar,
        pred = IriRef(KnownIris.KnoraBase.IsMainResource),
        obj = XsdLiteral(value = "true", datatype = KnownIris.Xsd.Boolean),
      ),
      StatementPattern(
        subj = resourceVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.Resource),
      ),
      StatementPattern(subj = resourceVar, pred = resourcePropVar, obj = resourceObjectVar),
    )

    if (valueObjectIris.nonEmpty) {
      // value objects are to be queried

      // WHERE patterns for statements about the resources' values
      val wherePatternsForValueObjects: Seq[QueryPattern[SparqlIri]] = Seq(
        ValuesPattern(resourceValueObject, valueObjectIris.map(iri => IriRef(iri))),
        StatementPattern(
          subj = resourceVar,
          pred = IriRef(KnownIris.KnoraBase.HasValue),
          obj = resourceValueObject,
        ),
        StatementPattern(subj = resourceVar, pred = resourceValueProp, obj = resourceValueObject),
        StatementPattern(
          subj = resourceValueObject,
          pred = IriRef(KnownIris.KnoraBase.IsDeleted),
          obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
        ),
        StatementPattern(
          subj = resourceValueObject,
          pred = resourceValueObjectProp,
          obj = resourceValueObjectObj,
        ),
      )

      // return assertions about value objects
      val constructPatternsForValueObjects: Seq[StatementPattern[SparqlIri]] = Seq(
        StatementPattern(
          subj = resourceVar,
          pred = IriRef(KnownIris.KnoraBase.HasValue),
          obj = resourceValueObject,
        ),
        StatementPattern(subj = resourceVar, pred = resourceValueProp, obj = resourceValueObject),
        StatementPattern(subj = resourceValueObject, pred = resourceValueObjectProp, obj = resourceValueObjectObj),
      )

      // WHERE patterns for querying the first page of standoff in each text value
      val wherePatternsForStandoff: Seq[QueryPattern[SparqlIri]] = if (standoffSelection.loadsStandoff) {
        Seq(
          ValuesPattern(resourceValueObject, valueObjectIris.map(iri => IriRef(iri))),
        ) ++ StandoffLink.patterns(standoffSelection, resourceValueObject, standoffNodeVar) ++ Seq(
          StatementPattern(subj = standoffNodeVar, pred = standoffPropVar, obj = standoffValueVar),
          StatementPattern(
            subj = standoffNodeVar,
            pred = IriRef(KnownIris.KnoraBase.StandoffTagHasStartIndex),
            obj = standoffStartIndexVar,
          ),
          FilterPattern(
            CompareExpression(
              leftArg = standoffStartIndexVar,
              operator = CompareExpressionOperator.GREATER_THAN_OR_EQUAL_TO,
              rightArg = XsdLiteral(value = "0", datatype = KnownIris.Xsd.Integer),
            ),
          ),
        )
      } else {
        Seq.empty[QueryPattern[SparqlIri]]
      }

      // return standoff
      val constructPatternsForStandoff: Seq[StatementPattern[SparqlIri]] = if (standoffSelection.loadsStandoff) {
        Seq(
          StatementPattern(
            subj = resourceValueObject,
            pred = IriRef(KnownIris.KnoraBase.ValueHasStandoff),
            obj = standoffNodeVar,
          ),
          StatementPattern(subj = standoffNodeVar, pred = standoffPropVar, obj = standoffValueVar),
        )
      } else {
        Seq.empty[StatementPattern[SparqlIri]]
      }

      ConstructQuery(
        constructClause = ConstructClause(
          statements = constructPatternsForResources ++ constructPatternsForValueObjects ++ constructPatternsForStandoff,
        ),
        whereClause = WhereClause(
          Seq(
            UnionPattern(
              Seq(wherePatternsForResources, wherePatternsForValueObjects, wherePatternsForStandoff).filter(_.nonEmpty),
            ),
          ),
        ),
      )

    } else {
      // no value objects are to be queried

      ConstructQuery(
        constructClause = ConstructClause(
          statements = constructPatternsForResources,
        ),
        whereClause = WhereClause(
          Seq(
            UnionPattern(
              Seq(wherePatternsForResources),
            ),
          ),
        ),
      )
    }

  }

}
