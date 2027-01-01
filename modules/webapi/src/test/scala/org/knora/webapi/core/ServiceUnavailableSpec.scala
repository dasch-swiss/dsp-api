/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.core

import org.junit.runner.RunWith
import sttp.client4.SttpClientException
import sttp.client4.UriContext
import sttp.client4.basicRequest
import sttp.tapir.AnyEndpoint
import sttp.tapir.EndpointOutput
import sttp.tapir.server.ziohttp.ZioHttpInterpreter
import sttp.tapir.ztapir.*
import zio.*
import zio.http.Request
import zio.http.Response
import zio.http.URL
import zio.json.DecoderOps
import zio.json.ast.Json
import zio.telemetry.opentelemetry.OpenTelemetry
import zio.telemetry.opentelemetry.context.ContextStorage
import zio.test.*

import java.net.ConnectException
import java.net.http.HttpConnectTimeoutException
import java.net.http.HttpTimeoutException

import dsp.errors.ApplicationLockException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.api.admin.SparqlPassthroughEndpoints
import org.knora.webapi.slice.api.management.ManagementEndpoints
import org.knora.webapi.slice.api.v2.search.SearchEndpoints
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.search.SearchTimeoutException
import org.knora.webapi.store.triplestore.errors.SparqlPassthroughOverloadedException
import org.knora.webapi.store.triplestore.errors.SparqlPassthroughTimedOutException
import org.knora.webapi.store.triplestore.errors.SparqlStoreUnavailableException
import org.knora.webapi.store.triplestore.errors.TriplestoreConnectionException
import org.knora.webapi.store.triplestore.errors.TriplestoreTimeoutException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

