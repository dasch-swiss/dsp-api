# Creating and Editing Values

## Creating a Value

To create a value in an existing resource, use this route:

```text
HTTP POST to http://host/v2/values
```

The body of the request is a JSON-LD document in the
[complex API schema](introduction.md#api-schema), specifying the resource's IRI and type, the resource property, and the
content of the value. The representation of the value is the same as when it is returned in a `GET` request, except that
its IRI and `knora-api:attachedToUser` are not given. For example, to create an integer value:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 4
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

Each value can have a comment, given in `knora-api:valueHasComment`. For example:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 4,
    "knora-api:valueHasComment": "This is a comment."
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

Permissions for the new value can be given by adding `knora-api:hasPermissions`. For example:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 4,
    "knora-api:hasPermissions": "CR knora-admin:Creator|V http://rdfh.ch/groups/0001/thing-searcher"
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

Each value can have an optional custom IRI (of [Knora IRI](knora-iris.md#iris-for-data) form) specified by the `@id`
attribute, a custom creation date specified by adding `knora-api:valueCreationDate` (an
[xsd:dateTimeStamp](https://www.w3.org/TR/xmlschema11-2/#dateTimeStamp)), or a custom UUID given by
`knora-api:valueHasUUID`. Each custom UUID must be [base64url-encoded](rfc:4648#section-5), without padding. If a custom
UUID is provided, it will be used in value IRI. If a custom IRI is given for the value, its UUID should match the given
custom UUID. If a custom IRI is provided, but there is no custom UUID provided, then the UUID given in the IRI will be
assigned to the `knora-api:valueHasUUID`. A custom value IRI must be the IRI of the containing resource, followed by
a `/values/` and a custom ID string. For example:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@id": "http://rdfh.ch/0001/a-thing/values/IN4R19yYR0ygi3K2VEHpUQ",
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 21,
    "knora-api:valueHasUUID": "IN4R19yYR0ygi3K2VEHpUQ",
    "knora-api:valueCreationDate": {
      "@type": "xsd:dateTimeStamp",
      "@value": "2020-06-04T12:58:54.502951Z"
    }
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#",
    "xsd": "http://www.w3.org/2001/XMLSchema#"
  }
}
```

The format of the object of `knora-api:hasPermissions` is described in
[Permissions](../../02-dsp-ontologies/knora-base.md#permissions).

If permissions are not given, configurable default permissions are used (see
[Default Object Access Permissions](../../05-internals/design/api-admin/administration.md#default-object-access-permissions)
).

**`knora-api:valueHasOrder` (optional)** — A non-negative integer (0–2,147,483,647) that sets the
position of the value among other values of the same property on the same resource. When omitted, the
API assigns `MAX(existing orders) + 1`. When supplied, the integer is stored as-is; gaps are permitted
and are not compacted.

Returns 400 if the integer is negative or exceeds 2,147,483,647. Returns 400 if another non-deleted
value for the same resource and property already holds the same order integer.

`PUT /v2/values/order` keeps these positions: it permutes the listed values among their own
`knora-api:valueHasOrder` integers, gaps and duplicates included (see [Reordering Values](#reordering-values)).

The content of a value must be valid for its type; otherwise DSP-API answers `400 Bad Request`. This also holds for
values that are created with a resource and for updates of values. In particular:

- The color of a `knora-api:ColorValue` is a hexadecimal color code of three or six digits, such as `#ff3333` or `#f33`.
- The start and the end of a `knora-api:IntervalValue` are not negative, and the end is not before the start.
  They can be equal.
- The file of a file value [fits the type of the value](#a-file-fits-the-type-of-its-value).

To create a value, the user must have **view and modify permission** on the containing resource.
Anonymous callers are refused with 401 Unauthorized here and on every other value write (update, reorder, delete).
A resource the user cannot view answers 403, and a user without modify permission gets 403 before the submitted
value is validated, so a request that would also fail validation (a cross-project link, a disallowed license)
answers 403, not 400. Only the property and `knora-api:hasPermissions` (its syntax and that its groups exist) are
checked first.

The response is a JSON-LD document containing:

- `@id`: the IRI of the value that was created.
- `@type`: the value's type.
- `knora-api:valueHasUUID`, the value's UUID, which remains stable across value versions
  (except for link values, as explained below).

### Creating a Link Between Resources

To create a link, you must create a `knora-api:LinkValue`, which represents metadata about the link. The property that
connects the resource to the `LinkValue` is a link value property, whose name is constructed by adding `Value` to the
name of the link property (see
[Links Between Resources](../../02-dsp-ontologies/knora-base.md#links-between-resources)). The triple representing the
direct link between the resources is created automatically. For example, if the link property that should connect the
resources is `anything:hasOtherThing`, we can create a link like this:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasOtherThingValue": {
    "@type": "knora-api:LinkValue",
    "knora-api:linkValueHasTargetIri": {
      "@id": "http://rdfh.ch/0001/tPfZeNMvRVujCQqbIbvO0A"
    }
  },
  "@context": {
    "xsd": "http://www.w3.org/2001/XMLSchema#",
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

As with ordinary values, permissions on links can be specified by adding `knora-api:hasPermissions`.

If the resource already links to the target through the same link property, the request is rejected with
`400 Bad Request`. The same happens if the target is [marked as deleted](editing-resources.md#requesting-deleted-resources).

The response is a JSON-LD document containing:

- `@id`: the IRI of the value that was created.
- `@type`: the value's type.
- `knora-api:valueHasUUID`, the value's UUID, which remains stable across value versions, unless the link is changed to
  point to a different resource, in which case it is considered a new link and gets a new UUID. Changing a link's
  metadata, without changing its target, creates a new version of the link value with the same UUID.

### Creating a Region Preview

A `knora-api:RegionPreviewValue` references a `Region` directly, without link-value reification (see
[RegionPreviewValue](../../02-dsp-ontologies/knora-base.md#regionpreviewvalue)). The target region is given on
`knora-api:isRegionPreviewOf`:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasRegionPreview": {
    "@type": "knora-api:RegionPreviewValue",
    "knora-api:isRegionPreviewOf": {
      "@id": "http://rdfh.ch/0001/a-region"
    }
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

The target must exist, be a `Region`, and belong to the same project as the referencing resource, otherwise the request
is rejected. Only the target reference (and any other generic properties that are used by all values) is stored; the crop/thumbnail/
highlight/full-image/legal fields are computed on read and must not be submitted. Updating the value follows the same
shape and payload; re-pointing it to a different region is subject to the same referential-integrity checks.

### Creating a List Value

The object of `knora-api:listValueAsListNode` is the IRI of a list node. For example:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasListItem": {
    "@type": "knora-api:ListValue",
    "knora-api:listValueAsListNode": {
      "@id": "http://rdfh.ch/lists/0001/treeList03"
    }
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

The node must belong to the list that the property definition names in its `salsah-gui:guiAttribute`
(`hlist=<LIST_IRI>`, see [The SALSAH GUI Ontology](../../02-dsp-ontologies/salsah-gui.md#list)).
A node of another list and the root node of a list are rejected with `400 Bad Request`, a node that does not exist with
`404 Not Found`. A property that does not name a list itself accepts the nodes of any list, also if it is a subproperty
of one that does. The same rules apply when a list value is updated or created together with a new resource.

### Creating a Text Value Without Standoff Markup

Use the predicate `knora-api:valueAsString` of `knora-api:TextValue`:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasText": {
    "@type": "knora-api:TextValue",
    "knora-api:valueAsString": "This is a text without markup."
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

### Creating a Text Value with Standoff Markup

Currently, the only way to create a text value with standoff markup
is to submit it in XML format using an XML-to-standoff mapping.
See [the overview](text/overview.md) for more detials.

#### Creating a Text Value with Standard Mapping

To create a value with the standard mapping (`http://rdfh.ch/standoff/mappings/StandardMapping`), we can make an XML
document like this:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<text>
    This text links to another <a class="salsah-link" href="http://rdfh.ch/0001/another-thing">resource</a>.
</text>
```

This document can then be embedded in a JSON-LD request, using the predicate `knora-api:textValueAsXml`:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasText": {
    "@type": "knora-api:TextValue",
    "knora-api:textValueAsXml": "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<text>\n   This text links to another <a class=\"salsah-link\" href=\"http://rdfh.ch/0001/another-thing\">resource</a>.\n</text>",
    "knora-api:textValueHasMapping": {
      "@id": "http://rdfh.ch/standoff/mappings/StandardMapping"
    }
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

Note that quotation marks and line breaks in the XML must be escaped, and that the IRI of the mapping must be provided.

A text cannot link to a resource that is marked as deleted: DSP-API answers `400 Bad Request`.

#### Creating a Text Value with a Custom Mapping

To create a text value with custom mapping, the following steps are required:

1. Optionally, an XSL transformation resource (`kb:XSLTransformation`) can be created that may be defined as the default
   transformation of the mapping.
2. The mapping resource (`kb:XMLToStandoffMapping`) must be created, if it does not already exist.
3. The text value can be created as in the example above, using the mapping resource IRI in `kb:textValueHasMapping`.

The `kb:XSLTransformation` resource is a subclass of `kb:TextRepresentation`, so it has a `kb:hasTextFileValue` pointing
to a `kb:TextFileValue`
which represents the XSLT file stored in SIPI. For more Details, see [Creating File Values](#creating-file-values).

The `kb:XMLToStandoffMapping` resource requires the mapping XML as
specified [in the custom standoff documentation](text/custom-standoff.md#creating-a-custom-mapping).
If an XSL transformation has been defined, the IRI the transformation can be placed in the `<defaultXSLTransformation>`
tag of the mapping XML.

If a mapping has been defined, then requesting the text value will return both the `kb:textValueAsXml` and
the `kb:textValueAsHtml` properties,
where the XML can be used for editing the value, while the HTML can be used to display it.
If no mapping has been defined, only `kb:textValueAsXml` can be returned.

## Creating File Values

DSP-API supports the storage of certain types of data as files, using [SIPI](https://github.com/dhlab-basel/sipi)
(see [FileValue](../../02-dsp-ontologies/knora-base.md#filevalue)). DSP-API v2 currently supports using SIPI to store
the following types of files:

- Images: JPEG, JPEG2000, TIFF, or PNG which are stored internally as JPEG2000
- Documents: PDF
- Audio: MPEG or Waveform audio file format (.wav, .x-wav, .vnd.wave)
- Text files: CSV, JSON, ODD, RNG, TXT, XLS, XLSX, XML, XSD, XSL
- Video files: MP4
- Archive files: ZIP, TAR, GZIP

Support for other types of files will be added in the future.

The following sections describe the steps for creating a file value.

Files can be ingested into DSP using SIPI or [ingest](../ingest.md).

### Upload Files to SIPI

The first step is to upload one or more files to SIPI, using a `multipart/form-data` request, where `sipihost`
represents the host and port on which SIPI is running:

```text
HTTP POST to http://sipihost/upload?token=TOKEN
```

The `token` parameter must provide the [JSON Web Token](https://jwt.io/) that DSP-API returned when the client logged in.
Each body part in the request must contain a parameter `filename`, providing the file's original filename, which both
DSP-API and SIPI will store; these filenames can be descriptive and need not be unique.

SIPI stores the file in a temporary location. If the file is an image, it is converted first to JPEG2000 format, and the
converted file is stored.

SIPI then returns a JSON response that looks something like this:

```json
{
  "uploadedFiles": [
    {
      "originalFilename": "manuscript-1234-page-1.tiff",
      "internalFilename": "3UIsXH9bP0j-BV0D4sN51Xz.jp2",
      "temporaryBaseIIIFUrl": "http://sipihost/tmp"
    },
    {
      "originalFilename": "manuscript-1234-page-2.tiff",
      "internalFilename": "2RvJgguglpe-B45EOk0Gx8H.jp2",
      "temporaryBaseIIIFUrl": "http://sipihost/tmp"
    }
  ]
}
```

In this example, we uploaded two files to SIPI, so `uploadedFiles` is an array with two elements. For each file, we
have:

- the `originalFilename`, which we submitted when uploading the file
- the unique `internalFilename` that SIPI has randomly generated for the file
- the `temporaryBaseIIIFUrl`, which we can use to construct a IIIF URL for previewing the file

In the case of an image file, the client may now wish to get a thumbnail of each uploaded image, to allow the user to
confirm that the correct files have been uploaded. This can be done by adding IIIF parameters to `temporaryBaseIIIFUrl`.
For example, to get a JPG thumbnail image that is 150 pixels wide, you would add `/full/150,/0/default.jpg`.

### Upload Files to Ingest

Uploading files through ingest is the preferred method (and also for ingesting large amounts of data internally):
`POST /ingest/projects/{shortcode}/assets/ingest/{filename}` on the DSP-API host, see [Ingest Endpoints](../ingest.md).

### Submit A File Value to DSP-API

A DSP-API `Representation` (i.e. a resource containing information about a file) must always have exactly one file value
attached to it. (see [Representations](../../02-dsp-ontologies/knora-base.md#representations)). Therefore, a request
to create a new file value must always be submitted as part of a request to create a new resource (see
[Creating a Resource](editing-resources.md#creating-a-resource)). You can also update a file value in an existing
`Representation`; see [Updating a Value](#updating-a-value).

Instead of providing the file's complete metadata to DSP-API, you just provide the unique internal filename generated by
SIPI.

#### A File Belongs to One Resource

The filename must be exactly the `internalFilename` that the upload of the file returned;
otherwise DSP-API answers `400 Bad Request`.
A resource can keep a filename that it already has.

A file can be used by only one resource. If a request to create a resource, or to create or update a value, names a file
that belongs to another resource, DSP-API answers `400 Bad Request` and changes nothing.
To show the same file on two resources, upload it twice: each upload gets its own internal filename.

- A file belongs to the resource whose file value names it, also if only an older version of the value does,
  or if the value or the resource is marked as deleted.
  When the resource is [erased](editing-resources.md#erasing-a-resource-from-the-triplestore), its files are free again.
  Erasing a value frees the files of all its versions, erasing a value's history those of its older versions.
- A resource can keep its file when its file value is updated, and can return to the file of an older version.
- Resources that already share a file keep it, and their file values can be updated.
- The [project data import](../api-v3/project-data-import.md#files) follows the same rules.
- These rules do not apply to the placeholder `urn:dasch:placeholder` and to images on an external IIIF server.

#### A File Fits the Type of Its Value

The MIME type of the file must be one that DSP-API supports for the type of the file value. For example, a
`knora-api:StillImageFileValue` cannot name a PDF file. Otherwise DSP-API answers `400 Bad Request`, also when an
existing file value is updated to another file.

This rule does not apply to the placeholder `urn:dasch:placeholder` and to images on an external IIIF server.

#### Still Images

Still Image may be stored in SIPI or in an external IIIF server.

##### Images stored in SIPI

Here is an example of a request to create a resource of class `anything:ThingPicture` with a still image stored in SIPI.
The resource's class is a subclass of `knora-api:StillImageRepresentation` and therefore has the property `knora-api:hasStillImageFileValue`.
The file value is of type `knora-api:StillImageFileValue`:

```json
{
  "@type": "anything:ThingPicture",
  "knora-api:hasStillImageFileValue": {
    "@type": "knora-api:StillImageFileValue",
    "knora-api:fileValueHasFilename": "3UIsXH9bP0j-BV0D4sN51Xz.jp2"
  },
  "knora-api:attachedToProject": {
    "@id": "http://rdfh.ch/projects/0001"
  },
  "rdfs:label": "test thing",
  "@context": {
    "rdf": "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
    "xsd": "http://www.w3.org/2001/XMLSchema#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

In the case of a `knora-api:StillImageFileValue` DSP-API gets the rest of the file's metadata from SIPI.
If the client's request to DSP-API is valid, DSP-API saves the file value in the triplestore and instructs SIPI to move the file to permanent storage.
Otherwise, the temporary file that was stored by SIPI is deleted.

##### Images stored in an external IIIF server

In the case of a Still image stored in an external IIIF server, the request is similar to the one above, but the file value is of type `knora-api:StillImageExternalFileValue`
and the `knora-api:externalUrl` property is used to provide the URL of the image in the IIIF server:

```json
{
  "@type": "anything:ThingPicture",
  "knora-api:hasStillImageFileValue": {
    "@type": "knora-api:StillImageExternalFileValue",
    "knora-api:stillImageFileValueHasExternalUrl": {
      "@type": "xsd:anyURI",
      "@value": "https://example.com/iiif/3UIsXH9bP0j-BV0D4sN51Xz.jp2/full/max/0/default.jpg"
    }
  },
  "knora-api:attachedToProject": {
    "@id": "http://rdfh.ch/projects/0001"
  },
  "rdfs:label": "test thing",
  "@context": {
    "rdf": "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
    "xsd": "http://www.w3.org/2001/XMLSchema#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

!!! note
    For backwards compatibility, we support using `knora-api:fileValueHasExternalUrl` and 
    `knora-api:stillImageFileValueExternalFileValue` properties if the value is submitted as a `String` literal, i.e. 
    `"knora-api:stillImageFileValueExternalFileValue" : "https://example.com/iiif/3UIsXH9bP0j-BV0D4sN51Xz.jp2/full/max/0/default.jpg"`.

    Support for `String` literals and the `knora-api:fileValueHasExternalUrl` property 
    is deprecated and will be removed in the future.
    The `knora-api:stillImageFileValueHasExternalUrl` property with a `xsd:anyURI` type 
    is correct and must be used for reading and writing.

##### Vector Images (SVG)

For vector images such as SVG files, use the file value type `knora-api:StillImageVectorFileValue`.
Unlike raster images, SVG files are not converted to JPEG 2000 and are stored as-is and served as static files.

```json
{
  "@type": "anything:ThingPicture",
  "knora-api:hasStillImageFileValue": {
    "@type": "knora-api:StillImageVectorFileValue",
    "knora-api:fileValueHasFilename": "abc123.svg"
  },
  "knora-api:attachedToProject": {
    "@id": "http://rdfh.ch/projects/0001"
  },
  "rdfs:label": "test vector image",
  "@context": {
    "rdf": "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
    "xsd": "http://www.w3.org/2001/XMLSchema#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

#### PDF Documents

If you're submitting a PDF document, use the resource class `knora-api:DocumentRepresentation`, which has the property
`knora-api:hasDocumentFileValue`, pointing to a `knora-api:DocumentFileValue`.

#### Text Files

For a text file, use `knora-api:TextRepresentation`, which has the property `knora-api:hasTextFileValue`, pointing to a
`knora-api:TextFileValue`.

#### Archive Files

For an archive like zip, use `knora-api:ArchiveRepresentation`, which has the property `knora-api:hasArchiveFileValue`,
pointing to a `knora-api:ArchiveFileValue`.

## Updating a Value

To update a value, use this route:

```text
HTTP PUT to http://host/v2/values
```

Updating a value means creating a new version of an existing value. The new version will have a different IRI. The
request is the same as for creating a value, except that the `@id` of the current value version is given. For example,
to update an integer value:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@id": "http://rdfh.ch/0001/a-thing/values/vp96riPIRnmQcbMhgpv_Rg",
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 5
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

The value can be given a comment by using `knora-api:valueHasComment`. To change only the comment of a value, you can
resubmit the existing value with the updated comment. This also works for a list value whose node does not belong to the
list that the property names, as long as the node stays the same.

Permissions can be specified by adding `knora-api:hasPermissions`. Otherwise, the new version has the same permissions
as the previous one. To change the permissions on a value, the user must have **change rights permission** on the value.

To update only the permissions on a value, submit it with the new permissions and with its `@id` and `@type`, and nothing
else, like this:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@id": "http://rdfh.ch/0001/a-thing/values/vp96riPIRnmQcbMhgpv_Rg",
    "@type": "knora-api:IntValue",
    "knora-api:hasPermissions": "CR knora-admin:Creator|V knora-admin:KnownUser"
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

Do not send the value back as it was read. DSP-API refuses this for several reasons:

- The `knora-api:valueCreationDate` of an update must be later than the one of the current version.
- A link that was read can have `knora-api:linkValueHasTarget`, but a request needs `knora-api:linkValueHasTargetIri`.
- A text with a custom mapping can have `knora-api:textValueAsHtml`, which a request cannot use instead of
  `knora-api:textValueAsXml`.

Everything other than `@id`, `@type` and the metadata of the value (such as `knora-api:valueCreationDate` or
`knora-api:newValueVersionIri`) is content, also a comment. If the request has content that is invalid or incomplete, DSP-API
answers `400 Bad Request` and does not change the permissions either.

To update a link, the user must have **modify permission** on the containing resource as well as on the value.
Changing a link's target to a resource that the containing resource already links to through the same property is
rejected with `400 Bad Request`.

A link cannot be changed to a resource that is marked as deleted, and an update of a text cannot add a link to one, even if
another text of the resource has this link: DSP-API answers `400 Bad Request`. A link that was there before its target was
marked as deleted stays, but it cannot be changed. A text with such a link can still be edited as long as it keeps the link.

To update a value and give it a custom timestamp, add `knora-api:valueCreationDate` (an
[xsd:dateTimeStamp](https://www.w3.org/TR/xmlschema11-2/#dateTimeStamp)).

To update a value and give the new version a custom IRI, add `knora-api:newValueVersionIri`, like this:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@id": "http://rdfh.ch/0001/a-thing/values/vp96riPIRnmQcbMhgpv_Rg",
    "@type": "knora-api:IntValue",
    "knora-api:intValueAsInt": 21,
    "knora-api:newValueVersionIri": {
      "@id": "http://rdfh.ch/0001/a-thing/values/int-value-IRI"
    }
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

A custom value IRI must be the IRI of the containing resource, followed by a `/values/` and a custom ID string.

The response is a JSON-LD document containing only `@id` and `@type`, returning the IRI and type of the new value
version.

If you submit an outdated value ID in a request to update a value, the response will be an HTTP 404 (Not Found) error.

The requesting user needs view permission on the resource, and modify permission on the value, or change rights
permission to change its permissions; updating a link also needs modify permission on the resource. These are checked before the submitted resource class, value type and value
content, so a resource the user cannot view answers 403 whatever the request names, a value the user cannot view
answers 404, the same as a value that does not exist, and a user with only restricted view permission on the resource
or the value, or without the required permission on the value, gets 403. Only a user with the required permission
gets 400 for a wrong resource class or value type, or for invalid content. Only the property and the syntax of
`knora-api:hasPermissions` (its syntax and that its groups exist) are checked before the permissions.

The response to a value update request contains:

- `@id`: the IRI of the value that was created.
- `@type`: the value's type.
- `knora-api:valueHasUUID`, the value's UUID, which remains stable across value versions, unless the value is a link
  value and is changed to point to a different resource, in which case it is considered a new link and gets a new UUID.

## Reordering Values

To change the order of the values of one property of a resource, use this route:

```text
HTTP PUT to http://host/v2/values/order
```

The request body lists the values the user can see, in their new order:

```json
{
  "resourceIri": "http://rdfh.ch/0001/a-thing",
  "propertyIri": "http://0.0.0.0:3333/ontology/0001/anything/v2#hasText",
  "orderedValueIris": [
    "http://rdfh.ch/0001/a-thing/values/value-3",
    "http://rdfh.ch/0001/a-thing/values/value-1",
    "http://rdfh.ch/0001/a-thing/values/value-2"
  ]
}
```

These checks run before the permissions: `propertyIri` must be an API v2 complex property IRI (as above), and an
internal-schema property IRI answers 400; an unknown property answers 404, and a link property or
`knora-api:hasStandoffLinkToValue` answers 400; an empty list, a duplicate or a malformed value IRI answers 400.

The listed values are permuted among their own `knora-api:valueHasOrder` integers: the first listed value takes the
lowest of them, the second the next, and so on. Gaps and duplicate integers are kept. For each listed value without
a `knora-api:valueHasOrder`, one new integer after the highest in use joins the set first. Values hidden from the
user are not listed and keep their integers. The list must name every value of the property the user can see, each once, and
nothing else; otherwise the request answers 400, naming only values the user can see and IRIs the request gave.

The user needs **view and modify permission** on the resource; a resource the user cannot view answers 403. The
response gives `resourceIri`, `propertyIri` and `valuesReordered`, the number of values reordered, which counts only
values the user can see.

## Deleting a Value

DSP-API does not normally delete values; instead, it marks them as deleted, which means that they do not appear in normal
query results.

To mark a value as deleted, use this route:

```text
HTTP POST to http://host/v2/values/delete
```

The request must include the resource's ID and type, the property that points from the resource to the value, and the
value's ID and type. For example:

```json
{
  "@id": "http://rdfh.ch/0001/a-thing",
  "@type": "anything:Thing",
  "anything:hasInteger": {
    "@id": "http://rdfh.ch/0001/a-thing/values/vp96riPIRnmQcbMhgpv_Rg",
    "@type": "knora-api:IntValue",
    "knora-api:deleteComment": "This value was created by mistake."
  },
  "@context": {
    "knora-api": "http://api.knora.org/ontology/knora-api/v2#",
    "anything": "http://0.0.0.0:3333/ontology/0001/anything/v2#"
  }
}
```

The optional property `knora-api:deleteComment` specifies a comment to be attached to the value, explaining why it has
been marked as deleted

The optional property `knora-api:deleteDate` (an
[xsd:dateTimeStamp](https://www.w3.org/TR/xmlschema11-2/#dateTimeStamp))
specifies a custom timestamp indicating when the value was deleted. If not specified, the current time is used.

The response is a JSON-LD document containing the predicate `knora-api:result` with a confirmation message.

The requesting user needs view permission on the resource and delete permission on the value. These are checked
before the submitted resource class and value type, so a resource the user cannot view answers 403 whatever class,
value or type the request names, a value the user cannot view answers 404, the same as a value that does not exist,
and a user with only restricted view permission on the resource or the value gets 403. A user who may delete the
value gets 400 for a wrong resource class or value type.

If the resource class requires the property (cardinality `1` or `1-n`), the last value cannot be marked as deleted, and it
cannot be erased: DSP-API answers `400 Bad Request`. Values that are already marked as deleted do not count, but values
hidden from the user do.

### Requesting Deleted Values

Values marked as deleted are not found in search queries. But when requesting a resource that has deleted values, these
will show up as generic `knora-api:DeletedValue` values. This value will be similar to the deleted value, having e.g.
the same IRI. The `DeletedValue` will contain the deletion date and optionally the deletion comment.

The response to requesting a deleted resource will look as the following example:

```json
{
  "knora-api:DeletedValue": [
    {
      "knora-api:versionArkUrl": {
        "@value": "http://0.0.0.0:3336/ark:/72163/1/0001/a=thingO/sWSymIzAS_qXqyHLhwbwwAU.20211216T18193124797Z",
        "@type": "xsd:anyURI"
      },
      "knora-api:userHasPermission": "RV",
      "knora-api:valueCreationDate": {
        "@value": "2021-12-16T18:19:31.247970Z",
        "@type": "xsd:dateTimeStamp"
      },
      "knora-api:deleteDate": {
        "@type": "xsd:dateTimeStamp",
        "@value": "2021-12-16T18:20:02.550828Z"
      },
      "knora-api:attachedToUser": {
        "@id": "http://rdfh.ch/users/9XBCrDV3SRa7kS1WwynB4Q"
      },
      "knora-api:valueHasUUID": "sWSymIzAS_qXqyHLhwbwwA",
      "knora-api:hasPermissions": "CR knora-admin:Creator|M knora-admin:ProjectMember|V knora-admin:KnownUser|RV knora-admin:UnknownUser",
      "knora-api:isDeleted": true,
      "@type": "knora-api:DeletedValue",
      "http://www.knora.org/ontology/knora-base#DeletedValue": "DeletedValue",
      "@id": "http://rdfh.ch/0001/a-thing/values/DrXts3Up3DijGriI403nhg",
      "knora-api:deleteComment": "This value is obsolete",
      "knora-api:arkUrl": {
        "@value": "http://0.0.0.0:3336/ark:/72163/1/0001/a=thingO/sWSymIzAS_qXqyHLhwbwwAU",
        "@type": "xsd:anyURI"
      }
    },
    {}
  ]
}
```
