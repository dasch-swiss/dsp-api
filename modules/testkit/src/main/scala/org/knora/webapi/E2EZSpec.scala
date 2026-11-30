/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi

import io.opentelemetry.api
import net.datafaker.Faker
import sttp.client4.UriContext
import sttp.model.StatusCode
import zio.*
import zio.json.ast.Json
import zio.logging.*
import zio.telemetry.opentelemetry.context.ContextStorage
import zio.telemetry.opentelemetry.tracing.Tracing
import zio.test.*
import zio.test.Assertion.*

import scala.reflect.ClassTag

import org.knora.webapi.core.Db
import org.knora.webapi.core.DspApiServer
import org.knora.webapi.core.LayersLive
import org.knora.webapi.core.TestContainerLayers
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.slice.admin.domain.service.DspIngestClient
import org.knora.webapi.slice.api.ApiModule
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.OtelSetup
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.iiif.impl.SipiServiceLive
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestClientsModule

abstract class E2EZSpec extends ZIOSpec[E2EZSpec.Environment] {

  implicit val sf: StringFormatter = StringFormatter.getInitializedTestInstance
  val faker: Faker                 = new Faker()

  /**
   * The OpenTelemetry layer the application under test runs with. Defaults to the stdout-exporter setup;
   * instrumentation specs override it (e.g. with an in-memory span exporter) to assert on emitted spans.
   * `bootstrap` is `lazy` so an override that depends on subclass state is initialised in time.
   */
  protected def otelLayer: ULayer[api.OpenTelemetry & Tracing & ContextStorage] = OtelSetup.layer

  /**
   * The [[SipiService]] the application under test runs with. Defaults to the live service; specs that
   * must not reach a real dsp-ingest override it with a double (e.g. the bulk-import parity spec).
   */
  protected def sipiServiceLayer: URLayer[Tracing & DspIngestClient, SipiService] = SipiServiceLive.layer

  /** An extra logger the application under test logs to, e.g. to capture log lines for assertions. */
  protected def additionalLoggerLayer: ULayer[Unit] = ZLayer.succeed(())

  private def timing[R, E, A](step: String)(zio: ZIO[R, E, A]): ZIO[R, E, A] =
    ZIO.succeed(java.lang.System.nanoTime()).flatMap { t0 =>
      zio <* ZIO.succeed(
        java.lang.System.out.println(
          s"DSP-TIMING kind=setup step=$step spec=${getClass.getName} ms=${(java.lang.System.nanoTime() - t0) / 1000000}",
        ),
      )
    }

  private lazy val untimedBootstrap: ULayer[E2EZSpec.Environment] =
    E2EZSpec.testLogger >>>
      additionalLoggerLayer >>>
      TestContainerLayers.all >+>
      LayersLive.remainingLayer(otelLayer, sipiServiceLayer, TestContainerLayers.ingestConfig) >+>
      ApiModule.layer >+>
      TestClientsModule.layer

  override lazy val bootstrap: ULayer[E2EZSpec.Environment] =
    ZLayer.scopedEnvironment(timing("bootstrap")(untimedBootstrap.build))

  def rdfDataObjects: List[RdfDataObject] = List.empty

  type env = E2EZSpec.Environment & Scope

  private def prepare = timing("prepare-total")(prepareSteps)

  private def prepareSteps = for {
    _ <- timing("db-init")(Db.initWithTestData(rdfDataObjects))
    _ <- timing("cache-clear")(ZIO.serviceWithZIO[CacheManager](_.clearAll()))
    // Build the server layer into the spec Scope rather than forking `startup *> ZIO.never`:
    // the forked keepalive fiber's interruption tangled with its nested layer scope and hung
    // suite teardown ~60s before reaching the zio-http shutdown.
    //
    // The build must run `ZIO.interruptible`: `TestAspect.beforeAll` runs `prepare` inside
    // `ZIO.acquireRelease`'s uninterruptible acquire, and zio-http captures the runtime flags of
    // the fiber that builds the server layer (AppRef.empty -> ZIO.runtime) into the Runtime it
    // forks every request-handler fiber from. Without this, all E2E request handlers run with
    // interruption disabled — diverging from production and breaking `race`, `timeout`, and
    // connection-close interruption inside handlers (DEV-6864; see the dasch-specs learning
    // "raceFirst in an uninterruptible region hangs").
    built <- timing("server-build")(ZIO.interruptible(DspApiServer.layer.build))
    _     <- timing("server-startup")(built.get[DspApiServer].startup())
    // wait max 5 seconds until api is ready
    _ <- timing("server-ready")(
           TestApiClient
             .getJson[Json](uri"/version")
             .repeatWhile(_.code != StatusCode.Ok)
             .retry(Schedule.fixed(10.milli))
             .timeout(5.seconds)
             .orDie,
         )
    _ <- ZIO.logInfo("API is ready, start running tests...")
  } yield ()

  def e2eSpec: Spec[env, Any]

  final override def spec: Spec[env, Any] =
    e2eSpec
      @@ TestAspect.beforeAll(prepare)
      @@ TestAspect.sequential
      @@ TestAspect.withLiveEnvironment
}

object E2EZSpec {

  // A per-spec `consoleLogger(...)` layer adds a fresh logger instance for each E2EZSpec subclass
  // in a run, duplicating every log line once per spec class. `FiberRef.currentLoggers` is a Set, so
  // installing this single shared logger instance instead is idempotent.
  private val sharedConsoleLogger: ZLogger[String, Any] = {
    val config = {
      val default = ConsoleLoggerConfig.default
      default.copy(filter = default.filter.withRootLevel(LogLevel.Error))
    }
    Unsafe.unsafe(implicit u => Runtime.default.unsafe.run(makeConsoleLogger(config)).getOrThrowFiberFailure())
  }

  private val testLogger: ULayer[Unit] = Runtime.removeDefaultLoggers >>> Runtime.addLogger(sharedConsoleLogger)

  type Environment =
    // format: off
    LayersLive.Environment &
    ApiModule.Provided &
    TestClientsModule.Provided &
    TestContainerLayers.Environment
    // format: on

  def failsWithMessageEqualTo[A <: Throwable](messsage: String)(implicit
    tag: ClassTag[A],
  ): Assertion[Exit[Any, Any]] =
    fails(isSubtype[A](hasMessage(equalTo(messsage))))

  def failsWithMessageContaining[A <: Throwable](messsage: String)(implicit
    tag: ClassTag[A],
  ): Assertion[Exit[Any, Any]] =
    fails(isSubtype[A](hasMessage(containsString(messsage))))
}
