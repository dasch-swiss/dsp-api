/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo

import java.time.Instant
import scala.language.strictEquality

import org.knora.sparqlbuilder.*
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object ChangePropertyGuiElementQuery {

  def build(
    ontologyIri: OntologyIri,
    propertyIri: PropertyIri,
    maybeLinkValuePropertyIri: Option[PropertyIri],
    maybeNewGuiElement: Option[EntityRef],
    newGuiAttributes: Set[String],
    lastModificationDate: Instant,
    currentTime: Instant,
  ): Update = {
    // A link property's link value property carries the same GUI element and attributes,
    // so it is cleared and re-set alongside the property itself.
    val guiAttributes = newGuiAttributes.toList.map(Literal.string)
    val previousDate  = Literal.dateTime(lastModificationDate)
    val currentDate   = Literal.dateTime(currentTime)

    Update(
      sparql"""|PREFIX owl: <http://www.w3.org/2002/07/owl#>
               |PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
               |PREFIX salsah-gui: <http://www.knora.org/ontology/salsah-gui#>
               |
               |DELETE {
               |  GRAPH $ontologyIri {
               |    $ontologyIri knora-base:lastModificationDate $previousDate .
               |    $propertyIri salsah-gui:guiElement ?oldGuiElement .
               |    $propertyIri salsah-gui:guiAttribute ?oldGuiAttribute .
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          sparql"$lp salsah-gui:guiElement ?oldLinkValuePropertyGuiElement .",
        )}
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          sparql"$lp salsah-gui:guiAttribute ?oldLinkValuePropertyGuiAttribute .",
        )}
               |  }
               |}
               |INSERT {
               |  GRAPH $ontologyIri {
               |    $ontologyIri knora-base:lastModificationDate $currentDate .
               |    ${maybeNewGuiElement.whenSome(e => sparql"$propertyIri salsah-gui:guiElement $e .")}
               |    ${guiAttributes.map(a => sparql"$propertyIri salsah-gui:guiAttribute $a .").joinLines}
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          maybeNewGuiElement.whenSome(e => sparql"$lp salsah-gui:guiElement $e ."),
        )}
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          guiAttributes.map(a => sparql"$lp salsah-gui:guiAttribute $a .").joinLines,
        )}
               |  }
               |}
               |WHERE {
               |  GRAPH $ontologyIri {
               |    $ontologyIri a owl:Ontology ;
               |      knora-base:lastModificationDate $previousDate .
               |    OPTIONAL { $propertyIri salsah-gui:guiElement ?oldGuiElement . }
               |    OPTIONAL { $propertyIri salsah-gui:guiAttribute ?oldGuiAttribute . }
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          sparql"OPTIONAL { $lp salsah-gui:guiElement ?oldLinkValuePropertyGuiElement . }",
        )}
               |    ${maybeLinkValuePropertyIri.whenSome(lp =>
          sparql"OPTIONAL { $lp salsah-gui:guiAttribute ?oldLinkValuePropertyGuiAttribute . }",
        )}
               |  }
               |}""".render,
    )
  }
}
