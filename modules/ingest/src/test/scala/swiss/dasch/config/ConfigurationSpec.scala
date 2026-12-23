/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.config

import com.typesafe.config.ConfigFactory
import org.junit.runner.RunWith
import swiss.dasch.config.Configuration.*
import zio.*
import zio.test.*

import scala.jdk.CollectionConverters.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class ConfigurationSpec extends ZIOSpecDefault {

  private val defaultTempDir = "/storage/ingest"

  /** `${?VAR}` substitutions find root keys before environment variables, so these stand in for the environment. */
  private def loadWith(env: Map[String, String]) =
    Configuration
      .fromTypesafeConfig(
        ConfigFactory.parseResources("ingest.conf").withFallback(ConfigFactory.parseMap(env.asJava)).resolve(),
        defaultTempDir,
      )
      .build

  val spec = suite("Configuration")(
    test("loads the defaults from ingest.conf") {
      for {
        env <- Configuration.layer(defaultTempDir).build
      } yield assertTrue(
        env.get[StorageConfig] == StorageConfig("/opt/images", defaultTempDir),
        env.get[SipiConfig] == SipiConfig(
          useLocalDev = false,
          localDevImage = "daschswiss/knora-sipi:latest",
          maxImagePixels = None,
        ),
        env.get[IngestConfig] == IngestConfig(8),
        env.get[Features] == Features(allowEraseProjects = false),
        env.get[ExecutorConfig] == ExecutorConfig(0.5),
      )
    },
    test("applies INGEST_* overrides") {
      for {
        env <- loadWith(
                 Map(
                   "INGEST_STORAGE_ASSET_DIR"     -> "/data/images",
                   "INGEST_STORAGE_TEMP_DIR"      -> "/data/temp",
                   "INGEST_SIPI_USE_LOCAL_DEV"    -> "true",
                   "INGEST_ALLOW_ERASE_PROJECTS"  -> "true",
                   "INGEST_EXECUTOR_CPU_SHARE"    -> "1",
                   "INGEST_SIPI_MAX_IMAGE_PIXELS" -> "500000000",
                 ),
               )
      } yield assertTrue(
        env.get[StorageConfig] == StorageConfig("/data/images", "/data/temp"),
        env.get[SipiConfig].useLocalDev,
        env.get[SipiConfig].maxImagePixels.contains(500_000_000L),
        env.get[Features].allowEraseProjects,
        env.get[ExecutorConfig] == ExecutorConfig(1.0),
      )
    },
    test("keeps the default temp folder when INGEST_STORAGE_TEMP_DIR is blank") {
      for {
        empty  <- loadWith(Map("INGEST_STORAGE_TEMP_DIR" -> ""))
        spaces <- loadWith(Map("INGEST_STORAGE_TEMP_DIR" -> "  "))
      } yield assertTrue(
        empty.get[StorageConfig].tempDir == defaultTempDir,
        spaces.get[StorageConfig].tempDir == defaultTempDir,
      )
    },
    test("fails for a cpu-share outside (0, 1]") {
      for {
        zero  <- loadWith(Map("INGEST_EXECUTOR_CPU_SHARE" -> "0")).exit
        above <- loadWith(Map("INGEST_EXECUTOR_CPU_SHARE" -> "1.5")).exit
      } yield assertTrue(zero.isFailure, above.isFailure)
    },
    test("is not read by ConfigFactory.load()") {
      assertTrue(!ConfigFactory.load().hasPath("ingest"))
    },
  )
}
