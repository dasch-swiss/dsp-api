/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology

import org.apache.jena.datatypes.xsd.XSDDatatype
import org.apache.jena.graph.Node
import org.apache.jena.graph.NodeFactory
import org.apache.jena.graph.Triple
import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.Literal
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.Property
import org.apache.jena.rdf.model.RDFNode
import org.apache.jena.rdf.model.Resource
import org.apache.jena.rdf.model.Statement
import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFDataMgr
import org.apache.jena.riot.RDFParser
import org.apache.jena.riot.system.StreamRDF
import org.apache.jena.riot.system.StreamRDFBase
import org.apache.jena.riot.system.StreamRDFLib
import org.apache.jena.sparql.core.Quad
import zio.Clock
import zio.Scope
import zio.Task
import zio.ZIO
import zio.ZLayer

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Path
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

import dsp.errors.DataConversionException
import dsp.errors.NotFoundException
import dsp.valueobjects.UuidUtil
import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Sipi
import org.knora.webapi.messages.Geolocation
import org.knora.webapi.messages.OntologyConstants.KnoraApiV2Complex
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.messages.ValuesValidator
import org.knora.webapi.messages.admin.responder.permissionsmessages.PermissionType
import org.knora.webapi.messages.util.CalendarDateRangeV2
import org.knora.webapi.messages.util.CalendarNameV2
import org.knora.webapi.messages.util.DateEraV2
import org.knora.webapi.messages.util.PermissionUtilADM
import org.knora.webapi.messages.util.standoff.StandoffStringUtil
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.StillImageExternalFileValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueType
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.admin.domain.service.KnoraUserRepo
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.api.admin.model.MaintenanceRequests.AssetId
import org.knora.webapi.slice.common.FileValueMimeTypes
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.jena.RdfDataMgr
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.ReadIri
import org.knora.webapi.slice.standoff.service.StandoffMappingService
import org.knora.webapi.store.iiif.api.FileMetadataSipiResponse
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.util.StorageTemp

final case class TransformerError(message: String)

/**
 * Supplies the metadata that cannot be derived from the input JSON-LD or from `Clock`.
 *
 * @param attachedToUser    the user every imported resource and value is attached to, and whose default object-access
 *                          permissions are resolved when an entity carries no payload permission.
 * @param attachedToProject the project every imported resource belongs to; overrides any value in the input.
 *                          Also determines the data named graph every output quad is assigned to — derived from
 *                          the project, never from payload content (`@graph` declarations in the input are ignored).
 */
final case class ConversionContext(
  attachedToUser: User,
  attachedToProject: KnoraProject,
)

