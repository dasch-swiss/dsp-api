# JSON-LD 

## Returning a JSON-LD Response

Each API response is represented by a message class that extends
`KnoraJsonLDResponseV2`, which has a method `toJsonLDDocument` that specifies
the target ontology schema. The implementation of this method constructs a `JsonLDDocument`,
in which all object keys are full IRIs (no prefixes are used), but in which
the JSON-LD context also specifies the prefixes that will be used when the
document is returned to the client. The function `JsonLDUtil.makeContext`
is a convenient way to construct the JSON-LD context.

The message holds definition IRIs as typed IRIs without a schema (`ClassIri`, `PropertyIri`). `toJsonLDDocument` writes
each of them for the target schema with a `DefinitionIriConverter`, which knows the hostname of the server. The document is
the only copy in that schema; there is no converted copy of the message. The events of a resource's history are the exception:
their class and property IRIs are written in the internal form.

```scala
override def toJsonLDDocument(
  targetSchema: ApiV2Schema,
  appConfig: AppConfig,
  schemaOptions: Set[Rendering],
): JsonLDDocument = {
  val converter = DefinitionIriConverter.of(appConfig)
  val body      = JsonLDObject(
    Map(JsonLDKeywords.TYPE -> JsonLDString(converter.write(resourceClassIri, targetSchema).value)),
  )
  val context = JsonLDUtil.makeContext(
    fixedPrefixes = Map("rdfs" -> Rdfs.RdfsPrefixExpansion),
    ontologyPrefixes = OntologyPrefixes.ofProjectOntologies(Set(resourceClassIri.ontologyIri), targetSchema, converter),
  )
  JsonLDDocument(body = body, context = context)
}
```

## Selecting the Response Schema

Most routes complete by calling `RouteUtilV2.runRdfRouteWithFuture`, which calls
the response message's `toJsonLDDocument` method. The `runRdfRouteWithFuture` function
has a parameter that enables the route to select the schema that should be used in
the response. It is up to each route to determine what the appropriate response schema
should be. Some routes support only one response schema. Others allow the client
to choose. To use the schema requested by the client, the route can call
`RouteUtilV2.getOntologySchema`:

```scala
RouteUtilV2.runRdfRouteWithFuture(
    requestMessageF = requestMessageFuture,
    requestContext = requestContext,
    settings = settings,
    responderManager = responderManager,
    log = log,
    targetSchema = targetSchema,
    schemaOptions = schemaOptions
)
```

If the route only supports one schema, it can specify the schema directly instead:

```scala
RouteUtilV2.runRdfRouteWithFuture(
    requestMessageF = requestMessageFuture,
    requestContext = requestContext,
    settings = settings,
    responderManager = responderManager,
    log = log,
    targetSchema = ApiV2Complex,
    schemaOptions = RouteUtilV2.getSchemaOptions(requestContext)
)
```

## Generating Other RDF Formats

`RouteUtilV2.runRdfRouteWithFuture` implements
[HTTP content negotiation](https://tools.ietf.org/html/rfc7231#section-5.3.2). After
determining the client's preferred format, it asks the `KnoraResponseV2` to convert
itself into that format. `KnoraResponseV2` has an abstract `format` method, whose implementations
select the most efficient conversion between the response message's internal
representation (which could be JSON-LD or Turtle) and the requested format.
