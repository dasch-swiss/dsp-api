/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.standoff.service

import zio.*
import zio.cache.Cache
import zio.cache.Lookup

import scala.language.strictEquality

import dsp.errors.*
import org.knora.webapi.*
import org.knora.webapi.config.AppConfig
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2
import org.knora.webapi.messages.util.standoff.StandoffTagUtilV2.XMLTagItem
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.service.KnoraProjectService
import org.knora.webapi.slice.common.StandoffMappingElementIri
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.common.WithFrom
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.infrastructure.CacheManager
import org.knora.webapi.slice.ontology.domain.model.Cardinality.AtLeastOne
import org.knora.webapi.slice.ontology.domain.model.Cardinality.ExactlyOne
import org.knora.webapi.slice.ontology.domain.service.EntityInfos
import org.knora.webapi.slice.ontology.domain.service.StandoffEntityInfoService
import org.knora.webapi.slice.resources.repo.GetMappingQuery
import org.knora.webapi.slice.resources.repo.model.MappingElement
import org.knora.webapi.slice.resources.repo.model.MappingStandoffDatatypeClass
import org.knora.webapi.slice.resources.repo.model.MappingXMLAttribute
import org.knora.webapi.slice.standoff.repo.GetXslTransformationMetadataQuery
import org.knora.webapi.store.iiif.api.SipiService
import org.knora.webapi.store.triplestore.api.TriplestoreService

/**
 * Looks up XML→standoff mappings and the XSL transformations they reference.
 *
 * Extracted from `StandoffResponderV2` so that callers can invoke these read
 * operations directly instead of via `MessageRelay`. Mapping creation
 * (`createMappingV2`) remains on `StandoffResponderV2` and uses this service
 * for the XSL transformation lookup it needs internally.
 */
trait StandoffMappingService {

  /**
   * Loads a mapping from the cache or, on miss, from the triplestore. Validates
   * the standoff classes/properties referenced by the mapping against the
   * ontology.
   */
  def getMappingV2(mappingIri: StandoffMappingIri): Task[GetMappingResponseV2]

  /**
   * Resolves the URL of the XSL transformation file in Sipi and fetches its
   * contents (cached after the first request).
   */
  def getXSLTransformation(xslTransformationIri: IRI): Task[String]

  /**
   * Validates the standoff classes/properties referenced by `mappingXMLtoStandoff`
   * against the ontology and returns the resolved entities. Used by mapping
   * creation to fail fast before persisting an invalid mapping.
   */
  def getStandoffEntitiesFromMappingV2(
    mappingXMLtoStandoff: MappingXMLtoStandoff,
  ): Task[EntityInfos]
}

