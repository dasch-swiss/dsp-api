import { mkdir, readdir, readFile, writeFile } from 'node:fs/promises';
import { join, resolve } from 'node:path';
import { transformAsync } from '@babel/core';
import { needsLinking } from '@angular/compiler-cli/linker';
import linkerPlugin from '@angular/compiler-cli/linker/babel';
import { transform } from '@swc/core';
import transformer from './package-transformer.js';
import swcOptions from './swc-options.js';

const link = async (filename, source) => {
  if (!needsLinking(filename, source)) {
    return source;
  }
  const { code } = await transformAsync(source, {
    filename,
    compact: false,
    configFile: false,
    babelrc: false,
    plugins: [[linkerPlugin, { linkerJitMode: true }]],
  });
  return code;
};

const [outputDirectory, ...packageDirectories] = process.argv.slice(2);
await mkdir(outputDirectory, { recursive: true });
for (const directory of packageDirectories) {
  const files = await readdir(directory, { recursive: true });
  for (const file of files.filter(name => /^fesm\d+\/.*\.mjs$/.test(name))) {
    const filename = resolve(directory, file);
    const source = await readFile(filename, 'utf8');
    const { code } = await transform(await link(filename, source), {
      ...swcOptions.packageSwcOptions,
      filename,
      module: { type: 'commonjs' },
    });
    await writeFile(join(outputDirectory, transformer.compiledFileName(source)), code);
  }
}
