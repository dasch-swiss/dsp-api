/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.mainquery

import scala.language.strictEquality

import dsp.errors.GravsearchException
import org.knora.webapi.*
import org.knora.webapi.messages.util.ErrorHandlingMap
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.messages.util.rdf.VariableResultsRow
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.messages.util.search.gravsearch.prequery.GravsearchToPrequeryTransformer
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.search.SparqlIri

object GravsearchMainQueryGenerator {

  /**
   * Constants used in the processing of Gravsearch queries.
   *
   * These constants are used to create SPARQL CONSTRUCT queries to be executed by the triplestore and to process the results that are returned.
   */
  private object GravsearchConstants {

    // SPARQL variable representing the main resource and its properties
    val mainResourceVar: QueryVariable = QueryVariable("mainResourceVar")

    // SPARQL variable representing main and dependent resources
    val mainAndDependentResourceVar: QueryVariable = QueryVariable("mainAndDependentResource")

    // SPARQL variable representing the predicates of the main and dependent resources
    val mainAndDependentResourcePropVar: QueryVariable = QueryVariable("mainAndDependentResourceProp")

    // SPARQL variable representing the objects of the main and dependent resources
    val mainAndDependentResourceObjectVar: QueryVariable = QueryVariable("mainAndDependentResourceObj")

    // SPARQL variable representing the value objects of the main and dependent resources
    val mainAndDependentResourceValueObject: QueryVariable = QueryVariable("mainAndDependentResourceValueObject")

    // SPARQL variable representing the properties pointing to value objects from the main and dependent resources
    val mainAndDependentResourceValueProp: QueryVariable = QueryVariable("mainAndDependentResourceValueProp")

    // SPARQL variable representing the predicates of value objects of the main and dependent resources
    val mainAndDependentResourceValueObjectProp: QueryVariable = QueryVariable(
      "mainAndDependentResourceValueObjectProp",
    )

    // SPARQL variable representing the objects of value objects of the main and dependent resources
    val mainAndDependentResourceValueObjectObj: QueryVariable = QueryVariable("mainAndDependentResourceValueObjectObj")

    // SPARQL variable representing the standoff nodes of a (text) value object
    val standoffNodeVar: QueryVariable = QueryVariable("standoffNode")

    // SPARQL variable representing the predicates of a standoff node of a (text) value object
    val standoffPropVar: QueryVariable = QueryVariable("standoffProp")

    // SPARQL variable representing the objects of a standoff node of a (text) value object
    val standoffValueVar: QueryVariable = QueryVariable("standoffValue")

    // SPARQL variable representing the start index of a standoff node.
    val standoffStartIndexVar: QueryVariable = QueryVariable("startIndex")

    // SPARQL variable representing the standoff tag that is the target of an internal reference.
    val targetStandoffTagVar: QueryVariable = QueryVariable("targetStandoffTag")

    // SPARQL variable representing the original XML ID in a standoff tag that is the target of an internal reference.
    val targetOriginalXMLIDVar: QueryVariable = QueryVariable("targetOriginalXMLID")

    // SPARQL variable representing a list node pointed to by a (list) value object
    val listNode: QueryVariable = QueryVariable("listNode")

    // SPARQL variable representing the label of a list node pointed to by a (list) value object
    val listNodeLabel: QueryVariable = QueryVariable("listNodeLabel")

  }

  /**
   * Represents dependent resources organized by main resource.
   *
   * @param dependentResourcesPerMainResource a set of dependent resource Iris organized by main resource.
   */
  case class DependentResourcesPerMainResource(dependentResourcesPerMainResource: Map[IRI, Set[IRI]])

  /**
   * Represents value object variables and value object Iris organized by main resource.
   *
   * @param valueObjectVariablesAndValueObjectIris a set of value object Iris organized by value object variable and main resource.
   */
  case class ValueObjectVariablesAndValueObjectIris(
    valueObjectVariablesAndValueObjectIris: Map[ResourceIri, Map[QueryVariable, Set[IRI]]],
  )

