/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.ontology.repo.service

import org.apache.jena.datatypes.xsd.XSDDatatype
import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.update.UpdateExecutionFactory
import org.apache.jena.update.UpdateFactory
import zio.*

import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.TimeoutException
import scala.jdk.CollectionConverters.*
import scala.language.strictEquality
import scala.util.Try

import dsp.errors.*
import org.knora.webapi.KnoraBaseVersionString
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.store.triplestoremessages.SparqlExtendedConstructResponse
import org.knora.webapi.messages.util.ErrorHandlingMap
import org.knora.webapi.messages.util.OntologyUtil
import org.knora.webapi.messages.util.rdf.JenaConversions
import org.knora.webapi.messages.util.rdf.JenaModel
import org.knora.webapi.messages.util.rdf.RdfModel
import org.knora.webapi.messages.v2.responder.ontologymessages.OwlCardinality.*
import org.knora.webapi.responders.v2.ontology.OntologyHelpers
import org.knora.webapi.responders.v2.ontology.OntologyHelpers.OntologyGraph
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.service.KnoraProjectRepo
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.EntityIri
import org.knora.webapi.slice.common.iri.EntityRef
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.ClassDefinition
import org.knora.webapi.slice.ontology.domain.model.ClassInfo
import org.knora.webapi.slice.ontology.domain.model.IndividualDefinition
import org.knora.webapi.slice.ontology.domain.model.Ontology
import org.knora.webapi.slice.ontology.domain.model.OntologyMetadata
import org.knora.webapi.slice.ontology.domain.model.PropertyDefinition
import org.knora.webapi.slice.ontology.domain.model.PropertyInfo
import org.knora.webapi.slice.ontology.repo.GetAllOntologiesMetadataQuery
import org.knora.webapi.slice.ontology.repo.GetOntologyGraphQuery
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.store.triplestore.api.RequestWrites
import org.knora.webapi.store.triplestore.api.TriplestoreService
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update

object OntologyCache {
  // The global ontology cache lock. This is needed because every ontology update replaces the whole ontology cache
  // (because definitions in one ontology can refer to definitions in another ontology). Without a global lock,
  // concurrent updates (even to different ontologies) could overwrite each other.
  val ONTOLOGY_CACHE_LOCK_IRI = "http://rdfh.ch/ontologies"

  private val lateRefreshLimit: Duration = 2.minutes

  /**
   * Checks a class definition to ensure that it doesn't refer to any ontologies of other projects.
   *
   * @param cache    the ontology cache data.
   * @param classDef the class definition.
   * @param errorFun a function that throws an exception with the specified message if the property definition is invalid.
   */
  def checkOntologyReferencesInClassDef(
    cache: OntologyCacheData,
    classDef: ClassDefinition,
    errorFun: String => Nothing,
  ): Unit = {
    classDef.subClassOf.foreach(checkOntologyReferenceInEntity(cache, classDef.classIri, _, errorFun))
    classDef.directCardinalities.keys.foreach(checkOntologyReferenceInEntity(cache, classDef.classIri, _, errorFun))
  }

  /**
   * Checks a reference between an ontology entity and another ontology entity to see if the target
   * is in an ontology of another project.
   *
   * @param ontologyCacheData the ontology cache data.
   * @param sourceEntityIri   the entity whose definition contains the reference.
   * @param targetEntityIri   the entity that's the target of the reference.
   * @param errorFun          a function that throws an exception with the specified message if the reference is invalid.
   */
  private def checkOntologyReferenceInEntity(
    ontologyCacheData: OntologyCacheData,
    sourceEntityIri: EntityIri,
    targetEntityIri: EntityRef,
    errorFun: String => Nothing,
  ): Unit =
    targetEntityIri match {
      case targetIri: EntityIri =>
        val sourceOntologyIri      = sourceEntityIri.ontologyIri
        val sourceOntologyMetadata = ontologyCacheData.ontologies(sourceOntologyIri).metadata

        val targetOntologyIri      = targetIri.ontologyIri
        val targetOntologyMetadata = ontologyCacheData.ontologies(targetOntologyIri).metadata

        if (sourceOntologyMetadata.projectIri != targetOntologyMetadata.projectIri) {
          if (!targetOntologyIri.isBuiltIn) {
            errorFun(
              s"Entity $sourceEntityIri refers to entity $targetEntityIri, which is in an ontology that belongs to another project",
            )
          }
        }
      case _: ExternalIri => ()
    }

