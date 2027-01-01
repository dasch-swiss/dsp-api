# Updating Repositories

DSP-API changes a repository in two separate ways:

- **The built-in ontologies are replaced at startup.** This happens without anyone starting it, whenever a release
  brings a new version of them.
- **Data is changed by maintenance actions.** An administrator starts them on purpose. DSP-API never changes project
  data at startup.

## Changing Existing Data

If a change to the code needs existing data to look different, write a maintenance action that changes the data.
Maintenance actions are started through the [maintenance endpoint](../../03-endpoints/api-admin/maintenance.md).
To add one, start from `MaintenanceServerEndpoints` and `MaintenanceRestService`. `ValueHasXmlBackfillService` is an
example to copy.

Also add the action to the checks in `PendingMaintenanceService`, so that operators see on which servers it is still
needed. The check must be an `ASK` query for one project that finds exactly what the action would change. If it also finds
what the action leaves alone on purpose, the action is reported forever. Data that the action should change but cannot, such
as a text that the backfill cannot render, may stay reported: someone has to look at it.

The new code must work with the old data until the maintenance action has run. The action runs at some time after the
release is deployed, at a different time on each server, and it can take long. Until then, and while it runs, DSP-API
serves requests on old data, on new data, or on a mixture of both.

## Replacing the Built-in Ontologies at Startup

As explained in [Knora Ontology Versions](../../02-dsp-ontologies/knora-base.md#knora-ontology-versions),
the `knora-base` ontology contains a version string of the form `knora-base vN`. It stands for all built-in graphs
(`knora-base`, `knora-admin`, `salsah-gui`, `standoff` and the standard standoff mapping). The version that DSP-API
requires is `org.knora.webapi.KnoraBaseVersion`.

At startup, `org.knora.webapi.store.triplestore.upgrade.RepositoryUpdater` compares the two:

| Repository                                        | What DSP-API does                                    |
|---------------------------------------------------|------------------------------------------------------|
| Same version                                      | Nothing                                              |
| No version, and empty                             | Loads the built-in graphs                            |
| Version 60 or later, but older than DSP-API needs | Replaces the built-in graphs                         |
| Version before 60, or no version, but data        | Refuses to start and changes nothing                 |
| Newer version than DSP-API needs                  | Refuses to start and changes nothing                 |
| Invalid version string                            | Refuses to start and changes nothing                 |
| Version 60 or later, but uses shared ontologies   | Refuses to start and changes nothing                 |

A repository is empty if it has no graphs other than built-in ones.

DSP-API opens its port only after these checks, and a refusal takes the server down. Add a check here only if DSP-API
cannot work with the data at all, and if the query takes well under a second on the largest server. Everything else is a
maintenance action with a check in `PendingMaintenanceService`.

Repositories older than version 60 need changes to their data that only older releases of DSP-API can make.
Start the latest v41 release on them first, see the
[migration guide](../../10-migration-guides/index.md#v41-to-v42-repositories-older-than-knora-base-v60).

Each graph is replaced in a single transaction, and `knora-base`, which holds the version, is replaced last. If the
replacement is interrupted, the repository therefore still has its old version (or, if it was empty, no version and
no data), and the next start does the replacement again. Do not go back to the previous release after an interrupted
replacement: it would find its own version, but some of the graphs would already be newer.

## Changing the Built-in Ontologies

Not every change to `knora-base.ttl` or `knora-admin.ttl` needs a new version. There are two cases:

1. **The change must reach deployed repositories**, for example a new property or class that new code reads or writes:
   increment the version. If existing data must change too, also write a maintenance action, see
   [above](#changing-existing-data).

2. **Purely additive optional properties** can go without a new version: they reach deployed repositories with the
   *next* version. Only do this when the code that uses them tolerates that they are missing until then.

Do not increment the version twice for changes that ship together, for example in a stack of PRs.

To increment the version, change:

- `:ontologyVersion` in `knora-base.ttl`
- `versionAndIssue` in `org.knora.webapi` (`package.scala`): the version, and the Linear issue that makes the change

The issue is there so that two branches with the same new version get a merge conflict. Without it, git would merge
their identical lines silently, and repositories that already have the version from one branch would never get the
ontologies of the other. If you get this conflict, take the next free version.

The externally visible knora-api test fixtures (e.g.
`knoraApiOntologyWithValueObjects.jsonld`) are **generated, never hand-edited**: they are
rewritten on diff by `OntologyFormatsE2ESpec` (`modules/test-e2e`), which requires the Docker
stack. After an ontology change, run that spec and commit the regenerated fixtures.
