/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import dsp.errors.ApplicationLockException
import dsp.errors.NotFoundException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.resources.domain.BatchEdit
import org.knora.webapi.slice.resources.domain.BatchEditFailure
import org.knora.webapi.slice.resources.domain.BatchEditOutcome
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

@RunWith(classOf[DspZTestJUnitRunner])
class BatchEditServiceSpec extends ZIOSpecDefault {

  private val resource = ResourceIri.unsafeFrom("http://rdfh.ch/0001/a-thing")
  private val edits    = List("first", "second", "third").map(BatchEdit.SetLabel(resource, None, _))

  private def applyWithSecond(second: Task[Option[ValueIri]]) =
    for {
      tried    <- Ref.make(List.empty[BatchEdit])
      outcomes <-
        BatchEditService.inOrder(edits)(edit => tried.update(_ :+ edit) *> (if (edit == edits(1)) second else ZIO.none))
      count <- tried.get.map(_.size)
    } yield (outcomes, count)

  private def stopsAt(second: Task[Option[ValueIri]], message: String) =
    applyWithSecond(second).map {
      case (
            List(
              BatchEditOutcome.Applied(None),
              BatchEditOutcome.Failed(BatchEditFailure.Error, secondMessage),
              BatchEditOutcome.Failed(BatchEditFailure.Error, thirdMessage),
            ),
            tried,
          ) =>
        assertTrue(tried == 2, secondMessage.contains(message), thirdMessage.contains("was not saved"))
      case other => assertNever(s"unexpected outcomes $other")
    }

  val spec: Spec[Any, Any] = suite("BatchEditService")(
    test("reports an edit that was not sent as not saved, and does not try the rest") {
      stopsAt(ZIO.fail(TriplestoreWriteNotSentException(requestSentWrite = true)), "was not saved")
    },
    test("reports an edit that did not get its lock as not saved, and does not try the rest") {
      stopsAt(ZIO.fail(ApplicationLockException("locked", requestSentWrite = true)), "was not saved")
    },
    test("reports an edit with an unknown outcome as such, and does not try the rest") {
      stopsAt(ZIO.fail(TriplestoreWriteOutcomeUnknownException()), "may or may not have been saved")
    },
    test("treats an unknown outcome that arrives as a defect the same way") {
      stopsAt(ZIO.die(TriplestoreWriteOutcomeUnknownException()), "may or may not have been saved")
    },
    test("goes on after an edit that failed for another reason, a defect included") {
      for {
        (missing, triedMissing) <- applyWithSecond(ZIO.fail(NotFoundException("gone")))
        (defect, triedDefect)   <- applyWithSecond(ZIO.die(new IllegalStateException("secret")))
      } yield assertTrue(
        triedMissing == 3,
        missing(1) == BatchEditOutcome.Failed(BatchEditFailure.NotFound, "gone"),
        missing(2) == BatchEditOutcome.Applied(None),
        triedDefect == 3,
        defect(1) == BatchEditOutcome.Failed(BatchEditFailure.Error, "Internal error while applying this change."),
      )
    },
  )
}
