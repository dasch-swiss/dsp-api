/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import zio.Promise
import zio.RIO
import zio.ZIO

import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

object LateWrite {

  def outlivingItsRequest[R](write: RIO[R, Unit]): RIO[R, Unit] =
    for {
      environment <- ZIO.environment[R]
      sending     <- Promise.make[Nothing, Unit]
      _           <- RequestWrites.whileSending(sending.succeed(()) *> write.provideEnvironment(environment)).forkDaemon
      _           <- sending.await
      _           <- ZIO.fail(TriplestoreWriteOutcomeUnknownException())
    } yield ()
}
