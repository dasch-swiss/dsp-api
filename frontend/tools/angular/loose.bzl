"""Libraries compiled without the strict family of flags.

A closed list: `vre_library` forces `strict`, `noImplicitOverride`,
`noPropertyAccessFromIndexSignature`, `noImplicitReturns` and `strictTemplates` on for every other
library, whatever its own tsconfig says, and turns them off for these. Each entry maps a
library's package to the Linear issue that removes it from this list.
"""

LOOSE_LIBRARIES = {
    "//frontend/libs/vre/pages/ontology/list": "DEV-7798",
    "//frontend/libs/vre/pages/ontology/ontology": "DEV-7799",
    "//frontend/libs/vre/pages/project/project": "DEV-7797",
    "//frontend/libs/vre/resource-editor/resource-editor": "DEV-7796",
}
