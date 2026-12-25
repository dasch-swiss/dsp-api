/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2e.v2.ontology

import eu.timepit.refined.types.string.NonEmptyString

import java.time.Instant

import dsp.constants.SalsahGui
import dsp.errors.AssertionException
import dsp.errors.BadRequestException
import dsp.valueobjects.Iri
import org.knora.webapi.*
import org.knora.webapi.e2e.v2.ontology.InputOntologyParsingModeV2.*
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.Rdfs
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.SmartIris
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.messages.util.rdf.*
import org.knora.webapi.messages.v2.responder.*
import org.knora.webapi.messages.v2.responder.ontologymessages.*
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.OwlCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri

/**
 * Represents a parsing mode used by [[InputOntologyV2]].
 */
enum InputOntologyParsingModeV2 {

  /**
   * A parsing mode that ignores predicates that are present in Knora responses and absent in client input.
   * In tests, this allows a Knora response containing an entity to be parsed and compared with the client input
   * that was used to create the entity.
   */
  case TestResponseParsingModeV2 extends InputOntologyParsingModeV2

  /**
   * A parsing mode that rejects data not allowed in client input.
   */
  case ClientInputParsingModeV2 extends InputOntologyParsingModeV2

  /**
   * A parsing mode for parsing everything returned in a Knora ontology response.
   */
  case KnoraOutputParsingModeV2 extends InputOntologyParsingModeV2
}

/**
 * Represents information about an ontology received as input, either from the client or from the API server (in
 * the case of a test). This information is necessarily less complete than the information in a [[ReadOntologyV2]],
 * which takes advantage of additional knowledge that is available from the triplestore.
 *
 * @param ontologyMetadata metadata about the ontology.
 * @param classes          information about classes in the ontology.
 * @param properties       information about properties in the ontology.
 * @param individuals      information about OWL named individuals in the ontology.
 * @param datatypes        the datatypes that classes of the ontology define.
 */
case class InputOntologyV2(
  ontologyMetadata: OntologyMetadataV2,
  classes: Map[SmartIri, ClassInfoContentV2] = Map.empty[SmartIri, ClassInfoContentV2],
  properties: Map[SmartIri, PropertyInfoContentV2] = Map.empty[SmartIri, PropertyInfoContentV2],
  individuals: Map[SmartIri, IndividualInfoContentV2] = Map.empty[SmartIri, IndividualInfoContentV2],
  datatypes: Map[SmartIri, DatatypeInfoV2] = Map.empty,
) {

  /**
   * Undoes the SPARQL-escaping of predicate objects. This method is meant to be used in tests after an update, when the
   * input (whose predicate objects have been escaped for use in SPARQL) needs to be compared with the updated data
   * read back from the triplestore (in which predicate objects are not escaped). It is also used in generating
   * client API code.
   *
   * @return a copy of this [[InputOntologyV2]] with all predicate objects unescaped.
   */
  def unescape: InputOntologyV2 =
    InputOntologyV2(
      ontologyMetadata = ontologyMetadata.copy(
        label = ontologyMetadata.label.map(Iri.fromSparqlEncodedString),
        comment = ontologyMetadata.comment.map(s => NonEmptyString.unsafeFrom(Iri.fromSparqlEncodedString(s.value))),
      ),
      classes = classes.map { case (classIri, classDef) =>
        classIri -> classDef.copy(predicates = unescape(classDef.predicates))
      },
      properties = properties.map { case (propertyIri, propertyDef) =>
        propertyIri -> propertyDef.copy(predicates = unescape(propertyDef.predicates))
      },
      individuals = individuals.map { case (individualIri, individualDef) =>
        individualIri -> individualDef.copy(predicates = unescape(individualDef.predicates))
      },
      datatypes = datatypes,
    )

  private def unescape(predicates: Map[SmartIri, PredicateInfoV2]): Map[SmartIri, PredicateInfoV2] =
    predicates.map { (predicateIri, predicateInfo) =>
      predicateIri -> predicateInfo.copy(objects = predicateInfo.objects.map {
        case LanguageTaggedStringLiteralV2(str, lang) => StringLiteralV2.from(Iri.fromSparqlEncodedString(str), lang)
        case PlainStringLiteralV2(str)                => PlainStringLiteralV2(Iri.fromSparqlEncodedString(str))
        case other                                    => other
      })
    }
}

final case class DatatypeInfoV2(onDatatype: SmartIri, pattern: Option[String] = None)

