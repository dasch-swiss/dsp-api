/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.contract

import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.ValueIri

/** What a seeded value holds. */
enum SeedText {
  case Plain(text: String)
  case StandardMapping(text: String)
  case CustomMapping(mapping: String)
  case NonText
}

/** Whether a seeded value is the head of its version chain or an earlier version of the given current value. */
enum SeedVersion {
  case Current
  case EarlierOf(current: ValueIri)
}

final case class SeedResource(iri: ResourceIri, resourceClass: ResourceClassIri)

/** A value of `property` on `resource`; an earlier version carries the property of its chain. */
final case class SeedValue(
  iri: ValueIri,
  resource: ResourceIri,
  property: PropertyIri,
  version: SeedVersion,
  deleted: Boolean,
  text: SeedText,
  order: Int,
)

/**
 * The data a contract implementation is seeded with: one project, one description property `property`, and the
 * resources and values below it. `checkedClass` is the class whose resources the survey checks for direct
 * descriptions.
 */
final case class DescriptionValuesFixture(
  shortcode: Shortcode,
  property: PropertyIri,
  checkedClass: ResourceClassIri,
  resources: Seq[SeedResource],
  values: Seq[SeedValue],
) {
  def valueIris(select: SeedValue => Boolean): Seq[ValueIri] = values.filter(select).map(_.iri)

  /** This fixture plus a current plain value, on the second resource, whose text XML 1.0 cannot represent. */
  def withUnconvertible: (DescriptionValuesFixture, ValueIri) = {
    val bad = ValueIri.unsafeFrom(s"http://rdfh.ch/${shortcode.value}/res2/values/unconvertible")
    (
      copy(values =
        values :+ SeedValue(
          bad,
          resources(1).iri,
          property,
          SeedVersion.Current,
          false,
          SeedText.Plain(DescriptionValuesFixture.UnconvertibleText),
          2,
        ),
      ),
      bad,
    )
  }
}

object DescriptionValuesFixture {

  val HasDescription: String = OntologyConstants.KnoraBase.HasDescription

  val UnconvertibleText = "bad\u0001text"

  /**
   * One resource of the checked class with a plain current value, an earlier plain version of it and a direct
   * description; one with a deleted plain value and a standard-mapping value; one of another class with a
   * custom-mapping value, a non-text value and a direct description.
   */
  def standard(
    shortcode: Shortcode,
    property: PropertyIri,
    checkedClass: ResourceClassIri,
    otherClass: ResourceClassIri,
  )(using
    sf: StringFormatter,
  ): DescriptionValuesFixture = {
    def resource(n: Int)      = ResourceIri.unsafeFrom(s"http://rdfh.ch/${shortcode.value}/res$n")
    def value(r: Int, n: Int) = ValueIri.unsafeFrom(s"http://rdfh.ch/${shortcode.value}/res$r/values/v$n")
    val description           = PropertyIri.unsafeFrom(sf.toSmartIri(HasDescription))
    def v(
      r: Int,
      n: Int,
      text: SeedText,
      order: Int,
      deleted: Boolean = false,
      version: SeedVersion = SeedVersion.Current,
    ) =
      SeedValue(value(r, n), resource(r), property, version, deleted, text, order)

    DescriptionValuesFixture(
      shortcode,
      property,
      checkedClass,
      resources = Seq(
        SeedResource(resource(1), checkedClass),
        SeedResource(resource(2), checkedClass),
        SeedResource(resource(3), otherClass),
      ),
      values = Seq(
        v(1, 1, SeedText.Plain("first"), 0),
        v(1, 2, SeedText.Plain("first, before"), 0, version = SeedVersion.EarlierOf(value(1, 1))),
        SeedValue(value(1, 3), resource(1), description, SeedVersion.Current, false, SeedText.Plain("own"), 0),
        v(2, 1, SeedText.Plain("gone"), 0, deleted = true),
        v(2, 2, SeedText.StandardMapping("rich"), 1),
        v(3, 1, SeedText.CustomMapping("http://rdfh.ch/projects/0001/mappings/custom"), 0),
        v(3, 2, SeedText.NonText, 1),
        SeedValue(value(3, 3), resource(3), description, SeedVersion.Current, false, SeedText.Plain("own"), 0),
      ),
    )
  }
}
