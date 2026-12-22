/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service.maintenance

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.store.triplestore.api.HeldFuseki
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService

@RunWith(classOf[DspZTestJUnitRunner])
class ReplaceUserIriActionUnknownOutcomeSpec extends ZIOSpecDefault {

  private val oldIri = UserIri.unsafeFrom("http://rdfh.ch/users/old-user")
  private val newIri = UserIri.unsafeFrom("http://rdfh.ch/users/new-user")

  val spec: Spec[Any, Any] = suite("ReplaceUserIriAction with an unknown outcome")(
    test("clears the caches again once the update is done") {
      for {
        held    <- ZIO.service[HeldFuseki]
        exists   = Iterator(true, false)
        _       <- held.answerReads(_ => s"""{"boolean":${exists.next()}}""")
        manager <- ZIO.service[CacheManager]
        cache   <- manager.createCache[String, String]("spec")
        action  <- ZIO.serviceWith[TriplestoreService](ReplaceUserIriAction(_, manager))
        running <- RequestWrites.recorded(action.execute(oldIri, newIri, TestDataFactory.User.rootUser)).fork
        _       <- held.awaitReceived(1)
        _       <- TestClock.adjust(120.seconds)
        unknown <- running.await
        _        = cache.put("stale", "user")
        _       <- held.answer(HeldFuseki.Answer.Success)
        _       <- ZIO.succeed(cache.get("stale")).repeatUntil(_.isEmpty)
      } yield assertTrue(unknown.isFailure)
    },
  ).provide(HeldFuseki.layer, CacheManager.layer) @@ TestAspect.timeout(30.seconds)
}
