/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.`export`.domain

import org.apache.jena.riot.Lang
import org.apache.jena.riot.RDFParser
import org.apache.jena.riot.system.StreamRDFBase
import org.apache.jena.sparql.core.Quad
import zio.*
import zio.nio.file.Path

import scala.collection.mutable

import org.knora.webapi.messages.OntologyConstants.KnoraBase
import org.knora.webapi.messages.OntologyConstants.Rdf
import org.knora.webapi.slice.common.PlaceholderIri
import org.knora.webapi.slice.resources.service.FileUseService

final class ImportedFileUse(fileUse: FileUseService) {

  def problems(data: Path): Task[List[String]] =
    for {
      importedUsers <- resourcesByFilename(data)
      existingUsers <- fileUse.resourcesUsing(importedUsers.keySet)
    } yield importedUsers.toList.sortBy(_._1).flatMap { case (filename, imported) =>
      val users   = iriList(imported)
      val owners  = existingUsers.getOrElse(filename, Set.empty) -- imported
      val several = Option.when(imported.size > 1)(s"The file '$filename' is used by several resources: $users.")
      val taken   = Option.when(owners.nonEmpty)(
        s"The file '$filename', used by $users, already belongs to ${iriList(owners)}.",
      )
      several.toList ++ taken
    }

  private def iriList(iris: Set[String]): String = iris.toList.sorted.map(iri => s"<$iri>").mkString(", ")

  private def resourcesByFilename(data: Path): Task[Map[String, Set[String]]] = ZIO.attemptBlocking {
    val filenames = mutable.Map.empty[String, String]
    val external  = mutable.Set.empty[String]
    foreachQuad(data) { quad =>
      if (quad.getPredicate.hasURI(KnoraBase.InternalFilename))
        filenames.update(quad.getSubject.toString, quad.getObject.getLiteralLexicalForm)
      else if (quad.getPredicate.hasURI(Rdf.Type) && quad.getObject.hasURI(KnoraBase.StillImageExternalFileValue))
        external.add(quad.getSubject.toString): Unit
    }
    val stored = (filenames --= external).filterInPlace((_, filename) => filename != PlaceholderIri.instance.value)
    val users  = mutable.Map.empty[String, Set[String]]
    foreachQuad(data) { quad =>
      if (quad.getObject.isURI)
        stored
          .get(quad.getObject.getURI)
          .foreach(filename =>
            users.updateWith(filename)(known => Some(known.getOrElse(Set.empty) + quad.getSubject.toString)),
          )
    }
    users.toMap
  }

  private def foreachQuad(data: Path)(f: Quad => Unit): Unit =
    RDFParser
      .source(data.toFile.toPath)
      .lang(Lang.NQUADS)
      .parse(new StreamRDFBase { override def quad(quad: Quad): Unit = f(quad) })
}

object ImportedFileUse {
  val layer = ZLayer.derive[ImportedFileUse]
}
