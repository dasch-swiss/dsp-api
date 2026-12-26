/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */
package org.knora.webapi.slice.ontology.smartiri

import zio.*

import dsp.errors.BadRequestException
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.util.ErrorHandlingMap
import org.knora.webapi.messages.v2.responder.ontologymessages.EntityInfoGetResponseV2
import org.knora.webapi.slice.ontology.api.ApiClass
import org.knora.webapi.slice.ontology.api.ApiDefinitionMaker
import org.knora.webapi.slice.ontology.api.ApiProperty
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.domain.service.DefinitionIriConverter
import org.knora.webapi.slice.ontology.domain.service.OntologyCacheHelpers
import org.knora.webapi.slice.ontology.domain.service.RequestedEntity
import org.knora.webapi.slice.ontology.domain.service.SmartIriBridge

final class SmartIriEntityInfoService(
  ontologyCacheHelpers: OntologyCacheHelpers,
  smartIriCache: SmartIriOntologyCache,
  converter: DefinitionIriConverter,
  apiDefinitionMaker: ApiDefinitionMaker,
  bridge: SmartIriBridge,
) {

  def getEntityInfos(
    classIris: Set[SmartIri] = Set.empty,
    propertyIris: Set[SmartIri] = Set.empty,
  ): Task[EntityInfoGetResponseV2] = {
    val classes     = classIris.map(iri => iri -> RequestedEntity.from(iri.toString, converter))
    val properties  = propertyIris.map(iri => iri -> RequestedEntity.from(iri.toString, converter))
    val notOurs     = (classes ++ properties).collect { case (iri, None) => iri }
    val definitions = SmartIriDefinitions(bridge)
    for {
      _ <- ZIO
             .fail(BadRequestException(s"Some requested entities are not Knora entities: ${notOurs.mkString(", ")}"))
             .when(notOurs.nonEmpty)
      found <- ontologyCacheHelpers.findEntities(classes.flatMap(_._2), properties.flatMap(_._2))
      view  <- smartIriCache.getCacheData
      infos <- ZIO.attempt {
                 val classInfos = classes.collect { case (iri, Some(requested)) =>
                   iri -> ((found.classes(requested), requested.apiIri.map(_.schema)) match {
                     case (info: ClassInfo, None)         => view.classes.getOrElse(info.classIri, definitions.classInfo(info))
                     case (info: ClassInfo, Some(schema)) =>
                       definitions.apiClass(apiDefinitionMaker.makeClass(info, schema), schema)
                     case (definition: ApiClass, schema) =>
                       definitions.apiClass(definition, schema.getOrElse(ApiV2Complex))
                   })
                 }
                 val propertyInfos = properties.collect { case (iri, Some(requested)) =>
                   iri -> ((found.properties(requested), requested.apiIri.map(_.schema)) match {
                     case (info: PropertyInfo, None) =>
                       view.properties.getOrElse(info.propertyIri, definitions.propertyInfo(info))
                     case (info: PropertyInfo, Some(schema)) =>
                       definitions.apiProperty(apiDefinitionMaker.makeProperty(info, schema), schema)
                     case (definition: ApiProperty, schema) =>
                       definitions.apiProperty(definition, schema.getOrElse(ApiV2Complex))
                   })
                 }
                 EntityInfoGetResponseV2(
                   new ErrorHandlingMap(classInfos.toMap, key => s"Resource class $key not found"),
                   new ErrorHandlingMap(propertyInfos.toMap, key => s"Property $key not found"),
                 )
               }
    } yield infos
  }

  def isSubClass(subClassIri: SmartIri, superClassIri: SmartIri): Task[Boolean] =
    smartIriCache.getCacheData.flatMap(cache =>
      ZIO
        .fromOption(cache.classToSuperClassLookup.get(subClassIri))
        .mapBoth(_ => BadRequestException(s"Class $subClassIri not found"), _.contains(superClassIri)),
    )
}

object SmartIriEntityInfoService {
  val layer: URLayer[
    OntologyCacheHelpers & SmartIriOntologyCache & DefinitionIriConverter & ApiDefinitionMaker & SmartIriBridge,
    SmartIriEntityInfoService,
  ] = ZLayer.derive[SmartIriEntityInfoService]
}
