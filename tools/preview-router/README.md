# Preview router

One always-present Cloud Run service, `preview`, in front of the per-PR preview services. It serves every
preview from one host, under the preview's service name:

```text
https://preview-<project-number>.<region>.run.app/dsp-app-pr-123/...
  -> https://dsp-app-pr-123-<project-number>.<region>.run.app/...
```

## Why

Every preview is its own Cloud Run service on `*.run.app`, and `*.run.app` is on the
[Public Suffix List](https://publicsuffix.org/list/public_suffix_list.dat). A browser therefore treats each preview
host as a site of its own, and its password manager never offers the login saved for another preview. Behind the
router, all previews share one origin: save the DEV login once, and the browser offers it on every later preview.

## How it works

- The image is the stock nginx image with one server template, `default.conf.template`. `/<service>/<path>`
  is proxied to `https://<service><suffix>/<path>`.
- The suffix is the router's own host with its own name (`K_SERVICE`, set by Cloud Run) cut off. Every service of
  one project and region shares it, so the router needs no registry and no project number: a preview is reachable
  as soon as it is deployed, and gone when it is deleted.
- `PREVIEW_SERVICES` (an image env var, a regex for one path segment) lists the services the router reaches;
  nothing else in the project is reachable through it.
- The router rewrites `<base href="/">` in the HTML it passes on to `<base href="/<service>/">`, and keeps
  redirects and cookies under that path. The app's image and bundle stay as they are; the app has to resolve
  everything against its base href (no absolute `/assets/...` or `/resource/...` URLs).
- DNS: nginx resolves with the container's own resolver, from `/etc/resolv.conf`.

## Deploying

`.github/workflows/preview-router.yml` builds the image with Bazel and deploys it, on a push to `main` that changes
this directory or the workflow, or by hand (`workflow_dispatch`). The preview workflows only link to it: the
DSP-APP preview's PR comment shows the router URL and the service's direct URL.

## Adding a preview

Add the service-name pattern to `PREVIEW_SERVICES` in `BUILD.bazel` (e.g. `(dsp-app|editor)-pr-[0-9]+`) and
link the preview through the router. The service has to run in the same project and region, and its app has to
work under a path, which for a single-page app means a relative-URL `<base href="/">`.

Every preview behind the router shares one origin, and with it `localStorage` and the cookies not scoped to a path.
DSP-APP keeps its access token in `localStorage`, so every preview behind the router can read it.

## Running it locally

```sh
bazel run //tools/preview-router:load
docker run --rm -p 8080:8080 preview-router:latest
curl -H 'Host: preview-<project-number>.<region>.run.app' http://localhost:8080/dsp-app-pr-123/
```

The `Host` header stands in for the Cloud Run host the suffix is read from; the local default of `K_SERVICE` is
`preview`.

## Rolling back

Delete the service (`gcloud run services delete preview --region=<region>`) or revert the comment change in
`app-cloud-run-pr-preview.yml`. The per-PR services are unchanged and stay reachable at their direct URLs.
