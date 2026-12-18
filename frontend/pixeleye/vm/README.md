# Pixeleye VM deployment

Hardened single-VM deployment of self-hosted pixeleye, started as an advisory CI trial
(DEV-7238) and now a required check on `main` (DEV-7471, see [Review flow](#review-flow)). See the
[plan](https://github.com/dasch-swiss/dasch-specs/blob/main/specs/2026-09-11-pixeleye-visual-regression-ci/02-feat-pixeleye-visual-regression-ci-plan.md).

## Why this is a standalone compose file

Docker Compose **merges** `ports:` entries across files — it cannot remove them. Since
hardening is mostly *deleting* published ports, an overlay on
`../docker-compose-self-hosting.yml` cannot express it. This file redeclares every
service instead.

## What differs from the self-hosting file

| Change | Why |
| --- | --- |
| Six `ports:` entries deleted | mailslurper 4436/4437, kratos admin 4434, postgres 5431, rabbitmq 5672/15672 must never be public |
| Caddy added, only container bound to 0.0.0.0 | Single TLS entry point, automatic Let's Encrypt |
| All credentials from `.env` | No `CHANGEME` in a deployed stack |
| Scoped MinIO service account | Pixeleye never holds root storage credentials |
| Postgres healthcheck + `depends_on: service_healthy` | Migrations raced the DB on boot |
| `MINIO_SERVER_URL` set | Presigned URLs must be signed for the external host |

## Prerequisites

- A GCE VM with a **reserved static external IP** (an ephemeral IP is released on stop,
  which changes every hostname and invalidates certificates)
- VPC firewall allowing only `tcp:80,443` from `0.0.0.0/0`; SSH via IAP
- Ports 80 and 443 reachable — Let's Encrypt validates over HTTP-01
- Docker Engine ≥ 28
- `envsubst` (package `gettext-base` on Debian/Ubuntu — not present on minimal images)

## Deploy

```bash
cp .env.example .env
chmod 600 .env
$EDITOR .env          # set PIXELEYE_HOST_BASE=<STATIC_IP>.sslip.io, generate secrets

./render.sh           # substitutes hostnames/secrets into generated/
docker compose up -d
```

Generate each secret **on the VM**:

```bash
openssl rand -base64 32 | tr -d '/+=' | head -c 32
```

`render.sh` refuses to run if any secret is still `CHANGEME` or if
`KRATOS_CIPHER_SECRET` is not exactly 32 characters.

## After first start

1. Open `https://<HOST_BASE>` and register the single trial account.
2. Create the project — the UI works, and so does the REST API
   (`POST /v1/teams/<teamID>/projects`).
3. Build the token yourself: the create response returns only `pxi__<secret>`, which is
   rejected with `401`. A usable token is that value **plus `:<projectID>`**:
   `pxi__<secret>:<projectID>`. The UI does this concatenation for you; the API does not.
4. Set the project's **`autoApprove` to `main`**, or every baseline needs manual
   approval and every PR is blocked on reviewing its own baseline. The endpoint is
   `PATCH /v1/projects/<projectID>/admin` — note the `/admin` suffix; without it you get
   a `404`.
5. Add `PIXELEYE_TOKEN` and `PIXELEYE_ENDPOINT=https://api.<HOST_BASE>` as `dsp-das`
   repository secrets.

## Review flow

The PR check is the commit status **`Pixeleye – dasch-swiss/dsp-api`** (en dash), posted
by the pixeleye GitHub App (see [GitHub App](#github-app)). Approving a build in the
dashboard turns it green within seconds — no CI re-run.

| build status | check |
| --- | --- |
| `unchanged`, `approved`, `orphaned` | passes |
| `unreviewed`, `rejected` | fails |
| no snapshots uploaded | passes, posted by CI's `Pixeleye Status Fallback` job |

The app only reports commits it received snapshots for, so `Pixeleye Status Fallback`
posts a green status under the same context when the `Pixeleye Snapshots` job was skipped
(release-please, bot workflow-only PRs) or could not upload (VM down — fails open, so a
dead VM does not block every merge). For this to satisfy branch protection, the required
check must accept **any source**, not only the pixeleye app.

A PR is compared against the build of its base branch. When the base has none, as the base
of a stacked PR often has not, it is compared against `main`.

Never re-run `Pixeleye Snapshots` to refresh the status: re-uploading the same SHA
creates a new build that is `unreviewed` again and discards the approval. The context
contains the pixeleye team and project names — renaming either changes it and silently
drops the protection.

## GitHub App

With the app installed, pixeleye posts each build's verdict as a commit status named
`Pixeleye – <team>/<project>`, and updates it the moment a build is approved — no CI
re-run. It only does this for a project created **from the GitHub repo** by a team linked
to the installation; a project created over the REST API (as in "After first start")
never reports.

App settings (org `dasch-swiss` → Developer settings → GitHub Apps):

| Field | Value |
| --- | --- |
| Homepage URL | `https://<HOST_BASE>` |
| Callback URLs | `https://auth.<HOST_BASE>/self-service/methods/oidc/callback/github` (GitHub login, via Kratos) and `https://api.<HOST_BASE>/v1/git/github/callback` (account linking) |
| Setup URL | `https://<HOST_BASE>/add/github`, with *Redirect on update* on |
| Webhook | inactive — the backend has no webhook route |
| Permissions | Repository: Commit statuses read/write, Metadata read. Account: Email addresses read |

Then:

1. Put the five `GITHUB_APP_*` values in `.env` (see `.env.example`; the private key is
   the whole `.pem`, double-quoted), `./render.sh`, `docker compose up -d`.
2. Log in to the dashboard **with GitHub**, then `/add` → *Github* → install the app on
   `dsp-api` only.
3. Create the `dsp-api` project (and `dsp-api-responsiveness`) from the `dsp-api` repo. Set `autoApprove` to `main` on it (see
   "After first start") and replace the `PIXELEYE_TOKEN` repository secret with the new
   project's token. Baselines do not carry over; the next build on `main` reseeds them.
4. After a build has posted once, the status can be added to required checks.

## Verify hardening

From **outside** GCP, all of these must fail to connect:

```bash
for p in 4434 4436 4437 5431 5672 15672 9000; do
  nc -z -w3 <STATIC_IP> $p && echo "EXPOSED: $p" || echo "ok: $p closed"
done
```

Only 80 and 443 should answer. Port 9000 closing is correct — MinIO is reached through
Caddy on `s3.<HOST_BASE>`, not directly.

## Watchdog

The backend leaks DB transactions when snapshot ingestion hits `lock_timeout` (typically
two builds ingesting concurrently). Once all `DB_MAX_CONNECTIONS` pool slots are bound to
dead transactions, every DB-touching request hangs forever while the container stays
`Up` — the dashboard spins, CI uploads hang, unauthenticated probes still answer. Upstream
is dormant, so [`watchdog/`](watchdog/) probes an authenticated endpoint every 2 minutes
and restarts `pixeleye-backend` after 2 consecutive failures (10-minute cooldown).

It also resets the backend's RabbitMQ publish connection. The backend opens an AMQP channel
for every message it publishes and never closes it, so after ~30 builds the connection reaches
RabbitMQ's default `channel_max` of 2047 and the upload or ingest in flight fails with
`channel id space exhausted` (a 500 to CI, or a build marked failed so that later uploads get
`400 build ... has already been marked as completed`). Once the connection holds 1500 channels
and no snapshot is queued for ingestion, the watchdog restarts `pixeleye-backend`, which closes
the connection. [`rabbitmq/30-channel-max.conf`](rabbitmq/30-channel-max.conf) raises the limit
to 8191 as headroom for a busy stretch between resets.

The backend's own `UpdateStuckBuilds` job does not recover such builds: it fails on every run
(`sql: expected 17 destination arguments in Scan, not 1`).

Install (copy `watchdog/` to the VM first):

```bash
sudo ./watchdog/install.sh   # creates /etc/pixeleye-watchdog.env (0600)
sudo $EDITOR /etc/pixeleye-watchdog.env   # set PIXELEYE_TOKEN
sudo ./watchdog/install.sh   # enables the timer and runs a first probe
journalctl -u pixeleye-watchdog -f
```

## Known gotchas

- **Never run the CLI from a developer machine against this instance.** Baselines are
  environment-specific: a macOS-rendered snapshot compared against an Ubuntu CI render
  flags *every* glyph, because font antialiasing and hinting differ between platforms.
  It looks exactly like "the text changed" when nothing changed. Baselines must be
  established by CI and compared against CI. This was learned the hard way — the first
  CI build flagged 22 of 25 snapshots against a laptop-seeded baseline, and the only
  ones that passed were the logo-only stories with no text.
- **Leave `snapshotThreshold` at pixeleye's default of `0.05`.** Setting it to `0` makes
  a single differing pixel a failure, which guarantees antialiasing noise. `snapshotBlur`
  is also on for the same reason.

- **`NEXT_PUBLIC_BACKEND_URL` is the INTERNAL one.** The names are inverted:
  `NEXT_PUBLIC_BACKEND_URL` is consumed server-side, `BACKEND_URL` by the browser.
  Setting `NEXT_PUBLIC_*` to the public hostname gives `ECONNREFUSED 127.0.0.1:443`
  and reproduces upstream issue #343.
- **A bad S3 certificate fails silently.** Snapshots load as `<img>` subresources, so a
  rejected cert produces blank tiles with no error anywhere.
- **Never `docker compose down -v`** — that deletes `caddy-data` (certificates and the
  ACME account key) along with all baselines.
- Upstream is dormant: CLI `0.8.8` and the backend images both date from June 2024.
