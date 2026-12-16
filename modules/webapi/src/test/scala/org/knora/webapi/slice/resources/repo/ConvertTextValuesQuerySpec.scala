/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.slice.resources.repo

import org.apache.jena.query.DatasetFactory
import org.apache.jena.rdf.model.Model
import org.apache.jena.rdf.model.ModelFactory
import org.apache.jena.update.UpdateAction
import org.apache.jena.update.UpdateFactory
import org.eclipse.rdf4j.sparqlbuilder.rdf.Rdf
import org.junit.runner.RunWith
import zio.test.*

import org.knora.sparqlbuilder.Iri
import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.InternalSchema
import org.knora.webapi.messages.OntologyConstants
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.v2.responder.ontologymessages.ClassInfoContentV2
import org.knora.webapi.messages.v2.responder.ontologymessages.ReadClassInfoV2
import org.knora.webapi.messages.v2.responder.ontologymessages.StandoffEntityInfoGetResponseV2
import org.knora.webapi.messages.v2.responder.standoffmessages.*
import org.knora.webapi.messages.v2.responder.valuemessages.TextValueContentV2
import org.knora.webapi.slice.common.StandoffMappingIri
import org.knora.webapi.slice.resources.domain.PlainTextToRichtext
import org.knora.webapi.slice.resources.repo.service.value.queries.InsertValueQueryBuilder

@RunWith(classOf[DspZTestJUnitRunner])
class ConvertTextValuesQuerySpec extends ZIOSpecDefault {

  private val sf: StringFormatter = StringFormatter.getInitializedTestInstance

  private val rootIri = OntologyConstants.Standoff.StandoffRootTag
  private val brIri   = OntologyConstants.Standoff.StandoffPrefixExpansion + "StandoffBrTag"

  // A hermetic stand-in for the standard mapping, covering the root and br elements.
  private val mapping: GetMappingResponseV2 = {
    def element(name: String, classIri: String, separatorRequired: Boolean) =
      name -> Map(
        "noClass" -> XMLTag(name, XMLTagToStandoffClass(classIri, Map.empty, dataType = None), separatorRequired),
      )
    def classInfo(iri: String) = {
      val smart = sf.toSmartIri(iri)
      smart -> ReadClassInfoV2(
        entityInfoContent = ClassInfoContentV2(classIri = smart, ontologySchema = InternalSchema),
        allBaseClasses = Seq.empty,
        isStandoffClass = true,
      )
    }
    GetMappingResponseV2(
      StandoffMappingIri.StandardMapping,
      MappingXMLtoStandoff(
        namespace = Map(
          "noNamespace" -> Map(element("text", rootIri, false), element("br", brIri, true)),
        ),
        defaultXSLTransformation = None,
      ),
      StandoffEntityInfoGetResponseV2(
        standoffClassInfoMap = Map(classInfo(rootIri), classInfo(brIri)),
        standoffPropertyInfoMap = Map.empty,
      ),
    )
  }

  private val graphIri = "http://www.knora.org/data/0001/anything"
  private val graph    = Iri.unsafeFrom(graphIri)
  private val valueIri = "http://rdfh.ch/0001/res1/values/v1"
  private val value    = Iri.unsafeFrom(valueIri)
  private val kb       = "http://www.knora.org/ontology/knora-base#"

  private val text = "a & <b>\nc \"q\"\nd 'x' \\"

  private def converted(plain: String): TextValueContentV2 =
    PlainTextToRichtext.toFormattedTextValue(plain, None, None, mapping).toOption.get

  private def plainValueModel: org.apache.jena.query.Dataset = {
    val ds = DatasetFactory.create()
    UpdateAction.parseExecute(
      s"""INSERT DATA { GRAPH <$graphIri> {
         |  <$valueIri> <${kb}valueHasString> "old" ;
         |    <${kb}hasTextValueType> <${kb}UnformattedText> .
         |} }""".stripMargin,
      ds,
    )
    ds
  }

  /** What value creation writes for the content, plus the new `valueHasString`. */
  private def creationModel(content: TextValueContentV2): Model = {
    val patterns =
      InsertValueQueryBuilder.buildTextValuePatterns(Rdf.iri(valueIri), content) :::
        InsertValueQueryBuilder.buildStandoffPatterns(Rdf.iri(valueIri), content)
    val model = ModelFactory.createDefaultModel()
    UpdateAction.parseExecute(patterns.map(_.getQueryString).mkString("INSERT DATA {\n", "\n", "\n}"), model)
    model.add(
      model.createResource(valueIri),
      model.createProperty(s"${kb}valueHasString"),
      content.valueHasString,
    )
    model
  }

  private def sparqlOf(values: Seq[(Iri, TextValueContentV2)]): String =
    ConvertTextValuesQuery.build(graph, values).fold(e => throw new AssertionError(e), _.sparql)

  override def spec: Spec[TestEnvironment, Any] = suite("ConvertTextValuesQuerySpec")(
    test("renders one DELETE/INSERT/WHERE operation per value, joined by ;") {
      val content = converted("a\nb")
      val other   = Iri.unsafeFrom("http://rdfh.ch/0001/res1/values/v2")
      val sparql  = sparqlOf(Seq(value -> content, other -> content))
      val request = UpdateFactory.create(sparql)
      assertTrue(
        request.getOperations.size == 2,
        sparql.contains(s"<$valueIri> knora-base:valueHasString ?oldString ."),
        sparql.contains(s"<$valueIri> knora-base:hasTextValueType <${kb}FormattedText> ."),
        sparql.contains(s"<$valueIri> knora-base:valueHasMapping <${StandoffMappingIri.StandardMapping}> ."),
        sparql.contains("FILTER NOT EXISTS { <" + valueIri + "> knora-base:valueHasMapping ?existingMapping }"),
      )
    },
    test("inserts exactly the triples value creation writes") {
      val content = converted(text)
      val ds      = plainValueModel
      UpdateAction.parseExecute(sparqlOf(Seq(value -> content)), ds)
      val actual = ds.getNamedModel(graphIri)
      val brTags = content.standoff.count(_.standoffTagClassIri.toString == brIri)
      assertTrue(brTags == 2, actual.isIsomorphicWith(creationModel(content)))
    },
    test("leaves a value that already has a mapping untouched") {
      val ds = plainValueModel
      UpdateAction.parseExecute(
        s"""INSERT DATA { GRAPH <$graphIri> { <$valueIri> <${kb}valueHasMapping> <http://rdfh.ch/standoff/mappings/Custom> } }""",
        ds,
      )
      val before = ModelFactory.createDefaultModel().add(ds.getNamedModel(graphIri))
      UpdateAction.parseExecute(sparqlOf(Seq(value -> converted(text))), ds)
      assertTrue(ds.getNamedModel(graphIri).isIsomorphicWith(before))
    },
    test("a re-run changes nothing") {
      val content = converted(text)
      val ds      = plainValueModel
      val sparql  = sparqlOf(Seq(value -> content))
      UpdateAction.parseExecute(sparql, ds)
      val afterFirst = ModelFactory.createDefaultModel().add(ds.getNamedModel(graphIri))
      UpdateAction.parseExecute(sparql, ds)
      assertTrue(ds.getNamedModel(graphIri).isIsomorphicWith(afterFirst))
    },
  )
}
