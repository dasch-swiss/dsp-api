/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.impl

import org.apache.commons.lang3.StringUtils
import sttp.capabilities.Effect
import sttp.capabilities.zio.ZioStreams
import sttp.client4.*
import sttp.client4.httpclient.zio.HttpClientZioBackend
import sttp.model.HeaderNames
import zio.*
import zio.json.*
import zio.json.ast.Json
import zio.json.ast.JsonCursor
import zio.metrics.Metric
import zio.nio.file.Path as NioPath
import zio.stream.ZSink
import zio.stream.ZStream
import zio.telemetry.opentelemetry.tracing.Tracing

import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption.*
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import scala.concurrent.duration.FiniteDuration
import scala.io.Source

import dsp.errors.*
import org.knora.sparqlbuilder.Iri
import org.knora.sparqlbuilder.sparql
import org.knora.webapi.*
import org.knora.webapi.config.SparqlPassthroughConfig
import org.knora.webapi.config.Triplestore
import org.knora.webapi.messages.store.triplestoremessages.*
import org.knora.webapi.messages.store.triplestoremessages.FusekiJsonProtocol.fusekiServerFormat
import org.knora.webapi.messages.store.triplestoremessages.SparqlResultProtocol.*
import org.knora.webapi.messages.util.rdf.*
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.infrastructure.TracingHttpClient
import org.knora.webapi.store.triplestore.api.FusekiAvailability
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.*
import org.knora.webapi.store.triplestore.defaults.DefaultRdfData
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus.Available
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus.NotInitialized
import org.knora.webapi.store.triplestore.domain.TriplestoreStatus.Unavailable
import org.knora.webapi.store.triplestore.errors.*
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue.Limits
import org.knora.webapi.store.triplestore.upgrade.GraphsForMigration
import org.knora.webapi.store.triplestore.upgrade.MigrateAllGraphs
import org.knora.webapi.store.triplestore.upgrade.MigrateSpecificGraphs

