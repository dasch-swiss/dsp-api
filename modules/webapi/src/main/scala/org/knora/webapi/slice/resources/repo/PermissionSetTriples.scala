/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.rdf.model.Property
import org.apache.jena.rdf.model.Resource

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

  def predicate(level: Permission.ObjectAccess): Iri = Iri.unsafeFrom(level match {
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

  /** An `INSERT DATA` of the sets' triples into [[graph]]; shared sets are written once. Empty for no sets. */
  def insertData(sets: Iterable[PermissionSet]): Fragment =
    if (sets.isEmpty) Fragment.empty
    else {
      val triples = sets.toSeq.distinctBy(_.iri).map(apply).joinLines
      sparql"INSERT DATA { GRAPH ${Iri.unsafeFrom(graph.value)} { $triples } }"
    }

  /** `operation` followed by the sets' insert, so object and sets are written in one update request. */
  def withSets(operation: Fragment, sets: Iterable[PermissionSet]): Fragment =
    if (sets.isEmpty) operation else operation ++ Fragment.raw("\n;\n") ++ insertData(sets)

  /** As [[withSets]] for an operation rendered elsewhere; the separator sits on its own line so a trailing comment cannot swallow it. */
  def withSets(operation: String, sets: Iterable[PermissionSet]): String =
    withSets(Fragment.raw(operation), sets).render

  private val grantPredicates: List[String] =
    Permission.ObjectAccess.all.toList.map(predicate(_).value)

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
   * triples of the sets it links, each distinct set once. Fails with the first object that is not a valid set literal;
   * `model` is left untouched then.
   */
  def linkAll(model: Model): Either[String, Model] = {
    val hasPermissions: Property                                = model.createProperty(KnoraBase.HasPermissions)
    val link: Property                                          = model.createProperty(KnoraBase.HasPermissionSet)
    val parsed: Either[String, List[(Resource, PermissionSet)]] =
      model
        .listStatements(null, hasPermissions, null)
        .asScala
        .toList
        .foldLeft(Right(Nil): Either[String, List[(Resource, PermissionSet)]]) { (acc, st) =>
          for {
            done <- acc
            set  <- if (st.getObject.isLiteral) PermissionSet.from(st.getObject.asLiteral.getLexicalForm)
                   else Left(s"${KnoraBase.HasPermissions} of ${st.getSubject} is not a literal")
          } yield (st.getSubject -> set) :: done
        }
    parsed.map { linked =>
      val sets = ModelFactory.createDefaultModel()
      linked.foreach((subject, set) => model.add(subject, link, model.createResource(set.iri.value)))
      linked.map(_._2).distinctBy(_.iri).foreach(set => sets.add(setModel(set)))
      sets
    }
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
