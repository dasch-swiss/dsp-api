/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.defaults

import org.knora.webapi.messages.store.triplestoremessages.RdfDataObject

object BuiltInGraphs {

  private val knoraBase = RdfDataObject(
    path = "knora-ontologies/knora-base.ttl",
    name = "http://www.knora.org/ontology/knora-base",
  )

  private val withoutVersion: List[RdfDataObject] = List(
    RdfDataObject(
      path = "knora-ontologies/salsah-gui.ttl",
      name = "http://www.knora.org/ontology/salsah-gui",
    ),
    RdfDataObject(
      path = "knora-ontologies/standoff-onto.ttl",
      name = "http://www.knora.org/ontology/standoff",
    ),
    RdfDataObject(
      path = "knora-ontologies/standoff-data.ttl",
      name = "http://www.knora.org/data/standoff",
    ),
    RdfDataObject(
      path = "knora-ontologies/knora-admin.ttl",
      name = "http://www.knora.org/ontology/knora-admin",
    ),
  )

  val versionGraphLast: List[RdfDataObject] = withoutVersion :+ knoraBase
}