case class TriplestoreServiceLive(
  triplestoreConfig: Triplestore,
  backend: StreamBackend[Task, ZioStreams],
  fusekiAvailability: FusekiAvailability,
  probeBackend: TriplestoreServiceLive.ProbeBackend,
  writeQueue: TriplestoreWriteQueue,
) extends TriplestoreService
    with FusekiTriplestore {

  private val targetHostUri = {
    val proto = if (triplestoreConfig.useHttps) "https" else "http"
    uri"$proto://${triplestoreConfig.host}:${triplestoreConfig.fuseki.port}"
  }

  // NOTE: possibly quickRequest might be used instead of basicRequest (no Either)
  private val authenticatedRequest: PartialRequest[Either[String, String]] =
    basicRequest.auth.basic(triplestoreConfig.fuseki.username, triplestoreConfig.fuseki.password)

  private val requestTimer =
    Metric.timer(
      "fuseki_request_duration",
      ChronoUnit.MILLIS,
      // 7 buckets for upper bounds: 10 ms, 100 ms, 1s, 10s, 100s, 1000s
      Chunk.iterate(10.0, 6)(_ * 10),
    )

  private def processError(sparql: String, response: String): IO[TriplestoreException, Nothing] =
    if (response.contains("##  Query cancelled due to timeout during execution")) {
      val msg: String = "Triplestore timed out while sending a response, after sending statuscode 200."
      ZIO.logError(msg) *> ZIO.fail(TriplestoreTimeoutException(msg))
    } else {
      val delimiter: String = "\n" + StringUtils.repeat('=', 80) + "\n"
      val msg               =
        s"Couldn't parse response from triplestore:$delimiter$response${delimiter}in response to SPARQL query:$delimiter$sparql"
      ZIO.logError(msg) *> ZIO.fail(TriplestoreResponseException("Couldn't parse Turtle from triplestore"))
    }

  /**
   * Given a SPARQL SELECT query string, runs the query, returning the result as a [[SparqlSelectResult]].
   *
   * @param query          the SPARQL SELECT query string.
   * @return a [[SparqlSelectResult]].
   */
  override def query(query: Select): Task[SparqlSelectResult] =
    executeSparqlQuery(query).flatMap { resultStr =>
      ZIO
        .fromEither(resultStr.fromJson[SparqlSelectResult])
        .orElse(processError(query.sparql, resultStr))
    }

  /**
   * Given a SPARQL CONSTRUCT query string, runs the query, returning the result as a [[SparqlConstructResponse]].
   *
   * @param query The SPARQL [[Construct]] query.
   * @return a [[SparqlConstructResponse]]
   */
  override def query(query: Construct): Task[SparqlConstructResponse] =
    for {
      turtleStr <- executeSparqlQuery(query, mimeTypeTextTurtle)
      rdfModel  <- ZIO
                    .attempt(RdfModel.fromTurtle(turtleStr))
                    .orElse(processError(query.sparql, turtleStr))
    } yield SparqlConstructResponse.make(rdfModel)

  override def queryRdf(sparql: Construct): Task[String] = executeSparqlQuery(sparql, mimeTypeTextTurtle)

  /**
   * Given a SPARQL CONSTRUCT query string, runs the query, saving the result in a file.
   *
   * @param query       the SPARQL CONSTRUCT query string.
   * @param graphIri     the named graph IRI to be used in the output file.
   * @param outputFile   the output file.
   * @param outputFormat the output file format.
   * @return a [[Unit]].
   */
  override def queryToFile(
    query: Construct,
    graphIri: InternalIri,
    outputFile: zio.nio.file.Path,
    outputFormat: QuadFormat,
  ): Task[Unit] = {
    val timeout = triplestoreConfig.queryTimeout
    val params  = Map(("query", query.sparql), ("timeout", timeout.toSeconds.toString))
    val request = authenticatedRequest
      .post(targetHostUri.addPath(paths.query))
      .readTimeout(FiniteDuration(1, TimeUnit.HOURS))
      .header("Accept", mimeTypeTextTurtle)
      .body(params)
      .response(
        asStream(ZioStreams)(stream =>
          ZIO.scoped {
            stream.toInputStream.flatMap { is =>
              ZIO.attemptBlocking {
                RdfFormatUtil.turtleToQuadsFile(
                  RdfInputStreamSource(is),
                  graphIri.value,
                  outputFile.toFile.toPath,
                  outputFormat,
                )
              }
            }
          },
        ),
      )

    sendStreamingRequest(request, s"Triplestore query failed")
  }

  /**
   * Forwards a caller-supplied query to Fuseki's SPARQL protocol endpoint and returns the store's response as data.
   *
   * Deliberately bypasses [[doHttpRequest]], and therefore its `checkResponse`: that helper turns any non-2xx into a
   * dsp-api failure, which would surface a user's malformed SPARQL as a dsp-api `500` instead of the store's own
   * `400`. Here the store's status and body are the payload, so `asStreamAlways` is used rather than `asStream` --
   * the `Always` variant does not fold a 4xx into a `Left`.
   *
   * The error channel is reserved for failures that are the API's own, and all of them are storeless: a transport
   * failure, a response over the configured ceiling, an upstream credential rejection, or the overall deadline.
   */
  override def rawQuery(request: RawSparqlRequest): IO[SparqlPassthroughException, RawSparqlResponse] = {
    val config      = triplestoreConfig.sparqlPassthrough
    val sttpRequest = rawQueryRequest(request, config)
    // Bounds the whole store interaction, which Fuseki's `timeout` parameter does not: that parameter bounds query
    // execution, not result serialization, and sttp's readTimeout is per-read -- so a slow-drip response would
    // otherwise hold a fiber, a connection and up to maxResponseBytes indefinitely. Interruption here closes the
    // connection and discards the buffer. Nothing upstream of this can block: the concurrency backstop acquires its
    // permit without waiting, so this deadline is the total time a call can occupy resources.
    val deadline = config.timeout.plus(rawQueryDeadlineGrace)
    sttpRequest
      .send(backend)
      .foldZIO(mapRawQueryFailure(sttpRequest.uri.toString), toRawSparqlResponse)
      // The *configured* timeout is reported, not the deadline: the grace below is an internal implementation
      // detail, and naming it would tell a caller a limit no operator set.
      .timeoutFail(SparqlPassthroughTimedOutException.make(config.timeout.toSeconds))(deadline)
  }

  /** Grace added to the configured timeout so the store's own timeout response wins over the API-side deadline. */
  private val rawQueryDeadlineGrace: Duration = 15.seconds

  private def rawQueryRequest(request: RawSparqlRequest, config: SparqlPassthroughConfig) = {
    // The query travels in the request body, never as a URL parameter. A URL parameter would put the caller's SPARQL
    // text into the outbound client span's URL attribute and into Fuseki's own inbound access log, both outside this
    // surface's logging controls.
    val form: Seq[(String, String)] =
      Seq("query" -> request.sparql, "timeout" -> config.timeout.toSeconds.toString) ++
        request.protocolParams.toSeq.flatMap { case (name, values) => values.map(name -> _) }
    val withAccept = request.accept.fold(authenticatedRequest)(authenticatedRequest.header("Accept", _))
    withAccept
      .post(targetHostUri.addPath(paths.query))
      .readTimeout(FiniteDuration(config.timeout.toSeconds + 10, TimeUnit.SECONDS))
      .body(form*)
      .response(asStreamAlways(ZioStreams)(readCappedBody(_, config.maxResponseBytes)))
  }

  /**
   * Collects the response body, refusing to buffer more than `maxBytes`.
   *
   * `take(maxBytes + 1)` stops pulling one byte past the ceiling, so the breach is detected during the read and no
   * response byte is ever emitted to the client. Abandoning the remainder of the upstream stream is safe here: this
   * is the outbound response side, inside sttp's own scope for the connection.
   */
  private def readCappedBody(stream: ZStream[Any, Throwable, Byte], maxBytes: Int): Task[Array[Byte]] =
    stream.take(maxBytes.toLong + 1).runCollect.flatMap { bytes =>
      if (bytes.length > maxBytes) ZIO.fail(SparqlResponseTooLargeException.make(maxBytes))
      // Converted here, where the collected chunk is discarded immediately afterwards, rather than at the relay
      // boundary, where it would still be reachable and the copy would double this call's peak heap.
      else ZIO.succeed(bytes.toArray)
    }

  private def mapRawQueryFailure(storeUri: String)(error: Throwable): IO[SparqlPassthroughException, Nothing] =
    error match {
      case e: SparqlPassthroughException => ZIO.fail(e)
      case e                             =>
        // The store URI belongs here, in the server-side log, and nowhere near the caller's response or the span
        // status: the error handed back is storeless.
        fusekiAvailability.recordFailure(e).flatMap { alreadyDown =>
          val msg = s"SPARQL passthrough: request to $storeUri failed: ${e.getClass.getSimpleName}"
          if (alreadyDown) ZIO.logDebug(msg) else ZIO.logError(msg)
        } *> ZIO.fail(SparqlStoreUnavailableException.make)
    }

  private def toRawSparqlResponse(
    response: Response[Array[Byte]],
  ): IO[SparqlPassthroughException, RawSparqlResponse] =
    if (rawQueryUpstreamRejectedCodes.contains(response.code.code)) {
      ZIO.logError(
        s"SPARQL passthrough: the triplestore rejected this API's own credentials with ${response.code}; " +
          "check the configured triplestore username and password",
      ) *> ZIO.fail(SparqlUpstreamRejectedException.make)
    } else {
      // Only the status and Content-Type are relayed. Content-Length, Content-Encoding, Transfer-Encoding and
      // Connection are recomputed by zio-http, which may also re-compress, so relaying them would corrupt framing;
      // WWW-Authenticate would make a client prompt for database credentials; Set-Cookie and Server leak store
      // detail. Extracting exactly one header is what keeps that deny-list true by construction.
      ZIO.succeed(
        RawSparqlResponse(response.code, response.header(HeaderNames.ContentType), response.body),
      )
    }

  /**
   * Upstream statuses that are not relayed. They mean the API's own store credentials were refused -- typically
   * after a database password rotation -- so relaying them would present a server misconfiguration as the caller's
   * authentication failure and invite credential-confusion retries.
   */
  private val rawQueryUpstreamRejectedCodes: Set[Int] = Set(401, 403, 407)

  /**
   * Performs a SPARQL update operation.
   *
   * @param query the SPARQL [[Update]] query.
   * @return [[Unit]].
   */
  override def query(query: Update): Task[Unit] = {
    val limits = query.timeout match {
      case SparqlTimeout.Maintenance => Limits(Triplestore.bulkWriteLimit, Some(triplestoreConfig.maintenanceTimeout))
      case _                         => Limits(triplestoreConfig.writeQueueTimeout, Some(triplestoreConfig.writeTimeout))
    }
    val request = authenticatedRequest
      .post(targetHostUri.addPath(paths.update))
      .body(query.sparql)
      .contentType(mimeTypeApplicationSparqlUpdate)

    submitWrite(limits, request)(r => trackQueryDuration(query, doHttpRequest(r)).unit)
  }

  private val bulkWriteLimits: Limits = Limits(Triplestore.bulkWriteLimit, Some(Triplestore.bulkWriteLimit))

  private def submitWrite[R <: RequestBuilder[R], A](limits: Limits, request: R)(send: R => Task[A]): Task[A] =
    writeQueue.submit(limits)(send(request.readTimeout(Triplestore.bulkWriteLimit.plus(5.minutes).asFiniteDuration)))

  /**
   * Performs a SPARQL ASK query.
   *
   * @param query the SPARQL [[Ask]] query.
   * @return a [[Boolean]].
   */
  override def query(query: Ask): Task[Boolean] =
    for {
      resultString <- executeSparqlQuery(query)
      _            <- ZIO.logTrace(s"sparqlHttpAsk - resultString: $resultString")
      result       <-
        ZIO
          .fromEither(for {
            obj     <- resultString.fromJson[Json.Obj]
            boolean <- obj.get("boolean").toRight("Missing \"boolean\" key.")
            result  <- boolean.asBoolean.toRight("Boolean value expected.")
          } yield result)
          .mapError(Throwable(_))
    } yield result

  /**
   * Resets the content of the triplestore with the data supplied with the request.
   * First performs `dropAllTriplestoreContent` and afterwards `insertDataIntoTriplestore`.
   *
   * @param rdfDataObjects a sequence of paths and graph names referencing data that needs to be inserted.
   * @param prependDefaults denotes if the rdfDataObjects list should be prepended with a default set. Default is `true`.
   */
  def resetTripleStoreContent(
    rdfDataObjects: List[RdfDataObject],
    prependDefaults: Boolean,
  ): Task[Unit] =
    for {
      _ <- ZIO.logDebug("resetTripleStoreContent")
      _ <- dropDataGraphByGraph()
      _ <- insertDataIntoTriplestore(rdfDataObjects, prependDefaults)
    } yield ()

  /**
   * Drops all triplestore data graph by graph using "DROP GRAPH" SPARQL query.
   */
  def dropDataGraphByGraph(): Task[Unit] =
    for {
      _      <- ZIO.logInfo("==>> Drop All Data Start")
      graphs <- getAllGraphs
      _      <- ZIO.logInfo(s"Number of graphs found: ${graphs.length}")
      _      <- ZIO.foreachDiscard(graphs)(dropGraph)
      _      <- ZIO.logInfo("==>> Drop All Data End")
    } yield ()

  override def dropGraph(graphName: String): Task[Unit] =
    ZIO.logInfo(s"==>> Dropping graph: $graphName") *>
      ZIO
        .attempt(Iri.unsafeFrom(graphName))
        .flatMap(graph => query(Update(sparql"DROP GRAPH $graph".render))) *>
      ZIO.logDebug("Graph dropped")

  /**
   * Gets all graphs stored in the triplestore.
   *
   * @return All graphs stored in the triplestore as a [[Seq[String]]
   */
  private def getAllGraphs: Task[Seq[String]] =
    for {
      res     <- query(Select(sparql"SELECT ?g WHERE { GRAPH ?g { ?s ?p ?o } } GROUP BY ?g".render))
      bindings = res.results.bindings
      graphs   = bindings.map(_.rowMap("g"))
    } yield graphs

  /**
   * Inserts the data referenced inside the `rdfDataObjects` by appending it to a default set of `rdfDataObjects`
   * based on the list defined in `application.conf` under the `app.triplestore.default-rdf-data` key.
   *
   * @param rdfDataObjects  a sequence of paths and graph names referencing data that needs to be inserted.
   * @param prependDefaults denotes if the rdfDataObjects list should be prepended with a default set. Default is `true`.
   * @return [[Unit]]
   */
  override def insertDataIntoTriplestore(
    rdfDataObjects: List[RdfDataObject],
    prependDefaults: Boolean,
  ): Task[Unit] =
    for {
      _      <- ZIO.logDebug("==>> Loading Data Start")
      objects = DefaultRdfData.data.toList.filter(_ => prependDefaults) ++ rdfDataObjects
      _      <- ZIO.foreachDiscard(objects.toSet)(insertObjectIntoTriplestore)
      _      <- ZIO.logDebug("==>> Loading Data End")
    } yield ()

  /**
   * Insert the RdfDataObject into the triplestore from either a relative ../$path or through a resource.
   */
  private def insertObjectIntoTriplestore(rdfDataObject: RdfDataObject): Task[Unit] =
    for {
      graphName <- ZIO
                     .fail(TriplestoreUnsupportedFeatureException("Requests to the default graph are not supported"))
                     .when(rdfDataObject.name.toLowerCase == "default")
                     .as(rdfDataObject.name)
      rdfContents <- ZIO
                       .readFile(Paths.get("..", rdfDataObject.path))
                       .orElse(ZIO.readFile(Paths.get(rdfDataObject.path)))
                       .orElse(ZIO.readFile(Paths.get("../..", rdfDataObject.path)))
                       .orElse(ZIO.readFile(Paths.get("../../..", rdfDataObject.path)))
                       .orElse(ZIO.attemptBlocking(Source.fromResource(rdfDataObject.path).mkString))
      request = authenticatedRequest
                  .post(targetHostUri.addPath(paths.data).addParam("graph", graphName))
                  .body(rdfContents)
                  .contentType(mimeTypeTextTurtle)
      _ <- ZIO.logDebug(s"INSERT: ${request.uri}")
      _ <- submitWrite(bulkWriteLimits, request)(doHttpRequest(_).map(_.body).flatMap(ensuringBody))
    } yield ()

  /**
   * Checks the Fuseki triplestore if it is available and configured correctly. If it is not
   * configured, tries to automatically configure (initialize) the required dataset.
   */
  def checkTriplestore(): Task[TriplestoreStatus] =
    ZIO
      .ifZIO(checkTriplestoreInitialized())(
        ZIO.succeed(Available),
        ZIO.succeed(NotInitialized(s"Dataset ${fusekiConfig.repositoryName} not found in triplestore.")),
      )
      .catchAll(ex => ZIO.succeed(Unavailable(s"Triplestore not available: ${ex.getMessage}")))

  // A fixed, not-sampled trace parent: Fuseki's OpenTelemetry agent samples by parent, so it records no span for the
  // probe either.
  override def probeConnection(): Task[Unit] =
    basicRequest
      .get(targetHostUri.addPath(paths.ping))
      .header("traceparent", "00-0000000000000000000000000000d5a1-000000000000d5a1-00")
      .response(ignore)
      .send(probeBackend.backend)
      .unit

  /**
   * Call an endpoint that returns all datasets and check if our required dataset is present.
   */
  private def checkTriplestoreInitialized(): Task[Boolean] =
    for {
      response <- doHttpRequest(
                    authenticatedRequest
                      .get(targetHostUri.addPath(paths.checkServer))
                      .header("Accept", mimeTypeApplicationJson),
                  )
      fusekiServer <- ZIO.fromEither(response.body.toOption.getOrElse("").fromJson[FusekiServer]).mapError(Throwable(_))
    } yield fusekiServer.datasets.exists(ds => ds.dsName == s"/${fusekiConfig.repositoryName}" && ds.dsState)

  override def compact(): Task[Boolean] = {
    val request = authenticatedRequest.post(targetHostUri.addPath(paths.compact).addParam("deleteOld", "true"))
    ZIO
      .when(fusekiConfig.allowCompaction)(
        submitWrite(Limits(Triplestore.bulkWriteLimit, None), request)(runCompaction),
      )
      .map(_.isDefined)
  }

  private def runCompaction(request: Request[Either[String, String]]): Task[Unit] =
    for {
      _      <- ZIO.logInfo("Starting compaction")
      body   <- doHttpRequest(request)
      json   <- ZIO.fromEither(body.body.merge.fromJson[Json]).mapError(new RuntimeException(_))
      cursor  = JsonCursor.field("taskId").isString
      taskId <- ZIO.fromEither(json.get(cursor)).mapBoth(new RuntimeException(_), _.value)
      _      <- ZIO.logInfo(s"Awaiting compaction task: $taskId")
      _      <- awaitFinished(taskId, failingSince = None)
      _      <- ZIO.logInfo("Compaction finished.")
    } yield ()

  private def awaitFinished(taskId: String, failingSince: Option[Instant]): Task[Unit] =
    isFinished(taskId).either.zip(Clock.instant).flatMap {
      case (Right(true), _)                => ZIO.unit
      case (Right(false), _)               => ZIO.sleep(20.seconds) *> awaitFinished(taskId, failingSince = None)
      case (Left(_: NotFoundException), _) =>
        giveUpCompaction(s"The triplestore no longer knows the compaction task $taskId")
      case (Left(e), now) =>
        val since = failingSince.getOrElse(now)
        if (!now.isBefore(since.plus(Triplestore.bulkWriteLimit)))
          giveUpCompaction(s"The compaction task $taskId could not be checked since $since: ${e.getMessage}")
        else
          ZIO.logWarning(s"Could not check compaction task $taskId, trying again: ${e.getMessage}") *>
            ZIO.sleep(20.seconds) *> awaitFinished(taskId, Some(since))
    }

  private def giveUpCompaction(reason: String): Task[Nothing] =
    ZIO.logError(reason) *> ZIO.fail(TriplestoreResponseException(reason))

  private def isFinished(taskId: String): Task[Boolean] =
    for {
      _    <- ZIO.logDebug(s"Checking compaction task: $taskId")
      body <- doHttpRequest(authenticatedRequest.get(targetHostUri.addPath(paths.tasks).addPath(taskId)))
      json <- ZIO.fromEither(body.body.merge.fromJson[Json]).mapError(new RuntimeException(_))
    } yield json.get(JsonCursor.field("finished").isString).isRight

  /**
   * Requests the contents of a named graph, saving the response in a file.
   *
   * @param graphIri             the IRI of the named graph.
   * @param outputFile           the file to be written.
   * @param outputFormat         the output file format.
   * @return a string containing the contents of the graph in N-Quads format.
   */
  override def downloadGraph(
    graphIri: InternalIri,
    outputFile: zio.nio.file.Path,
    outputFormat: QuadFormat,
  ): Task[Unit] = {
    val request = authenticatedRequest
      .get(targetHostUri.addPath(paths.get).addParam("graph", s"${graphIri.value}"))
      .readTimeout(FiniteDuration(1, TimeUnit.HOURS))
      .header("Accept", mimeTypeTextTurtle)
      .response(
        asStream(ZioStreams)(stream =>
          ZIO.scoped {
            stream.toInputStream.flatMap { is =>
              ZIO.attemptBlocking {
                RdfFormatUtil.turtleToQuadsFile(
                  RdfInputStreamSource(is),
                  graphIri.value,
                  outputFile.toFile.toPath,
                  outputFormat,
                  APPEND,
                )
              }
            }
          },
        ),
      )

    sendStreamingRequest(request, s"Triplestore returned error for graph '${graphIri.value}'")
  }

  private def resolveTimeout(query: SparqlQuery): Duration = query.timeout match {
    case SparqlTimeout.Standard    => triplestoreConfig.queryTimeout
    case SparqlTimeout.Maintenance => triplestoreConfig.maintenanceTimeout
    case SparqlTimeout.Gravsearch  => triplestoreConfig.gravsearchTimeout
    case SparqlTimeout.Search      => triplestoreConfig.searchTimeout
    // The probe reuses the search-timeout value; the distinct tier exists only for metric separation (PROBE).
    case SparqlTimeout.SearchProbe            => triplestoreConfig.searchTimeout
    case SparqlTimeout.ViewRestrictions       => triplestoreConfig.viewRestrictionsTimeout
    case SparqlTimeout.ViewRestrictionsCounts => triplestoreConfig.viewRestrictionsCountTimeout
  }

  private def executeSparqlQuery(
    query: SparqlQuery,
    acceptMimeType: String = mimeTypeApplicationSparqlResultsJson,
  ): Task[String] = {
    val timeout: Duration = resolveTimeout(query)

    val params      = Map(("query", query.sparql), ("timeout", timeout.toSeconds.toString))
    val uri         = targetHostUri.addPath(paths.query)
    val readTimeout = FiniteDuration(timeout.toSeconds + 10, TimeUnit.SECONDS)
    val request     = authenticatedRequest.post(uri).header("Accept", acceptMimeType).body(params).readTimeout(readTimeout)
    trackQueryDuration(query, doHttpRequest(request).map(_.body.merge))
  }

  private def trackQueryDuration[T](query: SparqlQuery, reqTask: Task[T]): Task[T] = {
    val trackingThreshold = fusekiConfig.queryLoggingThreshold
    for {
      startTime <- ZIO.succeed(java.lang.System.nanoTime())
      result    <- reqTask @@ requestTimer
                  .tagged("type", query.getClass.getSimpleName)
                  .tagged("isGravsearch", s"${query.timeout == SparqlTimeout.Gravsearch}")
                  .tagged("isMaintenance", s"${query.timeout == SparqlTimeout.Maintenance}")
                  // A third boolean rather than a replacement (D7): existing dashboards keep isGravsearch/
                  // isMaintenance. isSearch isolates the fulltext prequery/count on the 60s tier; the breadth
                  // probe (SparqlTimeout.SearchProbe) is deliberately isSearch=false so its cheap samples do not
                  // pollute the search-tier duration the regression watch depends on (DEV-6864).
                  .tagged("isSearch", s"${query.timeout == SparqlTimeout.Search}")
                  .trackDuration
      _ <- {
             val endTime  = java.lang.System.nanoTime()
             val duration = Duration.fromNanos(endTime - startTime)
             ZIO.when(!triplestoreConfig.isTestEnv && duration >= trackingThreshold) {
               ZIO.logDebug(
                 s"Fuseki request took $duration, which is longer than $trackingThreshold, timeout=${query.timeout}\n ${query.sparql}",
               )
             }
           }.ignore
    } yield result
  }

  /**
   * Dumps the whole repository or only specific graphs in N-Quads format, saving the response in a file.
   *
   * @param outputFile  The path to the output file.
   * @param graphs      Specify which graphs are to be dumped.
   * @return [[Unit]]   Or fails if the export was not successful.
   */
  override def downloadRepository(outputFile: Path, graphs: GraphsForMigration): Task[Unit] =
    graphs match {
      case MigrateAllGraphs =>
        val request = authenticatedRequest
          .get(targetHostUri.addPath(paths.repository))
          .readTimeout(FiniteDuration(1, TimeUnit.HOURS))
          .header("Accept", mimeTypeApplicationNQuads)
          .response(asStream(ZioStreams)(_.run(ZSink.fromFile(outputFile.toFile))))

        sendStreamingRequest(request, "Triplestore repository download failed")
      case MigrateSpecificGraphs(graphIris) =>
        ZIO.foreach(graphIris)(downloadGraph(_, NioPath.fromJava(outputFile), NQuads)).unit
    }

  private def sendStreamingRequest[T](
    request: StreamRequest[Either[String, T], ZioStreams & Effect[Task]],
    context: String,
  ): Task[Unit] =
    request
      .send(backend)
      .catchSome {
        case e: SttpClientException.TimeoutException =>
          val msg = s"$context: triplestore timeout"
          failed(TriplestoreTimeoutException(msg, e), msg)
        case e: Exception =>
          val msg = s"$context: failed to connect to triplestore"
          failed(TriplestoreConnectionException(msg, Some(e)), msg)
      }
      .flatMap { response =>
        response.body match {
          case Right(_)    => ZIO.unit
          case Left(error) =>
            val msg = s"$context (HTTP ${response.code}): $error"
            response.code.code match {
              case 503 if error.contains("Query timed out") => ZIO.fail(TriplestoreTimeoutException(msg))
              case _                                        => ZIO.fail(TriplestoreResponseException(msg))
            }
        }
      }

  private def ensuringBody(body: Either[String, String]): Task[String] =
    ZIO
      .fromOption(body.toOption)
      .orElseFail(TriplestoreResponseException("Triplestore returned no content for for repository dump"))

  /**
   * Uploads repository content from an N-Quads file.
   *
   * @param inputFile an N-Quads file containing the content to be uploaded to the repository.
   */
  override def uploadRepository(inputFile: Path): Task[Unit] =
    ZIO
      .readFile(inputFile)
      .map(
        authenticatedRequest
          .post(targetHostUri.addPath(paths.repository))
          .contentType(mimeTypeApplicationNQuads, "UTF-8")
          .body(_),
      )
      .flatMap(submitWrite(bulkWriteLimits, _)(doHttpRequest))
      .unit

  override def uploadNQuads(stream: ZStream[Any, Throwable, Byte]): Task[Unit] = {
    val request = authenticatedRequest
      .post(targetHostUri.addPath(paths.data))
      .contentType(mimeTypeApplicationNQuads, "UTF-8")
      .streamBody(ZioStreams)(stream)

    submitWrite(bulkWriteLimits, request)(
      _.send(backend).catchSome {
        case e: SttpClientException.TimeoutException =>
          val msg = "The triplestore took too long to process the NQuads upload."
          failed(TriplestoreTimeoutException(msg, e), msg)
        case e: Exception =>
          val msg = s"Failed to connect to triplestore during NQuads upload: ${request.uri.toString}"
          failed(TriplestoreConnectionException(msg, Some(e)), msg)
      }.flatMap { response =>
        ZIO
          .unless(response.code.isSuccess) {
            ZIO.fail(TriplestoreResponseException(s"Triplestore responded with HTTP code ${response.code}"))
          }
          .unit
      },
    )
  }

  /** While Fuseki is known to be down, its connection failures (one per probe and request) are logged at debug. */
  private def failed(error: TriplestoreException, logMessage: String): IO[TriplestoreException, Nothing] =
    fusekiAvailability.recordFailure(error).flatMap { alreadyDown =>
      (if (alreadyDown) ZIO.logDebug(logMessage) else ZIO.logError(logMessage)) *> ZIO.fail(error)
    }

  private def doHttpRequest[T](
    request: Request[Either[String, String]],
  ): Task[Response[Either[String, String]]] = {
    def executeQuery(request: Request[Either[String, String]]): Task[Response[Either[String, String]]] = {
      request.send(backend).catchSome {
        // sttp maps a read timeout to SttpClientException.TimeoutException (a ReadException), never a bare
        // java.net.SocketTimeoutException, so matching the latter was dead code and a client read timeout fell
        // through to the connection-failure branch below and reached the client as a bare 500 (DEV-6864, Spike B).
        case timeout: SttpClientException.TimeoutException =>
          val message =
            "The triplestore took too long to process a request. This can happen because the triplestore needed too much time to search through the data that is currently in the triplestore. Query optimisation may help."
          val error = TriplestoreTimeoutException(message, timeout)
          failed(error, error.toString)
        case e: Exception =>
          val message = s"Failed to connect to triplestore: ${request.uri.toString}"
          val error   = TriplestoreConnectionException(message, Some(e))
          failed(error, error.toString)
      }
    } <* ZIO.logTrace(s"Executing Query: $request")

    def checkResponse(response: Response[Either[String, String]]): Task[Unit] =
      ZIO
        .unless(response.code.isSuccess) {
          val statusResponseMsg = s"Triplestore responded with HTTP code ${response.code}"

          (response.code.code, response.body.merge) match {
            case (404, _) =>
              ZIO.fail(NotFoundException.notFound)
            // Jena/Fuseki reports invalid Lucene text-search input either as a parse-time
            // error (HTTP 400) for top-level text:query usage, or as an evaluation-time
            // TextIndexParseException (HTTP 500) when the same query is embedded in a
            // sub-select/OPTIONAL. Both indicate bad user input, not a triplestore fault.
            case (400 | 500, response) if response.contains("Text search parse error") =>
              ZIO.fail(BadRequestException(s"$response"))
            case (503, response) if response.contains("Query timed out") =>
              ZIO.fail(TriplestoreTimeoutException(s"$statusResponseMsg: $response"))
            case _ =>
              ZIO.fail(TriplestoreResponseException(statusResponseMsg))
          }
        }
        .unit

    for {
      response <- executeQuery(request)
      _        <- checkResponse(response)
    } yield response
  }
}

object TriplestoreServiceLive {

  /** The HTTP client of [[TriplestoreServiceLive.probeConnection]]: untraced, with a connect timeout of its own. */
  final case class ProbeBackend(backend: StreamBackend[Task, ZioStreams])

  object ProbeBackend {
    val layer: ULayer[ProbeBackend] = ZLayer.scoped(
      HttpClientZioBackend
        .scoped(BackendOptions.Default.connectionTimeout(FusekiAvailability.probeConnectTimeout.asFiniteDuration))
        .map(ProbeBackend(_))
        .orDie,
    )
  }

  val layer: URLayer[Triplestore & Tracing & FusekiAvailability, TriplestoreService] =
    (TracingHttpClient.layer(
      FiniteDuration(1, TimeUnit.MINUTES),
    ) ++ ProbeBackend.layer ++ TriplestoreWriteQueue.layer) >>>
      ZLayer.derive[TriplestoreServiceLive]
}
