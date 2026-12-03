/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter
import io.opentelemetry.sdk.trace.data.SpanData
import org.junit.runner.RunWith
import zio.*
import zio.telemetry.opentelemetry.tracing.Tracing
import zio.test.*

import scala.jdk.CollectionConverters.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.SchemaRendering
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anonymousUser
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingProjectIri
import org.knora.webapi.sharedtestdata.SharedTestDataADM.incunabulaProjectIri
import org.knora.webapi.testservices.InMemoryTracing
import org.knora.webapi.testservices.SpanAssertions

@RunWith(classOf[DspZTestJUnitRunner])
class SearchResponderV2GravsearchSpanE2ESpec extends E2EZSpec {

  // Held externally so the test can read finished spans directly (the exporter is not exposed in the env).
  private lazy val exporter: InMemorySpanExporter = InMemorySpanExporter.create()

  override protected def otelLayer = InMemoryTracing.layerFor(exporter)

  override val rdfDataObjects: List[RdfDataObject] = List(
    RdfDataObject(
      path = "test_data/project_data/incunabula-data.ttl",
      name = "http://www.knora.org/data/0803/incunabula",
    ),
  )

  private val stageSpans = List(
    "gravsearch.type_inspection",
    "gravsearch.prequery.generate",
    "gravsearch.prequery.execute",
    "gravsearch.mainquery.generate",
    "gravsearch.mainquery.execute",
    "gravsearch.result_transform",
  )

  private val shapeKey = AttributeKey.stringKey("gravsearch.query.shape")

  private val projectShortcodesKey  = AttributeKey.stringKey("gravsearch.project_shortcodes")
  private val projectRestrictionKey = AttributeKey.stringKey("gravsearch.project_restriction")

  private val luceneScopeSourceKey     = AttributeKey.stringKey("gravsearch.lucene_scope.source")
  private val luceneScopeGraphCountKey = AttributeKey.longKey("gravsearch.lucene_scope.graph_count")

  // The wire keys the runbook tells engineers to look for — asserted as literals, not imported from
  // production, so a rename shows up here as a failing test rather than silently following along.
  private val queryEvent    = "gravsearch.query"
  private val prequeryEvent = "gravsearch.prequery"
  private val queryTextKey  = AttributeKey.stringKey("db.query.text")
  private val unparseable   = "this is not a Gravsearch query { ] FILTER"

  private def bookByTitleQuery(title: String): String =
    s"""PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
       |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
       |CONSTRUCT {
       |    ?book knora-api:isMainResource true .
       |    ?book incunabula:title ?title .
       |} WHERE {
       |    ?book a incunabula:book .
       |    ?book a knora-api:Resource .
       |    ?book incunabula:title ?title .
       |    incunabula:title knora-api:objectType xsd:string .
       |    ?title a xsd:string .
       |    FILTER(?title = "$title")
       |}""".stripMargin

  private val existingTitle = "Zeitglöcklein des Lebens und Leidens Christi"

  // Every branch types the main resource with a class of a different project, so the scope is the two projects' graphs.
  private val booksOrThingsQuery: String =
    """PREFIX incunabula: <http://0.0.0.0:3333/ontology/0803/incunabula/simple/v2#>
      |PREFIX anything: <http://0.0.0.0:3333/ontology/0001/anything/simple/v2#>
      |PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |CONSTRUCT {
      |    ?res knora-api:isMainResource true .
      |} WHERE {
      |    ?res a knora-api:Resource .
      |    { ?res a incunabula:book . } UNION { ?res a anything:Thing . }
      |}""".stripMargin

  // A class of a built-in ontology may have instances in any project, so it restricts no Lucene scope.
  private val unscopedQuery: String =
    """PREFIX knora-api: <http://api.knora.org/ontology/knora-api/simple/v2#>
      |CONSTRUCT {
      |    ?region knora-api:isMainResource true .
      |} WHERE {
      |    ?region a knora-api:Region .
      |    ?region a knora-api:Resource .
      |}""".stripMargin

