/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.service

import org.junit.runner.RunWith
import zio.Scope
import zio.ZIO
import zio.durationInt
import zio.test.*

import java.time.Instant
import java.util.UUID

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.InternalSchema
import org.knora.webapi.TestDataFactory
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.store.triplestoremessages.PlainStringLiteralV2
import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject
import org.knora.webapi.messages.util.ConstructResponseUtilV2
import org.knora.webapi.messages.util.rdf.JsonLD
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2Live
import org.knora.webapi.messages.v2.responder.resourcemessages.ReadResourceV2
import org.knora.webapi.messages.v2.responder.valuemessages.LinkValueContentV2
import org.knora.webapi.messages.v2.responder.valuemessages.ReadLinkValueV2
import org.knora.webapi.messages.v2.responder.valuemessages.RegionPreviewValueContentV2
import org.knora.webapi.responders.IriService
import org.knora.webapi.responders.admin.ListsResponder
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Longname
import org.knora.webapi.slice.admin.domain.model.KnoraProject.SelfJoin
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortname
import org.knora.webapi.slice.admin.domain.model.LegalInfo
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.domain.service.ProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.api.admin.model.Project
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri
import org.knora.webapi.slice.common.repo.service.PredicateObjectMapper
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.slice.ontology.smartiri.StandoffEntityInfoServiceLive
import org.knora.webapi.slice.standoff.service.StandoffMappingServiceFake
import org.knora.webapi.store.triplestore.TestDatasetBuilder.emptyDataset
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory
import org.knora.webapi.store.triplestore.defaults.BuiltInGraphs

@RunWith(classOf[DspZTestJUnitRunner])
class ReadResourcesServiceLiveSpec extends ZIOSpecDefault {

  given sf: StringFormatter = TestStringFormatter.instance

  private val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/0C-0L1kORryKzJAJxxRyRQ")

