/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.rdf.model.Property

import scala.jdk.CollectionConverters.*

import org.knora.sparqlbuilder.*
import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.NamedGraphs.DataNamedGraphStart
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.resources.domain.PermissionSet

/** The triples of a permission set. Every writer renders sets through this, so a shared set is stored one way. */
object PermissionSetTriples {

  /** The graph that holds every permission set. */
  val graph: InternalIri = InternalIri(s"$DataNamedGraphStart/permissionsets")

  private def predicate(level: Permission.ObjectAccess): Iri = Iri.unsafeFrom(level match {
    case Permission.ObjectAccess.RestrictedView => KnoraBase.GrantsViewRestricted
    case Permission.ObjectAccess.View           => KnoraBase.GrantsView
    case Permission.ObjectAccess.Modify         => KnoraBase.GrantsModify
    case Permission.ObjectAccess.Delete         => KnoraBase.GrantsDelete
    case Permission.ObjectAccess.ChangeRights   => KnoraBase.GrantsChangeRights
  })

  def apply(set: PermissionSet): Fragment = {
    val subject = Iri.unsafeFrom(set.iri.value)
    val grants  =
      set.grants.toSeq
        .flatMap((level, principals) => principals.toSeq.map(p => (predicate(level), Iri.unsafeFrom(p.value))))
        .sortBy((pred, principal) => (pred.value, principal.value))
        .map((pred, principal) => sparql"$subject $pred $principal .")
    (sparql"$subject a ${Iri.unsafeFrom(KnoraBase.PermissionSet)} ." +: grants).joinLines
  }

  /** An `INSERT DATA` of the sets' triples into [[graph]]; shared sets are written once. */
  def insertData(sets: Iterable[PermissionSet]): Fragment = {
    val triples = sets.toSeq.distinctBy(_.iri).map(apply).joinLines
    sparql"INSERT DATA { GRAPH ${Iri.unsafeFrom(graph.value)} { $triples } }"
  }

  /** `operation` followed by the sets' insert, so object and sets are written in one update request. */
  def appendTo(operation: String, sets: Iterable[PermissionSet]): String =
    List(Fragment.raw(s"$operation ;"), insertData(sets)).joinLines.render

  private val grantPredicates: List[String] =
    List(
      KnoraBase.GrantsViewRestricted,
      KnoraBase.GrantsView,
      KnoraBase.GrantsModify,
      KnoraBase.GrantsDelete,
      KnoraBase.GrantsChangeRights,
    )

  /** Removes every client-sent set link, set node and grant triple from `model`; links are derived, never trusted. */
  def stripClientSets(model: Model): Unit = {
    val link       = model.createProperty(KnoraBase.HasPermissionSet)
    val rdfType    = model.createProperty(Rdf.Type)
    val setClass   = model.createResource(KnoraBase.PermissionSet)
    val setNodes   = model.listSubjectsWithProperty(rdfType, setClass).asScala.toList
    val setTriples = setNodes.flatMap(n => model.listStatements(n, null, null).asScala.toList)
    val grants     = grantPredicates.flatMap(p => model.listStatements(null, model.createProperty(p), null).asScala)
    val links      = model.listStatements(null, link, null).asScala.toList
    val _          = model.remove((setTriples ++ grants ++ links).asJava)
  }

  /**
   * Adds `kb:hasPermissionSet` to every subject of `model` that has a `kb:hasPermissions` literal, and returns the
   * triples of the sets it links, each distinct set once. Fails with the first literal that is not a valid set.
   */
  def linkAll(model: Model): Either[String, Model] = {
    val hasPermissions: Property = model.createProperty(KnoraBase.HasPermissions)
    val link: Property           = model.createProperty(KnoraBase.HasPermissionSet)
    val literals                 = model.listStatements(null, hasPermissions, null).asScala.toList
    val sets                     = ModelFactory.createDefaultModel()
    literals
      .foldLeft[Either[String, Unit]](Right(())) { (acc, st) =>
        for {
          _   <- acc
          set <- PermissionSet.from(st.getObject.asLiteral.getLexicalForm)
        } yield {
          model.add(st.getSubject, link, model.createResource(set.iri.value))
          val _ = sets.add(setModel(set))
        }
      }
      .map(_ => sets)
  }

  private def setModel(set: PermissionSet): Model = {
    val m       = ModelFactory.createDefaultModel()
    val subject = m.createResource(set.iri.value)
    m.add(subject, m.createProperty(Rdf.Type), m.createResource(KnoraBase.PermissionSet))
    for {
      (level, principals) <- set.grants.toSeq
      principal           <- principals.toSeq
    } m.add(subject, m.createProperty(predicate(level).value), m.createResource(principal.value))
    m
  }
}
