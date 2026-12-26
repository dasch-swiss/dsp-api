/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.e2ez

import sttp.client4.*
import zio.*
import zio.json.ast.Json

import org.knora.webapi.e2ez.ValueHasXmlTestSupport.*
import org.knora.webapi.sharedtestdata.SharedTestDataADM.anythingUser1
import org.knora.webapi.sharedtestdata.SharedTestDataADM.rootUser
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.testservices.ResponseOps.assert200
import org.knora.webapi.testservices.TestApiClient

object LinkTestSupport {

  private val linkProperty = "anything:hasOtherThingValue"

  private def linkJson(target: String, comment: Option[String], valueIri: Option[String]): Json.Obj =
    Json.Obj(
      Chunk[(String, Json)](
        "@type"                           -> Json.Str("knora-api:LinkValue"),
        "knora-api:linkValueHasTargetIri" -> Json.Obj("@id" -> Json.Str(target)),
      ) ++ comment.map(c => "knora-api:valueHasComment" -> Json.Str(c)) ++ valueIri.map(v => "@id" -> Json.Str(v)),
    )

  def createLink(source: String, target: String): RIO[TestApiClient, String] =
    createValue(source, linkJson(target, None, None), linkProperty)

  def editLink(source: String, link: String, target: String, comment: String): RIO[TestApiClient, String] =
    TestApiClient
      .putJsonLdDocument(
        uri"/v2/values",
        valueRequest(source, linkProperty, linkJson(target, Some(comment), Some(link))),
        anythingUser1,
      )
      .flatMap(_.assert200)
      .flatMap(iriOf)

  def deleteLink(source: String, link: String): RIO[TestApiClient, Unit] =
    deleteValue(
      source,
      linkProperty,
      Json.Obj("@id" -> Json.Str(link), "@type" -> Json.Str("knora-api:LinkValue")),
    )

  def deleteValue(resource: String, property: String, value: Json.Obj): RIO[TestApiClient, Unit] =
    TestApiClient
      .postJsonLd(uri"/v2/values/delete", valueRequest(resource, property, value), rootUser)
      .flatMap(_.assert200)
      .unit

  private def valueRequest(resource: String, property: String, value: Json.Obj): String =
    Json
      .Obj(
        "@id"      -> Json.Str(resource),
        "@type"    -> Json.Str("anything:Thing"),
        property   -> value,
        "@context" -> context,
      )
      .toString

  def deleteThing(resource: String): RIO[TestApiClient & TriplestoreService, Unit] =
    resourceRequest(resource, "anything:Thing")
      .flatMap(TestApiClient.postJsonLd(uri"/v2/resources/delete", _, rootUser))
      .flatMap(_.assert200)
      .unit

  def eraseThing(resource: String): RIO[TestApiClient & TriplestoreService, Unit] =
    eraseResource(resource, "anything:Thing")

  def eraseResource(resource: String, resourceClass: String): RIO[TestApiClient & TriplestoreService, Unit] =
    requestErasure(resource, resourceClass).flatMap(_.assert200).unit

  def requestErasure(
    resource: String,
    resourceClass: String = "anything:Thing",
  ): RIO[TestApiClient & TriplestoreService, Response[Either[String, String]]] =
    resourceRequest(resource, resourceClass)
      .flatMap(TestApiClient.postJsonLd(uri"/v2/resources/erase", _, rootUser))

  private def resourceRequest(resource: String, resourceClass: String): RIO[TriplestoreService, String] =
    selectFirst(
      s"SELECT ?d WHERE { GRAPH <$dataGraph> { <$resource> <${kb}lastModificationDate> ?d } }",
      "d",
    ).map { modified =>
      Json
        .Obj(
          Chunk[(String, Json)](
            "@id"      -> Json.Str(resource),
            "@type"    -> Json.Str(resourceClass),
            "@context" -> context,
          ) ++ modified.map(date =>
            "knora-api:lastModificationDate" -> Json.Obj(
              "@type"  -> Json.Str("http://www.w3.org/2001/XMLSchema#dateTimeStamp"),
              "@value" -> Json.Str(date),
            ),
          ),
        )
        .toString
    }

  def describeWithOtherProperty(linkValue: String): RIO[TriplestoreService, Unit] = {
    val predicate = "http://www.w3.org/1999/02/22-rdf-syntax-ns#predicate"
    update(
      s"""DELETE { GRAPH <$dataGraph> { <$linkValue> <$predicate> ?p } }
         |INSERT { GRAPH <$dataGraph> { <$linkValue> <$predicate> <${kb}isSequenceOf> } }
         |WHERE { GRAPH <$dataGraph> { <$linkValue> <$predicate> ?p } }""".stripMargin,
    )
  }

  def linkValuesTo(target: String): RIO[TriplestoreService, Set[String]] =
    select(
      s"SELECT ?v WHERE { GRAPH ?g { ?v <http://www.w3.org/1999/02/22-rdf-syntax-ns#object> <$target> } }",
    ).map(_.getCol("v").toSet)

  def mentionedAnywhere(iri: String): RIO[TriplestoreService, Boolean] =
    ask(s"ASK { GRAPH ?g { { <$iri> ?p ?o } UNION { ?s ?q <$iri> } } }")
}
