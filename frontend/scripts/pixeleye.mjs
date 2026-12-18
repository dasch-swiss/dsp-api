// Visual snapshots of the Storybook for Pixeleye (`just pixeleye`), in two steps:
//
//   node scripts/pixeleye.mjs capture <main|breakpoints> <storybook-dir> <dir> [<shard>/<shards>]
//   node scripts/pixeleye.mjs upload <main|breakpoints> <dir>...
//
// `capture` serves the built Storybook, screenshots its stories in parallel tabs and writes the PNGs
// and a manifest to <dir>; with a shard, only every <shards>-th snapshot from the <shard>-th on.
// `upload` sends the snapshots of one or more such directories to Pixeleye as one build. They are
// apart so that a failed upload is retried from the files on disk, in seconds, without capturing
// again, and so that the shards capture as Bazel actions (`//frontend/tools/pixeleye`).
//
// PIXELEYE_BROWSER is the browser to launch, a runfiles path inside a Bazel action; without it,
// Playwright's own Chromium (the dev shell's PLAYWRIGHT_BROWSERS_PATH).
//
// This replaces `pixeleye storybook`, which captured one story at a time, re-rendered each story's
// serialized DOM in a second browser before photographing it, and uploaded through a local server
// that sent at most 10 snapshots per 5 s and crashed on the first error response from Pixeleye.
// The snapshot names, targets and viewports are the ones that CLI used, so baselines still match
// by identity.
import { devices } from '@pixeleye/cli-devices';
import { execFile } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { availableParallelism } from 'node:os';
import { extname, join, normalize, resolve } from 'node:path';
import { chromium } from 'playwright-core';
import { BREAKPOINT_HEIGHT, BREAKPOINT_WIDTHS } from '../.storybook/breakpoints.ts';

const RUNS = {
  // One device; Pixeleye's default would be four browsers.
  main: { tokenVar: 'PIXELEYE_TOKEN', devices: [devices['Desktop Chrome']] },
  // The `Pages / Breakpoints / …` stories at every breakpoint width, in their own Pixeleye project, so
  // the main project's baseline is untouched. Media queries follow the viewport, so each width is a device.
  breakpoints: {
    tokenVar: 'PIXELEYE_BREAKPOINTS_TOKEN',
    devices: BREAKPOINT_WIDTHS.map(width => ({
      ...devices['Desktop Chrome'],
      name: `Desktop ${width}px`,
      viewport: { width, height: BREAKPOINT_HEIGHT },
    })),
  },
};

// A story is ready when Storybook has run its play function and waited for its animations: the phase
// in which it emits `storyRendered`, or a later one. `errored` is photographed too, as the old CLI did
// after its 60 s timeout, so that a broken story shows up as a diff instead of a missing snapshot.
const READY_PHASES = ['completed', 'afterEach', 'finished', 'errored'];
const STORY_TIMEOUT_MS = 60_000;

const [command, runName, ...rest] = process.argv.slice(2);
const run = RUNS[runName];
if (!run || !['capture', 'upload'].includes(command)) {
  console.error('usage: pixeleye.mjs capture <main|breakpoints> <storybook-dir> <dir> [<shard>/<shards>]');
  console.error('       pixeleye.mjs upload <main|breakpoints> <dir>...');
  process.exit(2);
}
if (command === 'capture') {
  await capture(run, rest[0], rest[1], rest[2] ?? '0/1');
} else {
  await upload(run, rest);
}