/**
 * Processes JSON-LD received either from the client or from the API server. This is intended to support
 * two use cases:
 *
 * 1. When an update request is received, an [[InputOntologyV2]] can be used to construct an update request message.
 * 1. In a test, in which the submitted JSON-LD is similar to the server's response, both can be converted to [[InputOntologyV2]] objects for comparison.
 */
object InputOntologyV2 {

  private implicit val stringFormatter: StringFormatter = TestStringFormatter.instance

  /**
   * Constructs an [[InputOntologyV2]] based on a JSON-LD document.
   *
   * @param jsonLDDocument a JSON-LD document representing information about the ontology.
   * @param parsingMode    the parsing mode to be used.
   * @return an [[InputOntologyV2]] representing the same information.
   */
  def fromJsonLD(
    jsonLDDocument: JsonLDDocument,
    parsingMode: InputOntologyParsingModeV2 = ClientInputParsingModeV2,
  ): InputOntologyV2 = {
    val ontologyObj: JsonLDObject     = jsonLDDocument.body
    val externalOntologyIri: SmartIri =
      ontologyObj.requireStringWithValidation(JsonLDKeywords.ID, stringFormatter.toSmartIriWithErr)

    if (!(externalOntologyIri.isKnoraApiV2DefinitionIri && externalOntologyIri.isKnoraOntologyIri)) {
      throw BadRequestException(s"Invalid ontology IRI: $externalOntologyIri")
    }

    val projectIri = ontologyObj.maybeIriInObject(
      KnoraApiV2Complex.AttachedToProject,
      (s, errorFun) => ProjectIri.from(s).getOrElse(errorFun),
    )

    val validationFun: (String, => Nothing) => String =
      (s, errorFun) => Iri.toSparqlEncodedString(s).getOrElse(errorFun)

    val ontologyLabel: Option[String] =
      ontologyObj.maybeStringWithValidation(Rdfs.Label, validationFun)

    val ontologyComment = ontologyObj
      .maybeStringWithValidation(Rdfs.Comment, validationFun)
      .map(NonEmptyString.unsafeFrom)

    val lastModificationDate: Option[Instant] = ontologyObj.maybeDatatypeValueInObject(
      key = KnoraApiV2Complex.LastModificationDate,
      expectedDatatype = OntologyConstants.Xsd.DateTimeStamp.toSmartIri,
      validationFun = (s, errorFun) => ValuesValidator.xsdDateTimeStampToInstant(s).getOrElse(errorFun),
    )

    val ontologyMetadata = OntologyMetadataV2(
      ontologyIri = externalOntologyIri,
      projectIri = projectIri,
      label = ontologyLabel,
      comment = ontologyComment,
      lastModificationDate = lastModificationDate,
    )

    val maybeGraph: Option[JsonLDArray] = ontologyObj.getArray(JsonLDKeywords.GRAPH)

    maybeGraph match {
      case Some(graph) =>
        // Make a list of (entity definition, entity type IRI)
        val entitiesWithTypes: Seq[(JsonLDObject, SmartIri)] = graph.value.map {
          case jsonLDObj: JsonLDObject =>
            val entityType =
              jsonLDObj.requireStringWithValidation(JsonLDKeywords.TYPE, stringFormatter.toSmartIriWithErr)
            (jsonLDObj, entityType)

          case _ => throw BadRequestException("@graph must contain only JSON-LD objects")
        }

        val classes: Map[SmartIri, ClassInfoContentV2] = entitiesWithTypes.collect {
          case (jsonLDObj, entityType) if OntologyConstants.ClassTypes.contains(entityType.toString) =>
            val classInfoContent = ClassInfoContentV2Builder.fromJsonLDObject(jsonLDObj, parsingMode)
            classInfoContent.classIri -> classInfoContent
        }.toMap

        val datatypes: Map[SmartIri, DatatypeInfoV2] = entitiesWithTypes.collect {
          case (jsonLDObj, entityType) if OntologyConstants.ClassTypes.contains(entityType.toString) =>
            ClassInfoContentV2Builder
              .datatypeFromJsonLDObject(jsonLDObj)
              .map(jsonLDObj.requireStringWithValidation(JsonLDKeywords.ID, stringFormatter.toSmartIriWithErr) -> _)
        }.flatten.toMap

        val properties: Map[SmartIri, PropertyInfoContentV2] = entitiesWithTypes.collect {
          case (jsonLDObj, entityType) if OntologyConstants.PropertyTypes.contains(entityType.toString) =>
            val propertyInfoContent = PropertyInfoContentV2Builder.fromJsonLDObject(jsonLDObj, parsingMode)
            propertyInfoContent.propertyIri -> propertyInfoContent
        }.toMap

        val individuals = entitiesWithTypes.collect {
          case (jsonLDObj, entityType) if entityType.toString == OntologyConstants.Owl.NamedIndividual =>
            val individualInfoContent = IndividualInfoContentV2Builder.fromJsonLDObject(jsonLDObj)
            individualInfoContent.individualIri -> individualInfoContent
        }.toMap

        // Check whether any entities are in the wrong ontology.

        val entityIris: Iterable[SmartIri] = classes.values.map(_.classIri) ++ properties.values.map(_.propertyIri) ++
          individuals.values.map(_.individualIri)

        val entityIrisInWrongOntology: Set[SmartIri] = entityIris.filter { entityIri =>
          entityIri.getOntologyFromEntity != externalOntologyIri
        }.toSet

        if (entityIrisInWrongOntology.nonEmpty) {
          throw BadRequestException(
            s"One or more entities are not in ontology $externalOntologyIri: ${entityIrisInWrongOntology.mkString(", ")}",
          )
        }

        InputOntologyV2(
          ontologyMetadata = ontologyMetadata,
          classes = classes,
          properties = properties,
          individuals = individuals,
          datatypes = datatypes,
        )

      case None =>
        // We could get an ontology with no entities in a test.
        InputOntologyV2(ontologyMetadata = ontologyMetadata)
    }
  }

