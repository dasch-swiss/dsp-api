/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import zio.*

/** Creates the named in-memory caches and empties them all on `clearAll`. */
final case class CacheManager(
  knownCaches: Ref[Map[String, LruCache[?, ?]]],
  clearHooks: Ref[List[UIO[Unit]]],
) {

  /** Creates an empty cache; dies with an `IllegalArgumentException` if a cache of that name exists. */
  def createCache[K, V](name: String, maxEntries: Int = CacheManager.defaultMaxEntries): UIO[LruCache[K, V]] =
    ZIO.suspendSucceed {
      val cache = LruCache[K, V](maxEntries)
      knownCaches.modify { caches =>
        if (caches.contains(name)) (false, caches) else (true, caches + (name -> cache))
      }.flatMap { created =>
        if (created) ZIO.succeed(cache)
        else ZIO.die(new IllegalArgumentException(s"A cache named '$name' already exists"))
      }
    }

  /** For in-memory state that is not an [[LruCache]] but must be dropped with the caches, e.g. on a triplestore reset. */
  def onClearAll(clear: UIO[Unit]): UIO[Unit] = clearHooks.update(clear :: _)

  def clearAll(): UIO[Unit] =
    knownCaches.get.flatMap(caches => ZIO.succeed(caches.values.foreach(_.clear()))) *>
      clearHooks.get.flatMap(ZIO.foreachDiscard(_)(identity))
}

object CacheManager {

  val defaultMaxEntries: Int = 1_000

  val layer: ULayer[CacheManager] = ZLayer.fromZIO(
    Ref.make(Map.empty[String, LruCache[?, ?]]).zipWith(Ref.make(List.empty[UIO[Unit]]))(CacheManager(_, _)),
  )
}
