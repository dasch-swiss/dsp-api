# V3 API - IRI Handling

How IRI parameters are represented, validated, and passed in v3 endpoints.

## Two Categories of IRIs

The codebase has two fundamentally different kinds of IRI:

### 1. Simple IRIs - same internal and external representation

These are IRIs whose string form never changes between API schemas and internal storage.
Typed value objects already exist for most of them:

- `ProjectIri` (`http://rdfh.ch/projects/0001`)
- `UserIri` (`http://rdfh.ch/users/...`)
- `GroupIri` (`http://rdfh.ch/groups/...`)
- `PermissionIri` (`http://rdfh.ch/permissions/...`)
- `ResourceIri` (`http://rdfh.ch/0001/...`) and `ValueIri`, standalone types in `slice/common/Iris.scala`
- `ListIri`, `ListNodeIri`, etc.

**In endpoint definitions** use the typed value object directly - Tapir picks up the codec
from the companion's `given Codec[String, T, TextPlain]`:

```scala
val getProject = base
  .secured(...)
  .get
  .in("v3" / "projects" / path[ProjectIri].name("projectIri"))
  .out(jsonBody[ProjectResponse])
```

No conversion is needed in the RestService - the value object is used as-is.

### 2. Definition IRIs - different internal and external representation

Ontology, class and property IRIs have another string in the API than in the triplestore, and the API form depends on the
server configuration. Inside dsp-api they are typed and have no schema: `OntologyIri`, `ClassIri` and `PropertyIri` in
`slice/common/iri/DefinitionIris.scala` (see [ADR-0018](../adr/0018-definition-iris.md)).

**In v3 endpoints** these IRIs are accepted as `IriDto` (a simple validated-IRI string wrapper).
The conversion from `IriDto` to the domain type happens in the **RestService** layer using `RequestIris`.

#### Endpoint definition - accept as `IriDto`

```scala
private val ontologyIriPath      = path[IriDto].name("ontologyIri")
private val resourceClassIriPath = path[IriDto].name("resourceClassIri")

val getClass = base
  .secured(...)
  .get
  .in(ontologiesBase / ontologyIriPath / "classes" / resourceClassIriPath)
  .out(jsonBody[ClassResponse])
```

`IriDto` validates that the string is a syntactically valid IRI (`Iri.isIri`), but does not resolve schema differences - that is the RestService's job.

#### RestService - read with `RequestIris`

The v3 API only accepts the **complex** (external) representation of definition IRIs (`ApiV2Complex`).
Use the `complex*` methods of `RequestIris`: they refuse an IRI in another schema, of the wrong kind or of another
vocabulary. They return `Either[String, T]`; map the error to `BadRequest` of the v3 error model
(`org.knora.webapi.slice.api.v3.V3ErrorInfo`).

```scala
final class OntologyMappingRestService(iris: RequestIris, ...) {
  def getClass(user: User)(ontologyIriDto: IriDto, classIriDto: IriDto): IO[V3ErrorInfo, ClassResponse] =
    for {
      ontologyIri <- ZIO.fromEither(iris.complexOntology(ontologyIriDto.value)).mapError(BadRequest(_))
      classIri    <- ZIO.fromEither(iris.complexClass(classIriDto.value)).mapError(BadRequest(_))
      ...
    } yield response
}
```

| Method | Returns | Use for |
| ------ | ------- | ------- |
| `complexOntology(iri)` | `Either[String, OntologyIri]` | Ontology IRIs (v3) |
| `complexClass(iri)` | `Either[String, ClassIri]` | Class IRIs (v3) |
| `complexProperty(iri)` | `Either[String, PropertyIri]` | Property IRIs (v3) |

If a client sends an internal IRI (e.g. `http://www.knora.org/ontology/0001/anything`) instead of the complex form
(e.g. `http://0.0.0.0:3333/ontology/0001/anything/v2`), the answer is a 400.

The CSV export (`POST /v3/export/resources`) is the exception: `resourceClass` and `selectedProperties` may be in any
schema, so `ExportRestService` reads them with `classRef` and `propertyWithSchema`.

The string says that an IRI names an entity, not whether that entity is a class or a property, nor that it exists. The
RestService finds that out in the ontology cache.

#### Response - write with `DefinitionIriConverter`

`DefinitionIriConverter.write(iri, ApiV2Complex)` makes the external form for a response field. The text of an error
message for people uses `iri.shortName` instead, which needs no converter.

#### Services that still work with `SmartIri`

Resources, values and standoff have not been migrated. Their services take the `SmartIri`-backed types of `KnoraIris`,
which `IriConverter` reads (`asResourceClassIri`, `asPropertyIriApiV2Complex`). A RestService that already has a typed
IRI and calls one of them converts it with `SmartIriBridge`. Do not use these in new code outside these areas.

## URL Encoding

As stated in ADR-0010, we use existing IRIs as entity identifiers. 
Since IRIs contain characters that are not valid in URL path segments (`:`, `/`), clients MUST URL-encode IRI values when passing them as path or query parameters. 
Tapir handles decoding automatically.

Document this in the `.description(...)` of every IRI path/query parameter: `"Must be URL-encoded."`

## Anti-patterns

```scala
// BAD: raw String - no validation, no type safety
.in(ontologiesBase / path[String]("ontologyIri"))

// BAD: using a definition IRI type directly in endpoint definition
// (the representation depends on server config - use IriDto instead)
.in(ontologiesBase / path[OntologyIri].name("ontologyIri"))

// BAD: converting IriDto in the endpoint definition layer
// (conversion belongs in the RestService)
```

## Summary

| IRI category | Endpoint type | RestService conversion |
| --- | --- | --- |
| Simple (same internal/external) | Typed value object (`ProjectIri`, `UserIri`, ...) | None needed |
| Definition IRI (different internal/external) | `IriDto` | `RequestIris.complex*` methods |

## Reference

- [ADR-0009: API v3](../adr/0009-api-v3.md) - v3 API overview
- [ADR-0010: API v3 basics](../adr/0010-api-v3-basics.md) - naming, pagination, errors
- [dsp-api code conventions](code-conventions.md) - `StringValue` pattern, Tapir codecs
- `AdminPathVariables.scala` - reusable path variable definitions for simple IRIs
- `IriDto` - defined in `slice/api/v2/Models.scala`
- [ADR-0018: Definition IRIs](../adr/0018-definition-iris.md) - the typed IRIs and why they have no schema
- `RequestIris` - defined in `slice/ontology/api/RequestIris.scala`
- `DefinitionIriConverter` - defined in `slice/ontology/domain/service/DefinitionIriConverter.scala`
- `IriConverter`, `KnoraIris` - the `SmartIri`-backed predecessors, in `slice/common`
