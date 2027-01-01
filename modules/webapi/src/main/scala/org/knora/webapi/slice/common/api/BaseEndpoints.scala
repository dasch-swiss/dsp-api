/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.api

import sttp.model.Header
import sttp.model.HeaderNames
import sttp.model.StatusCode
import sttp.model.headers.WWWAuthenticateChallenge
import sttp.tapir.EndpointInput
import sttp.tapir.EndpointOutput
import sttp.tapir.PublicEndpoint
import sttp.tapir.Validator
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import sttp.tapir.model.UsernamePassword
import sttp.tapir.ztapir.*
import zio.*
import zio.json.DeriveJsonCodec
import zio.json.EncoderOps
import zio.json.JsonCodec

import dsp.errors.*
import org.knora.webapi.messages.util.KnoraSystemInstances.Users.AnonymousUser
import org.knora.webapi.slice.admin.domain.model.*
import org.knora.webapi.slice.security.Authenticator
import org.knora.webapi.slice.security.ExportCaller
import org.knora.webapi.store.triplestore.api.FusekiAvailability
import org.knora.webapi.store.triplestore.api.WriteFailure

final case class BaseEndpoints(authenticator: Authenticator, authorization: AuthorizationRestService) {

  private val errorOutputs: EndpointOutput.OneOf[Throwable, Throwable] =
    oneOf[Throwable](
      // client errors
      oneOfVariant[NotFoundException](statusCode(StatusCode.NotFound).and(jsonBody[NotFoundException])),
      oneOfVariant[BadRequestException](statusCode(StatusCode.BadRequest).and(jsonBody[BadRequestException])),
      oneOfVariant[EditConflictException](
        statusCode(StatusCode.BadRequest).and(jsonBody[EditConflictException]),
      ),
      oneOfVariant[ConflictException](statusCode(StatusCode.Conflict).and(jsonBody[ConflictException])),
      oneOfVariant[OntologyConstraintException](
        statusCode(StatusCode.BadRequest).and(jsonBody[OntologyConstraintException]),
      ),
      oneOfVariant[ValidationException](statusCode(StatusCode.BadRequest).and(jsonBody[ValidationException])),
      oneOfVariant[DuplicateValueException](statusCode(StatusCode.BadRequest).and(jsonBody[DuplicateValueException])),
      oneOfVariant[GravsearchException](statusCode(StatusCode.BadRequest).and(jsonBody[GravsearchException])),
      // security
      oneOfVariant[BadCredentialsException](statusCode(StatusCode.Unauthorized).and(jsonBody[BadCredentialsException])),
      oneOfVariant[ForbiddenException](statusCode(StatusCode.Forbidden).and(jsonBody[ForbiddenException])),
      writeFailureVariant(WriteFailure.NotSent(requestSentWrite = false)),
      writeFailureVariant(WriteFailure.NotSent(requestSentWrite = true)),
      writeFailureVariant(WriteFailure.OutcomeUnknown),
      // The body is fixed: the exception's message names the triplestore's address.
      oneOfVariantValueMatcher(
        statusCode(StatusCode.ServiceUnavailable)
          .and(header(HeaderNames.RetryAfter, BaseEndpoints.retryAfterSeconds.toString))
          .and(
            jsonBody[BaseEndpoints.ErrorResponse]
              .map[Throwable](er => new Exception(er.message))(_ =>
                BaseEndpoints.ErrorResponse(BaseEndpoints.triplestoreConnectionLostMessage),
              ),
          ),
      ) { case e: Throwable => FusekiAvailability.isConnectionLevel(e) },
      // catch-all for any unhandled error (e.g. a slow-query TriplestoreTimeoutException, other
      // InternalServerException subtypes)
      oneOfDefaultVariant(
        statusCode(StatusCode.InternalServerError).and(
          jsonBody[BaseEndpoints.ErrorResponse]
            .map[Throwable](er => new Exception(er.message))(_ => BaseEndpoints.ErrorResponse("Internal server error")),
        ),
      ),
    )

  private def writeFailureVariant(failure: WriteFailure): EndpointOutput.OneOfVariant[Throwable] = {
    val answer = BaseEndpoints.WriteFailureAnswer.of(failure)
    oneOfVariantValueMatcher(
      answer.headers
        .foldLeft[EndpointOutput[Unit]](statusCode(answer.status))((output, h) => output.and(header(h)))
        .and(jsonBody[BaseEndpoints.ErrorResponse].map[Throwable](er => new Exception(er.message))(_ => answer.body)),
    ) { case e: Throwable => WriteFailure.of(e).contains(failure) }
  }

  private type SecurityIn = (Option[String], Option[UsernamePassword])
  private val endpointWithBearerBasicAuthOptional = endpoint
    .errorOut(errorOutputs)
    .securityIn(auth.bearer[Option[String]](WWWAuthenticateChallenge.bearer))
    .securityIn(auth.basic[Option[UsernamePassword]](WWWAuthenticateChallenge.basic("realm")))

  private def authenticateOrFail(credentials: SecurityIn): IO[BadCredentialsException, User] = credentials match {
    case (Some(jwtToken), _) => authenticateJwt(jwtToken)
    case (_, Some(basic))    => authenticateBasic(basic)
    case _                   => ZIO.fail(BadCredentialsException("No credentials provided."))
  }

  private def authenticateOrAnonymous(credentials: SecurityIn): IO[BadCredentialsException, User] = credentials match {
    case (Some(bearer), _) => authenticateJwt(bearer)
    case (_, Some(basic))  => authenticateBasic(basic)
    case _                 => ZIO.succeed(AnonymousUser)
  }

  /**
   * Declares no [[Policy]]; kept only for the five count endpoints that wait on DEV-7718 (counts that ignore the
   * caller's permissions). A new endpoint uses one of the policy-declaring factories below.
   */
  val withUserEndpoint: RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    RequiresMethod(endpointWithBearerBasicAuthOptional.zServerSecurityLogic(authenticateOrAnonymous), _.method(_))

  /*
   * The policy-declaring factories (ADR-0013). Each sets `Policy.key` on the endpoint it hands out; a slice must not
   * set it again. A factory that decides its policy does so in the security logic, before the body is decoded.
   */

  /** Declares [[Policy.Public]]; needs no credentials. */
  def publicPolicyEndpoint(reason: String): RequiresMethod[PublicEndpoint[Unit, Throwable, Unit, Any]] =
    RequiresMethod(endpoint.errorOut(errorOutputs).attribute(Policy.key, Policy.Public(reason)), _.method(_))

  /** As [[publicPolicyEndpoint]], for a surface that answers its errors with its own output instead of the shared one. */
  def publicPolicyEndpoint[E](
    errorOut: EndpointOutput[E],
    reason: String,
  ): RequiresMethod[PublicEndpoint[Unit, E, Unit, Any]] =
    RequiresMethod(endpoint.errorOut(errorOut).attribute(Policy.key, Policy.Public(reason)), _.method(_))

  /**
   * Declares [[Policy.Public]] and hands the handler the caller: the anonymous user without credentials, the
   * authenticated user with valid ones. Invalid credentials are refused with 401 rather than treated as anonymous.
   */
  def publicPolicyEndpointWithUser(
    reason: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    RequiresMethod(
      endpointWithBearerBasicAuthOptional
        .attribute(Policy.key, Policy.Public(reason))
        .zServerSecurityLogic(authenticateOrAnonymous),
      _.method(_),
    )

  /** Declares and enforces [[Policy.Authenticated]]: an active, non-anonymous user. */
  def authenticatedPolicyEndpoint(
    reason: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(Policy.Authenticated(reason), user => authorization.ensureUserIsNotAnonymous(user).as(user))

  /**
   * Declares and enforces [[Policy.SystemAdmin]]: an active system administrator. Only here may a handler drop the
   * principal (`serverLogic(_ => ...)`), because the security logic already decided; project-scoped and authenticated
   * endpoints must use theirs.
   */
  val systemAdminPolicyEndpoint
    : RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(Policy.SystemAdmin, user => authorization.ensureSystemAdmin(user).as(user))

  /**
   * Declares and enforces [[Policy.SelfOrSystemAdmin]]: an active system administrator, or the active user the path
   * names. The target is a security input, so `userIri` must be the path up to and including the user IRI segment;
   * the endpoint's own inputs continue after it. The handler gets the caller and the target.
   */
  def selfOrSystemAdminPolicyEndpoint(
    userFrom: String,
    userIri: EndpointInput[UserIri],
  ): RequiresMethod[
    ZPartialServerEndpoint[
      Any,
      (Option[String], Option[UsernamePassword], UserIri),
      BaseEndpoints.UserTarget,
      Unit,
      Throwable,
      Unit,
      Any,
    ],
  ] =
    RequiresMethod(
      endpointWithBearerBasicAuthOptional
        .securityIn(userIri)
        .attribute(Policy.key, Policy.SelfOrSystemAdmin(userFrom))
        .zServerSecurityLogic { case (bearer, basic, target) =>
          authenticateOrFail((bearer, basic)).flatMap(user =>
            authorization.ensureSelfOrSystemAdmin(user, target).as(BaseEndpoints.UserTarget(user, target)),
          )
        },
      _.method(_),
    )

  /** Declares and enforces [[Policy.ProjectAdminOfAnyProject]]: an active system administrator or project admin. */
  val projectAdminOfAnyProjectPolicyEndpoint
    : RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(
      Policy.ProjectAdminOfAnyProject,
      user => authorization.ensureSystemAdminOrProjectAdminInAnyProject(user).as(user),
    )

  /**
   * Declares [[Policy.ProjectAdmin]]. The security logic refuses anonymous and inactive users; the project is only
   * known after decoding, so the handler gets a [[ProjectCandidate]] and must obtain a [[ProjectAdminGrant]] from
   * [[AuthorizationRestService.authorizeProjectAdminById]] before it can act.
   */
  def projectAdminPolicyEndpoint(
    projectFrom: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, ProjectCandidate, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(
      Policy.ProjectAdmin(projectFrom),
      user => authorization.ensureUserIsNotAnonymous(user).as(new ProjectCandidate(user)),
    )

  /**
   * Declares [[Policy.ProjectMember]]. Like [[projectAdminPolicyEndpoint]], the handler gets a [[ProjectCandidate]] and
   * must obtain a [[ProjectMemberGrant]] from [[AuthorizationRestService.authorizeProjectMemberByShortcode]].
   */
  def projectMemberPolicyEndpoint(
    projectFrom: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, ProjectCandidate, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(
      Policy.ProjectMember(projectFrom),
      user => authorization.ensureUserIsNotAnonymous(user).as(new ProjectCandidate(user)),
    )

  /**
   * Declares [[Policy.ObjectAccess]] for a read; anonymous callers are admitted, the owning domain checks the object.
   * Inactive users are refused by authentication only. A route that changes data uses
   * [[authenticatedObjectAccessPolicyEndpoint]].
   */
  def objectAccessPolicyEndpoint(
    enforcedIn: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    RequiresMethod(
      endpointWithBearerBasicAuthOptional
        .attribute(Policy.key, Policy.ObjectAccess(enforcedIn, admitsAnonymous = true))
        .zServerSecurityLogic(authenticateOrAnonymous),
      _.method(_),
    )

  /**
   * Declares [[Policy.ObjectAccess]] for a route that changes data: the security logic refuses anonymous and inactive
   * users, the owning domain checks the object.
   */
  def authenticatedObjectAccessPolicyEndpoint(
    enforcedIn: String,
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, User, Unit, Throwable, Unit, Any]] =
    authorizingEndpoint(
      Policy.ObjectAccess(enforcedIn, admitsAnonymous = false),
      user => authorization.ensureUserIsNotAnonymous(user).as(user),
    )

  private def authorizingEndpoint[P](
    policy: Policy,
    authorize: User => IO[ForbiddenException, P],
  ): RequiresMethod[ZPartialServerEndpoint[Any, SecurityIn, P, Unit, Throwable, Unit, Any]] =
    RequiresMethod(
      endpointWithBearerBasicAuthOptional
        .attribute(Policy.key, policy)
        .zServerSecurityLogic(credentials => authenticateOrFail(credentials).flatMap(authorize)),
      _.method(_),
    )

  /*
   * Bearer-only counterparts of the factories above for a surface with its own error type `E` (the v3 API). `base`
   * carries the surface's error output, `authenticate` its mapping of a failed authentication, and `forbidden` its
   * mapping of a refused authorization. They live here because only this package can mint a [[ProjectCandidate]].
   */

  /** Declares and enforces [[Policy.SystemAdmin]] in the security logic; the credential is a bearer JWT. */
  def bearerSystemAdminPolicyEndpoint[E](
    base: PublicEndpoint[Unit, E, Unit, Any],
    authenticate: String => IO[E, User],
    forbidden: ForbiddenException => E,
  ): RequiresMethod[ZPartialServerEndpoint[Any, String, User, Unit, E, Unit, Any]] =
    bearerAuthorizingEndpoint(
      base,
      Policy.SystemAdmin,
      authenticate,
      user => authorization.ensureSystemAdmin(user).as(user).mapError(forbidden),
    )

  /**
   * Declares [[Policy.ProjectAdmin]] for a bearer JWT. The handler gets a [[ProjectCandidate]], as with
   * [[projectAdminPolicyEndpoint]].
   */
  def bearerProjectAdminPolicyEndpoint[E](
    base: PublicEndpoint[Unit, E, Unit, Any],
    projectFrom: String,
    authenticate: String => IO[E, User],
    forbidden: ForbiddenException => E,
  ): RequiresMethod[ZPartialServerEndpoint[Any, String, ProjectCandidate, Unit, E, Unit, Any]] =
    bearerAuthorizingEndpoint(
      base,
      Policy.ProjectAdmin(projectFrom),
      authenticate,
      user => authorization.ensureUserIsNotAnonymous(user).as(new ProjectCandidate(user)).mapError(forbidden),
    )

  /**
   * Declares [[Policy.SystemAdminOrExportService]] for a bearer token. `authenticate` admits a SystemAdmin or a trusted
   * export service in the security logic; the handler gets the [[ExportCaller]] and must restrict a service to the
   * exports it created.
   */
  def bearerSystemAdminOrServicePolicyEndpoint[E](
    base: PublicEndpoint[Unit, E, Unit, Any],
    authenticate: String => IO[E, ExportCaller],
  ): RequiresMethod[ZPartialServerEndpoint[Any, String, ExportCaller, Unit, E, Unit, Any]] =
    RequiresMethod(
      base
        .securityIn(auth.bearer[String](WWWAuthenticateChallenge.bearer))
        .attribute(Policy.key, Policy.SystemAdminOrExportService)
        .zServerSecurityLogic(authenticate),
      _.method(_),
    )

  /** Declares [[Policy.ObjectAccess]] for a read: no bearer means the anonymous user; the owning domain checks. */
  def bearerObjectAccessPolicyEndpoint[E](
    base: PublicEndpoint[Unit, E, Unit, Any],
    enforcedIn: String,
    authenticate: String => IO[E, User],
  ): RequiresMethod[ZPartialServerEndpoint[Any, Option[String], User, Unit, E, Unit, Any]] =
    RequiresMethod(
      base
        .securityIn(auth.bearer[Option[String]](WWWAuthenticateChallenge.bearer))
        .attribute(Policy.key, Policy.ObjectAccess(enforcedIn, admitsAnonymous = true))
        .zServerSecurityLogic {
          case Some(jwt) => authenticate(jwt)
          case _         => ZIO.succeed(AnonymousUser)
        },
      _.method(_),
    )

  /**
   * Declares [[Policy.ObjectAccess]] for a route that changes data, with a bearer JWT: the security logic refuses
   * anonymous callers, the owning domain checks each object.
   */
  def bearerAuthenticatedObjectAccessPolicyEndpoint[E](
    base: PublicEndpoint[Unit, E, Unit, Any],
    enforcedIn: String,
    authenticate: String => IO[E, User],
    forbidden: ForbiddenException => E,
  ): RequiresMethod[ZPartialServerEndpoint[Any, String, User, Unit, E, Unit, Any]] =
    bearerAuthorizingEndpoint(
      base,
      Policy.ObjectAccess(enforcedIn, admitsAnonymous = false),
      authenticate,
      user => authorization.ensureUserIsNotAnonymous(user).as(user).mapError(forbidden),
    )

  private def bearerAuthorizingEndpoint[E, P](
    base: PublicEndpoint[Unit, E, Unit, Any],
    policy: Policy,
    authenticate: String => IO[E, User],
    authorize: User => IO[E, P],
  ): RequiresMethod[ZPartialServerEndpoint[Any, String, P, Unit, E, Unit, Any]] =
    RequiresMethod(
      base
        .securityIn(auth.bearer[String](WWWAuthenticateChallenge.bearer))
        .attribute(Policy.key, policy)
        .zServerSecurityLogic(jwt => authenticate(jwt).flatMap(authorize)),
      _.method(_),
    )

  /**
   * A bearer-only variant of the authenticated factories that accepts a bearer JWT and nothing else -- no HTTP basic, and (like every
   * endpoint here) no cookie -- and that authorizes the caller as a SystemAdmin **in the security logic**. Use it for a
   * route where accepting basic credentials would be a liability rather than a convenience, and where an unauthorized
   * caller must not be able to cause work.
   *
   * Declares [[Policy.SystemAdmin]]; use [[systemAdminPolicyEndpoint]] unless bearer-only is required.
   *
   * Both narrowings turn on the same framework ordering: an endpoint's security logic is evaluated before its request
   * body is decoded, and its server logic only afterwards.
   *
   *   - Authorizing here rather than in the server logic, as every other admin route does, is what makes the refusal
   *     land before the framework has *decoded* a single body byte. Note the bound this does and does not give: the
   *     zio-http server aggregates request bodies up to its own threshold before any tapir logic runs at all, so a
   *     body up to that size is buffered for every caller regardless. What moving the check here removes is
   *     everything downstream of it -- decoding, the endpoint's own body cap, and the server logic -- for a caller
   *     who is not a SystemAdmin. See `DspApiServer.maxAggregatedRequestBodySize`.
   *   - Basic authentication runs a bcrypt verification at the configured strength on **every** call, and that cost
   *     would likewise sit upstream of any bound the server logic establishes -- so on a route that deliberately
   *     bounds its own work, basic would be the one unbounded part. Omitting the basic security input also omits the
   *     `WWW-Authenticate: Basic` challenge, worth keeping off a route whose existence the generated API documentation
   *     advertises.
   *
   * The absence of a cookie input is what keeps such a route CSRF-safe: this API's CORS is reflected-origin with
   * credentials allowed, so a cookie credential here would be rideable from any origin. Treat that as a tested
   * invariant, not a convention.
   *
   * @param onRejected run exactly once when the caller is turned away, with the reason. A failure in the security
   *                   logic carries only the exception onwards, so a surface that must attribute rejected attempts
   *                   would otherwise lose both the identity and the distinction; this is where it still has them.
   *                   The raw token is deliberately not passed: it is a live credential and must not reach a log.
   */
  def bearerSystemAdminEndpoint(
    onRejected: BaseEndpoints.Rejection => UIO[Unit],
  ): RequiresMethod[ZPartialServerEndpoint[Any, Option[String], User, Unit, Throwable, Unit, Any]] =
    RequiresMethod(
      endpoint
        .errorOut(errorOutputs)
        .attribute(Policy.key, Policy.SystemAdmin)
        .securityIn(auth.bearer[Option[String]](WWWAuthenticateChallenge.bearer))
        .zServerSecurityLogic {
          case Some(jwtToken) =>
            attributingDefect(onRejected, None)(
              authenticateJwt(jwtToken).tapError(_ => onRejected(BaseEndpoints.Rejection.Unauthenticated)),
            ).flatMap { user =>
              attributingDefect(onRejected, Some(user))(
                authorization
                  .ensureSystemAdmin(user)
                  .tapError(_ => onRejected(BaseEndpoints.Rejection.NotSystemAdmin(user)))
                  .as(user),
              )
            }
          case _ =>
            onRejected(BaseEndpoints.Rejection.Unauthenticated) *>
              ZIO.fail(BadCredentialsException("No credentials provided."))
        },
      _.method(_),
    )

  /**
   * Attributes a defect thrown out of the security logic and turns it into a typed failure, so it is answered through
   * the endpoint's own error output instead of escaping to the server's outer exception handling.
   *
   * The status is a `500` either way -- both render the shared "Internal server error" body -- but the route the
   * response takes is not the same. A defect bypasses `onSecurityFailure`, and with it the interceptor that marks a
   * response produced before the request body was read as the last on its connection; on a streamed body that leaves
   * the connection unreadable and the client's next request on it hangs. Failing typed keeps the rejection inside the
   * hook that knows about that. The defect is logged here because it is a genuine bug and must not become quieter for
   * having been converted.
   *
   * `onRejected` runs here as well, and that is the point of splitting this per stage rather than wrapping the whole
   * chain. `tapError` does not fire for a `Cause.Die`, so a defect used to answer `500` with no entry at all on a
   * surface whose entire purpose is attributing every call -- and the wrapping conversion then hid which stage it
   * came from. Wrapping each stage keeps the identity a defect in the authorization check still has.
   */
  private def attributingDefect[A](onRejected: BaseEndpoints.Rejection => UIO[Unit], user: Option[User])(
    zio: IO[Throwable, A],
  ): IO[Throwable, A] =
    zio.foldCauseZIO(
      // The original `Cause` is logged rather than a `Cause.die` rebuilt from the throwable: the rebuilt one carries
      // the ZIO fiber trace of this line instead of the one where the defect was actually raised, which is the only
      // part of the report that says where to look.
      //
      // The predicate is shape-precise rather than a bare `cause.dieOption`, which is tree-wide (`find { case Die =>
      // }`). On a composite `Cause.Then(Fail(e), Die(t))` -- a finalizer dying alongside a typed rejection -- the
      // bare lookup matched, so `tapError` fired *and* this branch fired: two entries for one call, and the typed
      // `401`/`403` swallowed into an `AssertionException` and answered as a `500`. A typed failure wins whenever the
      // cause carries one; only a cause with a defect and no failure at all is a defect here. That the two can no
      // longer both fire is a property rather than an observation: `tapError` fires exactly when
      // `cause.failureOption.isDefined`, so the `isEmpty` guard here is precisely its negation. An interrupt-only or
      // empty cause takes neither branch, which is the documented "an interrupted call produces no entry".
      cause =>
        (if (cause.failureOption.isEmpty) cause.dieOption else None) match {
          case None         => ZIO.refailCause(cause)
          case Some(defect) =>
            ZIO.logErrorCause("Defect in the security logic", cause) *>
              onRejected(BaseEndpoints.Rejection.Defect(user)) *>
              ZIO.fail(AssertionException("Defect in the security logic", defect))
        },
      ZIO.succeed(_),
    )

  private def authenticateJwt(token: String): IO[BadCredentialsException, User] =
    authenticator.authenticate(token).orElseFail(BadCredentialsException("Invalid credentials."))

  private def authenticateBasic(basic: UsernamePassword): IO[BadCredentialsException, User] =
    for {
      email <- ZIO
                 .fromEither(Email.from(basic.username))
                 .orElseFail(BadCredentialsException("Invalid credentials, email address expected."))
      password <- ZIO
                    .fromOption(basic.password)
                    .orElseFail(BadCredentialsException("Invalid credentials, missing password."))
      userAndJwt <- authenticator
                      .authenticate(email, password)
                      .orElseFail(BadCredentialsException("Invalid credentials."))
      (user, _) = userAndJwt
    } yield user
}

object BaseEndpoints {
  val layer = ZLayer.derive[BaseEndpoints]

  /** The `Retry-After` of every retryable `503` (client contract: `docs/03-endpoints/service-unavailable.md`). */
  val retryAfterSeconds: Int = 5

  val notProcessedHeader: String = "DSP-Not-Processed"

  private[webapi] val serviceUnavailableCode: String = "service_unavailable"
  private val writeOutcomeUnknownCode: String        = "write_outcome_unknown"

  /**
   * The answer to a request whose triplestore call lost its connection, a defect or a typed failure alike. Without
   * `DSP-Not-Processed`: the request may have changed data before the connection broke.
   */
  val triplestoreConnectionLostMessage: String =
    s"DSP-API lost its connection to the triplestore while processing this request, which may or may not have taken effect. Retry after $retryAfterSeconds seconds."

  /** [[triplestoreConnectionLostMessage]] in the JSON body every error output of this API uses. */
  val triplestoreConnectionLostBody: String = ErrorResponse(triplestoreConnectionLostMessage).toJson

  /** What [[BaseEndpoints.selfOrSystemAdminPolicyEndpoint]] hands the handler: the caller and the user the path names. */
  final case class UserTarget(caller: User, userIri: UserIri)

  /**
   * Why [[BaseEndpoints.bearerSystemAdminEndpoint]] turned a caller away, for a surface that has to attribute the
   * attempt. Deliberately not an outcome vocabulary: the naming and the log shape belong to the surface, this only
   * carries the distinctions the security logic is the last place to know.
   */
  enum Rejection {

    /** No credentials, or credentials that did not authenticate. No identity to attribute. */
    case Unauthenticated

    /** Authenticated, but not a SystemAdmin -- the one rejection that still knows who was refused. */
    case NotSystemAdmin(user: User)

    /** A bug in the security logic itself, answered as a `500`. The user is known if authentication had passed. */
    case Defect(user: Option[User])
  }

  private[webapi] final case class WriteFailureAnswer(status: StatusCode, headers: List[Header], body: ErrorResponse)
  private[webapi] object WriteFailureAnswer {
    private val retryAfter   = Header(HeaderNames.RetryAfter, retryAfterSeconds.toString)
    private val notProcessed = Header(notProcessedHeader, "true")

    def of(failure: WriteFailure): WriteFailureAnswer = failure match {
      case WriteFailure.NotSent(false) =>
        WriteFailureAnswer(
          StatusCode.ServiceUnavailable,
          List(retryAfter, notProcessed),
          ErrorResponse.coded(
            serviceUnavailableCode,
            s"DSP-API is still busy with other changes and did not process this request. Retry after $retryAfterSeconds seconds.",
          ),
        )
      case WriteFailure.NotSent(true) =>
        WriteFailureAnswer(
          StatusCode.ServiceUnavailable,
          List(retryAfter),
          ErrorResponse.coded(
            writeOutcomeUnknownCode,
            "DSP-API is still busy with other changes and could not finish this request. A part of it may have been saved: check before repeating it.",
          ),
        )
      case WriteFailure.OutcomeUnknown =>
        WriteFailureAnswer(
          StatusCode.GatewayTimeout,
          Nil,
          ErrorResponse.coded(
            writeOutcomeUnknownCode,
            "Saving took too long to wait for the result. The change may or may not have been saved: check before repeating it.",
          ),
        )
    }
  }

  private[webapi] final case class CodedError(code: String, message: String, details: Map[String, String])
  private[webapi] object CodedError {
    given JsonCodec[CodedError] = DeriveJsonCodec.gen[CodedError]
  }

  private[webapi] final case class ErrorResponse(message: String, errors: Option[List[CodedError]] = None)
  private[webapi] object ErrorResponse {
    implicit val codec: JsonCodec[ErrorResponse] = DeriveJsonCodec.gen[ErrorResponse]

    def coded(code: String, message: String): ErrorResponse =
      ErrorResponse(message, Some(List(CodedError(code, message, Map.empty))))
  }
}
