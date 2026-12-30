# Lists Endpoint

## Endpoint Overview

**List Item Operations:**

- `GET: /admin/lists[?projectIri=<projectIri>]` : return all lists optionally filtered by project
- `GET: /admin/lists/<listItemIri>` : return complete list with all children if IRI of the list (i.e. root node) is given.
  If IRI of the child node is given, return the node with its immediate children
- `GET: /admin/lists/nodes/<nodeIri>` : **deprecated**, use `/admin/lists/<listIri>/info` instead
- `GET: /admin/lists/<listIri>/info` : return list basic information (without children)
- `GET: /admin/lists/candelete/<listItemIri>` : check if list or its node is unused and can be deleted


- `POST: /admin/lists` : create new list
- `POST: /admin/lists/<parentNodeIri>` : create new child node under the supplied parent node IRI

- `PUT: /admin/lists/<listItemIri>` : update node information (root or child)
- `PUT: /admin/lists/<listItemIri>/name` : update the name of the node (root or child)
- `PUT: /admin/lists/<listItemIri>/labels` : update labels of the node (root or child)
- `PUT: /admin/lists/<listItemIri>/comments` : update comments of the node (root or child)
- `PUT: /admin/lists/<nodeIri>/position` : update position of a child node among its siblings,
  or move it to another parent node in the same list

- `DELETE: /admin/lists/<listItemIri>` : delete a list (i.e. root node) or a child node
  with all levels below it, if not used
- `DELETE: /admin/lists/comments/<nodeIri>` : delete comments of a node (child only)

## List Item Operations

### Get lists

- Required permission: none
- Return all lists optionally filtered by project
- GET: `/admin/lists[?projectIri=<projectIri>]`

### Get list

- Required permission: none
- Return complete `list` (or `node`) including basic information of the list (or child node), 
  `listinfo` (or `nodeinfo`), and all its children
- GET: `/admin/lists/<listIri>`

### Get list info

- Required permission: none
- Return list (or node) basic information, `listinfo` (or `nodeinfo`), without its children
- GET: `/admin/lists/<listIri>/info`

### Check if list node is unused and can be deleted

- Required permission: none
- GET: `/admin/lists/candelete/<listItemIri>`
- Return simple JSON that confirms if the list node can be deleted

```json
{
    "canDeleteList": true,
    "listIri": "http://rdfh.ch/lists/0801/xxx"
}
```

A list or a child node can be deleted only if neither it nor a node on any level below it is used,
by a value (deleted values included) or by a property that names it in its `salsah-gui:guiAttribute`.
Deleting it follows the same rule.

### Create new list

- Required permission: SystemAdmin / ProjectAdmin of the project given by `projectIri`; an unknown
  `projectIri` answers 403
- Required fields: `projectIri`, `labels`, `comments`
- POST: `/admin/lists`
- BODY:

```json
    {
        "projectIri": "someprojectiri",
        "labels": [{ "value": "New list", "language": "en"}],
        "comments": []
    } 
```

