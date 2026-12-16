/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import java.util.LinkedHashMap
import java.util.Map as JMap

/**
 * A thread-safe in-memory map of at most `maxEntries` entries that drops the least recently used entry when full.
 * Every method, `get` included, locks the map: an access-ordered `LinkedHashMap` reorders its entries on a read.
 * Created only through `CacheManager.createCache`, so that `clearAll` reaches every cache.
 */
final class LruCache[K, V] private[infrastructure] (maxEntries: Int) {
  require(maxEntries > 0, s"maxEntries must be positive, was $maxEntries")

  private val entries = new LinkedHashMap[K, V](16, 0.75f, true) {
    override def removeEldestEntry(eldest: JMap.Entry[K, V]): Boolean = size() > maxEntries
  }

  def put(key: K, value: V): Unit = entries.synchronized(entries.put(key, value): Unit)
  def get(key: K): Option[V]      = entries.synchronized(Option(entries.get(key)))
  def remove(key: K): Unit        = entries.synchronized(entries.remove(key): Unit)
  def clear(): Unit               = entries.synchronized(entries.clear())
}
