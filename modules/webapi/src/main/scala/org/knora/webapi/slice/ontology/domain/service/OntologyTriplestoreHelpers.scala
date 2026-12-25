/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.domain.service

import zio.*

import java.time.Instant
import scala.language.strictEquality

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.config.AppConfig
import org.knora.webapi.slice.api.v2.ontologies.LastModificationDate
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.repo.IsOntologyUsedQuery
import org.knora.webapi.store.triplestore.api.TriplestoreService

final class OntologyTriplestoreHelpers(
  ontologyRepo: OntologyRepo,
  triplestore: TriplestoreService,
  converter: DefinitionIriConverter,
) {

  def checkOntologyLastModificationDate(
    ontologyIri: OntologyIri,
    expectedLastModificationDate: LastModificationDate,
  ): Task[Unit] =
    checkOntologyLastModificationDate(ontologyIri, expectedLastModificationDate.value)

  def checkOntologyLastModificationDate(ontologyIri: OntologyIri, expectedLastModificationDate: Instant): Task[Unit] =
    val shown = converter.write(ontologyIri, ApiV2Complex)
    for {
      lmd <- ontologyRepo
               .findById(ontologyIri)
               .map(_.flatMap(_.metadata.lastModificationDate))
               .someOrFail(NotFoundException(s"Ontology $shown not found."))
      _ <- ZIO.fail {
             val msg =
               s"Ontology $shown has been modified by another user, please reload it and try again."
             EditConflictException(msg)
           }.whenZIO(
             AppConfig.features(_.disableLastModificationDateCheck).map(!_ && !lmd.equals(expectedLastModificationDate)),
           )
    } yield ()

  /**
   * Gets the set of subjects that refer to an ontology or its entities.
   *
   * @param ontology the ontology.
   * @return the set of subjects that refer to the ontology or its entities.
   */
  def getSubjectsUsingOntology(ontology: Ontology): Task[Set[IRI]] = {
    val query = IsOntologyUsedQuery.build(
      ontologyIri = ontology.ontologyIri,
      classIris = ontology.classes.keySet,
      propertyIris = ontology.properties.keySet,
    )
    triplestore.query(query).map(_.getCol("s").toSet)
  }
}

object OntologyTriplestoreHelpers {
  val layer = ZLayer.derive[OntologyTriplestoreHelpers]
}
