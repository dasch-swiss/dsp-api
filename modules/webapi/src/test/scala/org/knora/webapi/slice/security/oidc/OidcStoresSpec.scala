/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class OidcStoresSpec extends ZIOSpecDefault {

  private val store = SingleUseStore.make[String, String](1.minute, capacity = 2)

  private val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
  private val binding  = SignInBinding.unsafeFrom("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM")

  def spec: Spec[Any, Any] = suite("OIDC stores")(
    suite("SingleUseStore")(
      test("an entry is taken once") {
        for {
          s      <- store
          _      <- s.put("key", "value")
          first  <- s.take("key")
          second <- s.take("key")
        } yield assertTrue(first.contains("value"), second.isEmpty)
      },
      test("of concurrent takes of the same key exactly one wins") {
        ZIO
          .replicateZIO(100)(
            for {
              s     <- store
              _     <- s.put("key", "value")
              taken <- ZIO.foreachPar(List.fill(8)("key"))(key => ZIO.yieldNow *> s.take(key))
            } yield taken.count(_.isDefined),
          )
          .map(winners => assertTrue(winners.forall(_ == 1)))
      },
      test("an entry is returned until its time to live has passed") {
        for {
          s      <- store
          _      <- s.put("a", "value")
          _      <- s.put("b", "value")
          _      <- TestClock.adjust(1.minute.minus(1.milli))
          before <- s.take("a")
          _      <- TestClock.adjust(1.milli)
          after  <- s.take("b")
        } yield assertTrue(before.contains("value"), after.isEmpty)
      },
      test("past capacity a put fails, and expired entries free their place") {
        for {
          s     <- store
          _     <- s.put("a", "value")
          _     <- s.put("b", "value")
          full  <- s.put("c", "value").exit
          _     <- TestClock.adjust(1.minute)
          freed <- s.put("c", "value").exit
        } yield assertTrue(full == Exit.fail(SingleUseStore.Full), freed == Exit.unit)
      },
    ),
    test("a login attempt lives ten minutes") {
      val attempt = LoginAttempt("nonce", "verifier", binding)
      for {
        attempts <- OidcLoginAttempts.make(capacity = 10)
        _        <- attempts.put("a", attempt)
        _        <- attempts.put("b", attempt)
        _        <- TestClock.adjust(10.minutes.minus(1.milli))
        before   <- attempts.take("a")
        _        <- TestClock.adjust(1.milli)
        after    <- attempts.take("b")
      } yield assertTrue(before.contains(attempt), after.isEmpty)
    },
    test("a handoff code is redeemed for its token within sixty seconds, as 32 random bytes in unpadded base64url") {
      for {
        codes  <- OidcHandoffCodes.make(capacity = 10)
        a      <- codes.issue(Handoff("token-a", binding))
        b      <- codes.issue(Handoff("token-b", binding))
        _      <- TestClock.adjust(60.seconds.minus(1.milli))
        before <- codes.redeem(a, Some(verifier))
        _      <- TestClock.adjust(1.milli)
        after  <- codes.redeem(b, Some(verifier))
      } yield assertTrue(before.contains("token-a"), after.isEmpty, a != b, a.matches("[A-Za-z0-9_-]{43}"))
    },
    test("a binding is the unpadded base64url SHA-256 of its verifier, as in RFC 7636") {
      assertTrue(
        binding.isBoundTo(verifier),
        !binding.isBoundTo(verifier.reverse),
        SignInBinding.from(binding.value.dropRight(1)).isLeft,
        SignInBinding.from(binding.value + "A").isLeft,
        SignInBinding.from("+" + binding.value.drop(1)).isLeft,
      )
    },
  )
}
