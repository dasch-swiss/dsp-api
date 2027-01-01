/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.e2e.v2

import org.junit.runner.RunWith
import sttp.client4.*
import zio.*
import zio.test.*

import scala.language.implicitConversions

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.E2EZSpec
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.rdf.JsonLDKeywords
import org.knora.webapi.sharedtestdata.SharedTestDataADM.*
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.testservices.ResponseOps.*
import org.knora.webapi.testservices.TestApiClient
import org.knora.webapi.testservices.TestDspIngestClient
import org.knora.webapi.testservices.TestResourcesApiClient

@RunWith(classOf[DspZTestJUnitRunner])
class FileOfOneResourceE2ESpec extends E2EZSpec {

  override def rdfDataObjects: List[RdfDataObject] = List(anythingRdfData)

  private final case class Picture(iri: String, valueIri: String)

  private val context =
    """"@context": {
      |  "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
      |  "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
      |  "xsd": "http://www.w3.org/2001/XMLSchema#",
      |  "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
      |}""".stripMargin

  private val upload = TestDspIngestClient.createImageAsset(anythingShortcode).map(_.internalFilename)

  private def fileValue(filename: String, valueIri: Option[String] = None, comment: Option[String] = None) =
    s""""knora-api:hasStillImageFileValue": {
       |  ${valueIri.fold("")(iri => s""""@id": "$iri",""")}
       |  "@type": "knora-api:StillImageFileValue",
       |  ${comment.fold("")(text => s""""knora-api:valueHasComment": "$text",""")}
       |  "knora-api:fileValueHasFilename": "$filename"
       |}""".stripMargin

  private def postPicture(filename: String) =
    TestApiClient.postJsonLdDocument(
      uri"/v2/resources",
      s"""{
         |  "@type": "anything:ThingPicture",
         |  "knora-api:attachedToProject": { "@id": "http://rdfh.ch/projects/$anythingShortcode" },
         |  "rdfs:label": "a picture",
         |  ${fileValue(filename)},
         |  $context
         |}""".stripMargin,
      anythingUser1,
    )

