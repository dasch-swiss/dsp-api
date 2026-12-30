# Content Wrappers

Whenever possible, the same data structures are used to represent the same
types of data, regardless of the API operation (reading, creating, or
modifying). However, often more data is available in output than in input. For
example, when a value is read from the triplestore, its IRI is
available, but when it is being created, it does not yet have an IRI.

The implementation of API v2 therefore uses content wrappers. For each type,
there is a case class that represents the lowest common denominator of the
type, the data that will be present regardless of the API operation. For
example, the trait `ValueContentV2` represents a Knora value, regardless
of whether it is received as input or returned as output. Case classes
such as `DateValueContentV2` and `TextValueContentV2` implement this trait.

An instance of this lowest-common-denominator class, or "content class", can then
be wrapped in an instance of an operation-specific class that carries additional
data. For example, when a Knora value is returned from the triplestore, a
`ValueContentV2` is wrapped in a `ReadValueV2`, which additionally contains the
value's IRI. When a value is created, it is wrapped in a `CreateValueV2`, which
has the resource IRI and the property IRI, but not the value IRI.

A read wrapper can be wrapped in another read wrapper; for
example, a `ReadResourceV2` contains `ReadValueV2` objects.

A definition IRI in these classes, such as the class of a `ReadResourceV2`, its properties or the `valueType` of a
`ValueContentV2`, is a `ClassIri` or a `PropertyIri`. These types have no schema, so a content class has none either, and
nothing converts what was read from one schema to another. The schema counts only when a message is rendered:
[JSON-LD](json-ld.md) describes how.

The classes for creating and updating resources and values still take class and property IRIs as
[`SmartIri`](smart-iris.md), except in the value contents. The parser of the requests makes them in the external complex schema.
