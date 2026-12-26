/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common.service

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.*
import zio.test.Assertion.failsWithA

import java.time.Instant
import java.util.UUID

import dsp.errors.DataConversionException
import dsp.valueobjects.UuidUtil
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.config.Ark
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri

@RunWith(classOf[DspZTestJUnitRunner])
class ArkUrlsSpec extends ZIOSpecDefault {
  private val arkUrls = ArkUrls(Ark("http://0.0.0.0:3336", 72163))

  private val valueIri =
    ValueIri.unsafeFrom("http://rdfh.ch/0001/0C-0L1kORryKzJAJxxRyRQ/values/pLlW4ODASumZfZFbJdpw1g")
  private val valueUuid = UuidUtil.base64Decode("4OOf3qJUTnCDXlPNnygSzQ").get

  override val spec = suite("ArkUrls")(
    test("generate an ARK URL for a resource IRI without a timestamp") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/cmfk1DMHRBiR4-_6HXpEFA")
      val arkUrl      = arkUrls.forResource(resourceIri)
      assertTrue(arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/cmfk1DMHRBiR4=_6HXpEFAn")
    },
    test("generate an ARK URL for a project") {
      assertTrue(
        arkUrls.forProject(Shortcode.unsafeFrom("081c")) == "http://0.0.0.0:3336/ark:/72163/1/081C",
      )
    },
    test("generate an ARK URL for a resource IRI with a timestamp with a fractional part") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/cmfk1DMHRBiR4-_6HXpEFA")
      val timestamp   = Instant.parse("2018-06-04T08:56:22.9876543Z")
      val arkUrl      = arkUrls.forResource(resourceIri, Some(timestamp))
      assertTrue(arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/cmfk1DMHRBiR4=_6HXpEFAn.20180604T0856229876543Z")
    },
    test("generate an ARK URL for a resource IRI with a timestamp with a leading zero") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/cmfk1DMHRBiR4-_6HXpEFA")
      val timestamp   = Instant.parse("2018-06-04T08:56:22.098Z")
      val arkUrl      = arkUrls.forResource(resourceIri, Some(timestamp))
      assertTrue(arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/cmfk1DMHRBiR4=_6HXpEFAn.20180604T085622098Z")
    },
    test("generate an ARK URL for a resource IRI with a timestamp without a fractional part") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/cmfk1DMHRBiR4-_6HXpEFA")
      val timestamp   = Instant.parse("2018-06-04T08:56:22Z")
      val arkUrl      = arkUrls.forResource(resourceIri, Some(timestamp))
      assertTrue(arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/cmfk1DMHRBiR4=_6HXpEFAn.20180604T085622Z")
    },
    test("generate an ARK URL for a value from the value's UUID, not from its IRI") {
      val arkUrl = arkUrls.forValue(valueIri, valueUuid)
      assertTrue(
        arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/0C=0L1kORryKzJAJxxRyRQY/4OOf3qJUTnCDXlPNnygSzQX",
      )
    },
    test("generate an ARK URL for a value with a timestamp") {
      val timestamp = Instant.parse("2018-06-04T08:56:22.513Z")
      val arkUrl    = arkUrls.forValue(valueIri, valueUuid, Some(timestamp))
      assertTrue(
        arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/0C=0L1kORryKzJAJxxRyRQY/4OOf3qJUTnCDXlPNnygSzQX.20180604T085622513Z",
      )
    },
    test("escape a hyphen in the UUID of a value") {
      val uuid   = UuidUtil.base64Decode("0C-0L1kORryKzJAJxxRyRQ").get
      val arkUrl = arkUrls.forValue(valueIri, uuid)
      assertTrue(
        arkUrl == "http://0.0.0.0:3336/ark:/72163/1/0001/0C=0L1kORryKzJAJxxRyRQY/0C=0L1kORryKzJAJxxRyRQY",
      )
    },
    test("fail for a resource ID without a check digit") {
      val resourceIri = ResourceIri.unsafeFrom("http://rdfh.ch/0001/AAAA")
      ZIO
        .attempt(arkUrls.forResource(resourceIri))
        .exit
        .map(actual => assert(actual)(failsWithA[DataConversionException]))
    },
    test("fail for a value UUID without a check digit") {
      ZIO
        .attempt(arkUrls.forValue(valueIri, new UUID(0, 0)))
        .exit
        .map(actual => assert(actual)(failsWithA[DataConversionException]))
    },
  )
}
