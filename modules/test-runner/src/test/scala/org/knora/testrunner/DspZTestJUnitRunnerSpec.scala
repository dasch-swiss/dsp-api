/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.testrunner

import org.junit.runner.JUnitCore
import org.junit.runner.Request
import org.junit.runner.Result
import org.junit.runner.RunWith
import zio.*
import zio.test.*

import scala.jdk.CollectionConverters.*

@RunWith(classOf[DspZTestJUnitRunner])
class DspZTestJUnitRunnerSpec extends ZIOSpecDefault {

  private def run(fixture: Class[?]): Task[Result] =
    ZIO.attemptBlocking(new JUnitCore().run(Request.runner(new DspZTestJUnitRunner(fixture))))

  private val outsideTests = "setup or teardown"

  private def failedTests(result: Result): List[String] =
    result.getFailures.asScala.toList.map(_.getDescription.getMethodName)

  override val spec = suite("DspZTestJUnitRunner")(
    test("reports a spec whose tests pass as successful, with the number of its tests") {
      run(classOf[PassingFixture]).map(r => assertTrue(r.wasSuccessful, r.getRunCount == 2))
    },
    test("reports a failing test once") {
      run(classOf[FailingTestFixture]).map(r => assertTrue(failedTests(r) == List("fixture / fails")))
    },
    test("reports a failure outside the tests, though every test that ran has passed") {
      check(
        Gen.fromIterable(
          List(
            classOf[FailingBeforeAllFixture],
            classOf[DyingBeforeAllFixture],
            classOf[FailingAspectsFixture],
            classOf[DyingAfterAllFixture],
          ),
        ),
      )(fixture => run(fixture).map(r => assertTrue(failedTests(r) == List(outsideTests))))
    },
    test("gives the cause of a failed setup and still runs the other suites") {
      run(classOf[FailingNestedSetupFixture]).map { r =>
        val message = r.getFailures.asScala.map(_.getMessage).mkString
        assertTrue(r.getRunCount == 2, message.contains("port is taken"))
      }
    },
    test("reports every test as failed when their shared layer cannot be built") {
      run(classOf[FailingLayerFixture]).map(r => assertTrue(failedTests(r).toSet == Set("fixture / a", "fixture / b")))
    },
    test("aborts the run when the bootstrap of a spec cannot be built") {
      run(classOf[FailingBootstrapFixture]).exit.map(exit => assertTrue(exit.isFailure))
    },
  )
}

private val portIsTaken = new RuntimeException("port is taken")

class PassingFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(test("a")(assertCompletes), test("b")(assertCompletes))
}

class FailingTestFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(test("passes")(assertCompletes), test("fails")(assertTrue(false)))
}

class FailingBeforeAllFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(test("a")(assertCompletes)) @@ TestAspect.beforeAll(ZIO.fail(portIsTaken))
}

class DyingBeforeAllFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(test("a")(assertCompletes)) @@ TestAspect.beforeAll(ZIO.die(portIsTaken))
}

class FailingAspectsFixture extends ZIOSpecDefault {
  override val spec                                                = suite("fixture")(test("a")(assertCompletes))
  override def aspects: Chunk[TestAspectAtLeastR[TestEnvironment]] =
    super.aspects :+ TestAspect.beforeAll(ZIO.die(portIsTaken))
}

class DyingAfterAllFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(test("a")(assertCompletes)) @@ TestAspect.afterAll(ZIO.die(portIsTaken))
}

class FailingNestedSetupFixture extends ZIOSpecDefault {
  override val spec = suite("fixture")(
    suite("broken")(test("a")(assertCompletes)) @@ TestAspect.beforeAll(ZIO.fail(portIsTaken)),
    suite("intact")(test("b")(assertCompletes)),
  )
}

class FailingLayerFixture extends ZIOSpecDefault {
  override val spec =
    suite("fixture")(
      test("a")(ZIO.service[Int].as(assertCompletes)),
      test("b")(ZIO.service[Int].as(assertCompletes)),
    ).provideShared(ZLayer.fail(portIsTaken))
}

class FailingBootstrapFixture extends ZIOSpec[TestEnvironment] {
  override val bootstrap: ZLayer[Any, Any, TestEnvironment] = ZLayer.fail(portIsTaken)
  override val spec                                         = suite("fixture")(test("a")(assertCompletes))
}