  /**
   * Checks a property definition to ensure that it doesn't refer to any ontologies of other projects.
   *
   * @param ontologyCacheData the ontology cache data.
   * @param propertyDef       the property definition.
   * @param errorFun          a function that throws an exception with the specified message if the property definition is invalid.
   */
  def checkOntologyReferencesInPropertyDef(
    ontologyCacheData: OntologyCacheData,
    propertyDef: PropertyDefinition,
    errorFun: String => Nothing,
  ): Unit = {
    // Ensure that the property isn't a subproperty of any property in an ontology of another project.

    for (subPropertyOf <- propertyDef.subPropertyOf) {
      checkOntologyReferenceInEntity(
        ontologyCacheData = ontologyCacheData,
        sourceEntityIri = propertyDef.propertyIri,
        targetEntityIri = subPropertyOf,
        errorFun = errorFun,
      )
    }

    // Ensure that the property doesn't have subject or object constraints pointing to an ontology of another project.

    propertyDef.subjectClassConstraint match {
      case Some(subjectClassConstraint) =>
        checkOntologyReferenceInEntity(
          ontologyCacheData = ontologyCacheData,
          sourceEntityIri = propertyDef.propertyIri,
          targetEntityIri = subjectClassConstraint,
          errorFun = errorFun,
        )

      case None => ()
    }

    propertyDef.objectClassConstraint match {
      case Some(objectClassConstraint) =>
        checkOntologyReferenceInEntity(
          ontologyCacheData = ontologyCacheData,
          sourceEntityIri = propertyDef.propertyIri,
          targetEntityIri = objectClassConstraint,
          errorFun = errorFun,
        )

      case None => ()
    }
  }

  /**
   * Checks references between ontologies to ensure that they do not refer to ontologies of other projects.
   *
   * @param ontologyCacheData the ontology cache data.
   */
  def checkReferencesBetweenOntologies(
    ontologyCacheData: OntologyCacheData,
  ): Unit =
    for (ontology <- ontologyCacheData.ontologies.values) {
      for (propertyInfo <- ontology.properties.values) {
        checkOntologyReferencesInPropertyDef(
          ontologyCacheData = ontologyCacheData,
          propertyDef = propertyInfo.definition,
          errorFun = { (msg: String) => throw InconsistentRepositoryDataException(msg) },
        )
      }

      for (classInfo <- ontology.classes.values) {
        checkOntologyReferencesInClassDef(
          cache = ontologyCacheData,
          classDef = classInfo.definition,
          errorFun = { (msg: String) => throw InconsistentRepositoryDataException(msg) },
        )
      }
    }

  /**
   * Creates an [[OntologyCacheData]] object on the basis of a map of ontology IRIs to the corresponding [[Ontology]].
   *
   * @param ontologies a map of ontology IRIs to the corresponding [[Ontology]]
   * @return An [[OntologyCacheData]] object
   */
  def make(ontologies: Map[OntologyIri, Ontology]): OntologyCacheData = {
    // A map of ontology IRIs to class IRIs in each ontology.
    val classIrisPerOntology: Map[OntologyIri, Set[ClassIri]] = ontologies.map { case (iri, ontology) =>
      val classIris = ontology.classes.values.map { (classInfo: ClassInfo) =>
        classInfo.definition.classIri
      }.toSet
      iri -> classIris
    }

    // A map of ontology IRIs to property IRIs in each ontology.
    val propertyIrisPerOntology: Map[OntologyIri, Set[PropertyIri]] = ontologies.map { case (iri, ontology) =>
      val propertyIris = ontology.properties.values.map { (propertyInfo: PropertyInfo) =>
        propertyInfo.definition.propertyIri
      }.toSet
      iri -> propertyIris
    }

    // Construct entity definitions.

    val readClassInfos: Map[ClassIri, ClassInfo] = ontologies.flatMap { case (_, ontology) =>
      ontology.classes
    }
    val readPropertyInfos: Map[PropertyIri, PropertyInfo] = ontologies.flatMap { case (_, ontology) =>
      ontology.properties
    }
    // A map of class IRIs to class definitions.
    val allClassDefs: Map[ClassIri, ClassDefinition] = readClassInfos.map { case (iri, classInfo) =>
      iri -> classInfo.definition
    }
    // A map of property IRIs to property definitions.
    val allPropertyDefs: Map[PropertyIri, PropertyDefinition] = readPropertyInfos.map { case (iri, propertyInfo) =>
      iri -> propertyInfo.definition
    }

    // Determine relations between entities.

    // A map of class IRIs to their immediate super classes.
    val directSubClassOfRelations: Map[ClassRef, Set[ClassRef]] = allClassDefs.map { case (classIri, classDef) =>
      classIri -> classDef.subClassOf
    }

    // A map of property IRIs to their immediate super properties.
    val directSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] = allPropertyDefs.map {
      case (propertyIri, propertyDef) => propertyIri -> propertyDef.subPropertyOf
    }

    val allClassIris    = readClassInfos.keySet
    val allPropertyIris = readPropertyInfos.keySet

    // A map in which each class IRI points to the full sequence of its super classes.
    val allSubClassOfRelations: Map[ClassRef, Seq[ClassRef]] = allClassIris.toSeq.map { classIri =>
      // get the hierarchically ordered super classes.
      val superClasses: Seq[ClassRef] = OntologyUtil.getAllBaseDefs[ClassRef](classIri, directSubClassOfRelations)
      // prepend the classIri to the sequence of super classes because a class is also a subclass of itself.
      (classIri, classIri +: superClasses)
    }.toMap

