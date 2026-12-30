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
import org.knora.webapi.messages.util.search.*
import org.knora.webapi.slice.common.iri.ClassIri
import org.knora.webapi.slice.common.iri.KnownIris
import org.knora.webapi.slice.common.iri.OntologyIri
import org.knora.webapi.slice.ontology.repo.model.OntologyCacheData
import org.knora.webapi.slice.ontology.repo.service.OntologyCacheFake
import org.knora.webapi.slice.search.SparqlIri
import org.knora.webapi.slice.search.TestQueryIris.toClassRef
import org.knora.webapi.slice.search.TestQueryIris.toPropertyRef
@RunWith(classOf[DspZTestJUnitRunner])
class ConstructTransformerSpec extends ZIOSpecDefault {

  private def constructTransformerTransform(q: ConstructQuery[SparqlIri], limit: Option[Set[OntologyIri]] = None) =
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
              pred = IriRef(KnownIris.KnoraBase.IsMainResource),
              obj = XsdLiteral("true", "http://www.w3.org/2001/XMLSchema#boolean".toClassRef),
            ),
          ),
        ),
        whereClause = WhereClause(
          patterns = Vector(
            OptionalPattern(
              patterns = Vector(
                StatementPattern(
                  subj = QueryVariable("person1"),
                  pred = IriRef("http://www.knora.org/ontology/0801/beol#hasFamilyName".toPropertyRef),
                  obj = QueryVariable("name"),
                ),
                StatementPattern(
                  subj = IriRef("http://www.knora.org/ontology/0801/beol#hasFamilyName".toPropertyRef),
                  pred = IriRef(KnownIris.KnoraBase.ObjectClassConstraint),
                  obj = IriRef("http://www.w3.org/2001/XMLSchema#string".toClassRef),
                ),
              ),
            ),
          ),
        ),
      )
      for {
        transformed <- constructTransformerTransform(query)
      } yield assertTrue(transformed.whereClause.patterns.count(_.isInstanceOf[OptionalPattern[SparqlIri]]) == 1)
    },
  ).provide(
    ConstructTransformer.layer,
    OntologyInferencer.layer,
    OntologyCacheFake.emptyCache,
  )

  private val thingClass           = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#Thing")
  private val blueThingClass       = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#BlueThing")
  private val thingWithSeqnumClass = ClassIri.unsafeFrom("http://www.knora.org/ontology/0001/anything#ThingWithSeqnum")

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
                pred = IriRef(KnownIris.KnoraBase.IsMainResource),
                obj = XsdLiteral("true", "http://www.w3.org/2001/XMLSchema#boolean".toClassRef),
              ),
            ),
          ),
          whereClause = WhereClause(
            patterns = Vector(
              StatementPattern(
                subj = QueryVariable("thing"),
                pred = IriRef("http://www.w3.org/1999/02/22-rdf-syntax-ns#type".toClassRef),
                obj = IriRef(thingClass),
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
      OntologyInferencer.layer,
      OntologyCacheFake.withCache(cacheDataWithSubclasses),
    )

  val spec: Spec[Any, Any] = basicSpec + specWithSubclasses
}
