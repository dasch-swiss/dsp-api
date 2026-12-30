/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.service

import zio.*

import scala.language.strictEquality

import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.service.PredicateRepository
import org.knora.webapi.slice.ontology.repo.CountPropertyUsedWithClassQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService

final class PredicateRepositoryLive(tripleStore: TriplestoreService) extends PredicateRepository {

  def getCountForPropertyUsedNumberOfTimesWithClass(
    propertyIri: PropertyIri,
    classIri: ClassIri,
  ): Task[List[(InternalIri, Int)]] =
    tripleStore
      .query(CountPropertyUsedWithClassQuery.build(propertyIri, classIri))
      .map(_.map(row => (InternalIri(row.rowMap("subject")), row.rowMap("count").toInt)).toList)
}

object PredicateRepositoryLive {
  val layer = ZLayer.derive[PredicateRepositoryLive]
}
