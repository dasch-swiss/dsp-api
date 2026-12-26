/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import zio.Random
import zio.Schedule
import zio.Task
import zio.durationInt

import dsp.errors.ApplicationLockException
import org.knora.webapi.IRI
import org.knora.webapi.responders.IriLocker

enum AdminEntityLock(iri: IRI) {
  case Projects extends AdminEntityLock("http://rdfh.ch/projects")
  case Groups   extends AdminEntityLock("http://rdfh.ch/groups")
  case Users    extends AdminEntityLock("http://rdfh.ch/users")

  def run[A](task: Task[A]): Task[A] = Random.nextUUID.flatMap(IriLocker.runWithIriLock(_, iri)(task))
}

object AdminEntityLock {

  private val pauseBetweenAttempts = 5.seconds
  private val maxRetries           = 180

  def runWithAll[A](task: Task[A]): Task[A] =
    Projects
      .run(Groups.run(Users.run(task)))
      .retry(
        Schedule.recurWhile[Throwable](_.isInstanceOf[ApplicationLockException]) &&
          Schedule.recurs(maxRetries) &&
          Schedule.spaced(pauseBetweenAttempts),
      )
}
