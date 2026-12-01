/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources

import org.junit.runner.RunWith
import zio.Scope
import zio.ZIO
import zio.test.Assertion.isEmpty
import zio.test.Spec
import zio.test.TestEnvironment
import zio.test.ZIOSpecDefault
import zio.test.assert
import zio.test.assertTrue

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.slice.resources.domain.PermissionSet

/**
 * Every resource and value of an RDF test fixture links to the permission set of its permission literal, and that set
 * is defined in the sets TTL the fixture is loaded with.
 */
@RunWith(classOf[DspZTestJUnitRunner])
class PermissionSetFixturesSpec extends ZIOSpecDefault {

  private val root = Path.of("")

  private def read(file: String): String = new String(Files.readAllBytes(root.resolve(file)), StandardCharsets.UTF_8)

  private val fix = "Run `just link-permission-sets` (do not hand-edit links or sets)."

  private def problems(file: String): Either[String, List[String]] =
    for {
      entries  <- PermissionSetFixtures.entries(file, read(file))
      setsFile <- if entries.isEmpty then Right("") else PermissionSetFixtures.setsFileFor(file)
      defined  <-
        if entries.isEmpty then Right(Set.empty[String])
        else PermissionSetFixtures.definedSets(setsFile, read(setsFile))
    } yield entries.flatMap { e =>
      PermissionSet.from(e.literal) match {
        case Left(error)     => List(s"$file: ${e.subject}: '${e.literal}': $error")
        case Right(expected) =>
          val iri  = expected.iri.value
          val link =
            if e.links == List(iri) then Nil
            else List(s"$file: ${e.subject}: expected exactly one hasPermissionSet <$iri>, found ${e.links}")
          link ++ Option.when(!defined.contains(iri))(s"$file: ${e.subject}: <$iri> is not defined in $setsFile")
      }
    }

  private val files = PermissionSetFixtures.fixtureFiles(root)

  override def spec: Spec[TestEnvironment & Scope, Any] =
    suite("PermissionSetFixtures")(
      test("every scanned root contributes a fixture file") {
        val empty = PermissionSetFixtures.scannedRoots.filter(r => !files.exists(_.startsWith(s"$r/")))
        assertTrue(empty.isEmpty)
      },
      suite("every resource and value links to its permission set")(
        files.map(file =>
          test(file) {
            ZIO
              .fromEither(problems(file))
              .mapError(e => new RuntimeException(s"$e $fix"))
              .map(ps => assert(ps.map(p => s"$p $fix"))(isEmpty))
          },
        )*,
      ),
    )
}
