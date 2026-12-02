/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.knora.webapi.slice.resources.domain.PermissionSet

object PermissionSetExpectations {

  /** The expected update followed by the insert of the sets of the permission literals the test passed in. */
  def withSets(expected: String, literals: String*): String =
    PermissionSetTriples.withSets(expected, literals.map(PermissionSet.unsafeFrom))
}
