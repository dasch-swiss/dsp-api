/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import zio.Cause

private[domain] object TaskFailure {

  def message(operation: String, cause: Cause[Throwable]): String =
    (cause.failures ++ cause.defects).headOption match {
      case Some(e) if DiskSpace.isDiskFull(e) => DiskSpace.diskFullMessage(operation)
      case Some(e)                            => Option(e.getMessage).getOrElse(e.getClass.getSimpleName)
      case None                               => s"The $operation was interrupted."
    }
}
