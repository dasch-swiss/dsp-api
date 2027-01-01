/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.junit.runner.RunWith
import zio.*
import zio.test.*

import java.time.Instant

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.TestDataFactory
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.common.domain.ServiceName

@RunWith(classOf[DspZTestJUnitRunner])
class ExportRetentionSpec extends ZIOSpecDefault {

  private val now      = Instant.parse("2026-12-23T12:00:00Z")
  private val user     = TaskCreator.ByUser(TestDataFactory.User.rootUser.userIri)
  private val otherOne = TaskCreator.ByUser(UserIri.unsafeFrom("http://rdfh.ch/users/incunabulaMemberUser"))
  private val service  = TaskCreator.ByService(ServiceName.unsafeFrom("dsp-repository"))
  private val service2 = TaskCreator.ByService(ServiceName.unsafeFrom("other-service"))

  private def project(nr: Int) = ProjectIri.unsafeFrom(f"http://rdfh.ch/projects/$nr%04d")
  private def id(nr: Int)      = DataTaskId.unsafeFrom(f"AAAAAAAAAAAAAAAAAAAA${nr}%dA")

  private def ageOf(hours: Int) = now.minus(hours.hours)

  private def completed(
    nr: Int,
    hoursAgo: Int,
    size: Long = 10,
    projectNr: Option[Int] = None,
    creator: TaskCreator = user,
    assets: Boolean = true,
    admin: Boolean = false,
  ) = CurrentDataTask.restore(
    id(nr),
    project(projectNr.getOrElse(nr)),
    DataTaskStatus.Completed,
    creator,
    ageOf(hoursAgo),
    includesAdmin = Some(admin),
    includesAssets = Some(assets),
    sizeInBytes = Some(size),
    finishedAt = Some(ageOf(hoursAgo)),
  )

  private def unfinished(nr: Int, hoursAgo: Int, projectNr: Int, status: DataTaskStatus) =
    CurrentDataTask.restore(
      id(nr),
      project(projectNr),
      status,
      user,
      ageOf(hoursAgo),
      includesAdmin = Some(false),
      includesAssets = Some(true),
    )

  private def failed(nr: Int, hoursAgo: Int, projectNr: Int) =
    unfinished(nr, hoursAgo, projectNr, DataTaskStatus.Failed)
  private def running(nr: Int, hoursAgo: Int, projectNr: Int) =
    unfinished(nr, hoursAgo, projectNr, DataTaskStatus.InProgress)

  private def deleted(budget: Long, downloading: Int*)(exports: CurrentDataTask*): Set[DataTaskId] =
    ExportRetention.toDelete(exports, downloading.map(id).toSet, budget, now)

  private def madeRoom(missing: Long, downloading: Int*)(exports: CurrentDataTask*): Set[DataTaskId] =
    ExportRetention.toMakeRoom(exports, downloading.map(id).toSet, missing)

  private val unlimited = Long.MaxValue

  private val supersededSuite = suite("an export replaced by a newer one")(
    test("a completed export goes once a newer one of its kind is completed") {
      assertTrue(
        deleted(unlimited)(completed(1, 3, projectNr = Some(1)), completed(2, 2, projectNr = Some(1))) == Set(id(1)),
      )
    },
    test("exports that differ in project, assets, admin data or owner coexist") {
      assertTrue(
        deleted(unlimited)(
          completed(1, 9, projectNr = Some(1)),
          completed(2, 8, projectNr = Some(2)),
          completed(3, 7, projectNr = Some(1), assets = false),
          completed(4, 6, projectNr = Some(1), admin = true),
          completed(5, 5, projectNr = Some(1), creator = service),
          completed(6, 4, projectNr = Some(1), creator = service2),
        ).isEmpty,
      )
    },
    test("all users are one owner") {
      assertTrue(
        deleted(unlimited)(
          completed(1, 3, projectNr = Some(1)),
          completed(2, 2, projectNr = Some(1), creator = otherOne),
        ) ==
          Set(id(1)),
      )
    },
    test("a completed export stays while a newer one of its kind runs or has failed") {
      assertTrue(
        deleted(unlimited)(completed(1, 3, projectNr = Some(1)), running(2, 1, 1)).isEmpty,
        deleted(unlimited)(completed(1, 3, projectNr = Some(1)), failed(2, 1, 1)).isEmpty,
      )
    },
    test("a failed export goes once a newer one of its kind has completed or failed, not while one runs") {
      assertTrue(
        deleted(unlimited)(failed(1, 3, 1), completed(2, 2, projectNr = Some(1))) == Set(id(1)),
        deleted(unlimited)(failed(1, 3, 1), failed(2, 2, 1)) == Set(id(1)),
        deleted(unlimited)(failed(1, 3, 1), running(2, 2, 1)).isEmpty,
        deleted(unlimited)(failed(1, 3, 1), completed(2, 2, projectNr = Some(2))).isEmpty,
      )
    },
    test("a service's export goes once the service has a newer one of the same kind") {
      assertTrue(
        deleted(unlimited)(
          completed(1, 3, projectNr = Some(1), creator = service),
          completed(2, 2, projectNr = Some(1), creator = service),
        ) == Set(id(1)),
      )
    },
    test("an export that is being downloaded stays") {
      assertTrue(
        deleted(unlimited, downloading = 1)(
          completed(1, 3, projectNr = Some(1)),
          completed(2, 2, projectNr = Some(1)),
        ).isEmpty,
      )
    },
  )

