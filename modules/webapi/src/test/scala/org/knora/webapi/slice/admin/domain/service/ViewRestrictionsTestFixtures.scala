/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.admin.domain.service

import org.apache.jena.query.Dataset
import zio.*

import org.knora.webapi.messages.store.triplestoremessages.StringLiteralV2
import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.*
import org.knora.webapi.slice.admin.repo.ViewRestrictionsRepo.ResourceCountRow
import org.knora.webapi.slice.admin.repo.ViewRestrictionsRepo.ValueCountRow
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.store.triplestore.TestDatasetBuilder.datasetLayerFromTurtle

/** Ontology-cache and row-cache builders shared by the view restrictions service specs. */
object ViewRestrictionsTestFixtures {

  val anythingProject: KnoraProject = KnoraProject(
    ProjectIri.unsafeFrom("http://rdfh.ch/projects/0001"),
    Shortname.unsafeFrom("anything"),
    Shortcode.unsafeFrom("0001"),
    None,
    NonEmptyChunk(Description.unsafeFrom(StringLiteralV2.from("Test project"))),
    List.empty,
    None,
    SelfJoin.CannotJoin,
    None,
    Set.empty,
    Set.empty,
  )

  /** A dataset with `turtle` in the data graph of [[anythingProject]], which the graph-scoped queries read. */
  def projectDataset(turtle: String): TaskLayer[Ref[Dataset]] =
    datasetLayerFromTurtle(turtle, ProjectService.projectDataNamedGraphV2(anythingProject).value)

  def resourceClass(classIri: String): (ClassIri, ClassInfo) =
    ClassIri.unsafeFrom(classIri) -> ClassInfo(
      ClassDefinition(ClassIri.unsafeFrom(classIri)),
      allBaseClasses = Seq.empty,
      isResourceClass = true,
    )

  def property(
    propertyIri: String,
    isLinkProp: Boolean,
    isLinkValueProp: Boolean,
    isFileValueProp: Boolean,
  ): (PropertyIri, PropertyInfo) =
    PropertyIri.unsafeFrom(propertyIri) -> PropertyInfo(
      PropertyDefinition(PropertyIri.unsafeFrom(propertyIri)),
      isResourceProp = true,
      isLinkProp = isLinkProp,
      isLinkValueProp = isLinkValueProp,
      isFileValueProp = isFileValueProp,
    )

  def valueProp(propertyIri: String): (PropertyIri, PropertyInfo) =
    property(propertyIri, false, false, false)
  def fileProp(propertyIri: String): (PropertyIri, PropertyInfo) =
    property(propertyIri, false, false, true)
  def linkProp(propertyIri: String): (PropertyIri, PropertyInfo) =
    property(propertyIri, true, false, false)
  def linkValueProp(propertyIri: String): (PropertyIri, PropertyInfo) =
    property(propertyIri, false, true, false)

  def ontology(
    ontologyIri: String,
    classes: Seq[(ClassIri, ClassInfo)],
    properties: Seq[(PropertyIri, PropertyInfo)],
  ): (OntologyIri, Ontology) =
    OntologyIri.unsafeFrom(ontologyIri) -> Ontology(
      OntologyMetadata(OntologyIri.unsafeFrom(ontologyIri)),
      classes = classes.toMap,
      properties = properties.toMap,
    )

  /** An ontology cache holding the given ontologies. */
  def ontologyCacheLayer(ontologies: Seq[(OntologyIri, Ontology)]): ULayer[OntologyCacheFake] =
    OntologyCacheFake.withCache(OntologyCacheFake.emptyData.copy(ontologies = ontologies.toMap))

  /**
   * A row cache whose loaders count the resource-row and value-row reads and return one resource row of
   * `classIri` and no value rows.
   */
  def countingCache(
    resourceLoads: Ref[Int],
    valueLoads: Ref[Int],
    classIri: String,
  ): ULayer[ViewRestrictionsRowCache] =
    ZLayer.fromZIO {
      for {
        resources <- ViewRestrictionsRowCache.makeCache[KnoraProject, Seq[ResourceCountRow]](10, 1.minute)(_ =>
                       resourceLoads.update(_ + 1).as(Seq(ResourceCountRow(classIri, "V knora-admin:UnknownUser", 1))),
                     )
        values <- ViewRestrictionsRowCache.makeCache[KnoraProject, Seq[ValueCountRow]](10, 1.minute)(_ =>
                    valueLoads.update(_ + 1).as(Seq.empty),
                  )
      } yield ViewRestrictionsRowCache(resources, values)
    }
}
