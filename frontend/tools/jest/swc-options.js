const { swcAngularPreset } = require('@jscutlery/swc-angular');

const preset = swcAngularPreset({ useDefineForClassFields: false });
const { plugins, ...experimental } = preset.jsc.experimental;

const withExperimental = options => ({ ...preset, jsc: { ...preset.jsc, experimental: options } });

module.exports = {
  // SWC resolves a plugin named by package from process.cwd()/node_modules, which Bazel's runfiles do
  // not have, and writes its plugin cache beside it; pass the plugin by path and cache under TEST_TMPDIR.
  sourceSwcOptions: withExperimental({
    ...experimental,
    plugins: plugins.map(([plugin, options]) => [require.resolve(plugin), options]),
    ...(process.env.TEST_TMPDIR ? { cacheRoot: `${process.env.TEST_TMPDIR}/swc` } : {}),
  }),
  packageSwcOptions: withExperimental(experimental),
};