    // Make a map in which each property IRI points to the full set of its base properties. A property is also a subproperty of itself.
    val allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] = allPropertyIris.map { propertyIri =>
      (
        propertyIri,
        OntologyUtil.getAllBaseDefs[PropertyRef](propertyIri, directSubPropertyOfRelations).toSet + propertyIri,
      )
    }.toMap

    // A map in which each class IRI points to the full set of its subclasses. A class is also a subclass of itself.
    val allSuperClassOfRelations: Map[ClassRef, Set[ClassRef]] =
      OntologyHelpers.calculateSuperClassOfRelations(allSubClassOfRelations)

    // Make a map in which each property IRI points to the full set of its subproperties. A property is also a superproperty of itself.
    val allSuperPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] =
      OntologyHelpers.calculateSuperPropertiesOfRelations(allSubPropertyOfRelations)

    // A set of the IRIs of all properties used in cardinalities in standoff classes.
    val propertiesUsedInStandoffCardinalities: Set[PropertyRef] = readClassInfos.flatMap { case (_, readClassInfo) =>
      if (readClassInfo.isStandoffClass) {
        readClassInfo.allCardinalities.keySet
      } else {
        Set.empty[PropertyRef]
      }
    }.toSet

    // A set of the IRIs of all properties whose subject class constraint is a standoff class.
    val propertiesWithStandoffTagSubjects: Set[PropertyRef] = readPropertyInfos.flatMap {
      case (propertyIri, readPropertyInfo) =>
        readPropertyInfo.definition.subjectClassConstraint match {
          case Some(subjectClassConstraint: ClassIri) =>
            readClassInfos.get(subjectClassConstraint) match {
              case Some(subjectReadClassInfo: ClassInfo) =>
                if (subjectReadClassInfo.isStandoffClass) {
                  Some(propertyIri)
                } else {
                  None
                }

              case None => None
            }

          case _ => None
        }
    }.toSet

    val classDefinedInOntology = classIrisPerOntology.flatMap { case (ontoIri, classIris) =>
      classIris.map(_ -> ontoIri)
    }
    val propertyDefinedInOntology = propertyIrisPerOntology.flatMap { case (ontoIri, propertyIris) =>
      propertyIris.map(_ -> ontoIri)
    }

    val ontologiesErrorMap =
      new ErrorHandlingMap[OntologyIri, Ontology](ontologies, key => s"Ontology not found in ontologies: $key")
    val subClassOfRelationsErrorMap =
      new ErrorHandlingMap[ClassRef, Seq[ClassRef]](
        allSubClassOfRelations,
        key => s"Class not found in classToSuperClassLookup: $key",
      )
    val superClassOfRelationsErrorMap =
      new ErrorHandlingMap[ClassRef, Set[ClassRef]](
        allSuperClassOfRelations,
        key => s"Class not found in superClassOfRelations: $key",
      )
    val subPropertyOfRelationsErrorMap =
      new ErrorHandlingMap[PropertyRef, Set[PropertyRef]](
        allSubPropertyOfRelations,
        key => s"Property not found in allSubPropertyOfRelations: $key",
      )
    val superPropertyOfRelationsErrorMap =
      new ErrorHandlingMap[PropertyRef, Set[PropertyRef]](
        allSuperPropertyOfRelations,
        key => s"Property not found in allSuperPropertyOfRelations: $key",
      )
    val classDefinedInOntologyErrorMap =
      new ErrorHandlingMap[ClassIri, OntologyIri](
        classDefinedInOntology,
        key => s"Class not found classDefinedInOntology: $key",
      )
    val propertyDefinedInOntologyErrorMap =
      new ErrorHandlingMap[PropertyIri, OntologyIri](
        propertyDefinedInOntology,
        key => s"Property not found in propertyDefinedInOntology: $key",
      )
    val entityDefinedInOntologyErrorMap = new ErrorHandlingMap[EntityIri, OntologyIri](
      (propertyDefinedInOntology: Iterable[(EntityIri, OntologyIri)]).toMap ++ classDefinedInOntology,
      key => s"Property not found in propertyDefinedInOntology: $key",
    )

    val standoffProperties = propertiesUsedInStandoffCardinalities ++ propertiesWithStandoffTagSubjects

    OntologyCacheData(
      ontologies = ontologiesErrorMap,
      classToSuperClassLookup = subClassOfRelationsErrorMap,
      classToSubclassLookup = superClassOfRelationsErrorMap,
      subPropertyOfRelations = subPropertyOfRelationsErrorMap,
      superPropertyOfRelations = superPropertyOfRelationsErrorMap,
      classDefinedInOntology = classDefinedInOntologyErrorMap,
      propertyDefinedInOntology = propertyDefinedInOntologyErrorMap,
      entityDefinedInOntology = entityDefinedInOntologyErrorMap,
      standoffProperties = standoffProperties,
    )
  }

  /**
   * Checks that a property's `knora-base:subjectClassConstraint` or `knora-base:objectClassConstraint` is compatible with (i.e. a subclass of)
   * the ones in all its base properties.
   *
   * @param internalPropertyIri        the internal IRI of the property to be checked.
   * @param constraintPredicateIri     the internal IRI of the constraint, i.e. `knora-base:subjectClassConstraint` or `knora-base:objectClassConstraint`.
   * @param constraintValueToBeChecked the constraint value to be checked.
   * @param allSuperPropertyIris       the IRIs of all the base properties of the property, including indirect base properties and the property itself.
   * @param errorFun                   a function that throws an exception. It will be called with an error message argument if the property constraint is invalid.
   */
  def checkPropertyConstraint(
    cacheData: OntologyCacheData,
    internalPropertyIri: PropertyIri,
    constraintPredicateIri: PropertyIri,
    constraintValueToBeChecked: ClassRef,
    allSuperPropertyIris: Set[PropertyRef],
    errorFun: String => Nothing,
  ): Unit = {
    // The property constraint value must be a Knora class, or one of a limited set of classes defined in OWL.
    val superClassesOfConstraintValueToBeChecked: Set[ClassRef] =
      if (OntologyConstants.Owl.ClassesThatCanBeKnoraClassConstraints.contains(constraintValueToBeChecked.toString)) {
        Set(constraintValueToBeChecked)
      } else {
        cacheData.classToSuperClassLookup
          .getOrElse(
            constraintValueToBeChecked,
            errorFun(
              s"Property ${internalPropertyIri.shortName} cannot have a ${constraintPredicateIri.shortName} of " +
                s"${constraintValueToBeChecked.shortName}",
            ),
          )
          .toSet
      }

    // Get the definitions of all the Knora superproperties of the property.
    val superPropertyInfos: Set[PropertyInfo] = (allSuperPropertyIris - internalPropertyIri).collect {
      case superPropertyIri: PropertyIri =>
        cacheData
          .ontologies(superPropertyIri.ontologyIri)
          .properties
          .getOrElse(
            superPropertyIri,
            errorFun(
              s"Property ${internalPropertyIri.shortName} is a subproperty of ${superPropertyIri.shortName}, which is undefined",
            ),
          )
    }

    // For each superproperty definition, get the value of the specified constraint in that definition, if any. Here we
    // make a map of superproperty IRIs to superproperty constraint values.
    val superPropertyConstraintValues: Map[PropertyIri, ClassRef] = superPropertyInfos.flatMap { superPropertyInfo =>
      superPropertyInfo.definition.predicates
        .get(constraintPredicateIri)
        .map(
          _.singleClass.getOrElse(
            throw InconsistentRepositoryDataException(
              s"Property ${superPropertyInfo.definition.propertyIri} has an invalid object for $constraintPredicateIri",
            ),
          ),
        )
        .map { superPropertyConstraintValue =>
          superPropertyInfo.definition.propertyIri -> superPropertyConstraintValue
        }
    }.toMap

    // Check that the constraint value to be checked is a subclass of the constraint value in every superproperty.

    superPropertyConstraintValues.foreach { case (superPropertyIri, superPropertyConstraintValue) =>
      if (!superClassesOfConstraintValueToBeChecked.contains(superPropertyConstraintValue)) {
        errorFun(
          s"Property ${internalPropertyIri.shortName} cannot have a ${constraintPredicateIri.shortName} of " +
            s"${constraintValueToBeChecked.shortName}, because that is not a subclass of " +
            s"${superPropertyConstraintValue.shortName}, which is the ${constraintPredicateIri.shortName} of " +
            s"a base property, ${superPropertyIri.shortName}",
        )
      }
    }
  }

}

