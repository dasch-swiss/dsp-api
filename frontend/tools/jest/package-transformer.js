const { createHash } = require('node:crypto');
const { existsSync, readFileSync } = require('node:fs');
const { join } = require('node:path');
const { createTransformer } = require('@swc/jest');
const { packageSwcOptions } = require('./swc-options');

const COMPILED_PACKAGES = join(__dirname, 'compiled-packages');

const compiledFileName = source => `${createHash('sha1').update(source).digest('hex')}.js`;

const assertCompiled = (source, filename) => {
  if (process.env.TEST_TARGET && source.includes('ɵɵngDeclare')) {
    throw new Error(
      `${filename} is only partially compiled, so Angular would compile it again for every spec file. ` +
        'Add its package to _ANGULAR_PACKAGES in frontend/tools/jest/BUILD.bazel; if it is listed, ' +
        'compile-packages.mjs did not find the file.'
    );
  }
};

module.exports = {
  compiledFileName,
  createTransformer: () => {
    const swc = createTransformer(packageSwcOptions);
    return {
      ...swc,
      process: (source, filename, options) => {
        const compiled = join(COMPILED_PACKAGES, compiledFileName(source));
        if (existsSync(compiled)) {
          return { code: readFileSync(compiled, 'utf8') };
        }
        assertCompiled(source, filename);
        return swc.process(source, filename, options);
      },
    };
  },
};