final class StandoffMappingServiceLive(
  appConfig: AppConfig,
  triplestore: TriplestoreService,
  standoffEntityInfoService: StandoffEntityInfoService,
  projectService: KnoraProjectService,
  xsltCache: Cache[String, Throwable, String],
  mappingCache: Cache[StandoffMappingIri, Throwable, MappingXMLtoStandoff],
) extends StandoffMappingService {

  private val xmlMimeTypes = Set("text/xml", "application/xml", "application/xslt+xml")

  override def getMappingV2(mappingIri: StandoffMappingIri): Task[GetMappingResponseV2] = {
    val mapping: Task[GetMappingResponseV2] =
      for {
        m        <- mappingCache.get(mappingIri)
        entities <- getStandoffEntitiesFromMappingV2(m)
      } yield GetMappingResponseV2(mappingIri, m, entities)
    mapping.mapError { case e: Exception =>
      BadRequestException(s"An error occurred when requesting mapping $mappingIri: ${e.getMessage}")
    }
  }

  override def getXSLTransformation(
    xslTransformationIri: IRI,
  ): Task[String] = {
    val Q       = GetXslTransformationMetadataQuery
    val xsltUrl = (for {
      result <- triplestore.query(Q.build(xslTransformationIri))

      row <- result.results.bindings match {
               case head +: Nil => ZIO.succeed(head.rowMap)
               case Nil         =>
                 ZIO.fail(NotFoundException(s"XSL transformation $xslTransformationIri not found"))
               case _ =>
                 ZIO.fail(
                   InconsistentRepositoryDataException(
                     s"${OntologyConstants.KnoraBase.XSLTransformation} $xslTransformationIri is supposed to have exactly one value of type ${OntologyConstants.KnoraBase.TextFileValue}",
                   ),
                 )
             }

      _ <- ZIO
             .fail(
               BadRequestException(
                 s"Resource $xslTransformationIri is not a ${OntologyConstants.KnoraBase.XSLTransformation}",
               ),
             )
             .when(row(Q.resourceClass) != OntologyConstants.KnoraBase.XSLTransformation)

      mimeType     = row(Q.internalMimeType)
      fileValueIri = row(Q.fileValueIri)
      _           <-
        ZIO
          .fail(
            BadRequestException(
              s"Expected $fileValueIri to be an XML file referring to an XSL transformation, but it has MIME type $mimeType",
            ),
          )
          .when(!xmlMimeTypes.contains(mimeType))

      projectIri <- ZIO.fromEither(ProjectIri.from(row(Q.projectIri))).mapError(BadRequestException.apply)
      project    <- projectService
                   .findById(projectIri)
                   .someOrFail(InconsistentRepositoryDataException(s"Project $projectIri not found"))
    } yield s"${appConfig.sipi.internalBaseUrl}/${project.shortcode.value}/${row(Q.internalFilename)}/file").mapError {
      case notFound: NotFoundException =>
        BadRequestException(s"XSL transformation $xslTransformationIri not found: ${notFound.message}")
      case other => other
    }

    for {
      url  <- xsltUrl
      xslt <- xsltCache.get(url)
    } yield xslt
  }

  override def getStandoffEntitiesFromMappingV2(
    mappingXMLtoStandoff: MappingXMLtoStandoff,
  ): Task[EntityInfos] = {
    val mappingStandoffToXML: Map[ClassIri, XMLTagItem] =
      StandoffTagUtilV2.invertXMLToStandoffMapping(mappingXMLtoStandoff)
    val standoffClassIris: Set[ClassIri]       = mappingStandoffToXML.keySet
    val standoffPropertyIris: Set[PropertyIri] = mappingStandoffToXML.values.flatMap(_.attributes.keySet).toSet
    val systemOrDatatypePropsAsAttr            =
      standoffPropertyIris.intersect(StandoffProperties.systemProperties ++ StandoffProperties.dataTypeProperties)

    for {
      _ <-
        ZIO
          .fail(
            InvalidStandoffException(
              s"attempt to define attributes for system or data type properties: ${systemOrDatatypePropsAsAttr.mkString(", ")}",
            ),
          )
          .when(systemOrDatatypePropsAsAttr.nonEmpty)

      standoffClasses <- standoffEntityInfoService.findStandoffEntities(classes = standoffClassIris).map(_.classes)

      standoffProperties <-
        standoffEntityInfoService
          .findStandoffEntities(
            properties = standoffClasses.values
              .flatMap(_.allCardinalities.keySet)
              .collect { case propertyIri: PropertyIri => propertyIri }
              .toSet,
          )
          .map(_.properties)

      missingProperties = standoffPropertyIris -- standoffProperties.keySet
      _                <-
        ZIO
          .fail(StandoffMappingService.standoffPropertiesNotFound(missingProperties.map(_.value)))
          .when(missingProperties.nonEmpty)

      _ <- ZIO.attempt {
             mappingStandoffToXML.foreach { case (standoffClass, xmlTag) =>
               val classInfo                                            = standoffClasses(standoffClass)
               val standoffPropertiesForStandoffClass: Set[PropertyRef] = xmlTag.attributes.keySet.toSet

               val withoutCardinality = standoffPropertiesForStandoffClass -- classInfo.allCardinalities.keySet

               if (withoutCardinality.nonEmpty) {
                 throw NotFoundException(
                   s"the following standoff properties have no cardinality for $standoffClass: ${withoutCardinality.mkString(", ")}",
                 )
               }

               val requiredPropsForClass: Set[PropertyRef] = classInfo.allCardinalities.filter { case (_, card) =>
                 card.cardinality == ExactlyOne || card.cardinality == AtLeastOne
               }.keySet -- StandoffProperties.systemProperties -- StandoffProperties.dataTypeProperties

               val missingRequired = requiredPropsForClass -- standoffPropertiesForStandoffClass

               if (missingRequired.nonEmpty) {
                 throw NotFoundException(
                   s"the following required standoff properties are not defined for the standoff class $standoffClass: ${missingRequired.mkString(", ")}",
                 )
               }

               classInfo.standoffDataType match {
                 case Some(dataType: StandoffDataTypeClasses.Value) =>
                   val dataTypeFromMapping: XMLStandoffDataTypeClass = xmlTag.tagItem.mapping.dataType.getOrElse(
                     throw InvalidStandoffException(s"no data type provided for $standoffClass, but $dataType required"),
                   )
                   if (dataTypeFromMapping.standoffDataTypeClass != dataType) {
                     throw InvalidStandoffException(
                       s"wrong data type ${dataTypeFromMapping.standoffDataTypeClass} provided for $standoffClass, but $dataType required",
                     )
                   }
                 case None =>
                   if (xmlTag.tagItem.mapping.dataType.nonEmpty) {
                     throw InvalidStandoffException(
                       s"no data type expected for $standoffClass, but ${xmlTag.tagItem.mapping.dataType.get.standoffDataTypeClass} given",
                     )
                   }
               }
             }
           }
    } yield EntityInfos(standoffClasses, standoffProperties)
  }
}

