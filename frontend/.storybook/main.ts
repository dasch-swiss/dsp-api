import { dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import type { StorybookConfig } from '@storybook/angular';

// `STORYBOOK_BREAKPOINTS=true` builds only the full-page breakpoint stories, for the separate
// pixeleye run that captures them at every breakpoint width (`just pixeleye breakpoints`).
const BREAKPOINTS_ONLY = process.env['STORYBOOK_BREAKPOINTS'] === 'true';

const config: StorybookConfig = {
  stories: BREAKPOINTS_ONLY
    ? ['../libs/**/*.breakpoints.stories.ts', '../apps/**/*.breakpoints.stories.ts']
    : ['../libs/**/*.stories.@(ts|mdx)', '../apps/**/*.stories.@(ts|mdx)'],
  addons: [],
  framework: {
    name: getAbsolutePath('@storybook/angular'),
    options: {},
  },
  staticDirs: [
    { from: '../apps/dsp-app/src/assets', to: '/assets' },
    // Media fixtures for the audio/video/image stories, served same-origin so that
    // no story reaches out to iiif.dev, iiif.stage or a public CDN, whose speed and
    // uptime a snapshot must not depend on (DEV-7238). Reuses the fixtures the
    // Cypress suite already commits.
    { from: '../apps/dsp-app/cypress/uploads', to: '/storybook-media' },
    // pdf.js's worker, which ng2-pdf-viewer would otherwise load from cdn.jsdelivr.net;
    // `preview.ts` points it here. pdfjs-dist is pinned to ng2-pdf-viewer's exact version.
    { from: '../node_modules/pdfjs-dist/legacy/build', to: '/pdfjs' },
  ],
  // The Angular webpack pipeline and Storybook's webpack5 builder both emit *.map
  // assets for the preview bundles, producing "Multiple assets emit different content
  // to the same filename <chunk>.iframe.bundle.js.map" conflicts that break the build.
  // Source maps are not needed for the interaction-test build, so disable devtool and
  // strip any SourceMapDevToolPlugin to make map emission deterministically off.
  webpackFinal: async webpackConfig => {
    webpackConfig.devtool = false;
    webpackConfig.plugins = (webpackConfig.plugins ?? []).filter(
      plugin => !/SourceMapDevToolPlugin/.test(plugin?.constructor?.name ?? '')
    );
    return webpackConfig;
  },
};

export default config;

function getAbsolutePath(value: string): any {
  return dirname(fileURLToPath(import.meta.resolve(`${value}/package.json`)));
}
