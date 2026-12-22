/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class RequestWritesSpec extends ZIOSpecDefault {

  private def runningWrite =
    for {
      sent <- Promise.make[Nothing, Unit]
      done <- Promise.make[Nothing, Unit]
      _    <- RequestWrites.whileSending(sent.succeed(()) *> done.await).forkDaemon
      _    <- sent.await
    } yield done

  val spec: Spec[Any, Any] = suite("RequestWrites")(
    test("an action handed over while earlier ones run, also by one of them, runs after them") {
      RequestWrites.recorded {
        for {
          order   <- Ref.make(Chunk.empty[Int])
          started <- Promise.make[Nothing, Unit]
          resume  <- Promise.make[Nothing, Unit]
          write   <- runningWrite
          add      = (n: Int) => order.update(_ :+ n)
          _       <- RequestWrites.onceWritten(
                 RequestWrites.onceWritten(add(3)) *> started.succeed(()) *> resume.await *> add(1),
               )
          _      <- RequestWrites.onceWritten(add(2))
          _      <- write.succeed(()) *> started.await
          _      <- RequestWrites.onceWritten(add(4))
          during <- order.get
          _      <- resume.succeed(())
          after  <- order.get.repeatUntil(_.size == 4)
        } yield assertTrue(during.isEmpty, after == Chunk(1, 2, 3, 4))
      }
    },
    test("a next write of the request does not drop the actions that wait") {
      RequestWrites.recorded {
        for {
          ran    <- Promise.make[Nothing, Unit]
          first  <- runningWrite
          _      <- RequestWrites.onceWritten(ran.succeed(()).unit)
          second <- runningWrite
          _      <- first.succeed(()) *> second.succeed(())
          _      <- ran.await
        } yield assertCompletes
      }
    },
    test("an action that dies does not keep the ones after it from running") {
      RequestWrites.recorded {
        for {
          ran   <- Promise.make[Nothing, Unit]
          write <- runningWrite
          _     <- RequestWrites.onceWritten(ZIO.dieMessage("action"))
          _     <- RequestWrites.onceWritten(ran.succeed(()).unit)
          _     <- write.succeed(())
          _     <- ran.await
        } yield assertCompletes
      }
    },
    test("an action handed over once all others have run, runs at once") {
      RequestWrites.recorded {
        for {
          first  <- Promise.make[Nothing, Unit]
          write  <- runningWrite
          _      <- RequestWrites.onceWritten(first.succeed(()).unit)
          _      <- write.succeed(()) *> first.await
          second <- Ref.make(0)
          _      <- (RequestWrites.onceWritten(second.update(_ + 1)) *> second.get).repeatUntil(_ > 1)
        } yield assertCompletes
      }
    },
  ) @@ TestAspect.timeout(30.seconds)
}