  /**
   * Can read a [[ClassInfoContentV2]] from JSON-LD.
   */
  object ClassInfoContentV2Builder {

    def datatypeFromJsonLDObject(jsonLDClassDef: JsonLDObject): Option[DatatypeInfoV2] =
      jsonLDClassDef.maybeIriInObject(OntologyConstants.Owl.OnDatatype, stringFormatter.toSmartIriWithErr).map {
        (onDatatype: SmartIri) =>
          val pattern: Option[String] = jsonLDClassDef
            .getObject(OntologyConstants.Owl.WithRestrictions)
            .fold(e => throw BadRequestException(e), identity)
            .map(
              _.getRequiredString(OntologyConstants.Xsd.Pattern).fold(msg => throw BadRequestException(msg), identity),
            )
          DatatypeInfoV2(onDatatype, pattern)
      }

    // The predicates that are allowed in a class definition that is read from JSON-LD representing client input.
    private val AllowedJsonLDClassPredicatesInClientInput = Set(
      JsonLDKeywords.ID,
      JsonLDKeywords.TYPE,
      Rdfs.SubClassOf,
      Rdfs.Label,
      Rdfs.Comment,
    )

    // The predicates that are allowed in an owl:Restriction that is read from JSON-LD representing client input.
    private val AllowedJsonLDRestrictionPredicatesInClientInput = Set(
      JsonLDKeywords.TYPE,
      OntologyConstants.Owl.Cardinality,
      OntologyConstants.Owl.MinCardinality,
      OntologyConstants.Owl.MaxCardinality,
      OntologyConstants.Owl.OnProperty,
      SalsahGui.External.GuiOrder,
    )

