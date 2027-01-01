/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.repo.service

import zio.Task

import org.knora.sparqlbuilder.ValidIri
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.store.triplestore.api.TriplestoreService

abstract class CachingEntityRepo[E <: EntityWithId[Id], Id <: StringValue & ValidIri](
  private val triplestore: TriplestoreService,
  private val mapper: RdfEntityMapper[E],
  private val cache: EntityCache[Id, E],
) extends AbstractEntityRepo[E, Id](triplestore, mapper) {

  override def findById(id: Id): Task[Option[E]] = cache.getOrLoad(id)(super.findById(id))

  override def save(entity: E): Task[E] = cache.evictAround(entity.id)(super.save(entity))

  override def delete(entity: E): Task[Unit] = cache.evictAround(entity.id)(super.delete(entity))
}
