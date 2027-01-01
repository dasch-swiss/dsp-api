/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.config

import com.typesafe.config.ConfigFactory
import org.junit.runner.RunWith
import zio.Config
import zio.ZIO
import zio.config.*
import zio.config.typesafe.TypesafeConfigProvider
import zio.test.Spec
import zio.test.TestResult
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import java.time.Duration

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.admin.domain.model.PasswordStrength

@RunWith(classOf[DspZTestJUnitRunner])
class AppConfigSpec extends ZIOSpecDefault {

  def spec: Spec[Any, Any] = suite("ApplicationConfigSpec")(
    test("successfully provide the application configuration") {
      for {
        appConfig       <- ZIO.service[AppConfig]
        jwtConfig       <- ZIO.service[JwtConfig]
        dspIngestConfig <- ZIO.service[DspIngestConfig]
        serviceIdentity <- ZIO.service[ServiceIdentityConfig]
      } yield {
        assertTrue(
          appConfig.storage.dir == "/tmp/webapi_tmp",
          appConfig.storage.exportBudget.bytes == 200_000_000_000L,
          appConfig.sipi.timeout == Duration.ofSeconds(120),
          appConfig.knoraApi.shutdown.drainBudget == Duration.ofSeconds(10),
          appConfig.knoraApi.shutdown.gracefulShutdownTimeout == Duration.ofSeconds(5),
          appConfig.triplestore.queryTimeout == Duration.ofSeconds(20),
          appConfig.triplestore.writeQueueTimeout == Duration.ofSeconds(20),
          appConfig.triplestore.writeTimeout == Duration.ofSeconds(40),
          appConfig.triplestore.gravsearchTimeout == Duration.ofSeconds(120),
          appConfig.triplestore.searchTimeout == Duration.ofSeconds(60),
          appConfig.triplestore.viewRestrictionsTimeout == Duration.ofSeconds(40),
          appConfig.triplestore.viewRestrictionsCountTimeout == Duration.ofSeconds(120),
          appConfig.v2.fulltextSearch.probe.cap == 250000,
          appConfig.v2.fulltextSearch.probe.cacheCapacity == 1024,
          appConfig.v2.fulltextSearch.probe.cacheTtl == Duration.ofMinutes(10),
          appConfig.v2.fulltextSearch.probe.maxConcurrent == 8,
          appConfig.v2.fulltextSearch.probe.verdictWait == Duration.ofSeconds(5),
          appConfig.v2.fulltextSearch.probe.failureTtl == Duration.ofSeconds(30),
          appConfig.bcryptPasswordStrength == PasswordStrength.unsafeFrom(12).value,
          appConfig.instrumentationServerConfig.interval == Duration.ofSeconds(5),
          appConfig.filePermissionCache.ttl == Duration.ofMinutes(2),
          appConfig.filePermissionCache.capacity == 10000,
          appConfig.triplestore.sparqlPassthrough.timeout == Duration.ofSeconds(120),
          appConfig.triplestore.sparqlPassthrough.maxRequestBodyBytes == 1048576,
          appConfig.triplestore.sparqlPassthrough.maxResponseBytes == 67108864,
          appConfig.triplestore.sparqlPassthrough.maxConcurrentCalls == 8,
          appConfig.fair.appExternalBaseUrl.isEmpty,
          appConfig.fair.appShellUrl == "http://localhost:4200/index.html",
          appConfig.fair.dpeOaiBaseUrl == "https://repository.dasch.swiss/dpe/oai",
          appConfig.fair.dpeOaiShortcodes == "",
          dspIngestConfig.audience == "http://localhost:3340",
          // the service identity is off unless a deployment configures trusted keys
          serviceIdentity.trustedKeys == "[]",
          // ingest reads its own ingest.conf; no key is shared with webapi's configuration
          !ConfigFactory.load().hasPath("ingest"),
          jwtConfig.expiration == java.time.Duration.ofDays(30),
          jwtConfig.issuer.contains("0.0.0.0:3333"),
          jwtConfig.issuerAsString() == "0.0.0.0:3333",
        )
      }
    }.provideLayer(AppConfig.layer),
    test("reject a maintenance-timeout that is not positive or would outlast the read timeout of a write") {
      ZIO
        .foreach(List("0 seconds", "61 minutes"))(value =>
          loadAppConfigWith(s"app.triplestore.maintenance-timeout = $value").exit,
        )
        .map(exits => assertTrue(exits.forall(_.isFailure)))
    },
    test("reject a write-queue-timeout that is not positive") {
      loadAppConfigWith("app.triplestore.write-queue-timeout = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a write-timeout that is not positive") {
      loadAppConfigWith("app.triplestore.write-timeout = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a write-timeout that would outlast the read timeout of a write") {
      loadAppConfigWith("app.triplestore.write-timeout = 61 minutes").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a storage location that is blank or relative") {
      for {
        blank    <- loadAppConfigWith("app.storage.dir = \"\"").exit
        relative <- loadAppConfigWith("app.storage.dir = \"storage\"").exit
      } yield assertTrue(blank.isFailure, relative.isFailure)
    },
    test("take a blank export budget for the default, and accept zero") {
      for {
        default <- loadAppConfigWith("")
        blank   <- ZIO.foreach(List("", "  "))(value => loadAppConfigWith(s"app.storage.export-budget = \"$value\""))
        zero    <- loadAppConfigWith("app.storage.export-budget = 0")
      } yield assertTrue(
        blank.forall(_.storage.exportBudget == default.storage.exportBudget),
        zero.storage.exportBudget.bytes == 0L,
      )
    },
    test("reject an export budget that is not a size, with a message that says what is expected") {
      ZIO
        .foreach(List("-1 GB", "200", "plenty"))(value =>
          loadAppConfigWith(s"app.storage.export-budget = \"$value\"").flip
            .map(e => assertTrue(e.toString.contains(s"'$value' is not a size with a unit"))),
        )
        .map(TestResult.allSuccesses(_))
    },
    test("reject a view-restrictions count timeout that is not positive") {
      loadAppConfigWith("app.triplestore.view-restrictions-count-timeout = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a view-restrictions count timeout above the gravsearch timeout") {
      loadAppConfigWith("app.triplestore.view-restrictions-count-timeout = 121 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a file-permission-cache ttl that is not positive") {
      loadAppConfigWith("app.file-permission-cache.ttl = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a file-permission-cache ttl above the 10 minute staleness guard") {
      loadAppConfigWith("app.file-permission-cache.ttl = 11 minutes").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a file-permission-cache capacity below 1") {
      loadAppConfigWith("app.file-permission-cache.capacity = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("the sparql passthrough flag is off in the built-in configuration (fail-closed)") {
      // REQ-3.2: a deployment that omits the env override must leave the route absent.
      loadAppConfigWith("").orDie.map(config => assertTrue(!config.allowSparqlPassthrough))
    },
    test("the sparql passthrough flag is enabled by the string true") {
      loadAppConfigWith("app.allow-sparql-passthrough = \"true\"").orDie
        .map(config => assertTrue(config.allowSparqlPassthrough))
    },
    test("a sparql passthrough flag value that is not a boolean is rejected at load, never treated as enabled") {
      // A typo in the env override must fail startup rather than silently resolve either way.
      loadAppConfigWith("app.allow-sparql-passthrough = \"enabled\"").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("the edu-ID login flag is off in the built-in configuration") {
      loadAppConfigWith("").orDie.map(config => assertTrue(!config.features.allowEduIdLogin))
    },
    test("the OIDC client secret is not shown when the configuration is printed") {
      val secret = "s3cr3t-value-for-the-test"
      loadAppConfigWith(s"app.oidc.client-secret = \"$secret\"").orDie.map(config =>
        assertTrue(
          config.oidc.clientSecret == Config.Secret(secret),
          !config.toString.contains(secret),
          !config.oidc.toString.contains(secret),
        ),
      )
    },
    test("reject a sparql passthrough timeout that is not positive") {
      loadAppConfigWith("app.triplestore.sparql-passthrough.timeout = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a sub-second sparql passthrough timeout, which would reach the store truncated to zero") {
      // The value is sent to the store in whole seconds, so anything under 1s would arrive as `timeout=0` and
      // silently remove the store-side cancellation, while the API-side deadline still bounded the call.
      loadAppConfigWith("app.triplestore.sparql-passthrough.timeout = 500 millis").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("accept a sparql passthrough timeout of exactly one second") {
      loadAppConfigWith("app.triplestore.sparql-passthrough.timeout = 1 second").orDie
        .map(config => assertTrue(config.triplestore.sparqlPassthrough.timeout == Duration.ofSeconds(1)))
    },
    test("reject a sparql passthrough response ceiling below 1") {
      loadAppConfigWith("app.triplestore.sparql-passthrough.max-response-bytes = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a sparql passthrough concurrency backstop below 1") {
      loadAppConfigWith("app.triplestore.sparql-passthrough.max-concurrent-calls = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a sparql passthrough request-body cap below 1") {
      loadAppConfigWith("app.triplestore.sparql-passthrough.max-request-body-bytes = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a search-timeout that is not positive") {
      loadAppConfigWith("app.triplestore.search-timeout = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a search-timeout above the gravsearch-timeout") {
      loadAppConfigWith("app.triplestore.search-timeout = 121 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe cap below 1") {
      loadAppConfigWith("app.v2.fulltext-search.probe.cap = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe cache-capacity below 1") {
      loadAppConfigWith("app.v2.fulltext-search.probe.cache-capacity = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe cache-ttl that is not positive") {
      loadAppConfigWith("app.v2.fulltext-search.probe.cache-ttl = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe max-concurrent below 1") {
      loadAppConfigWith("app.v2.fulltext-search.probe.max-concurrent = 0").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe verdict-wait that is not positive") {
      loadAppConfigWith("app.v2.fulltext-search.probe.verdict-wait = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe failure-ttl that is not positive") {
      loadAppConfigWith("app.v2.fulltext-search.probe.failure-ttl = 0 seconds").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a probe failure-ttl above the cache-ttl") {
      loadAppConfigWith("app.v2.fulltext-search.probe.failure-ttl = 11 minutes").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a fair app-external-base-url that is not an absolute http(s) URL") {
      loadAppConfigWith("app.fair.app-external-base-url = \"app/index.html\"").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("accept a fair app-external-base-url that is an absolute http(s) URL") {
      loadAppConfigWith("app.fair.app-external-base-url = \"https://app.example.org\"").exit
        .map(exit => assertTrue(exit.exists(_.fair.appExternalBaseUrl.contains("https://app.example.org"))))
    },
    test("reject a fair app-shell-url that is not an absolute http(s) URL") {
      loadAppConfigWith("app.fair.app-shell-url = \"ftp://x\"").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("reject a fair dpe-oai-base-url that is not an absolute http(s) URL") {
      loadAppConfigWith("app.fair.dpe-oai-base-url = \"repository.dasch.swiss/oai\"").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("accept a fair app-shell-url whose host contains an underscore") {
      loadAppConfigWith("app.fair.app-shell-url = \"http://my_app:4200/index.html\"").orDie
        .map(config => assertTrue(config.fair.appShellUrl == "http://my_app:4200/index.html"))
    },
    test("reject a fair dpe-oai-shortcodes entry that is not 4 hex digits") {
      loadAppConfigWith("app.fair.dpe-oai-shortcodes = \"0803,xyz\"").exit
        .map(exit => assertTrue(exit.isFailure))
    },
    test("accept fair dpe-oai-shortcodes with whitespace and empty entries") {
      loadAppConfigWith("app.fair.dpe-oai-shortcodes = \" 0803, 081c ,,\"").exit
        .map(exit => assertTrue(exit.isSuccess))
    },
  )

  // Loads the full application.conf, overriding the given HOCON keys, so a validation failure isolates to the override.
  private def loadAppConfigWith(overrides: String) =
    read(
      AppConfig.config from TypesafeConfigProvider.fromTypesafeConfig(
        ConfigFactory.parseString(overrides).withFallback(ConfigFactory.load()).getConfig("app").resolve,
      ),
    )
}
