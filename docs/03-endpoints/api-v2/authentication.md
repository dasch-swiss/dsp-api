# Authentication

Certain routes are secured and require authentication.
When accessing any secured route an Access Token must be sent
in the HTTP authorization header with the [HTTP bearer scheme](https://tools.ietf.org/html/rfc6750#section-2.1).

Any other method of authentication is deprecated.

## Access Token / Login and Logout

A client can obtain an *access token* by sending a POST request (e.g., `{"identifier_type":"identifier_value",
"password":"password_value"}`) to the **/v2/authentication** route with
*identifier* and *password* in the body. The `identifier_type` can be `iri`, `email`, or `username`.
If the credentials are valid, a [JSON WEB Token](https://jwt.io) (JWT) will be sent back in the
response (e.g., `{"token": "eyJ0eXAiOiJ..."}`). 

To **logout**, the client sends a DELETE request to the same route **/v2/authentication**
along with the *access token*. Every route, `/ingest/` included, then refuses that token until it expires,
also after the API restarts.

## Checking Credentials

To check the credentials, send a GET request to **/v2/authentication** with the credentials
supplied as URL parameters or HTTP authentication headers as described before.

## Sign-in with edu-ID (prototype)

A prototype, served only when the feature flag
[`allow-edu-id-login`](../../04-publishing-deployment/configuration.md#allow-edu-id-login) is on; otherwise these
routes answer `404 Not Found`. A person signs in with their SWITCH edu-ID at the configured identity provider and
receives a normal dsp-api token for the existing user their `public_id` is mapped to.

1. The app creates a random verifier and keeps it. The browser opens **GET /oidc/login** with the query parameter
   `binding`, the unpadded base64url SHA-256 hash of the verifier, 43 characters; a missing or malformed binding
   answers `400`. The API answers `302` to the identity provider and sets the cookie `DspOidcState` (HttpOnly,
   `SameSite=Lax`, `Path=/oidc`, ten minutes, `Secure` when the redirect URI is https).
   Too many unfinished sign-ins answer `503`.
   The browser must open this route under the host of the redirect URI, or it does not send the cookie back
   and the callback ends in `invalid_state`; locally that is `localhost`, not `0.0.0.0`.
2. After the sign-in, the identity provider sends the browser to **GET /oidc/callback**. The API answers `302` to
   the app callback URL. On success the fragment carries a one-time code, `#code=<code>`; otherwise an error code,
   `#error=<code>`, one of `idp_error`, `invalid_state`, `invalid_token`, `unmapped_user`, `inactive_user` and
   `server_error`. `unmapped_user` also carries `&public_id=<value>`, the value to add to the user mapping.
   The answer clears the cookie and is sent with `Cache-Control: no-store` and `Referrer-Policy: no-referrer`.
3. The app sends **POST /oidc/token** with `{"code": "<code>", "verifier": "<verifier>"}` and gets
   `{"token": "<token>"}`, the same token as from `POST /v2/authentication`, but without the session cookie;
   `GET /v2/authentication` with the token sets it. The answer is sent with `Cache-Control: no-store`. A code is
   valid once and for 60 seconds, and only with the verifier whose hash started the sign-in, so a code opened in
   another browser cannot sign that browser in. An unknown, used or expired code, and a missing or wrong verifier,
   answer the same `400`; the first attempt uses the code up, whatever the verifier.

Starting a second sign-in in another tab of the same browser makes the first one end in `invalid_state`.
Logging out ends only the dsp-api session, not the one at the identity provider.

**GET /oidc/claims** returns, to an authenticated user, the claims of their last edu-ID sign-in:
`idToken`, `accessToken` (absent when the access token is not a JWT; its signature is not checked), `userInfo`,
and `receivedAt`. The raw tokens are not kept. The claims are held in memory, so a restart forgets them; logging
out does not. Without a recorded sign-in the answer is `404`.