async function capture(run, storybookDir, dir, shardArg) {
  const [shard, shards] = shardArg.split('/').map(Number);
  const index = JSON.parse(await readFile(join(storybookDir, 'index.json'), 'utf8'));
  const stories = Object.values(index.entries).filter(entry => entry.type === 'story');
  const jobs = stories
    .flatMap(story => run.devices.map(device => ({ story, device })))
    .filter((_, i) => i % shards === shard);
  const total = jobs.length;
  const server = await serve(storybookDir);
  const storybookUrl = `http://127.0.0.1:${server.address().port}`;
  // A story spends about a third of its render time waiting for timers and requests, so more
  // workers than CPUs keep them busy. Each story renders in a fresh page: reusing a page and
  // switching stories over Storybook's channel was twice as fast, but stories left dialogs, focus
  // and loaded media behind, so a snapshot depended on which story happened to run before it.
  const workers = Math.min(Number(process.env['PIXELEYE_WORKERS']) || Math.ceil(availableParallelism() * 1.5), 8);
  await mkdir(dir, { recursive: true });

  // Every host but the local Storybook fails to resolve, so that a snapshot looks the same on a
  // NativeLink worker, which has no internet, as anywhere else: a story that reaches out to a CDN
  // or gravatar.com shows its offline state everywhere.
  const browser = await chromium.launch({
    headless: true,
    executablePath: browserPath(),
    args: ['--host-resolver-rules=MAP * ~NOTFOUND, EXCLUDE 127.0.0.1'],
  });
  const manifest = [];
  const failures = [];
  let next = 0;
  const started = Date.now();
  let done = 0;
  const progress = setInterval(
    () => console.log(`captured ${done}/${total} in ${Math.round((Date.now() - started) / 1000)}s`),
    30_000
  );

  async function worker() {
    // One context per device, kept for the worker's whole queue; each story loads in a fresh page.
    const contexts = new Map();
    for (let job = jobs.shift(); job; job = jobs.shift()) {
      const { story, device } = job;
      let context = contexts.get(device.name);
      if (!context) {
        const options = { ...device };
        // Pixeleye's own fields, not Playwright context options.
        delete options.name;
        delete options.icon;
        delete options.defaultBrowserType;
        context = await browser.newContext(options);
        contexts.set(device.name, context);
      }
      const page = await context.newPage();
      try {
        const file = `${String(next++).padStart(5, '0')}.png`;
        const png = await screenshotStory(page, storybookUrl, story.id);
        await writeFile(join(dir, file), png);
        manifest.push({
          file,
          name: story.id,
          variant: '',
          target: device.name,
          targetIcon: device.icon,
          viewport: `${device.viewport.width}x${device.viewport.height}`,
        });
      } catch (err) {
        failures.push(`${story.id} (${device.name}): ${err.message.split('\n')[0]}`);
      } finally {
        await page.close();
        done++;
      }
    }
    await Promise.all([...contexts.values()].map(context => context.close()));
  }

  await Promise.all(Array.from({ length: workers }, worker));
  clearInterval(progress);
  await browser.close();
  server.close();
  await writeFile(join(dir, 'manifest.json'), JSON.stringify(manifest, null, 1));
  console.log(
    `captured ${manifest.length} snapshots with ${workers} workers in ${Math.round((Date.now() - started) / 1000)}s`
  );
  if (failures.length > 0) {
    console.error(`${failures.length} stories could not be captured:\n  ${failures.join('\n  ')}`);
    process.exit(1);
  }
}

function browserPath() {
  const path = process.env['PIXELEYE_BROWSER'];
  return path && process.env['JS_BINARY__RUNFILES'] ? join(process.env['JS_BINARY__RUNFILES'], path) : path;
}

// The built Storybook, served from disk on a free port. It answers byte ranges, as a media
// element needs them to seek: without, an audio or video story stays at 0:00 instead of the
// position it seeks to.
async function serve(root) {
  const contentTypes = {
    '.css': 'text/css',
    '.html': 'text/html',
    '.js': 'text/javascript',
    '.json': 'application/json',
    '.mjs': 'text/javascript',
    '.mp3': 'audio/mpeg',
    '.mp4': 'video/mp4',
    '.pdf': 'application/pdf',
    '.svg': 'image/svg+xml',
    '.wasm': 'application/wasm',
  };
  const server = createServer(async (req, res) => {
    const path = normalize(decodeURIComponent(new URL(req.url, 'http://localhost').pathname)).replace(/^\/+/, '');
    let body;
    try {
      body = await readFile(resolve(root, path || 'index.html'));
    } catch {
      res.writeHead(404);
      res.end();
      return;
    }
    const headers = {
      'Accept-Ranges': 'bytes',
      'Content-Type': contentTypes[extname(path)] ?? 'application/octet-stream',
    };
    const range = /^bytes=(\d*)-(\d*)$/.exec(req.headers.range ?? '');
    if (!range) {
      res.writeHead(200, headers);
      res.end(body);
      return;
    }
    // `bytes=a-b`, `bytes=a-` or the last n bytes, `bytes=-n`.
    const start = range[1] ? Number(range[1]) : Math.max(body.length - Number(range[2]), 0);
    const end = range[1] && range[2] ? Math.min(Number(range[2]), body.length - 1) : body.length - 1;
    if (start > end) {
      res.writeHead(416, { 'Content-Range': `bytes */${body.length}` });
      res.end();
      return;
    }
    res.writeHead(206, { ...headers, 'Content-Range': `bytes ${start}-${end}/${body.length}` });
    res.end(body.subarray(start, end + 1));
  });
  await new Promise(listening => server.listen(0, '127.0.0.1', listening));
  return server;
}

