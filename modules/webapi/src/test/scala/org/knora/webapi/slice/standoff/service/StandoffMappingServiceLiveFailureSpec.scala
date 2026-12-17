/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.standoff.service

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.Assertion.containsString
import zio.test.Assertion.fails
import zio.test.Assertion.hasMessage
import zio.test.Assertion.isSubtype
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assert

import dsp.errors.BadRequestException
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.admin.repo.LicenseRepo
import org.knora.webapi.slice.admin.repo.service.KnoraProjectRepoLive
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.service.StandoffEntityInfoServiceLive
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheLive
import org.knora.webapi.slice.ontology.repo.service.OntologyRepoLive
import org.knora.webapi.store.iiif.impl.SipiServiceMock
import org.knora.webapi.store.triplestore.api.TriplestoreServiceInMemory

@RunWith(classOf[DspZTestJUnitRunner])
class StandoffMappingServiceLiveFailureSpec extends ZIOSpecDefault {

  private val unknownMappingIri = StandoffMappingIri.unsafeFrom("http://rdfh.ch/projects/0001/mappings/DoesNotExist")

  override val spec: Spec[Any, Any] = suite("StandoffMappingServiceLive failures")(
    test("fail with a BadRequestException, not a defect, for a mapping that does not exist") {
      for {
        exit <- ZIO.serviceWithZIO[StandoffMappingService](_.getMappingV2(unknownMappingIri)).exit
      } yield assert(exit)(
        fails(isSubtype[BadRequestException](hasMessage(containsString("does not exist in triplestore")))),
      )
    },
  ).provide(
    AppConfig.layer,
    CacheManager.layer,
    IriConverter.layer,
    KnoraProjectRepoLive.layer,
    KnoraProjectService.layer,
    LicenseRepo.layer,
    OntologyCacheLive.layer,
    OntologyRepoLive.layer,
    SipiServiceMock.layer,
    StandoffEntityInfoServiceLive.layer,
    StandoffMappingServiceLive.layer,
    StringFormatter.test,
    TriplestoreServiceInMemory.emptyLayer,
  )
}