trait OntologyCache {

  /**
   * Loads and caches all ontology information.
   */
  def refreshCache(): Task[OntologyCacheData]

  final def refreshAfter(write: Task[Unit]): Task[OntologyCacheData] =
    ZIO.uninterruptibleMask { restore =>
      restore(write).onError(_ => refreshOnceWritten.whenZIO(RequestWrites.anySent)) *>
        restore(refreshCache()).onInterrupt(refreshOnceWritten)
    }

  private def refreshOnceWritten: UIO[Unit] =
    RequestWrites.onceWritten(
      ZIO
        .interruptible(
          refreshCache().disconnect.timeoutFail(TimeoutException("No answer in time"))(OntologyCache.lateRefreshLimit),
        )
        .catchAllCause(ZIO.logErrorCause("The ontology cache could not be refreshed", _))
        .forkDaemon
        .flatMap(_.join)
        .unit,
    )

  /**
   * Why the ontologies would fail to load, as [[refreshCache]] loads them, if `update` were run on the graph of
   * `ontologyIri`; `None` if they would load. The update runs on an in-memory copy of that graph: neither the
   * triplestore nor the cache changes.
   */
  def loadFailureAfter(ontologyIri: OntologyIri, update: Update): Task[Option[String]]

  /**
   * Gets the ontology data from the cache.
   *
   * @return an [[OntologyCacheData]]
   */
  def getCacheData: UIO[OntologyCacheData]
}

