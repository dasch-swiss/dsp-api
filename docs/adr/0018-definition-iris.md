# ADR-0018: Definition IRIs are typed, internal, and translated at the API boundary

Date: 2026-12-25

Relates to: DEV-8765, DEV-8766, the identifier families in `CONTEXT.md`, phase 1 of
`MODULARIZATION-PLAN.md`, [IRI handling](../development/iri-handling.md)

## Status

Accepted

## Context

Until this decision, `SmartIri` stood for every kind of IRI: resources and values, ontologies, classes and properties in three schemas
(internal, simple, complex), and IRIs of other vocabularies such as `rdfs:label`. Its type said nothing about which one it
held, so code asked at runtime (`isKnoraEntityIri`, `getOntologySchema`) or forgot to. Making one took a `StringFormatter`,
because the hostname of the server is part of the external IRIs of project ontologies.

`OntologyIri`, `ResourceClassIri` and `PropertyIri` wrapped a `SmartIri`. The latter two accepted any IRI, `rdfs:label` included.
All three compared without regard to the schema, while `SmartIri` compared strings.

`CONTEXT.md` divides identifiers into data IRIs, which are the same in every schema, and definition IRIs, which are not,
and gives the conversion of the latter to Data Model. This ADR keeps that division and says what a definition IRI is.

Three facts limit the design:

- **Conversion is not reversible.** In the simple schema, `knora-base:TextValue` becomes `xsd:string` and all file value
  classes become `knora-api:File`. In the complex schema, `knora-admin:User` becomes `xsd:anyURI`, and both object constraints
  become `objectType`. More than a dozen properties have another name there. `rdfs:label` is a property of the API ontologies
  without being one of ours.
- **The schema is information.** Several endpoints answer in the schema of the IRI in the request. A Gravsearch query is
  written in one schema, and its type inspection works in that schema until late.
- **Ontology definitions mix vocabularies.** The predicates, base classes, base properties and objects of a definition are
  partly ours and partly from `rdfs`, `owl`, `xsd` or mapped ontologies.

## Decision

1. **A definition IRI holds its parts and has no schema.** An `OntologyIri` is an owner (built-in or a project) and a
   name. A `ClassIri`, `PropertyIri` or `IndividualIri` is an `OntologyIri` and an entity name. `ClassIri` covers resource,
   value and standoff classes; individuals are the GUI elements, such as `salsah-gui:SimpleText`. These types exist only for
   our own ontologies, and their string is the internal one, as it is in the triplestore. Nobody needs a hostname to make one
   or to read one from the triplestore.

   The built-in groups, users and the system project, such as `knora-admin:KnownUser`, look like individuals but stay data
   IRIs (`GroupIri`, `UserIri`, `ProjectIri`): they are used in place of a group, user or project, and are not converted.
   One place keeps doing it, so that its answers stay the same: the metadata of a project's resources names a built-in user in the
   complex schema.

2. **An IRI of another vocabulary is an `ExternalIri`.** It is a validated string and never converted. Where both can occur,
   the type says so: `DefinitionRef`, a sealed trait over both. `ExternalIri` itself does not know the hostname of the server, so
   strings from a request are read with the converter of point 3 and not with `ExternalIri.from`. That includes IRIs that are only
   stored, such as the mappings of a class: `ExternalIri.from` takes a class IRI of this server for one of another vocabulary.

   A data IRI whose kind is not known is a `DataIri`. Only Gravsearch needs it: a query can name a resource, a value, a list node
   or a project in the same place. Code that knows the kind uses the type for it, such as `ResourceIri`.

   Below it, `ClassRef` is a `ClassIri` or an `ExternalIri`, and `PropertyRef` a `PropertyIri` or an `ExternalIri`. Both can
   be read from an internal string. They are sealed traits and not union types, because the compiler does not infer a union:
   `Seq(classIri, externalIri)` is a `Seq[ClassRef]` only with the trait.

3. **One converter knows the hostname**, the renamed entities and the version segments. It belongs to Data Model.
   - Reading: from a string to an ontology or an entity together with the schema it was written in, or to an external IRI, or
     to an error. The caller keeps the schema if it needs one. The string does not say whether an entity is a class, a property
     or an individual; the caller knows from the place where the IRI stood. The one place that does not tell is the object of a
     predicate in a definition: there the predicate decides (`rdf:type` and the class constraints have a class, all others an
     individual). Reading does not keep the string that was sent; a caller that needs it keeps it (point 7; for messages, see
     point 8). A data IRI is an error, except for the built-in groups, users and the system project: their form is that of an
     entity, so where one of them can stand, the caller reads it as a `GroupIri`, `UserIri` or `ProjectIri`.
   - Reading checks the form, not whether the entity exists. `knora-api/v2#arkUrl` is read as a property that the ontology cache
     does not have.
   - Writing: from a definition IRI and an API schema to an `ApiIri` or an `ExternalIri` (point 4). Neither goes back into a
     definition IRI.

4. **A name in one of our API ontologies is an `ApiIri`:** a string and its schema. The converter makes it from a definition IRI,
   and Gravsearch from the IRI that was sent (point 7); the entities that exist only in the API ontologies, such as `arkUrl`,
   become constants. It never goes into the ontology cache.
   What belongs to another vocabulary stays an `ExternalIri` in every schema: `xsd:string` as the written form of
   `knora-base:TextValue`, or `rdfs:label` as a property of the API ontologies. So a string has the same type wherever it comes
   from.

   A definition in an API schema is therefore a different message from the internal definition, and its IRIs are of type
   `ApiRef`, a sealed trait over `ApiIri` and `ExternalIri`. The responses are made from it, and Gravsearch looks up types in
   it: a query in the simple schema is checked against `xsd:string`, not `knora-base:TextValue`, and may use `arkUrl`. Before,
   both forms shared the same maps (`ReadOntologyV2.toOntologySchema`, `ReadClassInfoV2`, `ReadResourceV2`, the graph
   messages). The prefixes of a response were derived from the written IRIs. An `ApiIri` has no ontology, so the
   ontologies are now collected while writing, and only for the IRIs that are written as an `ApiIri`.

