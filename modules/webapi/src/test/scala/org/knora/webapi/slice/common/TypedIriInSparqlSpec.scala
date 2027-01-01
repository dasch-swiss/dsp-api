/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.common

import org.junit.runner.RunWith
import zio.test.*

import scala.compiletime.testing.Error
import scala.compiletime.testing.typeCheckErrors

import org.knora.sparqlbuilder.*
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.ApiV2Complex
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.slice.admin.domain.model.GroupIri
import org.knora.webapi.slice.admin.domain.model.KnoraProject.ProjectIri
import org.knora.webapi.slice.admin.domain.model.LicenseIri
import org.knora.webapi.slice.admin.domain.model.ListProperties.ListIri
import org.knora.webapi.slice.admin.domain.model.PermissionIri
import org.knora.webapi.slice.admin.domain.model.UserIri
import org.knora.webapi.slice.common.domain.InternalIri
import org.knora.webapi.slice.common.domain.LanguageCode
import org.knora.webapi.slice.common.iri.ApiIri
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.ClassRef
import org.knora.webapi.slice.common.iri.DataIri
import org.knora.webapi.slice.common.iri.EntityName
import org.knora.webapi.slice.common.iri.ExternalIri
import org.knora.webapi.slice.common.iri.IndividualIri
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.common.iri.PropertyIri
import org.knora.webapi.slice.common.iri.PropertyRef
import org.knora.webapi.slice.ontology.domain.model.OntologyMappingExternalIri

@RunWith(classOf[DspZTestJUnitRunner])
class TypedIriInSparqlSpec extends ZIOSpecDefault {

  private val text: String               = "http://rdfh.ch/0001/a-thing"
  private val entityName: EntityName     = EntityName.unsafeFrom("Thing")
  private val languageCode: LanguageCode = LanguageCode.EN
  private val internalIri: InternalIri   = InternalIri(text)
  private val apiIri: ApiIri             = ApiIri("http://0.0.0.0:3333/ontology/0001/anything/v2#Thing", ApiV2Complex)
  private val resourceIri: ResourceIri   = ResourceIri.unsafeFrom(text)
  private val classRef: ClassRef         = ClassRef.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")

  private val mapping  = "http://rdfh.ch/projects/0001/mappings/LetterMapping"
  private val valueIri = s"$text/values/a-value"

  private val types: List[(String, WithFrom[String, ValidIri], List[String])] = List(
    ("OntologyIri", OntologyIri, List("http://www.knora.org/ontology/0001/anything")),
    ("ClassIri", ClassIri, List("http://www.knora.org/ontology/0001/anything#Thing")),
    ("PropertyIri", PropertyIri, List("http://www.knora.org/ontology/0001/anything#hasText")),
    ("IndividualIri", IndividualIri, List("http://www.knora.org/ontology/salsah-gui#SimpleText")),
    ("ExternalIri", ExternalIri, List("http://xmlns.com/foaf/0.1/Person", "http://example.org/a?b=c%20d#e")),
    ("ClassRef", ClassRef, List(classRef.value, "http://xmlns.com/foaf/0.1/Person")),
    ("PropertyRef", PropertyRef, List("http://www.knora.org/ontology/0001/anything#hasText", "http://schema.org/name")),
    ("DataIri", DataIri, List(text, "http://www.knora.org/data/0001/anything")),
    ("ResourceIri", ResourceIri, List(text)),
    ("ValueIri", ValueIri, List(valueIri)),
    ("StandoffTagIri", StandoffTagIri, List(s"$valueIri/standoff/3")),
    ("StandoffMappingIri", StandoffMappingIri, List(mapping, OntologyConstants.KnoraBase.StandardMapping)),
    ("StandoffMappingElementIri", StandoffMappingElementIri, List(s"$mapping/elements/a-b_c/d")),
    ("PlaceholderIri", PlaceholderIri, List(PlaceholderIri.instance.value)),
    ("ProjectIri", ProjectIri, List("http://rdfh.ch/projects/0001")),
    ("UserIri", UserIri, List("http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q")),
    ("GroupIri", GroupIri, List("http://rdfh.ch/groups/0001/thing-searcher")),
    ("ListIri", ListIri, List("http://rdfh.ch/lists/0001/treeList")),
    ("PermissionIri", PermissionIri, List("http://rdfh.ch/permissions/0001/a-permission")),
    ("LicenseIri", LicenseIri, List(LicenseIri.CC_BY_4_0.value, "http://rdfh.ch/licenses/i6xBpZn4RVOdOIyTezEumw")),
    ("OntologyMappingExternalIri", OntologyMappingExternalIri, List("http://example.org/a?b=c%20d#e")),
  )

  private val refusedInSparql: List[String] =
    (0 to ' '.toInt).map(_.toChar.toString).toList ++ List("<", ">", "\"", "{", "}", "|", "^", "`", "\\")

  private def withEach(inserts: List[String], sample: String): List[String] = for {
    insert <- inserts
    at     <- 0 to sample.length
  } yield sample.patch(at, insert, 0)

  private def refuses(errors: List[Error]): Boolean = errors.exists(_.message.contains("Interpolatable"))

  override def spec: Spec[Any, Any] = suite("A typed IRI in a SPARQL query")(
    test("renders like the Iri made from its value") {
      assertTrue(
        sparql"$resourceIri a $classRef .".render ==
          "<http://rdfh.ch/0001/a-thing> a <http://www.knora.org/ontology/0001/anything#Thing> .",
      )
    },
    test("compiles, unlike a text, a name, a language, and the IRI types that promise nothing to SPARQL") {
      assertTrue(
        typeCheckErrors("""sparql"$resourceIri $classRef" """).isEmpty,
        refuses(typeCheckErrors("""sparql"$text" """)),
        refuses(typeCheckErrors("""sparql"$entityName" """)),
        refuses(typeCheckErrors("""sparql"$languageCode" """)),
        refuses(typeCheckErrors("""sparql"$internalIri" """)),
        refuses(typeCheckErrors("""sparql"$apiIri" """)),
      )
    },
    suite("is never refused by the SPARQL Iri, whatever it was made from:")(
      types.map { case (name, companion, samples) =>
        test(name) {
          val accepted = samples.map(companion.from)
          val made     = ("" :: samples.flatMap(withEach(refusedInSparql, _))).flatMap(companion.from(_).toOption)
          assertTrue(
            accepted.forall(_.isRight),
            (made ++ accepted.flatMap(_.toOption)).map(_.value).filter(Iri.from(_).isLeft).isEmpty,
          )
        }
      },
    ),
  )
}
