# Smart IRIs

## Usage

The `SmartIri` trait can be used to parse and validate IRIs, and in
particular for converting [Knora type IRIs](../../../03-endpoints/api-v2/knora-iris.md)
between internal and external schemas. It validates each IRI it parses. To use it,
import the following:

```scala
import org.knora.webapi.messages.SmartIri
import org.knora.webapi.messages.IriConversions._
```

Ensure that an implicit instance of `StringFormatter` is in scope. A service gets it injected through its
`ZLayer`, other code takes it as a parameter:

```scala
import org.knora.webapi.messages.StringFormatter
final class MyService(triplestore: TriplestoreService)(implicit stringFormatter: StringFormatter)
```

Tests use `TestStringFormatter.instance` or `TestStringFormatter.layer` (`//modules/testkit:string_formatter`).

Then, if you have a string representing an IRI, you can can convert
it to a `SmartIri` like this:

```scala
val propertyIri: SmartIri = "http://0.0.0.0:3333/ontology/0001/anything/v2#hasInteger".toSmartIri
```

For a fixed IRI of a built-in ontology or of a standard vocabulary, use the ready `SmartIri` in
`SmartIris`, which needs no `StringFormatter`:

```scala
import org.knora.webapi.messages.SmartIris
val isDeleted: SmartIri = SmartIris.KnoraBase.IsDeleted
```

If the constant is missing there, add it, built from the string in `OntologyConstants` (or, for
`salsah-gui`, in `dsp.constants.SalsahGui`).

If the IRI came from a request, use this method to throw a specific
exception if the IRI is invalid:

```scala
val propertyIri: SmartIri = propertyIriStr.toSmartIriWithErr(throw BadRequestException(s"Invalid property IRI: <$propertyIriStr>"))
```

You can then use methods such as `SmartIri.isKnoraApiV2EntityIri` and
`SmartIri.getProjectCode` to obtain information about the IRI. To
convert it to another schema, call `SmartIri.toOntologySchema`.
Converting a non-Knora IRI returns the same IRI.

If the IRI represents a Knora internal value class such as
`knora-base:TextValue`, converting it to the `ApiV2Simple` schema will
return the corresponding simplified type, such as `xsd:string`. But this
conversion is not performed in the other direction (external to
internal), since this would require knowledge of the context in which
the IRI is being used.

Parsing is not cached: `toSmartIri` parses the string on every call. Code that meets the same few IRIs many times, such as
the predicates of a large query result, should parse each distinct IRI once. A `SmartIri` keeps its converted forms, so
calling `toOntologySchema` again on the same instance costs nothing.

There is no advantage to using `SmartIri` for data IRIs, since they are
not schema-specific. If a data IRI has been
received from a client request, it is better just to validate it using
`StringFormatter.validateAndEscapeIri`, and represent it as an
`org.knora.webapi.IRI` (an alias for `String`).

## Implementation

The smart IRI implementation, `SmartIriImpl`, is nested in the
`StringFormatter` class, because it uses Knora's
hostname, which comes from the application's configuration.
However, this means that the Scala type of a `SmartIriImpl` instance is
dependent on the instance of `StringFormatter` that constructed it.
Therefore, instances of `SmartIriImpl` created by different instances of
`StringFormatter` can't be compared directly.

DSP-API uses two instances of `StringFormatter`:

- one provided by `StringFormatter.live`, which has the API server's hostname
  (and can therefore provide `SmartIri` instances capable of parsing
  IRIs containing that hostname). This instance is injected throughout the
  DSP-API server.
- one returned by `StringFormatter.getInstanceForConstantOntologies`,
  which is available as soon as the JVM has started, and is used only for constants:
  the ready IRIs in `SmartIris` and the hard-coded `knora-api` ontologies (see
  [Generation of Ontologies in External Schemas](ontology-schemas.md#generation-of-ontologies-in-external-schemas)).
  It must never convert the IRI of a project ontology. A `SmartIri` keeps the instance that made it, so
  converting that `SmartIri` to an API schema would lack the hostname. `SmartIrisSpec` checks this for the
  constants in `SmartIris`.

This is the reason for the existence of the `SmartIri` trait, which is a
top-level definition and has its own `equals` and `hashCode` methods.
Instances of `SmartIri` can thus be compared (e.g. to use them as unique
keys in collections), regardless of which instance of `StringFormatter`
created them.
