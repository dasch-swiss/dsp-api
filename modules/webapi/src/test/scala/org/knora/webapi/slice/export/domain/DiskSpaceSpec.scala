/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class DiskSpaceSpec extends ZIOSpecDefault {

  private val temp = Path(java.lang.System.getProperty("java.io.tmpdir"))

  val spec = suite("DiskSpace")(
    test("tells folders on one device from folders on two") {
      for {
        diskSpace <- ZIO.service[DiskSpace]
        same      <- diskSpace.onSameDevice(temp, temp)
        virtual   <- ZIO.filter(List(Path("/dev"), Path("/proc")))(Files.isDirectory(_))
        others    <- ZIO.foreach(virtual)(diskSpace.onSameDevice(temp, _))
      } yield assertTrue(same, others.contains(false))
    },
  ).provide(DiskSpace.layer)
}
