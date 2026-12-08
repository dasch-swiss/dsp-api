/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import org.eclipse.rdf4j.sparqlbuilder.core.query.ConstructQuery
import org.eclipse.rdf4j.sparqlbuilder.core.query.InsertDataQuery
import org.eclipse.rdf4j.sparqlbuilder.core.query.ModifyQuery
import org.eclipse.rdf4j.sparqlbuilder.core.query.SelectQuery
import sttp.model.StatusCode
import zio.*
import zio.stream.ZStream

import java.nio.file.Path
import java.util.Arrays

import org.knora.sparqlbuilder.Iri
import org.knora.sparqlbuilder.sparql
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.messages.util.rdf.QuadFormat
import org.knora.webapi.messages.util.rdf.SparqlSelectResult
import org.knora.webapi.slice.common.QueryBuilderHelper
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.repo.rdf.RdfModel
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Ask
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Construct
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlRequest
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlResponse
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.SparqlTimeout.Standard
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus
import org.knora.webapi.store.triplestore.errors.SparqlPassthroughException
import org.knora.webapi.store.triplestore.errors.TriplestoreResponseException
import org.knora.webapi.store.triplestore.upgrade.GraphsForMigration

trait TriplestoreService extends QueryBuilderHelper {

  def isIriInObjectPosition(iri: Iri): Task[Boolean] =
    query(Ask(sparql"ASK WHERE { ?s ?p $iri . }".render))

  /**
   * Performs a SPARQL ASK query.
   *
   * @param sparql the SPARQL [[Ask]] query.
   * @return a [[Boolean]].
   */
  def query(sparql: Ask): Task[Boolean]

  /**
   * Performs a SPARQL CONSTRUCT query.
   *
   * @param sparql The SPARQL [[Construct]] query.
   * @return a [[SparqlConstructResponse]]
   */
  def query(sparql: Construct): Task[SparqlConstructResponse]
  final def query(sparql: ConstructQuery): Task[SparqlConstructResponse] = query(Construct(sparql))

  def queryRdf(sparql: Construct): Task[String]

  final def queryRdfModel(sparql: Construct): Task[RdfModel] = queryRdf(sparql)
    .flatMap(RdfModel.fromTurtle(_).mapError(e => TriplestoreResponseException(e.toString)))

  /**
   * Performs a SPARQL SELECT query.
   *
   * @param sparql The SPARQL [[Select]] query.
   * @return A [[SparqlSelectResult]].
   */
  def query(sparql: Select): Task[SparqlSelectResult]
  final def select(sparql: SelectQuery): Task[SparqlSelectResult]                                    = query(Select(sparql))
  final def selectWithTimeout(sparql: SelectQuery, timeout: SparqlTimeout): Task[SparqlSelectResult] =
    query(Select(sparql, timeout))

