/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import scala.util.Try

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class LruCacheSpec extends ZIOSpecDefault {

  val spec = suite("LruCache should")(
    test("return what was put, and nothing for an unknown key") {
      val cache = LruCache[String, Int](2)
      cache.put("one", 1)
      assertTrue(cache.get("one").contains(1), cache.get("two").isEmpty)
    },
    test("drop the least recently used entry when full") {
      val cache = LruCache[String, Int](2)
      cache.put("one", 1)
      cache.put("two", 2)
      cache.put("three", 3)
      assertTrue(cache.get("one").isEmpty, cache.get("two").contains(2), cache.get("three").contains(3))
    },
    test("keep a recently read entry and drop the one read least recently") {
      val cache = LruCache[String, Int](2)
      cache.put("one", 1)
      cache.put("two", 2)
      cache.get("one")
      cache.put("three", 3)
      assertTrue(cache.get("one").contains(1), cache.get("two").isEmpty, cache.get("three").contains(3))
    },
    test("remove a single entry and clear all entries") {
      val cache = LruCache[String, Int](3)
      cache.put("one", 1)
      cache.put("two", 2)
      cache.remove("one")
      val afterRemove = cache.get("one").isEmpty && cache.get("two").contains(2)
      cache.clear()
      assertTrue(afterRemove, cache.get("two").isEmpty)
    },
    test("stay consistent under concurrent puts and gets") {
      val maxEntries = 100
      val cache      = LruCache[Int, Int](maxEntries)
      for {
        _ <- ZIO.foreachParDiscard(1 to 10_000) { i =>
               ZIO.succeed(cache.put(i, i)) *> ZIO.succeed(cache.get(i - 1))
             }
        stored = (1 to 10_000).flatMap(i => cache.get(i).map(i -> _))
      } yield assertTrue(stored.size == maxEntries, stored.forall((k, v) => k == v))
    },
    test("refuse fewer than one entry") {
      assertTrue(Try(LruCache[String, Int](0)).isFailure)
    },
  )
}
