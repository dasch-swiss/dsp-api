/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.core

import org.junit.runner.RunWith
import sttp.capabilities.zio.ZioStreams
import sttp.tapir.CodecFormat
import sttp.tapir.EndpointInput
import sttp.tapir.Schema
import sttp.tapir.server.ziohttp.ZioHttpInterpreter
import sttp.tapir.ztapir.*
import zio.*
import zio.http.Server
import zio.telemetry.opentelemetry.OpenTelemetry
import zio.telemetry.opentelemetry.context.ContextStorage
import zio.test.*

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.KnoraApi
import org.knora.webapi.config.ShutdownConfig
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.StubFuseki
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Select
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

/**
 * A real server, wired like the running one (server layer, gate layer, interceptor chain), is stopped by closing its
 * layer scope while requests run. Raw sockets, because `Connection: close` and keep-alive reuse are what is tested.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class RequestGateSpec extends ZIOSpecDefault {

  private final case class Resp(status: Int, headers: Map[String, String], body: String) {
    def header(name: String): Option[String] = headers.get(name.toLowerCase)
    def isGateRefusal: Boolean               =
      status == 503 && header("Retry-After").contains("5") && header("DSP-Not-Processed").contains("true") &&
        header("Connection").contains("close") && body == RequestGate.refusalBody

    /** True if a credentialed browser page at `origin` may read `Retry-After` and `DSP-Not-Processed`. */
    def exposesRetryHeadersTo(origin: String): Boolean = {
      val exposed = header("Access-Control-Expose-Headers").toList.flatMap(_.split(",").map(_.trim))
      val allowed = header("Access-Control-Allow-Origin").contains(origin) &&
        header("Access-Control-Allow-Credentials").contains("true")
      allowed && exposed.contains("Retry-After") && exposed.contains("DSP-Not-Processed")
    }
  }

  /** One client connection; every call blocks, so callers wrap it in `attemptBlocking`. */
  private final class Conn(port: Int) {
    private val socket = new Socket("127.0.0.1", port)
    socket.setSoTimeout(10000)
    private val in  = socket.getInputStream
    private val out = socket.getOutputStream

    def send(method: String, path: String, headers: (String, String)*): Unit = {
      val hs = headers.map((k, v) => s"$k: $v\r\n").mkString
      out.write(s"$method $path HTTP/1.1\r\nHost: localhost\r\n$hs\r\n".getBytes(StandardCharsets.ISO_8859_1))
      out.flush()
    }

    def sendBodyBytes(n: Long): Unit = {
      val chunk = new Array[Byte](64 * 1024)
      var sent  = 0L
      while (sent < n) { out.write(chunk); sent += chunk.length }
      out.flush()
    }

    def read(): Resp = {
      val (statusLine, headers) = readHead(in)
      val length                = headers.get("content-length").fold(0)(_.toInt)
      val body                  = in.readNBytes(length)
      Resp(statusLine.split(" ")(1).toInt, headers, new String(body, StandardCharsets.UTF_8))
    }

    /** True if the server ends the connection before the read timeout; a reset counts as ended. */
    def closedByServer(): Boolean =
      try {
        val chunk = new Array[Byte](64 * 1024)
        while (in.read(chunk) >= 0) ()
        true
      } catch {
        case _: SocketTimeoutException => false
        case _: IOException            => true
      }

    def close(): Unit = socket.close()
  }

  private def readHead(in: InputStream): (String, Map[String, String]) = {
    val buf  = new ByteArrayOutputStream()
    var last = List.empty[Int]
    while (last != List('\n', '\r', '\n', '\r')) {
      val b = in.read()
      if (b < 0) throw new EOFException("connection closed before the response head")
      buf.write(b)
      last = (b :: last).take(4)
    }
    val lines   = new String(buf.toByteArray, StandardCharsets.ISO_8859_1).split("\r\n").toList
    val headers = lines.tail.flatMap { l =>
      l.split(":", 2) match {
        case Array(k, v) => Some(k.trim.toLowerCase -> v.trim)
        case _           => None
      }
    }.toMap
    (lines.head, headers)
  }

  private def connect(port: Int): ZIO[Scope, Throwable, Conn] =
    ZIO.acquireRelease(ZIO.attemptBlocking(new Conn(port)))(c => ZIO.succeed(c.close()))

  private def request(port: Int, method: String, path: String, headers: (String, String)*): Task[Resp] =
    ZIO.scoped(connect(port).flatMap(c => ZIO.attemptBlocking { c.send(method, path, headers*); c.read() }))

  private final class Handlers(val started: Promise[Nothing, Unit], val release: Promise[Nothing, Unit])

  private def endpoints(
    h: Handlers,
    triplestore: TriplestoreService,
    fuseki: StubFuseki,
  ): List[ZServerEndpoint[Any, ZioStreams]] = {
    def ok(path: EndpointInput[Unit]) =
      endpoint.get.in(path).out(stringBody).zServerLogic[Any](_ => ZIO.succeed("ok"))
    // The API's shared error outputs, so a failed triplestore call is answered as the API answers it.
    def querying(path: String, before: UIO[Unit]) =
      BaseEndpoints(null, null)
        .publicPolicyEndpoint("test")
        .get
        .in(path)
        .out(stringBody)
        .zServerLogic[Any](_ => before *> triplestore.query(Select("SELECT ?s WHERE { ?s ?p ?o }")).as("queried"))
    List(
      querying("query", ZIO.unit),
      querying("query-slow", h.started.succeed(()) *> h.release.await),
      BaseEndpoints(null, null)
        .publicPolicyEndpoint("test")
        .get
        .in("write-twice")
        .out(stringBody)
        .zServerLogic[Any](_ =>
          triplestore.query(Update("INSERT")) *>
            RequestWrites.forkDetached(triplestore.query(Update(StubFuseki.unansweredUpdate)).ignore) *>
            fuseki.awaitUnanswered *> triplestore.query(Update("INSERT")).as("written"),
        ),
      endpoint.get
        .in("write")
        .out(stringBody)
        .zServerLogic[Any](_ =>
          (RequestWrites.anySent <* triplestore.query(Update("INSERT")).orDie)
            .zipWith(RequestWrites.anySent)((before, after) => s"$before,$after"),
        ),
      ok("fast"),
      ok("health"),
      ok("version"),
      ok("ingest" / "health"),
      endpoint.get
        .in("slow")
        .out(stringBody)
        .zServerLogic[Any](_ => h.started.succeed(()) *> h.release.await.as("done")),
      endpoint.get.in("hang").out(stringBody).zServerLogic[Any](_ => h.started.succeed(()) *> ZIO.never),
      endpoint.post
        .in("upload")
        .in(streamBody(ZioStreams)(Schema.binary, CodecFormat.OctetStream()))
        .out(stringBody)
        .zServerLogic[Any](body => body.runDrain.orDie.as("stored")),
    )
  }

  private final case class Running(port: Int, scope: Scope.Closeable, handlers: Handlers, fuseki: StubFuseki)

  /** Starts the server in a scope of its own, closed when the test's scope ends if the test did not close it. */
  private def start(budget: Duration, graceful: Duration): ZIO[Scope & ContextStorage, Throwable, Running] =
    for {
      ctxStore <- ZIO.service[ContextStorage]
      handlers <- Promise.make[Nothing, Unit].zipWith(Promise.make[Nothing, Unit])(Handlers(_, _))
      scope    <- ZIO.acquireRelease(Scope.make)(_.close(Exit.unit))
      _        <- ZIO.addFinalizer(handlers.release.succeed(()))
      api       = KnoraApi("127.0.0.1", 0, "http", "localhost", 0, 0, ShutdownConfig(budget, graceful))
      deps     <- scope.extend[Any]((ZLayer.succeed(api) ++ StubFuseki.layer).build)
      env      <-
        scope.extend[Any](
          (ZLayer.succeedEnvironment(deps) >>> DspApiServer.gatedServerLayer(DspApiServer.productionNettyConfig)).build,
        )
      routes =
        ZioHttpInterpreter(DspApiServer.serverOptions(ctxStore))
          .toHttp(endpoints(handlers, deps.get[TriplestoreService], deps.get[StubFuseki]))
      port <- Server.install(routes @@ env.get[RequestGate].middleware).provideEnvironment(env)
    } yield Running(port, scope, handlers, deps.get[StubFuseki])

  /**
   * Starts a `/slow` request, closes the server's scope while it runs, and returns once a new connection is refused:
   * the request in flight, the closing, and the answer `/slow` gets once released.
   */
  private def startDraining(r: Running): ZIO[Any, Throwable, (Fiber[Throwable, Resp], Fiber[Nothing, Unit])] =
    for {
      slow    <- request(r.port, "GET", "/slow").fork
      _       <- r.handlers.started.await
      closing <- r.scope.close(Exit.unit).fork
      _       <- request(r.port, "GET", "/fast")
             .repeat(Schedule.spaced(20.millis) && Schedule.recurUntil[Resp](_.status == 503))
             .timeoutFail(new RuntimeException("the gate never closed"))(5.seconds)
    } yield (slow, closing)

  private val origin = "https://app.dasch.swiss"

  private def awaitStatus(r: Running, path: String, status: Int): Task[Resp] =
    request(r.port, "GET", path)
      .repeat(Schedule.spaced(50.millis) && Schedule.recurUntil[Resp](_.status == status))
      .map(_._2)
      .timeoutFail(new RuntimeException(s"$path never answered $status"))(10.seconds)

  val spec: Spec[Scope, Any] = suite("RequestGate on a stopping server")(
    test("lets the request in flight finish and refuses new ones, on new and on kept-alive connections") {
      for {
        r               <- start(10.seconds, 5.seconds)
        kept            <- connect(r.port)
        before          <- ZIO.attemptBlocking { kept.send("GET", "/fast"); kept.read() }
        (slow, closing) <- startDraining(r)
        fresh           <- request(r.port, "GET", "/fast")
        reused          <- ZIO.attemptBlocking { kept.send("GET", "/fast"); kept.read() }
        reusedClosed    <- ZIO.attemptBlocking(kept.closedByServer())
        _               <- r.handlers.release.succeed(())
        slowAnswer      <- slow.join
        _               <- closing.join
      } yield assertTrue(
        before.status == 200,
        fresh.isGateRefusal,
        reused.isGateRefusal,
        reusedClosed,
        slowAnswer.status == 200,
        slowAnswer.body == "done",
      )
    },
    test("stops within the drain budget plus the graceful timeout plus 2 s when a request never ends") {
      val budget   = 500.millis
      val graceful = 1.second
      for {
        r          <- start(budget, graceful)
        _          <- request(r.port, "GET", "/hang").ignore.fork
        _          <- r.handlers.started.await
        (taken, _) <- r.scope.close(Exit.unit).timed
      } yield assertTrue(taken >= budget, taken < budget + graceful + 2.seconds)
    },
    test("still answers health, version, ingest health and a CORS preflight while draining") {
      for {
        r               <- start(10.seconds, 5.seconds)
        healthBefore    <- request(r.port, "GET", "/health/")
        (slow, closing) <- startDraining(r)
        health          <- request(r.port, "GET", "/health")
        healthSlash     <- request(r.port, "GET", "/health/")
        version         <- request(r.port, "GET", "/version")
        ingestHealth    <- request(r.port, "GET", "/ingest/health")
        preflight       <- request(
                       r.port,
                       "OPTIONS",
                       "/fast",
                       "Origin"                        -> origin,
                       "Access-Control-Request-Method" -> "GET",
                     )
        _ <- r.handlers.release.succeed(())
        _ <- slow.join *> closing.join
      } yield assertTrue(
        health.status == 200,
        healthBefore.status == 200,
        healthSlash.status == 200,
        healthSlash.body == healthBefore.body,
        version.status == 200,
        ingestHealth.status == 200,
        preflight.status < 300,
        preflight.header("Access-Control-Allow-Origin").contains(origin),
      )
    },
    test("exposes Retry-After and DSP-Not-Processed to a credentialed browser, on a normal answer and on a refusal") {
      for {
        r               <- start(10.seconds, 5.seconds)
        normal          <- request(r.port, "GET", "/fast", "Origin" -> origin)
        (slow, closing) <- startDraining(r)
        refused         <- request(r.port, "GET", "/fast", "Origin" -> origin)
        _               <- r.handlers.release.succeed(())
        _               <- slow.join *> closing.join
      } yield assertTrue(
        normal.status == 200,
        normal.exposesRetryHeadersTo(origin),
        refused.isGateRefusal,
        refused.exposesRetryHeadersTo(origin),
      )
    },
    test("refuses new requests while Fuseki is down, keeps answering health, and admits them again once it is back") {
      for {
        r        <- start(10.seconds, 5.seconds)
        before   <- request(r.port, "GET", "/fast")
        _        <- r.fuseki.goDown
        refused  <- awaitStatus(r, "/fast", 503)
        health   <- request(r.port, "GET", "/health")
        version  <- request(r.port, "GET", "/version")
        _        <- r.fuseki.comeBack
        admitted <- awaitStatus(r, "/fast", 200)
      } yield assertTrue(
        before.status == 200,
        refused.isGateRefusal,
        health.status == 200,
        version.status == 200,
        admitted.body == "ok",
      )
    },
    test(
      "answers a request that loses Fuseki mid-flight with 503 without DSP-Not-Processed, refuses the next one, and never 500",
    ) {
      def isConnectionLost(resp: Resp) =
        resp.status == 503 && resp.header("Retry-After").contains("5") && resp.header("DSP-Not-Processed").isEmpty
      for {
        r        <- start(10.seconds, 5.seconds)
        before   <- request(r.port, "GET", "/query")
        slow     <- request(r.port, "GET", "/query-slow", "Origin" -> origin).fork
        _        <- r.handlers.started.await
        _        <- r.fuseki.goDown
        _        <- r.handlers.release.succeed(())
        midway   <- slow.join
        next     <- request(r.port, "GET", "/query")
        _        <- r.fuseki.comeBack
        seen     <- Ref.make(Chunk.empty[Int])
        recovery <- request(r.port, "GET", "/query")
                      .tap(resp => seen.update(_ :+ resp.status))
                      .repeat(Schedule.spaced(50.millis) && Schedule.recurUntil[Resp](_.status == 200))
                      .map(_._2)
                      .timeoutFail(new RuntimeException("never recovered"))(10.seconds)
        statuses <- seen.get
      } yield assertTrue(
        before.status == 200,
        isConnectionLost(midway),
        midway.exposesRetryHeadersTo(origin),
        next.isGateRefusal,
        recovery.body == "queried",
        statuses.forall(_ != 500),
      )
    },
    test("records for each request whether it has sent a write") {
      for {
        r      <- start(10.seconds, 5.seconds)
        first  <- request(r.port, "GET", "/write")
        second <- request(r.port, "GET", "/write")
      } yield assertTrue(first.body == "false,true", second.body == "false,true")
    },
    test("answers a request whose second write is refused with 503 without DSP-Not-Processed") {
      for {
        r        <- start(10.seconds, 5.seconds)
        response <- request(r.port, "GET", "/write-twice")
      } yield assertTrue(
        response.status == 503,
        response.header("Retry-After").contains("5"),
        response.header("DSP-Not-Processed").isEmpty,
        response.body.contains("write_outcome_unknown"),
      )
    },
    test("refuses a large upload at once and closes its connection; the next connection is answered") {
      val bodySize = 4L * DspApiServer.maxAggregatedRequestBodySize
      for {
        r               <- start(10.seconds, 5.seconds)
        (slow, closing) <- startDraining(r)
        upload          <- connect(r.port)
        _               <- ZIO.attemptBlocking(
               upload.send(
                 "POST",
                 "/upload",
                 "Content-Type"   -> "application/octet-stream",
                 "Content-Length" -> bodySize.toString,
               ),
             )
        _      <- ZIO.attemptBlocking(upload.sendBodyBytes(bodySize)).ignore.fork
        answer <- ZIO.attemptBlocking(upload.read())
        closed <- ZIO.attemptBlocking(upload.closedByServer())
        next   <- request(r.port, "GET", "/fast")
        _      <- r.handlers.release.succeed(())
        _      <- slow.join *> closing.join
      } yield assertTrue(answer.isGateRefusal, closed, next.isGateRefusal)
    },
  ).provideSome[Scope](OpenTelemetry.contextZIO) @@ TestAspect.withLiveClock @@ TestAspect.sequential @@
    TestAspect.timeout(60.seconds)
}