5. **Two definition IRIs are equal if their kind and parts are.** A class IRI is never equal to a property IRI, nor to an
   IRI of another type. Hash code and order, also of an `ExternalIri`, are those of the string. Larger sets of `SmartIri` were
   iterated in the order of their hashes, and the choice among several base classes depends on it; the same hash
   kept results the same. Output that is sorted by IRI is sorted by the written string, as before, whatever the type.

6. **An IRI is checked once, when it is made from a string.** For a definition IRI that means its parts: shortcode, ontology
   name and entity name. An external IRI must be a valid URL, must not be a data IRI or be on one of the two reserved hosts,
   and its fragment, if it has one, must be a valid entity name; `SmartIri` had the same rule for fragments. Converting between
   schemas and combining parts checks nothing again. How data IRIs are checked does not change.

7. **A Gravsearch query keeps its IRIs as they were sent**, and only its translation can become SPARQL.
   - Every IRI in a query is a `DataIri`, an `ExternalIri` or a `QueriedEntity`: the `ApiIri` that was sent, with the ontology and
     the entity name that the converter read from it. The parser refuses ontology IRIs.
   - The type inspection looks up API definitions (point 4) with the `ApiIri` that was sent. It must not write the IRI again from
     its parts, because that is not always the same IRI: `knora-api:TextValue` does not exist in the simple schema, but would be
     written as `xsd:string` there, and an invalid query would be accepted.
   - The syntax tree has the kind of its IRIs as a type parameter: `ConstructQuery[QueryIri]` is what the user wrote, and
     `ConstructQuery[SparqlIri]` contains only data IRIs, internal definition IRIs and external IRIs. Only the latter has the method
     `toSparql`, so writing an API IRI into the generated SPARQL does not compile. The guarantee ends there, because the
     triplestore service takes a string.
   - What kind an entity is follows from its place in the query and from the type inspection.

8. **A message for people names an IRI by its short name**, such as `0803/incunabula:book` or `knora-api:hasValue`; an external
   IRI is written in full. The IRI makes its short name itself, so code that only reports an error needs no converter. Fields
   that clients evaluate, such as the details of a v3 error, contain the full IRI and are written at the API boundary.

## Consequences

- The compiler rejects a property where a class is expected, and an external IRI where one of ours is expected. The runtime
  checks for the latter go away. Whether an IRI from a request names a class or a property, and which kind of class, still
  takes a look into the ontology cache.
- Neither the types nor the converter need a `StringFormatter`. It disappeared with `SmartIri`; its two tests for the URL path of
  an ontology, used by the ontology endpoints, are one method of the converter now.
- Requests with an IRI of the wrong kind get another answer. An ontology, an instance or `rdfs:label` in the place of a class was
  accepted until something else failed, often with status 500; now it is a 400 that names the IRI.
- The compiler finds a lookup with the wrong type in a `Map` or `Set`, whose keys are invariant. It finds a wrong `==`, also
  inside an `Option` or a collection, in files that import `scala.language.strictEquality`; files that use these types do.
  It does not find one in `Seq.contains` or `Option.contains`: use a `Set`, or `exists(_ == iri)`.
- The texts of error messages change where they contained a full IRI.
- `getOntologyFromEntity` worked on any IRI, and callers filtered the result. With typed IRIs, an external IRI has no
  ontology, and most of these filters go away. `GravsearchQueryChecker` needs the namespace of external IRIs, to refuse `rdf`,
  `rdfs` and `owl` in a CONSTRUCT clause.
- A definition IRI, an external IRI and a data IRI can stand in a `sparql"..."` query as they are, because their validation refuses
  what would end an IRI in SPARQL. An `ApiIri` cannot, so putting one into a query by mistake does not compile (point 7).
- Callers that take the schema from an IRI must pass it separately.
- Migrating the ontology code, and the resource and graph messages, is a restructuring (point 4), not an exchange of types.
- `CONTEXT.md` says that the written form of a definition IRI varies, not the IRI itself, and lists individuals. The phases in
  `MODULARIZATION-PLAN.md` stay as they are.
- What `SmartIri` offered for data IRIs (project code, resource ID, standoff index) moved to `ResourceIri`, `ValueIri` and a type
  for standoff IRIs.
- Some malformed or unusual IRIs that `SmartIri` accepted are errors, for example an internal one without a project
  (`http://www.knora.org/ontology/images`). Others get one form: the shortcode is written in upper case.
  `DefinitionIriConverterSpec` lists both.
  On the stage server, no ontology and no definition uses such an IRI (checked on 2026-12-25, 80 ontologies; the data graphs
  were not checked).
- `OntologyName` and `Shortcode` are parts of the new types, so they belong in the shared kernel with them.
- An IRI of a project ontology on another host is an external IRI. `SmartIri` treated it so already, but without saying it.
- The type parameter of the query (point 7) appears in most signatures of the Gravsearch code. That is the price for finding an
  untranslated IRI at compile time.

## Alternatives

- **The schema as a part of the IRI.** Closest to `SmartIri`, and enough for Gravsearch. Rejected: the same class would have
  three unequal IRIs again, and every lookup depends on having converted first.
- **The schema as a type parameter** (`ClassIri[Internal]`). Rejected: most code would name a schema that is always the same, and
  `xsd:string` as the simple form of a class still would not fit.
- **Typed wrappers around `SmartIri`**, as before. Rejected: parsing, hostname and runtime checks stay.