Additionally, each list can have an optional custom IRI (of [Knora IRI](../api-v2/knora-iris.md#iris-for-data) form)
specified by the `id` in the request body as below:

```json
  {
    "id": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
    "projectIri": "http://rdfh.ch/projects/0001",
    "name": "a new list",
    "labels": [{ "value": "New list with IRI", "language": "en"}],
    "comments": [{ "value": "New comment", "language": "en"}]
  }
```

The response will contain the basic information of the list, `listinfo` and an empty list of its children, as below:

```json
{
    "list": {
        "children": [],
        "listinfo": {
            "comments": [{ "value": "New comment", "language": "en"}],
            "id": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
            "isRootNode": true,
            "labels": [
                {
                    "value": "New list with IRI",
                    "language": "en"
                }
            ],
            "name": "a new list",
            "projectIri": "http://rdfh.ch/projects/0001"
        }
    }
}
```

### Create new child node

- Required permission: SystemAdmin / ProjectAdmin of the parent node's project
- Required fields: `parentNodeIri`, `projectIri`, `labels`,
- `projectIri` must be the parent node's project; otherwise the request answers 400.
- Appends a new child node under the supplied nodeIri. If the supplied nodeIri
  is the listIri, then a new child node is appended to the top level. If a position is given
  for the new child node, the node will be created and inserted in the specified position, otherwise
  the node is appended to the end of parent's children.
- POST: `/admin/lists/<parentNodeIri>`
- BODY:

```json
     {   
         "parentNodeIri": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
         "projectIri": "http://rdfh.ch/projects/0001",
         "name": "a child",
         "labels": [{ "value": "New List Node", "language": "en"}]
    }
```

Additionally, each child node can have an optional custom IRI (of [Knora IRI](../api-v2/knora-iris.md#iris-for-data)
form) specified by the `id` in the request body as below:

```json
{    "id": "http://rdfh.ch/lists/0001/8u37MxBVMbX3XQ8-d31x6w",
     "parentNodeIri": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
     "projectIri": "http://rdfh.ch/projects/0001",
     "name": "a child",
     "labels": [{ "value": "New List Node", "language": "en"}]
}
```

The response will contain the basic information of the node, `nodeinfo`, as below:

```json
{
    "nodeinfo": {
        "comments": [],
        "hasRootNode": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
        "id": "http://rdfh.ch/lists/0001/8u37MxBVMbX3XQ8-d31x6w",
        "labels": [
            {
                "value": "New List Node",
                "language": "en"
            }
        ],
        "name": "a new child",
        "position": 1
    }
}
```

The new node can be created and inserted in a specific position which must be given in the payload as shown below.
If necessary, according to the given position, the sibling nodes will be shifted. 
Note that `position` cannot have a value higher than the number of existing children.

```json
{   "parentNodeIri": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
    "projectIri": "http://rdfh.ch/projects/0001",
    "name": "Inserted new child",
    "position": 0,
    "labels": [{ "value": "New List Node", "language": "en"}]
}
```

In case the new node should be appended to the list of current children, either `position: -1` must be given in the
payload or the `position` parameter must be left out of the payload.

### Update list's or node's information

The basic information of a list (or node) such as its labels, comments, name, or all of them can be updated. 
The parameters that must be updated together with the new value must be given in the JSON body of the request 
together with the IRI of the list and the IRI of the project it belongs to. 

- Required permission: SystemAdmin / ProjectAdmin of the list's project
- Required fields: `listIri`, `projectIri`
- `projectIri` must be the list's project; otherwise the request answers 400.
- Update list information
- PUT: `/admin/lists/<listIri>`
- BODY:

```json
{
    "listIri": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
    "projectIri": "http://rdfh.ch/projects/0001",
    "name": "new name for the list",
    "labels": [{ "value": "a new label for the list", "language": "en"}],
    "comments": [{ "value": "a new comment for the list", "language": "en"}]
}
```

The response will contain the basic information of the list, `listinfo` (or `nodeinfo`), without its children, as below:

```json
{
    "listinfo": {
        "comments": [
            {
                "value": "a new comment for the list",
                "language": "en"
            }
        ],
        "id": "http://rdfh.ch/lists/0001/yWQEGXl53Z4C4DYJ-S2c5A",
        "isRootNode": true,
        "labels": [
            {
                "value": "a new label for the list",
                "language": "en"
            }
        ],
        "name": "new name for the list",
        "projectIri": "http://rdfh.ch/projects/0001"
    }
}
```

If only name of the list must be updated, it can be given as below in the body of the request:

```json
{
    "listIri": "listIri",
    "projectIri": "someprojectiri",
    "name": "another name"
}
```

Alternatively, basic information `name`, `labels`, or `comments` of the root node (i.e. list) 
can be updated individually as explained below.

### Update list or node's name

- Required permission: SystemAdmin / ProjectAdmin of the node's project
- Update name of the list (i.e. root node) or a child node whose IRI is specified by `<listItemIri>`.
- PUT: `/admin/lists/<listItemIri>/name`
- BODY: The new name of the node must be given in the body of the request as shown below:

```json
{
    "name": "a new name"
}
```

There is no need to specify the project IRI because it is automatically extracted using the given `<listItemIRI>`.

### Update list or node's labels

- Required permission: SystemAdmin / ProjectAdmin of the node's project
- Update labels of the list (i.e. root node) or a child node whose IRI is specified by `<listItemIri>`.
- PUT: `/admin/lists/<listItemIri>/labels`
- BODY: The new set of labels of the node must be given in the body of the request as shown below:

```json
{
    "labels": [{"language": "se", "value": "nya märkningen"}]
}
```

There is no need to specify the project IRI because it is automatically extracted using the given `<listItemIRI>`.

### Update list or node's comments

- Required permission: SystemAdmin / ProjectAdmin of the node's project
- Update comments of the list (i.e. root node) or a child node whose IRI is specified by `<listItemIri>`.
- PUT: `/admin/lists/<listItemIri>/labels`
- BODY: The new set of comments of the node must be given in the body of the request as shown below:

```json
{
    "comments": [{"language": "se", "value": "nya kommentarer"}]
}
```

There is no need to specify the project IRI because it is automatically extracted using the given `<listItemIRI>`.

### Repositioning a child node

An existing child node can be repositioned among its siblings, or moved to another parent node in the same list.
The IRI of the parent node and the new position must be given in the request body.

#### Within the current parent node

Suppose a parent node `parentNode1` has five children in positions 0-4. To change the position of its child node
`childNode4` from its original position 3 to position 1, the request body is:

```json
   {
      "parentNodeIri": "<parentNode1-IRI>",
      "position": 1
  }
```

Then the node `childNode4` will be put in position 1, and its siblings will be shifted accordingly. The new position given
in the request body cannot be the same as the child node's original position. If `position: -1` is given, the node will
be moved to the end of the children list, and its siblings will be shifted to the left. The maximum permitted position is
the number of children minus one, i.e. in this example 4.

#### To another parent node

To move `childNode4` to another parent node `parentNode2`, give the IRI of the new parent node. It can be the root node or
any other node of the same list, except the node itself and the nodes below it:

```json
   {
      "parentNodeIri": "<parentNode2-IRI>",
      "position": 3
  }
```

The node is moved together with all nodes below it. Its old siblings after it are shifted to the left, unless another one
has the same position as the node. Its new siblings from the given position on are shifted to the right.

The maximum permitted position is the number of children of the new parent node: if `parentNode2` has 3 children in
positions 0-2, `childNode4` can be put in position 0-3. If `position: -1` is given, the node is put behind all children of
the new parent node.

The request answers 400, and nothing is changed, if the new parent node

- is the node itself or a node on any level below it,
- belongs to another list, in the same project or in another one,
- does not exist.

#### Permission and response

Values less than -1 are not permitted for parameter `position`.

- Required permission: SystemAdmin / ProjectAdmin of the node's project
- Response: returns the given parent node with all its children.
- Put `/admin/lists/<nodeIri>/position`

### Delete a list or a node

An entire list (i.e. root node) or a single node of it can be deleted, if not in use. Before the deletion, the data and
the ontologies are checked for any usage of the list or node and of the nodes on all levels below it. If one of them is in
use, the request answers 400 and nothing is deleted. Otherwise, the list or node is deleted with all levels below it.

Once a single node is deleted, the remaining children of its parent node are shifted with respect to the position of the
deleted node.

- Required permission: SystemAdmin / ProjectAdmin of the node's project
- Response:
    - If the IRI of the list (i.e. root node) is given, the `iri` of the deleted list with a flag `deleted: true` is returned.
    - If the IRI of a child node is given, the updated parent node is returned.

- Delete `/admin/lists/<listItemIri>`

### Delete child node comments

Performing a DELETE request to route `/admin/lists/comments/<nodeIri>` deletes the comments of that node.

- Required permission: SystemAdmin / ProjectAdmin of the node's project

As a response sipmle JSON is returned:

```json
{
    "commentsDeleted": true,
    "nodeIri": "http://rdfh.ch/lists/0801/xxx"
}
```
