# API v2 Design Overview

## General Principles

- DSP-API v2 requests and responses are RDF documents. Any API v2
  response can be returned as [JSON-LD](https://json-ld.org/spec/latest/json-ld/),
  [Turtle](https://www.w3.org/TR/turtle/),
  or [RDF/XML](https://www.w3.org/TR/rdf-syntax-grammar/).
- Each class or property used in a request or response has a definition in an ontology, which Knora can serve.
- Response formats are reused for different requests whenever
  possible, to minimise the number of different response formats a
  client has to handle. For example, any request for one or more
  resources (such as a search result, or a request for one specific
  resource) returns a response in the same format.
- Response size is limited by design. Large amounts of data must be
  retrieved by requesting small pages of data, one after the other.
- Responses that provide data are distinct from responses that provide
  definitions (i.e. ontology entities). Data responses indicate which
  types are used, and the client can request information about these
  types separately.

## API Schemas

The types used in the triplestore are not exposed directly in the API.
Instead, they are mapped onto API 'schemas'. Two schemas are currently
provided.

- A complex schema, which is suitable both for reading and for editing
  data. The complex schema represents values primarily as complex objects.
- A simple schema, which is suitable for reading data but not for
  editing it. The simple schema facilitates interoperability between
  DSP ontologies and non-DSP ontologies, since it represents
  values primarily as literals.

Each schema has its own type IRIs, which are derived from the ones used
in the triplestore. For details of these different IRI formats, see
[Knora IRIs](../../../03-endpoints/api-v2/knora-iris.md).

## Implementation

### JSON-LD Parsing and Formatting

Each API response is represented by a class that extends
`KnoraResponseV2`, which has a method `toJsonLDDocument` that specifies
the target schema. It is currently up to each route to determine what
the appropriate response schema should be. Some routes will support only
one response schema. Others will allow the client to choose, and there
will be one or more standard ways for the client to specify the desired
response schema.

A route calls `RouteUtilV2.runRdfRoute`, passing a request message and
a response schema. When `RouteUtilV2` gets the response message from the
responder, it calls `toJsonLDDocument` on it, specifying that schema.
The response message returns a `JsonLDDocument`, which is a simple data
structure that is then converted to Java objects and passed to the
JSON-LD Java library for formatting. In general, `toJsonLDDocument` is
implemented in two stages: first the object converts itself to the
target schema, and then the resulting object is converted to a
`JsonLDDocument`.

A route that receives JSON-LD requests should use
`JsonLDUtil.parseJsonLD` to convert each request to a `JsonLDDocument`.

### Generation of Other RDF Formats

`RouteUtilV2.runRdfRoute` implements
[HTTP content negotiation](https://tools.ietf.org/html/rfc7231#section-5.3.2), and converts JSON-LD
responses into [Turtle](https://www.w3.org/TR/turtle/)
or [RDF/XML](https://www.w3.org/TR/rdf-syntax-grammar/) as appropriate.

### Operation Wrappers

Whenever possible, the same data structures are used for input and
output. Often more data is available in output than in input. For
example, when a value is read from the triplestore, its IRI is
available, but when it is being created, it does not yet have an IRI. In
such cases, there is a class like `ValueContentV2`, which represents the
data that is used both for input and for output. When a value is read, a
`ValueContentV2` is wrapped in a `ReadValueV2`, which additionally
contains the value's IRI. When a value is created, it is wrapped in a
`CreateValueV2`, which has the resource IRI and the property IRI, but
not the value IRI.

A `Read*` wrapper can be wrapped in another `Read*` wrapper; for
example, a `ReadResourceV2` contains `ReadValueV2` objects.

The `*Content*` classes and `Read*` wrappers of resources and values hold
definition IRIs as typed IRIs, which have no schema.

Each `Read*` wrapper class should have a method for converting itself to
JSON-LD in a particular external schema, which writes the definition IRIs
for that schema with a `DefinitionIriConverter`. If the `Read*` wrapper is a
`KnoraResponseV2`, this method is `toJsonLDDocument`.

### Definition IRIs

The IRI of an ontology, a class, a property or an individual has another string in each schema, and the string in an API
schema can contain the hostname of the server. dsp-api therefore does not pass such IRIs around as strings: `OntologyIri`,
`ClassIri`, `PropertyIri` and `IndividualIri` (package `org.knora.webapi.slice.common.iri`) have no schema, and
`ExternalIri` is an IRI of another vocabulary, such as `rdfs:label`.
[ADR-0018](../../../adr/0018-definition-iris.md) explains the design.

Only `DefinitionIriConverter` knows the hostname and converts between the forms. A service gets it through its `ZLayer`:

- `read(iri)` turns a string in any schema into a typed IRI and says which schema it was in.
- `write(iri, schema)` makes the form for an API schema. If the IRI stands for a value class such as
  `knora-base:TextValue`, its form in the simple schema is the simplified type, here `xsd:string`. Reading `xsd:string` does
  not give the value class back.

The value of a definition IRI (`iri.value`) is its internal form, which is what the triplestore contains.

IRIs of resources and values are the same in every schema. They have their own types, `ResourceIri` and `ValueIri`.

[IRI Handling](../../../development/iri-handling.md) has the rules for making these IRIs from strings, for fixed IRIs and for
comparing them; [V3 API - IRI Handling](../../../development/v3-iri-handling.md) describes requests and responses of API v3.
