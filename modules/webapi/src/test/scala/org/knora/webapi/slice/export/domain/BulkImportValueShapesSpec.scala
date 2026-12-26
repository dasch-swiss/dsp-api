/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.nio.charset.StandardCharsets.UTF_8

import org.knora.shacl.RdfData
import org.knora.shacl.RdfGraphs
import org.knora.shacl.ShaclShapes
import org.knora.shacl.ShaclValidator
import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class BulkImportValueShapesSpec extends ZIOSpecDefault {

  private val userIri = "http://rdfh.ch/users/test001"

  private val prefixes =
    """PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
      |PREFIX knora-admin: <http://www.knora.org/ontology/knora-admin#>
      |PREFIX xsd: <http://www.w3.org/2001/XMLSchema#>
      |""".stripMargin

  private def value(valueClass: String, content: String) =
    s"""$prefixes
       |<$userIri> a knora-admin:User .
       |<http://rdfh.ch/9999/thing001/values/val001> a knora-base:$valueClass ;
       |  knora-base:valueCreationDate "2024-01-01T00:00:00Z"^^xsd:dateTime ;
       |  knora-base:attachedToUser <$userIri> ;
       |  knora-base:isDeleted false ;
       |  knora-base:hasPermissions "CR knora-admin:ProjectAdmin" ;
       |  knora-base:valueHasString "a value" ;
       |  $content .
       |""".stripMargin

  private def interval(start: String, end: String) =
    value(
      "IntervalValue",
      s"""knora-base:valueHasIntervalStart "$start"^^xsd:decimal ; knora-base:valueHasIntervalEnd "$end"^^xsd:decimal""",
    )

  private def color(code: String) = value("ColorValue", s"""knora-base:valueHasColor "$code"""")

  private def readResource(path: String): Task[String] =
    ZIO.scoped(
      ZIO
        .fromAutoCloseable(ZIO.attemptBlocking(getClass.getClassLoader.getResourceAsStream(path)))
        .mapAttempt(in => String(in.readAllBytes(), UTF_8)),
    )

  private val dataShapes       = readResource("shacl/data-shapes.ttl")
  private val bulkImportShapes =
    readResource("shacl/bulk-import-shapes.ttl").map(_.replace("urn:placeholder:userIri", userIri))

  private def report(data: String, shapes: NonEmptyChunk[String]): Task[Option[String]] =
    readResource("knora-ontologies/knora-base.ttl").flatMap(knoraBase =>
      ShaclValidator
        .validate(
          RdfGraphs(
            ontologies = NonEmptyChunk(RdfData.InMemoryTurtle(knoraBase, "http://www.knora.org/ontology/knora-base")),
            data = NonEmptyChunk(RdfData.InMemoryTurtle(data, "urn:test-data")),
          ),
          ShaclShapes(
            ontologyShapes = NonEmptyChunk(RdfData.InMemoryTurtle("", "urn:no-op-shapes")),
            dataShapes = shapes.zipWithIndex.map((ttl, i) => RdfData.InMemoryTurtle(ttl, s"urn:data-shapes:$i")),
          ),
        )
        .either
        .map(_.left.toOption.map(_.message)),
    )

  private def dataImport(data: String) =
    dataShapes.zip(bulkImportShapes).flatMap((common, bulk) => report(data, NonEmptyChunk(common, bulk)))

  private def migrationImport(data: String) = dataShapes.flatMap(common => report(data, NonEmptyChunk(common)))

  override val spec: Spec[Any, Any] = suite("The data import")(
    test("rejects an interval that starts or ends before 0") {
      checkAll(Gen.fromIterable(List(("-1", "2"), ("-2", "-1")))) { case (start, end) =>
        dataImport(interval(start, end)).map(r => assertTrue(r.exists(_.contains("must not be negative"))))
      }
    },
    test("rejects an interval that ends before it starts") {
      dataImport(interval("2.5", "2.4")).map(r => assertTrue(r.exists(_.contains("must not be before its start"))))
    },
    test("accepts an interval that starts at 0 or ends when it starts") {
      checkAll(Gen.fromIterable(List(("0", "0"), ("2.5", "2.5"), ("0", "7"), ("9.5", "10")))) { case (start, end) =>
        dataImport(interval(start, end)).map(r => assertTrue(r.isEmpty))
      }
    },
    test("rejects a color that is not a hexadecimal color code") {
      checkAll(Gen.fromIterable(List("red", "", "ff3333", "#ff33", "#gg3333", "#ff3333\\n", "#f33\\n"))) { code =>
        dataImport(color(code)).map(r => assertTrue(r.exists(_.contains("hexadecimal color code"))))
      }
    },
    test("accepts a hexadecimal color code of three or six digits") {
      checkAll(Gen.fromIterable(List("#ff3333", "#FFF")))(code =>
        dataImport(color(code)).map(r => assertTrue(r.isEmpty)),
      )
    },
    test("has rules for intervals and colors that the migration import does not have") {
      checkAll(Gen.fromIterable(List(interval("2.5", "2.4"), interval("-2", "-1"), color("red"))))(data =>
        migrationImport(data).map(r => assertTrue(r.isEmpty)),
      )
    },
  )
}