  /**
   * Forwards a caller-supplied SPARQL query string to the store without inspecting it, and returns the store's raw
   * response -- status, `Content-Type` and body bytes -- as data.
   *
   * This is the seam the admin SPARQL passthrough (`POST /admin/sparql/query`) is built on, and the one an
   * in-process Jena implementation or a remote client reimplements. It is deliberately the only method on this trait
   * that accepts an arbitrary query string: every other caller builds a typed query.
   *
   * Unlike the typed `query` overloads, a store-side error is **not** a failure here. A malformed query, a `406`, or
   * the store's own timeout response all come back as a successful [[RawSparqlResponse]] carrying the store's status
   * and body, so they can be relayed verbatim. The error channel is reserved for failures that are the API's own:
   * see [[org.knora.webapi.store.triplestore.errors.SparqlPassthroughException]].
   *
   * @param request the query text, the caller's `Accept` header, and the SPARQL-protocol dataset parameters.
   * @return the store's response as data.
   */
  def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse]

  /**
   * Performs a SPARQL update operation, i.e. an INSERT or DELETE query.
   *
   * @param sparql the SPARQL [[Update]] query.
   * @return a [[Unit]].
   */
  def query(sparql: Update): Task[Unit]
  final def query(q: ModifyQuery): Task[Unit]      = query(Update(q))
  final def insert(q: InsertDataQuery): Task[Unit] = query(Update(q))

  /**
   * Given a SPARQL CONSTRUCT query string, runs the query, saving the result in a file.
   *
   * @param sparql       the SPARQL CONSTRUCT query string.
   * @param graphIri     the named graph IRI to be used in the output file.
   * @param outputFile   the output file.
   * @param outputFormat the output file format.
   * @return [[Unit]].
   */
  def queryToFile(
    sparql: Construct,
    graphIri: InternalIri,
    outputFile: zio.nio.file.Path,
    outputFormat: QuadFormat,
  ): Task[Unit]

  final def queryToFile(
    sparql: ConstructQuery,
    graphIri: InternalIri,
    outputFile: zio.nio.file.Path,
    outputFormat: QuadFormat,
  ): Task[Unit] = queryToFile(Construct(sparql), graphIri, outputFile, outputFormat)

  /**
   * Requests the contents of a named graph, saving the response in a file.
   *
   * @param graphIri     the IRI of the named graph.
   * @param outputFile   the file to be written.
   * @param outputFormat the output file format.
   */
  def downloadGraph(graphIri: InternalIri, outputFile: zio.nio.file.Path, outputFormat: QuadFormat): Task[Unit]

  /**
   * Resets the content of the triplestore with the data supplied with the request.
   * First performs `dropAllTriplestoreContent` and afterwards `insertDataIntoTriplestore`.
   *
   * @param rdfDataObjects  a sequence of paths and graph names referencing data that needs to be inserted.
   * @param prependDefaults denotes if the rdfDataObjects list should be prepended with a default set. Default is `true`.
   */
  def resetTripleStoreContent(
    rdfDataObjects: List[RdfDataObject],
    prependDefaults: Boolean = true,
  ): Task[Unit]

  /**
   * Wipes all triplestore data out using HTTP requests.
   */
  def dropDataGraphByGraph(): Task[Unit]

  /**
   * Inserts the data referenced inside the `rdfDataObjects` by appending it to a default set of `rdfDataObjects`
   * based on the list defined in `application.conf` under the `app.triplestore.default-rdf-data` key.
   *
   * @param rdfDataObjects  a sequence of paths and graph names referencing data that needs to be inserted.
   * @param prependDefaults denotes if the rdfDataObjects list should be prepended with a default set. Default is `true`.
   * @return [[Unit]]
   */
  def insertDataIntoTriplestore(
    rdfDataObjects: List[RdfDataObject],
    prependDefaults: Boolean,
  ): Task[Unit]

  /**
   * Checks the Fuseki triplestore if it is available and configured correctly. If it is not
   * configured, tries to automatically configure () the required dataset.
   */
  def checkTriplestore(): Task[TriplestoreStatus]

  /**
   * Sends Fuseki one cheap request and succeeds on any answer, whatever its status: the [[FusekiAvailability]] probe.
   * Fails with the HTTP client's own exception when no answer came. Neither traced nor recorded in
   * [[FusekiAvailability]], since it runs every second.
   */
  def probeConnection(): Task[Unit]

  /**
   * Dumps the whole repository in N-Quads format, saving the response in a file.
   *
   * @param outputFile the output file.
   */
  def downloadRepository(outputFile: Path, graphs: GraphsForMigration): Task[Unit]

  /**
   * Uploads repository content from an N-Quads file.
   *
   * @param inputFile an N-Quads file containing the content to be uploaded to the repository.
   */
  def uploadRepository(inputFile: Path): Task[Unit]

  /**
   * Additively uploads N-Quads data to the triplestore via the GSP endpoint.
   * Uses POST to /{repo}/data which merges data into named graphs encoded in each N-Quad line.
   *
   * @param stream a byte stream of N-Quads data.
   */
  def uploadNQuads(stream: ZStream[Any, Throwable, Byte]): Task[Unit]

  def dropGraph(graphName: String): Task[Unit]

  def compact(): Task[Boolean]

  final def dropGraphByIri(graphName: InternalIri): Task[Unit] = dropGraph(graphName.value)
}

object TriplestoreService {
  object Queries {

    enum SparqlTimeout {
      case Standard
      case Maintenance
      case Gravsearch
      // The fulltext prequery and count run on this tier. It is longer than Standard but shorter than
      // Gravsearch, so a broad query still sheds load well before two minutes. Kept distinct from
      // Gravsearch so fulltext queries are not filed into Gravsearch dashboards.
      case Search
      // The fulltext breadth probe (a fast COUNT of Lucene candidates) runs raced against the real query. It
      // reuses the search-timeout value but is a distinct tier so its cheap ~0.2-2.8s samples are not filed into
      // the search-tier metric alongside the 13-29s real queries (DEV-6864).
      case SearchProbe
      // The admin view-restrictions report. Its queries are whole-project scans grouped by permission literal
      // rather than the bounded lookups Standard is sized for, so 20s cut them off on a large project. A tier of
      // its own, not a longer Standard: nothing else should silently inherit a doubled budget, and the report's
      // durations stay separable in the metrics.
      case ViewRestrictions
      // The project-wide value-count query of the view-restrictions report. It reads every value of the project
      // once and its result is cached, so it gets a longer budget than the report's other queries, which stay on
      // ViewRestrictions.
      case ViewRestrictionsCounts
      // The startup backfill of permission-set links: bounded updates and the scans that find their work.
      case PermissionSetBackfill
    }

