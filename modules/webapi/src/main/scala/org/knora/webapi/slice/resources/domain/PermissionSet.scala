/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.domain

import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import scala.util.Try

import org.knora.sparqlbuilder.Iri
import org.knora.webapi.messages.OntologyConstants.KnoraAdmin
import org.knora.webapi.slice.admin.domain.model.Permission
import org.knora.webapi.slice.common.StringValueCompanion
import org.knora.webapi.slice.common.Value.StringValue
import org.knora.webapi.slice.common.WithFrom

/**
 * Who a permission is granted to: the full IRI of a group, built-in or custom, or of the opaque system user.
 * Not a caller identity. A `knora-admin:` short name is expanded, so equal principals are always spelled alike.
 */
final case class Principal private (value: String) extends StringValue

object Principal extends StringValueCompanion[Principal] {

  private def expand(name: String): String =
    if name.startsWith(KnoraAdmin.KnoraAdminPrefix) then
      KnoraAdmin.KnoraAdminPrefixExpansion + name.stripPrefix(KnoraAdmin.KnoraAdminPrefix)
    else name

  // ',' and '|' separate principals and levels in the literal form.
  def from(value: String): Either[String, Principal] = {
    val iri = expand(value)
    if iri.exists(c => c == ',' || c == '|') then Left(s"Invalid principal IRI: '$value'.")
    else if Iri.from(iri).isRight && Try(URI.create(iri)).toOption.exists(_.isAbsolute) then Right(Principal(iri))
    else Left(s"Invalid principal IRI: '$value'.")
  }
}

/** The IRI of a stored permission set; derived from the set's content. */
final case class PermissionSetIri private (value: String) extends StringValue

object PermissionSetIri extends StringValueCompanion[PermissionSetIri] {
  private val regex = """^http://rdfh\.ch/permissionsets/v1/[0-9a-f]{32}$""".r

  def from(value: String): Either[String, PermissionSetIri] =
    if regex.matches(value) then Right(PermissionSetIri(value))
    else Left(s"Invalid permission set IRI: '$value'.")
}

/**
 * Who holds which object access level. A principal granted at several levels is kept at each of them.
 * Invariant: at least one grant, and no level maps to an empty set of principals.
 */
final case class PermissionSet private (grants: Map[Permission.ObjectAccess, Set[Principal]]) {

  def withGrant(principal: Principal, level: Permission.ObjectAccess): PermissionSet =
    PermissionSet.normalized(grants.updated(level, grants.getOrElse(level, Set.empty) + principal))

  /** Removes the principal at every level; fails if no grant would remain. */
  def without(principal: Principal): Either[String, PermissionSet] =
    PermissionSet.make(grants.view.mapValues(_ - principal).toMap)

  /** One `<level token> <principal IRI>` line per grant, sorted. */
  def canonical: String =
    (for {
      (level, principals) <- grants.toSeq
      principal           <- principals.toSeq
    } yield s"${level.token} ${principal.value}").sorted.mkString("\n")

  def iri: PermissionSetIri = {
    val digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8))
    val hex    = digest.take(16).map(b => f"${b & 0xff}%02x").mkString
    PermissionSetIri.unsafeFrom(PermissionSet.iriPrefix + hex)
  }

  /** The classic literal form, e.g. `CR knora-admin:ProjectAdmin|V knora-admin:KnownUser,knora-admin:UnknownUser`. */
  def toLiteral: String =
    grants.toSeq
      .sortBy((level, _) => -level.code)
      .map((level, principals) =>
        s"${level.token} ${principals.map(p => PermissionSet.shorten(p.value)).toSeq.sorted.mkString(",")}",
      )
      .mkString("|")
}

object PermissionSet extends WithFrom[String, PermissionSet] {

  private val iriPrefix = "http://rdfh.ch/permissionsets/v1/"

  private def shorten(iri: String): String =
    if iri.startsWith(KnoraAdmin.KnoraAdminPrefixExpansion) then
      KnoraAdmin.KnoraAdminPrefix + iri.stripPrefix(KnoraAdmin.KnoraAdminPrefixExpansion)
    else iri

  private def normalized(grants: Map[Permission.ObjectAccess, Set[Principal]]): PermissionSet =
    new PermissionSet(grants.filter(_._2.nonEmpty))

  private def make(grants: Map[Permission.ObjectAccess, Set[Principal]]): Either[String, PermissionSet] =
    val set = normalized(grants)
    if set.grants.isEmpty then Left("A permission set needs at least one grant.") else Right(set)

  def from(literal: String): Either[String, PermissionSet] =
    if literal.isBlank then Left("A permission set literal cannot be empty.")
    else
      literal
        .split('|')
        .toList
        .foldLeft[Either[String, Map[Permission.ObjectAccess, Set[Principal]]]](Right(Map.empty)) { (acc, part) =>
          for {
            grants          <- acc
            parsed          <- parsePart(part)
            (level, members) = parsed
          } yield grants.updated(level, grants.getOrElse(level, Set.empty) ++ members)
        }
        .flatMap(make)

  private def parsePart(part: String): Either[String, (Permission.ObjectAccess, Set[Principal])] =
    part.trim.split("\\s+", 2).toList match {
      case token :: names :: Nil if names.trim.nonEmpty =>
        val (errors, members) = names.split(',').toList.map(n => Principal.from(n.trim)).partitionMap(identity)
        for {
          level <- Permission.ObjectAccess.fromToken(token)
          _     <- errors.headOption.toLeft(())
        } yield (level, members.toSet)
      case _ => Left(s"Invalid permission set part: '$part'.")
    }
}
