# sparql-builder

Safe, composable SPARQL query building: whole queries as `sparql"""|..."""` interpolated
templates with typed holes, dynamic structure composed as `Fragment` values. This is the
**only** SPARQL generation style in dsp-api — see
[the decision record](../../docs/development/sparql-builder.md) for why.

## Usage

```scala
import org.knora.sparqlbuilder.*

// Typed values — all constructors validate; there is no unvalidated path.
val project           = Iri.unsafeFrom("http://rdfh.ch/projects/0001") // throws on invalid input
val iri               = Iri.from(untrustedString)                      // Either[String, Iri]
val generatedVariable = Variable(s"value$index")                       // dynamic names only
val label             = Literal.string(userInput)                      // escaped at construction
val labelDe           = Literal.langString("Haus", "de")               // lang tag validated
val guiOrder          = Literal.nonNegativeInteger(1)                  // "1"^^xsd:nonNegativeInteger
val restriction       = BlankNode(s"node$index")                       // renders as _:node1
val includeDeleted = false

// Keep static SPARQL as SPARQL. Interpolate only dynamic values and structure.
val query: String = sparql"""|SELECT ?resource
                              |WHERE {
                              |  ?resource <http://www.knora.org/ontology/knora-base#attachedToProject> $project .
                              |  ${sparql"?resource <http://www.knora.org/ontology/knora-base#isDeleted> false .".unless(includeDeleted)}
                              |}""".render
```

Multiline templates require a `|` margin on every source line. The margin makes the
rendered query independent of its Scala indentation. A `Fragment` on an otherwise empty
line inherits that line's indentation for all of its continuation lines; if the fragment
is empty, the complete line is omitted. Inline interpolation keeps its exact layout.

### IRI types of other modules

`ValidIri` is an open trait with one member, `value`. A type of another module that extends it can stand in a hole like an
`Iri`, without an import or a conversion. Extending it is a promise that the type never holds a value that `Iri.from` refuses. The
interpolator checks the value again, so a broken promise throws and is never rendered. See
[the rule for dsp-api's types](../../docs/development/sparql-queries.md#put-a-typed-iri-into-a-query-as-it-is).

### Dynamic structure

Use postfix `.when(condition)` and `.unless(condition)` for Boolean conditions, and
`Option.whenSome` when a value is needed to build the fragment. Use postfix `.joinLines`
for line-separated dynamic collections. These fragments can be built directly at their
interpolation site:

```scala
val query = sparql"""|PREFIX knora-base: <http://www.knora.org/ontology/knora-base#>
                      |
                      |INSERT {
                      |  ?resource knora-base:hasValue ?value .
                      |  ${maybeComment.whenSome(comment =>
                        sparql"?value knora-base:valueHasComment ${Literal.string(comment)} ."
                      )}
                      |  ${linkUpdates.zipWithIndex.map { case (update, index) =>
                          val linkValue = Variable(s"linkValue$index")
                          sparql"?resource ${update.propertyIri} $linkValue ."
                        }.joinLines}
                      |}"""
```

Fragments are for **dynamic structure only** — an optional block, a repeated block, or an
alternative chosen at runtime — and they are written as closures inside the template's holes,
spanning several lines when needed. Never pull static SPARQL into a local `val`/`def` or a shared
`prefixes` fragment, and write the `PREFIX` declarations literally in every template: one
whole-query template a reader can follow top to bottom beats a query assembled from named pieces
or duplicated per runtime shape. The one exception is a part that would otherwise need a
comment, such as one case of a large type dispatch: it gets a named function. See
[the convention](../../docs/development/sparql-queries.md#keep-the-query-readable-one-explicit-template-per-query).

`Fragments` also provides `optional`, `union`, `graph`, `filter`, `filterNotExists`,
`minus`, `bind`, `values`, and `subquery` for constructs that are themselves dynamic.
When a construct is fixed, write it directly in the query. The raw monoid (`++`,
`combineAll`) concatenates with **no** separator; `.joinLines` inserts one newline
between each fragment. Use `Fragment.join` for other separators.

### Safety model

- **Compile time:** the interpolator accepts only `SparqlValue | ValidIri | Fragment`.
- **Construction time:** `Iri` rejects every character that could terminate the `<...>`
  wrapper (SPARQL `IRIREF`), `Variable` names are `VARNAME`-restricted, `BlankNode` labels are
  restricted to an ASCII-safe `BLANK_NODE_LABEL` subset, language tags must match `LANGTAG`, and
  `Literal` holds only its final escaped rendering.
- **Escaping:** byte-for-byte identical to RDF4J's, covering the full `ECHAR` set
  (`\ " ' \t \b \n \r \f`) — pinned by `Rdf4jEscapingSpec` (RDF4J is a test-only
  dependency).
- **Escape hatch:** `Fragment.raw(...)` is the single way to inject raw text, and it is
  auditable: `grep -rn "Fragment.raw" modules/`.

### Notes

- Property paths: keep a fixed path directly in the template. If the predicate is dynamic,
  the operator still sits *outside* its hole — `sparql"?cls $predicate* ?target"`. Never
  bake `*`/`+` into an IRI string.
- Non-finite doubles render as `"NaN"^^xsd:double` / `"INF"` / `"-INF"` typed literals
  (bare tokens would be invalid SPARQL).
- The library renders strings; it deliberately does not model whole-query structure.