object StandoffMappingService {

  def standoffPropertiesNotFound(iris: Iterable[IRI]): NotFoundException =
    NotFoundException(
      s"the ontology responder could not find information about these standoff properties: ${iris.mkString(", ")}",
    )

  /**
   * Pure transformation used both during mapping creation (in
   * `StandoffResponderV2.createMappingV2`) and when reading a mapping back from
   * the triplestore.
   */
  def transformMappingElementsToMappingXMLtoStandoff(
    mappingElements: Seq[MappingElement],
    defaultXSLTransformation: Option[IRI],
  ): MappingXMLtoStandoff = {
    val mappingXMLToStandoff = mappingElements.foldLeft(
      MappingXMLtoStandoff(
        namespace = Map.empty[String, Map[String, Map[String, XMLTag]]],
        defaultXSLTransformation = None,
      ),
    ) { case (acc, curEle) =>
      val tagname   = curEle.tagName
      val namespace = curEle.namespace
      val classname = curEle.className

      val namespaceMap: Map[String, Map[String, XMLTag]] =
        acc.namespace.getOrElse(namespace, Map.empty[String, Map[String, XMLTag]])

      val standoffClassIri = curEle.standoffClass

      val attributeNodes: Seq[MappingXMLAttribute]                         = curEle.attributes
      val attributeNodesByNamespace: Map[String, Seq[MappingXMLAttribute]] = attributeNodes.groupBy(_.namespace)

      val attributes: Map[String, Map[String, PropertyIri]] = attributeNodesByNamespace.map { case (ns, attrNodes) =>
        val attributesInNamespace: Map[String, PropertyIri] = attrNodes.foldLeft(Map.empty[String, PropertyIri]) {
          case (acc, attrEle) =>
            val attrName = attrEle.attributeName
            if (acc.contains(attrName)) {
              throw BadRequestException("Duplicate attribute name in namespace")
            }
            acc + (attrName -> attrEle.standoffProperty)
        }
        ns -> attributesInNamespace
      }

      val dataTypeOption: Option[XMLStandoffDataTypeClass] = curEle.standoffDataTypeClass match {
        case Some(dataTypeClass: MappingStandoffDatatypeClass) =>
          val dataType = StandoffDataTypeClasses.lookup(
            dataTypeClass.datatype,
            throw BadRequestException(s"Invalid data type provided for $tagname"),
          )
          Some(
            XMLStandoffDataTypeClass(
              standoffDataTypeClass = dataType,
              dataTypeXMLAttribute = dataTypeClass.attributeName,
            ),
          )
        case None => None
      }

      val newNamespaceMap: Map[String, Map[String, XMLTag]] = namespaceMap.get(tagname) match {
        case Some(tagMap: Map[String, XMLTag]) =>
          tagMap.get(classname) match {
            case Some(_) => throw BadRequestException("Duplicate tag and classname combination in the same namespace")
            case None    =>
              val xmlElementDef = XMLTag(
                name = tagname,
                mapping = XMLTagToStandoffClass(
                  standoffClassIri = standoffClassIri,
                  attributesToProps = attributes,
                  dataType = dataTypeOption,
                ),
                separatorRequired = curEle.separatorRequired,
              )
              val combinedClassDef: Map[String, XMLTag] = namespaceMap(tagname) + (classname -> xmlElementDef)
              namespaceMap + (tagname -> combinedClassDef)
          }
        case None =>
          namespaceMap + (tagname -> Map(
            classname -> XMLTag(
              name = tagname,
              mapping = XMLTagToStandoffClass(
                standoffClassIri = standoffClassIri,
                attributesToProps = attributes,
                dataType = dataTypeOption,
              ),
              separatorRequired = curEle.separatorRequired,
            ),
          ))
      }

      MappingXMLtoStandoff(
        namespace = acc.namespace + (namespace -> newNamespaceMap),
        defaultXSLTransformation = defaultXSLTransformation,
      )
    }

    // run inversion checks for duplicate use of standoff class IRIs and property IRIs
    StandoffTagUtilV2.invertXMLToStandoffMapping(mappingXMLToStandoff)
    mappingXMLToStandoff
  }
}