  /**
   * Collects the Iris of dependent resources per main resource from the results returned by the prequery.
   * Dependent resource Iris are grouped by main resource.
   *
   * @param prequeryResponse the results returned by the prequery.
   * @param transformer      the transformer that was used to turn the Gravsearch query into the prequery.
   * @param mainResourceVar  the variable representing the main resource.
   * @return a [[DependentResourcesPerMainResource]].
   */
  def getDependentResourceIrisPerMainResource(
    prequeryResponse: SparqlSelectResult,
    transformer: GravsearchToPrequeryTransformer,
    mainResourceVar: QueryVariable,
  ): DependentResourcesPerMainResource = {

    // variables representing dependent resources
    val dependentResourceVariablesGroupConcat: Set[QueryVariable] = transformer.dependentResourceVariablesGroupConcat

    val dependentResourcesPerMainRes = prequeryResponse.results.bindings.foldLeft(Map.empty[IRI, Set[IRI]]) {
      case (acc: Map[IRI, Set[IRI]], resultRow: VariableResultsRow) =>
        // collect all the dependent resource Iris for the current main resource from prequery's response

        // the main resource's Iri
        val mainResIri: String = resultRow.rowMap(mainResourceVar.variableName)

        // get the Iris of all the dependent resources for the given main resource
        val dependentResIris: Set[IRI] = dependentResourceVariablesGroupConcat.flatMap {
          (dependentResVar: QueryVariable) =>
            // check if key exists: the variable representing dependent resources
            // could be contained in an OPTIONAL or a UNION and be unbound
            // It would be suppressed by `VariableResultsRow` in that case.
            //
            // Example: the query contains a dependent resource variable ?book within an OPTIONAL or a UNION.
            // If the query returns results for the dependent resource ?book (Iris of resources that match the given criteria),
            // those would be accessible via the variable ?book__Concat containing the aggregated results (Iris).
            val dependentResIriOption: Option[IRI] = resultRow.rowMap.get(dependentResVar.variableName)

            dependentResIriOption match {
              case Some(depResIri: IRI) =>
                // IRIs are concatenated by GROUP_CONCAT using a separator, split them.
                // Ignore empty strings, which could result from unbound variables in a UNION.
                depResIri.split(GroupConcat.Separator).toSeq.filter(_.nonEmpty)

              case None => Set.empty[IRI] // no Iri present since variable was inside aan OPTIONAL or UNION
            }

        }

        acc + (mainResIri -> dependentResIris)
    }

    DependentResourcesPerMainResource(
      new ErrorHandlingMap(
        dependentResourcesPerMainRes,
        key => throw GravsearchException(s"main resource not found: $key"),
      ),
    )
  }

  /**
   * Collects object variables and their values per main resource from the results returned by the prequery.
   * Value objects variables and their Iris are grouped by main resource.
   *
   * @param prequeryResponse              the results returned by the prequery.
   * @param valueObjectVariablesConcat    the GROUP_CONCAT value-object variables present in the prequery's WHERE clause
   *                                      (i.e. `transformer.valueObjectVariablesGroupConcat`).
   * @param mainResourceVar               the variable representing the main resource.
   * @return [[ValueObjectVariablesAndValueObjectIris]].
   */
  def getValueObjectVarsAndIrisPerMainResource(
    prequeryResponse: SparqlSelectResult,
    valueObjectVariablesConcat: Set[QueryVariable],
    mainResourceVar: QueryVariable,
  ): ValueObjectVariablesAndValueObjectIris = {

    val valueObjVarsAndIris: Map[ResourceIri, Map[QueryVariable, Set[IRI]]] =
      prequeryResponse.results.bindings.foldLeft(Map.empty[ResourceIri, Map[QueryVariable, Set[IRI]]]) {
        (acc: Map[ResourceIri, Map[QueryVariable, Set[IRI]]], resultRow: VariableResultsRow) =>
          // The main resource's Iri. For some incoming-link shapes (variable-predicate searches such as
          // `searchIncomingLinks`) the prequery can bind the main resource variable to a non-resource IRI,
          // e.g. a LinkValue node (`.../values/...`). Such rows are spurious and must be skipped rather than
          // crashing the whole request — see DEV-6604.
          ResourceIri.from(resultRow.rowMap(mainResourceVar.variableName)) match {
            case Left(_)           => acc
            case Right(mainResIri) =>
              // the the variables representing value objects and their Iris
              val valueObjVarToIris: Map[QueryVariable, Set[IRI]] = valueObjectVariablesConcat.map {
                (valueObjVarConcat: QueryVariable) =>
                  // check if key exists: the variable representing value objects
                  // could be contained in an OPTIONAL or a UNION and be unbound
                  // It would be suppressed by `VariableResultsRow` in that case.

                  // this logic works like in the case of dependent resources, see `getDependentResourceIrisPerMainResource` above.
                  val valueObjIrisOption: Option[IRI] = resultRow.rowMap.get(valueObjVarConcat.variableName)

                  val valueObjIris: Set[IRI] = valueObjIrisOption match {

                    case Some(valObjIris) =>
                      // IRIs are concatenated by GROUP_CONCAT using a separator, split them.
                      // Ignore empty strings, which could result from unbound variables in a UNION.
                      valObjIris.split(GroupConcat.Separator).toSet.filter(_.nonEmpty)

                    case None => Set.empty[IRI] // since variable was inside aan OPTIONAL or UNION

                  }

                  valueObjVarConcat -> valueObjIris
              }.toMap

              val valueObjVarToIrisErrorHandlingMap = new ErrorHandlingMap(
                valueObjVarToIris,
                { (key: QueryVariable) =>
                  throw GravsearchException(s"variable not found: $key")
                },
              )
              acc + (mainResIri -> valueObjVarToIrisErrorHandlingMap)
          }
      }

    ValueObjectVariablesAndValueObjectIris(
      new ErrorHandlingMap(valueObjVarsAndIris, key => throw GravsearchException(s"main resource not found: $key")),
    )
  }

