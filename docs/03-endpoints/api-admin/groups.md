# Groups Endpoint

## Endpoint Overview

**Group Operations:**

- `GET: /admin/groups` : return all groups
- `GET: /admin/groups/<groupIri>` : return single group identified by [IRI]
- `POST: /admin/groups` : create a new group
- `PUT: /admin/groups/<groupIri>` : update groups's basic information
- `PUT: /admin/groups/<groupIri>/status` : **deprecated**, update group's status
- `DELETE: /admin/groups/<groupIri>` : **deprecated**, delete group (set status to false)

**Member Operations:**

- `GET: /admin/groups/<groupIri>/members` : return all group members

## Group Operations

A group whose `status` is `false` is deactivated. It gives its members no rights,
neither through administrative permissions nor on resources and values.

### Create Group

- Required permission: SystemAdmin / ProjectAdmin (of the project in the request)
- Required information: name (unique inside project), project IRI
- Optional information: group descriptions
- Returns information about the newly created group
- POST: `/admin/groups`
- BODY:

```json
    {
  "name": "NewGroup",
  "descriptions": [
    {
      "value": "NewGroupDescription",
      "language": "en"
    },
    {
      "value": "NeueGruppenBeschreibung",
      "language": "de"
    }
  ],
  "project": "http://rdfh.ch/projects/00FF",
  "status": true,
  "selfjoin": false
}
```

Additionally, each group can have an optional custom IRI (of @ref:[Knora IRI](../api-v2/knora-iris.md#iris-for-data)
form)
specified by the `id` in the request body as below:

```json
    {
  "id": "http://rdfh.ch/groups/00FF/a95UWs71KUklnFOe1rcw1w",
  "name": "GroupWithCustomIRI",
  "descriptions": [
    {
      "value": "A new group with a custom IRI",
      "language": "en"
    }
  ],
  "project": "http://rdfh.ch/projects/00FF",
  "status": true,
  "selfjoin": false
}
```

### Update group information

- Required permission: SystemAdmin / ProjectAdmin (of the group's project)
- Changeable information: `name`, `descriptions`, `status`, `selfjoin`
- Remark: Setting `status` to `false` deactivates the group. Its members stay in the group, but it gives them no rights.
  Setting `status` to `true` activates the group again and gives its members their rights back.
- TypeScript Docs: groupFormats - ChangeGroupApiRequestADM
- PUT: `/admin/groups/<groupIri>`
- BODY:

```json
{
  "name": "UpdatedGroupName",
  "descriptions": [
    {
      "value": "UpdatedGroupDescription",
      "language": "en"
    }
  ],
  "status": true,
  "selfjoin": false
}
```

### Change Group Status

!!! warning
    This route is deprecated and will be removed on **1 March 2027**.
    See [the migration guide](../../10-migration-guides/index.md#deactivating-groups).

- Required permission: SystemAdmin / ProjectAdmin (of the group's project)
- Changeable information: `status`
- Remark: Deleting a group, removes all members from the group.
- PUT: `/admin/groups/<groupIri>/status`
- BODY:

```json
{
  "status": false
}
```

### Delete Group

!!! warning
    This route is deprecated and will be removed on **1 March 2027**.
    See [the migration guide](../../10-migration-guides/index.md#deactivating-groups).

- Required permission: SystemAdmin / ProjectAdmin (of the group's project)
- Remark: The same as changing the groups `status` to
  `false`. To un-delete, set `status` to `true`.
- DELETE: `/admin/groups/<groupIri>`

Example Group Information stored in admin named graph: :

```turtle
<http://rdfh.ch/groups/[shortcode]/[UUID]>
     rdf:type knora-admin:UserGroup ;
     knora-admin:groupName "Name of the group" ;
     knora-admin:groupDescriptions "A description of the group"@en ;
     knora-admin:belongsToProject <http://rdfh.ch/projects/[UUID]> ;
     knora-admin:status "true"^^xsd:boolean ;
     knora-admin:hasSelfJoinEnabled "false"^^xsd:boolean .
```

## Member Operations

### Get Group Members

- Returns all group members
- Required permission: SystemAdmin / ProjectAdmin (of the group's project)
- GET: `/admin/groups/<groupIri>/members`
