/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.domain.service

import zio.*

import scala.language.strictEquality

import org.knora.webapi.slice.admin.domain.model.KnoraProject
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.repo.service.Repository
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.model.RepresentationClass

trait OntologyRepo extends Repository[Ontology, OntologyIri] {

  override def findById(id: OntologyIri): Task[Option[Ontology]]

  override def findAll(): Task[Chunk[Ontology]]

  final def findByProject(project: KnoraProject): Task[List[Ontology]] = findByProject(project.id)
  def findByProject(projectId: ProjectIri): Task[List[Ontology]]

  def findClassBy(classIri: ClassIri): Task[Option[ClassInfo]]

  def findDirectSuperClassesBy(classIri: ClassIri): Task[List[ClassInfo]]

  def findAllSuperClassesBy(classIri: ClassIri): Task[List[ClassInfo]]

  /**
   * Finds all super-classes of a particular class up to (but not including) the given `upToClass`.
   */
  def findAllSuperClassesBy(classIris: List[ClassIri], upToClass: ClassIri): Task[List[ClassInfo]]

  def findDirectSubclassesBy(classIri: ClassIri): Task[List[ClassInfo]]

  def findAllSubclassesBy(classIri: ClassIri): Task[List[ClassInfo]]

  def findRepresentationClass(classIri: ClassIri): Task[RepresentationClass]

  def findProperty(propertyIri: PropertyIri): Task[Option[PropertyInfo]]
}