    /**
     * Converts a JSON-LD class definition into a [[ClassInfoContentV2]].
     *
     * @param jsonLDClassDef a JSON-LD object representing a class definition.
     * @param parsingMode    the parsing mode to be used.
     * @return a [[ClassInfoContentV2]] representing the class definition.
     */
    def fromJsonLDObject(jsonLDClassDef: JsonLDObject, parsingMode: InputOntologyParsingModeV2): ClassInfoContentV2 = {
      val classIri: SmartIri =
        jsonLDClassDef.requireStringWithValidation(JsonLDKeywords.ID, stringFormatter.toSmartIriWithErr)
      val ontologySchema: OntologySchema =
        classIri.getOntologySchema.getOrElse(throw BadRequestException(s"Invalid class IRI: $classIri"))

      // Parse differently depending on parsing mode.
      val filteredClassDef: JsonLDObject = parsingMode match {
        case ClientInputParsingModeV2 =>
          // In client input mode, only certain predicates are allowed.
          val extraClassPredicates = jsonLDClassDef.value.keySet -- AllowedJsonLDClassPredicatesInClientInput

          if (extraClassPredicates.nonEmpty) {
            throw BadRequestException(
              s"The definition of $classIri contains one or more invalid predicates: ${extraClassPredicates.mkString(", ")}",
            )
          } else {
            jsonLDClassDef
          }

        case TestResponseParsingModeV2 =>
          // In test response mode, we ignore predicates that wouldn't be allowed as client input.
          JsonLDObject(jsonLDClassDef.value.view.filterKeys(AllowedJsonLDClassPredicatesInClientInput).toMap)

        case KnoraOutputParsingModeV2 =>
          // In Knora output parsing mode, we accept all predicates.
          jsonLDClassDef
      }

      val (subClassOf: Set[SmartIri], directCardinalities: Map[SmartIri, KnoraCardinalityInfo]) =
        filteredClassDef.getArray(Rdfs.SubClassOf) match {
          case Some(valueArray: JsonLDArray) =>
            val arrayElemsAsObjs: Seq[JsonLDObject] = valueArray.value.map {
              case jsonLDObj: JsonLDObject => jsonLDObj
              case other                   => throw BadRequestException(s"Unexpected value for rdfs:subClassOf: $other")
            }

            // Get the base classes from the objects of rdfs:subClassOf.
            val baseClasses: Set[SmartIri] = arrayElemsAsObjs.filter { jsonLDObj =>
              jsonLDObj.isIri
            }.map { jsonLDObj =>
              jsonLDObj.toIri(stringFormatter.toSmartIriWithErr)
            }.toSet

            // The restrictions are the object of rdfs:subClassOf that have type owl:Restriction.
            val restrictions: Seq[JsonLDObject] = arrayElemsAsObjs.filter { jsonLDObj =>
              if (jsonLDObj.isIri) {
                false
              } else {
                jsonLDObj
                  .requireStringWithValidation(JsonLDKeywords.TYPE, stringFormatter.toSmartIriWithErr)
                  .toString == OntologyConstants.Owl.Restriction
              }
            }

            val cardinalities: Map[SmartIri, KnoraCardinalityInfo] =
              restrictions.foldLeft(Map.empty[SmartIri, KnoraCardinalityInfo]) { case (acc, restriction) =>
                val isInherited =
                  restriction.value.get(KnoraApiV2Complex.IsInherited).contains(JsonLDBoolean(true))

                // If we're in client input mode and the client tries to submit an inherited cardinality, return
                // a helpful error message.
                if (isInherited && parsingMode == ClientInputParsingModeV2) {
                  throw BadRequestException("Inherited cardinalities are not allowed in this request")
                } else if (isInherited && parsingMode == TestResponseParsingModeV2) {
                  // In test response parsing mode, ignore inherited cardinalities.
                  acc
                } else {
                  // In client input mode, only certain predicates are allowed on owl:Restriction nodes.
                  if (parsingMode == ClientInputParsingModeV2) {
                    val extraRestrictionPredicates =
                      restriction.value.keySet -- AllowedJsonLDRestrictionPredicatesInClientInput

                    if (extraRestrictionPredicates.nonEmpty) {
                      throw BadRequestException(
                        s"A cardinality in the definition of $classIri contains one or more invalid predicates: ${extraRestrictionPredicates
                            .mkString(", ")}",
                      )
                    }
                  }

                  val (owlCardinalityIri: IRI, owlCardinalityValue: Int) =
                    restriction
                      .getInt(OntologyConstants.Owl.Cardinality)
                      .fold(msg => throw BadRequestException(msg), identity) match {
                      case Some(value) => OntologyConstants.Owl.Cardinality -> value

                      case None =>
                        restriction
                          .getInt(OntologyConstants.Owl.MinCardinality)
                          .fold(msg => throw BadRequestException(msg), identity) match {
                          case Some(value) => OntologyConstants.Owl.MinCardinality -> value

                          case None =>
                            restriction
                              .getInt(OntologyConstants.Owl.MaxCardinality)
                              .fold(msg => throw BadRequestException(msg), identity) match {
                              case Some(value) => OntologyConstants.Owl.MaxCardinality -> value
                              case None        =>
                                throw BadRequestException(
                                  s"Missing OWL cardinality predicate in the definition of $classIri",
                                )
                            }
                        }
                    }

                  val onProperty =
                    restriction.requireIriInObject(OntologyConstants.Owl.OnProperty, stringFormatter.toSmartIriWithErr)
                  val guiOrder = restriction
                    .getInt(SalsahGui.External.GuiOrder)
                    .fold(msg => throw BadRequestException(msg), identity)

                  val owlCardinalityInfo = OwlCardinalityInfo(
                    owlCardinalityIri = owlCardinalityIri,
                    owlCardinalityValue = owlCardinalityValue,
                    guiOrder = guiOrder,
                  )

                  val knoraCardinalityInfo = OwlCardinality.owlCardinality2KnoraCardinality(
                    propertyIri = onProperty.toString,
                    owlCardinality = owlCardinalityInfo,
                  )

                  acc + (onProperty -> knoraCardinalityInfo)
                }
              }

            (baseClasses, cardinalities)

          case None => (Set.empty[SmartIri], Map.empty[SmartIri, KnoraCardinalityInfo])
        }

