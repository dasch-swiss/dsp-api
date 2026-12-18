/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

enum OidcError(val code: String) {
  case IdpError                         extends OidcError("idp_error")
  case InvalidState                     extends OidcError("invalid_state")
  case InvalidToken                     extends OidcError("invalid_token")
  case UnmappedUser(publicId: PublicId) extends OidcError("unmapped_user")
  case InactiveUser                     extends OidcError("inactive_user")
  case ServerError                      extends OidcError("server_error")
}
