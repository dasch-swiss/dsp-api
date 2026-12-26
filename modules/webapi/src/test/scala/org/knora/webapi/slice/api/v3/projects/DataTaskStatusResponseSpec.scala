/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v3.projects

import org.junit.runner.RunWith
import sttp.apispec.Schema as ASchema
import sttp.apispec.SchemaType
import sttp.tapir.*
import sttp.tapir.docs.openapi.OpenAPIDocsInterpreter
import sttp.tapir.generic.auto.*
import sttp.tapir.json.zio.jsonBody
import zio.*
import zio.json.*
import zio.json.ast.Json
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.slice.`export`.domain.CurrentDataTask
import org.knora.webapi.slice.`export`.domain.TaskCreator

@RunWith(classOf[DspZTestJUnitRunner])
class DataTaskStatusResponseSpec extends ZIOSpecDefault {

  private val createdBySchema: Option[ASchema] =
    OpenAPIDocsInterpreter()
      .toOpenAPI(endpoint.get.out(jsonBody[DataTaskStatusResponse]), "test", "1")
      .components
      .flatMap(_.schemas.get("DataTaskStatusResponse"))
      .collect { case s: ASchema => s }
      .flatMap(_.properties.get("createdBy"))
      .collect { case s: ASchema => s }

  def spec: Spec[Any, Any] = suite("DataTaskStatusResponse OpenAPI schema")(
    test("createdBy is a plain string, with no format or pattern") {
      assertTrue(
        createdBySchema.flatMap(_.`type`).contains(List(SchemaType.String)),
        createdBySchema.flatMap(_.format).isEmpty,
        createdBySchema.flatMap(_.pattern).isEmpty,
        createdBySchema.flatMap(_.description).contains("IRI of the user or service that created the task."),
      )
    },
    test("includesAdmin is a boolean for an export and absent for an import") {
      val projectIri = TestDataFactory.someProject.id
      val creator    = TaskCreator.ByUser(TestDataFactory.User.rootUser.userIri)
      for {
        tasks <- ZIO.foreach(List(Some(true), Some(false), None))(includesAdmin =>
                   CurrentDataTask.makeNew(projectIri, creator, includesAdmin = includesAdmin),
                 )
        fields = tasks.map(
                   DataTaskStatusResponse.from(_).toJsonAST.toOption.flatMap(_.asObject).flatMap(_.get("includesAdmin")),
                 )
      } yield assertTrue(fields == List(Some(Json.Bool(true)), Some(Json.Bool(false)), None))
    },
    test("includesAssets is there from the trigger on, sizeInBytes once the export has completed") {
      for {
        task <- CurrentDataTask.makeNew(
                  TestDataFactory.someProject.id,
                  TaskCreator.ByUser(TestDataFactory.User.rootUser.userIri),
                  includesAssets = Some(false),
                )
        completed <- ZIO.fromEither(task.complete(Instant.EPOCH, Some(42)))
        fields     = List(task, completed).map(t =>
                   DataTaskStatusResponse
                     .from(t)
                     .toJsonAST
                     .toOption
                     .flatMap(_.asObject)
                     .map(o => (o.get("includesAssets"), o.get("sizeInBytes"))),
                 )
      } yield assertTrue(
        fields == List(Some((Some(Json.Bool(false)), None)), Some((Some(Json.Bool(false)), Some(Json.Num(42))))),
      )
    },
  )
}
