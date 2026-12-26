/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.*

import scala.language.strictEquality

import org.knora.webapi.ApiV2Complex
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.fair.ports.FairClass
import org.knora.webapi.slice.fair.ports.FairClasses
import org.knora.webapi.slice.ontology.domain.model.ClassInfo

/**
 * Serves the labels and file requirement of a resource class to the FAIR landing pages.
 */
final case class FairClassesLive(ontologyRepo: OntologyRepo, converter: DefinitionIriConverter) extends FairClasses {

  private val empty = FairClass(Map.empty, requiresFile = false)

  override def describe(classIri: String): Task[FairClass] =
    converter.read(classIri) match {
      case Right(ReadIri.Entity(ontologyIri, name, ApiV2Complex)) =>
        ontologyRepo
          .findClassBy(ClassIri(ontologyIri, name))
          .map(
            _.fold(empty)(i =>
              FairClass(
                i.definition.objectsWithLangs(KnownIris.Rdfs.Label),
                FairClassesLive.requiresFile(i),
              ),
            ),
          )
      case _ => ZIO.succeed(empty)
    }
}

object FairClassesLive {

  /** A class requires a file when a file-value property has a minimum cardinality of at least one. */
  def requiresFile(info: ClassInfo): Boolean =
    info.allCardinalities.exists { case (property, c) =>
      info.fileValueProperties.exists(_ == property) && c.cardinality.min >= 1
    }

  val layer = ZLayer.derive[FairClassesLive]
}
