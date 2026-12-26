/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.responders.v2

import org.junit.runner.RunWith
import zio.test.*

import dsp.errors.ApplicationLockException
import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffResponderV2Spec extends ZIOSpecDefault {

  val spec: Spec[Any, Any] = suite("the error of a failed mapping creation")(
    test("stays what it is when the write was not sent or its outcome is unknown") {
      val failures = List(
        TriplestoreWriteNotSentException(requestSentWrite = false),
        TriplestoreWriteOutcomeUnknownException(),
        ApplicationLockException("locked", requestSentWrite = false),
      )
      assertTrue(failures.forall(e => StandoffResponderV2.mappingError(e) == e))
    },
    test("is otherwise the client's fault") {
      assertTrue(StandoffResponderV2.mappingError(new Exception("bad")).isInstanceOf[BadRequestException])
    },
  )
}