async function screenshotStory(page, storybookUrl, storyId) {
  await page.goto(`${storybookUrl}/iframe.html?id=${encodeURIComponent(storyId)}&viewMode=story`, {
    waitUntil: 'domcontentloaded',
  });
  // Polls the render's phase instead of listening for `storyRendered`: a listener attached after
  // the event has fired would wait forever.
  await page.waitForFunction(
    ([id, phases]) => {
      const render = window.__STORYBOOK_PREVIEW__?.currentRender;
      return render?.id === id && phases.includes(render.phase);
    },
    [storyId, READY_PHASES],
    { timeout: STORY_TIMEOUT_MS, polling: 50 }
  );
  await page.waitForLoadState('load');
  // Images and fonts that the story added after the page's load event, and audio and video: a
  // story is rendered before its media element has loaded a frame or finished seeking, so the
  // snapshot would show the player at 0:00 or empty on one run and at its position on the next.
  // A medium that never gets there (a story that withholds the file) gives up after 10 s.
  await page.evaluate(async () => {
    await document.fonts.ready;
    await Promise.all(Array.from(document.images, img => (img.complete ? null : img.decode().catch(() => null))));
    const settled = media => media.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA && !media.seeking;
    await Promise.all(
      Array.from(document.querySelectorAll('audio[src], video[src], audio:has(source), video:has(source)'), media =>
        Promise.race([
          new Promise(resolve => {
            const check = () => (settled(media) || media.error) && resolve(null);
            for (const event of ['loadeddata', 'seeked', 'canplay', 'error']) media.addEventListener(event, check);
            check();
          }),
          new Promise(resolve => setTimeout(resolve, 10_000)),
        ])
      )
    );
  });
  return page.screenshot({
    type: 'png',
    animations: 'disabled',
    mask: [page.locator('[data-pixeleye-mask]')],
    maskColor: '#FF00FF',
    timeout: STORY_TIMEOUT_MS,
  });
}

async function upload(run, dirs) {
  const token = process.env[run.tokenVar];
  const endpoint = process.env['PIXELEYE_ENDPOINT'];
  if (!token || !endpoint) {
    console.error(`${run.tokenVar} and PIXELEYE_ENDPOINT must be set`);
    process.exit(1);
  }
  const manifest = [];
  for (const dir of dirs) {
    const entries = JSON.parse(await readFile(join(dir, 'manifest.json'), 'utf8'));
    manifest.push(...entries.map(entry => ({ ...entry, file: join(dir, entry.file) })));
  }
  // Imported here so that a capture, as a Bazel action, does without it.
  const { createBuild, API } = await import('@pixeleye/cli-api');
  let api = API({ endpoint, token });

  // `createBuild` compares a PR against PIXELEYE_PR_BRANCH, read when it runs, or else the PR's base
  // branch, and throws when that branch has no build, as the base of a stacked PR often has not.
  const base = process.env['GITHUB_BASE_REF'];
  if (base && base !== 'main') {
    const path = `/v1/client/builds?branch=${encodeURIComponent(base)}&limit=1`;
    const builds = await request(endpoint, token, 'POST', path);
    if (builds.length === 0) {
      console.log(`no Pixeleye build for ${base}; comparing against main`);
      process.env['PIXELEYE_PR_BRANCH'] = 'main';
    }
  }

  // Pixeleye carries an approval over from a build's ancestors only, and `createBuild` takes as parents
  // the latest builds of commits in `git log`. A rebase drops the PR's earlier commits from there, so
  // the new build would descend from main alone and every approval given on the PR would be lost. The
  // branch's previous build is then the only parent, as it is after a plain push: a snapshot that is
  // byte-identical to the one approved there stays approved.
  const head = process.env['GITHUB_HEAD_REF'];
  if (head) {
    const path = `/v1/client/builds?branch=${encodeURIComponent(head)}&limit=1`;
    const [previous] = await request(endpoint, token, 'POST', path);
    if (previous && !(await isAncestor(previous.sha))) {
      console.log(`build ${previous.id} of ${head} is no longer in the history; continuing from it`);
      const { post } = api;
      api = {
        ...api,
        post: (route, options) =>
          route === '/v1/client/latestBuilds' ? Promise.resolve([previous]) : post(route, options),
      };
    }
  }

  // A build the server has failed cannot take more snapshots, and the only way on is a new build
  // with everything in it again: Pixeleye fails the whole build when processing any batch fails.
  for (let attempt = 1; ; attempt++) {
    const build = await createBuild(api);
    console.log(`build ${build.id}: uploading ${manifest.length} snapshots (attempt ${attempt})`);
    const abort = () => request(endpoint, token, 'POST', `/v1/client/builds/${build.id}/abort`).catch(() => undefined);
    const onSignal = async () => {
      await abort();
      process.exit(130);
    };
    process.once('SIGINT', onSignal);
    process.once('SIGTERM', onSignal);
    try {
      for (let i = 0; i < manifest.length; i += 50) {
        await uploadBatch(endpoint, token, build.id, manifest.slice(i, i + 50));
      }
      await request(endpoint, token, 'POST', `/v1/client/builds/${build.id}/complete`);
      console.log(`build ${build.id}: complete`);
      return;
    } catch (err) {
      console.error(`build ${build.id}: ${err.message}`);
      await abort();
      if (attempt >= 3) process.exit(1);
    } finally {
      process.off('SIGINT', onSignal);
      process.off('SIGTERM', onSignal);
    }
  }
}