  private val readSpans: UIO[Chunk[SpanData]] =
    ZIO.succeed(Chunk.fromIterable(exporter.getFinishedSpanItems.asScala.toList))

  /**
   * Reset the exporter, run the responder call, then read the captured spans. The exporter is a
   * synchronous [[SimpleSpanProcessor]], so spans are visible as soon as the awaited request ends;
   * poll until they appear (bounded) instead of a fixed delay - prompt on success, and resilient to
   * a span finishing on a detached fiber under CI load without paying a flat 500ms per scenario.
   * Every scenario expects at least one span, so `nonEmpty` is a valid settle condition.
   */
  private def spansAfter[R](request: ZIO[R, Throwable, Any]): ZIO[R, Throwable, Chunk[SpanData]] =
    for {
      _     <- ZIO.succeed(exporter.reset())
      _     <- request
      spans <- readSpans.repeatUntil(_.nonEmpty).timeoutTo(Chunk.empty[SpanData])(identity)(2.seconds)
    } yield spans

  private def runGravsearch(query: String) =
    ZIO.serviceWithZIO[SearchResponderV2](_.gravsearchV2(query, SchemaRendering.default, anonymousUser, None))

  private def runGravsearchCount(query: String) =
    ZIO.serviceWithZIO[SearchResponderV2](_.gravsearchCountV2(query, anonymousUser, None))

  /** The `db.query.text` of the first `eventName` event on the named span, if any. */
  private def eventText(spans: Seq[SpanData], span: String, eventName: String): Option[String] =
    SpanAssertions
      .findSpan(spans, span)
      .flatMap(_.getEvents.asScala.find(_.getName == eventName))
      .flatMap(e => Option(e.getAttributes.get(queryTextKey)))

  /** A CLIENT-kind span exists whose direct parent is the span named `parent`. */
  private def clientSpanNestsUnder(spans: Seq[SpanData], parent: String): Boolean =
    spans.exists(s =>
      s.getKind == SpanKind.CLIENT &&
        spans.exists(p => p.getName == parent && p.getSpanId == s.getParentSpanId),
    )