    sealed trait SparqlQuery {
      val sparql: String
      def timeout: SparqlTimeout = Standard
    }

    case class Ask(sparql: String, override val timeout: SparqlTimeout = SparqlTimeout.Standard) extends SparqlQuery

    case class Select(sparql: String, override val timeout: SparqlTimeout = SparqlTimeout.Standard) extends SparqlQuery
    object Select {
      def apply(sparql: SelectQuery): Select                         = Select(sparql.getQueryString)
      def apply(sparql: SelectQuery, timeout: SparqlTimeout): Select = Select(sparql.getQueryString, timeout)

      def gravsearch(sparql: String): Select  = Select(sparql, SparqlTimeout.Gravsearch)
      def search(sparql: String): Select      = Select(sparql, SparqlTimeout.Search)
      def searchProbe(sparql: String): Select = Select(sparql, SparqlTimeout.SearchProbe)
    }

    case class Construct(sparql: String, override val timeout: SparqlTimeout = SparqlTimeout.Standard)
        extends SparqlQuery
    object Construct {
      def apply(query: ConstructQuery): Construct = Construct(query.getQueryString)

      def gravsearch(query: ConstructQuery): Construct = Construct.gravsearch(query.getQueryString)
      def gravsearch(query: String): Construct         = Construct(query, SparqlTimeout.Gravsearch)
    }

    case class Update(sparql: String, override val timeout: SparqlTimeout = SparqlTimeout.Standard) extends SparqlQuery
    object Update {
      def apply(query: ModifyQuery): Update                         = Update(query.getQueryString)
      def apply(query: ModifyQuery, timeout: SparqlTimeout): Update = Update(query.getQueryString, timeout)
      def apply(query: InsertDataQuery): Update                     = Update(query.getQueryString)
    }

    /**
     * An uninspected SPARQL query to forward to the store, as submitted by a caller of the admin passthrough.
     *
     * @param sparql         the query text, forwarded byte-for-byte.
     * @param accept         the caller's `Accept` header, forwarded unchanged; `None` leaves content negotiation to
     *                       the store's default.
     * @param protocolParams the SPARQL-protocol dataset parameters (`default-graph-uri`, `named-graph-uri`), already
     *                       filtered to that pair by the caller. A parameter may repeat, hence the `Seq` values.
     */
    final case class RawSparqlRequest(
      sparql: String,
      accept: Option[String],
      protocolParams: Map[String, Seq[String]],
    )

    /**
     * A store response captured as data so it can be relayed verbatim.
     *
     * `body` is an `Array[Byte]`, which is what the tapir output the passthrough relays through ultimately needs. Any
     * other collection type would be copied into an array at that boundary while the original is still reachable, so
     * peak heap for a call would be twice the configured response ceiling rather than once -- the ceiling is what
     * sizes this surface's memory budget, so that factor is worth the array.
     *
     * `equals` and `hashCode` are therefore written out: a case class with an array field compares that field by
     * reference, which would make an assertion over two responses pass or fail for the wrong reason.
     *
     * @param status      the store's HTTP status. Typed as [[sttp.model.StatusCode]] because that is what the tapir
     *                    output expects, and because building it once at the boundary is where an out-of-range value
     *                    can still be rejected rather than throwing later.
     * @param contentType the store's `Content-Type`, or `None` if it sent none.
     * @param body        the response body bytes, unmodified.
     */
    final case class RawSparqlResponse(
      status: StatusCode,
      contentType: Option[String],
      body: Array[Byte],
    ) {
      override def equals(other: Any): Boolean = other match {
        case that: RawSparqlResponse =>
          status == that.status && contentType == that.contentType && Arrays.equals(body, that.body)
        case _ => false
      }

      override def hashCode(): Int = (status, contentType, Arrays.hashCode(body)).hashCode()
    }
  }
}
