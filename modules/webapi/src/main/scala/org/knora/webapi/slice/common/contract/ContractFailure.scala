/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.contract

/**
 * The failure of a cross-context contract call.
 */
enum ContractFailure(val reason: String) {

  /** The provider answered and declined; retrying the same call gives the same answer. */
  case Refused(why: String) extends ContractFailure(why)

  /** The provider cannot answer now; the call may be retried. */
  case Unavailable(why: String, cause: Option[Throwable] = None) extends ContractFailure(why)
}

object ContractFailure {

  def unavailable(cause: Throwable): ContractFailure =
    Unavailable(Option(cause.getMessage).getOrElse(cause.getClass.getSimpleName), Some(cause))
}
