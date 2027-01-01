/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.repo.service

import izumi.reflect.Tag
import zio.Task
import zio.URLayer
import zio.ZIO
import zio.ZLayer

import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.infrastructure.LruCache
import org.knora.webapi.store.triplestore.api.RequestWrites

/**
 * An in-memory cache of entities by id, kept coherent with the writes of one API instance.
 *
 * A write evicts the entity, before it starts and after it ends, also when it fails or is interrupted: a write
 * that fails on the client side may still have reached the triplestore. A read caches what it loaded only when no
 * write ran in the meantime, since the read may have seen the triplestore before such a write. Without this, a
 * read that overlaps a write can put the stale entity back after the write has evicted or replaced it, and the
 * cache then serves it until the next write.
 */
final class EntityCache[I <: StringValue, E <: EntityWithId[I]](val cache: LruCache[I, E]) {

  // Counts evictions by writes, and clearings; guarded by `this`. One counter for the whole cache: a write to any
  // entity keeps the reads it overlaps from caching, which only costs a later cache miss.
  private var writes: Long = 0L

  def get(id: I): Option[E] = cache.get(id)

  /** Returns the cached entity, or loads it and caches it if no write ran while it loaded. */
  def getOrLoad(id: I)(load: Task[Option[E]]): Task[Option[E]] =
    get(id) match {
      case cached @ Some(_) => ZIO.succeed(cached)
      case None             =>
        for {
          writesBefore <- ZIO.succeed(synchronized(writes))
          loaded       <- load
          _            <- ZIO.succeed(loaded.foreach(putUnlessWrittenSince(_, writesBefore)))
        } yield loaded
    }

  /** Runs a write of the entity `id`, evicting it before the write and after it, however it ends. */
  def evictAround[A](id: I)(write: Task[A]): Task[A] =
    ZIO.succeed(evict(id)) *>
      write.ensuring(ZIO.succeed(evict(id)) *> RequestWrites.onceWritten(ZIO.succeed(evict(id))))

  private def putUnlessWrittenSince(entity: E, writesBefore: Long): Unit =
    synchronized(if (writes == writesBefore) cache.put(entity.id, entity))

  private def evict(id: I): Unit =
    synchronized { writes += 1; cache.remove(id) }

  private def clear(): Unit =
    synchronized { writes += 1; cache.clear() }
}

object EntityCache {
  def layer[I <: StringValue: Tag, E <: EntityWithId[I]: Tag](
    cacheName: String,
  ): URLayer[CacheManager, EntityCache[I, E]] =
    ZLayer.fromZIO(
      ZIO.serviceWithZIO[CacheManager](manager =>
        manager
          .createCache[I, E](cacheName)
          .map(new EntityCache(_))
          .tap(cache => manager.onClearAll(ZIO.succeed(cache.clear()))),
      ),
    )
}