  /**
   * Creates the main query to be sent to the triplestore.
   * Requests two sets of information: about the main resources and the dependent resources.
   *
   * @param mainResourceIris      IRIs of main resources to be queried.
   * @param dependentResourceIris IRIs of dependent resources to be queried.
   * @param valueObjectIris       IRIs of value objects to be queried (for both main and dependent resources)
   * @param standoffSelection     which standoff to query for text values; must be the selection used to construct the response.
   * @return the main [[ConstructQuery]] query to be executed.
   */
  def createMainQuery(
    mainResourceIris: Set[DataIri],
    dependentResourceIris: Set[SparqlIri],
    valueObjectIris: Set[DataIri],
    standoffSelection: StandoffSelection,
  ): ConstructQuery[SparqlIri] = {
    import GravsearchConstants.*

    // WHERE patterns for the main resource variable: check that main resource is a knora-base:Resource and that it is not marked as deleted
    val wherePatternsForMainResource: Seq[QueryPattern[SparqlIri]] = Seq(
      ValuesPattern(
        mainResourceVar,
        mainResourceIris.map(IriRef(_)),
      ), // a ValuePattern that binds the main resources' IRIs to the main resource variable
      StatementPattern(
        subj = mainResourceVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.Resource),
      ),
      StatementPattern(
        subj = mainResourceVar,
        pred = IriRef(KnownIris.KnoraBase.IsDeleted),
        obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
      ),
    )

    // mark main resource variable in CONSTRUCT clause
    val constructPatternsForMainResource: Seq[StatementPattern[SparqlIri]] = Seq(
      StatementPattern(
        subj = mainResourceVar,
        pred = IriRef(KnownIris.KnoraBase.IsMainResource),
        obj = XsdLiteral(value = "true", datatype = KnownIris.Xsd.Boolean),
      ),
    )

    // since a CONSTRUCT query returns a flat list of triples, we can handle main and dependent resources in the same way

