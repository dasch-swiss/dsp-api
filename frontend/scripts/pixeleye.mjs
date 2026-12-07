// Visual snapshots of the Storybook for Pixeleye (`just pixeleye`), in two steps:
//
//   node scripts/pixeleye.mjs capture <main|breakpoints> <storybook-url> <dir>
//   node scripts/pixeleye.mjs upload <main|breakpoints> <dir>
//
// `capture` screenshots every story in parallel tabs and writes the PNGs and a manifest to <dir>.
// `upload` sends them to Pixeleye as one build. They are apart so that a failed upload is retried
// from the files on disk, in seconds, without capturing again.
//
// This replaces `pixeleye storybook`, which captured one story at a time, re-rendered each story's
// serialized DOM in a second browser before photographing it, and uploaded through a local server
// that sent at most 10 snapshots per 5 s and crashed on the first error response from Pixeleye.
// The snapshot names, targets and viewports are the ones that CLI used, so baselines still match
// by identity.
import { createBuild, API } from '@pixeleye/cli-api';
import { devices } from '@pixeleye/cli-devices';
import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { availableParallelism } from 'node:os';
import { join } from 'node:path';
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
  console.error('usage: pixeleye.mjs capture <main|breakpoints> <storybook-url> <dir>');
  console.error('       pixeleye.mjs upload <main|breakpoints> <dir>');
  process.exit(2);
}
if (command === 'capture') {
  await capture(run, rest[0], rest[1]);
} else {
  await upload(run, rest[0]);
}

async function capture(run, storybookUrl, dir) {
  const index = await (await fetch(`${storybookUrl}/index.json`)).json();
  const stories = Object.values(index.entries).filter(entry => entry.type === 'story');
  const jobs = stories.flatMap(story => run.devices.map(device => ({ story, device })));
  const total = jobs.length;
  // A story spends about a third of its render time waiting for timers and requests, so more
  // workers than CPUs keep them busy. Each story renders in a fresh page: reusing a page and
  // switching stories over Storybook's channel was twice as fast, but stories left dialogs, focus
  // and loaded media behind, so a snapshot depended on which story happened to run before it.
  const workers = Math.min(Number(process.env['PIXELEYE_WORKERS']) || Math.ceil(availableParallelism() * 1.5), 8);
  await mkdir(dir, { recursive: true });

  const browser = await chromium.launch({ headless: true });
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
  await writeFile(join(dir, 'manifest.json'), JSON.stringify(manifest, null, 1));
  console.log(
    `captured ${manifest.length} snapshots with ${workers} workers in ${Math.round((Date.now() - started) / 1000)}s`
  );
  if (failures.length > 0) {
    console.error(`${failures.length} stories could not be captured:\n  ${failures.join('\n  ')}`);
    process.exit(1);
  }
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
  // Images and fonts that the story added after the page's load event.
  await page.evaluate(async () => {
    await document.fonts.ready;
    await Promise.all(Array.from(document.images, img => (img.complete ? null : img.decode().catch(() => null))));
  });
  return page.screenshot({
    type: 'png',
    animations: 'disabled',
    mask: [page.locator('[data-pixeleye-mask]')],
    maskColor: '#FF00FF',
    timeout: STORY_TIMEOUT_MS,
  });
}

async function upload(run, dir) {
  const token = process.env[run.tokenVar];
  const endpoint = process.env['PIXELEYE_ENDPOINT'];
  if (!token || !endpoint) {
    console.error(`${run.tokenVar} and PIXELEYE_ENDPOINT must be set`);
    process.exit(1);
  }
  const manifest = JSON.parse(await readFile(join(dir, 'manifest.json'), 'utf8'));
  const api = API({ endpoint, token });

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
        await uploadBatch(endpoint, token, build.id, dir, manifest.slice(i, i + 50));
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

async function uploadBatch(endpoint, token, buildId, dir, entries) {
  const files = await Promise.all(
    entries.map(async entry => {
      const file = await readFile(join(dir, entry.file));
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
