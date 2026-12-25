# Projects Endpoint

| Scope           | Route                                                          | Operations | Explanation                                                                 |
| --------------- | -------------------------------------------------------------- | ---------- | --------------------------------------------------------------------------- |
| projects        | `/admin/projects`                                              | `GET`      | [get all projects](#get-all-projects)                                       |
| projects        | `/admin/projects`                                              | `POST`     | [create a project](#create-a-new-project)                                   |
| projects        | `/admin/projects/shortname/{shortname}`                        | `GET`      | [get a single project](#get-project-by-id)                                  |
| projects        | `/admin/projects/shortcode/{shortcode}`                        | `GET`      | [get a single project](#get-project-by-id)                                  |
| projects        | `/admin/projects/iri/{iri}`                                    | `GET`      | [get a single project](#get-project-by-id)                                  |
| projects        | `/admin/projects/iri/{iri}`                                    | `PUT`      | [update a project](#update-project-information)                             |
| projects        | `/admin/projects/iri/{iri}/AllData`                            | `GET`      | [get all data of a project](#get-all-data-of-a-project)                     |
| project members | `/admin/projects/shortname/{shortname}/members`                | `GET`      | [get all project members](#get-project-members-by-id)                       |
| project members | `/admin/projects/shortcode/{shortcode}/members`                | `GET`      | [get all project members](#get-project-members-by-id)                       |
| project members | `/admin/projects/iri/{iri}/members`                            | `GET`      | [get all project members](#get-project-members-by-id)                       |
| project members | `/admin/projects/shortname/{shortname}/admin-members`          | `GET`      | [get all project admins](#get-project-admins-by-id)                         |
| project members | `/admin/projects/shortcode/{shortcode}/admin-members`          | `GET`      | [get all project admins](#get-project-admins-by-id)                         |
| project members | `/admin/projects/iri/{iri}/admin-members`                      | `GET`      | [get all project admins](#get-project-admins-by-id)                         |
| keywords        | `/admin/projects/Keywords`                                     | `GET`      | [get all project keywords](#get-all-keywords)                               |
| keywords        | `/admin/projects/iri/{iri}/Keywords`                           | `GET`      | [get project keywords of a single project](#get-keywords-of-a-project)      |
| view settings   | `/admin/projects/shortname/{shortname}/RestrictedViewSettings` | `GET`      | [get restricted view settings for a project](#get-restricted-view-settings) |
| view settings   | `/admin/projects/shortcode/{shortcode}/RestrictedViewSettings` | `GET`      | [get restricted view settings for a project](#get-restricted-view-settings) |
| view settings   | `/admin/projects/iri/{iri}/RestrictedViewSettings`             | `GET`      | [get restricted view settings for a project](#get-restricted-view-settings) |
| view settings   | `/admin/projects/iri/{iri}/RestrictedViewSettings`             | `POST`     | [set restricted view settings for a project](#set-restricted-view-settings) |
| view settings   | `/admin/projects/shortcode/{shortcode}/RestrictedViewSettings` | `POST`     | [set restricted view settings for a project](#set-restricted-view-settings) |
| view settings   | `/admin/projects/iri/{iri}/RestrictedViewSettings`             | `DELETE`   | [clear restricted view settings](#clear-restricted-view-settings)           |
| view settings   | `/admin/projects/shortcode/{shortcode}/RestrictedViewSettings` | `DELETE`   | [clear restricted view settings](#clear-restricted-view-settings)           |
| descriptions    | `/admin/projects/iri/{iri}/resource-descriptions`              | `PUT`      | [switch resource descriptions](#switch-resource-descriptions)               |
| descriptions    | `/admin/projects/shortcode/{shortcode}/resource-descriptions`  | `PUT`      | [switch resource descriptions](#switch-resource-descriptions)               |

## Project Operations

### Get All Projects

Permissions: No permissions required

Request definition: `GET /admin/projects`

Description: Returns a list of all projects except built-in system ones.

Example request:

```bash
curl --request GET --url http://localhost:3333/admin/projects
```

Example response:

```jsonc
{
  "projects": [
    {
      "description": [
        {
          "value": "A demo project of a collection of images",
          "language": "en"
        }
      ],
      "id": "http://rdfh.ch/projects/00FF",
      "keywords": [
        "collection",
        "images"
      ],
      "logo": null,
      "longname": "Image Collection Demo",
      "ontologies": [
        "http://0.0.0.0:3333/ontology/00FF/images/v2"
      ],
      "selfjoin": false,
      "shortcode": "00FF",
      "shortname": "images"
    },
    {
      // ...
    }
  ]
}
```

### Create a New Project

Permissions: SystemAdmin

Request definition: `POST /admin/projects`

Description: Create a new project.

Required payload:

- `shortcode` (unique, 4-digits)
- `shortname` (unique, 3-20 characters long, can contain small and capital letters, numbers, special characters: `-`
and `_`, cannot start with number nor allowed special characters, should be in the form of a
[xsd:NCNAME](https://www.w3.org/TR/xmlschema11-2/#NCName) and URL safe)
- `description` (collection of descriptions as strings with language tag)
- `keywords` (collection of keywords)
- `selfjoin`

Optional payload:

- `id` (unique, custom DSP IRI, e.g. used for migrating a project from one server to another)
- `longname`
- `logo`


Example request:

```bash
curl --request POST \
  --url http://localhost:3333/admin/projects \
  --header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0' \
  --header 'Content-Type: application/json' \
  --data '{
    "shortname": "newproject",
    "shortcode": "3333",
    "longname": "project longname",
    "description": [
        {
            "value": "project description",
            "language": "en"
        }
    ],
    "keywords": [
        "test project"
    ],
    "logo": "/fu/bar/baz.jpg",
    "selfjoin": false
}'
```

Example response:

```jsonc
{
    "project": {
        "description": [
            {
                "value": "project description",
                "language": "en"
            }
        ],
        "id": "http://rdfh.ch/projects/3333",
        "keywords": [
            "test project"
        ],
        "logo": "/fu/bar/baz.jpg",
        "longname": "project longname",
        "ontologies": [],
        "selfjoin": false,
        "shortcode": "3333",
        "shortname": "newproject"
    }
}
```

Errors:

- `400 Bad Request` if the project already exists or any of the provided properties is invalid.
- `401 Unauthorized` if authorization failed.

### Default set of RestrictedViewSize

Starting from DSP 2023.10.02 release, the creation of new project will also set the `RestrictedViewSize` to default
value, which is: `!512,512`. It is possible to change the value using [dedicated routes](#set-restricted-view-settings).

#### Default set of permissions for a new project

When a new project is created, following default permissions are added to its admins and members:

- ProjectAdmin group receives an administrative permission to do all project level operations 
  and to create resources within the new project. 
  This administrative permission is retrievable through its IRI:
  `http://rdfh.ch/permissions/[projectShortcode]/defaultApForAdmin`

- ProjectAdmin group also gets a default object access permission to change rights 
  (which includes delete, modify, view, and restricted view permissions) of any entity that belongs to the project. 
  This default object access permission is retrievable through its IRI: 
  `http://rdfh.ch/permissions/[projectShortcode]/defaultDoapForAdmin`

- ProjectMember group receives an administrative permission to create resources within the new project. 
  This administrative permission is retrievable through its IRI:
  `http://rdfh.ch/permissions/[projectShortcode]/defaultApForMember`

- ProjectMember group also gets a default object access permission to delete 
  (which includes modify, view and restricted view permissions) of any entity that belongs to the project. 
  This default object access permission is retrievable through its IRI: 
  `http://rdfh.ch/permissions/[projectShortcode]/defaultDoapForMember`


### Get Project by ID

The ID can be shortcode, shortname or IRI.

Permissions: No permissions required

Request definition:

- `GET /admin/projects/shortcode/{shortcode}`
- `GET /admin/projects/shortname/{shortname}`
- `GET /admin/projects/iri/{iri}`

Description: Returns a single project identified by shortcode, shortname or IRI.

Example request:

```bash
curl --request GET --url http://localhost:3333/admin/projects/shortcode/0001
```

```bash
curl --request GET --url http://localhost:3333/admin/projects/shortname/anything
```

```bash
curl --request GET --url \
    http://localhost:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001
```

Example response:

```jsonc
{
  "project": {
    "description": [
      {
        "value": "Anything Project"
      }
    ],
    "id": "http://rdfh.ch/projects/0001",
    "keywords": [
      "arbitrary test data",
      "things"
    ],
    "logo": null,
    "longname": "Anything Project",
    "ontologies": [
      "http://0.0.0.0:3333/ontology/0001/something/v2",
      "http://0.0.0.0:3333/ontology/0001/freetest/v2",
      "http://0.0.0.0:3333/ontology/0001/minimal/v2",
      "http://0.0.0.0:3333/ontology/0001/anything/v2"
    ],
    "selfjoin": false,
    "shortcode": "0001",
    "shortname": "anything"
  }
}
```

Errors:

- `400 Bad Request` if the provided ID is not valid.
- `404 Not Found` if no project with the provided ID is found.

NB:

- IRI must be URL-encoded.


### Update Project Information

Permissions: SystemAdmin / ProjectAdmin

Request definition: `PUT /admin/projects/iri/{iri}`

Description: Update a project identified by its IRI.

Payload: The following properties can be changed:

- `longname`
- `description`
- `keywords`
- `logo`
- `selfjoin`

Example request:

```bash
curl --request PUT \
  --url http://localhost:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001 \
  --header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0' \
  --header 'Content-Type: application/json' \
  --data '{
  "longname": "other longname"
}'
```

Example response:

```jsonc
{
  "project": {
    "description": [
      {
        "value": "Anything Project"
      }
    ],
    "id": "http://rdfh.ch/projects/0001",
    "keywords": [
      "arbitrary test data",
      "things"
    ],
    "logo": null,
    "longname": "other longname",
    "ontologies": [
      "http://api.knora.org/ontology/0001/something/v2",
      "http://api.knora.org/ontology/0001/freetest/v2",
      "http://api.knora.org/ontology/0001/minimal/v2",
      "http://api.knora.org/ontology/0001/anything/v2"
    ],
    "selfjoin": false,
    "shortcode": "0001",
    "shortname": "anything"
  }
}
```

Errors:

- `400 Bad Request`
    - if the provided IRI is not valid.
    - if the provided payload is not valid.
- `403 Forbidden` if no project with the provided IRI is found, or the user is not a system or project admin.


### Get all Data of a Project

Permissions: ProjectAdmin / SystemAdmin

Request definition: `POST /admin/projects/iri/{iri}/AllData`

Description: Gets all data of a project as a TriG file (ontologies, resource data, admin data, and permissions).

Example request:

```bash
curl --request GET \
  --url http://localhost:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F00FF/AllData \
  --header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Example response:

```trig
@prefix images: <http://www.knora.org/ontology/00FF/images#> .
@prefix knora-admin: <http://www.knora.org/ontology/knora-admin#> .
@prefix knora-base: <http://www.knora.org/ontology/knora-base#> .
@prefix owl: <http://www.w3.org/2002/07/owl#> .
@prefix rdf: <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix rdfs: <http://www.w3.org/2000/01/rdf-schema#> .
@prefix salsah-gui: <http://www.knora.org/ontology/salsah-gui#> .
@prefix standoff: <http://www.knora.org/ontology/standoff#> .
@prefix xml: <http://www.w3.org/XML/1998/namespace> .
@prefix xsd: <http://www.w3.org/2001/XMLSchema#> .

<http://www.knora.org/ontology/00FF/images> {
    <http://www.knora.org/ontology/00FF/images>
            rdf:type                      owl:Ontology ;
            rdfs:label                    "The images demo ontology" ;
            knora-base:attachedToProject  <http://rdfh.ch/projects/00FF> ;
            knora-base:lastModificationDate  "2012-12-12T12:12:12.12Z"^^xsd:dateTime .
    images:lastname  rdf:type        owl:ObjectProperty ;
            rdfs:comment             "Nachname einer Person"@de ;
            rdfs:comment             "Last name of a person"@en ;
            rdfs:label               "Name"@de ;
            rdfs:subPropertyOf       knora-base:hasValue ;
            knora-base:objectClassConstraint  knora-base:TextValue ;
            knora-base:subjectClassConstraint  images:person ;
            salsah-gui:guiAttribute  "size=32" ;
            salsah-gui:guiAttribute  "maxlength=32" ;
            salsah-gui:guiElement    salsah-gui:SimpleText .
    # ...
}

<http://www.knora.org/data/00FF/images> {
    <http://rdfh.ch/00FF/0cb8286054d5>
            rdf:type                      images:bild ;
            rdfs:label                    "1 Alpinismus" ;
            images:bearbeiter             <http://rdfh.ch/00FF/0cb8286054d5/values/0b80b43aee0f04> ;
            images:titel                  <http://rdfh.ch/00FF/0cb8286054d5/values/cea90774ee0f04> ;
            images:urheber                <http://rdfh.ch/00FF/df1260ad43d5> ;
            images:urheberValue           <http://rdfh.ch/00FF/0cb8286054d5/values/e346ff38-6b03-4a27-a11b-b0818a2e5ee3> ;
            knora-base:attachedToProject  <http://rdfh.ch/projects/00FF> ;
            knora-base:attachedToUser     <http://rdfh.ch/users/c266a56709> ;
            knora-base:creationDate       "2016-03-02T15:05:57Z"^^xsd:dateTime ;
            knora-base:hasPermissions     "CR knora-admin:ProjectMember,knora-admin:Creator|V knora-admin:KnownUser|RV knora-admin:UnknownUser" ;
            knora-base:hasStillImageFileValue  <http://rdfh.ch/00FF/0cb8286054d5/values/c66133bf942f01> ;
            knora-base:isDeleted          false .
    # ...
}

<http://www.knora.org/data/admin> {
  # ...
}

<http://www.knora.org/data/permissions> {
  # ...
}
```

## Project Member Operations

### Get Project Members by ID

Permissions: SystemAdmin / ProjectAdmin

Request definition: 

- `GET /admin/projects/shortcode/{shortcode}/members`
- `GET /admin/projects/shortname/{shortname}/members`
- `GET /admin/projects/iri/{iri}/members`

Description: returns all members part of a project identified through iri, shortname or shortcode

Example request:

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortcode/0001/members' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortname/anything/members' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/members'
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Example response:

```jsonc
{
    "members": [
        {
            "email": "anything.user01@example.org",
            "familyName": "UserFamilyName",
            "givenName": "UserGivenName",
            "groups": [],
            "id": "http://rdfh.ch/users/BhkfBc3hTeS_IDo-JgXRbQ",
            "lang": "de",
            "password": null,
            "permissions": {
                "administrativePermissionsPerProject": {
                    "http://rdfh.ch/projects/0001": [
                        {
                            "additionalInformation": null,
                            "name": "ProjectResourceCreateAllPermission",
                            "permissionCode": null
                        }
                    ]
                },
                "groupsPerProject": {
                    "http://rdfh.ch/projects/0001": [
                        "http://www.knora.org/ontology/knora-admin#ProjectMember"
                    ]
                }
            },
            "projects": [
                {
                    "description": [
                        {
                            "value": "Anything Project"
                        }
                    ],
                    "id": "http://rdfh.ch/projects/0001",
                    "keywords": [
                        "arbitrary test data",
                        "things"
                    ],
                    "logo": null,
                    "longname": "Anything Project",
                    "ontologies": [
                        "http://0.0.0.0:3333/ontology/0001/something/v2",
                        "http://0.0.0.0:3333/ontology/0001/anything/v2"
                    ],
                    "selfjoin": false,
                    "shortcode": "0001",
                    "shortname": "anything"
                }
            ],
            "sessionId": null,
            "status": true,
            "systemAdmin": false,
            "token": null,
            "username": "anything.user01"
        }
    ]
}
```

Errors:

- `400 Bad Request` if the provided ID is not valid.
- `403 Forbidden` if no project with the provided ID is found, or the user is not a system or project admin.

NB:

- IRI must be URL-encoded.

### Get Project Admins by ID

Permissions: SystemAdmin / ProjectAdmin

Request definition: 

- `GET /admin/projects/shortcode/{shortcode}/admin-members`
- `GET /admin/projects/shortname/{shortname}/admin-members`
- `GET /admin/projects/iri/{iri}/admin-members`

Description: returns all admin members part of a project identified through iri, shortname or shortcode

Example request:

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortcode/0001/admin-members' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortname/anything/admin-members' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/admin-members'
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Example response:

```jsonc
{
    "members": [
        {
            "email": "anything.admin@example.org",
            "familyName": "Admin",
            "givenName": "Anything",
            "groups": [],
            "id": "http://rdfh.ch/users/AnythingAdminUser",
            "lang": "de",
            "password": null,
            "permissions": {
                "administrativePermissionsPerProject": {
                    "http://rdfh.ch/projects/0001": [
                        {
                            "additionalInformation": null,
                            "name": "ProjectResourceCreateAllPermission",
                            "permissionCode": null
                        },
                        {
                            "additionalInformation": null,
                            "name": "ProjectAdminAllPermission",
                            "permissionCode": null
                        }
                    ]
                },
                "groupsPerProject": {
                    "http://rdfh.ch/projects/0001": [
                        "http://www.knora.org/ontology/knora-admin#ProjectMember",
                        "http://www.knora.org/ontology/knora-admin#ProjectAdmin"
                    ]
                }
            },
            "projects": [
                {
                    "description": [
                        {
                            "value": "Anything Project"
                        }
                    ],
                    "id": "http://rdfh.ch/projects/0001",
                    "keywords": [
                        "arbitrary test data",
                        "things"
                    ],
                    "logo": null,
                    "longname": "Anything Project",
                    "ontologies": [
                        "http://0.0.0.0:3333/ontology/0001/something/v2",
                        "http://0.0.0.0:3333/ontology/0001/freetest/v2",
                        "http://0.0.0.0:3333/ontology/0001/minimal/v2",
                        "http://0.0.0.0:3333/ontology/0001/anything/v2"
                    ],
                    "selfjoin": false,
                    "shortcode": "0001",
                    "shortname": "anything"
                }
            ],
            "sessionId": null,
            "status": true,
            "systemAdmin": false,
            "token": null,
            "username": "anything.admin"
        }
    ]
}

```

Errors:

- `400 Bad Request` if the provided ID is not valid.
- `403 Forbidden` if no project with the provided ID is found, or the user is not a system or project admin.

NB:

- IRI must be URL-encoded.

## Other Project Operations

### Get all Keywords

Permissions: No permissions required

Request definition: `GET /admin/projects/Keywords`

Description: returns keywords of all projects as a list

Example request:

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/Keywords'
```

Example response:

```jsonc
{
    "keywords": [
        "Annotation",
        "Arabe",
        "Arabic",
        "Arabisch",
        "Audio",
        "Basel",
        "Basler Frühdrucke",
        "Bilder",
        "Bilderfolgen",
        "Contectualisation of images",
        "Cyrillic",
        "Cyrillique",
        "Data and Service Center for the Humanities (DaSCH)",
        "Grec",
        "Greek",
        "Griechisch",
        "Hebrew",
        "Hebräisch",
        "Hieroglyphen",
        "Hébreu",
        "Inkunabel",
        "Japanese",
        "Japanisch",
        "Japonais",
        "Keilschrift",
        "Kunsthistorisches Seminar Universität Basel",
        "Kyrillisch",
        "Late Middle Ages",
        "Letterpress Printing",
        "Markup",
        "Narrenschiff",
        "Objekte",
        "Sebastian Brant",
        "Sonderzeichen",
        "Texteigenschaften",
        "Textquellen",
        "Wiegendrucke",
        "XML",
        "arbitrary test data",
        "asdf",
        "audio",
        "caractères spéciaux",
        "collection",
        "cuneiform",
        "cunéiforme",
        "early print",
        "hieroglyphs",
        "hiéroglyphes",
        "images",
        "incunabula",
        "objects",
        "objets",
        "propriétés de texte",
        "ship of fools",
        "sources",
        "special characters",
        "textual properties",
        "textual sources",
        "things"
    ]
}
```


### Get Keywords of a Project

Permissions: No permissions required

Request definition:

- `GET /admin/projects/iri/{iri}/Keywords`

Description: returns the keywords of a single project

Example request:

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/Keywords'
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Example response:

```jsonc
{
    "keywords": [
        "arbitrary test data",
        "things"
    ]
}

```

### Get Restricted View Settings

Permissions: No permissions required

Request definition:

- `GET /admin/projects/shortcode/{shortcode}/RestrictedViewSettings`
- `GET /admin/projects/shortname/{shortname}/RestrictedViewSettings`
- `GET /admin/projects/iri/{iri}/RestrictedViewSettings`

Description: returns the project's effective restricted view settings.

A project need not store a setting of its own. When it does not, the response carries the platform default
`!128,128` and `isDefault` is `true`.

Example request:

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortcode/0001/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/shortname/anything/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

```bash
curl --request GET 'http://0.0.0.0:3333/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Example response:

```jsonc
{
    "settings": {
        "size": "!512,512",
        "watermark": false
    },
    "isDefault": false
}
```

### Set Restricted View Settings

Set how all still image resources of a projects should be displayed when viewed as restricted. 
This can be either a size restriction or a watermark. 

For that, we support two of the [IIIF size](https://iiif.io/api/image/3.0/#42-size) forms:

- `!d,d` The returned image is scaled so that the width and height of the returned image are not greater than d, 
  while maintaining the aspect ratio.
- `pct:n` The width and height of the returned image is scaled to n percent 
  of the width and height of the original image. 1<= n <= 99. `pct:100` is rejected: it is a restriction
  that restricts nothing.


If the watermark is set to `true`, the returned image will be watermarked, otherwise the default size `!128,128` is set.
It is only possible to set either the size or the watermark, not both at the same time.

Permissions: ProjectAdmin/SystemAdmin

Request definition:

- `POST /admin/projects/iri/{iri}/RestrictedViewSettings`
- `POST /admin/projects/shortcode/{shortcode}/RestrictedViewSettings`

Description: Set the project's restricted view

The endpoint accepts either a size or a watermark but not both.

Size:

```json
{ "size": "!512,512" }
```

Watermark:

```json
{ "watermark": true }
```

Examples :

Request:

```bash
curl --request POST 'http://0.0.0.0:5555/admin/projects/iri/http%3A%2F%2Frdfh.ch%2Fprojects%2F0001/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0' \
--data '{"size": "!512,512"}
```

Response:

```json
{ "settings": { "size": "!512,512", "watermark": false }, "isDefault": false }
```

Request:

```bash
curl --request POST 'http://0.0.0.0:5555/admin/projects/shortcode/0001/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0' \
--data '{"watermark": true}'
```

Response:

```json
{ "settings": { "watermark": true }, "isDefault": false }
```

Operates on the following mutually exclusive properties:

- `knora-admin:projectRestrictedViewSize`: the IIIF size value
- `knora-admin:projectRestrictedViewWatermark`: whether images of a project should be protected with a watermark.

### Clear Restricted View Settings

Removes the project's own restricted view setting, so the project inherits the platform default `!128,128`
again. The effective restriction is unchanged for a project that stored exactly the default.

Permissions: ProjectAdmin/SystemAdmin

Request definition:

- `DELETE /admin/projects/iri/{iri}/RestrictedViewSettings`
- `DELETE /admin/projects/shortcode/{shortcode}/RestrictedViewSettings`

Example request:

```bash
curl --request DELETE 'http://0.0.0.0:5555/admin/projects/shortcode/0001/RestrictedViewSettings' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0'
```

Response:

```json
{ "settings": { "size": "!128,128", "watermark": false }, "isDefault": true }
```

Note: Restricted view settings only take effect, if a user has "Restricted View" permission on an image.

### Switch Resource Descriptions

Switches resource descriptions (`knora-base:hasDescription`) on or off for a project. The setting tells clients
whether to offer adding a description to the project's resources; it gates nothing in the API, where descriptions
can be written and read in every project. Every project returns it as `resourceDescriptionsEnabled`. A project
created through the API starts with it on; a project that has never been switched starts off.

Permissions: SystemAdmin

Request definition:

- `PUT /admin/projects/iri/{iri}/resource-descriptions`
- `PUT /admin/projects/shortcode/{shortcode}/resource-descriptions`

Example request:

```bash
curl --request PUT 'http://0.0.0.0:3333/admin/projects/shortcode/0001/resource-descriptions' \
--header 'Authorization: Basic cm9vdEBleGFtcGxlLmNvbTp0ZXN0' \
--header 'Content-Type: application/json' \
--data-raw '{"enabled": true}'
```

The response is the project, as for [Get Project by ID](#get-project-by-id), with `resourceDescriptionsEnabled`
showing the new value.