  override val e2eSpec = suite("SearchResponderV2 Gravsearch span topology")(
    test("a full-path Gravsearch emits the root + 7 stage spans, each a child of the root") {
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery(existingTitle)))
      } yield assertTrue(stageSpans.forall(s => spans.exists(_.getName == s))) &&
        SpanAssertions.hasSpan(spans, "gravsearch") &&
        SpanAssertions.hasSpan(spans, "gravsearch.parse") &&
        SpanAssertions.isParentChild(spans, "gravsearch", "gravsearch.parse") &&
        SpanAssertions.isParentChild(spans, "gravsearch", "gravsearch.type_inspection") &&
        SpanAssertions.isParentChild(spans, "gravsearch", "gravsearch.prequery.execute") &&
        SpanAssertions.isParentChild(spans, "gravsearch", "gravsearch.mainquery.execute") &&
        SpanAssertions.isParentChild(spans, "gravsearch", "gravsearch.result_transform") &&
        SpanAssertions.hasAttributeKey(spans, "gravsearch", shapeKey)
    },
    test("the gravsearch root nests under an active SERVER-kind span (REQ-1.1)") {
      for {
        spans <- spansAfter(
                   ZIO.serviceWithZIO[Tracing](
                     _.span("test.server", SpanKind.SERVER)(runGravsearch(bookByTitleQuery(existingTitle))),
                   ),
                 )
      } yield SpanAssertions.hasSpan(spans, "test.server") &&
        SpanAssertions.isParentChild(spans, "test.server", "gravsearch")
    },
    test("the triplestore CLIENT span nests under the prequery.execute and mainquery.execute stage spans (REQ-1.4)") {
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery(existingTitle)))
      } yield assertTrue(
        clientSpanNestsUnder(spans, "gravsearch.prequery.execute"),
        clientSpanNestsUnder(spans, "gravsearch.mainquery.execute"),
      )
    },
    test("an empty-result Gravsearch omits the main-query and result-transform spans (REQ-1.9)") {
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery("a title that matches no book at all")))
      } yield SpanAssertions.hasSpan(spans, "gravsearch.prequery.execute") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.mainquery.generate") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.mainquery.execute") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.result_transform")
    },
    test("a count Gravsearch emits exactly the four prequery-side stages (REQ-1.7)") {
      for {
        spans <- spansAfter(runGravsearchCount(bookByTitleQuery(existingTitle)))
      } yield SpanAssertions.hasSpan(spans, "gravsearch") &&
        SpanAssertions.hasSpan(spans, "gravsearch.parse") &&
        SpanAssertions.hasSpan(spans, "gravsearch.type_inspection") &&
        SpanAssertions.hasSpan(spans, "gravsearch.prequery.generate") &&
        SpanAssertions.hasSpan(spans, "gravsearch.prequery.execute") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.mainquery.generate") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.mainquery.execute") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.result_transform")
    },
    test("the root span carries the submitted query verbatim as a gravsearch.query event (DEV-6858)") {
      val query = bookByTitleQuery(existingTitle)
      for {
        spans <- spansAfter(runGravsearch(query))
      } yield SpanAssertions.hasEventWithAttribute(spans, "gravsearch", queryEvent, queryTextKey, query)
    },
    test("a query that fails to parse still carries the event — the case with the least data otherwise") {
      // A parse failure never reaches `setShapeOnRoot`, so without the pre-parse capture this trace
      // would carry no query information at all.
      for {
        spans <- spansAfter(runGravsearch(unparseable).either)
      } yield SpanAssertions.hasSpan(spans, "gravsearch") &&
        SpanAssertions.hasNoAttributeKey(spans, "gravsearch", shapeKey) &&
        SpanAssertions.hasEventWithAttribute(spans, "gravsearch", queryEvent, queryTextKey, unparseable)
    },
    test("the root span carries the generated prequery as a gravsearch.prequery event (DEV-7302)") {
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery(existingTitle)))
        text   = eventText(spans, "gravsearch", prequeryEvent)
      } yield assertTrue(
        text.exists(_.contains("SELECT")),
        text.exists(_.contains("?book")),
        // generated SPARQL, not the submitted Gravsearch
        text.exists(t => !t.contains("knora-api:isMainResource")),
      )
    },
    test("the count path records its own generated prequery as a gravsearch.prequery event (DEV-7302)") {
      for {
        spans <- spansAfter(runGravsearchCount(bookByTitleQuery(existingTitle)))
        text   = eventText(spans, "gravsearch", prequeryEvent)
      } yield assertTrue(
        text.exists(_.contains("SELECT")),
        text.exists(_.toUpperCase.contains("COUNT")),
      )
    },
    test("a query that fails to parse carries no prequery event, because generation never ran (DEV-7302)") {
      for {
        spans <- spansAfter(runGravsearch(unparseable).either)
      } yield SpanAssertions.hasSpan(spans, "gravsearch") &&
        assertTrue(SpanAssertions.spansWithEvent(spans, prequeryEvent).isEmpty)
    },
    test("the root span carries the target project shortcodes, and no restriction when unrestricted (DEV-7031)") {
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery(existingTitle)))
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", projectShortcodesKey, "0803") &&
        SpanAssertions.hasNoAttributeKey(spans, "gravsearch", projectRestrictionKey)
    },
    test("a project-restricted search records the restriction as the project IRI it was given (DEV-7031)") {
      // Recorded as the IRI, not a shortcode: `limitToProject` arrives as a `ProjectIri` and resolving it
      // would need a project lookup. Incunabula's IRI is shortcode-shaped, so it happens to read as one
      // here; a project created after those were retired carries a base64 UUID instead.
      for {
        spans <- spansAfter(
                   ZIO.serviceWithZIO[SearchResponderV2](
                     _.gravsearchV2(
                       bookByTitleQuery(existingTitle),
                       SchemaRendering.default,
                       anonymousUser,
                       Some(incunabulaProjectIri),
                     ),
                   ),
                 )
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", projectShortcodesKey, "0803") &&
        SpanAssertions.hasAttribute(spans, "gravsearch", projectRestrictionKey, "http://rdfh.ch/projects/0803")
    },
    test("a query that fails to parse carries no project attribute at all, rather than an empty one") {
      // Locks the absent-vs-empty distinction the attribute relies on: empty means "no project
      // identifiable", absent means the derivation never ran. A parse failure is the latter.
      for {
        spans <- spansAfter(runGravsearch(unparseable).either)
      } yield SpanAssertions.hasSpan(spans, "gravsearch") &&
        SpanAssertions.hasNoAttributeKey(spans, "gravsearch", projectShortcodesKey)
    },
    test("a query whose classes belong to two projects records an inferred scope of two graphs") {
      for {
        spans <- spansAfter(runGravsearch(booksOrThingsQuery))
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeSourceKey, "inferred") &&
        SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeGraphCountKey, Long.box(2L))
    },
    test("the count path records the same Lucene scope") {
      for {
        spans <- spansAfter(runGravsearchCount(booksOrThingsQuery))
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeSourceKey, "inferred") &&
        SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeGraphCountKey, Long.box(2L))
    },
    test("an empty Lucene scope records graph_count 0 and answers without a prequery.execute span or an error") {
      // A book lies in the incunabula data graph, so limiting it to the anything project leaves no graph.
      for {
        spans <- spansAfter(
                   ZIO.serviceWithZIO[SearchResponderV2](
                     _.gravsearchV2(
                       bookByTitleQuery(existingTitle),
                       SchemaRendering.default,
                       anonymousUser,
                       Some(anythingProjectIri),
                     ),
                   ),
                 )
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeSourceKey, "both") &&
        SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeGraphCountKey, Long.box(0L)) &&
        SpanAssertions.hasSpan(spans, "gravsearch.prequery.generate") &&
        SpanAssertions.hasNoSpan(spans, "gravsearch.prequery.execute") &&
        SpanAssertions.hasNoAttributeKey(spans, "gravsearch", SpanAssertions.GravsearchExitReasonKey) &&
        assertTrue(spans.forall(_.getStatus.getStatusCode != StatusCode.ERROR))
    },
    test("an unscoped query records the source none and no graph count") {
      for {
        spans <- spansAfter(runGravsearch(unscopedQuery))
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeSourceKey, "none") &&
        SpanAssertions.hasNoAttributeKey(spans, "gravsearch", luceneScopeGraphCountKey)
    },
    test("a project-restricted query without project classes records the restriction's one graph") {
      for {
        spans <- spansAfter(
                   ZIO.serviceWithZIO[SearchResponderV2](
                     _.gravsearchV2(unscopedQuery, SchemaRendering.default, anonymousUser, Some(incunabulaProjectIri)),
                   ),
                 )
      } yield SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeSourceKey, "limit_to_project") &&
        SpanAssertions.hasAttribute(spans, "gravsearch", luceneScopeGraphCountKey, Long.box(1L)) &&
        assertTrue(
          spans
            .filter(_.getName.startsWith("gravsearch."))
            .forall(s => Option(s.getAttributes.get(luceneScopeSourceKey)).isEmpty),
        )
    },
    test("only the root span carries events, so the stage-span no-events contract stays meaningful") {
      // Keeps `SearchResponderV2StageSpanSpec`'s `getEvents.isEmpty` assertion honest: it locks the
      // REQ-1.6 sanitized-error rule, and would silently stop doing so if query text landed on a stage.
      for {
        spans <- spansAfter(runGravsearch(bookByTitleQuery(existingTitle)))
      } yield assertTrue(
        SpanAssertions.spansWithEvent(spans, queryEvent).toList == List("gravsearch"),
        SpanAssertions.spansWithEvent(spans, prequeryEvent).toList == List("gravsearch"),
        spans.filter(_.getName.startsWith("gravsearch.")).forall(_.getEvents.asScala.isEmpty),
      )
    },
  )
}