  private def readPicture(iri: String) =
    for {
      resource <-
        TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(iri), anythingAdminUser).flatMap(_.assert200)
      value <- ZIO.fromEither(
                 resource.body.getRequiredObject("http://api.knora.org/ontology/knora-api/v2#hasStillImageFileValue"),
               )
      valueIri <- ZIO.fromEither(value.getRequiredString(JsonLDKeywords.ID))
    } yield (Picture(iri, valueIri), value)

  private def createPicture(filename: String) =
    for {
      created      <- postPicture(filename).flatMap(_.assert200)
      iri          <- ZIO.fromEither(created.body.getRequiredString(JsonLDKeywords.ID))
      (picture, _) <- readPicture(iri)
    } yield picture

  private def updateValue(picture: Picture, value: String) =
    TestApiClient.putJsonLd(
      uri"/v2/values",
      s"""{ "@id": "${picture.iri}", "@type": "anything:ThingPicture", $value, $context }""",
      anythingUser1,
    )

  private def updateFile(picture: Picture, filename: String, comment: Option[String] = None) =
    updateValue(picture, fileValue(filename, Some(picture.valueIri), comment))

  private def updatePermissions(picture: Picture, permissions: String) =
    updateValue(
      picture,
      s""""knora-api:hasStillImageFileValue": {
         |  "@id": "${picture.valueIri}",
         |  "@type": "knora-api:StillImageFileValue",
         |  "knora-api:hasPermissions": "$permissions"
         |}""".stripMargin,
    )

  private def remove(route: String, picture: Picture) =
    for {
      resource <- TestResourcesApiClient.getResource(ResourceIri.unsafeFrom(picture.iri), anythingAdminUser)
      body     <- resource.assert200
      date      = body.body
               .getObject("http://api.knora.org/ontology/knora-api/v2#lastModificationDate")
               .toOption
               .flatten
               .flatMap(_.getRequiredString(JsonLDKeywords.VALUE).toOption)
      _ <- TestApiClient
             .postJsonLd(
               uri"/v2/resources/$route",
               s"""{ "@id": "${picture.iri}", "@type": "anything:ThingPicture",
                  |  ${date.fold("")(d =>
                   s""""knora-api:lastModificationDate": { "@type": "xsd:dateTimeStamp", "@value": "$d" },""",
                 )}
                  |  $context }""".stripMargin,
               anythingAdminUser,
             )
             .flatMap(_.assert200)
    } yield ()

  private def giveFile(picture: Picture, filename: String) =
    ZIO.serviceWithZIO[TriplestoreService](
      _.query(
        Update(
          s"""PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
             |WITH <http://www.knora.org/data/0001/anything>
             |DELETE { <${picture.valueIri}> knora-base:internalFilename ?old }
             |INSERT { <${picture.valueIri}> knora-base:internalFilename "$filename" }
             |WHERE { <${picture.valueIri}> knora-base:internalFilename ?old }""".stripMargin,
        ),
      ),
    )

  private def belongsToAnother(filename: String) = s"The file '$filename' already belongs to another resource."

  private def renamed(filename: String) = filename.replace(".jpx", ".jp2")

  private def notFromUpload(filename: String) =
    s"The filename '${renamed(filename)}' is not the internal filename that the upload of the file returned."

  override val e2eSpec = suite("A file belongs to one resource:")(
    test("creating a resource with a file of another resource answers 400") {
      for {
        file    <- upload
        _       <- createPicture(file)
        message <- postPicture(file).flatMap(_.assert400)
      } yield assertTrue(message.contains(belongsToAnother(file)))
    },
    test("creating a value with a file of another resource answers 400") {
      for {
        file    <- upload
        _       <- createPicture(file)
        picture <- upload.flatMap(createPicture)
        message <-
          TestApiClient
            .postJsonLd(
              uri"/v2/values",
              s"""{ "@id": "${picture.iri}", "@type": "anything:ThingPicture", ${fileValue(file)}, $context }""",
              anythingUser1,
            )
            .flatMap(_.assert400)
      } yield assertTrue(message.contains(belongsToAnother(file)))
    },
    test("updating a value to a file of another resource answers 400 and changes nothing") {
      for {
        file       <- upload
        _          <- createPicture(file)
        picture    <- upload.flatMap(createPicture)
        message    <- updateFile(picture, file).flatMap(_.assert400)
        (after, _) <- readPicture(picture.iri)
      } yield assertTrue(message.contains(belongsToAnother(file)), after == picture)
    },
    test("a file that another resource replaced by a newer one still belongs to it") {
      for {
        file    <- upload
        picture <- createPicture(file)
        newer   <- upload
        _       <- updateFile(picture, newer).flatMap(_.assert200)
        message <- postPicture(file).flatMap(_.assert400)
      } yield assertTrue(message.contains(belongsToAnother(file)))
    },
    test("a resource keeps its file when its value is edited, and can return to the file of an older version") {
      for {
        file         <- upload
        picture      <- createPicture(file)
        _            <- updateFile(picture, file, Some("a comment")).flatMap(_.assert200)
        (edited, _)  <- readPicture(picture.iri)
        newer        <- upload
        _            <- updateFile(edited, newer).flatMap(_.assert200)
        (changed, _) <- readPicture(picture.iri)
        _            <- updateFile(changed, file).flatMap(_.assert200)
      } yield assertCompletes
    },
    test("the values of resources that already share a file can be edited") {
      for {
        file            <- upload
        _               <- createPicture(file)
        picture         <- upload.flatMap(createPicture)
        _               <- giveFile(picture, file)
        _               <- updateFile(picture, file, Some("a comment")).flatMap(_.assert200)
        (edited, value) <- readPicture(picture.iri)
        _               <- updatePermissions(edited, "CR knora-admin:Creator|V knora-admin:KnownUser").flatMap(_.assert200)
      } yield assertTrue(
        value.getRequiredString("http://api.knora.org/ontology/knora-api/v2#valueHasComment") == Right("a comment"),
      )
    },
    test("a file of a resource marked as deleted still belongs to it, a file of an erased resource is free") {
      for {
        deletedFile <- upload
        deleted     <- createPicture(deletedFile)
        _           <- remove("delete", deleted)
        message     <- postPicture(deletedFile).flatMap(_.assert400)
        erasedFile  <- upload
        erased      <- createPicture(erasedFile)
        _           <- remove("erase", erased)
        _           <- postPicture(erasedFile).flatMap(_.assert200)
      } yield assertTrue(message.contains(belongsToAnother(deletedFile)))
    },
    test("the file of an older version is free after the value's history was erased") {
      for {
        file        <- upload
        picture     <- createPicture(file)
        newer       <- upload
        _           <- updateFile(picture, newer).flatMap(_.assert200)
        (edited, _) <- readPicture(picture.iri)
        _           <- TestApiClient
               .postJsonLd(
                 uri"/v2/values/erasehistory",
                 s"""{ "@id": "${edited.iri}", "@type": "anything:ThingPicture",
                    |  "knora-api:hasStillImageFileValue": {
                    |    "@id": "${edited.valueIri}", "@type": "knora-api:StillImageFileValue"
                    |  }, $context }""".stripMargin,
                 rootUser,
               )
               .flatMap(_.assert200)
        _ <- postPicture(file).flatMap(_.assert200)
        _ <- postPicture(newer).flatMap(_.assert400)
      } yield assertCompletes
    },
    test("a filename other than the one that the upload returned answers 400") {
      for {
        file    <- upload
        picture <- upload.flatMap(createPicture)
        created <- postPicture(renamed(file)).flatMap(_.assert400)
        updated <- updateFile(picture, renamed(file)).flatMap(_.assert400)
        _       <- postPicture(file).flatMap(_.assert200)
      } yield assertTrue(created.contains(notFromUpload(file)), updated.contains(notFromUpload(file)))
    },
    test("a resource keeps an older filename when its value is edited") {
      for {
        file    <- upload
        picture <- createPicture(file)
        _       <- giveFile(picture, renamed(file))
        _       <- updateFile(picture, renamed(file), Some("a comment")).flatMap(_.assert200)
      } yield assertCompletes
    },
    test("only one of several simultaneous requests gets the file") {
      for {
        file      <- upload
        responses <- ZIO.foreachPar(1 to 5)(_ => postPicture(file))
      } yield assertTrue(
        responses.count(_.code.code == 200) == 1,
        responses.count(_.code.code == 400) == 4,
      )
    },
  )
}
