/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import eu.timepit.refined.types.string.NonEmptyString
import org.apache.jena.query.Dataset
import org.apache.jena.rdf.model.*
import org.apache.jena.vocabulary.OWL2 as OWL
import org.apache.jena.vocabulary.RDFS
import zio.*
import zio.prelude.Validation

import java.time.Instant
import java.util.UUID
import scala.collection.immutable.Seq
import scala.jdk.CollectionConverters.*
import scala.language.implicitConversions
import scala.language.strictEquality

import dsp.constants.SalsahGui
import dsp.valueobjects.Schema.GuiObject
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex as KA
import org.knora.webapi.messages.store.triplestoremessages.BooleanLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.LanguageTaggedStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.KnoraCardinalityInfo
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DefinitionRef
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.common.jena.DatasetOps
import org.knora.webapi.slice.common.jena.DatasetOps.*
import org.knora.webapi.slice.common.jena.JenaConversions.given_Conversion_String_Property
import org.knora.webapi.slice.common.jena.ModelOps
import org.knora.webapi.slice.common.jena.ModelOps.*
import org.knora.webapi.slice.common.jena.ResourceOps.*
import org.knora.webapi.slice.common.jena.StatementOps.*
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.model.Cardinality
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.IriObject
import org.knora.webapi.slice.ontology.domain.model.Predicate
import org.knora.webapi.slice.ontology.domain.model.PredicateObject
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter

final class OntologyV2RequestParser(iris: RequestIris, converter: DefinitionIriConverter) {

  private def show(iri: DefinitionRef): String = converter.write(iri, ApiV2Complex).value

  private final case class RequestedOntology(
    ontologyIri: OntologyIri,
    label: Option[String],
    comment: Option[NonEmptyString],
    lastModificationDate: Instant,
  )

