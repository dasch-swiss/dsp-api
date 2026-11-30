---
title: "Permissions rehaul"
date: 2026-11-10
author: "Raitis Veinbahs"
status: draft
repositories: []
linear_project: Permissions rehaul
---

<!-- Mirror of the Linear project description (P-DEV-414). Keep both in sync. -->

# Permissions rehaul

## Project Brief

A permissions rehaul would directly benefit from improving correctness of search result count, in addition to
improving complexity and explicability.

When seraching in the app, the results and their corresponding result counts, the permissions are checked after
the SPARQL query evaluation stage, they cannot technically be checked inside of the query. This leads to skewed
result counts, because API filters the results lacking viewing permissions.

We'll store read and write permissions in separate properties, normalized outside of the string, alongside the
existing `kb:hasPermissions` property, or by superseding it.

## Risks

There exist Custom groups, which likely allow for more freedom than is practically necessary. One of the existing
use cases is granting view permissions to users who are allowed to view the project. We suspect this is one of
the main use-cases. This has to be explored to see whether we can supersede custom groups.

## Features

Code/query for checking reading permissions should now become: "Public, ProjectViewer, ProjectMember or
stronger?"

*Amendment (2026-11-30):* a ProjectViewer role is out of scope. It is tied to custom groups, which stay for now:
64k objects on dev are readable only through a custom group (mainly lhtt). Read checks move into the triplestore
with custom groups as principals; see DEV-8030.

See if it's possible to remove custom permission groups.

See if it's possible to remove administrative permissions.

## Possible regressions

1. DefaultObjectAccessPermissions (DOAP) currently populate users' default permissions. Since the format would
   be changing, this should also change.
2. Figure out how to deal with administrative permissions:
   – see if we can get rid of custom rules that would be subsumed by only system or project admins get to
   create resources,
   – see what exactly these rights govern apart from resource creation.
3. Custom permission groups should be evaluated to make sure we're not removing anything that's still in use.

## Tasks

Make whatever kind of a useful draft with technical sketches for the new database changes, based on as much info
as possible.