object StandoffMappingServiceLive {

  private val CacheCapacity: Int = 1_000

  /**
   * Keeps a loaded value until [[CacheManager.clearAll]] or eviction at `CacheCapacity`, and retains a failed load
   * for `Duration.Zero`, so the next request loads again. The load is uninterruptible because concurrent requests for
   * a key await the first caller's load, and interrupting that caller would fail them all.
   */
  private[service] def makeCache[K, V](cacheManager: CacheManager)(load: K => Task[V]): UIO[Cache[K, Throwable, V]] =
    for {
      cache <- Cache.makeWith(CacheCapacity, Lookup((key: K) => load(key).uninterruptible)) {
                 case Exit.Success(_) => Duration.Infinity
                 case Exit.Failure(_) => Duration.Zero
               }
      _ <- cacheManager.onClearAll(cache.invalidateAll)
    } yield cache

  /** Reads a mapping from the triplestore and parses it into a `MappingXMLtoStandoff`. */
  private def loadMapping(triplestore: TriplestoreService)(mappingIri: StandoffMappingIri): Task[MappingXMLtoStandoff] =
    for {
      mappingResponse <- triplestore.query(GetMappingQuery.build(mappingIri.value))

      _ <- ZIO
             .fail(BadRequestException(s"mapping $mappingIri does not exist in triplestore"))
             .when(mappingResponse.statements.isEmpty)

      (mappingElementStatements, otherStatements) =
        mappingResponse.statements.partition { case (_: IRI, assertions: Seq[(IRI, String)]) =>
          assertions.contains((OntologyConstants.Rdf.Type, OntologyConstants.KnoraBase.MappingElement))
        }

      mappingElements <-
        ZIO.foreach(mappingElementStatements.toSeq) { case (subjectIri: IRI, assertions: Seq[(IRI, String)]) =>
          val assertionsAsMap: Map[IRI, String] = assertions.toMap

          val attributeElementIris: Seq[IRI] =
            assertions.collect { case (OntologyConstants.KnoraBase.MappingHasXMLAttribute, iri) => iri }

          val dataTypeOption: Option[IRI] =
            assertionsAsMap.get(OntologyConstants.KnoraBase.MappingHasStandoffDataTypeClass)

          for {
            standoffClass <-
              readStored(ClassIri, assertionsAsMap(OntologyConstants.KnoraBase.MappingHasStandoffClass))
            attributes <-
              ZIO.foreach(attributeElementIris) { attributeElementIri =>
                val attributeStatementsAsMap: Map[IRI, String] = otherStatements(attributeElementIri).toMap
                readStored(
                  PropertyIri,
                  attributeStatementsAsMap(OntologyConstants.KnoraBase.MappingHasStandoffProperty),
                ).map(standoffProperty =>
                  MappingXMLAttribute(
                    attributeName = attributeStatementsAsMap(OntologyConstants.KnoraBase.MappingHasXMLAttributename),
                    namespace = attributeStatementsAsMap(OntologyConstants.KnoraBase.MappingHasXMLNamespace),
                    standoffProperty = standoffProperty,
                    mappingXMLAttributeElementIri = StandoffMappingElementIri.unsafeFrom(attributeElementIri),
                  ),
                )
              }
          } yield MappingElement(
            tagName = assertionsAsMap(OntologyConstants.KnoraBase.MappingHasXMLTagname),
            namespace = assertionsAsMap(OntologyConstants.KnoraBase.MappingHasXMLNamespace),
            className = assertionsAsMap(OntologyConstants.KnoraBase.MappingHasXMLClass),
            standoffClass = standoffClass,
            mappingElementIri = StandoffMappingElementIri.unsafeFrom(subjectIri),
            standoffDataTypeClass = dataTypeOption.map { dataTypeElementIri =>
              val dataTypeAssertionsAsMap: Map[IRI, String] = otherStatements(dataTypeElementIri).toMap
              MappingStandoffDatatypeClass(
                datatype = dataTypeAssertionsAsMap(OntologyConstants.KnoraBase.MappingHasStandoffClass),
                attributeName = dataTypeAssertionsAsMap(OntologyConstants.KnoraBase.MappingHasXMLAttributename),
                mappingStandoffDataTypeClassElementIri = StandoffMappingElementIri.unsafeFrom(dataTypeElementIri),
              )
            },
            attributes = attributes,
            separatorRequired = assertionsAsMap(OntologyConstants.KnoraBase.MappingElementRequiresSeparator).toBoolean,
          )
        }

      defaultXSLTransformationOption =
        otherStatements(mappingIri.value).find { case (pred: IRI, _: String) =>
          pred == OntologyConstants.KnoraBase.MappingHasDefaultXSLTransformation
        }.map { case (_: IRI, xslTransformationIri: IRI) => xslTransformationIri }

      mappingXMLToStandoff =
        StandoffMappingService.transformMappingElementsToMappingXMLtoStandoff(
          mappingElements,
          defaultXSLTransformationOption,
        )
    } yield mappingXMLToStandoff