      ClassInfoContentV2(
        classIri = classIri,
        predicates = predicatesFromJsonLDObject(filteredClassDef),
        directCardinalities = directCardinalities,
        subClassOf = subClassOf,
        ontologySchema = ontologySchema,
      )
    }
  }

  /**
   * Can read a [[PropertyInfoContentV2]] from JSON-LD, and provides constants used by that class.
   */
  object PropertyInfoContentV2Builder {
    // The predicates allowed in a property definition that is read from JSON-LD representing client input.
    private val AllowedJsonLDPropertyPredicatesInClientInput = Set(
      JsonLDKeywords.ID,
      JsonLDKeywords.TYPE,
      OntologyConstants.KnoraApiV2Simple.SubjectType,
      OntologyConstants.KnoraApiV2Simple.ObjectType,
      KnoraApiV2Complex.SubjectType,
      KnoraApiV2Complex.ObjectType,
      Rdfs.SubPropertyOf,
      Rdfs.Label,
      Rdfs.Comment,
      SalsahGui.External.GuiElementProp,
      SalsahGui.External.GuiAttribute,
    )

    /**
     * Reads a [[PropertyInfoContentV2]] from a JSON-LD object.
     *
     * @param jsonLDPropertyDef the JSON-LD object representing a property definition.
     * @param parsingMode       the parsing mode to be used.
     * @return a [[PropertyInfoContentV2]] representing the property definition.
     */
    def fromJsonLDObject(
      jsonLDPropertyDef: JsonLDObject,
      parsingMode: InputOntologyParsingModeV2,
    ): PropertyInfoContentV2 = {
      val propertyIri: SmartIri =
        jsonLDPropertyDef.requireStringWithValidation(JsonLDKeywords.ID, stringFormatter.toSmartIriWithErr)
      val ontologySchema: OntologySchema =
        propertyIri.getOntologySchema.getOrElse(throw BadRequestException(s"Invalid property IRI: $propertyIri"))

      // Parse differently depending on the parsing mode.
      val filteredPropertyDef: JsonLDObject = parsingMode match {
        case ClientInputParsingModeV2 =>
          // In client input mode, only certain predicates are allowed.
          val extraPropertyPredicates = jsonLDPropertyDef.value.keySet -- AllowedJsonLDPropertyPredicatesInClientInput

          if (extraPropertyPredicates.nonEmpty) {
            throw BadRequestException(
              s"The definition of $propertyIri contains one or more invalid predicates: ${extraPropertyPredicates.mkString(", ")}",
            )
          } else {
            jsonLDPropertyDef
          }

        case TestResponseParsingModeV2 =>
          // In test response mode, we ignore predicates that wouldn't be allowed as client input.
          JsonLDObject(jsonLDPropertyDef.value.view.filterKeys(AllowedJsonLDPropertyPredicatesInClientInput).toMap)

        case KnoraOutputParsingModeV2 =>
          // In Knora output parsing mode, we accept all predicates.
          jsonLDPropertyDef
      }

      val subPropertyOf: Set[SmartIri] = filteredPropertyDef.getArray(Rdfs.SubPropertyOf) match {
        case Some(valueArray: JsonLDArray) =>
          valueArray.value.map {
            case superPropertyIriObj: JsonLDObject => superPropertyIriObj.toIri(stringFormatter.toSmartIriWithErr)
            case other                             => throw BadRequestException(s"Expected a property IRI: $other")
          }.toSet

        case None => Set.empty[SmartIri]
      }

      PropertyInfoContentV2(
        propertyIri = propertyIri,
        predicates = predicatesFromJsonLDObject(filteredPropertyDef),
        subPropertyOf = subPropertyOf,
        ontologySchema = ontologySchema,
      )
    }
  }

  object IndividualInfoContentV2Builder {
    def fromJsonLDObject(jsonLDIndividualDef: JsonLDObject): IndividualInfoContentV2 = {
      val individualIri: SmartIri =
        jsonLDIndividualDef.requireStringWithValidation(JsonLDKeywords.ID, stringFormatter.toSmartIriWithErr)
      val ontologySchema: OntologySchema = individualIri.getOntologySchema.getOrElse(
        throw BadRequestException(s"Invalid named individual IRI: $individualIri"),
      )

      IndividualInfoContentV2(
        individualIri = individualIri,
        predicates = predicatesFromJsonLDObject(jsonLDIndividualDef),
        ontologySchema = ontologySchema,
      )
    }
  }

  private def stringToLiteral(str: String): StringLiteralV2 = {
    val value =
      Iri.toSparqlEncodedString(str).getOrElse(throw BadRequestException(s"Invalid predicate object: $str"))
    StringLiteralV2.from(value)
  }

  private def predicatesFromJsonLDObject(jsonLDObject: JsonLDObject): Map[SmartIri, PredicateInfoV2] = {
    val entityType: SmartIri =
      jsonLDObject.requireStringWithValidation(JsonLDKeywords.TYPE, stringFormatter.toSmartIriWithErr)

    val rdfType: (SmartIri, PredicateInfoV2) = SmartIris.Rdf.Type -> PredicateInfoV2(
      predicateIri = SmartIris.Rdf.Type,
      objects = Seq(SmartIriLiteralV2(entityType)),
    )

    val predicates =
      jsonLDObject.value - JsonLDKeywords.ID - JsonLDKeywords.TYPE - Rdfs.SubClassOf - Rdfs.SubPropertyOf - OntologyConstants.Owl.WithRestrictions

    predicates.map { case (predicateIriStr: IRI, predicateValue: JsonLDValue) =>
      val predicateIri = predicateIriStr.toSmartIri

      val predicateInfo: PredicateInfoV2 = predicateValue match {
        case JsonLDString(objStr) =>
          PredicateInfoV2(
            predicateIri = predicateIri,
            objects = Seq(stringToLiteral(objStr)),
          )

        case JsonLDBoolean(objBoolean) =>
          PredicateInfoV2(
            predicateIri = predicateIri,
            objects = Seq(BooleanLiteralV2(objBoolean)),
          )

        case objObj: JsonLDObject =>
          if (objObj.isIri) {
            PredicateInfoV2(
              predicateIri = predicateIri,
              objects = Seq(SmartIriLiteralV2(objObj.toIri(stringFormatter.toSmartIriWithErr))),
            )
          } else if (objObj.isStringWithLang) {
            PredicateInfoV2(
              predicateIri = predicateIri,
              objects = JsonLDArray(Seq(objObj)).toObjsWithLang(),
            )
          } else {
            throw BadRequestException(s"Unexpected object value for predicate $predicateIri: $objObj")
          }

        case objArray: JsonLDArray =>
          if (objArray.value.isEmpty) {
            throw BadRequestException(s"No values provided for predicate $predicateIri")
          }

          if (objArray.value.forall(_.isInstanceOf[JsonLDString])) {
            PredicateInfoV2(
              predicateIri = predicateIri,
              objects = objArray.value.map {
                case JsonLDString(objStr) => stringToLiteral(objStr)
                case other                => throw AssertionException(s"Invalid object for predicate $predicateIriStr: $other")
              },
            )
          } else if (
            objArray.value.forall {
              case jsonObjElem: JsonLDObject if jsonObjElem.isIri =>
                true
              case _ => false
            }
          ) {
            PredicateInfoV2(
              predicateIri = predicateIri,
              objects = objArray.value.map {
                case jsonObjElem: JsonLDObject =>
                  SmartIriLiteralV2(jsonObjElem.toIri(stringFormatter.toSmartIriWithErr))
                case other => throw AssertionException(s"Invalid object for predicate $predicateIriStr: $other")
              },
            )
          } else if (
            objArray.value.forall {
              case jsonObjElem: JsonLDObject if jsonObjElem.isStringWithLang =>
                true
              case _ => false
            }
          ) {
            PredicateInfoV2(
              predicateIri = predicateIri,
              objects = objArray.toObjsWithLang(),
            )
          } else {
            throw BadRequestException(s"Invalid object for predicate $predicateIriStr: $predicateValue")
          }

        case other => throw BadRequestException(s"Invalid object for predicate $predicateIriStr: $other")
      }

      predicateIri -> predicateInfo
    } + rdfType
  }
}
