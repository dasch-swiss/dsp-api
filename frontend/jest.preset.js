const { sourceSwcOptions } = require('./tools/jest/swc-options');

module.exports = {
  testEnvironment: 'jsdom',
  // Load the CommonJS build of packages that also export a browser ESM build.
  testEnvironmentOptions: {
    customExportConditions: ['node', 'require', 'default'],
  },
  testMatch: ['**/?(*.)+(spec|test).?([mc])[jt]s?(x)'],
  moduleFileExtensions: ['ts', 'js', 'mts', 'mjs', 'cts', 'cjs', 'html'],
  resolver: require.resolve('./jest.resolver.js'),
  moduleNameMapper: {
    '^(ckeditor5-custom-build|@ckeditor/ckeditor5-watchdog/.+)$': require.resolve('./tools/jest/ckeditor-stub'),
  },
  setupFiles: ['reflect-metadata'],
  transform: {
    '/node_modules/.+\\.(mjs|js)$': require.resolve('./tools/jest/package-transformer'),
    '^.+\\.(ts|mjs|js)$': ['@swc/jest', sourceSwcOptions],
    '^.+\\.(html|svg)$': [
      'jest-preset-angular',
      {
        tsconfig: '<rootDir>/tsconfig.spec.json',
        stringifyContentPathRegex: '\\.(html|svg)$',
      },
    ],
  },
  // `.pnpm/` is pnpm's store and `.aspect_rules_js/` Bazel's: the store directory is skipped
  // and the package's own `node_modules/<name>` segment decides.
  transformIgnorePatterns: [
    'node_modules/(?!\\.pnpm/|\\.aspect_rules_js/|.*\\.mjs$|@angular|@dasch-swiss|@ckeditor|@ngx|@sentry|lodash-es|ngx-color-picker|uuid)',
  ],
  setupFilesAfterEnv: ['<rootDir>/src/test-setup.ts'],
  snapshotSerializers: [
    'jest-preset-angular/build/serializers/no-ng-attributes',
    'jest-preset-angular/build/serializers/ng-snapshot',
    'jest-preset-angular/build/serializers/html-comment',
  ],
};
