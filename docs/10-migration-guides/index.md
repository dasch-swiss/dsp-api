# Overview

Generally, DSP-API is designed to be backward compatible.
When a new version of DSP-API needs new versions of the built-in ontologies,
it replaces them at startup.
The public Rest API is also stable and should remain backward compatible.

However, when a feature appears not to be used,
or if there are urgent technical reasons to change the API,
we may decide to release breaking changes.
In these instances, we try to provide a migration guide,
in case some project or application is affected by the change.

If you experience any issues with the migration,
please contact us via the [DaSCH Help Center](https://www.dasch.swiss/help-center).

## Migration Guides

<!--- 
For the following list, I propose the structure `vXX to vYY: Title` 
or if the version is not yet known: `Planned: Title`
--->

### Planned: Project exports without admin data by default

`POST /v3/projects/{projectIri}/exports` leaves the admin and permission data out of the export
(`admin.nq` and `permission.nq`) unless a system administrator sends `includeAdmin=true`.
An export without them cannot be imported.

- To migrate a project with dsp-tools, use a version whose `migration` command sends `includeAdmin=true`.
- To import a dump made with dsp-cli (`dsp vre project dump`), make it with `--include-admin`.
- A script that exports a project in order to import it elsewhere must send `includeAdmin=true`.
- After the upgrade, delete an export that is still on the server.
  It holds email addresses and password hashes, and whoever created it can download it, a trusted export service included.

For more information, see the [project migration documentation](../03-endpoints/api-v3/project-migration.md#export-options).

### Planned: One storage location for exports, imports and ingest

Operators must set `KNORA_WEBAPI_STORAGE_DIR` to a folder on a mounted volume.
See [Moving to the storage location](storage-location.md).

### Planned: Project exports with individual asset files

An export of this version must not be imported by an older version: the project would arrive without its assets.
See [Project Exports with Individual Asset Files](export-format.md).

### Planned: Removal of shared ontologies

Shared ontologies and the built-in project that held them (`knora-admin:DefaultSharedOntologiesProject`,
shortcode `0000`) no longer exist.

- `POST /v2/ontologies` with `"knora-api:isShared": true` answers `400 Bad Request`.
  Leaving the property out, or setting it to `false`, works as before.
- An IRI that starts with `http://api.knora.org/ontology/shared/` is invalid.
- A project cannot be created or imported with the shortcode `0000`.
- An ontology can use only the built-in ontologies and the ontologies of its own project.
- An export that contains a shared ontology cannot be imported.
- An export of a project whose ontology or data uses a shared ontology must not be imported either.
  The validation does not notice it. Afterwards DSP-API cannot load any ontology if an ontology uses it,
  and cannot read the resources concerned if only data does.

In the triplestore, the IRI of a shared ontology starts with `http://www.knora.org/ontology/shared/`.
An ontology with such an IRI, or one that refers to it, stops DSP-API from loading any ontology.
The query below also finds what still belongs to `DefaultSharedOntologiesProject`:
that IRI is no longer accepted as the IRI of a project, so reading such data fails.
Run this query before the upgrade, while the old version is still running, to avoid downtime.
It must return no results.
If you miss something, DSP-API refuses to start and names what it found.
There is one exception: if a shared ontology is already gone but project data still uses its classes or properties,
DSP-API starts, but cannot read the resources concerned.
Only the query finds this case.

```sparql
SELECT DISTINCT ?g ?s WHERE {
  GRAPH ?g { ?s ?p ?o }
  FILTER(
    STRSTARTS(STR(?s), "http://www.knora.org/ontology/shared/") ||
    STRSTARTS(STR(?p), "http://www.knora.org/ontology/shared/") ||
    STRSTARTS(STR(?o), "http://www.knora.org/ontology/shared/") ||
    ( ?o = <http://www.knora.org/ontology/knora-admin#DefaultSharedOntologiesProject> )
  )
}
```

### Planned: Removal of `knora-base:isSequenceOf` and `knora-base:hasSequenceBounds`

If you have used `knora-base:isSequenceOf` and `knora-base:hasSequenceBounds` in your data,
this should be replaced by `knora-base:isAudioSegmentOf` or `knora-base:isVideoSegmentOf` respectively,
and `knora-base:hasSegmentBounds`.

The issue with that is that these properties are only allowed
on resources of type `knora-base:AudioSegment` and `knora-base:VideoSegment`,
whereas previously `knora-base:isSequenceOf` could be added to any `knora-base:Resource`.
This means that you will have to change the type of the resources that you have been using
to be of type `knora-base:AudioSegment` or `knora-base:VideoSegment`.

### v41 to v42: Removal of deprecated routes

#### Updating a Default Object Access Permission

The following routes have been removed:

- `PUT /admin/permissions/{permissionIri}/resourceClass`
- `PUT /admin/permissions/{permissionIri}/property`

Instead, use `PUT /admin/permissions/doap/{permissionIri}`
as described [in the permission documentation](../03-endpoints/api-admin/permissions.md#updating-an-existing-default-object-access-permission).
The request body stays the same.
The response names the resource class and the property by their external IRIs,
e.g. `http://api.dasch.swiss/ontology/0803/incunabula/v2#book`,
where the removed routes returned the internal ones.

#### Retrieving List Information

The route `GET /admin/lists/infos/{listIri}` has been removed.

Instead, use `GET /admin/lists/{listIri}/info`
as described [in the lists api documentation](../03-endpoints/api-admin/lists.md#get-list-info).
The response is the same.

#### Cardinality Replacement Check

The route `GET /v2/ontologies/canreplacecardinalities/{classIri}`
requires the query parameters `propertyIri` and `newCardinality`.
The check without them, which only told whether the class is in use, has been removed:
a request that lacks one of them is answered with `400 Bad Request`.

Use `GET /v2/ontologies/canreplacecardinalities/{classIri}?propertyIri={propertyIri}&newCardinality=[0-1|1|1-n|0-n]`
as described [in the ontology documentation](../03-endpoints/api-v2/ontology-information.md#pre-update-checks).

### v41 to v42: Removal of the AllData route

The route `GET /admin/projects/iri/{projectIri}/AllData` has been removed.

To export a project, a system administrator can use the v3 project export,
as described in the [project migration documentation](../03-endpoints/api-v3/project-migration.md).

### v41 to v42: List nodes only move within their list

`PUT /admin/lists/{nodeIri}/position` still changes the position of a list node or moves it to another parent.
DSP-API now answers `400 Bad Request`, and changes nothing, if the `parentNodeIri`

- belongs to another list than the node, in the same project or in another one;
  a parent in another project was answered with `403 Forbidden` before,
- is the node itself or a node on any level below it.

The request format stays the same. With `position: -1`, a node that gets a new parent is put behind all children of that
parent, also if their positions have gaps.

To have a node in another list, create a new node there and delete the old one, if it is not in use.

For more information, see [the lists api documentation](../03-endpoints/api-admin/lists.md#repositioning-a-child-node).

### v41 to v42: List values must belong to the list of their property

A property for list values names its list in `salsah-gui:guiAttribute`, for example `hlist=<http://rdfh.ch/lists/0001/treeList>`.
DSP-API now answers `400 Bad Request`

- when a list value is created or changed, also as part of a new resource, and its node belongs to another list
- when a property is created or its GUI attributes are changed, and `hlist` does not name the root node of an existing list
- when such a request names more than one `hlist`
- when such a request uses the internal predicates `http://www.knora.org/ontology/salsah-gui#guiElement` or `#guiAttribute`
  instead of the external ones (`http://api.knora.org/ontology/salsah-gui/v2#…`)

Existing values are not changed. A value with a node of another list can still be read,
and its comment and permissions can be changed as long as its node stays the same.

If a script gets this answer, send a node of the list that the property names, or correct the property's `hlist`.

For more information, see [Creating a List Value](../03-endpoints/api-v2/editing-values.md#creating-a-list-value).

### v41 to v42: Replacing the cardinalities of a class

`PUT /v2/ontologies/cardinalities` answers `400 Bad Request` if the request leaves out a property
that resources of the class, or of one of its subclasses, use.
Before, the property was removed from the class although there were values for it.

Submit all properties that the class is to keep.
Leaving out a property that is not used in data still removes it, and so does submitting no properties
for a class without data.
See [the ontology documentation](../03-endpoints/api-v2/ontology-information.md#pre-update-checks).

### v41 to v42: A file belongs to one resource

DSP-API answers `400 Bad Request` when a request to create a resource, or to create or update a value,
names a file (`knora-api:fileValueHasFilename`) that belongs to another resource.
Before, several resources could name the same file.

- The filename must be exactly the `internalFilename` that the upload of the file returned; any other name is answered
  with `400 Bad Request`. A resource can keep a filename that it already has.
- A client that uses one file for several resources must upload it once for each of them.
- A client that deletes a resource and creates it again must upload its file again:
  a resource that is marked as deleted keeps its files. An erased one does not.
- A [project data import](../03-endpoints/api-v3/project-data-import.md#files) fails if its payload breaks one of these
  rules, and names every resource concerned. A project migration does not check them.
- Existing data does not change. Resources that already share a file keep it, and their values can be edited.

For more information, see [the documentation of file values](../03-endpoints/api-v2/editing-values.md#a-file-belongs-to-one-resource).

### v41 to v42: Erasing a resource erases the links to it

When a resource is erased, the links to it that are left in other resources are erased too, with all their versions:
links marked as deleted, and links of resources marked as deleted.
Older versions of the other resources are then returned without these links.
Links that are in use still prevent erasing.
See [Erasing a Resource from the Triplestore](../03-endpoints/api-v2/editing-resources.md#erasing-a-resource-from-the-triplestore).

Earlier versions left these links in the triplestore. To remove them, operators can run the action
[Remove links to erased resources](../03-endpoints/api-admin/maintenance.md#remove-links-to-erased-resources) once.

### v41 to v42: Stricter checks of values

DSP-API answers `400 Bad Request` to these requests:

- Creating or updating a color whose `knora-api:colorValueAsColor` is not a hexadecimal color code of three or six digits,
  such as `#ff3333`.
- Creating or updating an interval that starts or ends before 0, or ends before it starts.
- Creating or updating a file value whose file does not fit the type of the value.
- Updating a value with new permissions and content that is invalid or incomplete.
  To change only the permissions, send the value with its IRI, its type and `knora-api:hasPermissions`, and nothing else.
  Do not send the value back as it was read. For example, `knora-api:linkValueHasTarget` of a link and
  `knora-api:textValueAsHtml` of a text are not valid content in a request.
- Deleting or erasing the last value of a property that the resource class requires.
  Values that are marked as deleted do not count.
- Linking to a resource that is marked as deleted, with a link value or in a text, when a resource or a value is created or
  updated. Before, some of these requests were answered with `200 OK`: a new resource was stored with the link, but a new or
  changed value was not stored.

A [project data import](../03-endpoints/api-v3/project-data-import.md#import-validation) fails if its payload breaks one of
the first three rules. A project migration does not check them.

Existing data does not change. To change the comment of an existing value that breaks one of these rules, correct its content
as well. Its permissions can be changed without that.

A link that was there before its target was marked as deleted stays. As before, such a link value can be deleted, but not
changed, not even its comment or permissions. A text with such a link can still be edited as long as it keeps the link, but the
link cannot be added to another text.

The message says that a resource is marked as deleted if this is why DSP-API refuses one of these requests: linking to the
resource, using it in a region preview, changing its label, permissions or authorship, or deleting it again.

For more information, see [the documentation of values](../03-endpoints/api-v2/editing-values.md#creating-a-value).

### v41 to v42: Repositories older than knora-base v60

DSP-API no longer changes existing data at startup.
It only replaces the built-in ontologies, and it does so for repositories from `knora-base v60` on.
The v41 releases bring older repositories to `knora-base v60`.

If your repository is older, or if it has data but no version, DSP-API refuses to start and changes nothing.
Start the latest v41 release on it first, and wait until it is running.
Then upgrade to v42 or later.

To see the version of a repository, run this query on the triplestore:

```sparql
SELECT ?version WHERE {
  <http://www.knora.org/ontology/knora-base>
    <http://www.knora.org/ontology/knora-base#ontologyVersion> ?version .
}
```

The answer has the form `knora-base v60`. No result means that the repository has no version.

### v54 to v55: Removal of the project Active/Inactive concept

The project `status` field and the soft-delete endpoint `DELETE /admin/projects/iri/{iri}` are removed.
The endpoint only flipped `status` to `false`, which deleted nothing.

The `status` field no longer appears in the project create and update requests,
nor in the `Project`, `ProjectsGetResponse`, and `ProjectGetResponse` responses.
Remove `status` from any request payload that still sends it.

The v41 releases delete the orphaned `knora-admin:status` triples from existing projects
when they bring a repository to `knora-base v55` or later.
User and group status are not affected.
To erase a project, use the separate erase endpoint.

### v34 to v35: Removal of the admin project export/import endpoints

The following admin endpoints for project export and import have been removed:

- `GET /admin/projects/export`
- `POST /admin/projects/shortcode/{projectShortcode}/export`
- `POST /admin/projects/shortcode/{projectShortcode}/export-await`
- `POST /admin/projects/shortcode/{projectShortcode}/import`

Use the v3 project export/import API instead,
as described in the [project migration documentation](../03-endpoints/api-v3/project-migration.md).

## Deprecation Warnings

<!---
These items should be removed, once the feature has been removed from the codebase.
Then, only the migration guides should be kept.
--->

### Routes to be removed on 1 March 2027

The routes in this section are deprecated and will be removed on **1 March 2027**.
If you use one of them, please contact us via the [DaSCH Help Center](https://www.dasch.swiss/help-center).

#### History Events

The routes `GET /v2/resources/resourceHistoryEvents/{resourceIri}`
and `GET /v2/resources/projectHistoryEvents/{projectIri}` will be removed.

There is no replacement that returns events, but other routes give the dates of the changes:

- For a single resource, `GET /v2/resources/history/{resourceIri}` lists the versions of the resource with their dates
  and authors, as described
  [in the version history documentation](../03-endpoints/api-v2/reading-and-searching-resources.md#get-the-version-history-of-a-resource).
- For a project, `GET /v2/resources/info` with the project's IRI in the header `X-Knora-Accept-Project` lists the
  resources of the project with their dates and can be polled for changes, as described
  [in the resource listing documentation](../03-endpoints/api-v2/reading-and-searching-resources.md#listing-the-resources-of-a-project-with-their-dates).

#### IIIF Manifests

The route `GET /v2/resources/iiifmanifest/{resourceIri}` will be removed.
There is no replacement.

#### TEI/XML

The route `GET /v2/tei/{resourceIri}` will be removed.
There is no replacement.
A text with standoff markup can still be requested as XML, as described
[in the text markup documentation](../03-endpoints/api-v2/reading-and-searching-resources.md#requesting-text-markup-as-xml),
and be converted to TEI/XML outside of DSP-API.

#### Custom Standoff Mappings

The route `POST /v2/mapping` will be removed, so that no new custom mappings can be created.
There is no replacement.

Existing custom mappings keep working:
texts that use them can still be read, created and edited.
For new projects, use the [standard mapping](../03-endpoints/api-v2/text/standard-standoff.md).

#### Graph of Resources

The route `GET /v2/graph/{resourceIri}` will be removed.
There is no direct replacement.
To find the resources that a resource links to, or that link to it,
use [Gravsearch](../03-endpoints/api-v2/query-language.md).

#### Deactivating Groups

The routes `PUT /admin/groups/{groupIri}/status` and `DELETE /admin/groups/{groupIri}` will be removed.

To deactivate a group or to activate it again, use `PUT /admin/groups/{groupIri}` with the field `status`, as described
[in the groups documentation](../03-endpoints/api-admin/groups.md#update-group-information).
A deactivated group gives nobody any rights.
In contrast to the routes to be removed, this keeps the members in the group,
so they get their rights back when the group is activated again.

To take away the rights that a group gives to a single person, remove the person from the group with
`DELETE /admin/users/iri/{userIri}/group-memberships/{groupIri}`, as described
[in the users documentation](../03-endpoints/api-admin/users.md#users-group-membership-operations).

### `isSequenceOf` and `hasSequenceBounds`

With the introduction of the new `Segment` concept in DSP-API v30.11.0,
the previously existing properties `knora-base:isSequenceOf` and `knora-base:hasSequenceBounds`
have been deprecated and will be removed in a future version.

If you are creating a new ontology,
please do not use these properties anymore.
Instead, use the newly introduced Segment type.

More information on Segments can be found [in the knora-base ontology documentation](../02-dsp-ontologies/knora-base.md#segment).

### Updating DOAPs

For updating default object access permissions (DOAPs),
the general-purpose routes `PUT /admin/permissions/{permissionIri}/group`
and `PUT /admin/permissions/{permissionIri}/hasPermissions`
are deprecated and will no longer accept DOAPs in a future version.
For administrative permissions, both routes stay.

Instead, use `PUT /admin/permissions/doap/{permissionIri}`
as described [in the permission documentation](../03-endpoints/api-admin/permissions.md#updating-an-existing-default-object-access-permission).

### Retrieving List Node Information

For retrieving list or node infos, the route `/admin/lists/nodes/{listIri}`
is deprecated and will be removed in a future version.  
Instead, use `/admin/lists/{listIri}/info` 
as described [in the lists api documentation](../03-endpoints/api-admin/lists.md#get-list-info). 

### Authentication

All authentication methods other than the bearer token are deprecated.
This includes DSP-API and Sipi.
For more information, see the [Authentication](../03-endpoints/api-v2/authentication.md) page
and the [SIPI documentation](../06-sipi/sipi-and-dsp-api.md#authentication-of-users-with-sipi).

### `fileValueHasExternalUrl`

For still image file values, the property `knora-base:fileValueHasExternalUrl` is deprecated.
Instead, use `knora-base:stillImageFileValueExternalFileValue`.  
Additionally, this property should no longer be typed as a string literal,
but as a `xsd:anyURI` instead.

For more information, see [the api documentation](../03-endpoints/api-v2/editing-values.md#images-stored-in-an-external-iiif-server).

