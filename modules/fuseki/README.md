# Apache Jena Fuseki — DaSCH image

Custom container image for [Apache Jena Fuseki](https://jena.apache.org/documentation/fuseki2/) used as the triplestore for dsp-api. Built with Bazel (`//modules/fuseki`, rules_oci).

Published to Docker Hub as `daschswiss/apache-jena-fuseki:<dsp-release-version>` (plus `:latest`). The
image is versioned by release-please, like `knora-api` — the tag is the DSP release/git
version, not the Jena version.

## What this image is

Fuseki is a SPARQL 1.1 server backed by Apache Jena TDB. This image extends the upstream Fuseki distribution with:

- A pre-configured `dsp-repo` dataset (see `dsp-repo.ttl`)
- A `shiro.ini` with password-based access control
- A healthcheck script that verifies Fuseki is running and the `dsp-repo` dataset exists
- OpenTelemetry Java agent and Pyroscope extension for observability

## Pre-configured dataset

The `dsp-repo` dataset is defined by `dsp-repo.ttl`, which the entrypoint installs at
`/fuseki/configuration/dsp-repo.ttl` on every start. The data volume is persisted at `/fuseki`.
See [Configuration changes](#configuration-changes) for what happens when the file changes.

## Configuration

| Variable | Description | Default |
| --- | --- | --- |
| `ADMIN_PASSWORD` | Fuseki admin password | value from `shiro.ini` |
| `JVM_ARGS` | JVM heap and flags. `-XX:MaxDirectMemorySize=512m` is added if not given, see [Memory](#memory) | `-Xmx4G` |
| `MALLOC_MMAP_THRESHOLD_` | glibc's mmap threshold in bytes, see [Memory](#memory) | `131072` |
| `REBUILD_INDEX_OF_DATASET` | Dataset name to rebuild Lucene index for | unset |
| `REBUILD_INDEX_MARKER_FILE` | File whose presence (content: dataset name) triggers a one-off rebuild | unset |
| `SKIP_AUTO_INDEX_REBUILD` | `true`: install a changed `dsp-repo.ttl` without rebuilding the index | unset |

## Configuration changes

The image's `dsp-repo.ttl` is the source of truth: a configuration change ships with the image, with no manual
step on the hosts, and an edit made to `/fuseki/configuration/dsp-repo.ttl` on a host is overwritten.
On every start the entrypoint compares the file on the `/fuseki` volume with the image's, ignoring comments
and whitespace:

- **No file yet** (fresh volume): the image's file is copied, nothing else happens.
- **Unchanged**: nothing happens. A comment-only change is not installed, which is harmless.
- **Changed**: the image's file is staged in `/fuseki/configuration.next/`, the Lucene index is deleted and
  rebuilt from it (`jena.textindexer`), and only then is it moved over `/fuseki/configuration/dsp-repo.ttl`.
  Most of the file describes the index, and an index built with a different description is silently wrong
  (for example, an index without `text:graphField` returns nothing for `GRAPH <g> { ?s text:query ... }`).
  If the rebuild fails, the container exits and the host keeps its old file, so the next start retries.
- **Changed, while a rebuild of another dataset is requested** (`REBUILD_INDEX_OF_DATASET` or the marker file):
  a warning is logged and the file is installed on the next start.

So **a release that changes `dsp-repo.ttl` takes the database down for a full index rebuild** on deploy
(about 6.5 minutes on prod, plus container start). Plan the deploy accordingly; it is not a release-notes item.

Setting `SKIP_AUTO_INDEX_REBUILD=true` installs a changed file without the rebuild and logs a warning that the
index is stale. Rebuild it later by starting the container with `REBUILD_INDEX_OF_DATASET=dsp-repo`, or by
writing `dsp-repo` to the file `REBUILD_INDEX_MARKER_FILE` points to before a restart.

## Updating Jena/Fuseki

The Jena dist (jar) version is single-sourced as `FUSEKI_DIST_VERSION` in `MODULE.bazel`. To bump:

1. Find the new version on [jena.apache.org/download](https://jena.apache.org/download/)
2. In `MODULE.bazel`, update `FUSEKI_DIST_VERSION` (e.g. `5.6.0`) and the `@fuseki_dist` `http_archive`'s
   `sha256` (the checksum of the new tarball). The tarball `urls` and `strip_prefix` are derived from
   `FUSEKI_DIST_VERSION`, so they update automatically.

That is the only change. `FUSEKI_DIST_VERSION` flows to `modules/fuseki/BUILD.bazel` (the image's
`FUSEKI_VERSION` env + the OTLP `service.version` resource attribute) and to the `/version` report, all
via `@dsp_image_versions`. The image **tag** is not touched — it is the DSP release version
(release-please), and `docker-compose.yml` / the test containers reference `:latest`, so there is no
tag to keep in sync and no consistency gate.

The deployed engine version is visible in Grafana (dashboard **Fuseki → Fuseki Triplestore**), read from
the OTLP `service.version` resource attribute → `target_info{service_name="DSP_db_db"}` `service_version`.

## Publishing

The Fuseki image is published together with the other images via `just docker-publish` — on every merge
to `main` (`docker-publish.yml`) and at release (`publish-release.yml`), tagged `:latest` + the
release/git version. There is no separate Fuseki workflow.

To build + load it locally: `just docker-build-fuseki-image` (loads `:latest`). To publish manually:
`just docker-publish-fuseki-image` (needs Docker Hub credentials).

## Memory

Fuseki gives every HTTP response, a healthcheck ping included, a new 5 MB direct (off-heap) buffer: Jena sets
Jetty's output buffer to 5 MB (`FusekiSystemConstants.jettyOutputBufferSize`), and Jetty pools buffers only up
to 64 KiB. Two settings keep that from growing the process until the container's memory limit kills it:

- `-XX:MaxDirectMemorySize=512m` (appended to `JVM_ARGS`). The native memory of a buffer is freed only after a
  garbage collection finds it unreachable, and without this flag up to the heap size (`-Xmx`) of dead buffers may
  pile up first. Reaching the cap makes the JVM run a full garbage collection (`System.gc()`) to free them, so do
  not add `-XX:+DisableExplicitGC`. At most one buffer is in use per request thread (18 with Fuseki's default of
  20 Jetty threads, about 90 MB); a larger thread pool needs a cap of at least 5 MB per thread.
- `MALLOC_MMAP_THRESHOLD_=131072`. glibc serves an allocation of at least this many bytes with its own `mmap` and
  returns it to the kernel when it is freed. By default glibc raises the threshold to the size of each such
  block that is freed, so after the first 5 MB buffer it serves the following ones from its heaps and keeps their
  memory after they are freed. Setting the threshold turns that adjustment off.

Both can be overridden: set `-XX:MaxDirectMemorySize` in `JVM_ARGS`, or `MALLOC_MMAP_THRESHOLD_` in the
container's environment.
