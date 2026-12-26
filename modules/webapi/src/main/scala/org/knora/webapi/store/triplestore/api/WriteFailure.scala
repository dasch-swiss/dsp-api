/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import dsp.errors.ApplicationLockException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteNotSentException
import org.knora.webapi.store.triplestore.errors.TriplestoreWriteOutcomeUnknownException

enum WriteFailure {
  case NotSent(requestSentWrite: Boolean)
  case OutcomeUnknown
}

object WriteFailure {

  def of(error: Throwable): Option[WriteFailure] =
    FusekiAvailability.causeChain(error).collectFirst {
      case e: TriplestoreWriteNotSentException        => NotSent(e.requestSentWrite)
      case e: ApplicationLockException                => NotSent(e.requestSentWrite)
      case _: TriplestoreWriteOutcomeUnknownException => OutcomeUnknown
    }
}
