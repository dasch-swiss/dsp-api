/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import org.junit.runner.RunWith
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.ClassInfoBuilder
import org.knora.webapi.slice.ontology.domain.OntologyBuilder
import org.knora.webapi.slice.ontology.domain.OntologyCacheDataBuilder
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.LiftMode
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.gateways.PlainTextValues
import org.knora.webapi.slice.ontology.gateways.PropertyValuesSurvey
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData

@RunWith(classOf[DspZTestJUnitRunner])
class LiftDescriptionPropertyServiceSpec extends ZIOSpecDefault {
  private val ownProject   = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001")
  private val otherProject = ProjectIri.unsafeFrom("http://rdfh.ch/projects/0002")

  private val ontology      = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything")
  private val otherOntology = OntologyIri.unsafeFrom("http://www.knora.org/ontology/0002/other")
  private val textProperty  = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasNote")
  private val description   =
    PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.KnoraBasePrefixExpansion + "hasDescription")
  private val subDescr     = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasBlurb")
  private val thing        = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val hasValue     = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.HasValue)
  private val hasComment   = PropertyIri.unsafeFrom(OntologyConstants.KnoraBase.KnoraBasePrefixExpansion + "hasComment")
  private val projectSuper = PropertyIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#hasText")
  private val schemaDescr  = ExternalIri.unsafeFrom("http://schema.org/description")
  private val otherThing   = ClassIri.unsafeFrom("http://www.knora.org/ontology/0002/other#Thing")

  private def propertyWith(
    p: PropertyIri,
    constraint: String,
    directSuper: Set[PropertyRef] = Set.empty,
  ): PropertyInfo = {
    val constraintIri = KnownIris.KnoraBase.ObjectClassConstraint
    val predicates    = Map[PropertyRef, Predicate](
      constraintIri -> Predicate(constraintIri, Seq(IriObject(ClassIri.unsafeFrom(constraint)))),
    )
    PropertyInfo(PropertyDefinition(p, predicates, directSuper))
  }

  private def resourceClass(c: ClassIri, direct: Map[PropertyRef, Cardinality]): ClassInfo = {
    val built = direct.foldLeft(ClassInfoBuilder.builder(c)) { case (b, (p, card)) =>
      b.addProperty(p, card)
    }
    built.build.copy(isResourceClass = true)
  }

  private def cache(
    classes: Seq[ClassInfo] = Seq(resourceClass(thing, Map(textProperty -> Cardinality.ZeroOrOne))),
    constraint: String = OntologyConstants.KnoraBase.TextValue,
    textSuper: Set[PropertyRef] = Set.empty,
    directSuper: Set[PropertyRef] = Set(hasValue),
    textSub: Set[PropertyRef] = Set.empty,
    extraProperties: Seq[PropertyIri] = Seq.empty,
    otherClasses: Seq[ClassInfo] = Seq.empty,
  ): OntologyCacheData = {
    val ownB = (classes.foldLeft(
      OntologyBuilder.builder(ontology).addPropertyInfo(propertyWith(textProperty, constraint, directSuper)),
    )(_.addClassInfo(_)))
    val ownB2 = extraProperties.foldLeft(ownB)((b, p) =>
      b.addPropertyInfo(propertyWith(p, OntologyConstants.KnoraBase.TextValue)),
    )
    val otherB = otherClasses
      .foldLeft(OntologyBuilder.builder(otherOntology))(_.addClassInfo(_))
      .assignToProject(otherProject)
    val data = OntologyCacheDataBuilder.builder
      .addOntology(ownB2.assignToProject(ownProject).build)
      .addOntology(otherB.build)
      .build
    data.copy(
      subPropertyOfRelations = Map(
        textProperty -> (Set[PropertyRef](textProperty) ++ textSuper),
        subDescr     -> Set[PropertyRef](subDescr, description),
        description  -> Set[PropertyRef](description),
      ),
      superPropertyOfRelations = Map(
        textProperty -> (Set[PropertyRef](textProperty) ++ textSub),
      ),
    )
  }

  private def refusals(data: OntologyCacheData, mode: LiftMode) =
    LiftDescriptionPropertyService.schemaRefusals(data, textProperty, ownProject, mode)

  private val emptySurvey =
    PropertyValuesSurvey(0, PlainTextValues(0, 0, 0), Seq.empty, Seq.empty, Seq.empty, Seq.empty)
  private val valueIri    = ValueIri.unsafeFrom("http://rdfh.ch/0001/a-thing/values/mr9i2aUUJolv64V_9hYdTw")
  private val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-thing")

  val spec: Spec[Any, Any] = suite("LiftDescriptionPropertyService")(
    suite("schemaRefusals")(
      test("a text property of the project's classes has no refusal in either mode") {
        val data = cache()
        assertTrue(refusals(data, LiftMode.Fold).isEmpty, refusals(data, LiftMode.Reparent).isEmpty)
      },
      test("fold does not count the inherited hasDescription itself as another description property") {
        val data = cache(classes =
          Seq(resourceClass(thing, Map(textProperty -> Cardinality.ZeroOrOne, description -> Cardinality.Unbounded))),
        )
        assertTrue(refusals(data, LiftMode.Fold).isEmpty)
      },
      test("refuses a property that does not take text") {
        val r = refusals(cache(constraint = OntologyConstants.KnoraBase.IntValue), LiftMode.Fold)
        assertTrue(r.size == 1, r.head.contains("does not take text values"))
      },
      test("refuses when a class of another project has a cardinality on the property") {
        val data = cache(otherClasses = Seq(resourceClass(otherThing, Map(textProperty -> Cardinality.Unbounded))))
        val r    = refusals(data, LiftMode.Reparent)
        assertTrue(r.size == 1, r.head.contains("of another project"))
      },
      test("refuses when a class of another project inherits a cardinality on the property") {
        val inheriting = resourceClass(otherThing, Map.empty)
          .copy(inheritedCardinalities = Map(textProperty -> KnoraCardinalityInfo(Cardinality.ZeroOrOne)))
        val r = refusals(cache(otherClasses = Seq(inheriting)), LiftMode.Reparent)
        assertTrue(r.size == 1, r.head.contains("of another project"))
      },
      test("fold refuses a class of the project's other ontology that has a cardinality on the property") {
        val data = cache(otherClasses = Seq(resourceClass(otherThing, Map(textProperty -> Cardinality.Unbounded))))
        val own  = data
          .ontologies(otherOntology)
          .copy(metadata = data.ontologies(otherOntology).metadata.copy(projectIri = Some(ownProject)))
        val r = LiftDescriptionPropertyService.schemaRefusals(
          data.copy(ontologies = data.ontologies.updated(otherOntology, own)),
          textProperty,
          ownProject,
          LiftMode.Fold,
        )
        assertTrue(r.size == 1, r.head.contains("0002/other:Thing"), r.head.contains("another ontology"))
      },
      test("both modes refuse a property with subproperties") {
        val data = cache(textSub = Set(subDescr))
        assertTrue(
          refusals(data, LiftMode.Fold).exists(_.contains("has subproperties")),
          refusals(data, LiftMode.Reparent).exists(_.contains("has subproperties")),
        )
      },
      test("fold refuses a class that also has another description property") {
        val data = cache(
          classes =
            Seq(resourceClass(thing, Map(textProperty -> Cardinality.ZeroOrOne, subDescr -> Cardinality.ZeroOrOne))),
          extraProperties = Seq(subDescr),
        )
        val r = refusals(data, LiftMode.Fold)
        assertTrue(
          r.size == 1,
          r.head.contains("anything:Thing") || r.head.contains("#Thing") || r.head.contains("Thing"),
          r.head.contains("hasBlurb"),
        )
      },
      test("re-parent does not refuse a class that has another description property") {
        val data = cache(
          classes =
            Seq(resourceClass(thing, Map(textProperty -> Cardinality.ZeroOrOne, subDescr -> Cardinality.ZeroOrOne))),
          extraProperties = Seq(subDescr),
        )
        assertTrue(refusals(data, LiftMode.Reparent).isEmpty)
      },
      test("re-parent refuses a property that already is a subproperty of hasDescription") {
        val r = refusals(cache(textSuper = Set(description)), LiftMode.Reparent)
        assertTrue(r.size == 1, r.head.contains("already a subproperty"))
      },
      test("both modes accept a property under hasValue that also maps to an external vocabulary") {
        val data = cache(directSuper = Set(hasValue, schemaDescr))
        assertTrue(refusals(data, LiftMode.Fold).isEmpty, refusals(data, LiftMode.Reparent).isEmpty)
      },
      test("both modes refuse a property under a project property") {
        val data = cache(directSuper = Set(projectSuper))
        val fold = refusals(data, LiftMode.Fold)
        val rep  = refusals(data, LiftMode.Reparent)
        assertTrue(
          fold.size == 1,
          fold.head.contains("hasText"),
          rep.size == 1,
          rep.head.contains("hasText"),
        )
      },
      test("both modes refuse a property under a knora-base property other than hasValue") {
        val data = cache(directSuper = Set(hasComment))
        assertTrue(
          refusals(data, LiftMode.Fold).exists(_.contains("hasComment")),
          refusals(data, LiftMode.Reparent).exists(_.contains("hasComment")),
        )
      },
      test("fold accepts a property directly under hasDescription") {
        assertTrue(
          refusals(
            cache(directSuper = Set[PropertyRef](description), textSuper = Set(description)),
            LiftMode.Fold,
          ).isEmpty,
        )
      },
      test("collects every reason, not only the first") {
        val data = cache(constraint = OntologyConstants.KnoraBase.IntValue, textSub = Set(subDescr))
        assertTrue(refusals(data, LiftMode.Fold).size == 2)
      },
    ),
    suite("surveyRefusals")(
      test("an empty survey has no refusal") {
        assertTrue(
          LiftDescriptionPropertyService.surveyRefusals(emptySurvey, LiftMode.Fold).isEmpty,
          LiftDescriptionPropertyService.surveyRefusals(emptySurvey, LiftMode.Reparent).isEmpty,
        )
      },
      test("refuses non-text and custom-mapping values in both modes") {
        val survey = emptySurvey.copy(nonTextValues = Seq(valueIri), customMappingValues = Seq(valueIri))
        assertTrue(
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Fold).size == 2,
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Reparent).size == 2,
        )
      },
      test("refuses values whose text cannot be converted in both modes") {
        val survey = emptySurvey.copy(unconvertibleValues = Seq(valueIri))
        assertTrue(
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Fold).exists(_.contains(valueIri.value)),
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Reparent).size == 1,
        )
      },
      test("only a re-parent refuses resources that already have a description") {
        val survey = emptySurvey.copy(resourcesWithDescription = Seq(resourceIri))
        assertTrue(
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Fold).isEmpty,
          LiftDescriptionPropertyService.surveyRefusals(survey, LiftMode.Reparent).exists(_.contains(resourceIri.value)),
        )
      },
    ),
    suite("describe")(
      test("a fold reports the values to move, the relaxed cardinalities and the warning") {
        val data    = cache(classes = Seq(resourceClass(thing, Map(textProperty -> Cardinality.AtLeastOne))))
        val classes = LiftDescriptionPropertyService.affectedClasses(data, textProperty)
        val survey  = emptySurvey.copy(currentValues = 7, plainTextValues = PlainTextValues(3, 2, 1))
        val report  =
          LiftDescriptionPropertyService.describe(
            LiftMode.Fold,
            textProperty,
            classes,
            survey,
            Seq.empty,
            Seq.empty,
          )
        assertTrue(
          report.valuesToMove == 7,
          report.plainTextToConvert == PlainTextValues(3, 2, 1),
          report.relaxedCardinalities.map(_.cardinality) == Seq("1-n"),
          report.warnings.size == 1,
          report.warnings.head.contains("no longer exist"),
          report.converted == 0,
          report.moved == 0,
          !report.ontologyChanged,
        )
      },
      test("a fold warns that each external mapping is lost") {
        val data    = cache(directSuper = Set(hasValue, schemaDescr))
        val classes = LiftDescriptionPropertyService.affectedClasses(data, textProperty)
        val report  = LiftDescriptionPropertyService.describe(
          LiftMode.Fold,
          textProperty,
          classes,
          emptySurvey,
          Seq.empty,
          LiftDescriptionPropertyService.externalSuperProperties(data, textProperty),
        )
        assertTrue(report.warnings.size == 2, report.warnings(1).contains("http://schema.org/description"))
      },
      test("a re-parent moves nothing and relaxes nothing") {
        val data    = cache()
        val classes = LiftDescriptionPropertyService.affectedClasses(data, textProperty)
        val survey  = emptySurvey.copy(currentValues = 7)
        val report  =
          LiftDescriptionPropertyService.describe(
            LiftMode.Reparent,
            textProperty,
            classes,
            survey,
            Seq("no"),
            Seq(schemaDescr),
          )
        assertTrue(
          report.valuesToMove == 0,
          report.relaxedCardinalities.isEmpty,
          report.warnings.isEmpty,
          report.refusals == Seq("no"),
        )
      },
    ),
  )
}
