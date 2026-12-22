/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.contract

import zio.*

import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.slice.admin.domain.model.KnoraProject.Shortcode
import org.knora.webapi.slice.admin.domain.model.User
import org.knora.webapi.slice.common.KnoraIris.PropertyIri
import org.knora.webapi.slice.common.KnoraIris.ResourceClassIri
import org.knora.webapi.slice.common.ResourceIri
import org.knora.webapi.slice.common.contract.ContractFailure
import org.knora.webapi.slice.common.contract.ContractFailure.Refused

/**
 * In-memory [[DescriptionValuesContract]] over one project's seeded values. `values` shows the current state.
 */
final class DescriptionValuesContractInMemory private (
  shortcode: Shortcode,
  resourceClasses: Map[ResourceIri, ResourceClassIri],
  state: Ref[Vector[SeedValue]],
)(using sf: StringFormatter)
    extends DescriptionValuesContract {

  private val description = PropertyIri.unsafeFrom(sf.toSmartIri(DescriptionValuesFixture.HasDescription))

  def values: UIO[Vector[SeedValue]] = state.get

  private def unconvertible(v: SeedValue): Boolean = v.text match {
    case SeedText.Plain(text) => text.exists(c => c < ' ' && c != '\t' && c != '\n' && c != '\r')
    case _                    => false
  }

  override def survey(
    caller: User,
    code: Shortcode,
    property: PropertyIri,
    classesToCheckForDirectDescriptions: Set[ResourceClassIri],
  ): IO[ContractFailure, DescriptionValuesSurvey] =
    check(caller, code) *> state.get.map { all =>
      val ofProperty            = all.filter(_.property == property)
      val plain                 = ofProperty.filter(v => v.text.isInstanceOf[SeedText.Plain])
      def current(v: SeedValue) = v.version == SeedVersion.Current
      DescriptionValuesSurvey(
        currentValues = ofProperty.count(current),
        plainTextToConvert = PlainTextCounts(
          current = plain.count(v => current(v) && !v.deleted),
          earlierVersions = plain.count(v => !current(v) && !v.deleted),
          deleted = plain.count(_.deleted),
        ),
        unconvertibleValues = plain.filter(unconvertible).map(_.iri),
        nonTextValues = ofProperty.filter(_.text == SeedText.NonText).map(_.iri),
        customMappingValues = ofProperty.filter(_.text.isInstanceOf[SeedText.CustomMapping]).map(_.iri),
        resourcesWithDirectDescription = all
          .filter(v => v.property == description && !v.deleted)
          .map(_.resource)
          .distinct
          .filter(r => resourceClasses.get(r).exists(classesToCheckForDirectDescriptions.contains)),
      )
    }

  override def convertPlainText(
    caller: User,
    code: Shortcode,
    property: PropertyIri,
    batchSize: Int,
  ): IO[ContractFailure, Int] =
    check(caller, code) *> ZIO.fail(Refused(s"The batch size must be positive, got $batchSize")).when(batchSize < 1) *>
      state.get.flatMap { all =>
        ZIO.foreachDiscard(all.find(v => v.property == property && unconvertible(v)))(v =>
          ZIO.fail(Refused(s"The text of value ${v.iri.value} cannot be converted to richtext")),
        )
      } *> state.modify { all =>
        val converted = all.count(v => v.property == property && v.text.isInstanceOf[SeedText.Plain])
        val updated   = all.map {
          case v if v.property == property =>
            v.text match {
              case SeedText.Plain(text) => v.copy(text = SeedText.StandardMapping(text))
              case _                    => v
            }
          case v => v
        }
        converted -> updated
      }

  override def moveToDescription(
    caller: User,
    code: Shortcode,
    property: PropertyIri,
  ): IO[ContractFailure, Int] =
    check(caller, code) *> state.modify { all =>
      val maxOrder = all
        .filter(v => v.property == description && v.version == SeedVersion.Current)
        .groupMapReduce(_.resource)(_.order)(math.max)
      val moved   = all.count(v => v.property == property && v.version == SeedVersion.Current)
      val updated = all.map {
        case v if v.property == property =>
          val order =
            if (v.version == SeedVersion.Current) maxOrder.getOrElse(v.resource, -1) + 1 + v.order else v.order
          v.copy(property = description, order = order)
        case v => v
      }
      moved -> updated
    }

  private def check(caller: User, code: Shortcode): IO[ContractFailure, Unit] =
    ZIO.fail(Refused("Only a system administrator may do this")).unless(caller.isSystemAdmin) *>
      ZIO.fail(Refused(s"Project ${code.value} not found")).unless(code == shortcode).unit
}

object DescriptionValuesContractInMemory {

  def make(fixture: DescriptionValuesFixture)(using StringFormatter): UIO[DescriptionValuesContractInMemory] =
    Ref
      .make(fixture.values.toVector)
      .map(
        new DescriptionValuesContractInMemory(
          fixture.shortcode,
          fixture.resources.map(r => r.iri -> r.resourceClass).toMap,
          _,
        ),
      )
}