  def changeOntologyMetadataRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ChangeOntologyMetadataRequestV2] = ZIO.scoped {
    for {
      model <- ModelOps.fromJsonLd(jsonLd)
      meta  <- extractRequestedOntology(model)
    } yield ChangeOntologyMetadataRequestV2(
      meta.ontologyIri,
      meta.label,
      meta.comment,
      meta.lastModificationDate,
      apiRequestId,
    )
  }

  private def extractRequestedOntology(m: Model): ZIO[Scope, String, RequestedOntology] =
    for {
      r                    <- ZIO.fromEither(m.singleRootResource)
      ontologyIri          <- uriAsOntologyIri(r)
      label                <- ZIO.fromEither(r.objectStringOption(RDFS.label))
      comment              <- ZIO.fromEither(ontologyRdfsComment(r))
      lastModificationDate <- ZIO.fromEither(r.objectInstant(KA.LastModificationDate))
    } yield RequestedOntology(ontologyIri, label, comment, lastModificationDate)

  private def ontologyRdfsComment(r: Resource): Either[String, Option[NonEmptyString]] = r
    .objectStringOption(RDFS.comment, s => NonEmptyString.from(s).left.map(_ => "Ontology comment may not be empty"))

  private def uriAsOntologyIri(r: Resource): ZIO[Scope, String, OntologyIri] = ZIO
    .fromOption(r.uri)
    .orElseFail("No IRI found")
    .flatMap(iri => ZIO.fromEither(iris.complexOntology(iri)))

  def createOntologyRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, CreateOntologyRequestV2] =
    import ModelOps.*
    ZIO.scoped {
      ModelOps.fromJsonLd(jsonLd).flatMap { m =>
        ZIO.fromEither {
          for {
            r          <- m.singleRootResource
            name       <- r.objectString(KA.OntologyName)
            projectIri <- r.objectUri(KA.AttachedToProject, ProjectIri.from)
            _          <- r.objectBooleanOption(KA.IsShared)
                   .filterOrElse(
                     !_.contains(true),
                     "Shared ontologies are not supported: leave out knora-api:isShared or set it to false",
                   )
            label   <- r.objectString(RDFS.label)
            comment <- ontologyRdfsComment(r)
          } yield CreateOntologyRequestV2(name, projectIri, label, comment, apiRequestId)
        }
      }
    }

  def createClassRequestV2(jsonLd: String, apiRequestId: UUID): IO[String, CreateClassRequestV2] =
    ZIO.scoped {
      for {
        ds        <- DatasetOps.fromJsonLd(jsonLd)
        meta      <- extractRequestedOntology(ds.defaultModel)
        classInfo <- extractClassInfo(ds, meta)
        _         <-
          ZIO
            .fail(
              s"Ontology for class '${classInfo.classIri.shortName}' does not match ontology ${meta.ontologyIri.shortName}",
            )
            .unless(meta.ontologyIri == classInfo.classIri.ontologyIri)
      } yield CreateClassRequestV2(
        classInfo,
        meta.lastModificationDate,
        apiRequestId,
      )
    }

  private def extractClassInfo(ds: Dataset, meta: RequestedOntology): ZIO[Scope, String, ClassDefinition] =
    for {
      classModel    <- ZIO.fromOption(ds.namedModel(show(meta.ontologyIri))).orElseFail("No class definition found")
      r             <- ZIO.fromEither(classModel.singleRootResource)
      classIri      <- extractClassIri(r)
      predicates    <- extractPredicates(r)
      cardinalities <- extractCardinalities(r)
      subClasses    <- extractSubClasses(r)
    } yield ClassDefinition(classIri, predicates, cardinalities, subClasses)

  private def extractClassIri(r: Resource): ZIO[Scope, String, ClassIri] =
    ZIO.fromOption(r.uri).orElseFail("No class IRI found").flatMap(iri => ZIO.fromEither(iris.complexClass(iri)))

  private def extractPredicates(r: Resource): ZIO[Scope, String, Map[PropertyRef, Predicate]] =
    val propertyIter: Map[String, List[Statement]] = r
      .listProperties()
      .asScala
      .filterNot(_.predicateUri == null)
      .filterNot(_.predicateUri == RDFS.subPropertyOf.toString)
      .filterNot(_.predicateUri == RDFS.subClassOf.toString)
      .toList
      .groupBy(_.predicateUri)
    ZIO.foreach(propertyIter) { case (iri, stmts) => extractPredicateInfo(iri, stmts) }.map(_.toMap).logError

  private def extractPredicateInfo(
    iri: String,
    stmts: List[Statement],
  ): ZIO[Scope, String, (PropertyRef, Predicate)] =
    for {
      propertyIri <- ZIO.fromEither(iris.propertyRef(iri))
      objects     <- ZIO.foreach(stmts)(asPredicateObject(propertyIri, _))
    } yield (propertyIri, Predicate(propertyIri, objects))

  private def asPredicateObject(predicateIri: PropertyRef, stmt: Statement): ZIO[Scope, String, PredicateObject] =
    stmt.getObject match
      case res: Resource =>
        ZIO.fromEither(iris.classRef(res.getURI).flatMap(ref => Predicate.iriObject(predicateIri, ref.value)))
      case literal: Literal =>
        literal.getValue match
          case str: String =>
            Option(literal.getLanguage).filter(_.nonEmpty) match {
              case Some(lang) => ZIO.fromEither(LanguageCode.from(lang)).map(StringLiteralV2.from(str, _))
              case None       => ZIO.succeed(StringLiteralV2.from(str))
            }
          case b: java.lang.Boolean => ZIO.succeed(BooleanLiteralV2(b))
          case _                    => ZIO.fail(s"Unsupported literal type: ${literal.getValue.getClass}")

  private def extractSubClasses(r: Resource): ZIO[Scope, String, Set[ClassRef]] = {
    val subclasses: Set[String] = r.listProperties(RDFS.subClassOf).asScala.flatMap(_.objectAsUri.toOption).toSet
    ZIO.foreach(subclasses)(iri => ZIO.fromEither(iris.classRef(iri)))
  }

  private def extractCardinalities(r: Resource): ZIO[Scope, String, Map[PropertyRef, KnoraCardinalityInfo]] = {
    val cardinalities: Either[String, Map[String, KnoraCardinalityInfo]] =
      r.listProperties(RDFS.subClassOf)
        .asScala
        .flatMap(asKnoraCardinalityResource)
        .map { res =>
          for {
            prop <- res.objectUri(OWL.onProperty)
            card <- asKnoraCardinalityInfo(res)
          } yield (prop, card)
        }
        .foldLeft(Right(Map.empty))(
          (
            acc: Either[String, Map[String, KnoraCardinalityInfo]],
            elem: Either[String, (String, KnoraCardinalityInfo)],
          ) =>
            (acc, elem) match
              case (Right(accMap), Right(elemTuple)) => Right(accMap + elemTuple)
              case (Left(err), Left(err2))           => Left(err + "," + err2)
              case (Left(err), _)                    => Left(err)
              case (_, Left(err))                    => Left(err),
        )

    ZIO
      .fromEither(cardinalities)
      .flatMap(ZIO.foreach(_) { case (key, value) => ZIO.fromEither(iris.propertyRef(key)).map(_ -> value) })
  }

  private def asKnoraCardinalityResource(stmt: Statement): Option[Resource] =
    def isKnoraCardinality(res: Resource): Boolean =
      res.isAnon && res.hasProperty(OWL.onProperty) && res.objectRdfClass().contains(OWL.Restriction.toString)
    stmt.getObject match
      case res: Resource if isKnoraCardinality(res) => Some(res)
      case _                                        => None

  private def asKnoraCardinalityInfo(bNode: Resource): Either[String, KnoraCardinalityInfo] = {
    val minMaxEither: Either[String, (Int, Option[Int])] = for {
      max  <- bNode.objectIntOption(OWL.maxCardinality)
      min  <- bNode.objectIntOption(OWL.minCardinality)
      card <- bNode.objectIntOption(OWL.cardinality)
    } yield (card.orElse(min).getOrElse(0), card.orElse(max))

    for {
      minMax      <- minMaxEither
      cardinality <- Cardinality.from.tupled.apply(minMax)
      guiOrder    <- bNode.objectIntOption(SalsahGui.External.GuiOrder)
    } yield KnoraCardinalityInfo(cardinality, guiOrder)
  }

  def changeClassLabelsOrCommentsRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ChangeClassLabelsOrCommentsRequestV2] =
    ZIO.scoped {
      for {
        ds        <- DatasetOps.fromJsonLd(jsonLd)
        meta      <- extractRequestedOntology(ds.defaultModel)
        classInfo <- extractClassInfo(ds, meta)
        classIri   = classInfo.classIri
        preds      = classInfo.predicates.filter { case (iri, _) =>
                  iri == KnownIris.Rdfs.Label || iri == KnownIris.Rdfs.Comment
                }
        _ <- ZIO.fail(s"Class '${classIri.shortName}' does not have any updates").unless(preds.nonEmpty)
        _ <-
          ZIO.fail(s"Class '${classIri.shortName}' may only have a label or comment to update").unless(preds.size == 1)
        labelOrComment <- ZIO
                            .fromOption(LabelOrComment.fromString(preds.keys.head.toString))
                            .orElseFail(s"Invalid predicate: ${preds.keys.head}")
        newObjects = preds.head._2.objects.collect { case sl: StringLiteralV2 => sl }
        newValues <- ensureOnlyLanguageTaggedStringLiterals(newObjects).toZIO
      } yield ChangeClassLabelsOrCommentsRequestV2(
        classIri,
        labelOrComment,
        newValues,
        meta.lastModificationDate,
        apiRequestId,
      )
    }

  def addCardinalitiesToClassRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, AddCardinalitiesToClassRequestV2] =
    constructClassRelatedRequest(
      jsonLd,
      apiRequestId,
      AddCardinalitiesToClassRequestV2.apply,
      (_, classInfo) => ZIO.fail("No cardinalities specified").when(classInfo.directCardinalities.isEmpty).unit,
    )

  def replaceClassCardinalitiesRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ReplaceClassCardinalitiesRequestV2] =
    constructClassRelatedRequest(jsonLd, apiRequestId, ReplaceClassCardinalitiesRequestV2.apply)

  def canDeleteCardinalitiesFromClassRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, CanDeleteCardinalitiesFromClassRequestV2] =
    constructClassRelatedRequest(jsonLd, apiRequestId, CanDeleteCardinalitiesFromClassRequestV2.apply)

  def deleteCardinalitiesFromClassRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, DeleteCardinalitiesFromClassRequestV2] =
    constructClassRelatedRequest(jsonLd, apiRequestId, DeleteCardinalitiesFromClassRequestV2.apply)

  def changeGuiOrderRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ChangeGuiOrderRequestV2] =
    constructClassRelatedRequest(
      jsonLd,
      apiRequestId,
      ChangeGuiOrderRequestV2.apply,
      (_, classInfo) => ZIO.fail("No cardinalities specified").when(classInfo.directCardinalities.isEmpty).unit,
    )

  private def constructClassRelatedRequest[A](
    jsonLd: String,
    apiRequestId: UUID,
    f: (ClassDefinition, Instant, UUID) => A,
    checkConstraints: (RequestedOntology, ClassDefinition) => IO[String, Unit] = (_, _) => ZIO.unit,
  ): IO[String, A] =
    ZIO.scoped {
      for {
        ds        <- DatasetOps.fromJsonLd(jsonLd)
        meta      <- extractRequestedOntology(ds.defaultModel)
        classInfo <- extractClassInfo(ds, meta)
        _         <- checkConstraints(meta, classInfo)
      } yield f(classInfo, meta.lastModificationDate, apiRequestId)
    }

  def createPropertyRequestV2(jsonLd: String, apiRequestId: UUID): IO[String, CreatePropertyRequestV2] =
    ZIO.scoped {
      for {
        ds           <- DatasetOps.fromJsonLd(jsonLd)
        meta         <- extractRequestedOntology(ds.defaultModel)
        r            <- extractPropertyResource(ds, meta)
        propertyInfo <- extractPropertyInfo(r)
        guiObject    <- sanityCheckCreate(r, propertyInfo)
      } yield CreatePropertyRequestV2(
        withGuiAttributes(propertyInfo, guiObject),
        meta.lastModificationDate,
        apiRequestId,
      )
    }

  private def withGuiAttributes(propertyInfo: PropertyDefinition, guiObject: GuiObject): PropertyDefinition = {
    val attributes = guiObject.guiAttributes.toSeq.map(attribute => StringLiteralV2.from(attribute.value))
    val predicate  = KnownIris.SalsahGui.GuiAttribute
    propertyInfo.copy(predicates =
      propertyInfo.predicates - predicate ++
        Option.when(attributes.nonEmpty)(predicate -> Predicate(predicate, attributes)),
    )
  }

  private def extractPropertyResource(ds: Dataset, meta: RequestedOntology): ZIO[Scope, String, Resource] =
    ZIO
      .fromOption(ds.namedModel(show(meta.ontologyIri)))
      .orElseFail("No property definition found")
      .flatMap(model => ZIO.fromEither(model.singleRootResource))

  private def extractPropertyInfo(r: Resource): ZIO[Scope, String, PropertyDefinition] =
    for {
      propertyIri   <- extractPropertyIri(r)
      predicates    <- extractPredicates(r)
      subPropertyOf <- extractSubPropertyOf(r)
    } yield PropertyDefinition(propertyIri, predicates, subPropertyOf)

  private def extractPropertyIri(r: Resource): ZIO[Scope, String, PropertyIri] =
    ZIO.fromOption(r.uri).orElseFail("No property IRI found").flatMap(iri => ZIO.fromEither(iris.complexProperty(iri)))

  private def extractSubPropertyOf(r: Resource): ZIO[Scope, String, Set[PropertyRef]] = {
    val superProperties: Set[String] =
      r.listProperties(RDFS.subPropertyOf).asScala.flatMap(_.objectAsUri.toOption).toSet
    ZIO.foreach(superProperties)(iri => ZIO.fromEither(iris.propertyRef(iri)))
  }

  private def sanityCheckCreate(r: Resource, propertyInfo: PropertyDefinition): ZIO[Scope, String, GuiObject] = for {
    _ <- ZIO.fail("No predicates found").when(propertyInfo.predicates.isEmpty)

    validSubjectType =
      singleUri(r, KA.SubjectType) match
        case None    => Validation.succeed(None)
        case Some(t) => isApiV2ComplexEntityIri(t, "Invalid knora-api:subjectType").map(Some(_))
    hasObjectType =
      singleUri(r, KA.ObjectType) match
        case None    => Validation.fail("Missing knora-api:objectType")
        case Some(t) => isApiV2ComplexEntityIri(t, "Invalid knora-api:objectType")
    subPropertyOfNotEmpty =
      propertyInfo.subPropertyOf match
        case set if set.isEmpty => Validation.fail("SuperProperties cannot be empty")
        case _                  => Validation.succeed(())
    labelsAreValid =
      propertyInfo.predicates.get(KnownIris.Rdfs.Label) match
        case None       => Validation.fail("Missing rdfs:label")
        case Some(info) => ensureOnlyStringLiteralsWithLanguage(info.objects, "rdfs:label")
    commentIsValid =
      propertyInfo.predicates.get(KnownIris.Rdfs.Comment) match
        case None       => Validation.succeed(())
        case Some(info) => ensureOnlyStringLiteralsWithLanguage(info.objects, "rdfs:comment")
    guiObjectValid = ensureValidGuiObject(r, propertyInfo.predicates)

    guiObject <- Validation
                   .validate(
                     validSubjectType,
                     hasObjectType,
                     subPropertyOfNotEmpty,
                     labelsAreValid,
                     commentIsValid,
                     guiObjectValid,
                   )
                   .map(_._6)
                   .toZIO
  } yield guiObject

  private def singleUri(r: Resource, property: String): Option[String] =
    r.listProperties(property).asScala.toList match
      case List(stmt) => stmt.objectAsUri.toOption
      case _          => None

  private def isApiV2ComplexEntityIri(iri: String, failMsg: String): Validation[String, Unit] =
    iris.complexClass(iri) match
      case Right(_) => Validation.succeed(())
      case Left(_)  => Validation.fail(s"$failMsg: ${iris.classRef(iri).fold(_ => iri, _.shortName)}")

  private def ensureOnlyStringLiteralsWithLanguage(
    literals: Seq[PredicateObject],
    prop: String,
  ): Validation[String, Seq[LanguageTaggedStringLiteralV2]] =
    ensureOnlyStringLiterals(literals, prop).flatMap(ensureOnlyLanguageTaggedStringLiterals)

  private def ensureOnlyLanguageTaggedStringLiterals(
    strLit: Seq[StringLiteralV2],
  ): Validation[String, Seq[LanguageTaggedStringLiteralV2]] =
    strLit.collect { case s: PlainStringLiteralV2 => s } match
      case Nil         => Validation.succeed(strLit.collect { case s: LanguageTaggedStringLiteralV2 => s })
      case withoutLang => Validation.fail(s"String literals without language: ${withoutLang.mkString(", ")}")

  private def ensureOnlyStringLiterals(
    literals: Seq[PredicateObject],
    prop: String,
  ): Validation[String, Seq[StringLiteralV2]] = {
    val nonStringLiterals = literals.filter(pred => !pred.isInstanceOf[StringLiteralV2])
    if (nonStringLiterals.isEmpty) Validation.succeed(literals.collect { case s: StringLiteralV2 => s })
    else Validation.fail(s"$prop: Non-string literals: ${nonStringLiterals.mkString(", ")}")
  }

  private def ensureValidGuiObject(
    r: Resource,
    predicates: Map[PropertyRef, Predicate],
  ): Validation[String, GuiObject] = {
    val guiElement    = predicates.get(KnownIris.SalsahGui.GuiElementProp)
    val guiElementVal = guiElement match
      case None       => Validation.succeed(())
      case Some(info) =>
        info.objects.head match
          case _: IriObject => Validation.succeed(())
          case other        => Validation.fail(s"Unexpected object for salsah-gui:guiElement: $other")

    val guiAttributes   = predicates.get(KnownIris.SalsahGui.GuiAttribute).map(_.objects).getOrElse(Seq.empty)
    val guiAttributeVal = ensureOnlyStringLiterals(guiAttributes, "salsah-gui:guiAttribute")

    val guiAttrStr    = guiAttributes.collect { case sl: StringLiteralV2 => sl.value }.toSet
    val guiElementStr =
      guiElement.flatMap(_.objects.headOption).collect { case IriObject(iri) => iri.value }
    val validGui   = GuiObject.makeFromStrings(guiAttrStr, guiElementStr).mapError(_.getMessage)
    val noInternal = Validation
      .fromPredicateWith("Unexpected internal salsah-gui predicate")(r)(it =>
        !List(SalsahGui.GuiElementProp, SalsahGui.GuiAttribute).exists(it.hasProperty(_)),
      )
    Validation.validate(guiElementVal, guiAttributeVal, noInternal, validGui).map { case (_, _, _, gui) => gui }
  }

  def changePropertyGuiElementRequest(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ChangePropertyGuiElementRequest] = ZIO.scoped {
    for {
      ds           <- DatasetOps.fromJsonLd(jsonLd)
      meta         <- extractRequestedOntology(ds.defaultModel)
      r            <- extractPropertyResource(ds, meta)
      propertyInfo <- extractPropertyInfo(r)

      guiElement          <- ensureValidGuiObject(r, propertyInfo.predicates).toZIO
      lastModificationDate = meta.lastModificationDate
    } yield ChangePropertyGuiElementRequest(propertyInfo.propertyIri, guiElement, lastModificationDate, apiRequestId)
  }

  def changePropertyLabelsOrCommentsRequestV2(
    jsonLd: String,
    apiRequestId: UUID,
  ): IO[String, ChangePropertyLabelsOrCommentsRequestV2] = ZIO.scoped {
    for {
      ds                          <- DatasetOps.fromJsonLd(jsonLd)
      meta                        <- extractRequestedOntology(ds.defaultModel)
      propertyInfo                <- extractPropertyResource(ds, meta).flatMap(extractPropertyInfo)
      what                        <- labelOrComment(propertyInfo.predicates).toZIO
      (labelOrComment, newObjects) = what
      newValues                   <- ensureOnlyLanguageTaggedStringLiterals(newObjects).toZIO
    } yield ChangePropertyLabelsOrCommentsRequestV2(
      propertyInfo.propertyIri,
      labelOrComment,
      newValues,
      meta.lastModificationDate,
      apiRequestId,
    )
  }

  private def labelOrComment(
    predicates: Map[PropertyRef, Predicate],
  ): Validation[String, (LabelOrComment, Seq[StringLiteralV2])] =
    (predicates.get(KnownIris.Rdfs.Label), predicates.get(KnownIris.Rdfs.Comment)) match {
      case (Some(label), None) =>
        ensureOnlyStringLiteralsWithLanguage(label.objects, "rdfs:label").map((LabelOrComment.Label, _))
      case (None, Some(comment)) =>
        ensureOnlyStringLiteralsWithLanguage(comment.objects, "rdfs:comment").map((LabelOrComment.Comment, _))
      case (Some(label), Some(comment)) => Validation.fail(s"Both label and comment found: $label, $comment")
      case (None, None)                 => Validation.fail("No label or comment found")
    }
}

object OntologyV2RequestParser {
  private[ontologies] val layer = ZLayer.derive[OntologyV2RequestParser]
}
