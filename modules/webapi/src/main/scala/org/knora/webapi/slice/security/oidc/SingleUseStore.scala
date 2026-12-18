/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.security.oidc

import zio.*

import java.time.Instant

final class SingleUseStore[K, V] private (entries: Ref[Map[K, (V, Instant)]], ttl: Duration, capacity: Int) {

  def put(key: K, value: V): IO[SingleUseStore.Full.type, Unit] =
    Clock.instant.flatMap { now =>
      entries.modify { all =>
        val live = all.filter { case (_, (_, expiresAt)) => expiresAt.isAfter(now) }
        if (live.size >= capacity) (false, live) else (true, live.updated(key, (value, now.plus(ttl))))
      }
    }.flatMap(stored => ZIO.fail(SingleUseStore.Full).unless(stored).unit)

  def take(key: K): UIO[Option[V]] =
    Clock.instant.flatMap(now =>
      entries.modify(all =>
        (all.get(key).collect { case (value, expiresAt) if expiresAt.isAfter(now) => value }, all - key),
      ),
    )
}

object SingleUseStore {
  case object Full

  def make[K, V](ttl: Duration, capacity: Int): UIO[SingleUseStore[K, V]] =
    Ref.make(Map.empty[K, (V, Instant)]).map(new SingleUseStore(_, ttl, capacity))
}