  private def readStored[A](reader: WithFrom[String, A], iri: IRI): IO[InconsistentRepositoryDataException, A] =
    ZIO.fromEither(reader.from(iri)).mapError(InconsistentRepositoryDataException(_))

  // Built by hand rather than with `ZLayer.derive`: zio-cache's `Cache` is variant in its key and value, so the two
  // caches would merge into one type in a `ZEnvironment` and neither could be looked up.
  val layer: URLayer[
    AppConfig & TriplestoreService & StandoffEntityInfoService & SipiService & KnoraProjectService & CacheManager,
    StandoffMappingService,
  ] =
    ZLayer.fromZIO {
      for {
        appConfig                 <- ZIO.service[AppConfig]
        triplestore               <- ZIO.service[TriplestoreService]
        standoffEntityInfoService <- ZIO.service[StandoffEntityInfoService]
        sipiService               <- ZIO.service[SipiService]
        projectService            <- ZIO.service[KnoraProjectService]
        cacheManager              <- ZIO.service[CacheManager]
        xsltCache                 <- makeCache[String, String](cacheManager)(
                       sipiService.getTextFileRequest(_, classOf[StandoffMappingServiceLive].getName),
                     )
        mappingCache <- makeCache[StandoffMappingIri, MappingXMLtoStandoff](cacheManager)(loadMapping(triplestore))
      } yield StandoffMappingServiceLive(
        appConfig,
        triplestore,
        standoffEntityInfoService,
        projectService,
        xsltCache,
        mappingCache,
      )
    }
}