function isAncestor(sha) {
  return new Promise(resolve => execFile('git', ['merge-base', '--is-ancestor', sha, 'HEAD'], err => resolve(!err)));
}

async function uploadBatch(endpoint, token, buildId, entries) {
  const files = await Promise.all(
    entries.map(async entry => {
      const file = await readFile(entry.file);
      // A PNG's IHDR chunk holds its width and height at bytes 16 and 20.
      return {
        entry,
        file,
        hash: createHash('sha1').update(file).digest('hex'),
        width: file.readUInt32BE(16),
        height: file.readUInt32BE(20),
      };
    })
  );
  const presigned = await request(endpoint, token, 'POST', '/v1/client/snapshots/upload', {
    snapshots: files.map(({ hash, width, height }) => ({ hash, width, height, format: 'image/png' })),
  });
  // The server returns a URL only for images it does not have yet.
  await Promise.all(
    files
      .filter(({ hash }) => presigned[hash].URL)
      .map(({ hash, file }) =>
        withRetry(async () => {
          const { URL: url, Method: method, SignedHeader: signed } = presigned[hash];
          const res = await fetch(url, {
            method,
            headers: { 'Content-Type': 'image/png', ...(signed ? { Host: signed.Host.join(',') } : {}) },
            body: file,
          });
          if (!res.ok) throw new HttpError(res.status, `image upload: HTTP ${res.status}`);
        })
      )
  );
  await request(endpoint, token, 'POST', `/v1/client/builds/${buildId}/upload`, {
    snapshots: files.map(({ entry, hash }) => ({
      name: entry.name,
      variant: entry.variant,
      snapID: presigned[hash].id,
      target: entry.target,
      targetIcon: entry.targetIcon,
      viewport: entry.viewport,
    })),
  });
}

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

// Retries network errors and 5xx answers, which a moment later usually succeed; a 4xx is final.
async function withRetry(fn) {
  for (let attempt = 1; ; attempt++) {
    try {
      return await fn();
    } catch (err) {
      if ((err instanceof HttpError && err.status < 500) || attempt >= 4) throw err;
      await new Promise(resolve => setTimeout(resolve, 2000 * attempt));
    }
  }
}

function request(endpoint, token, method, path, body) {
  return withRetry(async () => {
    const res = await fetch(`${endpoint}${path}`, {
      method,
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json', Accept: 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    const text = await res.text();
    if (!res.ok) throw new HttpError(res.status, `${method} ${path}: HTTP ${res.status} ${text.slice(0, 300)}`);
    // Some answers are plain text ("snapshots queued for processing").
    try {
      return JSON.parse(text);
    } catch {
      return text;
    }
  });
}