  private val budgetSuite = suite("the disk budget")(
    test("exports that add up to exactly the budget stay") {
      assertTrue(deleted(30)(completed(1, 3), completed(2, 2), completed(3, 1)).isEmpty)
    },
    test("the oldest go first, and no more than needed, whatever order they come in") {
      assertTrue(deleted(20)(completed(3, 2), completed(1, 4), completed(4, 1), completed(2, 3)) == Set(id(1), id(2)))
    },
    test("among exports of the same age the lower id goes first") {
      assertTrue(deleted(20)(completed(2, 5), completed(1, 5), completed(3, 1)) == Set(id(1)))
    },
    test("the newest completed export stays, however large, and makes the others go") {
      assertTrue(deleted(20)(completed(1, 3), completed(2, 2), completed(3, 1, size = 500)) == Set(id(1), id(2)))
    },
    test("a newer failed or running export does not take the place of the newest completed one") {
      assertTrue(deleted(5)(completed(1, 3), failed(2, 2, 2), running(3, 1, 3)).isEmpty)
    },
    test("failed and running exports neither count nor go") {
      assertTrue(deleted(10)(failed(1, 5, 1), running(2, 4, 2), completed(3, 3), completed(4, 2)) == Set(id(3)))
    },
    test("an export that is being downloaded stays, its size counts and younger ones go instead") {
      assertTrue(deleted(20, downloading = 1)(completed(1, 4), completed(2, 3), completed(3, 2)) == Set(id(2)))
    },
    test("a service's export goes like any other, however recent") {
      assertTrue(deleted(20)(completed(1, 3, creator = service), completed(2, 2), completed(3, 1)) == Set(id(1)))
    },
    test("nothing goes when every export over the budget is protected") {
      assertTrue(
        deleted(1, downloading = 1, 2)(completed(1, 5), completed(2, 4), completed(3, 3)).isEmpty,
      )
    },
    test("a replaced export makes room before the budget is applied") {
      assertTrue(
        deleted(20)(
          completed(1, 9, projectNr = Some(7)),
          completed(2, 8, projectNr = Some(5)),
          completed(3, 1, projectNr = Some(5)),
        ) ==
          Set(id(2)),
      )
    },
    test("a replaced export that is kept for its download does not count, so it evicts no other") {
      val other    = completed(1, 9, size = 40, projectNr = Some(7))
      val replaced = completed(2, 8, size = 150, projectNr = Some(5))
      val next     = completed(3, 1, size = 150, projectNr = Some(5))
      assertTrue(
        deleted(200, downloading = 2)(other, replaced, next).isEmpty,
        deleted(200)(other, replaced, next) == Set(id(2)),
      )
    },
  )

  private val zeroBudgetSuite = suite("a budget of zero")(
    test("keeps only the newest completed export and those being downloaded") {
      assertTrue(
        deleted(0, downloading = 2)(completed(1, 5), completed(2, 4), completed(3, 3), completed(4, 2)) ==
          Set(id(1), id(3)),
      )
    },
  )

  private val days = 24

  private val lifetimeSuite = suite("the lifetime of 30 days")(
    test("a completed and a failed export go 30 days after they finished, the newest one too") {
      assertTrue(
        deleted(unlimited)(completed(1, 30 * days), completed(2, 30 * days - 1)) == Set(id(1)),
        deleted(unlimited)(failed(1, 30 * days, 1), failed(2, 30 * days - 1, 2)) == Set(id(1)),
        deleted(unlimited)(completed(1, 31 * days)) == Set(id(1)),
      )
    },
    test("it counts from the end of the export, not from the trigger") {
      val slow = CurrentDataTask.restore(
        id(1),
        project(1),
        DataTaskStatus.Completed,
        user,
        ageOf(40 * days),
        includesAssets = Some(true),
        includesAdmin = Some(true),
        sizeInBytes = Some(10),
        finishedAt = Some(ageOf(29 * days)),
      )
      assertTrue(deleted(unlimited)(slow).isEmpty)
    },
    test("a running export stays, and one that is being downloaded stays without counting towards the budget") {
      assertTrue(
        deleted(unlimited)(running(1, 31 * days, 1)).isEmpty,
        deleted(20, downloading = 1)(completed(1, 31 * days), completed(2, 3), completed(3, 2)).isEmpty,
      )
    },
  )

  private val roomSuite = suite("making room on the disk")(
    test("nothing goes when no space is missing") {
      assertTrue(madeRoom(0)(completed(1, 3)).isEmpty, madeRoom(-5)(completed(1, 3)).isEmpty)
    },
    test("the oldest go first, and no more than needed, whatever order they come in") {
      assertTrue(
        madeRoom(20)(completed(3, 2), completed(1, 4), completed(2, 3)) == Set(id(1), id(2)),
        madeRoom(21)(completed(3, 2), completed(1, 4), completed(2, 3)) == Set(id(1), id(2), id(3)),
      )
    },
    test("nothing goes when all of them together would not make enough room") {
      assertTrue(madeRoom(21)(completed(1, 3), completed(2, 2)).isEmpty)
    },
    test("an export that is being downloaded stays and does not count as room") {
      assertTrue(
        madeRoom(10, downloading = 1)(completed(1, 3), completed(2, 2)) == Set(id(2)),
        madeRoom(11, downloading = 1)(completed(1, 3), completed(2, 2)).isEmpty,
      )
    },
    test("failed and running exports stay") {
      assertTrue(madeRoom(10)(failed(1, 5, 1), running(2, 4, 2), completed(3, 3)) == Set(id(3)))
    },
    test("the newest completed export and a service's go too") {
      assertTrue(madeRoom(20)(completed(1, 2, creator = service), completed(2, 1)) == Set(id(1), id(2)))
    },
  )

  def spec: Spec[Any, Any] =
    suite("ExportRetention")(supersededSuite, budgetSuite, zeroBudgetSuite, lifetimeSuite, roomSuite)
}