    // WHERE patterns for direct statements about the main resource and dependent resources
    val wherePatternsForMainAndDependentResources: Seq[QueryPattern[SparqlIri]] = Seq(
      ValuesPattern(
        mainAndDependentResourceVar,
        (dependentResourceIris ++ mainResourceIris).map(IriRef(_)),
      ), // a ValuePattern that binds the main and dependent resources' IRIs to a variable
      StatementPattern(
        subj = mainAndDependentResourceVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.Resource),
      ),
      StatementPattern(
        subj = mainAndDependentResourceVar,
        pred = IriRef(KnownIris.KnoraBase.IsDeleted),
        obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
      ),
      StatementPattern(
        subj = mainAndDependentResourceVar,
        pred = mainAndDependentResourcePropVar,
        obj = mainAndDependentResourceObjectVar,
      ),
    )

    // mark main and dependent resources as a knora-base:Resource in CONSTRUCT clause and return direct assertions about all resources
    val constructPatternsForMainAndDependentResources: Seq[StatementPattern[SparqlIri]] = Seq(
      StatementPattern(
        subj = mainAndDependentResourceVar,
        pred = IriRef(KnownIris.Rdf.Type),
        obj = IriRef(KnownIris.KnoraBase.Resource),
      ),
      StatementPattern(
        subj = mainAndDependentResourceVar,
        pred = mainAndDependentResourcePropVar,
        obj = mainAndDependentResourceObjectVar,
      ),
    )

    if (valueObjectIris.nonEmpty) {
      // value objects are to be queried

      val mainAndDependentResourcesValueObjectsValuePattern =
        ValuesPattern(mainAndDependentResourceValueObject, valueObjectIris.map(iri => IriRef(iri)))

      // WHERE patterns for statements about the main and dependent resources' values,
      // not including standoff markup in text values
      val wherePatternsForMainAndDependentResourcesValues: Seq[QueryPattern[SparqlIri]] = Seq(
        mainAndDependentResourcesValueObjectsValuePattern,
        StatementPattern(
          subj = mainAndDependentResourceVar,
          pred = IriRef(KnownIris.KnoraBase.HasValue),
          obj = mainAndDependentResourceValueObject,
        ),
        StatementPattern(
          subj = mainAndDependentResourceVar,
          pred = mainAndDependentResourceValueProp,
          obj = mainAndDependentResourceValueObject,
        ),
        StatementPattern(
          subj = mainAndDependentResourceValueObject,
          pred = IriRef(KnownIris.KnoraBase.IsDeleted),
          obj = XsdLiteral(value = "false", datatype = KnownIris.Xsd.Boolean),
        ),
        StatementPattern(
          subj = mainAndDependentResourceValueObject,
          pred = mainAndDependentResourceValueObjectProp,
          obj = mainAndDependentResourceValueObjectObj,
        ),
        FilterPattern(
          CompareExpression(
            leftArg = mainAndDependentResourceValueObjectProp,
            operator = CompareExpressionOperator.NOT_EQUALS,
            rightArg = IriRef(KnownIris.KnoraBase.ValueHasStandoff),
          ),
        ),
      )

      // return assertions about the main and dependent resources' values in CONSTRUCT clause
      val constructPatternsForMainAndDependentResourcesValues: Seq[StatementPattern[SparqlIri]] = Seq(
        StatementPattern(
          subj = mainAndDependentResourceVar,
          pred = IriRef(KnownIris.KnoraBase.HasValue),
          obj = mainAndDependentResourceValueObject,
        ),
        StatementPattern(
          subj = mainAndDependentResourceVar,
          pred = mainAndDependentResourceValueProp,
          obj = mainAndDependentResourceValueObject,
        ),
        StatementPattern(
          subj = mainAndDependentResourceValueObject,
          pred = mainAndDependentResourceValueObjectProp,
          obj = mainAndDependentResourceValueObjectObj,
        ),
      )

      // WHERE patterns for querying the first page of standoff in each text value
      val wherePatternsForStandoff: Seq[QueryPattern[SparqlIri]] = if (standoffSelection.loadsStandoff) {
        Seq(
          mainAndDependentResourcesValueObjectsValuePattern,
        ) ++ StandoffLink.patterns(standoffSelection, mainAndDependentResourceValueObject, standoffNodeVar) ++ Seq(
          StatementPattern(subj = standoffNodeVar, pred = standoffPropVar, obj = standoffValueVar),
          StatementPattern(
            subj = standoffNodeVar,
            pred = IriRef(KnownIris.KnoraBase.StandoffTagHasStartIndex),
            obj = standoffStartIndexVar,
          ),
          OptionalPattern(
            Seq(
              StatementPattern(
                subj = standoffNodeVar,
                pred = IriRef(KnownIris.KnoraBase.StandoffTagHasInternalReference),
                obj = targetStandoffTagVar,
              ),
              StatementPattern(
                subj = targetStandoffTagVar,
                pred = IriRef(KnownIris.KnoraBase.StandoffTagHasOriginalXMLID),
                obj = targetOriginalXMLIDVar,
              ),
            ),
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

      // return standoff assertions
      val constructPatternsForStandoff: Seq[StatementPattern[SparqlIri]] = if (standoffSelection.loadsStandoff) {
        Seq(
          StatementPattern(
            subj = mainAndDependentResourceValueObject,
            pred = IriRef(KnownIris.KnoraBase.ValueHasStandoff),
            obj = standoffNodeVar,
          ),
          StatementPattern(subj = standoffNodeVar, pred = standoffPropVar, obj = standoffValueVar),
          StatementPattern(
            subj = standoffNodeVar,
            pred = IriRef(KnownIris.KnoraBase.TargetHasOriginalXMLID),
            obj = targetOriginalXMLIDVar,
          ),
        )
      } else {
        Seq.empty[StatementPattern[SparqlIri]]
      }

      ConstructQuery(
        constructClause = ConstructClause(
          statements =
            constructPatternsForMainResource ++ constructPatternsForMainAndDependentResources ++ constructPatternsForMainAndDependentResourcesValues ++ constructPatternsForStandoff,
        ),
        whereClause = WhereClause(
          Seq(
            UnionPattern(
              Seq(
                wherePatternsForMainResource,
                wherePatternsForMainAndDependentResources,
                wherePatternsForMainAndDependentResourcesValues,
                wherePatternsForStandoff,
              ).filter(_.nonEmpty),
            ),
          ),
        ),
      )

    } else {
      // no value objects are to be queried

      ConstructQuery(
        constructClause = ConstructClause(
          statements = constructPatternsForMainResource ++ constructPatternsForMainAndDependentResources,
        ),
        whereClause = WhereClause(
          Seq(
            UnionPattern(
              Seq(wherePatternsForMainResource, wherePatternsForMainAndDependentResources),
            ),
          ),
        ),
      )
    }
  }
}