final case class OntologyCacheLive(triplestore: TriplestoreService, cacheDataRef: Ref[OntologyCacheData])(implicit
  stringFormatter: StringFormatter,
) extends OntologyCache {

  /**
   * Loads and caches all ontology information.
   */
  override def refreshCache(): Task[OntologyCacheData] =
    readOntologies(None).flatMap((metadata, graphs) => makeOntologyCache(metadata, graphs)).tap(cacheDataRef.set)

  override def loadFailureAfter(ontologyIri: OntologyIri, update: Update): Task[Option[String]] =
    readOntologies(Some((ontologyIri, update))).flatMap((metadata, graphs) =>
      makeOntologyCache(metadata, graphs).fold(e => Some(e.getMessage), _ => None),
    )

  /** The metadata and graphs of all ontologies, with `change` run on an in-memory copy of its ontology's graph. */
  private def readOntologies(
    change: Option[(OntologyIri, Update)],
  ): Task[(Map[OntologyIri, OntologyMetadata], Iterable[OntologyGraph])] =
    for {
      // Get all ontology metadata.
      _                           <- ZIO.logDebug(s"Loading ontologies into cache")
      allOntologyMetadataResponse <- triplestore.query(GetAllOntologiesMetadataQuery.build)
      allOntologyMetadata          = OntologyHelpers.buildOntologyMetadata(allOntologyMetadataResponse)

      knoraBaseOntologyMetadata =
        allOntologyMetadata.getOrElse(
          KnownIris.KnoraBase.Ontology,
          throw InconsistentRepositoryDataException(s"No knora-base ontology found"),
        )
      knoraBaseOntologyVersion =
        knoraBaseOntologyMetadata.ontologyVersion.getOrElse(
          throw InconsistentRepositoryDataException(
            "The knora-base ontology in the repository is not up to date. See the Knora documentation on repository updates.",
          ),
        )

      _ = if (knoraBaseOntologyVersion != KnoraBaseVersionString) {
            throw InconsistentRepositoryDataException(
              s"The knora-base ontology in the repository has version '$knoraBaseOntologyVersion', but this version of Knora requires '$KnoraBaseVersionString'. See the Knora documentation on repository updates.",
            )
          }

      // Get the contents of each named graph containing an ontology.
      ontologyGraphResponseTasks =
        allOntologyMetadata.keys.map { ontologyIri =>
          val ontology: OntologyMetadata =
            allOntologyMetadata(ontologyIri)
          val lastModificationDate: Option[Instant] =
            ontology.lastModificationDate
          val attachedToProject = ontology.projectIri

          // throw an exception if ontology doesn't have lastModificationDate property and isn't attached to system project
          lastModificationDate match {
            case None =>
              attachedToProject match {
                case Some(iri: ProjectIri) =>
                  if (iri != KnoraProjectRepo.builtIn.SystemProject.id) {
                    throw MissingLastModificationDateOntologyException(
                      s"Required property knora-base:lastModificationDate is missing in `$ontologyIri`",
                    )
                  }
                case _ => ()
              }
            case _ => ()
          }

          triplestore
            .query(GetOntologyGraphQuery.build(ontologyIri))
            .flatMap(graph =>
              change match {
                case Some((changed, update)) if changed == ontologyIri =>
                  runInMemory(ontologyIri, update, graph.rdfModel)
                case _ => graph.asExtended
              },
            )
            .map(OntologyGraph(ontologyIri, _))
        }

      ontologyGraphs <- ZIO.collectAll(ontologyGraphResponseTasks)
    } yield (allOntologyMetadata, ontologyGraphs)

  /** Runs `update` on a copy of `graph`, the content of the named graph `ontologyIri`, and returns the result. */
  private def runInMemory(
    ontologyIri: OntologyIri,
    update: Update,
    graph: RdfModel,
  ): Task[SparqlExtendedConstructResponse] =
    ZIO.attempt {
      val name  = ontologyIri.toString
      val model = ModelFactory.createDefaultModel().add(JenaConversions.asJenaDataset(graph).getDefaultModel)
      writeDatesAsInstant(model)
      val before  = ModelFactory.createDefaultModel().add(model)
      val dataset = DatasetFactory.create()
      dataset.addNamedModel(name, model)
      UpdateExecutionFactory.create(UpdateFactory.create(update.sparql), dataset).execute()
      val after = dataset.getNamedModel(name)
      if (after.isIsomorphicWith(before))
        throw InconsistentRepositoryDataException(
          s"The update of $ontologyIri changed nothing on an in-memory copy, so whether the ontologies still load after it was not checked.",
        )
      JenaModel(DatasetFactory.create(after))
    }.flatMap(SparqlExtendedConstructResponse.make(_))

  /**
   * Rewrites each `knora-base:lastModificationDate` in the lexical form of `Instant.toString`, which the update's date
   * guard uses. Fuseki compares dates by value and returns them in canonical form (`00.12Z` for `00.120Z`); an
   * in-memory model compares the lexical form, so without this the guard would not match.
   */
  private def writeDatesAsInstant(model: Model): Unit = {
    val predicate  = model.createProperty(OntologyConstants.KnoraBase.LastModificationDate)
    val statements = model.listStatements(null, predicate, null).toList.asScala.toList
    statements.foreach { st =>
      Try(OffsetDateTime.parse(st.getObject.asLiteral.getLexicalForm).toInstant).foreach { instant =>
        model.remove(st)
        model.add(st.getSubject, predicate, model.createTypedLiteral(instant.toString, XSDDatatype.XSDdateTime))
      }
    }
  }

  /**
   * Given ontology metadata and ontology graphs read from the triplestore, constructs the ontology cache.
   *
   * @param allOntologyMetadata a map of ontology IRIs to ontology metadata.
   * @param ontologyGraphs      a list of ontology graphs.
   */
  private def makeOntologyCache(
    allOntologyMetadata: Map[OntologyIri, OntologyMetadata],
    ontologyGraphs: Iterable[OntologyGraph],
  ): Task[OntologyCacheData] = ZIO.attempt {
    // Get the IRIs of all the entities in each ontology.

    // A map of ontology IRIs to class IRIs in each ontology.
    val classIrisPerOntology: Map[OntologyIri, Set[ClassIri]] = OntologyHelpers.getEntityIrisFromOntologyGraphs(
      ontologyGraphs = ontologyGraphs,
      entityTypes = Set(OntologyConstants.Owl.Class),
      makeIri = ClassIri.from,
    )

    // A map of ontology IRIs to property IRIs in each ontology.
    val propertyIrisPerOntology: Map[OntologyIri, Set[PropertyIri]] = OntologyHelpers.getEntityIrisFromOntologyGraphs(
      ontologyGraphs = ontologyGraphs,
      entityTypes = Set(
        OntologyConstants.Owl.ObjectProperty,
        OntologyConstants.Owl.DatatypeProperty,
        OntologyConstants.Owl.AnnotationProperty,
        OntologyConstants.Rdf.Property,
      ),
      makeIri = PropertyIri.from,
    )

    // A map of ontology IRIs to named individual IRIs in each ontology.
    val individualIrisPerOntology: Map[OntologyIri, Set[IndividualIri]] =
      OntologyHelpers.getEntityIrisFromOntologyGraphs(
        ontologyGraphs = ontologyGraphs,
        entityTypes = Set(OntologyConstants.Owl.NamedIndividual),
        makeIri = IndividualIri.from,
      )

    // Construct entity definitions.

    // A map of class IRIs to class definitions.
    val allClassDefs: Map[ClassIri, ClassDefinition] = ontologyGraphs.flatMap { ontologyGraph =>
      OntologyHelpers.constructResponseToClassDefinitions(
        classIrisPerOntology(ontologyGraph.ontologyIri),
        ontologyGraph.constructResponse,
      )
    }.toMap

    // A map of property IRIs to property definitions.
    val allPropertyDefs: Map[PropertyIri, PropertyDefinition] = ontologyGraphs.flatMap { ontologyGraph =>
      OntologyHelpers.constructResponseToPropertyDefinitions(
        propertyIris = propertyIrisPerOntology(ontologyGraph.ontologyIri),
        constructResponse = ontologyGraph.constructResponse,
      )
    }.toMap

    // A map of OWL named individual IRIs to named individuals.
    val allIndividuals: Map[IndividualIri, IndividualDefinition] = ontologyGraphs.flatMap { ontologyGraph =>
      OntologyHelpers.constructResponseToIndividuals(
        individualIris = individualIrisPerOntology(ontologyGraph.ontologyIri),
        constructResponse = ontologyGraph.constructResponse,
      )
    }.toMap

    // Determine relations between entities.

    // A map of class IRIs to their immediate base classes.
    val directSubClassOfRelations: Map[ClassRef, Set[ClassRef]] = allClassDefs.map { case (classIri, classDef) =>
      classIri -> classDef.subClassOf
    }

    // A map of property IRIs to their immediate base properties.
    val directSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] = allPropertyDefs.map {
      case (propertyIri, propertyDef) => propertyIri -> propertyDef.subPropertyOf
    }

    val allClassIris    = allClassDefs.keySet
    val allPropertyIris = allPropertyDefs.keySet

    // A map in which each class IRI points to the full sequence of its base classes.
    val allSubClassOfRelations: Map[ClassRef, Seq[ClassRef]] = allClassIris.toSeq.map { classIri =>
      // get the hierarchically ordered base classes.
      val baseClasses: Seq[ClassRef] = OntologyUtil.getAllBaseDefs[ClassRef](classIri, directSubClassOfRelations)
      // prepend the classIri to the sequence of base classes because a class is also a subclass of itself.
      (classIri, classIri +: baseClasses)
    }.toMap

    // A map in which each class IRI points to the full set of its subclasses. A class is also
    // a subclass of itself.
    val allSuperClassOfRelations: Map[ClassRef, Set[ClassRef]] =
      OntologyHelpers.calculateSuperClassOfRelations(allSubClassOfRelations)

    // Make a map in which each property IRI points to the full set of its base properties. A property is also
    // a subproperty of itself.
    val allSubPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] = allPropertyIris.map { propertyIri =>
      (
        propertyIri,
        OntologyUtil.getAllBaseDefs[PropertyRef](propertyIri, directSubPropertyOfRelations).toSet + propertyIri,
      )
    }.toMap

    // Make a map in which each property IRI points to the full set of its subproperties. A property is also
    // a superproperty of itself.
    val allSuperPropertyOfRelations: Map[PropertyRef, Set[PropertyRef]] =
      OntologyHelpers.calculateSuperPropertiesOfRelations(allSubPropertyOfRelations)

    // A set of all subproperties of knora-base:resourceProperty.
    val allKnoraResourceProps: Set[PropertyIri] = allPropertyIris.filter { prop =>
      val allPropSubPropertyOfRelations = allSubPropertyOfRelations(prop)
      prop == KnownIris.KnoraBase.ResourceProperty ||
      allPropSubPropertyOfRelations.contains(KnownIris.KnoraBase.HasValue) ||
      allPropSubPropertyOfRelations.contains(KnownIris.KnoraBase.HasLinkTo)
    }

    // A set of all subproperties of knora-base:hasLinkTo.
    val allLinkProps: Set[PropertyIri] =
      allPropertyIris.filter(prop => allSubPropertyOfRelations(prop).contains(KnownIris.KnoraBase.HasLinkTo))

    // A set of all subproperties of knora-base:hasLinkToValue.
    val allLinkValueProps: Set[PropertyIri] =
      allPropertyIris.filter(prop => allSubPropertyOfRelations(prop).contains(KnownIris.KnoraBase.HasLinkToValue))

    // A set of all subproperties of knora-base:hasFileValue.
    val allFileValueProps: Set[PropertyIri] =
      allPropertyIris.filter(prop => allSubPropertyOfRelations(prop).contains(KnownIris.KnoraBase.HasFileValue))

    // A map of the cardinalities defined directly on each resource class. Each class IRI points to a map of
    // property IRIs to KnoraCardinalityInfo objects.
    val directClassCardinalities: Map[ClassRef, Map[PropertyRef, KnoraCardinalityInfo]] = allClassDefs.map {
      case (classIri, classDef) =>
        classIri -> classDef.directCardinalities
    }

    // Allow each class to inherit cardinalities from its base classes.
    val classCardinalitiesWithInheritance: Map[ClassRef, Map[PropertyRef, KnoraCardinalityInfo]] = allClassIris.map {
      resourceClassIri =>
        val resourceClassCardinalities: Map[PropertyRef, KnoraCardinalityInfo] =
          OntologyHelpers.inheritCardinalitiesInLoadedClass(
            classIri = resourceClassIri,
            directSubClassOfRelations = directSubClassOfRelations,
            allSubPropertyOfRelations = allSubPropertyOfRelations,
            directClassCardinalities = directClassCardinalities,
          )

        resourceClassIri -> resourceClassCardinalities
    }.toMap

    // Construct a ClassInfo for each class.
    val readClassInfos: Map[ClassIri, ClassInfo] = OntologyHelpers.makeReadClassInfos(
      classDefs = allClassDefs,
      directClassCardinalities = directClassCardinalities,
      classCardinalitiesWithInheritance = classCardinalitiesWithInheritance,
      allSubClassOfRelations = allSubClassOfRelations,
      allSubPropertyOfRelations = allSubPropertyOfRelations,
      allPropertyDefs = allPropertyDefs.toMap[PropertyRef, PropertyDefinition],
      allKnoraResourceProps = allKnoraResourceProps,
      allLinkProps = allLinkProps,
      allLinkValueProps = allLinkValueProps,
      allFileValueProps = allFileValueProps,
    )

    // Construct a PropertyInfo for each property definition.
    val readPropertyInfos: Map[PropertyIri, PropertyInfo] = OntologyHelpers.makeReadPropertyInfos(
      propertyDefs = allPropertyDefs,
      allSubPropertyOfRelations = allSubPropertyOfRelations,
      allKnoraResourceProps = allKnoraResourceProps,
      allLinkProps = allLinkProps,
      allLinkValueProps = allLinkValueProps,
      allFileValueProps = allFileValueProps,
    )

    // An Ontology for each ontology to be cached.
    val readOntologies: Map[OntologyIri, Ontology] = allOntologyMetadata.map { case (ontologyIri, ontologyMetadata) =>
      ontologyIri -> Ontology(
        metadata = ontologyMetadata,
        classes = readClassInfos.filter { case (classIri, _) =>
          classIri.ontologyIri == ontologyIri
        },
        properties = readPropertyInfos.filter { case (propertyIri, _) =>
          propertyIri.ontologyIri == ontologyIri
        },
        individuals = allIndividuals.filter { case (individualIri, _) =>
          individualIri.ontologyIri == ontologyIri
        },
      )
    }

    // A set of the IRIs of all properties used in cardinalities in standoff classes.
    val propertiesUsedInStandoffCardinalities: Set[PropertyRef] = readClassInfos.flatMap { case (_, readClassInfo) =>
      if (readClassInfo.isStandoffClass) {
        readClassInfo.allCardinalities.keySet
      } else {
        Set.empty[PropertyRef]
      }
    }.toSet

    // A set of the IRIs of all properties whose subject class constraint is a standoff class.
    val propertiesWithStandoffTagSubjects: Set[PropertyRef] = readPropertyInfos.flatMap {
      case (propertyIri, readPropertyInfo) =>
        readPropertyInfo.definition.subjectClassConstraint match {
          case Some(subjectClassConstraint: ClassIri) =>
            readClassInfos.get(subjectClassConstraint) match {
              case Some(subjectReadClassInfo: ClassInfo) =>
                if (subjectReadClassInfo.isStandoffClass) {
                  Some(propertyIri)
                } else {
                  None
                }

              case None => None
            }

          case _ => None
        }
    }.toSet

    val classDefinedInOntology = classIrisPerOntology.flatMap { case (ontoIri, classIris) =>
      classIris.map(_ -> ontoIri)
    }
    val propertyDefinedInOntology = propertyIrisPerOntology.flatMap { case (ontoIri, propertyIris) =>
      propertyIris.map(_ -> ontoIri)
    }

    // Construct the ontology cache data.
    val ontologyCacheData: OntologyCacheData = OntologyCacheData(
      ontologies = new ErrorHandlingMap[OntologyIri, Ontology](readOntologies, key => s"Ontology not found: $key"),
      classToSuperClassLookup =
        new ErrorHandlingMap[ClassRef, Seq[ClassRef]](allSubClassOfRelations, key => s"Class not found: $key"),
      classToSubclassLookup =
        new ErrorHandlingMap[ClassRef, Set[ClassRef]](allSuperClassOfRelations, key => s"Class not found: $key"),
      subPropertyOfRelations = new ErrorHandlingMap[PropertyRef, Set[PropertyRef]](
        allSubPropertyOfRelations,
        key => s"Property not found: $key",
      ),
      superPropertyOfRelations = new ErrorHandlingMap[PropertyRef, Set[PropertyRef]](
        allSuperPropertyOfRelations,
        key => s"Property not found: $key",
      ),
      classDefinedInOntology =
        new ErrorHandlingMap[ClassIri, OntologyIri](classDefinedInOntology, key => s"Class not found: $key"),
      propertyDefinedInOntology =
        new ErrorHandlingMap[PropertyIri, OntologyIri](propertyDefinedInOntology, key => s"Property not found: $key"),
      entityDefinedInOntology = new ErrorHandlingMap[EntityIri, OntologyIri](
        (propertyDefinedInOntology: Iterable[(EntityIri, OntologyIri)]).toMap ++ classDefinedInOntology,
        key => s"Property not found: $key",
      ),
      standoffProperties = propertiesUsedInStandoffCardinalities ++ propertiesWithStandoffTagSubjects,
    )

    // Check property subject and object class constraints.

    readPropertyInfos.foreach { case (propertyIri, readPropertyInfo) =>
      val allSuperPropertyIris: Set[PropertyRef] = allSubPropertyOfRelations.getOrElse(propertyIri, Set.empty)

      readPropertyInfo.definition.subjectClassConstraint match {
        case Some(subjectClassConstraint) =>
          // Each property's subject class constraint, if provided, must be a subclass of the subject class constraints of all its base properties.
          OntologyCache.checkPropertyConstraint(
            cacheData = ontologyCacheData,
            internalPropertyIri = propertyIri,
            constraintPredicateIri = KnownIris.KnoraBase.SubjectClassConstraint,
            constraintValueToBeChecked = subjectClassConstraint,
            allSuperPropertyIris = allSuperPropertyIris,
            errorFun = { (msg: String) =>
              throw InconsistentRepositoryDataException(msg)
            },
          )

          // If the property is defined in a project-specific ontology, its subject class constraint, if provided, must be a Knora resource or standoff class.
          if (!propertyIri.isBuiltIn) {
            val baseClassesOfSubjectClassConstraint = allSubClassOfRelations(subjectClassConstraint)

            if (
              !(baseClassesOfSubjectClassConstraint.exists(_ == KnownIris.KnoraBase.Resource) ||
                baseClassesOfSubjectClassConstraint.exists(_ == KnownIris.KnoraBase.StandoffTag))
            ) {
              throw InconsistentRepositoryDataException(
                s"Property $propertyIri is defined in a project-specific ontology, but its knora-base:subjectClassConstraint, $subjectClassConstraint, is not a subclass of knora-base:Resource or knora-base:StandoffTag",
              )
            }
          }

        case None => ()
      }

      readPropertyInfo.definition.objectClassConstraint match {
        case Some(objectClassConstraint) =>
          // Each property's object class constraint, if provided, must be a subclass of the object class constraints of all its base properties.
          OntologyCache.checkPropertyConstraint(
            cacheData = ontologyCacheData,
            internalPropertyIri = propertyIri,
            constraintPredicateIri = KnownIris.KnoraBase.ObjectClassConstraint,
            constraintValueToBeChecked = objectClassConstraint,
            allSuperPropertyIris = allSuperPropertyIris,
            errorFun = { (msg: String) =>
              throw InconsistentRepositoryDataException(msg)
            },
          )

        case None =>
          // A resource property must have an object class constraint, unless it's knora-base:resourceProperty.
          if (readPropertyInfo.isResourceProp && propertyIri != KnownIris.KnoraBase.ResourceProperty) {
            throw InconsistentRepositoryDataException(s"Property $propertyIri has no knora-base:objectClassConstraint")
          }
      }
    }

    // Check references between ontologies.
    OntologyCache.checkReferencesBetweenOntologies(ontologyCacheData)

    ontologyCacheData
  }

  /**
   * Gets the ontology data from the cache.
   *
   * @return an [[OntologyCacheData]]
   */
  override def getCacheData: UIO[OntologyCacheData] = cacheDataRef.get

}

object OntologyCacheLive {
  val layer = ZLayer.fromZIO(Ref.make(OntologyCacheData.Empty)) >>> ZLayer.derive[OntologyCacheLive]
}
