/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages

import zio.json.*
import zio.json.ast.Json

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import scala.util.Try
import scala.util.matching.Regex

object ValuesValidator {
  def validateBoolean(s: String): Option[Boolean] = s.toBooleanOption

  def validateInt(s: String): Option[Int] = s.toIntOption

  def validateBigDecimal(s: String): Option[BigDecimal] = Try(BigDecimal(s)).toOption

  /**
   * The canonical `xsd:decimal` lexical form: plain notation, never an exponent, with no trailing zeros. Every write
   * path uses this, so an imported decimal and a create-path decimal hold the same bytes. A scientific-notation payload
   * (for example "1E2") persists as a valid `xsd:decimal` ("100"), which `xsd:decimal` does not permit in exponent form.
   *
   * The caller builds the `BigDecimal` with Scala's `BigDecimal(String)`, which applies `MathContext.DECIMAL128`
   * (34 significant digits, `HALF_EVEN`). A value with more than 34 significant digits is rounded, not rejected.
   */
  def canonicalDecimal(value: BigDecimal): String = value.bigDecimal.stripTrailingZeros.toPlainString

  def validateInterval(start: BigDecimal, end: BigDecimal): Either[String, Unit] =
    if (start < 0 || end < 0) Left(s"The start and the end of an interval must not be negative, got $start and $end")
    else if (end < start) Left(s"The end of an interval must not be before its start, got $start and $end")
    else Right(())

  def validateGeometryString(s: String): Option[String] = s.fromJson[Json].map(_ => s).toOption

  /**
   * Validates a geolocation literal. Returns a message naming the problem rather than an empty
   * [[Option]], because the author needs an unsupported CRS told apart from an out-of-range ordinate.
   */
  def validateGeolocation(s: String): Either[String, Geolocation] = Geolocation.parse(s)

  /**
   * Checks that a hexadecimal color code string is valid.
   *
   * @param s a string containing a hexadecimal color code.
   * @return  [[Option]] of [[String]].
   */
  def validateColor(s: String): Option[String] =
    Option.when(s.matches("#(?:[0-9a-fA-F]{3}){1,2}"))(s)

  /**
   * Checks that the format of a date string is valid.
   *
   * @param s a date string.
   * @return  [[Option]] of [[String]].
   */
  def validateDate(s: String): Option[String] = {
    // TODO: below separators still exists in SF - think about how all consts should be distributed
    val calendarSeparator: String  = ":"
    val precisionSeparator: String = "-"

    // The expected format of a date.
    // Calendar:YYYY[-MM[-DD]][ EE][:YYYY[-MM[-DD]][ EE]]
    // EE being the era: one of BC or AD
    val dateRegex: Regex = ("""^(GREGORIAN|JULIAN|ISLAMIC)""" +
      calendarSeparator +          // calendar name
      """(?:[1-9][0-9]{0,3})(""" + // year
      precisionSeparator +
      """(?!00)[0-9]{1,2}(""" + // month
      precisionSeparator +
      """(?!00)[0-9]{1,2})?)?( BC| AD| BCE| CE)?(""" + // day
      calendarSeparator +                              // separator if a period is given
      """(?:[1-9][0-9]{0,3})(""" +                     // year 2
      precisionSeparator +
      """(?!00)[0-9]{1,2}(""" + // month 2
      precisionSeparator +
      """(?!00)[0-9]{1,2})?)?( BC| AD| BCE| CE)?)?$""").r // day 2

    dateRegex.findFirstIn(s) match {
      case Some(value) => Option(value)
      case None        => None
    }
  }

  /**
   * Parses an `xsd:dateTimeStamp`.
   *
   * @param s        the string to be parsed.
   * @return [[Option]] of [[Instant]].
   */
  def xsdDateTimeStampToInstant(s: String): Option[Instant] =
    parseXsdDateTimeStamp(s).toOption

  def parseXsdDateTimeStamp(s: String): Either[String, Instant] =
    Try(Instant.from(DateTimeFormatter.ISO_OFFSET_DATE_TIME.parse(s))).toEither.left.map(e =>
      s"Invalid xsd:dateTimeStamp value '$s': ${e.getMessage}",
    )

  /**
   * Parses a DSP ARK timestamp.
   *
   * @param timestampStr the string to be parsed.
   * @return [[Option]] of [[Instant]].
   */
  def arkTimestampToInstant(timestampStr: String): Option[Instant] = {
    val arkTimestampRegex: Regex = """^(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})(\d{1,9})?Z$""".r
    timestampStr match {
      case arkTimestampRegex(year, month, day, hour, minute, second, fraction) =>
        val nanoOfSecond: Int = Option(fraction) match {
          case None                  => 0
          case Some(definedFraction) =>
            // Pad the nano-of-second with trailing zeroes so it has 9 digits, then convert it to an integer.
            definedFraction.padTo(9, '0').toInt
        }
        Try(
          Instant.from(
            OffsetDateTime.of(
              year.toInt,
              month.toInt,
              day.toInt,
              hour.toInt,
              minute.toInt,
              second.toInt,
              nanoOfSecond,
              ZoneOffset.UTC,
            ),
          ),
        ).toOption
      case _ => None
    }
  }

  /**
   * Turn a possibly empty string value into a boolean value.
   *
   * Returns
   *  - `false` if None is provided
   *  - the boolean value, if the string represents a boolean value
   *  - `None` if the string does not represent a boolean value
   *
   * @param maybe    an optional string representation of a boolean value.
   * @return [[Option]] of [[Boolean]].
   */
  def optionStringToBoolean(maybe: Option[String]): Option[Boolean] =
    maybe.flatMap(_.toBooleanOption)

  /**
   * Turn a possibly empty string value into a boolean value.
   *
   * Returns
   *  - `false` if None is provided
   *  - the boolean value of the string, if it represents a boolean value
   *  - the `fallback` value otherwise
   *
   * @param maybe an optional string representation of a boolean value.
   * @return  a [[Boolean]].
   */
  def optionStringToBoolean(maybe: Option[String], fallback: Boolean): Boolean =
    optionStringToBoolean(maybe).getOrElse(fallback)
}
