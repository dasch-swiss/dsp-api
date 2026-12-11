# Changelog

## [13.0.0](https://github.com/dasch-swiss/dsp-api/compare/dsp-js-v12.0.1...dsp-js-v13.0.0) (2026-12-11)


### ⚠ BREAKING CHANGES

* release 14.0.0 with the new table view (DEV-7494) (dasch-swiss/dsp-app#3579)

### Maintenances

* AI-readiness follow-ups on the Bazel build: strict shell, visibility checks, knip (DEV-7868) (dasch-swiss/dsp-app[#3622](https://github.com/dasch-swiss/dsp-api/issues/3622)) ([1c9426f](https://github.com/dasch-swiss/dsp-api/commit/1c9426fd07d9884e61cc1fadfcf08ca19f069fba))
* **build-toolchain:** Build the app from the root Bazel module (DEV-8148) ([5eedf84](https://github.com/dasch-swiss/dsp-api/commit/5eedf846d77a28559c2617afbae38c2cd26041c2))
* **ci:** Empty commit to give pixeleye a base branch (DEV-7238) (dasch-swiss/dsp-app[#3444](https://github.com/dasch-swiss/dsp-api/issues/3444)) ([411b540](https://github.com/dasch-swiss/dsp-api/commit/411b54059085b6738b3032c2d490506b5345d8eb))
* **ci:** Release, publish and deploy the app from dsp-api (DEV-8148) ([93b43b2](https://github.com/dasch-swiss/dsp-api/commit/93b43b2624dcfdf9c63ab6341c5ff58c08ff4433))
* Clear knip's unused exports and make them fail CI (DEV-7917) (dasch-swiss/dsp-app[#3624](https://github.com/dasch-swiss/dsp-api/issues/3624)) ([8af4f7c](https://github.com/dasch-swiss/dsp-api/commit/8af4f7cbadb517f8adba85028cfb66923f483637))
* Convert NX lint/test targets to inferred + align Node engines floor (DEV-6686) (dasch-swiss/dsp-app[#3196](https://github.com/dasch-swiss/dsp-api/issues/3196)) ([1dc7a42](https://github.com/dasch-swiss/dsp-api/commit/1dc7a427a46a0ed3cd582a2362bd3c2cd6439280))
* **deps:** Update prettier 3.8.5 → 3.9.5 and reformat (dasch-swiss/dsp-app[#3249](https://github.com/dasch-swiss/dsp-api/issues/3249)) ([c367f29](https://github.com/dasch-swiss/dsp-api/commit/c367f299bcdac23b447a0d5cbbe54cfc73593d45))
* Enable unused-imports lint rule at error and clear all 80 violations (dasch-swiss/dsp-app[#3439](https://github.com/dasch-swiss/dsp-api/issues/3439)) ([9f2ab8f](https://github.com/dasch-swiss/dsp-api/commit/9f2ab8fef94ec07c1cdbb91c9b24ad0f9f7ac96a))
* **frontend:** Import the dsp-app history into frontend/ ([a424a61](https://github.com/dasch-swiss/dsp-api/commit/a424a6144b0b3c35fc4e77053f10f22389dab639))
* Migrate dsp-app to ESLint 9 flat config + ts-eslint 8 (DEV-6685) (dasch-swiss/dsp-app[#3190](https://github.com/dasch-swiss/dsp-api/issues/3190)) ([1595b17](https://github.com/dasch-swiss/dsp-api/commit/1595b17dfedc1ec6a64cd1b6e9005153773f6513))
* Remove the active/inactive project concept from dsp-app (dasch-swiss/dsp-app[#3397](https://github.com/dasch-swiss/dsp-api/issues/3397)) ([755af38](https://github.com/dasch-swiss/dsp-api/commit/755af38f7db763e5ce5998432aa8b9f84c8e680c))
* Replace Nx with Bazel as the build system (DEV-7767) (dasch-swiss/dsp-app[#3605](https://github.com/dasch-swiss/dsp-api/issues/3605)) ([1da411b](https://github.com/dasch-swiss/dsp-api/commit/1da411b2e19e6abb880534cb616f8dc92ec59d4c))
* Upgrade Angular to v21 and NX to v23 (DEV-5699) (dasch-swiss/dsp-app[#3189](https://github.com/dasch-swiss/dsp-api/issues/3189)) ([d038115](https://github.com/dasch-swiss/dsp-api/commit/d03811549520bc1ea7c0caf38b402696fe4c2c61))


### Documentation

* **dsp-js:** Say where the package is built, in its npm README (DEV-8496) ([9ffc808](https://github.com/dasch-swiss/dsp-api/commit/9ffc80800629a91fd8a2eea76d69cac4394a8bf4))
* **frontend:** Describe the app as a directory of dsp-api, and fix its markdownlint findings (DEV-8496) ([9d71634](https://github.com/dasch-swiss/dsp-api/commit/9d7163483ce62809ed24a7ff41150adce3bffb07))
* **frontend:** Map the deploy retry pieces in ARCH-MAP.md (DEV-8191) ([2040f23](https://github.com/dasch-swiss/dsp-api/commit/2040f23a9c84f5d80579178ba3852b0f034bf24f))


### Enhancements

* Add resource-side legal metadata UI (DEV-6663) (dasch-swiss/dsp-app[#3178](https://github.com/dasch-swiss/dsp-api/issues/3178)) ([961d80c](https://github.com/dasch-swiss/dsp-api/commit/961d80c6b966209b52ff13c3deb2d1476ba9a11e))
* Add support for `RegionPreviewValues` (DEV-6757) (dasch-swiss/dsp-app[#3240](https://github.com/dasch-swiss/dsp-api/issues/3240)) ([e4dba2f](https://github.com/dasch-swiss/dsp-api/commit/e4dba2f2c601de4eb8386018699e61518001f149))
* Adopt matchFulltext in the redesigned advanced search (DEV-6715) (dasch-swiss/dsp-app[#3235](https://github.com/dasch-swiss/dsp-api/issues/3235)) ([fef01c2](https://github.com/dasch-swiss/dsp-api/commit/fef01c2a7bba222f9464944dc409837252553f79))
* Display entities in the current language (DEV-6627) (dasch-swiss/dsp-app[#3174](https://github.com/dasch-swiss/dsp-api/issues/3174)) ([20b96a2](https://github.com/dasch-swiss/dsp-api/commit/20b96a20d586523ed1df28631993c75e6f984b00))
* **dsp-js:** Read whether a project offers resource descriptions (DEV-8164) ([a85f5c9](https://github.com/dasch-swiss/dsp-api/commit/a85f5c95a265d6b59731530f76d0122d5257b8ad))
* **dsp-js:** Resend requests refused during a deploy, opt-in (DEV-8191) ([9420017](https://github.com/dasch-swiss/dsp-api/commit/9420017c7b231f816eeefe2a62fde622ac0d6ba2))
* Multi-language list-node labels with reactive language switch (DEV-6555) (dasch-swiss/dsp-app[#3211](https://github.com/dasch-swiss/dsp-api/issues/3211)) ([2f4d757](https://github.com/dasch-swiss/dsp-api/commit/2f4d7579080cd462e5ee090341ea8a0cc26589e9))
* Release 14.0.0 with the new table view (DEV-7494) (dasch-swiss/dsp-app[#3579](https://github.com/dasch-swiss/dsp-api/issues/3579)) ([18eafab](https://github.com/dasch-swiss/dsp-api/commit/18eafab923ec8495e06c990daf5256d992ed72fc))
* Support the geolocation value type in dsp-js and dsp-app (DEV-7286) (dasch-swiss/dsp-app[#3448](https://github.com/dasch-swiss/dsp-api/issues/3448)) ([7b0c4af](https://github.com/dasch-swiss/dsp-api/commit/7b0c4af237cba8a4d05db950a970f9fef01408d2))
* Translate advanced search and its displayed classes and properties (DEV-6645) (dasch-swiss/dsp-app[#3177](https://github.com/dasch-swiss/dsp-api/issues/3177)) ([a031a9d](https://github.com/dasch-swiss/dsp-api/commit/a031a9dd771649616f7b6bf4ef87bb7d9833c68f))


### Bug Fixes

* CJS interop fixes after application builder upgrade (dasch-swiss/dsp-app[#3204](https://github.com/dasch-swiss/dsp-api/issues/3204)) ([4f940be](https://github.com/dasch-swiss/dsp-api/commit/4f940be7cb74693b24c597e410e4e8a993f3319c))
* **dsp-js:** Keep a value's property comment instead of its label (DEV-7245) ([bd02140](https://github.com/dasch-swiss/dsp-api/commit/bd02140162a0b720be134b0ea90b66cf693d8ab6))
* Guard hasDescription property from being displayed for all but s… (dasch-swiss/dsp-app[#3484](https://github.com/dasch-swiss/dsp-api/issues/3484)) ([0618e49](https://github.com/dasch-swiss/dsp-api/commit/0618e49ac435a5c7c7ab842f35cafbb53012f860))


### Performance Improvements

* **resource-editor:** Stop resolving list nodes over HTTP, derive the list root from the ontology (DEV-6876) (dasch-swiss/dsp-app[#3308](https://github.com/dasch-swiss/dsp-api/issues/3308)) ([1643fb6](https://github.com/dasch-swiss/dsp-api/commit/1643fb673c9952fbb4e8b34f663610235f6b1c8e))

## [12.0.1](https://github.com/dasch-swiss/dsp-app/compare/dsp-js-v12.0.0...dsp-js-v12.0.1) (2026-06-15)


### Bug Fixes

* streamline translations with current language (DEV-6607) ([#3115](https://github.com/dasch-swiss/dsp-app/issues/3115)) ([8b6bc68](https://github.com/dasch-swiss/dsp-app/commit/8b6bc68d656aeb6bef20ab81cbeea42cb64d3d86))

## [12.0.0](https://github.com/dasch-swiss/dsp-app/compare/dsp-js-v11.0.0...dsp-js-v12.0.0) (2026-04-24)


### ⚠ BREAKING CHANGES

* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900))

### Enhancements

* **property-value:** display list node description (DEV-5621) ([#2927](https://github.com/dasch-swiss/dsp-app/issues/2927)) ([b5f1b60](https://github.com/dasch-swiss/dsp-app/commit/b5f1b6021ea0b3934916e56dc04242a9f59f120f))


### Maintenances

* add storybook and stories on UI components ([#2958](https://github.com/dasch-swiss/dsp-app/issues/2958)) ([8094b65](https://github.com/dasch-swiss/dsp-app/commit/8094b650d9770146714be7df1bb77b923bb51f8f))
* audit and clean up deprecated/redundant dependencies ([#2991](https://github.com/dasch-swiss/dsp-app/issues/2991)) ([e0ddac8](https://github.com/dasch-swiss/dsp-app/commit/e0ddac86e87d0121ea971b41f7b297b2861d6c7c))
* **dsp-js:** align eslint rules ([#2923](https://github.com/dasch-swiss/dsp-app/issues/2923)) ([3e9067d](https://github.com/dasch-swiss/dsp-app/commit/3e9067d9454cd9745c7092ba42701c52dd03cd13))
* **dsp-js:** configure monorepo NPM publishing (DEV-6089) ([#2928](https://github.com/dasch-swiss/dsp-app/issues/2928)) ([f3cd427](https://github.com/dasch-swiss/dsp-app/commit/f3cd427d60168442cbf47a6ae0e82f46c582ca9a))
* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900)) ([2046176](https://github.com/dasch-swiss/dsp-app/commit/2046176aae7b9e5a9d78927ceac3335f961ed3ef))
* **main:** release dsp-js 11.0.0 ([#2931](https://github.com/dasch-swiss/dsp-app/issues/2931)) ([0614030](https://github.com/dasch-swiss/dsp-app/commit/06140304631cca08d1035cf3179954378f9374e8))
* remove yalc references after dsp-js integration ([#2919](https://github.com/dasch-swiss/dsp-app/issues/2919)) ([32f729c](https://github.com/dasch-swiss/dsp-app/commit/32f729cecf21a576509022afb1e9edd5895fdf0f))

## [11.0.0](https://github.com/dasch-swiss/dsp-app/compare/dsp-js-v10.10.1...dsp-js-v11.0.0) (2026-03-26)


### ⚠ BREAKING CHANGES

* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900))

### Enhancements

* **property-value:** display list node description (DEV-5621) ([#2927](https://github.com/dasch-swiss/dsp-app/issues/2927)) ([b5f1b60](https://github.com/dasch-swiss/dsp-app/commit/b5f1b6021ea0b3934916e56dc04242a9f59f120f))


### Maintenances

* **dsp-js:** align eslint rules ([#2923](https://github.com/dasch-swiss/dsp-app/issues/2923)) ([3e9067d](https://github.com/dasch-swiss/dsp-app/commit/3e9067d9454cd9745c7092ba42701c52dd03cd13))
* **dsp-js:** configure monorepo NPM publishing (DEV-6089) ([#2928](https://github.com/dasch-swiss/dsp-app/issues/2928)) ([f3cd427](https://github.com/dasch-swiss/dsp-app/commit/f3cd427d60168442cbf47a6ae0e82f46c582ca9a))
* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900)) ([2046176](https://github.com/dasch-swiss/dsp-app/commit/2046176aae7b9e5a9d78927ceac3335f961ed3ef))
* remove yalc references after dsp-js integration ([#2919](https://github.com/dasch-swiss/dsp-app/issues/2919)) ([32f729c](https://github.com/dasch-swiss/dsp-app/commit/32f729cecf21a576509022afb1e9edd5895fdf0f))