final class OntologyTransformer(
  converter: DefinitionIriConverter,
  standoffMappingService: StandoffMappingService,
  idSource: IdSource,
  sipiService: SipiService,
  doapResolver: DoapResolver,
) { self =>

  /**
   * Converts a JSON-LD payload in the public Knora-API v2 representation into the internal `knora-base` graph
   * representation, written out as NQuads. The returned file is a scoped temp file: it is deleted when the caller's
   * `Scope` closes.
   */
  def toKnoraBase(rdf: Path, ctx: ConversionContext): ZIO[Scope, TransformerError, Path] =
    toInternalSchema(rdf).flatMap(restructure(_, ctx))

  /**
   * Stage 1 — streams the JSON-LD through Jena and renames every IRI from the external to the internal schema. A pure
   * IRI rename with no structural changes. Package-private so the stage-1 contract suites can target it directly.
   */
  private[ontology] def toInternalSchema(rdf: Path): ZIO[Scope, TransformerError, Path] =
    (for {
      nq <- StorageTemp.fileScoped("onto-transformer-", ".nq")
      _  <- ZIO.attemptBlocking {
             val in = new BufferedInputStream(new FileInputStream(rdf.toFile))
             try {
               val os = new BufferedOutputStream(new FileOutputStream(nq.toFile))
               try {
                 val writer = StreamRDFLib.writer(os)
                 val sink   = rewritingSink(writer)
                 sink.start()
                 try RDFParser.source(in).lang(Lang.JSONLD).parse(sink)
                 finally sink.finish()
               } finally os.close()
             } finally in.close()
           }
    } yield nq)
      .mapError(e => TransformerError(s"Failed to transform RDF: ${e.getMessage}"))

  /**
   * Stage 2 — structural transformations on the stage-1 NQuads to produce valid `knora-base`. Loads the bounded
   * intermediate file into a Jena [[Model]] so cross-triple context is available. The output is written as NQuads
   * with every quad assigned to the project's data named graph, ready to stream into the triplestore.
   */
  private def restructure(nq: Path, ctx: ConversionContext): ZIO[Scope, TransformerError, Path] =
    (for {
      now   <- Clock.instant
      model <- RdfDataMgr.loadModel(nq, Lang.NTRIPLES)
      _     <- addResourceMetadata(model, ctx, now)
      _     <- addValueMetadata(model, ctx, now)
      // addTextValueType must precede convertRichtextValues: the latter drops textValueAsXml, the FormattedText vs
      // UnformattedText signal. Do not reorder these two.
      _ <- ZIO.attempt(addTextValueType(model))
      _ <- ZIO.attempt(convertDateValues(model))
      _ <- ZIO.attempt(canonicalizeScalarLiterals(model))
      _ <- ZIO.attempt(convertLinkValues(model))
      _ <- ZIO.attempt(convertGeomValues(model))
      _ <- ZIO.attempt(convertGeolocationValues(model))
      _ <- convertRichtextValues(model, now)
      // convertFileValues must precede addValueHasString: it emits internalFilename, from which the string
      // pass derives valueHasString. It is a real effect (it fetches file metadata from dsp-ingest).
      _    <- convertFileValues(model, ctx)
      _    <- ZIO.attempt(addValueHasString(model))
      kb   <- StorageTemp.fileScoped("onto-transformer-kb-", ".nq")
      graph = ProjectService.projectDataNamedGraphV2(ctx.attachedToProject)
      _    <- writeNQuads(model, graph.value, kb)
    } yield kb)
      .mapError(e => TransformerError(s"Failed to restructure RDF: ${e.getMessage}"))

  /** Writes the model as NQuads with every quad assigned to the given named graph. */
  private def writeNQuads(model: Model, graph: String, target: Path): zio.Task[Unit] =
    ZIO.attemptBlocking {
      val dataset = DatasetFactory.create()
      try {
        dataset.addNamedModel(graph, model)
        val os = new BufferedOutputStream(new FileOutputStream(target.toFile))
        try RDFDataMgr.write(os, dataset, Lang.NQUADS)
        finally os.close()
      } finally dataset.close()
    }

  /**
   * Synthesise the cardinality-1 `knora-base` metadata on every resource. Resources are identified by IRI
   * shape ([[ResourceIri.from]] succeeds); value nodes carry an extra `/values/` segment and are skipped here.
   *
   * `isMainResource` is intentionally not emitted: `knora-base.ttl` documents it as a SPARQL-CONSTRUCT artifact that is
   * never persisted. `lastModificationDate` is omitted on first import.
   */
  private def addResourceMetadata(model: Model, ctx: ConversionContext, now: Instant): Task[Unit] = {
    val attachedToUser    = model.createProperty(KnoraBase.AttachedToUser)
    val attachedToProject = model.createProperty(KnoraBase.AttachedToProject)
    val hasPermissions    = model.createProperty(KnoraBase.HasPermissions)
    val creationDate      = model.createProperty(KnoraBase.CreationDate)
    val isDeleted         = model.createProperty(KnoraBase.IsDeleted)

    val userResource    = model.createResource(ctx.attachedToUser.userIri.value)
    val projectResource = model.createResource(ctx.attachedToProject.id.value)
    val creationDateLit = model.createTypedLiteral(now.toString, XSDDatatype.XSDdateTime)
    val falseLit        = model.createTypedLiteral("false", XSDDatatype.XSDboolean)

    val resources = model
      .listSubjects()
      .asScala
      .filter(s => s.isURIResource && ResourceIri.from(s.getURI).isRight)
      .toList

    for {
      // Pair each resource with its class and payload permission before the strip. Resolve each distinct class
      // DOAP and each distinct payload literal once, not per resource, to avoid an N+1 in the production import
      // path (both fan out to repo lookups per call).
      withData     <- ZIO.attempt(resources.map(r => (r, requireType(model, r), literalOf(r, hasPermissions))))
      classDoaps   <- resolveResourceDoaps(ctx, withData.map(_._2).distinct)
      payloadPerms <- resolveValidatedPermissions(withData.flatMap(_._3).distinct)
      _            <- ZIO.foreachDiscard(withData) { case (r, resourceClass, payloadPermission) =>
             ZIO.attempt {
               // A payload hasPermissions is honored (reformatted to match the create path), otherwise
               // the resolved class DOAP applies.
               val permission = payloadPermission.fold(classDoaps(resourceClass))(payloadPerms)
               // A payload creationDate is honored but re-emitted as xsd:dateTime: the create path stores
               // it via an Instant, so the datatype the payload declared (for example xsd:dateTimeStamp)
               // does not survive. An unparseable or offset-less value fails the import loudly, so
               // provenance is never silently rewritten to the import-time clock.
               val payloadCreationDate = Option(r.getProperty(creationDate)).map(_.getObject)
               // Strip any payload-supplied system metadata before synthesizing, so a payload value does
               // not coexist with the synthesized one (the data graph enforces maxCount 1).
               r.removeAll(attachedToUser)
                 .removeAll(attachedToProject)
                 .removeAll(hasPermissions)
                 .removeAll(creationDate)
                 .removeAll(isDeleted)
               r.addProperty(attachedToUser, userResource)
               r.addProperty(attachedToProject, projectResource)
               r.addProperty(hasPermissions, permission)
               val creationDateValue = payloadCreationDate match {
                 case Some(node) if node.isLiteral =>
                   val lexical = node.asLiteral.getLexicalForm
                   val instant =
                     try OffsetDateTime.parse(lexical).toInstant()
                     catch {
                       case e: DateTimeParseException =>
                         throw new IllegalArgumentException(
                           s"Resource $r has a knora-base:creationDate '$lexical' that is not an offset date-time",
                           e,
                         )
                     }
                   model.createTypedLiteral(instant.toString, XSDDatatype.XSDdateTime)
                 case Some(node) =>
                   throw new IllegalArgumentException(s"Resource $r has a non-literal knora-base:creationDate: $node")
                 case None => creationDateLit
               }
               r.addProperty(creationDate, creationDateValue)
               r.addProperty(isDeleted, falseLit)
             }
           }
    } yield ()
  }

  /**
   * Synthesise the cardinality-1 `knora-base` metadata on every value. Values are identified by IRI shape
   * ([[ValueIri.from]] succeeds) and keep their input IRI; `valueHasUUID` is the IRI's own UUID segment. Any incoming
   * system metadata is dropped first so synthesized values win. `valueHasString` is deferred.
   *
   * `valueHasOrder` is intentionally not synthesized here: every imported value carries its order from the
   * payload. The pipeline synthesizes an order only for values it creates itself (e.g. standoff-link LinkValues),
   * never for values that come from outside.
   */
  private def addValueMetadata(model: Model, ctx: ConversionContext, now: Instant): Task[Unit] = {
    val attachedToUser    = model.createProperty(KnoraBase.AttachedToUser)
    val hasPermissions    = model.createProperty(KnoraBase.HasPermissions)
    val isDeleted         = model.createProperty(KnoraBase.IsDeleted)
    val valueCreationDate = model.createProperty(KnoraBase.ValueCreationDate)
    val valueHasUUID      = model.createProperty(KnoraBase.ValueHasUUID)

    val userResource    = model.createResource(ctx.attachedToUser.userIri.value)
    val creationDateLit = model.createTypedLiteral(now.toString, XSDDatatype.XSDdateTime)
    val falseLit        = model.createTypedLiteral("false", XSDDatatype.XSDboolean)

    val values = model.listSubjects().asScala.flatMap(s => asValueIri(s).map((s, _))).toList

    for {
      // Pair each value with its (owning class, property) DOAP key and payload permission, then resolve each
      // distinct key and each distinct payload literal once (N+1 guard).
      withData <- ZIO.attempt(
                    values.map { case (v, iri) => (v, iri, valueDoapKey(model, v), literalOf(v, hasPermissions)) },
                  )
      valueDoaps   <- resolveValueDoaps(ctx, withData.map(_._3).distinct)
      payloadPerms <- resolveValidatedPermissions(withData.flatMap(_._4).distinct)
      _            <- ZIO.foreachDiscard(withData) { case (v, iri, key, payloadPermission) =>
             ZIO.attempt {
               // A payload hasPermissions is honored (reformatted to match the create path); otherwise
               // the resolved property DOAP applies. The standoff-link LinkValue branch never reaches
               // here: those values are emitted later, with their own fixed SystemUser-owned permissions.
               val permission = payloadPermission.fold(valueDoaps(key))(payloadPerms)
               v.removeAll(attachedToUser)
                 .removeAll(hasPermissions)
                 .removeAll(valueCreationDate)
                 .removeAll(valueHasUUID)
                 .removeAll(isDeleted)
               v.addProperty(attachedToUser, userResource)
               v.addProperty(hasPermissions, permission)
               v.addProperty(valueCreationDate, creationDateLit)
               v.addProperty(valueHasUUID, iri.valueId.value)
               v.addProperty(isDeleted, falseLit)
             }
           }
    } yield ()
  }

  /**
   * Reformats each distinct payload permission literal once through the resolver, so a kept payload string matches
   * the create path byte-for-byte without an N+1 in the production import path (`validate` fans out to a repo lookup
   * per group). `literals` are already de-duplicated.
   */
  private def resolveValidatedPermissions(literals: List[String]): Task[Map[String, String]] =
    ZIO.foreach(literals)(literal => doapResolver.validate(literal).map(literal -> _)).map(_.toMap)

  /** The lexical form of the single literal object of `p` on `r`, if present. */
  private def literalOf(r: Resource, p: Property): Option[String] =
    Option(r.getProperty(p)).map(_.getObject).filter(_.isLiteral).map(_.asLiteral.getLexicalForm)

  /** The internal `rdf:type` IRI of a resource, or a descriptive throw — every imported resource carries one. */
  private def requireType(model: Model, r: Resource): String =
    typeIriOf(model, r).getOrElse(throw new IllegalArgumentException(s"Resource $r has no rdf:type"))

  /** The `(owning resource class IRI, property IRI)` DOAP key of a value, from its single incoming edge. */
  private def valueDoapKey(model: Model, v: Resource): (String, String) = {
    val edge  = singleIncomingEdge(model, v, "Value")
    val owner = edge.getSubject
    (requireType(model, owner), edge.getPredicate.getURI)
  }

  /** Resolves the resource DOAP for each distinct class once. */
  private def resolveResourceDoaps(ctx: ConversionContext, classes: List[String]): Task[Map[String, String]] =
    ZIO
      .foreach(classes)(c => doapResolver.resourceDoap(ctx.attachedToProject, ctx.attachedToUser, c).map(c -> _))
      .map(_.toMap)

  /** Resolves the value DOAP for each distinct `(class, property)` key once. */
  private def resolveValueDoaps(
    ctx: ConversionContext,
    keys: List[(String, String)],
  ): Task[Map[(String, String), String]] =
    ZIO
      .foreach(keys) { case key @ (resourceClass, property) =>
        doapResolver.valueDoap(ctx.attachedToProject, ctx.attachedToUser, resourceClass, property).map(key -> _)
      }
      .map(_.toMap)

  /**
   * Sets `knora-base:hasTextValueType` on every `TextValue`: `FormattedText` when it carries the rich-text
   * `textValueAsXml`, otherwise `UnformattedText`. This is value-type metadata orthogonal to the standoff
   * conversion, so it is its own step; it must run before [[convertRichtextValues]] drops `textValueAsXml`.
   * Mirrors the create path, which persists `hasTextValueType` on every text value.
   */
  private def addTextValueType(model: Model): Unit = {
    val rdfType          = model.createProperty(Rdf.Type)
    val textValueType    = KnoraBase.TextValue
    val textValueAsXml   = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueAsXml")
    val hasTextValueType = model.createProperty(KnoraBase.HasTextValueType)

    val textValues = model
      .listSubjects()
      .asScala
      .filter { s =>
        isValue(s) &&
        Option(s.getProperty(rdfType))
          .map(_.getObject)
          .exists(n => n.isURIResource && n.asResource.getURI == textValueType)
      }
      .toList

    // hasTextValueType via the shared TextValueType.hasTextValueTypeIri; this path emits only Unformatted/FormattedText,
    // never CustomFormattedText. See docs/development/text-value-type-parity.md.
    textValues.foreach { v =>
      val valueType = if (v.hasProperty(textValueAsXml)) TextValueType.FormattedText else TextValueType.UnformattedText
      v.addProperty(hasTextValueType, model.createResource(TextValueType.hasTextValueTypeIri(valueType)))
    }
  }

  /**
   * Collapse the v2 `dateValueHas{Calendar,Start*,End*}` properties of every `DateValue` into the
   * `knora-base` JDN form: `valueHasCalendar`, `valueHasStart/EndJDN`, `valueHasStart/EndPrecision`, plus a
   * `valueHasString` rendering of the date range. Eras are not stored in `knora-base`; they only feed the JDN math.
   * JDN computation and the date-range string are delegated to [[CalendarDateRangeV2]].
   */
  private def convertDateValues(model: Model): Unit = {
    val rdfType   = model.createProperty(Rdf.Type)
    val dateValue = KnoraBase.DateValue

    // The v2 date properties, renamed into the knora-base namespace by stage 1.
    val srcCalendar   = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasCalendar")
    val srcStartYear  = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasStartYear")
    val srcStartMonth = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasStartMonth")
    val srcStartDay   = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasStartDay")
    val srcStartEra   = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasStartEra")
    val srcEndYear    = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasEndYear")
    val srcEndMonth   = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasEndMonth")
    val srcEndDay     = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasEndDay")
    val srcEndEra     = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "dateValueHasEndEra")
    val srcProps      =
      List(
        srcCalendar,
        srcStartYear,
        srcStartMonth,
        srcStartDay,
        srcStartEra,
        srcEndYear,
        srcEndMonth,
        srcEndDay,
        srcEndEra,
      )

    val valueHasCalendar       = model.createProperty(KnoraBase.ValueHasCalendar)
    val valueHasStartJDN       = model.createProperty(KnoraBase.ValueHasStartJDN)
    val valueHasEndJDN         = model.createProperty(KnoraBase.ValueHasEndJDN)
    val valueHasStartPrecision = model.createProperty(KnoraBase.ValueHasStartPrecision)
    val valueHasEndPrecision   = model.createProperty(KnoraBase.ValueHasEndPrecision)
    val valueHasString         = model.createProperty(KnoraBase.ValueHasString)

    def stringOf(v: Resource, p: Property): Option[String] =
      Option(v.getProperty(p)).map(_.getObject).collect { case n if n.isLiteral => n.asLiteral.getLexicalForm }
    def intOf(v: Resource, p: Property): Option[Int] =
      Option(v.getProperty(p)).map(_.getObject).collect { case n if n.isLiteral => n.asLiteral.getInt }
    def eraOf(v: Resource, p: Property): Option[DateEraV2] =
      stringOf(v, p).flatMap(DateEraV2.fromString(_).toOption)

    val dateValues = model.listSubjects().asScala.filter { s =>
      asValueIri(s).isDefined &&
      Option(s.getProperty(rdfType)).map(_.getObject).exists(n => n.isURIResource && n.asResource.getURI == dateValue)
    }

    def required[A](opt: Option[A], what: String, v: Resource): A =
      opt.getOrElse(throw new IllegalArgumentException(s"DateValue $v has no $what"))

    dateValues.foreach { v =>
      val calendarStr  = required(stringOf(v, srcCalendar), "calendar", v)
      val calendarName =
        CalendarNameV2.fromString(calendarStr).fold(msg => throw new IllegalArgumentException(msg), identity)

      val range = CalendarDateRangeV2
        .fromComponents(
          calendarName,
          required(intOf(v, srcStartYear), "start year", v),
          intOf(v, srcStartMonth),
          intOf(v, srcStartDay),
          eraOf(v, srcStartEra),
          required(intOf(v, srcEndYear), "end year", v),
          intOf(v, srcEndMonth),
          intOf(v, srcEndDay),
          eraOf(v, srcEndEra),
        )
        .fold(msg => throw new IllegalArgumentException(msg), identity)
      val (startJDN, endJDN) = range.toJulianDayRange

      srcProps.foreach(v.removeAll)
      v.addProperty(valueHasCalendar, calendarStr)
      v.addProperty(valueHasStartJDN, model.createTypedLiteral(startJDN.toString, XSDDatatype.XSDinteger))
      v.addProperty(valueHasEndJDN, model.createTypedLiteral(endJDN.toString, XSDDatatype.XSDinteger))
      v.addProperty(valueHasStartPrecision, range.startCalendarDate.precision.toString)
      v.addProperty(valueHasEndPrecision, range.endCalendarDate.precision.toString)
      v.addProperty(valueHasString, range.toString)
    }
  }

  /**
   * Re-type the scalar value literals that arrive from the payload with a non-canonical datatype so they satisfy their
   * `knora-base:objectDatatypeConstraint`, mirroring the v2 create path's `InsertValueQueryBuilder.typeSpecificTriples`
   * (which re-emits every scalar from a typed model). `valueHasInteger` becomes `xsd:integer`, `valueHasTimeStamp` a UTC
   * `xsd:dateTime`, `valueHasDecimal` and both interval bounds (`valueHasIntervalStart` / `valueHasIntervalEnd`)
   * `xsd:decimal`, and `valueHasUri` `xsd:anyURI` — each with a canonical lexical form. Jena's `createTypedLiteral`
   * stores the lexical string verbatim, so both the datatype IRI and the lexical form are set explicitly. A malformed
   * numeric or timestamp literal fails the import, matching [[convertDateValues]]. Runs before [[addValueHasString]] so
   * the derived `valueHasString` reflects the canonical form.
   *
   * Applies to the values this pass writes. Non-canonical literals from prior imports stay as they are; remediating
   * them is a separate data-migration follow-up.
   */
  private def canonicalizeScalarLiterals(model: Model): Unit = {
    retypeLiterals(model, KnoraBase.ValueHasInteger)(lexical =>
      model.createTypedLiteral(BigInt(lexical.trim).toString, XSDDatatype.XSDinteger),
    )
    retypeLiterals(model, KnoraBase.ValueHasTimeStamp)(lexical =>
      model.createTypedLiteral(Instant.parse(lexical.trim).toString, XSDDatatype.XSDdateTime),
    )
    retypeLiterals(model, KnoraBase.ValueHasDecimal)(lexical =>
      model.createTypedLiteral(ValuesValidator.canonicalDecimal(BigDecimal(lexical.trim)), XSDDatatype.XSDdecimal),
    )
    retypeLiterals(model, KnoraBase.ValueHasIntervalStart)(lexical =>
      model.createTypedLiteral(ValuesValidator.canonicalDecimal(BigDecimal(lexical.trim)), XSDDatatype.XSDdecimal),
    )
    retypeLiterals(model, KnoraBase.ValueHasIntervalEnd)(lexical =>
      model.createTypedLiteral(ValuesValidator.canonicalDecimal(BigDecimal(lexical.trim)), XSDDatatype.XSDdecimal),
    )
    retypeLiterals(model, KnoraBase.ValueHasUri)(lexical => model.createTypedLiteral(lexical, XSDDatatype.XSDanyURI))
  }

  /** Replaces every literal object of `property` with the literal that `retype` derives from its lexical form. */
  private def retypeLiterals(model: Model, property: String)(retype: String => Literal): Unit = {
    val prop    = model.createProperty(property)
    val updates = model
      .listStatements(null, prop, null)
      .asScala
      .collect {
        case st if st.getObject.isLiteral =>
          val lexical = st.getObject.asLiteral.getLexicalForm
          val literal =
            try retype(lexical)
            catch {
              case e: (NumberFormatException | DateTimeParseException) =>
                throw new IllegalArgumentException(
                  s"Value ${st.getSubject} has a <$property> literal that cannot be canonicalized: '$lexical'",
                  e,
                )
            }
          (st, literal)
      }
      .toList
    updates.foreach { case (st, literal) =>
      val subject = st.getSubject
      model.remove(st)
      subject.addProperty(prop, literal)
    }
  }

  /**
   * Reify every `LinkValue` as an `rdf:Statement` and add the direct-link triple, mirroring
   * `ResourcesRepoLive.linkValueTriples`. The link property is found from the unique `<resource> <linkProp>
   * <value>` edge; the direct property is the link property without its `Value` suffix. The `linkValueHasTargetIri`
   * is replaced by `rdf:subject`/`rdf:predicate`/`rdf:object` plus `valueHasRefCount` (always 1 for an explicit user
   * link) and a `valueHasString` of the target IRI. Standoff (salsah-link) links are separate system LinkValues on the
   * `hasStandoffLinkTo` rail, emitted by [[convertRichtextValues]]; they never merge into these.
   */
  private def convertLinkValues(model: Model): Unit = {
    val rdfType            = model.createProperty(Rdf.Type)
    val linkValueType      = KnoraBase.LinkValue
    val linkValueHasTarget = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "linkValueHasTargetIri")
    val rdfSubject         = model.createProperty(Rdf.Subject)
    val rdfPredicate       = model.createProperty(Rdf.Predicate)
    val rdfObject          = model.createProperty(Rdf.Object)
    val valueHasRefCount   = model.createProperty(KnoraBase.ValueHasRefCount)
    val valueHasString     = model.createProperty(KnoraBase.ValueHasString)

    val linkValues = model.listSubjects().asScala.filter { s =>
      isValue(s) &&
      Option(s.getProperty(rdfType))
        .map(_.getObject)
        .exists(n => n.isURIResource && n.asResource.getURI == linkValueType)
    }

    linkValues.foreach { v =>
      val parent   = singleIncomingEdge(model, v, "LinkValue")
      val resource = parent.getSubject
      val linkProp = parent.getPredicate.getURI
      val target   = Option(v.getProperty(linkValueHasTarget))
        .map(_.getObject)
        .collect { case n if n.isURIResource => n.asResource }
        .getOrElse(throw new IllegalArgumentException(s"LinkValue $v has no linkValueHasTargetIri"))

      val directProp = model.createProperty(linkProp.stripSuffix("Value"))

      resource.addProperty(directProp, target)
      v.removeAll(linkValueHasTarget)
      v.addProperty(rdfSubject, resource)
      v.addProperty(rdfPredicate, model.createResource(directProp.getURI))
      v.addProperty(rdfObject, target)
      v.addProperty(valueHasRefCount, model.createTypedLiteral("1", XSDDatatype.XSDinteger))
      v.addProperty(valueHasString, target.getURI)
    }
  }

  /**
   * Convert every rich-text `TextValue` (one carrying `textValueAsXml`) to `knora-base` standoff, reusing
   * `StandoffTagUtilV2.convertXMLtoStandoffTagV2` and the standard mapping exactly as the resource-create path does.
   * Emits the standoff-tag nodes, `valueHasStandoff`, `valueHasMaxStandoffStartIndex` and `valueHasMapping`, sets
   * `valueHasString` to the plain-text projection and drops `textValueAsXml`. The naive-renamed
   * `knora-base#textValueHasMapping` has no knora-base equivalent and is removed from every text value.
   *
   * This runs as a real effect (it loads the mapping and mints tag UUIDs), so rejections use `ZIO.fail` and every
   * synchronous throw is wrapped in `ZIO.attempt`, keeping them in the typed error channel that `restructure`'s
   * `.mapError` turns into a `TransformerError`.
   */
  private def convertRichtextValues(model: Model, now: Instant): Task[Unit] = {
    val rdfType        = model.createProperty(Rdf.Type)
    val textValueType  = KnoraBase.TextValue
    val textValueAsXml = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueAsXml")

    // Materialise before mutating: this pass mints new tag and LinkValue nodes into the same model while iterating.
    // Sort by value IRI so tag UUIDs are minted in a reproducible order across a resource's rich-text values (Jena
    // subject iteration order is unspecified), matching the sorted minting in emitStandoffLinkValues.
    val richtextValues = model
      .listSubjects()
      .asScala
      .filter(s =>
        isValue(s) &&
          Option(s.getProperty(rdfType))
            .map(_.getObject)
            .exists(n => n.isURIResource && n.asResource.getURI == textValueType) &&
          s.hasProperty(textValueAsXml),
      )
      .toList
      .sortBy(_.getURI)

    for {
      // Reject any custom mapping before loading the standard one, so the rejection path stays hermetic (never calls
      // getMappingV2). The mapping IRI is invariant, so resolve it once for the whole pass rather than per value.
      _        <- ZIO.foreachDiscard(richtextValues)(rejectCustomMapping(model, _))
      perValue <- if (richtextValues.isEmpty) ZIO.succeed(List.empty[(Resource, Set[String])])
                  else
                    standoffMappingService
                      .getMappingV2(StandoffMappingIri.StandardMapping)
                      .flatMap(mapping => ZIO.foreach(richtextValues)(convertRichtextValue(model, mapping, _)))
      _ <- ZIO.attempt(dropTextValueHasMapping(model))
      _ <- emitStandoffLinkValues(model, perValue, now)
    } yield ()
  }

  /** Converts one rich-text value and returns its owning resource and the salsah-link targets it references. */
  private def convertRichtextValue(
    model: Model,
    mapping: GetMappingResponseV2,
    v: Resource,
  ): Task[(Resource, Set[String])] =
    for {
      xml <- ZIO.attempt(requireTextValueAsXml(model, v))
      tws <-
        ZIO.attempt(
          StandoffTagUtilV2
            .convertXMLtoStandoffTagV2(xml, mapping, acceptStandoffLinksToClientIDs = false),
        )
      tags        <- ZIO.foreach(tws.standoffTagV2)(tag => idSource.makeStandoffTagUuid.map(uuid => tag.copy(uuid = uuid)))
      owner       <- ZIO.attempt(owningResource(model, v))
      valueHasXml <- ZIO.attempt(
                       Option.when(tags.nonEmpty)(
                         StandoffTagUtilV2.convertStandoffTagV2ToXML(tws.text, tags, mapping.mapping),
                       ),
                     )
      _ <- ZIO.attempt(emitStandoff(model, v, tws.text, tags, valueHasXml))
    } yield (owner, StandoffStringUtil.getResourceIrisFromStandoffLinkTags(tags).toSet)

  private def requireTextValueAsXml(model: Model, v: Resource): String = {
    val textValueAsXml = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueAsXml")
    Option(v.getProperty(textValueAsXml))
      .map(_.getObject)
      .collect { case n if n.isLiteral => n.asLiteral.getLexicalForm }
      .getOrElse(throw new IllegalArgumentException(s"TextValue $v has no textValueAsXml"))
  }

  /** Rejects a `TextValue` referencing a non-standard mapping (REQ-6.2), before the mapping is loaded. */
  private def rejectCustomMapping(model: Model, v: Resource): Task[Unit] = {
    val textValueHasMapping = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueHasMapping")
    Option(v.getProperty(textValueHasMapping))
      .map(_.getObject)
      .collect { case n if n.isURIResource => n.asResource.getURI } match {
      case Some(iri) if iri != KnoraBase.StandardMapping =>
        ZIO.fail(
          new IllegalArgumentException(
            s"TextValue $v references unsupported custom mapping <$iri>; only the standard mapping is supported",
          ),
        )
      case _ => ZIO.unit
    }
  }

  /** Removes the naive-renamed `knora-base#textValueHasMapping` (which has no knora-base equivalent) everywhere. */
  private def dropTextValueHasMapping(model: Model): Unit = {
    val textValueHasMapping = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueHasMapping")
    val _                   = model.removeAll(null, textValueHasMapping, null)
  }

  private def emitStandoff(
    model: Model,
    v: Resource,
    plainText: String,
    tags: Seq[StandoffTagV2],
    valueHasXml: Option[String],
  ): Unit = {
    val textValueAsXml                = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "textValueAsXml")
    val valueHasString                = model.createProperty(KnoraBase.ValueHasString)
    val valueHasMapping               = model.createProperty(KnoraBase.ValueHasMapping)
    val valueHasStandoff              = model.createProperty(KnoraBase.ValueHasStandoff)
    val valueHasMaxStandoffStartIndex = model.createProperty(KnoraBase.ValueHasMaxStandoffStartIndex)

    val valueIri        = v.getURI
    val startIndexToIri =
      tags.map(t => t.startIndex -> StandoffStringUtil.makeRandomStandoffTagIri(valueIri, t.startIndex)).toMap
    // Resolve a standoff internal reference (a `StandoffTagInternalReferenceAttributeV2`, carrying the target's XML
    // id) to the target standoff tag's node IRI, mirroring the create path's `prepareForSparqlInsert`. Both paths
    // build the node IRI via makeRandomStandoffTagIri(valueIri, startIndex), so the resolved IRIs coincide.
    // Anchor references from prior imports keep their relative IRIs; remediating them is a separate DEV-7149 follow-up.
    val xmlIdToIri = tags.flatMap(t => t.originalXMLID.map(_ -> startIndexToIri(t.startIndex))).toMap

    v.removeAll(textValueAsXml)
    v.removeAll(valueHasString)
    v.addProperty(valueHasString, plainText)
    valueHasXml.foreach(xml => v.addProperty(model.createProperty(KnoraBase.ValueHasXml), xml))
    v.addProperty(valueHasMapping, model.createResource(KnoraBase.StandardMapping))
    v.addProperty(valueHasMaxStandoffStartIndex, intLiteral(model, tags.map(_.startIndex).max))
    tags.foreach { tag =>
      val tagRes = model.createResource(startIndexToIri(tag.startIndex))
      v.addProperty(valueHasStandoff, tagRes)
      emitStandoffTag(model, tagRes, tag, startIndexToIri, xmlIdToIri)
    }
  }

  private def emitStandoffTag(
    model: Model,
    tagRes: Resource,
    tag: StandoffTagV2,
    startIndexToIri: Map[Int, String],
    xmlIdToIri: Map[String, String],
  ): Unit = {
    val rdfType                     = model.createProperty(Rdf.Type)
    val standoffTagHasStart         = model.createProperty(KnoraBase.StandoffTagHasStart)
    val standoffTagHasEnd           = model.createProperty(KnoraBase.StandoffTagHasEnd)
    val standoffTagHasStartIndex    = model.createProperty(KnoraBase.StandoffTagHasStartIndex)
    val standoffTagHasEndIndex      = model.createProperty(KnoraBase.StandoffTagHasEndIndex)
    val standoffTagHasStartParent   = model.createProperty(KnoraBase.StandoffTagHasStartParent)
    val standoffTagHasEndParent     = model.createProperty(KnoraBase.StandoffTagHasEndParent)
    val standoffTagHasOriginalXMLID = model.createProperty(KnoraBase.StandoffTagHasOriginalXMLID)
    val standoffTagHasUUID          = model.createProperty(KnoraBase.StandoffTagHasUUID)

    tagRes.addProperty(rdfType, model.createResource(tag.standoffTagClassIri.value))
    tagRes.addProperty(standoffTagHasStart, intLiteral(model, tag.startPosition))
    tagRes.addProperty(standoffTagHasEnd, intLiteral(model, tag.endPosition))
    tagRes.addProperty(standoffTagHasStartIndex, intLiteral(model, tag.startIndex))
    tag.endIndex.foreach(i => tagRes.addProperty(standoffTagHasEndIndex, intLiteral(model, i)))
    tag.startParentIndex.foreach(p =>
      tagRes.addProperty(standoffTagHasStartParent, model.createResource(startIndexToIri(p))),
    )
    tag.endParentIndex.foreach(p =>
      tagRes.addProperty(standoffTagHasEndParent, model.createResource(startIndexToIri(p))),
    )
    tag.originalXMLID.foreach(id => tagRes.addProperty(standoffTagHasOriginalXMLID, id))
    tagRes.addProperty(standoffTagHasUUID, UuidUtil.base64Encode(tag.uuid))
    tag.attributes.foreach(attr => emitStandoffAttribute(model, tagRes, attr, xmlIdToIri))
  }

  /** Emits one triple per standoff-tag attribute, typing the object as `standoffAttributeLiterals` does on write. */
  private def emitStandoffAttribute(
    model: Model,
    tagRes: Resource,
    attr: StandoffTagAttributeV2,
    xmlIdToIri: Map[String, String],
  ): Unit = {
    val p = model.createProperty(attr.standoffPropertyIri.value)
    val _ = attr match {
      case a: StandoffTagIriAttributeV2               => tagRes.addProperty(p, model.createResource(a.value))
      case a: StandoffTagInternalReferenceAttributeV2 =>
        // a.value is the target's XML id, already validated to exist during XML-to-standoff conversion. Resolve it
        // to the target standoff tag's node IRI: the create path writes the resolved IRI, not the relative XML id.
        val targetIri = xmlIdToIri.getOrElse(
          a.value,
          throw new IllegalArgumentException(
            s"standoff internal reference '${a.value}' has no target standoff tag with that XML id",
          ),
        )
        tagRes.addProperty(p, model.createResource(targetIri))
      case a: StandoffTagUriAttributeV2 =>
        tagRes.addProperty(p, model.createTypedLiteral(a.value, XSDDatatype.XSDanyURI))
      case a: StandoffTagStringAttributeV2  => tagRes.addProperty(p, a.value)
      case a: StandoffTagIntegerAttributeV2 => tagRes.addProperty(p, intLiteral(model, a.value))
      case a: StandoffTagDecimalAttributeV2 =>
        tagRes.addProperty(p, model.createTypedLiteral(a.value.toString, XSDDatatype.XSDdecimal))
      case a: StandoffTagBooleanAttributeV2 =>
        tagRes.addProperty(p, model.createTypedLiteral(a.value.toString, XSDDatatype.XSDboolean))
      case a: StandoffTagTimeAttributeV2 =>
        tagRes.addProperty(p, model.createTypedLiteral(a.value.toString, XSDDatatype.XSDdateTime))
    }
  }

  private def intLiteral(model: Model, n: Int) = model.createTypedLiteral(n.toString, XSDDatatype.XSDinteger)

  /** The single `<s> <p> v` edge into `v`, or a descriptive throw for 0 or >1 — the write-path exactly-one contract. */
  private def singleIncomingEdge(model: Model, v: Resource, label: String): Statement =
    model.listStatements(null, null, v).asScala.toList match {
      case st :: Nil => st
      case other     =>
        throw new IllegalArgumentException(s"$label $v must have exactly one incoming edge, found ${other.size}")
    }

  /** Recovers a value's owning resource from its single incoming edge, mirroring [[convertLinkValues]]. */
  private def owningResource(model: Model, v: Resource): Resource =
    singleIncomingEdge(model, v, "TextValue").getSubject

  /**
   * Emits the system `hasStandoffLinkTo`/`hasStandoffLinkToValue` LinkValues for the salsah-links across a resource's
   * text values, mirroring `CreateResourceV2Handler.generateInsertSparqlForStandoffLinksInMultipleValues`. The
   * reference count per target is the number of the resource's text values linking to it (multiple links to one target
   * within a single text value collapse to one, via the per-value `Set`). Resources and targets are processed in
   * sorted order so the `IdSource`-derived LinkValue IRIs/UUIDs are reproducible.
   */
  private def emitStandoffLinkValues(model: Model, perValue: Seq[(Resource, Set[String])], now: Instant): Task[Unit] =
    ZIO.foreachDiscard(perValue.groupBy(_._1.getURI).toSeq.sortBy(_._1)) { case (_, group) =>
      val resource = group.head._1
      val counts   = group.flatMap(_._2).groupBy(identity).view.mapValues(_.size).toMap
      ZIO.foreachDiscard(counts.keys.toList.sorted) { target =>
        for {
          resourceIri  <- ZIO.fromEither(ResourceIri.from(resource.getURI)).mapError(new IllegalArgumentException(_))
          linkValueIri <- idSource.makeLinkValueIri(resourceIri)
          _            <- ZIO.attempt(emitStandoffLinkValue(model, resource, target, counts(target), linkValueIri, now))
        } yield ()
      }
    }

  private def emitStandoffLinkValue(
    model: Model,
    resource: Resource,
    target: String,
    refCount: Int,
    linkValueIri: ValueIri,
    now: Instant,
  ): Unit = {
    val hasStandoffLinkTo      = model.createProperty(KnoraBase.HasStandoffLinkTo)
    val hasStandoffLinkToValue = model.createProperty(KnoraBase.HasStandoffLinkToValue)
    val rdfSubject             = model.createProperty(Rdf.Subject)
    val rdfPredicate           = model.createProperty(Rdf.Predicate)
    val rdfObject              = model.createProperty(Rdf.Object)
    val valueHasRefCount       = model.createProperty(KnoraBase.ValueHasRefCount)
    val valueHasString         = model.createProperty(KnoraBase.ValueHasString)
    val isDeleted              = model.createProperty(KnoraBase.IsDeleted)
    val valueCreationDate      = model.createProperty(KnoraBase.ValueCreationDate)
    val attachedToUser         = model.createProperty(KnoraBase.AttachedToUser)
    val hasPermissions         = model.createProperty(KnoraBase.HasPermissions)
    val valueHasUUID           = model.createProperty(KnoraBase.ValueHasUUID)

    val targetRes = model.createResource(target)
    val linkValue = model.createResource(linkValueIri.value)
    val linkProp  = model.createResource(KnoraBase.HasStandoffLinkTo)

    resource.addProperty(hasStandoffLinkTo, targetRes)
    resource.addProperty(hasStandoffLinkToValue, linkValue)
    linkValue.addProperty(model.createProperty(Rdf.Type), model.createResource(KnoraBase.LinkValue))
    linkValue.addProperty(rdfSubject, resource)
    linkValue.addProperty(rdfPredicate, linkProp)
    linkValue.addProperty(rdfObject, targetRes)
    linkValue.addProperty(valueHasString, target)
    linkValue.addProperty(valueHasRefCount, intLiteral(model, refCount))
    linkValue.addProperty(isDeleted, model.createTypedLiteral("false", XSDDatatype.XSDboolean))
    linkValue.addProperty(valueCreationDate, model.createTypedLiteral(now.toString, XSDDatatype.XSDdateTime))
    // Standoff-link LinkValues are attached to the built-in SystemUser, matching the v2 create path.
    // The import shape AttachedToUserNotBuiltInShape exempts them (see data-shapes.ttl).
    linkValue.addProperty(attachedToUser, model.createResource(systemUser))
    linkValue.addProperty(hasPermissions, standoffLinkValuePermissions)
    val _ = linkValue.addProperty(valueHasUUID, linkValueIri.valueId.value)
  }

  private val systemUser: String = KnoraUserRepo.builtIn.SystemUser.id.value

  // The fixed permissions on every standoff-link LinkValue, formatted from the shared grant set the create path also
  // uses (PermissionUtilADM.standoffLinkValuePermissions) — one source of truth, identical output by construction.
  private val standoffLinkValuePermissions: String =
    PermissionUtilADM.formatPermissionADMs(PermissionUtilADM.standoffLinkValuePermissions, PermissionType.OAP)

  /**
   * Renames the geometry predicate produced by stage 1 onto `knora-base:valueHasGeometry`. The correspondence table
   * has no `geometryValueAsGeometry` entry, so stage 1 falls back to a local-name-preserving rewrite and emits the
   * non-existent `knora-base#geometryValueAsGeometry`; this pass moves the literal onto the real property. It must run
   * after `addValueMetadata` and before `addValueHasString`, which derives `valueHasString` from the renamed predicate.
   * The geometry JSON literal is carried over verbatim; its well-formedness is validated at read time, not here.
   */
  private def convertGeomValues(model: Model): Unit = {
    val rdfType          = model.createProperty(Rdf.Type)
    val geomValue        = KnoraBase.GeomValue
    val src              = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "geometryValueAsGeometry")
    val valueHasGeometry = model.createProperty(KnoraBase.ValueHasGeometry)

    val geomValues = model.listSubjects().asScala.filter { s =>
      asValueIri(s).isDefined &&
      Option(s.getProperty(rdfType)).map(_.getObject).exists(n => n.isURIResource && n.asResource.getURI == geomValue)
    }

    geomValues.foreach { v =>
      Option(v.getProperty(src)).map(_.getObject).foreach { obj =>
        v.removeAll(src)
        v.addProperty(valueHasGeometry, obj)
      }
    }
  }

  /**
   * Canonicalizes every `GeolocationValue`'s `valueHasGeolocation` literal via [[Geolocation.parse]], so the bulk
   * import path stores the same CRS-tagged form the v2 create path stores, and rejects the same malformed
   * geolocations. A value with no `valueHasGeolocation` literal is left untouched; the SHACL shape rejects that
   * missing-property case. A value with more than one `valueHasGeolocation` literal is rejected here: this pass runs
   * before SHACL validation, so collapsing the duplicates to one would hide the `sh:maxCount 1` violation from the
   * later check and silently drop a value. The pass must reject the duplicate itself.
   *
   * Unlike [[convertGeomValues]] this pass does no rename step, because `geolocationValueAsGeolocation` has a
   * `(ApiV2Complex, InternalSchema)` correspondence-table entry (see `OntologyConstants`), so stage 1 already renames
   * it to `valueHasGeolocation`. A future stage-2 pass for a value type whose predicate has no such entry needs the
   * `convertGeomValues`-style rename instead.
   */
  private def convertGeolocationValues(model: Model): Unit = {
    val rdfType             = model.createProperty(Rdf.Type)
    val geolocationValue    = KnoraBase.GeolocationValue
    val valueHasGeolocation = model.createProperty(KnoraBase.ValueHasGeolocation)

    val geolocationValues = model.listSubjects().asScala.filter { s =>
      asValueIri(s).isDefined &&
      Option(s.getProperty(rdfType))
        .map(_.getObject)
        .exists(n => n.isURIResource && n.asResource.getURI == geolocationValue)
    }

    geolocationValues.foreach { v =>
      val literals = v.listProperties(valueHasGeolocation).asScala.toList.map(_.getObject).filter(_.isLiteral)
      literals match {
        case Nil            => ()
        case literal :: Nil =>
          Geolocation.parse(literal.asLiteral.getLexicalForm) match {
            case Right(geo) =>
              v.removeAll(valueHasGeolocation)
              v.addProperty(valueHasGeolocation, geo.toStoredLiteral)
            case Left(msg) => throw new IllegalArgumentException(s"GeolocationValue $v: $msg")
          }
        case duplicates =>
          throw new IllegalArgumentException(
            s"GeolocationValue $v: expected exactly one valueHasGeolocation literal, but found ${duplicates.size}",
          )
      }
    }
  }

  /**
   * For every value node whose `rdf:type` is a concrete `knora-base` file-value class, emit the file-specific triples
   * the resource-create/write path persists. Non-external values fetch their metadata from dsp-ingest, mirroring
   * `ValueContentV2.getFileInfo`: read the naive-renamed `knora-base#fileValueHasFilename`, parse the `AssetId`, call
   * `getFileMetadataFromDspIngest`, then emit the base fields plus the type-specific dimensions.
   * `StillImageExternalFileValue` reproduces the create-path `fakeInfo` placeholder literals without a fetch.
   * `DDDFileValue` and the abstract `FileValue` have no create-path parity and are rejected. The naive `fileValueHasFilename` /
   * `stillImageFileValueHasExternalUrl` predicates are dropped; `valueHasString` is derived downstream in
   * [[addValueHasString]] from the emitted `internalFilename`.
   *
   * Runs as a real effect (it calls the ingest service). Materialises the node list before mutating, since it adds
   * triples into the same model it iterates. Rejections use `ZIO.fail`; synchronous model mutation is wrapped in
   * `ZIO.attempt` — every failure stays in the `Throwable` channel that `restructure`'s `.mapError` turns into a
   * `TransformerError`.
   */
  private def convertFileValues(model: Model, ctx: ConversionContext): Task[Unit] = {
    val fileValues = model
      .listSubjects()
      .asScala
      .filter(s => isValue(s) && typeIriOf(model, s).exists(KnoraBase.FileValueClasses.contains))
      .toList
      .sortBy(_.getURI)

    for {
      // Reject unsupported classes before any fetch, so the rejection path stays hermetic (never calls ingest).
      _                <- ZIO.foreachDiscard(fileValues)(rejectUnsupportedFileValue(model, _))
      allowPlaceholder <- AppConfig.features(_.allowPlaceholder)
      sipiConfig       <- AppConfig.config(_.sipi)
      problems         <- ZIO.foreach(fileValues)(convertFileValue(model, ctx, _, allowPlaceholder, sipiConfig)).map(_.flatten)
      _                <- ZIO.fail(new IllegalArgumentException(problems.mkString("\n"))).when(problems.nonEmpty)
    } yield ()
  }

  /**
   * Rejects file-value classes with no create-path parity, before any ingest fetch: `DDDFileValue` (no create-path
   * content type or write-model variant) and the abstract `FileValue` (never a valid concrete instance type).
   * `FileValueClasses` includes both, so this pre-pass keeps them out of [[convertFileValue]].
   */
  private def rejectUnsupportedFileValue(model: Model, v: Resource): Task[Unit] =
    typeIriOf(model, v) match {
      case Some(KnoraBase.DDDFileValue) =>
        ZIO.fail(new IllegalArgumentException(s"DDDFileValue $v is not yet implemented in the import pipeline"))
      case Some(KnoraBase.FileValue) =>
        ZIO.fail(new IllegalArgumentException(s"FileValue $v is abstract and cannot be a concrete file value"))
      case _ => ZIO.unit
    }

  /** The concrete `rdf:type` IRI of a value node, if it has one. */
  private def typeIriOf(model: Model, v: Resource): Option[String] =
    Option(v.getProperty(model.createProperty(Rdf.Type)))
      .map(_.getObject)
      .collect { case n if n.isURIResource => n.asResource.getURI }

  /**
   * Converts one file value: external values reproduce the create-path placeholders; the rest fetch from ingest.
   * Returns the problem if the filename is not the one that ingest reports or the file does not fit the value.
   */
  private def convertFileValue(
    model: Model,
    ctx: ConversionContext,
    v: Resource,
    allowPlaceholder: Boolean,
    sipiConfig: Sipi,
  ): Task[Option[String]] =
    for {
      _       <- rejectPlaceholderLegalMetadata(model, v, allowPlaceholder)
      problem <- typeIriOf(model, v) match {
                   case Some(KnoraBase.StillImageExternalFileValue) =>
                     ZIO.attempt(emitExternalFileValue(model, v)).as(None)
                   case Some(cls) =>
                     ZIO.attempt(requireFilename(model, v)).flatMap { filename =>
                       if (filename == PlaceholderIri.instance.value)
                         convertPlaceholderFileValue(model, v, cls, allowPlaceholder).as(None)
                       else convertIngestedFileValue(model, ctx, v, cls, filename, sipiConfig)
                     }
                   case None =>
                     ZIO.fail(new IllegalArgumentException(s"FileValue $v has no rdf:type"))
                 }
    } yield problem

  /**
   * Rejects a file value carrying the placeholder sentinel (`urn:dasch:placeholder`) in its legal metadata
   * (`hasCopyrightHolder` / `hasAuthorship` as a string, `hasLicense` as an IRI object or a literal) when the
   * `allow-placeholder` switch is off, mirroring the create path's [[FileValueV2.placeholderFields]] gate. When the
   * switch is on it is a no-op — the legal metadata passes through untouched, exactly as on the create path. Stage 1
   * keeps a placeholder `hasLicense` object as it is, so this gate is the only check that rejects it.
   */
  private def rejectPlaceholderLegalMetadata(model: Model, v: Resource, allowPlaceholder: Boolean): Task[Unit] =
    if (allowPlaceholder) ZIO.unit
    else {
      val sentinel        = PlaceholderIri.instance.value
      val legalPredicates = List(KnoraBase.HasCopyrightHolder, KnoraBase.HasAuthorship, KnoraBase.HasLicense)
      val hasSentinel     = legalPredicates.exists { p =>
        v.listProperties(model.createProperty(p)).asScala.exists { stmt =>
          val obj = stmt.getObject
          (obj.isLiteral && obj.asLiteral.getLexicalForm == sentinel) ||
          (obj.isURIResource && obj.asResource.getURI == sentinel)
        }
      }
      if (hasSentinel)
        ZIO.fail(
          new IllegalArgumentException(
            s"FileValue $v references the placeholder sentinel '$sentinel' in its legal metadata, " +
              s"which is not allowed on this server",
          ),
        )
      else ZIO.unit
    }

  /** Fetches the ingest metadata for a real pre-ingested asset and emits its file value. */
  private def convertIngestedFileValue(
    model: Model,
    ctx: ConversionContext,
    v: Resource,
    cls: String,
    filename: String,
    sipiConfig: Sipi,
  ): Task[Option[String]] =
    for {
      assetId <- ZIO.fromEither(AssetId.fromFilename(filename)).mapError(new IllegalArgumentException(_))
      meta    <- sipiService
                .getFileMetadataFromDspIngest(ctx.attachedToProject.shortcode, assetId)
                .mapError {
                  case NotFoundException(_) =>
                    new IllegalArgumentException(
                      s"Asset '$filename' referenced by $v was not found in dsp-ingest; it must be " +
                        s"pre-ingested before import",
                    )
                  case e => e
                }
      _ <- ZIO.attempt(emitFileValue(model, v, cls, filename, meta))
    } yield Option
      .when(meta.internalFilename != filename)(
        s"The filename '$filename' of $v is not the internal filename that the upload of the file returned.",
      )
      .orElse(
        Option.unless(FileValueMimeTypes.isSupported(sipiConfig, cls, meta.internalMimeType))(
          s"The file '$filename' of $v has MIME type ${meta.internalMimeType}, " +
            s"which is not supported for ${cls.stripPrefix(KnoraBase.KnoraBasePrefixExpansion)}.",
        ),
      )

  /**
   * Handles a file value that references the placeholder sentinel (`urn:dasch:placeholder`), mirroring the create
   * path's `allow-placeholder` deployment policy: rejected when the switch is off (production), otherwise emitted
   * without an ingest fetch, with the sentinel as every asset field (as `ValueContentV2.placeholderFileInfo` does).
   */
  private def convertPlaceholderFileValue(
    model: Model,
    v: Resource,
    cls: String,
    allowPlaceholder: Boolean,
  ): Task[Unit] =
    if (!allowPlaceholder)
      ZIO.fail(
        new IllegalArgumentException(
          s"FileValue $v references the placeholder sentinel '${PlaceholderIri.instance.value}', " +
            s"which is not allowed on this server",
        ),
      )
    else {
      val placeholder = PlaceholderIri.instance.value
      val meta        = FileMetadataSipiResponse(placeholder, None, None, placeholder, None, None, None, None, None)
      ZIO.attempt(emitFileValue(model, v, cls, placeholder, meta))
    }

  /** The internal filename from the naive-renamed `knora-base#fileValueHasFilename`, or throws a descriptive error. */
  private def requireFilename(model: Model, v: Resource): String = {
    val fileValueHasFilename = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "fileValueHasFilename")
    Option(v.getProperty(fileValueHasFilename))
      .map(_.getObject)
      .collect { case n if n.isLiteral => n.asLiteral.getLexicalForm }
      .filter(_.nonEmpty)
      .getOrElse(throw new IllegalArgumentException(s"FileValue $v has no fileValueHasFilename"))
  }

  /** Emits the base file-value triples plus the type-specific dimensions, and drops the naive filename predicate. */
  private def emitFileValue(
    model: Model,
    v: Resource,
    cls: String,
    filename: String,
    meta: FileMetadataSipiResponse,
  ): Unit = {
    val fileValueHasFilename = model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "fileValueHasFilename")
    val internalFilename     = model.createProperty(KnoraBase.InternalFilename)
    val internalMimeType     = model.createProperty(KnoraBase.InternalMimeType)
    val originalFilename     = model.createProperty(KnoraBase.OriginalFilename)
    val originalMimeType     = model.createProperty(KnoraBase.OriginalMimeType)
    val dimX                 = model.createProperty(KnoraBase.DimX)
    val dimY                 = model.createProperty(KnoraBase.DimY)

    v.removeAll(fileValueHasFilename)
    v.addProperty(internalFilename, filename)
    v.addProperty(internalMimeType, meta.internalMimeType)
    meta.originalFilename.foreach(v.addProperty(originalFilename, _))
    meta.originalMimeType.foreach(v.addProperty(originalMimeType, _))

    val _ = cls match {
      // StillImage dims are required; the create path uses width/height.getOrElse(0) (StillImageFileValueContentV2).
      case KnoraBase.StillImageFileValue =>
        v.addProperty(dimX, intLiteral(model, meta.width.getOrElse(0)))
        v.addProperty(dimY, intLiteral(model, meta.height.getOrElse(0)))
      // Document dims are optional; emit only when ingest supplies them. numpages/pageCount is never persisted —
      // the shipped write path only ever emits None for it, so emitting it here would diverge from create parity.
      case KnoraBase.DocumentFileValue =>
        meta.width.foreach(w => v.addProperty(dimX, intLiteral(model, w)))
        meta.height.foreach(h => v.addProperty(dimY, intLiteral(model, h)))
      // Other (MovingImage/Audio/Text/Archive/StillImageVector): base fields only.
      case _ => ()
    }
  }

  /**
   * Emits `externalUrl` plus the create-path `fakeInfo` placeholder literals for a `StillImageExternalFileValue`
   * (`StillImageExternalFileValueContentV2`), and drops the naive `stillImageFileValueHasExternalUrl`. No ingest fetch.
   */
  private def emitExternalFileValue(model: Model, v: Resource): Unit = {
    val src =
      model.createProperty(KnoraBase.KnoraBasePrefixExpansion + "stillImageFileValueHasExternalUrl")
    val externalUrl      = model.createProperty(KnoraBase.ExternalUrl)
    val internalFilename = model.createProperty(KnoraBase.InternalFilename)
    val internalMimeType = model.createProperty(KnoraBase.InternalMimeType)
    val originalFilename = model.createProperty(KnoraBase.OriginalFilename)
    val originalMimeType = model.createProperty(KnoraBase.OriginalMimeType)

    val url = Option(v.getProperty(src))
      .map(_.getObject)
      .collect {
        case n if n.isLiteral     => n.asLiteral.getLexicalForm
        case n if n.isURIResource => n.asResource.getURI
      }
      .getOrElse(
        throw new IllegalArgumentException(s"StillImageExternalFileValue $v has no stillImageFileValueHasExternalUrl"),
      )

    // Read the placeholder metadata from the create-path source so the two stay in parity.
    val info = StillImageExternalFileValueContentV2.fakeInfo

    v.removeAll(src)
    v.addProperty(externalUrl, url)
    v.addProperty(internalFilename, info.filename)
    v.addProperty(internalMimeType, info.metadata.internalMimeType)
    info.metadata.originalFilename.foreach(v.addProperty(originalFilename, _))
    val _ = info.metadata.originalMimeType.foreach(v.addProperty(originalMimeType, _))
  }

  /**
   * Derive the plain-text `knora-base:valueHasString` from each value's content. Scalar values use the lexical form
   * of their content literal; `ListValue` falls back to the list-node IRI, `RegionPreviewValue` to the region IRI,
   * `GeolocationValue` to the bare coordinates of its literal, and `IntervalValue` composes its two decimal bounds
   * as `"$start - $end"`. `TextValue` (from the stage-1 rename),
   * `DateValue` (from `convertDateValues`) and `LinkValue` (from `convertLinkValues`) already carry `valueHasString`
   * and are left untouched; any other value type is left without one.
   */
  private def addValueHasString(model: Model): Unit = {
    val rdfType               = model.createProperty(Rdf.Type)
    val valueHasString        = model.createProperty(KnoraBase.ValueHasString)
    val valueHasListNode      = model.createProperty(KnoraBase.ValueHasListNode)
    val isRegionPreviewOf     = model.createProperty(KnoraBase.IsRegionPreviewOf)
    val valueHasIntervalStart = model.createProperty(KnoraBase.ValueHasIntervalStart)
    val valueHasIntervalEnd   = model.createProperty(KnoraBase.ValueHasIntervalEnd)
    val valueHasGeolocation   = model.createProperty(KnoraBase.ValueHasGeolocation)

    val literalContent: Map[String, Property] = Map(
      KnoraBase.BooleanValue -> KnoraBase.ValueHasBoolean,
      KnoraBase.IntValue     -> KnoraBase.ValueHasInteger,
      KnoraBase.DecimalValue -> KnoraBase.ValueHasDecimal,
      KnoraBase.ColorValue   -> KnoraBase.ValueHasColor,
      KnoraBase.UriValue     -> KnoraBase.ValueHasUri,
      KnoraBase.GeonameValue -> KnoraBase.ValueHasGeonameCode,
      KnoraBase.TimeValue    -> KnoraBase.ValueHasTimeStamp,
      KnoraBase.GeomValue    -> KnoraBase.ValueHasGeometry,
      // Every concrete file value derives valueHasString from its internalFilename (external uses the placeholder).
      KnoraBase.StillImageFileValue         -> KnoraBase.InternalFilename,
      KnoraBase.StillImageExternalFileValue -> KnoraBase.InternalFilename,
      KnoraBase.StillImageVectorFileValue   -> KnoraBase.InternalFilename,
      KnoraBase.MovingImageFileValue        -> KnoraBase.InternalFilename,
      KnoraBase.AudioFileValue              -> KnoraBase.InternalFilename,
      KnoraBase.TextFileValue               -> KnoraBase.InternalFilename,
      KnoraBase.DocumentFileValue           -> KnoraBase.InternalFilename,
      KnoraBase.ArchiveFileValue            -> KnoraBase.InternalFilename,
    ).map { case (cls, prop) => cls -> model.createProperty(prop) }

    def iriOf(v: Resource, p: Property): Option[String] =
      Option(v.getProperty(p)).map(_.getObject).collect { case n if n.isURIResource => n.asResource.getURI }

    def typeOf(v: Resource): Option[String] = iriOf(v, rdfType)

    def lexicalOf(v: Resource, p: Property): Option[String] =
      Option(v.getProperty(p)).map(_.getObject).collect { case n if n.isLiteral => n.asLiteral.getLexicalForm }

    model.listSubjects().asScala.filter(isValue).foreach { v =>
      if (!v.hasProperty(valueHasString)) {
        val string = typeOf(v).flatMap {
          case cls if literalContent.contains(cls) => lexicalOf(v, literalContent(cls))
          case KnoraBase.ListValue                 => iriOf(v, valueHasListNode)
          case KnoraBase.RegionPreviewValue        => iriOf(v, isRegionPreviewOf)
          // Not a plain literalContent entry: valueHasString is the bare coordinates, so that each
          // one is a whole token under the text index's whitespace tokenizer.
          case KnoraBase.GeolocationValue =>
            lexicalOf(v, valueHasGeolocation).map(Geolocation.decompose(_).coordinates)
          case KnoraBase.IntervalValue =>
            for {
              start <- lexicalOf(v, valueHasIntervalStart)
              end   <- lexicalOf(v, valueHasIntervalEnd)
            } yield s"$start - $end"
          case _ => None
        }
        string.foreach(v.addProperty(valueHasString, _))
      }
    }
  }

  private def asValueIri(n: RDFNode): Option[ValueIri] =
    Option.when(n.isURIResource)(n.asResource.getURI).flatMap(ValueIri.from(_).toOption)

  private def isValue(n: RDFNode): Boolean = asValueIri(n).isDefined

  private def toStoredIri(iri: String): String = {
    val stored = DataIri
      .from(iri)
      .map(_.value)
      .orElse(converter.read(iri).map {
        case ReadIri.Ontology(ontologyIri, _)     => ontologyIri.value
        case ReadIri.Entity(ontologyIri, name, _) => s"$ontologyIri#$name"
        case ReadIri.External(externalIri)        => externalIri.value
      })
    stored.fold(_ => throw DataConversionException(s"Couldn't parse IRI: $iri"), identity)
  }

  private def rewritingSink(downstream: StreamRDF): StreamRDF = {
    val definitionNodes = mutable.Map.empty[Node, Node]

    def rewriteUri(uri: String): String =
      if (uri != null) toStoredIri(uri) else uri

    def rewriteNode(n: Node): Node =
      if (n != null && n.isURI) NodeFactory.createURI(rewriteUri(n.getURI)) else n

    def rewriteDefinitionNode(n: Node): Node = definitionNodes.getOrElseUpdate(n, rewriteNode(n))

    def rewriteObject(predicate: Node, obj: Node): Node =
      if (isPlaceholderLicense(predicate, obj)) obj
      else if (predicate.isURI && predicate.getURI == Rdf.Type) rewriteDefinitionNode(obj)
      else rewriteNode(obj)

    // The placeholder license is not an http(s) IRI, so it cannot be converted. It is kept as it is, but only
    // as the object of hasLicense.
    def isPlaceholderLicense(predicate: Node, obj: Node): Boolean =
      predicate.isURI && predicate.getURI == KnoraApiV2Complex.HasLicense &&
        obj.isURI && obj.getURI == PlaceholderIri.instance.value

    def rewriteTriple(subject: Node, predicate: Node, obj: Node): Triple =
      Triple.create(
        rewriteNode(subject),
        rewriteDefinitionNode(predicate),
        rewriteObject(predicate, obj),
      )

    new StreamRDFBase {
      override def start(): Unit                             = downstream.start()
      override def finish(): Unit                            = downstream.finish()
      override def base(base: String): Unit                  = downstream.base(base)
      override def prefix(prefix: String, iri: String): Unit = downstream.prefix(prefix, rewriteUri(iri))
      override def triple(t: Triple): Unit                   =
        downstream.triple(rewriteTriple(t.getSubject, t.getPredicate, t.getObject))
      // The output graph is derived solely from the project; `@graph` declarations in the payload are ignored,
      // so quads are flattened to triples here.
      override def quad(q: Quad): Unit =
        downstream.triple(rewriteTriple(q.getSubject, q.getPredicate, q.getObject))
    }
  }
}

object OntologyTransformer {
  val layer: ZLayer[
    DefinitionIriConverter & StandoffMappingService & IdSource & SipiService & DoapResolver,
    Nothing,
    OntologyTransformer,
  ] = ZLayer.derive[OntologyTransformer]
}