/**
 * Which `503`s tell a client to retry. A request whose triplestore call lost its connection gets `Retry-After` but not
 * `DSP-Not-Processed`, as a typed failure and as a defect; the API's other `503`s carry neither header, so a client
 * does not mistake them for a deploy.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class ServiceUnavailableSpec extends ZIOSpecDefault {

  // Endpoint definitions only: neither the authenticator nor the authorization service is called.
  private val baseEndpoints = BaseEndpoints(null, null)

  private val sttpRequest = basicRequest.get(uri"http://localhost:3030/dsp-repo/query")

  private val refused = TriplestoreConnectionException(
    "Failed to connect to triplestore",
    Some(new SttpClientException.ConnectException(sttpRequest, new ConnectException("Connection refused"))),
  )
  private val connectTimeout = TriplestoreTimeoutException(
    "The triplestore took too long",
    new SttpClientException.TimeoutException(sttpRequest, new HttpConnectTimeoutException("connect timed out")),
  )
  private val readTimeout = TriplestoreTimeoutException(
    "The triplestore took too long",
    new SttpClientException.TimeoutException(sttpRequest, new HttpTimeoutException("request timed out")),
  )

  private val notSent     = TriplestoreWriteNotSentException(requestSentWrite = false)
  private val partlySent  = TriplestoreWriteNotSentException(requestSentWrite = true)
  private val locked      = ApplicationLockException("No lock on http://localhost:3030/iri", requestSentWrite = false)
  private val lockedLater = ApplicationLockException("No lock on http://localhost:3030/iri", requestSentWrite = true)
  private val unknown     = TriplestoreWriteOutcomeUnknownException()

  private def writeFailures = List(
    ("not-sent", notSent, 503, true, true, "service_unavailable"),
    ("locked", locked, 503, true, true, "service_unavailable"),
    ("partly-sent", partlySent, 503, true, false, "write_outcome_unknown"),
    ("locked-later", lockedLater, 503, true, false, "write_outcome_unknown"),
    ("unknown", unknown, 504, false, false, "write_outcome_unknown"),
  )

  private def failingWith(path: String, logic: IO[Throwable, Nothing]) =
    baseEndpoints.publicPolicyEndpoint("test").get.in(path).out(stringBody).zServerLogic[Any](_ => logic)

  private val routes = ZIO.serviceWith[ContextStorage] { ctxStore =>
    ZioHttpInterpreter(DspApiServer.serverOptions(ctxStore)).toHttp(
      List(
        failingWith("typed-refused", ZIO.fail(refused)),
        failingWith("typed-connect-timeout", ZIO.fail(connectTimeout)),
        failingWith("typed-read-timeout", ZIO.fail(readTimeout)),
        failingWith("defect-refused", ZIO.die(refused)),
        failingWith("defect-wrapped", ZIO.die(new RuntimeException("while loading the ontology", refused))),
        failingWith("defect-read-timeout", ZIO.die(readTimeout)),
      ) ++ writeFailures.flatMap { case (name, failure, _, _, _, _) =>
        List(
          failingWith(s"typed-$name", ZIO.fail(failure)),
          failingWith(s"defect-$name", ZIO.die(failure)),
          failingWith(s"wrapped-$name", ZIO.die(new RuntimeException("INSERT DATA", failure))),
        )
      },
    )
  }

  private def get(path: String): ZIO[ContextStorage, Nothing, Response] =
    ZIO.scoped(routes.flatMap(_.runZIO(Request.get(URL.decode(s"/$path").toOption.get))))

  private def header(response: Response, name: String): Option[String] =
    response.headers.collectFirst { case h if h.headerName.equalsIgnoreCase(name) => h.renderedValue }

  private def isConnectionLost(response: Response) =
    response.status.code == 503 && header(response, "Retry-After").contains("5") &&
      header(response, "DSP-Not-Processed").isEmpty

  /** The variant of an endpoint's error output that answers `failure`. */
  private def variantFor(endpoint: AnyEndpoint, failure: Throwable): Option[EndpointOutput[?]] =
    endpoint.errorOutput match {
      case oneOf: EndpointOutput.OneOf[?, ?] => oneOf.variants.find(_.appliesTo(failure)).map(_.output)
      case _                                 => None
    }

  private def declaresRetryHeaders(output: EndpointOutput[?]): Boolean = {
    val shown = output.show
    shown.contains("Retry-After") || shown.contains("DSP-Not-Processed")
  }

  private val connectionLost = suite("a request whose triplestore connection was lost")(
    test("is answered 503 with Retry-After and without DSP-Not-Processed, as a typed failure") {
      for {
        typed   <- get("typed-refused")
        timeout <- get("typed-connect-timeout")
      } yield assertTrue(isConnectionLost(typed), isConnectionLost(timeout))
    },
    test("is answered the same way as a defect, also when the failure is wrapped") {
      for {
        defect  <- get("defect-refused")
        wrapped <- get("defect-wrapped")
        body    <- defect.body.asString.orDie
      } yield assertTrue(
        isConnectionLost(defect),
        isConnectionLost(wrapped),
        body.contains(BaseEndpoints.triplestoreConnectionLostMessage),
        !body.contains("localhost:3030"),
      )
    },
    test("is not this answer when the triplestore was reached but timed out reading") {
      for {
        typed  <- get("typed-read-timeout")
        defect <- get("defect-read-timeout")
      } yield assertTrue(
        typed.status.code == 500,
        defect.status.code == 500,
        header(typed, "Retry-After").isEmpty,
        header(defect, "Retry-After").isEmpty,
      )
    },
    test("is declared with Retry-After on the shared error outputs") {
      // An endpoint that prepends its own variants, so its error output is one flat oneOf holding the shared ones too.
      val search = new SearchEndpoints(baseEndpoints).postGravsearch.endpoint
      assertTrue(variantFor(search, refused).exists(declaresRetryHeaders))
    },
  ).provideLayer(OpenTelemetry.contextZIO)

  private val writeAnswers = suite("a write that was not sent, or whose outcome is unknown, is answered")(
    writeFailures.map { case (name, _, status, retryAfter, notProcessed, code) =>
      test(s"with $status and the headers and code of '$name', typed, as a defect and wrapped") {
        ZIO
          .foreach(List("typed", "defect", "wrapped"))(kind => get(s"$kind-$name"))
          .flatMap(responses => ZIO.foreach(responses)(r => r.body.asString.orDie.map(r -> _)))
          .map { answers =>
            assertTrue(answers.forall { (response, body) =>
              response.status.code == status &&
              header(response, "Retry-After") == Option.when(retryAfter)("5") &&
              header(response, "DSP-Not-Processed") == Option.when(notProcessed)("true") &&
              body.fromJson[Json.Obj].exists { json =>
                val error = json.get("errors").flatMap(_.asArray).flatMap(_.headOption).flatMap(_.asObject)
                json.get("message").exists(m => error.flatMap(_.get("message")).contains(m)) &&
                error.flatMap(_.get("code")).contains(Json.Str(code))
              } &&
              !body.contains("localhost") && !body.contains("INSERT")
            })
          }
      }
    }*,
  ).provideLayer(OpenTelemetry.contextZIO)

  private val otherServiceUnavailable = suite("the API's other 503s carry neither Retry-After nor DSP-Not-Processed")(
    test("a search that hit its time limit") {
      val search = new SearchEndpoints(baseEndpoints)
      val routes = List(search.getFullTextSearch.endpoint, search.postGravsearch.endpoint)
      assertTrue(
        routes.forall(variantFor(_, SearchTimeoutException()).exists(o => o.show.contains("503"))),
        routes.forall(variantFor(_, SearchTimeoutException()).exists(o => !declaresRetryHeaders(o))),
      )
    },
    test("the SPARQL passthrough while the store is unavailable, saturated or timed out") {
      val unavailable = List(
        SparqlStoreUnavailableException.make,
        SparqlPassthroughOverloadedException.make(1),
        SparqlPassthroughTimedOutException.make(1),
      )
      val variants = SparqlPassthroughEndpoints.errorVariants.collect {
        case (failure, variant) if unavailable.exists(_.getClass == failure.getClass) => variant.output
      }
      assertTrue(variants.size == unavailable.size, variants.forall(!declaresRetryHeaders(_)))
    },
    test("/health while the API is starting") {
      val health = ManagementEndpoints(baseEndpoints).getHealth
      assertTrue(!declaresRetryHeaders(health.output))
    },
  )

  val spec: Spec[Any, Any] = suite("503 answers")(connectionLost, writeAnswers, otherServiceUnavailable)
}
