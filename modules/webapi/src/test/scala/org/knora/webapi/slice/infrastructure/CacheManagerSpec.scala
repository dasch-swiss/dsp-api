/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.infrastructure

import org.junit.runner.RunWith
import zio.*
import zio.test.*
import zio.test.Assertion.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class CacheManagerSpec extends ZIOSpecDefault {

  private val cacheManager = ZIO.serviceWithZIO[CacheManager]

  val spec = suite("CacheManagerSpec")(
    test("create and use a cache") {
      for {
        cache <- cacheManager(_.createCache[String, String]("testCache"))
        _     <- ZIO.succeed(cache.put("one", "1"))
        value <- ZIO.succeed(cache.get("one"))
      } yield assertTrue(value.contains("1"))
    },
    test("fail to create a cache twice") {
      for {
        _    <- cacheManager(_.createCache[String, String]("testCache"))
        exit <- cacheManager(_.createCache[String, String]("testCache")).exit
      } yield assert(exit)(diesWithA[IllegalArgumentException])
    },
    test("when clearing all caches, the entries of every cache are removed") {
      for {
        first  <- cacheManager(_.createCache[String, String]("first"))
        second <- cacheManager(_.createCache[String, Int]("second"))
        _       = first.put("one", "1")
        _       = second.put("two", 2)
        _      <- cacheManager(_.clearAll())
      } yield assertTrue(first.get("one").isEmpty, second.get("two").isEmpty)
    },
    test("a cache holds the default number of entries") {
      for {
        cache <- cacheManager(_.createCache[Int, Int]("testCache"))
        _      = (1 to CacheManager.defaultMaxEntries + 1).foreach(i => cache.put(i, i))
      } yield assertTrue(cache.get(1).isEmpty, cache.get(2).contains(2))
    },
  ).provide(CacheManager.layer)
}
