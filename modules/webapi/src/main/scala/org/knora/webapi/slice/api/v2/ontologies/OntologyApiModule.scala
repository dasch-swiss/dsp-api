/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.api.v2.ontologies

import zio.*

import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.responders.v2.OntologyResponderV2
import org.knora.webapi.slice.common.api.AuthorizationRestService
import org.knora.webapi.slice.common.api.BaseEndpoints
import org.knora.webapi.slice.common.api.KnoraResponseRenderer
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.RequestIris
import org.knora.webapi.slice.ontology.domain.service.CardinalityService
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.OntologyRepo

object OntologyApiModule { self =>

  type Dependencies =
    // format: off
    AuthorizationRestService &
    AppConfig &
    ApiDefinitionMaker &
    DefinitionIriConverter &
    RequestIris &
    BaseEndpoints &
    CardinalityService &
    IriConverter &
    KnoraResponseRenderer &
    OntologyCacheHelpers &
    OntologyRepo &
    OntologyResponderV2 &
    StringFormatter
    // format: on

  type Provided = OntologiesServerEndpoints

  val layer: URLayer[self.Dependencies, self.Provided] =
    (RestCardinalityService.layer ++ OntologyV2RequestParser.layer ++ OntologiesEndpoints.layer) >+>
      OntologiesRestService.layer >>>
      OntologiesServerEndpoints.layer
}
