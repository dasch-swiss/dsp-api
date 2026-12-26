/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.model

import org.junit.runner.RunWith
import zio.json.EncoderOps
import zio.json.ast.Json
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory.User.rootUser
import org.knora.webapi.messages.admin.responder.usersmessages.UserInformationType
import org.knora.webapi.slice.api.admin.model.UserDto

@RunWith(classOf[DspZTestJUnitRunner])
class UserSpec extends ZIOSpecDefault {
  private val validPassword   = "pass-word"
  private val validGivenName  = "John"
  private val validFamilyName = "Rambo"

  private val systemAdminSuite = suite("systemAdmin in the user response")(
    test("is present, true or false, where the permissions are filled in") {
      check(Gen.boolean, Gen.elements(UserInformationType.Full, UserInformationType.Restricted)) {
        (isAdmin, infoType) =>
          val user = rootUser.copy(systemAdmin = Some(isAdmin))
          assertTrue(userJson(user.ofType(infoType)).get("systemAdmin").contains(Json.Bool(isAdmin)))
      }
    },
    test("is absent, for admins and others alike, where the permissions are stripped") {
      check(Gen.boolean, Gen.elements(UserInformationType.Public, UserInformationType.Short)) { (isAdmin, infoType) =>
        val user = rootUser.copy(systemAdmin = Some(isAdmin))
        assertTrue(!userJson(user.ofType(infoType)).contains("systemAdmin"))
      }
    },
  )

  private def userJson(user: User): Json.Obj =
    UserDto.from(user).toJsonAST.toOption.flatMap(_.asObject).getOrElse(Json.Obj.empty)

  private val emailSuite = suite("Email")(
    test("Email must be a correct email address") {
      assertTrue(Email.from("j.doe@example.com").isRight)
    },
    test("Email must not be empty") {
      assertTrue(Email.from("").isLeft)
    },
    test("Email must not be a username") {
      assertTrue(Email.from("j.doe").isLeft)
    },
  )

  private val givenNameSuite = suite("GivenName")(
    test("pass an empty value and return an error") {
      assertTrue(GivenName.from("") == Left("GivenName cannot be empty."))
    },
    test("pass a valid value and successfully create value object") {
      assertTrue(GivenName.from(validGivenName).isRight)
    },
  )

  private val familyNameSuite = suite("FamilyName")(
    test("pass an empty value and return an error") {
      assertTrue(FamilyName.from("") == Left("FamilyName cannot be empty."))
    },
    test("pass a valid value and successfully create value object") {
      assertTrue(FamilyName.from(validFamilyName).isRight)
    },
  )

  private val passwordSuite = suite("Password")(
    test("pass an empty value and return an error") {
      assertTrue(Password.from("") == Left("Password cannot be empty."))
    },
    test("pass a valid value and successfully create value object") {
      assertTrue(Password.from(validPassword).isRight)
    },
  )

  private val passwordHashSuite = suite("PasswordHash")(
    test("pass an empty value and return an error") {
      assertTrue(PasswordHash.from("") == Left("Password cannot be empty."))
    },
    test("pass an invalid password strength value and return an error") {
      assertTrue(PasswordStrength.from(-1) == Left("PasswordStrength is invalid."))
    },
    test("pass a valid password strength value and create value object") {
      assertTrue(PasswordStrength.from(12).isRight)
    },
  )

  val spec: Spec[Any, Any] = suite("UserSpec")(
    systemAdminSuite,
    emailSuite,
    givenNameSuite,
    familyNameSuite,
    passwordSuite,
    passwordHashSuite,
  )
}
