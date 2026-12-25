/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.search.gravsearch.transformers

import org.junit.runner.RunWith
import zio.ZIO
import zio.test.Spec
import zio.test.ZIOSpecDefault
import zio.test.assertTrue

import org.knora.testrunner.DspZTestJUnitRunner
import org.knora.webapi.messages.IriConversions.*
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.StringFormatter
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.service.IriConverter
import org.knora.webapi.slice.ontology.domain.TestDefinitionIris
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
@RunWith(classOf[DspZTestJUnitRunner])
class ConstructTransformerSpec extends ZIOSpecDefault {

  private implicit val sf: StringFormatter = TestStringFormatter.instance

  private def constructTransformerTransform(q: ConstructQuery, limit: Option[Set[SmartIri]] = None) =
    ZIO.serviceWithZIO[ConstructTransformer](_.transform(q, limit))

  private val basicSpec: Spec[Any, Any] = suite("ConstructTransformerLive")(
    test(
      "Given an optional pattern in the Where clause it should transform the inner but not split the pattern",
    ) {
      val query = ConstructQuery(
        constructClause = ConstructClause(
          statements = Vector(
            StatementPattern(
              subj = QueryVariable("letter"),
              pred = IriRef("http://api.knora.org/ontology/knora-api/simple/v2#isMainResource".toSmartIri),
              obj = XsdLiteral("true", "http://www.w3.org/2001/XMLSchema#boolean".toSmartIri),
            ),
          ),
        ),
        whereClause = WhereClause(
          patterns = Vector(
            OptionalPattern(
              patterns = Vector(
                StatementPattern(
                  subj = QueryVariable("person1"),
                  pred = IriRef("http://0.0.0.0:3333/ontology/0801/beol/simple/v2#hasFamilyName".toSmartIri),
                  obj = QueryVariable("name"),
                ),
                StatementPattern(
                  subj = IriRef("http://0.0.0.0:3333/ontology/0801/beol/simple/v2#hasFamilyName".toSmartIri),
                  pred = IriRef("http://api.knora.org/ontology/knora-api/simple/v2#objectType".toSmartIri),
                  obj = IriRef("http://www.w3.org/2001/XMLSchema#string".toSmartIri),
                ),
              ),
            ),
          ),
        ),
      )
      for {
        transformed <- constructTransformerTransform(query)
      } yield assertTrue(transformed.whereClause.patterns.count(_.isInstanceOf[OptionalPattern]) == 1)
    },
  ).provide(
    ConstructTransformer.layer,
    IriConverter.layer,
    TestStringFormatter.layer,
    OntologyInferencer.layer,
    TestDefinitionIris.smartIriViewLayer,
    OntologyCacheFake.emptyCache,
  )

  private val thingClass           = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val blueThingClass       = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#BlueThing")
  private val thingWithSeqnumClass = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#ThingWithSeqnum")
  private val thingIri             = thingClass.value.toSmartIri

  private val cacheDataWithSubclasses: OntologyCacheData =
    OntologyCacheFake.emptyData.copy(
      classToSubclassLookup = Map(thingClass -> Set(thingClass, blueThingClass, thingWithSeqnumClass)),
    )

  private val specWithSubclasses: Spec[Any, Any] =
    suite("ConstructTransformerLive with subclasses in the ontology cache")(
      test(
        "it should render the inferred VALUES clause deterministically across repeated transformations of the same query",
      ) {
        val query = ConstructQuery(
          constructClause = ConstructClause(
            statements = Vector(
              StatementPattern(
                subj = QueryVariable("thing"),
                pred = IriRef("http://api.knora.org/ontology/knora-api/simple/v2#isMainResource".toSmartIri),
                obj = XsdLiteral("true", "http://www.w3.org/2001/XMLSchema#boolean".toSmartIri),
              ),
            ),
          ),
          whereClause = WhereClause(
            patterns = Vector(
              StatementPattern(
                subj = QueryVariable("thing"),
                pred = IriRef("http://www.w3.org/1999/02/22-rdf-syntax-ns#type".toSmartIri),
                obj = IriRef(thingIri),
              ),
            ),
          ),
        )
        for {
          firstTransformation  <- constructTransformerTransform(query)
          secondTransformation <- constructTransformerTransform(query)
          firstSparql           = firstTransformation.whereClause.toSparql
          secondSparql          = secondTransformation.whereClause.toSparql
        } yield assertTrue(firstSparql == secondSparql, firstSparql.contains("VALUES"))
      },
    ).provide(
      ConstructTransformer.layer,
      IriConverter.layer,
      TestStringFormatter.layer,
      OntologyInferencer.layer,
      TestDefinitionIris.smartIriViewLayer,
      OntologyCacheFake.withCache(cacheDataWithSubclasses),
    )

  val spec: Spec[Any, Any] = basicSpec + specWithSubclasses
}