  private val dataSets: Set[RdfDataObject] = BuiltInGraphs.versionGraphLast.toSet ++ List(
    RdfDataObject(
      path = "test_data/project_ontologies/anything-onto.ttl",
      name = "http://www.knora.org/ontology/0001/anything",
    ),
    RdfDataObject(
      path = "test_data/project_data/anything-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
    RdfDataObject(
      path = "test_data/project_data/region-preview-nonrectangle-test-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
    RdfDataObject(
      path = "test_data/project_data/region-preview-cycle-test-data.ttl",
      name = "http://www.knora.org/data/0001/anything",
    ),
    RdfDataObject(
      path = "test_data/project_data/admin-data.ttl",
      name = "http://www.knora.org/data/admin",
    ),
  ).toSet

  private def readPreviews(iri: ResourceIri) =
    for {
      _        <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
      sequence <- ZIO.serviceWithZIO[ReadResourcesService](
                    _.readResourcesSequence(
                      resourceIris = Seq(iri),
                      targetSchema = ApiV2Complex,
                      requestingUser = TestDataFactory.User.rootUser,
                    ),
                  )
    } yield sequence.resources
      .flatMap(_.values.values.flatten)
      .map(_.valueContent)
      .collect { case rp: RegionPreviewValueContentV2 => rp }

  private val regionPreviewCycleSuite =
    suite("readResourcesSequence ends when region previews form a cycle")(
      test("two images whose previews point at each other's regions") {
        for {
          previews <- readPreviews(ResourceIri.unsafeFrom("http://rdfh.ch/0001/cycle-image-1"))
          preview   = previews.headOption
        } yield assertTrue(
          previews.size == 1,
          preview.flatMap(_.regionLabel).contains("cycle region 2"),
          preview.flatMap(_.fullImage).map(_.iri).contains("http://rdfh.ch/0001/cycle-image-2"),
          preview
            .flatMap(_.cropUrl)
            .contains(
              "http://0.0.0.0:1024/0001/cycleImage2.jp2/pct:10.000000,20.000000,20.000000,40.000000/max/0/default.jpg",
            ),
        )
      },
      test("an image that previews one of its own regions") {
        for {
          previews <- readPreviews(ResourceIri.unsafeFrom("http://rdfh.ch/0001/self-preview-image"))
          preview   = previews.headOption
        } yield assertTrue(
          previews.size == 1,
          preview.flatMap(_.regionLabel).contains("self preview region"),
          preview.flatMap(_.fullImage).map(_.iri).contains("http://rdfh.ch/0001/self-preview-image"),
          preview
            .flatMap(_.thumbnailUrl)
            .contains("http://0.0.0.0:1024/0001/selfPreviewImage.jp2/full/^,256/0/default.jpg"),
        )
      },
    ) @@ TestAspect.timeout(30.seconds)

  override def spec: Spec[TestEnvironment & Scope, Any] =
    suite("ReadResourcesServiceLive")(
      test("readResourcesSequence returns a ReadResourceV2 matching the triplestore data") {
        val projectADM = Project(
          id = KnoraProject.ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001"),
          shortname = Shortname.unsafeFrom("anything"),
          shortcode = Shortcode.unsafeFrom("0001"),
          longname = Some(Longname.unsafeFrom("Anything Project")),
          description = Seq(PlainStringLiteralV2("Anything Project")),
          keywords = List("arbitrary test data", "things"),
          logo = None,
          ontologies = List.empty,
          selfjoin = SelfJoin.CannotJoin,
          allowedCopyrightHolders = Set.empty,
          enabledLicenses = Set.empty,
        )

        val nestedResource = ReadResourceV2(
          resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/LOV-6aLYQFW15jwdyS51Yw"),
          label = "Uniform",
          resourceClassIri = sf.toSmartIri("http://www.knora.org/ontology/0001/anything#Thing"),
          attachedToUser = "http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q",
          projectADM = projectADM,
          permissions = "V knora-admin:UnknownUser|M knora-admin:ProjectMember",
          userPermission = Permission.ObjectAccess.ChangeRights,
          values = Map.empty,
          creationDate = Instant.parse("2016-10-17T17:16:04.916Z"),
          lastModificationDate = None,
          versionDate = None,
          deletionInfo = None,
        )

        val linkValue = ReadLinkValueV2(
          valueIri = ValueIri.unsafeFrom("http://rdfh.ch/0001/0C-0L1kORryKzJAJxxRyRQ/values/xB88vMy-Tc2ZCVh9Km7rVw"),
          attachedToUser = "http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q",
          permissions = "V knora-admin:UnknownUser|M knora-admin:ProjectMember",
          userPermission = Permission.ObjectAccess.ChangeRights,
          valueCreationDate = Instant.parse("2016-10-17T17:16:04.916Z"),
          valueHasUUID = UUID.fromString("c41f3cbc-ccbe-4dcd-9909-587d2a6eeb57"),
          valueContent = LinkValueContentV2(
            ontologySchema = InternalSchema,
            referredResourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/LOV-6aLYQFW15jwdyS51Yw"),
            referredResourceExists = true,
            isIncomingLink = false,
            nestedResource = Some(nestedResource),
            comment = None,
          ),
          valueHasRefCount = 1,
          previousValueIri = None,
          deletionInfo = None,
        )

        val expected = ReadResourceV2(
          resourceIri = resourceIri,
          label = "Sierra",
          resourceClassIri = sf.toSmartIri("http://www.knora.org/ontology/0001/anything#Thing"),
          attachedToUser = "http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q",
          projectADM = projectADM,
          permissions = "V knora-admin:UnknownUser|M knora-admin:ProjectMember",
          userPermission = Permission.ObjectAccess.ChangeRights,
          values = Map(
            sf.toSmartIri("http://www.knora.org/ontology/0001/anything#isPartOfOtherThingValue") -> Seq(linkValue),
          ),
          creationDate = Instant.parse("2016-10-17T17:16:04.916Z"),
          lastModificationDate = None,
          versionDate = None,
          deletionInfo = None,
        )

        for {
          _        <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
          sequence <- ZIO.serviceWithZIO[ReadResourcesService](
                        _.readResourcesSequence(
                          resourceIris = Seq(resourceIri),
                          targetSchema = ApiV2Complex,
                          requestingUser = TestDataFactory.User.rootUser,
                        ),
                      )
        } yield assertTrue(sequence.resources == Seq(expected))
      },
      test("readResourcesSequence augments a RegionPreviewValue with the fields computed from the region geometry") {
        val regionPreviewHostResourceIri =
          ResourceIri.unsafeFrom("http://rdfh.ch/0001/55UrkgTKR2SEQgnsLWI9mg")
        // The region's geometry is a rectangle; crop is pct:x,y,w,h (percent) at /max/, thumbnail is full/^,256.
        val expectedCropUrl =
          "http://0.0.0.0:1024/0001/B1D0OkEgfFp-Cew2Seur7Wi.jp2/pct:39.796687,24.423475,9.266166,17.576948/max/0/default.jpg"
        val expectedThumbnailUrl =
          "http://0.0.0.0:1024/0001/B1D0OkEgfFp-Cew2Seur7Wi.jp2/full/^,256/0/default.jpg"
        for {
          _        <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
          sequence <- ZIO.serviceWithZIO[ReadResourcesService](
                        _.readResourcesSequence(
                          resourceIris = Seq(regionPreviewHostResourceIri),
                          targetSchema = ApiV2Complex,
                          requestingUser = TestDataFactory.User.rootUser,
                        ),
                      )
          previews = sequence.resources
                       .flatMap(_.values.values.flatten)
                       .map(_.valueContent)
                       .collect { case rp: RegionPreviewValueContentV2 => rp }
          preview = previews.headOption
        } yield assertTrue(
          previews.size == 1,
          preview.flatMap(_.cropUrl).contains(expectedCropUrl),
          preview.flatMap(_.thumbnailUrl).contains(expectedThumbnailUrl),
          preview
            .flatMap(_.highlightBox)
            .map(b =>
              (
                b.x.bigDecimal.toPlainString,
                b.y.bigDecimal.toPlainString,
                b.w.bigDecimal.toPlainString,
                b.h.bigDecimal.toPlainString,
              ),
            )
            .contains(("39.796687", "24.423475", "9.266166", "17.576948")),
          preview.flatMap(_.fullImage).map(_.iri).contains("http://rdfh.ch/0001/a-thing-picture"),
          preview.flatMap(_.fullImage).map(_.label).contains("A thing with a picture"),
          preview.flatMap(_.fullImage).exists(_.resourceClassIri.toString.endsWith("#ThingPicture")),
          // the region reference is expanded to a bounded { @id, @type, rdfs:label }
          preview.flatMap(_.regionLabel).contains("A test region"),
          preview.flatMap(_.regionResourceClassIri).exists(_.toString.endsWith("#Region")),
          preview.flatMap(_.color).contains("#ff3333"),
          preview.flatMap(_.legalInfo).contains(LegalInfo(None, None, None)),
        )
      },
      test("readResourcesSequence computes a bounding-box crop + highlight for a polygon region") {
        val host = ResourceIri.unsafeFrom("http://rdfh.ch/0001/nonrect-preview-host")
        // polygon points (0.1,0.1),(0.3,0.1),(0.2,0.4) -> tight bbox pct 10,10,20,30
        val expectedCropUrl =
          "http://0.0.0.0:1024/0001/B1D0OkEgfFp-Cew2Seur7Wi.jp2/pct:10.000000,10.000000,20.000000,30.000000/max/0/default.jpg"
        for {
          _        <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
          sequence <- ZIO.serviceWithZIO[ReadResourcesService](
                        _.readResourcesSequence(
                          resourceIris = Seq(host),
                          targetSchema = ApiV2Complex,
                          requestingUser = TestDataFactory.User.rootUser,
                        ),
                      )
          preview = sequence.resources
                      .flatMap(_.values.values.flatten)
                      .map(_.valueContent)
                      .collectFirst { case rp: RegionPreviewValueContentV2 => rp }
        } yield assertTrue(
          preview.isDefined,
          // a non-rectangle now gets the tight bounding box of its vertices, natural aspect
          preview.flatMap(_.cropUrl).contains(expectedCropUrl),
          preview
            .flatMap(_.highlightBox)
            .map(b =>
              (
                b.x.bigDecimal.toPlainString,
                b.y.bigDecimal.toPlainString,
                b.w.bigDecimal.toPlainString,
                b.h.bigDecimal.toPlainString,
              ),
            )
            .contains(("10.000000", "10.000000", "20.000000", "30.000000")),
          preview
            .flatMap(_.thumbnailUrl)
            .contains(
              "http://0.0.0.0:1024/0001/B1D0OkEgfFp-Cew2Seur7Wi.jp2/full/^,256/0/default.jpg",
            ),
          preview.flatMap(_.fullImage).map(_.iri).contains("http://rdfh.ch/0001/a-thing-picture"),
          preview.flatMap(_.regionLabel).contains("a non-rectangle test region"),
          preview.flatMap(_.regionResourceClassIri).exists(_.toString.endsWith("#Region")),
          preview.flatMap(_.color).contains("#ff3333"),
          preview.flatMap(_.legalInfo).isDefined,
        )
      },
      test("readResourcesSequence computes a bounding-box crop + highlight for a circle (ellipse) region") {
        val host = ResourceIri.unsafeFrom("http://rdfh.ch/0001/circle-preview-host")
        // circle centre (0.5,0.5), radius (0.2,0.1) -> bbox centre +/- radius = pct 30,40,40,20
        val expectedCropUrl =
          "http://0.0.0.0:1024/0001/B1D0OkEgfFp-Cew2Seur7Wi.jp2/pct:30.000000,40.000000,40.000000,20.000000/max/0/default.jpg"
        for {
          _        <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
          sequence <- ZIO.serviceWithZIO[ReadResourcesService](
                        _.readResourcesSequence(
                          resourceIris = Seq(host),
                          targetSchema = ApiV2Complex,
                          requestingUser = TestDataFactory.User.rootUser,
                        ),
                      )
          preview = sequence.resources
                      .flatMap(_.values.values.flatten)
                      .map(_.valueContent)
                      .collectFirst { case rp: RegionPreviewValueContentV2 => rp }
        } yield assertTrue(
          preview.isDefined,
          preview.flatMap(_.cropUrl).contains(expectedCropUrl),
          preview
            .flatMap(_.highlightBox)
            .map(b =>
              (
                b.x.bigDecimal.toPlainString,
                b.y.bigDecimal.toPlainString,
                b.w.bigDecimal.toPlainString,
                b.h.bigDecimal.toPlainString,
              ),
            )
            .contains(("30.000000", "40.000000", "40.000000", "20.000000")),
          preview.flatMap(_.regionLabel).contains("a circle test region"),
          preview.flatMap(_.color).contains("#00ff00"),
        )
      },
      test("readResourcesSequence renders the computed RegionPreviewValue fields into the JSON-LD response body") {
        val regionPreviewHostResourceIri =
          ResourceIri.unsafeFrom("http://rdfh.ch/0001/55UrkgTKR2SEQgnsLWI9mg")
        for {
          appConfig <- ZIO.service[AppConfig]
          _         <- ZIO.serviceWithZIO[TriplestoreService](_.insertDataIntoTriplestore(dataSets.toList, false))
          sequence  <- ZIO.serviceWithZIO[ReadResourcesService](
                        _.readResourcesSequence(
                          resourceIris = Seq(regionPreviewHostResourceIri),
                          targetSchema = ApiV2Complex,
                          requestingUser = TestDataFactory.User.rootUser,
                        ),
                      )
          body = sequence.format(JsonLD, ApiV2Complex, Set.empty, appConfig)
        } yield assertTrue(
          body.contains("hasPreviewUrl"),
          body.contains("pct:39.796687,24.423475,9.266166,17.576948/max/0/default.jpg"),
          body.contains("hasThumbnailUrl"),
          body.contains("full/^,256/0/default.jpg"),
          body.contains("hasHighlightBoxX"),
          body.contains("hasHighlightBoxH"),
          // precise: #ff3333 is the object of hasPreviewColor (a bare string), not merely present somewhere
          "\"[^\"]*hasPreviewColor\"\\s*:\\s*\"#ff3333\"".r.findFirstIn(body).isDefined,
          body.contains("hasFullImage"),
          body.contains("http://rdfh.ch/0001/a-thing-picture"),
          // isRegionPreviewOf is now a bounded reference (an object) carrying the region's label
          body.contains("A test region"),
          "\"[^\"]*isRegionPreviewOf\"\\s*:\\s*\\{".r.findFirstIn(body).isDefined,
          // crop/thumbnail must be xsd:anyURI typed literals (Phase 3.1 <-> Phase 7 datatype match)
          body.contains("xsd:anyURI"),
          // the v1 computed iiifUrl term is gone
          !body.contains("iiifUrl"),
        )
      },
      regionPreviewCycleSuite,
    ).provide(
      AppConfig.layer,
      CacheManager.layer,
      ConstructResponseUtilV2.layer,
      emptyDataset,
      IriConverter.layer,
      IriService.layer,
      KnoraProjectRepoLive.layer,
      KnoraProjectService.layer,
      LicenseRepo.layer,
      ListsResponder.layer,
      OntologyCacheLive.layer,
      OntologyRepoLive.layer,
      StandoffEntityInfoServiceLive.layer,
      TestDefinitionIris.smartIriViewLayer,
      PredicateObjectMapper.layer,
      ProjectService.layer,
      ReadResourcesServiceLive.layer,
      StandoffMappingServiceFake.layer,
      StandoffTagUtilV2Live.layer,
      TestStringFormatter.layer,
      TriplestoreServiceInMemory.layer,
    )
}
