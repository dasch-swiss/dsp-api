# Changelog

## [14.7.0](https://github.com/dasch-swiss/dsp-api/compare/dsp-app-v14.6.0...dsp-app-v14.7.0) (2026-12-23)


### Maintenances

* **ci:** Compare a stacked PR's snapshots against main when its base has no Pixeleye build (DEV-8605) ([a3e85d3](https://github.com/dasch-swiss/dsp-api/commit/a3e85d338a7576ea314e0cc9a20a43a984bacf56))
* **ci:** Keep a PR's Pixeleye approvals across a rebase (DEV-8605) ([6133144](https://github.com/dasch-swiss/dsp-api/commit/6133144bb9312c79eba36efa605e89c79fb69dbc))
* **ci:** Serve PR previews from one host through a preview router (DEV-8582) ([5b9da6b](https://github.com/dasch-swiss/dsp-api/commit/5b9da6be8a439404960ba5a2af73a95ba88bee3d))


### Documentation

* **frontend:** Map the edu-ID sign-in in frontend/ARCH-MAP.md (DEV-8626) ([556adcd](https://github.com/dasch-swiss/dsp-api/commit/556adcd218544871fcefebb08aa79534982e29ff))


### Enhancements

* **app-common-to-move:** Offer "Sign in with edu-ID" in the login menu behind allowEduIdLogin (DEV-8626) ([38d4e1b](https://github.com/dasch-swiss/dsp-api/commit/38d4e1b586351075a6cd59646e9899d480182f50))
* **config:** Add the allowEduIdLogin feature flag, off by default (DEV-8626) ([f1b244c](https://github.com/dasch-swiss/dsp-api/commit/f1b244c2818f0cab73cb6fa68061f8b362fb88b1))
* **dsp-app:** Route auth/callback to the edu-ID callback page behind allowEduIdLogin (DEV-8626) ([0a376db](https://github.com/dasch-swiss/dsp-api/commit/0a376dbbb69b297c62df608dd9b5d565f74a4440))
* **frontend:** Add EduIdApiService for the edu-ID handoff code exchange (DEV-8626) ([909c859](https://github.com/dasch-swiss/dsp-api/commit/909c85959df7dff84037c865040d53ce44c7d9a2))
* **frontend:** Fetch the edu-ID claims in EduIdApiService (DEV-8626) ([4f63ce3](https://github.com/dasch-swiss/dsp-api/commit/4f63ce3a7fb3fbd41f401ee6b01948f7057639ea))
* **ontology:** System admins lift a project's description property to knora-base:hasDescription (DEV-7437) ([49007c3](https://github.com/dasch-swiss/dsp-api/commit/49007c39715842c8918a5d78e7457c4a381bbf8a))
* **resource-editor:** Allow several resource descriptions, with one open when creating a resource (DEV-8163) ([320f4fa](https://github.com/dasch-swiss/dsp-api/commit/320f4fa6d6affbd686dd0a5b29b36f82812a1c68))
* **security:** Show a user the claims of their last edu-ID sign-in (DEV-8626) ([9b18eb2](https://github.com/dasch-swiss/dsp-api/commit/9b18eb2759357c37e834c74db219e49072fcf345))
* **security:** Sign in with edu-ID through the /oidc routes (DEV-8626) ([811267e](https://github.com/dasch-swiss/dsp-api/commit/811267e52fb63e125fa97b0f6c113548fee558bd))
* **session:** Sign in with an edu-ID handoff code (DEV-8626) ([e64d1a1](https://github.com/dasch-swiss/dsp-api/commit/e64d1a12460a086d8d290c64388e580b6ae767a5))
* **user:** Add the edu-ID callback page (DEV-8626) ([af44a1c](https://github.com/dasch-swiss/dsp-api/commit/af44a1c53e07763fa6efc33e64ce5d751f3eb26a))
* **user:** Show the edu-ID claims on the user page behind allowEduIdLogin (DEV-8626) ([8c43feb](https://github.com/dasch-swiss/dsp-api/commit/8c43febbcc3024d1f84b1bb084b27471394895fc))


### Bug Fixes

* **ci:** Push the app's :latest index instead of reading back the fresh tag ([88edfd2](https://github.com/dasch-swiss/dsp-api/commit/88edfd2707819a10bb571015afe5a8af31b4b100))
* **frontend:** Resolve asset, config and in-app links against the base href (DEV-8582) ([b34f237](https://github.com/dasch-swiss/dsp-api/commit/b34f237e05e37962ba8b6d874882a6ebc11b7267))

## [14.6.0](https://github.com/dasch-swiss/dsp-api/compare/dsp-app-v14.5.0...dsp-app-v14.6.0) (2026-12-15)


### Maintenances

* **ci:** Run no app suite for a non-CI app workflow or the app docs alone (DEV-8573) ([fbcf7e5](https://github.com/dasch-swiss/dsp-api/commit/fbcf7e55b5b36381dcb1c4f5fea781265be5a188))
* **project:** Remove the class side panel nothing opens in Data models (DEV-8482) ([76d7ce6](https://github.com/dasch-swiss/dsp-api/commit/76d7ce668791e0073c34c07a68ed08126ffe78f5))


### Enhancements

* **project:** Keep classes in place when the Data models diagram is filtered (DEV-8583) ([653980e](https://github.com/dasch-swiss/dsp-api/commit/653980e878528d62e50ace64074768766c44e58f))
* **project:** Remove the filter banner from the Data models diagram (DEV-8583) ([de761fd](https://github.com/dasch-swiss/dsp-api/commit/de761fdac22d9f1639c472c6126653cef0e12a19))


### Bug Fixes

* **frontend:** List vocabularies alphabetically in the property form's list picker (DEV-8157) ([aef1682](https://github.com/dasch-swiss/dsp-api/commit/aef168212f61c49640bdea90c7713ba3446c1522))
* **frontend:** Make snackbars opaque, with a white button on the default one (DEV-8580) ([c27b68e](https://github.com/dasch-swiss/dsp-api/commit/c27b68e861eb1df5796c308a31dad1c70258b705))
* **frontend:** Name the super-classes and subclasses in the way of a cardinality change by their labels, and link their data models (DEV-8584) ([03bc6ac](https://github.com/dasch-swiss/dsp-api/commit/03bc6ac678007e45c15925c949a61d7dccd1ac2c))
* **frontend:** Save a cardinality in Data models without a snackbar (DEV-8580) ([1faa9fd](https://github.com/dasch-swiss/dsp-api/commit/1faa9fd46bb06ff11fa0fcfc06b8147fb5ef168f))
* **frontend:** Say why a controlled vocabulary item cannot be deleted, and name it (DEV-8154) ([33502ef](https://github.com/dasch-swiss/dsp-api/commit/33502ef816b371aface14d341ab816a0017469e6))
* **project:** Keep rows still while a property is dragged, and block edits while the new order saves (DEV-8482) ([7eb2dd7](https://github.com/dasch-swiss/dsp-api/commit/7eb2dd74147479ecc5152e87152fea0d45447e84))
* **project:** Keep the bottom border of the last row in the Data models properties table ([34cfeed](https://github.com/dasch-swiss/dsp-api/commit/34cfeede00b0b5953b909548745a2b574b8b1436))
* **project:** List controlled vocabularies alphabetically in Data models (DEV-8157) ([2b91ae8](https://github.com/dasch-swiss/dsp-api/commit/2b91ae88e64959f5321cb6e54ffb495c83066563))
* **project:** Say a data model has no classes or properties yet instead of "Nothing matches the search" ([5b96b33](https://github.com/dasch-swiss/dsp-api/commit/5b96b33a60a024cfed6925b69b5dcd8769239ec3))
* **project:** Say a project has no data model yet, and offer no class or property to create (DEV-8579) ([8dcaaa8](https://github.com/dasch-swiss/dsp-api/commit/8dcaaa856d7d4650af0fa838f62c3ab74854935b))

## [14.5.0](https://github.com/dasch-swiss/dsp-api/compare/dsp-app-v14.4.0...dsp-app-v14.5.0) (2026-12-14)


### Maintenances

* **ci:** Deploy no app preview from a draft PR or a title or body edit (DEV-8553) ([24a42d1](https://github.com/dasch-swiss/dsp-api/commit/24a42d1674245aae49f9b793e6671c6ab406dd49))
* **ci:** Let Dependabot move the SHA-pinned actions monthly (DEV-8494) ([5e0e214](https://github.com/dasch-swiss/dsp-api/commit/5e0e2147eb72a998f637f5f22f3f8abf9e8683d8))
* **deps:** Lift the app's dev dependencies out of the ranges Dependabot flags (DEV-8495) ([2233a6e](https://github.com/dasch-swiss/dsp-api/commit/2233a6ee5eca6ce00289a6a86742aa5c7109dab1))
* **frontend:** Remove the files the move left behind in frontend/ (DEV-8496) ([58ec3d2](https://github.com/dasch-swiss/dsp-api/commit/58ec3d2a6e99749ec0565018bd34455b0f4091f7))


### Documentation

* **docs:** Move the commit conventions to docs/ and drop the append-only ADR rule (DEV-8186) ([53c1a92](https://github.com/dasch-swiss/dsp-api/commit/53c1a92521cbb3c6533285c0b5b0db82f9e1f94a))
* **frontend:** Describe the app as a directory of dsp-api, and fix its markdownlint findings (DEV-8496) ([9d71634](https://github.com/dasch-swiss/dsp-api/commit/9d7163483ce62809ed24a7ff41150adce3bffb07))
* **frontend:** Name only public repositories in frontend ADR-0007 (DEV-8186) ([3cd162c](https://github.com/dasch-swiss/dsp-api/commit/3cd162c173fffa2a7554b978a17880c19a7e864a))


### Enhancements

* **admin:** Store a per-project setting for whether resource descriptions are switched on (DEV-8161) ([d3c3f6a](https://github.com/dasch-swiss/dsp-api/commit/d3c3f6a20b71730816718a47e8dee0400bbac34b))
* **data-browser:** Show the description column only in switched-on projects (DEV-8163) ([f7b2326](https://github.com/dasch-swiss/dsp-api/commit/f7b23268c40b646f8b47ba638195c9e29aa94808))
* **frontend:** Add Stadt.Geschichte.Basel (0856) project cover image ([6bf1d24](https://github.com/dasch-swiss/dsp-api/commit/6bf1d241a9c061c3ae22a5fd22cf2d57c087975d))
* **project:** Let system admins switch resource descriptions on for a project (DEV-8164) ([9751b24](https://github.com/dasch-swiss/dsp-api/commit/9751b2477d3076d1f86ce2064abaf5c26973a654))
* **project:** List the resource description in the data model of a switched-on project (DEV-8163) ([6b8fbc4](https://github.com/dasch-swiss/dsp-api/commit/6b8fbc4565bfe14178ea17d40e5bf52d49ba0d4d))
* **project:** Pass the project's description setting to the create-resource form (DEV-8163) ([b2f9364](https://github.com/dasch-swiss/dsp-api/commit/b2f93647f2310fdb1e1d93fd2781b5c90c53a094))
* **resource-editor:** Add the elevation to the geolocation editor and viewer (DEV-8499) ([4e796d4](https://github.com/dasch-swiss/dsp-api/commit/4e796d4493804605b30ef0d0fad925f05d6b2448))
* **resource-editor:** Offer adding a resource description only while the resource has none (DEV-8163) ([2a22546](https://github.com/dasch-swiss/dsp-api/commit/2a225463e9722cd9ecd24e07e37e76bcee574bba))
* **resource-editor:** Offer one collapsed description when creating a resource in a switched-on project (DEV-8163) ([1bd4ff4](https://github.com/dasch-swiss/dsp-api/commit/1bd4ff402995810d8edbf7bde042a5b1c6bd372b))
* **resource-editor:** Show existing resource descriptions and offer one where the project allows it (DEV-8163) ([3d85f32](https://github.com/dasch-swiss/dsp-api/commit/3d85f32c6148132d4170c372d4df0a73b9dd2e14))
* **system:** Edit a project from the projects list with one click ([b0b54e3](https://github.com/dasch-swiss/dsp-api/commit/b0b54e3edd929a7cbbab527ad094f502801caf89))


### Bug Fixes

* **frontend:** Change a cardinality in the Data models tab as the former tab did, by its dialog only ([30bac52](https://github.com/dasch-swiss/dsp-api/commit/30bac52454638192192515acd0b867eb27088a88))
* **frontend:** Save cardinality changes on classes with link properties, and show the API's refusal (DEV-8483) ([fb44357](https://github.com/dasch-swiss/dsp-api/commit/fb44357e496a32cfc4d5d789c3d0a55be6b45020))
* **frontend:** Show the clicked vocabulary's items when switching lists (DEV-8485) ([6d2d539](https://github.com/dasch-swiss/dsp-api/commit/6d2d539ce700ed5c431b88bec796c8dcdb068e0f))
* **pixeleye:** Restart the backend before its RabbitMQ channels run out ([cecfd16](https://github.com/dasch-swiss/dsp-api/commit/cecfd16e0e354562adaabe8acb97f2cb07756329))
* **project:** Show a class's description when hovering its card title in Data models (DEV-8484) ([6fa6aff](https://github.com/dasch-swiss/dsp-api/commit/6fa6affaad3ecff1c27994ff99e9e7e08636d349))
* **resource-editor:** Hide the canvas pdf.js adds below the page (DEV-8491) ([c5f696c](https://github.com/dasch-swiss/dsp-api/commit/c5f696c7b20c5f6c7f8bc78e496c5743a04f3cea))
* **resource-editor:** Make the permission banners compact, with the close button at the edge (DEV-8486) ([b6e61aa](https://github.com/dasch-swiss/dsp-api/commit/b6e61aace584e6e552bffb9f41a89d548c48d3bf))
* **resource-editor:** Show the access-restricted banner when a value is restricted, not the resource (DEV-6579) ([2f5138f](https://github.com/dasch-swiss/dsp-api/commit/2f5138fe1ac79816cf9ba455ac8405da27adb53a))


### Performance Improvements

* **build-toolchain:** Read the stamped BuildInfo values at runtime ([01c7da8](https://github.com/dasch-swiss/dsp-api/commit/01c7da8e9cac19a05701a2ebb02d48462401634d))
* **ci:** Capture the Pixeleye snapshots in shards on the NativeLink workers ([1c2f280](https://github.com/dasch-swiss/dsp-api/commit/1c2f28061e122c3593b5d2d08311721e16342569))
* **ci:** Capture the Pixeleye snapshots with Playwright and upload them in batches ([60f9a74](https://github.com/dasch-swiss/dsp-api/commit/60f9a741d0bfa636df7fcff114443389a762f7d4))


### Tests

* **build-tooling:** Serve pdf.js's worker from the Storybook ([48c53b5](https://github.com/dasch-swiss/dsp-api/commit/48c53b52db5cf6f9f15682cdc2d3a10c62bcf6b5))
* **dsp-app-e2e:** Close the create-class dialog by its own backdrop (DEV-8497) ([f349fda](https://github.com/dasch-swiss/dsp-api/commit/f349fda29c12acf8ce594656ed60535461a13a48))
* **search-filters:** Wait for the link-value results before the snapshot ([05c48b1](https://github.com/dasch-swiss/dsp-api/commit/05c48b163f8463f88cb703e699b57e990251870f))

## [14.4.0](https://github.com/dasch-swiss/dsp-api/compare/dsp-app-v14.3.0...dsp-app-v14.4.0) (2026-12-07)


### Maintenances

* **build-toolchain:** Build the app from the root Bazel module (DEV-8148) ([5eedf84](https://github.com/dasch-swiss/dsp-api/commit/5eedf846d77a28559c2617afbae38c2cd26041c2))
* **ci:** Release, publish and deploy the app from dsp-api (DEV-8148) ([93b43b2](https://github.com/dasch-swiss/dsp-api/commit/93b43b2624dcfdf9c63ab6341c5ff58c08ff4433))
* **ci:** Remove the app's OpenAPI spec sync and its bot approval (DEV-8149) ([ed6617c](https://github.com/dasch-swiss/dsp-api/commit/ed6617c3fbf9888fc4a6b4b3a84a175f1855626e))
* **ci:** Run only the checks a change can affect (DEV-8178) ([1bb214a](https://github.com/dasch-swiss/dsp-api/commit/1bb214a8b9f8a0a6d47a3142d0cbacfb8bdca966))
* **ci:** Run the app's CI and bot workflows from dsp-api (DEV-8148) ([5f0f1bc](https://github.com/dasch-swiss/dsp-api/commit/5f0f1bcae095d12f28399514197d22aca06d1370))
* **frontend:** Import the dsp-app history into frontend/ ([a424a61](https://github.com/dasch-swiss/dsp-api/commit/a424a6144b0b3c35fc4e77053f10f22389dab639))
* **frontend:** Run the app's commands from frontend/ in the root flake's shell (DEV-8148) ([d81b1a7](https://github.com/dasch-swiss/dsp-api/commit/d81b1a7eec77b58d9b4d634253b1308b7c4aa77e))
* **fuseki:** Keep the Fuseki image digest stable across releases (DEV-8190) ([4fcf3d6](https://github.com/dasch-swiss/dsp-api/commit/4fcf3d6b8c70e40a05eb76134ae0f861244eab79))
* **open-api:** Bump dsp-api spec v41.0.0-2-g3d4a075 → v41.1.0 (dasch-swiss/dsp-app[#3648](https://github.com/dasch-swiss/dsp-api/issues/3648)) ([7039850](https://github.com/dasch-swiss/dsp-api/commit/7039850d15fb357f789b7ddb1f98eb507614a16b))


### Documentation

* **frontend:** Describe the client and E2E built from the same commit (DEV-8149) ([78c869f](https://github.com/dasch-swiss/dsp-api/commit/78c869f7cde64fae8c46d80d63f8bad3ff567eaa))
* **frontend:** Map the deploy retry pieces in ARCH-MAP.md (DEV-8191) ([2040f23](https://github.com/dasch-swiss/dsp-api/commit/2040f23a9c84f5d80579178ba3852b0f034bf24f))
* **frontend:** Point readers and agents at the app in frontend/ (DEV-8148) ([f58ad5d](https://github.com/dasch-swiss/dsp-api/commit/f58ad5de57b7adb97197b5db40c1cfae8c21af54))


### Enhancements

* **app,api:** Answer 503 with Retry-After while Fuseki is unreachable (DEV-8190) ([9403094](https://github.com/dasch-swiss/dsp-api/commit/9403094f40325b1dae240eeb1e3e0ccfdaa53074))
* **config:** Turn on the dsp-js retry policy for the app (DEV-8191) ([5de2516](https://github.com/dasch-swiss/dsp-api/commit/5de2516045d5cd5b2e294599c0142d42b213401d))
* **dsp-app:** Resend app requests that DSP-API refused during a deploy (DEV-8191) ([74c6b71](https://github.com/dasch-swiss/dsp-api/commit/74c6b71ef4bf344a75bb17c81150e56cd9a91d96))
* **error-handler:** Keep deploy refusals out of Sentry and Faro (DEV-8191) ([1557ebc](https://github.com/dasch-swiss/dsp-api/commit/1557ebc27bf8a1e129138bc49f43e38854c69847))
* **error-handler:** Say DSP is being updated when a deploy refusal outlasts the retries (DEV-8191) ([1711ad9](https://github.com/dasch-swiss/dsp-api/commit/1711ad9a06666f8bb683a139d084d11431ad0573))
* **notification:** Count the requests resent while DSP-API is updated (DEV-8191) ([3e41faa](https://github.com/dasch-swiss/dsp-api/commit/3e41faa7ff9a0c82f320c2dd4e4ee5b3775e77b0))
* **open-api:** Generate the app's client from the API's spec target (DEV-8149) ([d3ecc8a](https://github.com/dasch-swiss/dsp-api/commit/d3ecc8ab7803cd177fbcce4ec9f7bb954616adfd))
* **resource-editor:** Let the user retry a failed upload with the same file (DEV-8191) ([aa2808b](https://github.com/dasch-swiss/dsp-api/commit/aa2808b37ae298e450fad33cd17d713a2f687b02))
* **ui:** Tell the user that DSP is being updated while requests are resent (DEV-8191) ([86557fd](https://github.com/dasch-swiss/dsp-api/commit/86557fdf5c75c3a2439be4c43067c2dcb5b7ee70))


### Bug Fixes

* **app-help-page:** Link the app's release notes to its dsp-api tags (DEV-8148) ([755cad1](https://github.com/dasch-swiss/dsp-api/commit/755cad102164987fc19a5f020b753b8057cd8c3e))
* **frontend:** Fit the Data models property columns to the table's width (DEV-8143) ([290dd7f](https://github.com/dasch-swiss/dsp-api/commit/290dd7fee19bc65a9db3650a4760b74b70713d65))
* **frontend:** Match footnotes in linear time (DEV-8148) ([0554aa4](https://github.com/dasch-swiss/dsp-api/commit/0554aa4120a40e16632c44eebe939f1febc862fb))
* **frontend:** Open the cardinality dialog on every ticked or unticked box (DEV-8158) ([249a7b5](https://github.com/dasch-swiss/dsp-api/commit/249a7b50c7bfdfd4f66d75cfe74b3e6573b9d2fc))
* **frontend:** Save the property order dragged on a class card (DEV-8151) ([1017c94](https://github.com/dasch-swiss/dsp-api/commit/1017c94801d67b451b1d81210da01c59648f2e13))
* **frontend:** Show the Data models rail icons whole ([6ba6c45](https://github.com/dasch-swiss/dsp-api/commit/6ba6c45bbf78c09d5ddb4ed7400dab904c973da5))
* **frontend:** Show the list a list property uses in its edit dialog (DEV-8152) ([aee82cc](https://github.com/dasch-swiss/dsp-api/commit/aee82ccfe26db3d8f7518e90722273ee02050011))
* **resource-editor:** Ignore a second save while a value is being saved (DEV-8191) ([41bf7bf](https://github.com/dasch-swiss/dsp-api/commit/41bf7bfc78b027ca5fddc18d174e65f23a88dc77))
* **resource-editor:** Keep the resource form and its input when a create fails (DEV-8191) ([f9f9620](https://github.com/dasch-swiss/dsp-api/commit/f9f9620924ec3c2bc0c588ceda78ab0b78ad1bfa))


### Tests

* **dsp-app-e2e:** Run the app's E2E against the images built from the same checkout (DEV-8149) ([5b0c7a9](https://github.com/dasch-swiss/dsp-api/commit/5b0c7a991bc68a2c0c1dfc0a0140bf7a085b4d02))

## [14.3.0](https://github.com/dasch-swiss/dsp-app/compare/v14.2.0...v14.3.0) (2026-11-30)


### Enhancements

* add samaria-ivories (0863) project cover image ([#3643](https://github.com/dasch-swiss/dsp-app/issues/3643)) ([a0283b0](https://github.com/dasch-swiss/dsp-app/commit/a0283b09eb5dd96a507066534fd2adccd621d035))
* **data-models:** new Data models tab — class cards, properties table, diagram and vocabularies (DEV-7664) ([#3620](https://github.com/dasch-swiss/dsp-app/issues/3620)) ([b27be88](https://github.com/dasch-swiss/dsp-app/commit/b27be88c64196c601e7cae80d0171cf78b9980a1))
* **data-models:** polish the look of the Data models tab ([#3647](https://github.com/dasch-swiss/dsp-app/issues/3647)) ([996b5e2](https://github.com/dasch-swiss/dsp-app/commit/996b5e267c1786400466402e37892f04636f421e))
* **tour:** tour the redesigned Data models tab, with a teaser on its tab ([#3645](https://github.com/dasch-swiss/dsp-app/issues/3645)) ([79b075b](https://github.com/dasch-swiss/dsp-app/commit/79b075b23aa5582de68a1c3ebb650d7f73a8e120))


### Bug Fixes

* **data-browser:** fetch the project and each list once per table, not per row (DEV-7738) ([#3636](https://github.com/dasch-swiss/dsp-app/issues/3636)) ([2eaf213](https://github.com/dasch-swiss/dsp-app/commit/2eaf2139bb92f7250bd5414128b39e791e9d3f09))
* **i18n:** use sentence case for data model and resource class labels (DEV-7477) ([#3642](https://github.com/dasch-swiss/dsp-app/issues/3642)) ([eb1267f](https://github.com/dasch-swiss/dsp-app/commit/eb1267f130c2fd62f36b7649ecd39e5a0b77f128))
* **search-filters:** keep the Data tab's data model when the search bar loads (DEV-7494) ([#3640](https://github.com/dasch-swiss/dsp-app/issues/3640)) ([0f423c0](https://github.com/dasch-swiss/dsp-app/commit/0f423c0c33fb14e5a3ea8404e9e4aefdb1e232d4))


### Maintenances

* **open-api:** bump dsp-api spec v40.7.0-11-gb32eca1 → v41.0.0-2-g3d4a075 ([#3639](https://github.com/dasch-swiss/dsp-app/issues/3639)) ([0f3a511](https://github.com/dasch-swiss/dsp-app/commit/0f3a511ed1182210ed14de6590413df5f687d70d))
* run ng serve, Jest and ESLint outside Bazel for local development (DEV-8039) ([#3634](https://github.com/dasch-swiss/dsp-app/issues/3634)) ([e19dfbb](https://github.com/dasch-swiss/dsp-app/commit/e19dfbb843bd6820ffd3b047a48909afdc2b47f0))
* **tour:** make the Data tab tour a generic feature tour that switches itself off ([#3644](https://github.com/dasch-swiss/dsp-app/issues/3644)) ([c7949e7](https://github.com/dasch-swiss/dsp-app/commit/c7949e77b2b1bae8f17c289a5f2552d9434a0cc2))

## [14.2.0](https://github.com/dasch-swiss/dsp-app/compare/v14.1.4...v14.2.0) (2026-11-23)


### Enhancements

* reach ingest under /ingest on the API host ([#3582](https://github.com/dasch-swiss/dsp-app/issues/3582)) ([8775bba](https://github.com/dasch-swiss/dsp-app/commit/8775bbabbc927a46437b41039728f6f3029df3b1))


### Maintenances

* AI-readiness follow-ups on the Bazel build: strict shell, visibility checks, knip (DEV-7868) ([#3622](https://github.com/dasch-swiss/dsp-app/issues/3622)) ([4f9571c](https://github.com/dasch-swiss/dsp-app/commit/4f9571c0a594adea414eb79861a65b93b9de6751))
* clear knip's unused exports and make them fail CI (DEV-7917) ([#3624](https://github.com/dasch-swiss/dsp-app/issues/3624)) ([bd427e6](https://github.com/dasch-swiss/dsp-app/commit/bd427e68492e30961e7bbede1780ec32bcac46da))
* **open-api:** bump dsp-api spec v40.6.1-8-g5a8b56a → v40.7.0-7-gfaddfd3 ([#3623](https://github.com/dasch-swiss/dsp-app/issues/3623)) ([f6eaed4](https://github.com/dasch-swiss/dsp-app/commit/f6eaed4e9545f6f97ecdcb07dfd1463a94d24d7e))
* **open-api:** bump dsp-api spec v40.7.0-7-gfaddfd3 → v40.7.0-9-g65d173f ([#3631](https://github.com/dasch-swiss/dsp-app/issues/3631)) ([1ba684e](https://github.com/dasch-swiss/dsp-app/commit/1ba684ea1578d84dfbfde31a0fd6a95f480beb05))
* **open-api:** bump dsp-api spec v40.7.0-9-g65d173f → v40.7.0-11-gb32eca1 ([#3633](https://github.com/dasch-swiss/dsp-app/issues/3633)) ([bbe30a6](https://github.com/dasch-swiss/dsp-app/commit/bbe30a6601e9bb3b6b66d1c057c8d9e77242651c))
* replace Nx with Bazel as the build system (DEV-7767) ([#3605](https://github.com/dasch-swiss/dsp-app/issues/3605)) ([7fefc32](https://github.com/dasch-swiss/dsp-app/commit/7fefc32c84880e78400e6e8409f2e74113a6e11b))
* shorten dsp-app PR feedback and make CI red mean something (DEV-7918) ([#3630](https://github.com/dasch-swiss/dsp-app/issues/3630)) ([2d5a723](https://github.com/dasch-swiss/dsp-app/commit/2d5a7230b8aed66b8c89e21a268fbe6314c9022c))

## [14.1.4](https://github.com/dasch-swiss/dsp-app/compare/v14.1.3...v14.1.4) (2026-11-12)


### Maintenances

* close the AI-readiness gaps that don't need Bazel (DEV-7641) ([#3618](https://github.com/dasch-swiss/dsp-app/issues/3618)) ([3865cf7](https://github.com/dasch-swiss/dsp-app/commit/3865cf75f13297c05c548ac8194fdbb88f17ee00))
* **open-api:** bump dsp-api spec v40.6.1-2-ge20226e → v40.6.1-8-g5a8b56a ([#3610](https://github.com/dasch-swiss/dsp-app/issues/3610)) ([85b1828](https://github.com/dasch-swiss/dsp-app/commit/85b182800e23870b2f289621ebbbfeb884b4a7ff))

## [14.1.3](https://github.com/dasch-swiss/dsp-app/compare/v14.1.2...v14.1.3) (2026-11-10)


### Bug Fixes

* long values, class description, search jump and search tips (DEV-7517, DEV-7743, DEV-7483, DEV-7516) ([#3607](https://github.com/dasch-swiss/dsp-app/issues/3607)) ([73f8b5e](https://github.com/dasch-swiss/dsp-app/commit/73f8b5e736918b4b8e617c1db9f64dafcdaeb940))


### Maintenances

* **deps:** disable Renovate ([#3604](https://github.com/dasch-swiss/dsp-app/issues/3604)) ([27e29e1](https://github.com/dasch-swiss/dsp-app/commit/27e29e18664fbfa7dba94ca0e502d7cd83887553))
* **open-api:** bump dsp-api spec v40.6.0-5-g8c46d15 → v40.6.1-2-ge20226e ([#3608](https://github.com/dasch-swiss/dsp-app/issues/3608)) ([2e399aa](https://github.com/dasch-swiss/dsp-app/commit/2e399aa2e1a2dd61050e2c41a515f446b427fd29))

## [14.1.2](https://github.com/dasch-swiss/dsp-app/compare/v14.1.1...v14.1.2) (2026-11-05)


### Bug Fixes

* **monitoring:** initialize Faro outside the Angular zone (DEV-7751) ([#3603](https://github.com/dasch-swiss/dsp-app/issues/3603)) ([b143d20](https://github.com/dasch-swiss/dsp-app/commit/b143d20d59eaead052b26913992d48810242997a))


### Maintenances

* **deps:** Update dependency @swc/core from 1.16.20 to 1.16.21 ([#3598](https://github.com/dasch-swiss/dsp-app/issues/3598)) ([c8cf6f7](https://github.com/dasch-swiss/dsp-app/commit/c8cf6f7057bd89da742978e4f20178df6bc9039b))
* **deps:** Update dependency ng-mocks from 14.18.4 to 14.18.5 ([#3601](https://github.com/dasch-swiss/dsp-app/issues/3601)) ([c0a3e2d](https://github.com/dasch-swiss/dsp-app/commit/c0a3e2da46ac7563daa02a5c3f14b98b575950e8))
* **open-api:** bump dsp-api spec v40.5.0-7-gd465883 → v40.6.0-5-g8c46d15 ([#3602](https://github.com/dasch-swiss/dsp-app/issues/3602)) ([b06d27a](https://github.com/dasch-swiss/dsp-app/commit/b06d27ac66edce1704167bde0c39a7237f0e1bcb))

## [14.1.1](https://github.com/dasch-swiss/dsp-app/compare/v14.1.0...v14.1.1) (2026-11-03)


### Bug Fixes

* **data-browser:** Download all exports the class, not the selection (DEV-7736, DEV-7737) ([#3596](https://github.com/dasch-swiss/dsp-app/issues/3596)) ([6bf6ba4](https://github.com/dasch-swiss/dsp-app/commit/6bf6ba4b3d200ac83433aba1a69b3ad53ee80a72))
* **monitoring:** stop Sentry and Faro reporting each other's requests (DEV-7740) ([#3597](https://github.com/dasch-swiss/dsp-app/issues/3597)) ([3ad20c0](https://github.com/dasch-swiss/dsp-app/commit/3ad20c0edcbb5a1810d976134be77aee3143f2d5))


### Maintenances

* **deps:** Update grafana/grafana Docker tag to v13.3.0 ([#3594](https://github.com/dasch-swiss/dsp-app/issues/3594)) ([1d4d5b7](https://github.com/dasch-swiss/dsp-app/commit/1d4d5b750b9cb208239985f6c6a6434a1d634def))

## [14.1.0](https://github.com/dasch-swiss/dsp-app/compare/v14.0.0...v14.1.0) (2026-11-02)


### Enhancements

* **data-browser:** compact download side panel with scrollable property list (DEV-7663) ([#3581](https://github.com/dasch-swiss/dsp-app/issues/3581)) ([335dc1f](https://github.com/dasch-swiss/dsp-app/commit/335dc1f60dfc9dd43d7081492c23f74d28efea06))


### Bug Fixes

* **data-browser:** table view bug fixes from RDU testing (DEV-7700) ([#3586](https://github.com/dasch-swiss/dsp-app/issues/3586)) ([6f164f5](https://github.com/dasch-swiss/dsp-app/commit/6f164f5b6ddf5de396a3da42e6d9bc97d1f386cd))
* **stillImage:** draw still images from Sipi's info.json (DEV-7660) ([#3580](https://github.com/dasch-swiss/dsp-app/issues/3580)) ([4134dcf](https://github.com/dasch-swiss/dsp-app/commit/4134dcf84f8dcb4c7d4308d0947dd27b155fac80))


### Maintenances

* **deps:** unblock lock file maintenance with Angular 21.2.29 and swc-angular 0.23.1 ([#3593](https://github.com/dasch-swiss/dsp-app/issues/3593)) ([df8ff59](https://github.com/dasch-swiss/dsp-app/commit/df8ff5958e0b266b3e639dcf0a6beee4ae1c2895))
* **deps:** Update dependency mkdocs-material from 9.7.7 to 9.8.0 ([#3585](https://github.com/dasch-swiss/dsp-app/issues/3585)) ([d32f391](https://github.com/dasch-swiss/dsp-app/commit/d32f3919d0dbf4ae36e1436b1c4066512afc596d))
* **deps:** Update dependency postcss-preset-env from 11.6.1 to 11.6.2 ([#3589](https://github.com/dasch-swiss/dsp-app/issues/3589)) ([7942078](https://github.com/dasch-swiss/dsp-app/commit/79420784c33e8e07258c957004704fcef9849598))
* **deps:** Update postcss-deps ([#3587](https://github.com/dasch-swiss/dsp-app/issues/3587)) ([609ee61](https://github.com/dasch-swiss/dsp-app/commit/609ee61ba3c2dbca6db79f6cf796fa76cade435f))
* **deps:** Update storybook monorepo from 10.6.3 to 10.6.4 ([#3588](https://github.com/dasch-swiss/dsp-app/issues/3588)) ([96a7e21](https://github.com/dasch-swiss/dsp-app/commit/96a7e217bf06c7f59469140647107fa8c9bcbfe5))
* **deps:** Update storybook monorepo from 10.6.4 to 10.6.5 ([#3590](https://github.com/dasch-swiss/dsp-app/issues/3590)) ([2fa4cb4](https://github.com/dasch-swiss/dsp-app/commit/2fa4cb4fbd0f8ad7079875b2cd06f400d74d2125))
* **open-api:** bump dsp-api spec v40.4.0-2-g97f1108 → v40.5.0-7-gd465883 ([#3592](https://github.com/dasch-swiss/dsp-app/issues/3592)) ([c09783c](https://github.com/dasch-swiss/dsp-app/commit/c09783c4e1f43824307c205c231c46611fef668d))

## [14.0.0](https://github.com/dasch-swiss/dsp-app/compare/v13.16.0...v14.0.0) (2026-10-27)


### ⚠ BREAKING CHANGES

* release 14.0.0 with the new table view (DEV-7494) ([#3579](https://github.com/dasch-swiss/dsp-app/issues/3579))

### Enhancements

* **calendar:** read, edit and convert dates across calendars (DEV-7372, DEV-7476) ([#3486](https://github.com/dasch-swiss/dsp-app/issues/3486)) ([8cdabed](https://github.com/dasch-swiss/dsp-app/commit/8cdabede1bbefc88e62e81eb17ecec2416b3ada6))
* **data-browser:** compact data sidebar (DEV-7494) ([#3529](https://github.com/dasch-swiss/dsp-app/issues/3529)) ([b1f31db](https://github.com/dasch-swiss/dsp-app/commit/b1f31db78a5fac6941681adb1ea3d19b4db14727))
* **data-browser:** product tour for Data tab search/filter and table view (DEV-7545) ([#3547](https://github.com/dasch-swiss/dsp-app/issues/3547)) ([3373104](https://github.com/dasch-swiss/dsp-app/commit/337310489f128a2293ec0b70dc8e7a3e2c624331))
* **data-browser:** table view 2nd iteration – RDU feedback (DEV-7494) ([#3521](https://github.com/dasch-swiss/dsp-app/issues/3521)) ([4f627b6](https://github.com/dasch-swiss/dsp-app/commit/4f627b6fd097c41f0342d37f2718219cf97fbe99))
* **home:** 2 project card columns below 1536 px, 3 above (DEV-7523) ([#3527](https://github.com/dasch-swiss/dsp-app/issues/3527)) ([1390ba2](https://github.com/dasch-swiss/dsp-app/commit/1390ba2119a92e3e62cff969561077945d7deb02))
* **nginx:** forward resource pages to dsp-api for FAIR metadata (DEV-7420) ([#3530](https://github.com/dasch-swiss/dsp-app/issues/3530)) ([4a60f6a](https://github.com/dasch-swiss/dsp-app/commit/4a60f6a1abd4b755142022d5394c3564755ed032))
* release 14.0.0 with the new table view (DEV-7494) ([#3579](https://github.com/dasch-swiss/dsp-app/issues/3579)) ([61284d7](https://github.com/dasch-swiss/dsp-app/commit/61284d7167ca44292d86a757e3e6c0af0358c46a))


### Bug Fixes

* **advanced-search:** reject an "is like" value that is not a valid regex in the filter editor (DEV-7441) ([#3499](https://github.com/dasch-swiss/dsp-app/issues/3499)) ([17ac524](https://github.com/dasch-swiss/dsp-app/commit/17ac524bba734964965c027e3abddf3bd70ba7d0))
* **ci:** abort the pixeleye build when the CI run is cancelled ([#3576](https://github.com/dasch-swiss/dsp-app/issues/3576)) ([d4cce2b](https://github.com/dasch-swiss/dsp-app/commit/d4cce2be3c6f14df5dea950057d9bf93f310ec4e))
* **ci:** never cancel in-progress CI runs on main ([#3573](https://github.com/dasch-swiss/dsp-app/issues/3573)) ([8932601](https://github.com/dasch-swiss/dsp-app/commit/8932601e23a2099fccafb4504cb99504948b5999))
* **ci:** own pixeleye concurrency group for main ([#3546](https://github.com/dasch-swiss/dsp-app/issues/3546)) ([867af10](https://github.com/dasch-swiss/dsp-app/commit/867af107acee7fbacacf5495f7a33d0f01c24ad2))
* **data-browser:** frozen header border and Download scope (DEV-7494) ([#3578](https://github.com/dasch-swiss/dsp-app/issues/3578)) ([74f9233](https://github.com/dasch-swiss/dsp-app/commit/74f9233c03326cea12508d1dd67b881a6dbd8b53))
* **ontology:** even dot spacing and no cut-off in the property list ([#3541](https://github.com/dasch-swiss/dsp-app/issues/3541)) ([b00aa9c](https://github.com/dasch-swiss/dsp-app/commit/b00aa9cf6b09eb956ef815a5718448fdd9c8f6a4))
* **project:** size the Data tab description card against its panel (DEV-7547) ([#3544](https://github.com/dasch-swiss/dsp-app/issues/3544)) ([f829228](https://github.com/dasch-swiss/dsp-app/commit/f829228cd57ae4ae9340a6456b002c3f2e710aef))
* **resource-editor:** hide empty standoff and incoming link rows (DEV-7490) ([#3568](https://github.com/dasch-swiss/dsp-app/issues/3568)) ([d2072e3](https://github.com/dasch-swiss/dsp-app/commit/d2072e3943e04d4a8b4751e60805c4943e7d710f))
* **resource-editor:** stop value components listening to the parent control after destroy ([#3469](https://github.com/dasch-swiss/dsp-app/issues/3469)) ([a24ad27](https://github.com/dasch-swiss/dsp-app/commit/a24ad273ef4dde331389e9a9141c9d3de7cf2009))
* **storybook:** make date and PDF stories deterministic for pixeleye ([#3519](https://github.com/dasch-swiss/dsp-app/issues/3519)) ([7c86e63](https://github.com/dasch-swiss/dsp-app/commit/7c86e6348a15626afdc32c931c1a0bcd9f37992c))
* **storybook:** preload the Material Icons font for pixeleye (DEV-7525) ([#3528](https://github.com/dasch-swiss/dsp-app/issues/3528)) ([f694a09](https://github.com/dasch-swiss/dsp-app/commit/f694a09649fba062ead36ac082e664690bd5f1dc))
* **user:** align password dialog Update and Cancel buttons (DEV-7518) ([#3543](https://github.com/dasch-swiss/dsp-app/issues/3543)) ([d4a177d](https://github.com/dasch-swiss/dsp-app/commit/d4a177db4efc1e5ec07d4084896097a0f02fd9ee))


### Maintenances

* **ci:** add the readiness regression check ([#3557](https://github.com/dasch-swiss/dsp-app/issues/3557)) ([0b1e961](https://github.com/dasch-swiss/dsp-app/commit/0b1e961e3bedf3a264cc63b7f532b307ea02606f))
* **ci:** speed up the unit-test and Storybook interaction-test jobs ([#3574](https://github.com/dasch-swiss/dsp-app/issues/3574)) ([52f215c](https://github.com/dasch-swiss/dsp-app/commit/52f215c5a841ccf53fc340592dcb5430b7b082ee))
* **deps:** automerge patch/minor npm overrides with the dev dependency rule ([#3518](https://github.com/dasch-swiss/dsp-app/issues/3518)) ([3233e3e](https://github.com/dasch-swiss/dsp-app/commit/3233e3e668f16a49e39907a775459509ada8064e))
* **deps:** Update actions/create-github-app-token digest to 64ab729 ([#3520](https://github.com/dasch-swiss/dsp-app/issues/3520)) ([aa65ebb](https://github.com/dasch-swiss/dsp-app/commit/aa65ebb19bffa705025d1da18bbf0806c5932dcd))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.41.0 to 2.42.0 ([#3571](https://github.com/dasch-swiss/dsp-app/issues/3571)) ([dcb0d57](https://github.com/dasch-swiss/dsp-app/commit/dcb0d57272566c804cebf588c85d9b159b8207bf))
* **deps:** Update dependency @sentry/angular from 10.76.0 to 11.6.0 ([#3483](https://github.com/dasch-swiss/dsp-app/issues/3483)) ([e01dd20](https://github.com/dasch-swiss/dsp-app/commit/e01dd208f26d781df2453de533b0a228958452f6))
* **deps:** Update dependency @sentry/angular from 11.6.0 to 11.8.0 ([#3561](https://github.com/dasch-swiss/dsp-app/issues/3561)) ([82a4c59](https://github.com/dasch-swiss/dsp-app/commit/82a4c592b68dc539d23febcf3b4b3d0f4ac5e9e7))
* **deps:** Update dependency @sentry/angular from 11.8.0 to 11.9.0 ([#3577](https://github.com/dasch-swiss/dsp-app/issues/3577)) ([7dd8fcd](https://github.com/dasch-swiss/dsp-app/commit/7dd8fcde2b8307f4536feab2b6fb99c0856f0156))
* **deps:** Update dependency @sentry/cli from 3.8.0 to 3.8.2 ([#3569](https://github.com/dasch-swiss/dsp-app/issues/3569)) ([007dfac](https://github.com/dasch-swiss/dsp-app/commit/007dfacd149b61030ad0d56a3da0d07f43fdd8e6))
* **deps:** Update dependency eslint-plugin-prettier from 5.5.6 to 5.5.7 ([#3538](https://github.com/dasch-swiss/dsp-app/issues/3538)) ([6d26d4e](https://github.com/dasch-swiss/dsp-app/commit/6d26d4e8857836901b1ecb07c873f49ff2392c5e))
* **deps:** Update dependency ng-mocks from 14.18.3 to 14.18.4 ([#3558](https://github.com/dasch-swiss/dsp-app/issues/3558)) ([59e2cfa](https://github.com/dasch-swiss/dsp-app/commit/59e2cfa88adf144e7395bb11ae80942fb53b16e0))
* **deps:** Update dependency playwright-core from 1.63.0 to 1.64.0 ([#3508](https://github.com/dasch-swiss/dsp-app/issues/3508)) ([4b5a09e](https://github.com/dasch-swiss/dsp-app/commit/4b5a09ead4e662fc33f1b411a279da9fea1882c4))
* **deps:** Update dependency playwright-core from 1.64.0 to 1.64.1 ([#3539](https://github.com/dasch-swiss/dsp-app/issues/3539)) ([e90bc3e](https://github.com/dasch-swiss/dsp-app/commit/e90bc3e3521a715f1dcba188de60cefd369983ab))
* **deps:** Update dependency postcss from 8.5.29 to 8.5.30 ([#3531](https://github.com/dasch-swiss/dsp-app/issues/3531)) ([5d86679](https://github.com/dasch-swiss/dsp-app/commit/5d8667910d186a9d5ed2fb67bee9c6e3ebbde000))
* **deps:** Update dependency postcss from 8.5.30 to 8.5.31 ([#3559](https://github.com/dasch-swiss/dsp-app/issues/3559)) ([5a2ec1b](https://github.com/dasch-swiss/dsp-app/commit/5a2ec1b5bf35d9289c1ed1acf7dc2fe53f80e52f))
* **deps:** Update dependency postcss-import from 17.0.0 to 17.0.1 ([#3553](https://github.com/dasch-swiss/dsp-app/issues/3553)) ([c831ab6](https://github.com/dasch-swiss/dsp-app/commit/c831ab674dea7050e7f426fabbc524e62708e5a3))
* **deps:** Update dependency prettier from 3.9.9 to 3.9.10 ([#3523](https://github.com/dasch-swiss/dsp-app/issues/3523)) ([66b8cae](https://github.com/dasch-swiss/dsp-app/commit/66b8caeda487f5b7c8e5e5ed290a379cf2cb55b5))
* **deps:** Update dependency python from 3.14.9 to 3.15.0 ([#3564](https://github.com/dasch-swiss/dsp-app/issues/3564)) ([e2a6374](https://github.com/dasch-swiss/dsp-app/commit/e2a6374625d5627381d674cdd00ab3e08cd0dbc7))
* **deps:** Update dependency uuid from 14.0.2 to 14.0.3 ([#3524](https://github.com/dasch-swiss/dsp-app/issues/3524)) ([77d42c5](https://github.com/dasch-swiss/dsp-app/commit/77d42c58cea6e443c9fb7421a9e80566436656c0))
* **deps:** Update dependency zod from 4.6.5 to 4.6.7 ([#3532](https://github.com/dasch-swiss/dsp-app/issues/3532)) ([bdfb6f5](https://github.com/dasch-swiss/dsp-app/commit/bdfb6f586c94edbb012030ad63a9249944d218ce))
* **deps:** Update grafana-faro-deps from 2.12.1 to 2.13.0 ([#3572](https://github.com/dasch-swiss/dsp-app/issues/3572)) ([f2e527e](https://github.com/dasch-swiss/dsp-app/commit/f2e527e5e4703b1d5816d78334e3a67c6e15e6de))
* **deps:** Update grafana/grafana Docker tag to v13.2.4 ([#3554](https://github.com/dasch-swiss/dsp-app/issues/3554)) ([277beae](https://github.com/dasch-swiss/dsp-app/commit/277beae25a732f056676cd813ea6edfc3312d0f7))
* **deps:** Update jest-deps ([#3555](https://github.com/dasch-swiss/dsp-app/issues/3555)) ([022c2c1](https://github.com/dasch-swiss/dsp-app/commit/022c2c135cd27eabfdc250810069c1e7c033863a))
* **deps:** Update postcss-deps ([#3525](https://github.com/dasch-swiss/dsp-app/issues/3525)) ([2b18d51](https://github.com/dasch-swiss/dsp-app/commit/2b18d51f78c559a13125781db3cc3c1e3ed4778a))
* **deps:** Update rabbitmq Docker tag to v4.4 ([#3566](https://github.com/dasch-swiss/dsp-app/issues/3566)) ([2028248](https://github.com/dasch-swiss/dsp-app/commit/2028248d2bae5e3a7219030077d46f1b634ab0bb))
* **deps:** Update storybook monorepo from 10.6.1 to 10.6.2 ([#3556](https://github.com/dasch-swiss/dsp-app/issues/3556)) ([f5a3ec4](https://github.com/dasch-swiss/dsp-app/commit/f5a3ec4fb055a4ef8a35a301159cd61d734aecfd))
* **deps:** Update storybook monorepo from 10.6.2 to 10.6.3 ([#3570](https://github.com/dasch-swiss/dsp-app/issues/3570)) ([a3caad5](https://github.com/dasch-swiss/dsp-app/commit/a3caad5aaebfe311dfa2aaef9902a87055423255))
* **deps:** Update typescript-eslint monorepo from 8.71.0 to 8.71.1 ([#3526](https://github.com/dasch-swiss/dsp-app/issues/3526)) ([0ecf8fa](https://github.com/dasch-swiss/dsp-app/commit/0ecf8fa0d8c3c8a5fb97655f7c5c3794cffec47d))
* **deps:** Update typescript-eslint monorepo from 8.71.1 to 8.71.2 ([#3560](https://github.com/dasch-swiss/dsp-app/issues/3560)) ([ad029ae](https://github.com/dasch-swiss/dsp-app/commit/ad029ae324518d5903e48f1d22bddc1f7ae4c6d6))
* **deps:** Update typescript-eslint monorepo from 8.71.2 to 8.72.0 ([#3565](https://github.com/dasch-swiss/dsp-app/issues/3565)) ([1859204](https://github.com/dasch-swiss/dsp-app/commit/18592041ddd0537301887948c8adc15271ccdac9))
* fix stale keys and trim emphasis in i18n CLAUDE.md ([#3562](https://github.com/dasch-swiss/dsp-app/issues/3562)) ([3e00f8b](https://github.com/dasch-swiss/dsp-app/commit/3e00f8bf3bf107928528830bbcbf4234e9ab0be7))
* move HTTP calls out of help-page and vector-image components ([#3468](https://github.com/dasch-swiss/dsp-app/issues/3468)) ([a08be97](https://github.com/dasch-swiss/dsp-app/commit/a08be9797f537ba1daf286e56fbd966b98fddd77))
* **open-api:** bump dsp-api spec v40.3.0-6-gc06f4c4 → v40.4.0-2-g97f1108 ([#3540](https://github.com/dasch-swiss/dsp-app/issues/3540)) ([72a8c60](https://github.com/dasch-swiss/dsp-app/commit/72a8c60e546bfd7a50a5bec45331c5518a90eb98))
* skip pixeleye capture on bot pushes ([#3516](https://github.com/dasch-swiss/dsp-app/issues/3516)) ([3412026](https://github.com/dasch-swiss/dsp-app/commit/34120262c4ccaf824538aae100acfd322c5c2cb3))


### Documentation

* add CONVENTIONS.md (DEV-7365) ([#3471](https://github.com/dasch-swiss/dsp-app/issues/3471)) ([5f1ac2b](https://github.com/dasch-swiss/dsp-app/commit/5f1ac2bf448dba5d546849eea53e7f3c06b6edf0))
* add REVIEW.md, the review-phase pair of CONVENTIONS.md (DEV-6879) ([#3550](https://github.com/dasch-swiss/dsp-app/issues/3550)) ([b0bba41](https://github.com/dasch-swiss/dsp-app/commit/b0bba41e92b606a29dafe6adc854a9207d036ecf))
* check new comments and redundant tests in REVIEW.md ([#3575](https://github.com/dasch-swiss/dsp-app/issues/3575)) ([d09e70d](https://github.com/dasch-swiss/dsp-app/commit/d09e70dfb5cfc3cda5682d2c2acc4880ebde3755))


### Tests

* **storybook:** 100% story coverage for pages/search (DEV-7539) ([#3537](https://github.com/dasch-swiss/dsp-app/issues/3537)) ([cd095c3](https://github.com/dasch-swiss/dsp-app/commit/cd095c34a7ef78c42656cbe81d878e27cda5a4b8))
* **storybook:** 100% story coverage for pages/system (DEV-7538) ([#3536](https://github.com/dasch-swiss/dsp-app/issues/3536)) ([802081d](https://github.com/dasch-swiss/dsp-app/commit/802081d4315530f139563a2e3c4fce2959cdb6bb))
* **storybook:** full-page breakpoint stories and a pixeleye run per breakpoint (DEV-7536) ([#3534](https://github.com/dasch-swiss/dsp-app/issues/3534)) ([ddb76c9](https://github.com/dasch-swiss/dsp-app/commit/ddb76c90de10a7e6a1c2deeadec208ec92aa7d1e))
* **storybook:** wait for the PDF to paint in the read-only PDF story ([#3535](https://github.com/dasch-swiss/dsp-app/issues/3535)) ([a1817f6](https://github.com/dasch-swiss/dsp-app/commit/a1817f6c4ddc3289800bfb6d55c4c8aece43c51f))

## [13.16.0](https://github.com/dasch-swiss/dsp-app/compare/v13.15.3...v13.16.0) (2026-10-12)


### Enhancements

* **ci:** let the pixeleye app status replace the visual review gate (DEV-7471) ([#3512](https://github.com/dasch-swiss/dsp-app/issues/3512)) ([12588c4](https://github.com/dasch-swiss/dsp-app/commit/12588c4825cf160c0d4b213a7f7281b28530ce30))
* **ci:** make pixeleye visual review a required check (DEV-7471) ([#3507](https://github.com/dasch-swiss/dsp-app/issues/3507)) ([4840031](https://github.com/dasch-swiss/dsp-app/commit/4840031b7a10a88924402cc4f838f2eaafb38119))


### Bug Fixes

* **advanced-search:** hold back a fulltext term with a dangling Boolean operator (DEV-7441) ([#3500](https://github.com/dasch-swiss/dsp-app/issues/3500)) ([1e087ff](https://github.com/dasch-swiss/dsp-app/commit/1e087ff38663f606fcfe11af54e3baeaa32dd6a1))
* **advanced-search:** hold back half-typed Lucene syntax and drop the snackbar for rejected queries (DEV-7370) ([#3488](https://github.com/dasch-swiss/dsp-app/issues/3488)) ([6c3ccc4](https://github.com/dasch-swiss/dsp-app/commit/6c3ccc490849fc91fc0f4710e3cca93e353dd1a5))
* **storybook:** serve the compound story's images locally (DEV-7471) ([#3511](https://github.com/dasch-swiss/dsp-app/issues/3511)) ([e440fd9](https://github.com/dasch-swiss/dsp-app/commit/e440fd9401807f2150ab51ca769dcd6d987e3869))


### Maintenances

* **deps:** Update dependency postcss-preset-env from 11.5.5 to 11.6.0 ([#3504](https://github.com/dasch-swiss/dsp-app/issues/3504)) ([4c8f86b](https://github.com/dasch-swiss/dsp-app/commit/4c8f86b3b8001681e0dcf5a582fc9a14d916659c))
* **open-api:** bump dsp-api spec v40.0.0-7-g4823ba0 → v40.3.0-6-gc06f4c4 ([#3513](https://github.com/dasch-swiss/dsp-app/issues/3513)) ([0886b4b](https://github.com/dasch-swiss/dsp-app/commit/0886b4bfae5400bc7dc755d695a70d6f0cc13bce))

## [13.15.3](https://github.com/dasch-swiss/dsp-app/compare/v13.15.2...v13.15.3) (2026-10-05)


### Bug Fixes

* **auth:** reload the page after login so permission-dependent data is re-fetched (DEV-7410) ([#3485](https://github.com/dasch-swiss/dsp-app/issues/3485)) ([a5c8a28](https://github.com/dasch-swiss/dsp-app/commit/a5c8a28272127fcd1aeb56c48dd75a8fa48d788f))
* **ui:** restore the gap between stacked form fields (DEV-7450) ([#3501](https://github.com/dasch-swiss/dsp-app/issues/3501)) ([52d733e](https://github.com/dasch-swiss/dsp-app/commit/52d733edccfa464905ae464d211fcbf248d98ee1))


### Maintenances

* **deps:** Lock file maintenance ([#3496](https://github.com/dasch-swiss/dsp-app/issues/3496)) ([43c8cfc](https://github.com/dasch-swiss/dsp-app/commit/43c8cfcecd2a12c8e4f2bd18eedc58aaf85db3fb))
* **deps:** Lock file maintenance ([#3497](https://github.com/dasch-swiss/dsp-app/issues/3497)) ([2ef9082](https://github.com/dasch-swiss/dsp-app/commit/2ef908244be8f38857ed01d2169aee7e091158f5))
* **deps:** Lock file maintenance ([#3498](https://github.com/dasch-swiss/dsp-app/issues/3498)) ([a7bd9c8](https://github.com/dasch-swiss/dsp-app/commit/a7bd9c88c3f88d7d808332dd1754a25f8e03aacc))
* **deps:** Update dependency postcss-preset-env from 11.5.4 to 11.5.5 ([#3493](https://github.com/dasch-swiss/dsp-app/issues/3493)) ([548a01a](https://github.com/dasch-swiss/dsp-app/commit/548a01ac970062a3bad4f1bc55c8380e7d8b4d3c))
* **deps:** Update dependency wait-on from 9.1.0 to 9.4.0 ([#3490](https://github.com/dasch-swiss/dsp-app/issues/3490)) ([2acc6c7](https://github.com/dasch-swiss/dsp-app/commit/2acc6c71059f5d1ff785ec35b87fe9dadf6a2844))
* **deps:** Update grafana/grafana Docker tag to v13.2.3 ([#3494](https://github.com/dasch-swiss/dsp-app/issues/3494)) ([b003f61](https://github.com/dasch-swiss/dsp-app/commit/b003f6148d100253107e57acb30266fbb773690a))
* **deps:** Update storybook monorepo from 10.6.0 to 10.6.1 ([#3495](https://github.com/dasch-swiss/dsp-app/issues/3495)) ([de8404c](https://github.com/dasch-swiss/dsp-app/commit/de8404c43e0581a7ef77207ebdecaea7b7416540))
* **deps:** Update typescript-eslint monorepo from 8.70.1 to 8.71.0 ([#3491](https://github.com/dasch-swiss/dsp-app/issues/3491)) ([87e7975](https://github.com/dasch-swiss/dsp-app/commit/87e79757e2075b6562a5c553ee444c80fa0bbacb))

## [13.15.2](https://github.com/dasch-swiss/dsp-app/compare/v13.15.1...v13.15.2) (2026-09-30)


### Bug Fixes

* guard hasDescription property from being displayed for all but s… ([#3484](https://github.com/dasch-swiss/dsp-app/issues/3484)) ([f4b9711](https://github.com/dasch-swiss/dsp-app/commit/f4b97116491ca382bb05745caa02f0086cfa70b0))


### Maintenances

* **deps:** Update grafana/grafana Docker tag to v13.2.2 ([#3480](https://github.com/dasch-swiss/dsp-app/issues/3480)) ([2b3c56b](https://github.com/dasch-swiss/dsp-app/commit/2b3c56bb818dc192b8e765df8fa6be31522f2d07))
* **deps:** Update jest-deps ([#3481](https://github.com/dasch-swiss/dsp-app/issues/3481)) ([b8ea4b6](https://github.com/dasch-swiss/dsp-app/commit/b8ea4b6cb61f32a8912dcb88ade2928cf233c606))

## [13.15.1](https://github.com/dasch-swiss/dsp-app/compare/v13.15.0...v13.15.1) (2026-09-28)


### Bug Fixes

* **advanced-search:** show empty state instead of an endless progress bar when a project has no data model (DEV-6738) ([#3450](https://github.com/dasch-swiss/dsp-app/issues/3450)) ([a783f6b](https://github.com/dasch-swiss/dsp-app/commit/a783f6bd25aef8499afdaa05612d2f0790068f2a))
* **analytics:** load Fathom only on the production deployment ([#3464](https://github.com/dasch-swiss/dsp-app/issues/3464)) ([422ba7d](https://github.com/dasch-swiss/dsp-app/commit/422ba7ddb4bf2bcc300bd5c92d901f112281667b))
* **ontology:** show real labels in the cardinality dialog, resolved client-side (DEV-6649) ([#3462](https://github.com/dasch-swiss/dsp-app/issues/3462)) ([79e743a](https://github.com/dasch-swiss/dsp-app/commit/79e743a7f9992be5eca1e19bc88484cf45323000))
* **project:** drop the leading space from the 0118 cover image filename ([#3472](https://github.com/dasch-swiss/dsp-app/issues/3472)) ([cc6800c](https://github.com/dasch-swiss/dsp-app/commit/cc6800c47536e8f1e3be0510950b3ae7081090ff))
* **project:** replace the 0803 and 081C cover images and add captions ([#3473](https://github.com/dasch-swiss/dsp-app/issues/3473)) ([f4bf764](https://github.com/dasch-swiss/dsp-app/commit/f4bf7646279455a5c5301b1eab69d2a6ac6913a1))
* **resource-editor:** localize the compound representation tab label (DEV-7043) ([#3440](https://github.com/dasch-swiss/dsp-app/issues/3440)) ([71d51d8](https://github.com/dasch-swiss/dsp-app/commit/71d51d84eca95710454c4abb8a50f3c222119f72))


### Maintenances

* **ci:** pin the lockfile npm major via devEngines for Renovate and CI ([#3465](https://github.com/dasch-swiss/dsp-app/issues/3465)) ([4ee9d55](https://github.com/dasch-swiss/dsp-app/commit/4ee9d55972ba3dae43e319f97e4e27fa3061c3ec))
* correct stale commands and trim ask-first rules in CLAUDE.md ([#3474](https://github.com/dasch-swiss/dsp-app/issues/3474)) ([cc2c7ee](https://github.com/dasch-swiss/dsp-app/commit/cc2c7ee0c363cd4618b7f1774b5a510a6fee2f11))
* **deps:** Lock file maintenance ([#3477](https://github.com/dasch-swiss/dsp-app/issues/3477)) ([3de0b2b](https://github.com/dasch-swiss/dsp-app/commit/3de0b2bbf37bf440460ef33e17959a4924a89668))
* **deps:** Update dependency autoprefixer from 10.6.0 to 10.6.1 ([#3458](https://github.com/dasch-swiss/dsp-app/issues/3458)) ([ae00bf5](https://github.com/dasch-swiss/dsp-app/commit/ae00bf57dd45ebd5ce6574aeb0c4106f99c437fa))
* **deps:** Update dependency prettier from 3.9.6 to 3.9.8 ([#3459](https://github.com/dasch-swiss/dsp-app/issues/3459)) ([2205653](https://github.com/dasch-swiss/dsp-app/commit/22056531e4dfc453ec4a63d745afe97a2bbc894e))
* **open-api:** bump dsp-api spec v39.0.0-17-g9ddad36 → v40.0.0-7-g4823ba0 ([#3476](https://github.com/dasch-swiss/dsp-app/issues/3476)) ([b425fed](https://github.com/dasch-swiss/dsp-app/commit/b425feddc907d85a3883e68e63e273393c985840))
* **pixeleye:** bound the job with a timeout and serialize it across refs (DEV-7238) ([#3461](https://github.com/dasch-swiss/dsp-app/issues/3461)) ([c4258c5](https://github.com/dasch-swiss/dsp-app/commit/c4258c59a0d12102b0a42ba4b36bf1a384d23752))
* **pixeleye:** restart the backend automatically when its DB pool wedges (DEV-7238) ([#3466](https://github.com/dasch-swiss/dsp-app/issues/3466)) ([c9af361](https://github.com/dasch-swiss/dsp-app/commit/c9af361f9687966f0ecd454c80764fe1bca66d5b))

## [13.15.0](https://github.com/dasch-swiss/dsp-app/compare/v13.14.2...v13.15.0) (2026-09-21)


### Enhancements

* **ci:** add advisory pixeleye visual regression job (DEV-7238) ([#3421](https://github.com/dasch-swiss/dsp-app/issues/3421)) ([5bbaad8](https://github.com/dasch-swiss/dsp-app/commit/5bbaad8a16e11741bce4e2a1c18312f096ccd0df))
* **project-settings:** replace the Off image setting with Default (DEV-7244) ([#3453](https://github.com/dasch-swiss/dsp-app/issues/3453)) ([bdc9d60](https://github.com/dasch-swiss/dsp-app/commit/bdc9d606aab2e3275d129a80d64388ac7b1fcff7))
* support the geolocation value type in dsp-js and dsp-app (DEV-7286) ([#3448](https://github.com/dasch-swiss/dsp-app/issues/3448)) ([286af86](https://github.com/dasch-swiss/dsp-app/commit/286af861dc0e53352bd03f70ac120450648d69b2))


### Bug Fixes

* **calendar:** make Gregorian toJDN/fromJDN inverses before 1582 ([#3442](https://github.com/dasch-swiss/dsp-app/issues/3442)) ([3b3e4e9](https://github.com/dasch-swiss/dsp-app/commit/3b3e4e92cf377637559d1a00373e2169e6495f8a))
* **ci:** freeze storybook animations so pixeleye stops reporting phantom diffs (DEV-7238) ([#3449](https://github.com/dasch-swiss/dsp-app/issues/3449)) ([238000e](https://github.com/dasch-swiss/dsp-app/commit/238000ec21737d9842b3c33ecfd31f26d7e3ba00))
* **date-picker:** remove unreachable KnoraDate adapter with wrong BCE conversion ([#3441](https://github.com/dasch-swiss/dsp-app/issues/3441)) ([6383270](https://github.com/dasch-swiss/dsp-app/commit/638327081e554d2c327fb9c6b66165fe62456f74))
* **e2e:** wait for the candeleteclass check before deleting a data model class ([#3457](https://github.com/dasch-swiss/dsp-app/issues/3457)) ([440805a](https://github.com/dasch-swiss/dsp-app/commit/440805a714d2b7273c4eb138c2166298ba6548fc))
* **ontology:** translate validator error messages instead of rendering the raw i18n key (DEV-7283) ([#3460](https://github.com/dasch-swiss/dsp-app/issues/3460)) ([ad1a7f5](https://github.com/dasch-swiss/dsp-app/commit/ad1a7f54acd00ae0e732af38f948a2f40a73db1a))
* **resource-editor:** stop the version banner flashing on a versioned ARK (DEV-7208) ([#3443](https://github.com/dasch-swiss/dsp-app/issues/3443)) ([fa0fe14](https://github.com/dasch-swiss/dsp-app/commit/fa0fe146d15a24e537c6b22032a8696dfed65408))
* **session:** stop sending an expired JWT from dsp-js after auto-login rejects it ([#3436](https://github.com/dasch-swiss/dsp-app/issues/3436)) ([b61ecb6](https://github.com/dasch-swiss/dsp-app/commit/b61ecb63e547e5a11bbcbd5068b84892fd002292))


### Maintenances

* **advanced-search:** single source of truth for URL param names ([#3433](https://github.com/dasch-swiss/dsp-app/issues/3433)) ([15e5b48](https://github.com/dasch-swiss/dsp-app/commit/15e5b483fcc1ad36e397a82dd83971a98e4e2d69))
* **ci:** empty commit to give pixeleye a base branch (DEV-7238) ([#3444](https://github.com/dasch-swiss/dsp-app/issues/3444)) ([785f406](https://github.com/dasch-swiss/dsp-app/commit/785f406f90f4e1f07e573be6805ad5393612ee16))
* **deps:** Update actions/cache action from v4.3.0 to v6.1.0 ([#3446](https://github.com/dasch-swiss/dsp-app/issues/3446)) ([bc1764b](https://github.com/dasch-swiss/dsp-app/commit/bc1764b619a369dd09085fe09a3fc14e624d1169))
* **deps:** Update docker-deps ([#3445](https://github.com/dasch-swiss/dsp-app/issues/3445)) ([dd37394](https://github.com/dasch-swiss/dsp-app/commit/dd37394ac7fb918c91fb3e71238ff02d012a89e6))
* **deps:** Update docker-deps (major) ([#3451](https://github.com/dasch-swiss/dsp-app/issues/3451)) ([9ad6394](https://github.com/dasch-swiss/dsp-app/commit/9ad6394d2c9e1cb4ce64388384136de37c4c316b))
* enable unused-imports lint rule at error and clear all 80 violations ([#3439](https://github.com/dasch-swiss/dsp-app/issues/3439)) ([659e316](https://github.com/dasch-swiss/dsp-app/commit/659e316e01d13f8f382c58db34c95ff110da38c5))
* **nix:** add a dev shell pinned to .nvmrc, with direnv ([#3454](https://github.com/dasch-swiss/dsp-app/issues/3454)) ([437725b](https://github.com/dasch-swiss/dsp-app/commit/437725b682ef147c2ad5accdeae798ffa1374ff3))
* remove verified dead code (DEV-7253) ([#3437](https://github.com/dasch-swiss/dsp-app/issues/3437)) ([c400a2f](https://github.com/dasch-swiss/dsp-app/commit/c400a2f3b1e81fe8c9d3f7aba58e8b4cbd6616c6))


### Documentation

* add ARCH-MAP, CONTEXT and ADR-0001 through ADR-0006 ([#3423](https://github.com/dasch-swiss/dsp-app/issues/3423)) ([34a4c29](https://github.com/dasch-swiss/dsp-app/commit/34a4c297d78e4648d03250c464b99740930444e7))
* correct the ADR counts, name the promotion paths and re-anchor ARCH-MAP ([#3456](https://github.com/dasch-swiss/dsp-app/issues/3456)) ([0dbe98b](https://github.com/dasch-swiss/dsp-app/commit/0dbe98bc35b2cade7698874183b3d4a12f1bf12e))

## [13.14.2](https://github.com/dasch-swiss/dsp-app/compare/v13.14.1...v13.14.2) (2026-09-14)


### Bug Fixes

* **dsp-app:** bind isUsersProjects on /my-profile/projects route ([#3432](https://github.com/dasch-swiss/dsp-app/issues/3432)) ([c75c885](https://github.com/dasch-swiss/dsp-app/commit/c75c8858c05cfdf42434014fe75d737acd7de9bc))
* fresh clone setup fails loud on the wrong toolchain ([#3422](https://github.com/dasch-swiss/dsp-app/issues/3422)) ([6b5e056](https://github.com/dasch-swiss/dsp-app/commit/6b5e0565f797324d49a2fd034c3754cd8b12d2a7))
* **resource-editor,help-page:** stop button icons being clipped (DEV-7011) ([#3410](https://github.com/dasch-swiss/dsp-app/issues/3410)) ([d49e3af](https://github.com/dasch-swiss/dsp-app/commit/d49e3af9ce06488af2326c48a087e0169ca4818e))
* **resource-editor:** show the no-access notice for any restricted media (DEV-7072) ([#3415](https://github.com/dasch-swiss/dsp-app/issues/3415)) ([fbcc79f](https://github.com/dasch-swiss/dsp-app/commit/fbcc79f2ee559c4cdad73bf7d715fa674aae9e61))
* **routing:** remove the orphaned /projects route and its 404ing tab link ([#3435](https://github.com/dasch-swiss/dsp-app/issues/3435)) ([4974cc4](https://github.com/dasch-swiss/dsp-app/commit/4974cc43b0f3598629b8b8c80d9e4c97616668b2))
* type-check e2e cypress specs and repair imports to deleted libraries ([#3434](https://github.com/dasch-swiss/dsp-app/issues/3434)) ([182a2a4](https://github.com/dasch-swiss/dsp-app/commit/182a2a4bd610fcbba3ca95d3f78206528e33abc0))


### Maintenances

* **deps:** Lock file maintenance ([#3430](https://github.com/dasch-swiss/dsp-app/issues/3430)) ([478c717](https://github.com/dasch-swiss/dsp-app/commit/478c717f4f4b38f9b8375bd578cfa3d4ff0eb822))
* **deps:** Update dependency @sentry/angular from 10.73.0 to 10.74.0 ([#3427](https://github.com/dasch-swiss/dsp-app/issues/3427)) ([b1cf512](https://github.com/dasch-swiss/dsp-app/commit/b1cf512dba85d73a72e419ce843da7dd155802d9))
* **deps:** Update dependency angular-html-parser from 10.11.0 to 10.12.0 ([#3428](https://github.com/dasch-swiss/dsp-app/issues/3428)) ([49c922b](https://github.com/dasch-swiss/dsp-app/commit/49c922b141d25b33f522dcc474f27609d0a8c4dd))
* **deps:** Update dependency autoprefixer from 10.5.5 to 10.5.6 ([#3424](https://github.com/dasch-swiss/dsp-app/issues/3424)) ([33b7316](https://github.com/dasch-swiss/dsp-app/commit/33b7316d8fb26146518e3159bbbcbc1cb4c086e5))
* **deps:** Update dependency ng-mocks from 14.17.3 to 14.17.4 ([#3414](https://github.com/dasch-swiss/dsp-app/issues/3414)) ([18a717e](https://github.com/dasch-swiss/dsp-app/commit/18a717e983be1d302f5471c288c8a0ecc49eb216))
* **deps:** Update dependency ng-mocks from 14.17.4 to 14.17.5 ([#3418](https://github.com/dasch-swiss/dsp-app/issues/3418)) ([ee5bb84](https://github.com/dasch-swiss/dsp-app/commit/ee5bb84fa555ea0c2835e85707baede9f7c3af2b))
* **deps:** Update dependency ng-mocks from 14.17.5 to 14.17.6 ([#3425](https://github.com/dasch-swiss/dsp-app/issues/3425)) ([8eab77f](https://github.com/dasch-swiss/dsp-app/commit/8eab77f9b3cc0125fb93387036a897e57d9c029e))
* **deps:** Update dependency openseadragon from 6.1.0 to 6.1.1 ([#3426](https://github.com/dasch-swiss/dsp-app/issues/3426)) ([196f020](https://github.com/dasch-swiss/dsp-app/commit/196f020f1485235a93fe9ba22fa43c6015896a5a))
* **deps:** Update dependency zod from 4.5.4 to 4.6.2 ([#3429](https://github.com/dasch-swiss/dsp-app/issues/3429)) ([d9feda8](https://github.com/dasch-swiss/dsp-app/commit/d9feda87713d8471847a5a16d35a0e3c3feb345b))
* **deps:** Update typescript-eslint monorepo from 8.69.0 to 8.70.0 ([#3419](https://github.com/dasch-swiss/dsp-app/issues/3419)) ([d4fd568](https://github.com/dasch-swiss/dsp-app/commit/d4fd5689e3988658513e28dca1f01e346907096e))
* **open-api:** bump dsp-api spec v38.0.0-8-gdf2abf9 → v38.1.0-5-g35a36e3 ([#3416](https://github.com/dasch-swiss/dsp-app/issues/3416)) ([3096816](https://github.com/dasch-swiss/dsp-app/commit/309681667b295fab48a134c2dbdf469670661e3c))
* **openapi:** clear the real generated output dir before regenerating ([#3431](https://github.com/dasch-swiss/dsp-app/issues/3431)) ([47ebc35](https://github.com/dasch-swiss/dsp-app/commit/47ebc356e206f8f28ecdf162add08b6d4fd54bb5))
* remove pre-Claude-5 ceremony from CLAUDE.md ([#3420](https://github.com/dasch-swiss/dsp-app/issues/3420)) ([5b543f9](https://github.com/dasch-swiss/dsp-app/commit/5b543f9c36de4ef1cab569fca9329428e049d8f5))
* remove the active/inactive project concept from dsp-app ([#3397](https://github.com/dasch-swiss/dsp-app/issues/3397)) ([9f8ac74](https://github.com/dasch-swiss/dsp-app/commit/9f8ac7472d4193554753df4c4c98f48323b8b0ae))

## [13.14.1](https://github.com/dasch-swiss/dsp-app/compare/v13.14.0...v13.14.1) (2026-09-07)


### Bug Fixes

* **styles:** restore the Google Fonts icon stylesheet (DEV-7011) ([#3408](https://github.com/dasch-swiss/dsp-app/issues/3408)) ([7a43844](https://github.com/dasch-swiss/dsp-app/commit/7a438445f912e3cb5e283a1b5f3f0ffcdfaa7947))

## [13.14.0](https://github.com/dasch-swiss/dsp-app/compare/v13.13.1...v13.14.0) (2026-09-07)


### Enhancements

* **project-settings:** add the View restrictions page (DEV-6868) ([#3321](https://github.com/dasch-swiss/dsp-app/issues/3321)) ([0c417ea](https://github.com/dasch-swiss/dsp-app/commit/0c417ea5da7cd8b6af7594d03a0330b3b9a9bc41))


### Bug Fixes

* **ontology:** load project ontologies and lists once per editor visit (DEV-7130) ([#3396](https://github.com/dasch-swiss/dsp-app/issues/3396)) ([48705ac](https://github.com/dasch-swiss/dsp-app/commit/48705ac88686c2627f59799bf1a9d6b019ef2e03))
* **resource-editor:** drop horizontal padding on property values (DEV-6869) ([#3398](https://github.com/dasch-swiss/dsp-app/issues/3398)) ([e6b3942](https://github.com/dasch-swiss/dsp-app/commit/e6b394208f7e5022c2b1c045aaf975e7ada07ace))
* **styles:** load Material Icons locally so glyphs are not clipped (DEV-7068, DEV-7069) ([#3384](https://github.com/dasch-swiss/dsp-app/issues/3384)) ([e12138a](https://github.com/dasch-swiss/dsp-app/commit/e12138a371fcfa587171a0254f6c168f0ca19262))
* **styles:** restore default font-size on .material-icons (DEV-7068) ([#3406](https://github.com/dasch-swiss/dsp-app/issues/3406)) ([f786014](https://github.com/dasch-swiss/dsp-app/commit/f786014504d1e684279d02d76b31f089b7ea7398))
* **styles:** undo the .material-icons regressions from [#3384](https://github.com/dasch-swiss/dsp-app/issues/3384) / [#3406](https://github.com/dasch-swiss/dsp-app/issues/3406) (DEV-7011) ([#3407](https://github.com/dasch-swiss/dsp-app/issues/3407)) ([f073bff](https://github.com/dasch-swiss/dsp-app/commit/f073bffde3b649a0f05265f9d3f487a5f0c639b9))
* translate the "Found in" property names on search results (DEV-5452) ([#3391](https://github.com/dasch-swiss/dsp-app/issues/3391)) ([f7fb298](https://github.com/dasch-swiss/dsp-app/commit/f7fb29894e1b18c09bc3eeeac9039a7bdf958a9c))
* translate the help page and footer (DEV-7006) ([#3367](https://github.com/dasch-swiss/dsp-app/issues/3367)) ([374f4ee](https://github.com/dasch-swiss/dsp-app/commit/374f4ee61e5b4f8f63898a7d860d0f9b174d82cb))


### Maintenances

* **deps:** Lock file maintenance ([#3405](https://github.com/dasch-swiss/dsp-app/issues/3405)) ([bba9903](https://github.com/dasch-swiss/dsp-app/commit/bba99030102e20a371b4018bb4fa40cf27d63359))
* **deps:** Update dependency @sentry/angular from 10.72.0 to 10.73.0 ([#3394](https://github.com/dasch-swiss/dsp-app/issues/3394)) ([8013a14](https://github.com/dasch-swiss/dsp-app/commit/8013a1424894acc64bdeedb247221c28160f7f20))
* **deps:** Update dependency postcss from 8.5.26 to 8.5.28 ([#3399](https://github.com/dasch-swiss/dsp-app/issues/3399)) ([47fe084](https://github.com/dasch-swiss/dsp-app/commit/47fe084ceaeedf3e06d6b4e061cc60e0475f1c82))
* **deps:** Update dependency postcss-preset-env from 11.5.0 to 11.5.1 ([#3393](https://github.com/dasch-swiss/dsp-app/issues/3393)) ([7c9f47b](https://github.com/dasch-swiss/dsp-app/commit/7c9f47b1fbe9aa90db76f0823f9dba9b1e01a6db))
* **deps:** Update dependency zone.js from 0.16.2 to 0.16.3 ([#3400](https://github.com/dasch-swiss/dsp-app/issues/3400)) ([8c6a387](https://github.com/dasch-swiss/dsp-app/commit/8c6a38763236d9a6169c8609e321fcc735780051))
* **deps:** Update grafana/grafana Docker tag to v13.2.1 ([#3401](https://github.com/dasch-swiss/dsp-app/issues/3401)) ([6d41aa2](https://github.com/dasch-swiss/dsp-app/commit/6d41aa2499e89a1724e394440eac01dc7a01f7df))
* **deps:** Update jest-deps from 30.4.2 to 30.5.0 ([#3389](https://github.com/dasch-swiss/dsp-app/issues/3389)) ([4aa33c9](https://github.com/dasch-swiss/dsp-app/commit/4aa33c948b315ec9504080d6e43a330783005a87))
* **deps:** Update jest-deps from 30.5.0 to 30.5.1 ([#3402](https://github.com/dasch-swiss/dsp-app/issues/3402)) ([5e33d2f](https://github.com/dasch-swiss/dsp-app/commit/5e33d2fe8b60dc2ce1bd0ffc55dc65dc144fed52))
* **deps:** Update storybook monorepo from 10.5.10 to 10.6.0 ([#3403](https://github.com/dasch-swiss/dsp-app/issues/3403)) ([25db6d6](https://github.com/dasch-swiss/dsp-app/commit/25db6d6e33a8f9ca64d1fef3232326db809339ab))
* **deps:** Update typescript-eslint monorepo from 8.68.0 to 8.69.0 ([#3404](https://github.com/dasch-swiss/dsp-app/issues/3404)) ([065fa26](https://github.com/dasch-swiss/dsp-app/commit/065fa2602d8ed976e26f3c02905d9176b02f1974))
* **open-api:** bump dsp-api spec v37.8.0-6-ge1c71e1 → v38.0.0-6-gf814ae1 ([#3392](https://github.com/dasch-swiss/dsp-app/issues/3392)) ([116ae9f](https://github.com/dasch-swiss/dsp-app/commit/116ae9f1acde92f2b37deb89e1ca4ad96eb416da))
* **open-api:** bump dsp-api spec v38.0.0-6-gf814ae1 → v38.0.0-8-gdf2abf9 ([#3395](https://github.com/dasch-swiss/dsp-app/issues/3395)) ([d13158e](https://github.com/dasch-swiss/dsp-app/commit/d13158ea5d353c49755f41bcddbe127eaa58d263))

## [13.13.1](https://github.com/dasch-swiss/dsp-app/compare/v13.13.0...v13.13.1) (2026-08-31)


### Bug Fixes

* **audio:** bind the audio file URL as a plain string (DEV-7010) ([#3368](https://github.com/dasch-swiss/dsp-app/issues/3368)) ([d8eb82d](https://github.com/dasch-swiss/dsp-app/commit/d8eb82d3aa25207d7e1bc94d42b2f4bfd915ea89))
* **representation:** show a no-access message instead of an endless spinner for restricted media (DEV-7016) ([#3383](https://github.com/dasch-swiss/dsp-app/issues/3383)) ([040fbc3](https://github.com/dasch-swiss/dsp-app/commit/040fbc3989662c09d34afaa6285613411453a94a))
* **resource-editor:** keep single-value property text selectable (DEV-7034) ([#3388](https://github.com/dasch-swiss/dsp-app/issues/3388)) ([92ae060](https://github.com/dasch-swiss/dsp-app/commit/92ae060fca054411a99cc4f36ff6a033bbcc97ef))
* **video:** surface initialisation state instead of an empty media box (DEV-7026) ([#3371](https://github.com/dasch-swiss/dsp-app/issues/3371)) ([b274f3c](https://github.com/dasch-swiss/dsp-app/commit/b274f3c3423a39e75d70d512b5c26b541205a447))


### Maintenances

* **deps:** Lock file maintenance ([#3387](https://github.com/dasch-swiss/dsp-app/issues/3387)) ([4a3427d](https://github.com/dasch-swiss/dsp-app/commit/4a3427d051764bc07cc227c3a6edc9ed3a74095f))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.40.1 to 2.41.0 ([#3379](https://github.com/dasch-swiss/dsp-app/issues/3379)) ([66d41ce](https://github.com/dasch-swiss/dsp-app/commit/66d41ce1fdbbe4983dc277878b445fdc9c7355e2))
* **deps:** Update dependency @sentry/angular from 10.70.0 to 10.71.0 ([#3381](https://github.com/dasch-swiss/dsp-app/issues/3381)) ([c91f5a5](https://github.com/dasch-swiss/dsp-app/commit/c91f5a5a39b8c82fb9d7ac1a6f65e3649cb4e487))
* **deps:** Update dependency cypress from 15.20.1 to 15.21.0 ([#3374](https://github.com/dasch-swiss/dsp-app/issues/3374)) ([de3c655](https://github.com/dasch-swiss/dsp-app/commit/de3c655f84ce517a44253ec9fc7765f433344000))
* **deps:** Update dependency cypress from 15.21.0 to 15.21.1 ([#3385](https://github.com/dasch-swiss/dsp-app/issues/3385)) ([86a8a39](https://github.com/dasch-swiss/dsp-app/commit/86a8a39c2ee49717f6b82b0150572fb79dac3967))
* **deps:** Update dependency ng-mocks from 14.17.2 to 14.17.3 ([#3378](https://github.com/dasch-swiss/dsp-app/issues/3378)) ([f436fb5](https://github.com/dasch-swiss/dsp-app/commit/f436fb539dcd1c7d9f9f4ebbec290f9b28e8562d))
* **deps:** Update dependency postcss-preset-env from 11.4.0 to 11.5.0 ([#3386](https://github.com/dasch-swiss/dsp-app/issues/3386)) ([9c7aead](https://github.com/dasch-swiss/dsp-app/commit/9c7aead6192aafd9b180a932e4c34ce318679a2f))
* **deps:** Update grafana/grafana Docker tag to v13.2.0 ([#3375](https://github.com/dasch-swiss/dsp-app/issues/3375)) ([94bbc7c](https://github.com/dasch-swiss/dsp-app/commit/94bbc7c02026bb7a25bc095a1862309721665d72))
* **deps:** Update typescript-eslint monorepo from 8.67.0 to 8.68.0 ([#3382](https://github.com/dasch-swiss/dsp-app/issues/3382)) ([a3ca4fd](https://github.com/dasch-swiss/dsp-app/commit/a3ca4fd2e5af9eefa3b2452ae67fb909e1b1791f))
* **open-api:** bump dsp-api spec v37.5.2-5-ge8dcdc8 → v37.8.0-5-g06cbc60 ([#3377](https://github.com/dasch-swiss/dsp-app/issues/3377)) ([6da38eb](https://github.com/dasch-swiss/dsp-app/commit/6da38ebfab921931fd9b367d8a86be82023cb319))
* **open-api:** bump dsp-api spec v37.8.0-5-g06cbc60 → v37.8.0-6-ge1c71e1 ([#3380](https://github.com/dasch-swiss/dsp-app/issues/3380)) ([e0667ca](https://github.com/dasch-swiss/dsp-app/commit/e0667cad5e4357337f1d0e4935d702f04d500ae2))
* **project:** replace 0103 cover image with high-res version and add caption ([#3376](https://github.com/dasch-swiss/dsp-app/issues/3376)) ([6ae10c3](https://github.com/dasch-swiss/dsp-app/commit/6ae10c35cff92a62e67e9f7b6b31b47191dd13c8))
* slim CLAUDE.md to non-derivable guidance and repair Claude skill definitions ([#3372](https://github.com/dasch-swiss/dsp-app/issues/3372)) ([2fed762](https://github.com/dasch-swiss/dsp-app/commit/2fed762c18b19d4373e18f8a31e24667231da5cc))

## [13.13.0](https://github.com/dasch-swiss/dsp-app/compare/v13.12.5...v13.13.0) (2026-08-24)


### Enhancements

* scroll outer container if min zoom is reached ([#3359](https://github.com/dasch-swiss/dsp-app/issues/3359)) ([7a45406](https://github.com/dasch-swiss/dsp-app/commit/7a454063d7f160bb037b1b3a1a49fdcbb36415e8))
* show the resource class on search results (DEV-5452) ([#3360](https://github.com/dasch-swiss/dsp-app/issues/3360)) ([4a9ad21](https://github.com/dasch-swiss/dsp-app/commit/4a9ad2144b6a21d1a71376bee4df5307ba475f19))


### Bug Fixes

* render the pager's "Next" label before its arrow icon ([#3366](https://github.com/dasch-swiss/dsp-app/issues/3366)) ([3b5b836](https://github.com/dasch-swiss/dsp-app/commit/3b5b836241aa20d84d970ecd9b5cfb8fda2d25b0))


### Maintenances

* **deps:** Lock file maintenance ([#3365](https://github.com/dasch-swiss/dsp-app/issues/3365)) ([5ba4593](https://github.com/dasch-swiss/dsp-app/commit/5ba45936f7803a77caa419324defd426bd320daa))
* **deps:** Update dependency ng-mocks from 14.17.1 to 14.17.2 ([#3362](https://github.com/dasch-swiss/dsp-app/issues/3362)) ([c013f65](https://github.com/dasch-swiss/dsp-app/commit/c013f650174d5395dfde5cecdbe6a7c12656d9ad))
* **deps:** Update dependency uuid from 14.0.1 to 14.0.2 ([#3363](https://github.com/dasch-swiss/dsp-app/issues/3363)) ([9b770b2](https://github.com/dasch-swiss/dsp-app/commit/9b770b264460f6de2361309723d6e1a70b44a4cc))
* **deps:** Update storybook monorepo from 10.5.8 to 10.5.10 ([#3364](https://github.com/dasch-swiss/dsp-app/issues/3364)) ([12bff0a](https://github.com/dasch-swiss/dsp-app/commit/12bff0a0d9bb3d0b5b63b60e5f51a09e99f5db70))

## [13.12.5](https://github.com/dasch-swiss/dsp-app/compare/v13.12.4...v13.12.5) (2026-08-19)


### Bug Fixes

* add UTF-8 BOM and file extension to CSV downloads ([#3349](https://github.com/dasch-swiss/dsp-app/issues/3349)) ([19e9fda](https://github.com/dasch-swiss/dsp-app/commit/19e9fda8ed068f02a1186f560922b53c8c82e9e3))
* **ck-editor:** show the link balloon inside dialogs (DEV-6997) ([#3358](https://github.com/dasch-swiss/dsp-app/issues/3358)) ([5250f5f](https://github.com/dasch-swiss/dsp-app/commit/5250f5f7d15a3bc938b39785ddff620a12e79522))
* show "Placeholder" in the legal overlay and stop its license column colliding into the other rows ([#3352](https://github.com/dasch-swiss/dsp-app/issues/3352)) ([3e83f63](https://github.com/dasch-swiss/dsp-app/commit/3e83f63aeb6a509d89032ff7664ffac72e7d14e6))
* stop the rights statement rendering the raw placeholder sentinel ([#3355](https://github.com/dasch-swiss/dsp-app/issues/3355)) ([db2c1b7](https://github.com/dasch-swiss/dsp-app/commit/db2c1b7c45881d7bdbbe7ffdaefa8d462d12fe64))


### Maintenances

* **deps:** cap @swc/core at the @jscutlery/swc-angular peer range ([#3354](https://github.com/dasch-swiss/dsp-app/issues/3354)) ([b1b345e](https://github.com/dasch-swiss/dsp-app/commit/b1b345e38b1e870d26388eaa2112171b633e5eab))
* **deps:** Lock file maintenance ([#3350](https://github.com/dasch-swiss/dsp-app/issues/3350)) ([2faf90b](https://github.com/dasch-swiss/dsp-app/commit/2faf90b67b56f86317436df4e2dc7dd1d2e7fb89))
* **deps:** pin jsdom to unblock lock file maintenance ([#3343](https://github.com/dasch-swiss/dsp-app/issues/3343)) ([370ca2c](https://github.com/dasch-swiss/dsp-app/commit/370ca2cd8b3bd35a426cc75547be00d53181015d))
* **deps:** Update dependency @faker-js/faker from 10.5.0 to 10.6.0 ([#3345](https://github.com/dasch-swiss/dsp-app/issues/3345)) ([0c39f83](https://github.com/dasch-swiss/dsp-app/commit/0c39f8341b5eb42344bc502da674bfc5c284370b))
* **deps:** Update dependency postcss-import from 16.2.0 to 17.0.0 ([#3348](https://github.com/dasch-swiss/dsp-app/issues/3348)) ([b6a9bd1](https://github.com/dasch-swiss/dsp-app/commit/b6a9bd1d9bd0aa33d9198b8e50643325730fc807))
* **deps:** Update dependency postcss-preset-env from 11.3.2 to 11.4.0 ([#3356](https://github.com/dasch-swiss/dsp-app/issues/3356)) ([4c91d42](https://github.com/dasch-swiss/dsp-app/commit/4c91d422bb7c50c2f174136cf02847b1ebc5ac89))
* **deps:** Update typescript-eslint monorepo from 8.66.0 to 8.67.0 ([#3347](https://github.com/dasch-swiss/dsp-app/issues/3347)) ([a26c41c](https://github.com/dasch-swiss/dsp-app/commit/a26c41ce7fd3494ec86a0f060e654bbb2c2a1648))


### Documentation

* drop /latest segment from docs.dasch.swiss links ([#3353](https://github.com/dasch-swiss/dsp-app/issues/3353)) ([a05cb48](https://github.com/dasch-swiss/dsp-app/commit/a05cb482c9e2f6a0a84250c30a7b524f59244819))

## [13.12.4](https://github.com/dasch-swiss/dsp-app/compare/v13.12.3...v13.12.4) (2026-08-17)


### Bug Fixes

* **ci:** gate the Claude Code workflow to repo members (DEV-6884) ([#3337](https://github.com/dasch-swiss/dsp-app/issues/3337)) ([74d9144](https://github.com/dasch-swiss/dsp-app/commit/74d91444fe574bcb4ecbc1e6919fd388f3d94970))
* **error-handler:** stop claiming the user is offline on any status 0 (DEV-6935) ([#3333](https://github.com/dasch-swiss/dsp-app/issues/3333)) ([268d698](https://github.com/dasch-swiss/dsp-app/commit/268d6983fe50046a37febd1308676afd034faa76))
* **error-handler:** test the IIIF failure before the generic one (DEV-6946) ([#3334](https://github.com/dasch-swiss/dsp-app/issues/3334)) ([bedc086](https://github.com/dasch-swiss/dsp-app/commit/bedc086af59490d4c290538d907581b7edc52229))
* **search:** enforce the term rules in the search inputs (DEV-6930) ([#3327](https://github.com/dasch-swiss/dsp-app/issues/3327)) ([8d920ff](https://github.com/dasch-swiss/dsp-app/commit/8d920ff0f7d8fe5843ff31e32e82de9bfc9fde08))


### Maintenances

* **ci:** rebuild the review gate — blocking predicate, --effort medium, corrected tool set ([#3336](https://github.com/dasch-swiss/dsp-app/issues/3336)) ([86d2767](https://github.com/dasch-swiss/dsp-app/commit/86d27670798cbf1c637460e7300e27d963144a77))
* **ci:** verify constructed strings against spec preconditions, pin review to --effort high ([#3335](https://github.com/dasch-swiss/dsp-app/issues/3335)) ([7711c30](https://github.com/dasch-swiss/dsp-app/commit/7711c302ff9026d3b4ca32874af6018d2738caa8))
* **deps:** Update dependency @sentry/angular from 10.69.0 to 10.70.0 ([#3340](https://github.com/dasch-swiss/dsp-app/issues/3340)) ([14bd16f](https://github.com/dasch-swiss/dsp-app/commit/14bd16fc2b7535810da153f31104afe951d2863f))
* **deps:** Update dependency cypress from 15.19.0 to 15.20.0 ([#3330](https://github.com/dasch-swiss/dsp-app/issues/3330)) ([c72e798](https://github.com/dasch-swiss/dsp-app/commit/c72e79813170e2c0fa2238bbc2467a8e7b489f5a))
* **deps:** Update dependency cypress from 15.20.0 to 15.20.1 ([#3338](https://github.com/dasch-swiss/dsp-app/issues/3338)) ([a5f958d](https://github.com/dasch-swiss/dsp-app/commit/a5f958dbc2284bd55affc62e92a5f64e8e6e7590))
* **deps:** Update dependency ng-mocks from 14.16.1 to 14.17.1 ([#3341](https://github.com/dasch-swiss/dsp-app/issues/3341)) ([3280e16](https://github.com/dasch-swiss/dsp-app/commit/3280e165c34d8597559e10aba42f4931bea6bab2))
* **deps:** Update dependency openseadragon from 6.0.2 to 6.1.0 ([#3331](https://github.com/dasch-swiss/dsp-app/issues/3331)) ([41cf79e](https://github.com/dasch-swiss/dsp-app/commit/41cf79e37994b4a1136fa287faae116c8c4e6493))
* **deps:** Update dependency postcss-import from 16.1.1 to 16.2.0 ([#3342](https://github.com/dasch-swiss/dsp-app/issues/3342)) ([60f8cdb](https://github.com/dasch-swiss/dsp-app/commit/60f8cdb7bb01ef14747cf17bcebf0b244244470f))
* **deps:** Update storybook monorepo from 10.5.6 to 10.5.7 ([#3328](https://github.com/dasch-swiss/dsp-app/issues/3328)) ([5c49674](https://github.com/dasch-swiss/dsp-app/commit/5c496740714621d6b4b2fd4e1e79bab3401a7b77))
* **deps:** Update storybook monorepo from 10.5.7 to 10.5.8 ([#3339](https://github.com/dasch-swiss/dsp-app/issues/3339)) ([95bbd9d](https://github.com/dasch-swiss/dsp-app/commit/95bbd9da1c2c987bf4297a8885e62a4d14cf6ffb))
* **deps:** Update typescript-eslint monorepo from 8.65.0 to 8.66.0 ([#3332](https://github.com/dasch-swiss/dsp-app/issues/3332)) ([aac465d](https://github.com/dasch-swiss/dsp-app/commit/aac465dbe715df331a53fb38b4b2fb538a5d3a8a))

## [13.12.3](https://github.com/dasch-swiss/dsp-app/compare/v13.12.2...v13.12.3) (2026-08-10)


### Bug Fixes

* **error-handler:** show the reason of a 400 whose body is knora-api:error ([#3326](https://github.com/dasch-swiss/dsp-app/issues/3326)) ([5f96ccc](https://github.com/dasch-swiss/dsp-app/commit/5f96cccd8c46b044a7f9b2d6ce316eb253f3129d))
* **error-handler:** stop AppErrorHandler from throwing on the paths that still could (DEV-6872) ([#3315](https://github.com/dasch-swiss/dsp-app/issues/3315)) ([2f6128c](https://github.com/dasch-swiss/dsp-app/commit/2f6128c1f3c8592ff172187faa93337df43e306f))
* **search:** show the server's reason in the search failure panel ([#3320](https://github.com/dasch-swiss/dsp-app/issues/3320)) ([484da38](https://github.com/dasch-swiss/dsp-app/commit/484da386e3126b815fed741f971bf907c47bd156))


### Maintenances

* **ci:** roll the review prompt back to baseline and patch it against false flags ([#3316](https://github.com/dasch-swiss/dsp-app/issues/3316)) ([530e5d5](https://github.com/dasch-swiss/dsp-app/commit/530e5d5511fd537f274bee6323062229c9ff7b31))
* **deps:** Update dependency ng-mocks from 14.15.3 to 14.16.0 ([#3319](https://github.com/dasch-swiss/dsp-app/issues/3319)) ([b0ff95f](https://github.com/dasch-swiss/dsp-app/commit/b0ff95f9fb29d96e24b94b95ad7ff01c4c015b68))
* **deps:** Update dependency ng-mocks from 14.16.0 to 14.16.1 ([#3322](https://github.com/dasch-swiss/dsp-app/issues/3322)) ([4c236e3](https://github.com/dasch-swiss/dsp-app/commit/4c236e39f84e08d8518da41979b8e0153135586b))
* **deps:** Update dependency postcss from 8.5.25 to 8.5.26 ([#3324](https://github.com/dasch-swiss/dsp-app/issues/3324)) ([8655ed6](https://github.com/dasch-swiss/dsp-app/commit/8655ed6a762f4de71650844325f09c9ec7410ba1))
* **deps:** Update grafana/grafana Docker tag to v13.1.3 ([#3325](https://github.com/dasch-swiss/dsp-app/issues/3325)) ([d5cefe5](https://github.com/dasch-swiss/dsp-app/commit/d5cefe514f6191733ab7f34cb52fcba2b479531e))
* **deps:** Update storybook monorepo from 10.5.5 to 10.5.6 ([#3318](https://github.com/dasch-swiss/dsp-app/issues/3318)) ([1ee7c40](https://github.com/dasch-swiss/dsp-app/commit/1ee7c408d2ba21fda2dc75e74c7a5da02e9326ca))
* **open-api:** bump dsp-api spec v37.4.0-16-g8cf16d9 → v37.5.2-5-ge8dcdc8 ([#3323](https://github.com/dasch-swiss/dsp-app/issues/3323)) ([dac42cc](https://github.com/dasch-swiss/dsp-app/commit/dac42cc0218512ef3dd1244208aae5c4fed1960d))

## [13.12.2](https://github.com/dasch-swiss/dsp-app/compare/v13.12.1...v13.12.2) (2026-08-05)


### Bug Fixes

* **error-handler:** bind the ErrorHandler token without a stale deps list (DEV-6872) ([#3314](https://github.com/dasch-swiss/dsp-app/issues/3314)) ([cd51809](https://github.com/dasch-swiss/dsp-app/commit/cd51809863638249d7ad1f68136504cc8857035f))


### Maintenances

* **deps:** Update grafana-faro-deps from 2.8.2 to 2.9.0 ([#3312](https://github.com/dasch-swiss/dsp-app/issues/3312)) ([c946a10](https://github.com/dasch-swiss/dsp-app/commit/c946a109c700ef5a026c23721a0e97e1b058ba8c))

## [13.12.1](https://github.com/dasch-swiss/dsp-app/compare/v13.12.0...v13.12.1) (2026-08-03)


### Bug Fixes

* **advanced-search:** negate over whole property for value/list "does not equal" (DEV-6889) ([#3309](https://github.com/dasch-swiss/dsp-app/issues/3309)) ([e592703](https://github.com/dasch-swiss/dsp-app/commit/e592703b3f16368effe639e2dafc51dd48fc0e39))
* **advanced-search:** order by ?label when sorting on rdfs:label (DEV-6889 follow-up) ([#3311](https://github.com/dasch-swiss/dsp-app/issues/3311)) ([81284f8](https://github.com/dasch-swiss/dsp-app/commit/81284f851e34e84bd78ed48c288c9f672fcb6b00))

## [13.12.0](https://github.com/dasch-swiss/dsp-app/compare/v13.11.0...v13.12.0) (2026-08-03)


### Enhancements

* add 0113 (Women Martyrs in Action) project cover image and credit ([#3287](https://github.com/dasch-swiss/dsp-app/issues/3287)) ([229891c](https://github.com/dasch-swiss/dsp-app/commit/229891cc0e72f2ef649ebf494535f973d4141605))


### Bug Fixes

* **advanced-search:** anchor ?mainRes for class-less non-fulltext searches (DEV-6894) ([#3306](https://github.com/dasch-swiss/dsp-app/issues/3306)) ([ffc139e](https://github.com/dasch-swiss/dsp-app/commit/ffc139ec54bf2b1b0d8cc3ff645d497e11a7377b))
* **advanced-search:** translate list-value and resource-class chips (DEV-6857) ([#3290](https://github.com/dasch-swiss/dsp-app/issues/3290)) ([9216268](https://github.com/dasch-swiss/dsp-app/commit/9216268a2a05aeb1ab418436e27b29644125687f))
* correct 085C license caption map key casing (DEV-6862) ([#3289](https://github.com/dasch-swiss/dsp-app/issues/3289)) ([97a6fac](https://github.com/dasch-swiss/dsp-app/commit/97a6fac11bfd9c47c9a9b2013d0acd43e981e0e4))
* **error-handler:** report API errors to telemetry instead of only the non-HTTP branch ([#3298](https://github.com/dasch-swiss/dsp-app/issues/3298)) ([3beca53](https://github.com/dasch-swiss/dsp-app/commit/3beca5321d658a3f1e397ec4f4e71e546e72b964))
* **i18n:** pick data-side labels via a fixed fallback chain (DEV-6875) ([#3299](https://github.com/dasch-swiss/dsp-app/issues/3299)) ([8c3006c](https://github.com/dasch-swiss/dsp-app/commit/8c3006c3a9884fc5ceefc43461991b1d169f1367))
* **project:** stop the sidenav spinner and keep the resource list when its count query fails ([#3292](https://github.com/dasch-swiss/dsp-app/issues/3292)) ([bd17fef](https://github.com/dasch-swiss/dsp-app/commit/bd17fefda2668bc07b7a50a99d75a5ef1c9ac76e))
* **search:** stop the spinner and show a persistent failure state when a search fails ([#3291](https://github.com/dasch-swiss/dsp-app/issues/3291)) ([42e2c09](https://github.com/dasch-swiss/dsp-app/commit/42e2c09deffabc30647024260e0fb5cbb990ff9e))


### Maintenances

* **ci:** auto-approve dsp-api spec-bump PRs ([#3288](https://github.com/dasch-swiss/dsp-app/issues/3288)) ([5a107bc](https://github.com/dasch-swiss/dsp-app/commit/5a107bc0a1a0935af7ac7be8ffa35a9297cd3aeb))
* **ci:** sharpen the Claude review prompt against speculative findings ([#3300](https://github.com/dasch-swiss/dsp-app/issues/3300)) ([4d607d7](https://github.com/dasch-swiss/dsp-app/commit/4d607d79b800687e71df6ca6f07dcfff6ac88152))
* **deps:** Update dependency @sentry/angular from 10.67.0 to 10.68.0 ([#3294](https://github.com/dasch-swiss/dsp-app/issues/3294)) ([5103129](https://github.com/dasch-swiss/dsp-app/commit/5103129f8e1d3aa1dfcab03abc3fa875a396e1ce))
* **deps:** Update dependency @sentry/angular from 10.68.0 to 10.69.0 ([#3305](https://github.com/dasch-swiss/dsp-app/issues/3305)) ([7b4989e](https://github.com/dasch-swiss/dsp-app/commit/7b4989eb57e37f238a480b265c6b572486432f1c))
* **deps:** Update dependency @swc/core from 1.15.46 to 1.15.47 ([#3302](https://github.com/dasch-swiss/dsp-app/issues/3302)) ([56d660a](https://github.com/dasch-swiss/dsp-app/commit/56d660afbb9c7db104fe2621ed1e2fdc92873324))
* **deps:** Update dependency cypress from 15.18.1 to 15.19.0 ([#3295](https://github.com/dasch-swiss/dsp-app/issues/3295)) ([90f6528](https://github.com/dasch-swiss/dsp-app/commit/90f6528ec359902a5da51e94494beb99b9c31c2f))
* **deps:** Update dependency postcss from 8.5.22 to 8.5.23 ([#3283](https://github.com/dasch-swiss/dsp-app/issues/3283)) ([133515c](https://github.com/dasch-swiss/dsp-app/commit/133515c623a9fd930607982ca7b3e4b3102f0f12))
* **deps:** Update dependency postcss from 8.5.23 to 8.5.25 ([#3304](https://github.com/dasch-swiss/dsp-app/issues/3304)) ([c86254d](https://github.com/dasch-swiss/dsp-app/commit/c86254d730e9bc3a53c270d1b17fbdc641b27f5f))
* **deps:** Update dependency ts-jest from 29.4.11 to 29.4.12 ([#3285](https://github.com/dasch-swiss/dsp-app/issues/3285)) ([64a31b9](https://github.com/dasch-swiss/dsp-app/commit/64a31b92ecef38f054bfb220b5308395f6565227))
* **deps:** Update dependency wait-on from 9.0.10 to 9.1.0 ([#3296](https://github.com/dasch-swiss/dsp-app/issues/3296)) ([cd1504a](https://github.com/dasch-swiss/dsp-app/commit/cd1504aaa948881f976f14ea380633029dfba683))
* **deps:** Update github-actions (major) ([#3297](https://github.com/dasch-swiss/dsp-app/issues/3297)) ([525966b](https://github.com/dasch-swiss/dsp-app/commit/525966b4614b1d3f82b4dbe42734508dbb13b6b9))
* **deps:** Update grafana/grafana Docker tag to v13.1.1 ([#3286](https://github.com/dasch-swiss/dsp-app/issues/3286)) ([840efaf](https://github.com/dasch-swiss/dsp-app/commit/840efaff8cb4690f97bfb91710cf0f8c37c534bb))
* **deps:** Update storybook monorepo from 10.5.3 to 10.5.4 ([#3293](https://github.com/dasch-swiss/dsp-app/issues/3293)) ([16a2c6a](https://github.com/dasch-swiss/dsp-app/commit/16a2c6a28f9af64beb6907cc662af6fb6babeee5))
* **deps:** Update storybook monorepo from 10.5.4 to 10.5.5 ([#3301](https://github.com/dasch-swiss/dsp-app/issues/3301)) ([7fefa29](https://github.com/dasch-swiss/dsp-app/commit/7fefa29c68abbaa1b9440e535d1c5ea276432da7))
* **open-api:** bump dsp-api spec v37.0.0-9-g2237e0f → v37.3.0-1-g6cb36e3 ([#3282](https://github.com/dasch-swiss/dsp-app/issues/3282)) ([08c60ce](https://github.com/dasch-swiss/dsp-app/commit/08c60cedafb3ad417cd23de926b9efb05a485ab6))
* **open-api:** bump dsp-api spec v37.3.0-1-g6cb36e3 → v37.4.0-16-g8cf16d9 ([#3307](https://github.com/dasch-swiss/dsp-app/issues/3307)) ([c7106bc](https://github.com/dasch-swiss/dsp-app/commit/c7106bc82164e2ffc3c1a92c8edafc76f543adc0))

## [13.11.0](https://github.com/dasch-swiss/dsp-app/compare/v13.10.0...v13.11.0) (2026-07-27)


### Enhancements

* add support for `RegionPreviewValues` (DEV-6757) ([#3240](https://github.com/dasch-swiss/dsp-app/issues/3240)) ([c2abe8e](https://github.com/dasch-swiss/dsp-app/commit/c2abe8e032afc280c7e0e388c957680272245343))
* add VARMA (8055) project cover image ([#3252](https://github.com/dasch-swiss/dsp-app/issues/3252)) ([73d31e0](https://github.com/dasch-swiss/dsp-app/commit/73d31e0dfeb6ba52b8e24d37a7135dde6d1db47b))
* **nested menu component:** style menus and get rid of duplicate (DEV-6855) ([#3279](https://github.com/dasch-swiss/dsp-app/issues/3279)) ([6c0f4fd](https://github.com/dasch-swiss/dsp-app/commit/6c0f4fd2cd69951b2fa82a5259417851286c455c))


### Bug Fixes

* **project:** truncate long project name in header (DEV-6842) ([#3271](https://github.com/dasch-swiss/dsp-app/issues/3271)) ([264f931](https://github.com/dasch-swiss/dsp-app/commit/264f931150fd06f4390b03b750329cb761238a70))
* remove "Legal" heading from resource legal-metadata overlay ([#3272](https://github.com/dasch-swiss/dsp-app/issues/3272)) ([5d3bcce](https://github.com/dasch-swiss/dsp-app/commit/5d3bccec539074bdd59ad1a79c40df6ae93b5bac))
* rename user-facing "Region preview" to "Annotation" (DEV-6846) ([#3273](https://github.com/dasch-swiss/dsp-app/issues/3273)) ([7f3bcc1](https://github.com/dasch-swiss/dsp-app/commit/7f3bcc1f6b2963890a38296b4d028fd009f5dc91))
* show "Image Annotation" instead of "Region" in the UI (DEV-6853) ([#3281](https://github.com/dasch-swiss/dsp-app/issues/3281)) ([bd011cf](https://github.com/dasch-swiss/dsp-app/commit/bd011cff5350b3d868c6a7ef3f0a2c68c4b34558))
* show Incoming Links label and spinner while loading (DEV-6775) ([#3250](https://github.com/dasch-swiss/dsp-app/issues/3250)) ([3ab659f](https://github.com/dasch-swiss/dsp-app/commit/3ab659f36de6a835663889e305f24608dc8f9087))


### Maintenances

* **ci:** extend PR preview stale-teardown from 4 to 90 days ([#3256](https://github.com/dasch-swiss/dsp-app/issues/3256)) ([8306b75](https://github.com/dasch-swiss/dsp-app/commit/8306b753497478df51f20a2c1decf5eb461aeaa7))
* **ci:** use 'just init-db-test' after dsp-api Makefile removal ([#3251](https://github.com/dasch-swiss/dsp-app/issues/3251)) ([0741f29](https://github.com/dasch-swiss/dsp-app/commit/0741f291d94e14e052c610b016d9753bff9d4f68))
* **deps:** align storybook packages to 10.5.2 ([#3263](https://github.com/dasch-swiss/dsp-app/issues/3263)) ([3ce266f](https://github.com/dasch-swiss/dsp-app/commit/3ce266f6a8f63ebaa820bea2a15079c882588bd5))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.39.1 to 2.40.0 ([#3267](https://github.com/dasch-swiss/dsp-app/issues/3267)) ([3c87c16](https://github.com/dasch-swiss/dsp-app/commit/3c87c169a0ca04425856f7d82839a971a74acca8))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.40.0 to 2.40.1 ([#3277](https://github.com/dasch-swiss/dsp-app/issues/3277)) ([4374bbf](https://github.com/dasch-swiss/dsp-app/commit/4374bbfe98580548d98dfb057dcfd8183235a2da))
* **deps:** Update dependency @sentry/angular from 10.62.0 to 10.66.0 ([#3260](https://github.com/dasch-swiss/dsp-app/issues/3260)) ([9a16357](https://github.com/dasch-swiss/dsp-app/commit/9a16357e50ba59d2fb79be3bb17016ef5d3c7edc))
* **deps:** Update dependency @sentry/angular from 10.66.0 to 10.67.0 ([#3268](https://github.com/dasch-swiss/dsp-app/issues/3268)) ([fe56d0e](https://github.com/dasch-swiss/dsp-app/commit/fe56d0e072ad419a27c69a80c3c1c7ac2a6c6a6d))
* **deps:** Update dependency @sentry/cli from 3.6.0 to 3.6.1 ([#3265](https://github.com/dasch-swiss/dsp-app/issues/3265)) ([9a4c002](https://github.com/dasch-swiss/dsp-app/commit/9a4c002d19bc68610271f981bc51d08da1b348d7))
* **deps:** Update dependency @sentry/cli from 3.6.1 to 3.6.2 ([#3274](https://github.com/dasch-swiss/dsp-app/issues/3274)) ([6ce4a1b](https://github.com/dasch-swiss/dsp-app/commit/6ce4a1b7dd167b4e90facc0375781cbc4c6dc735))
* **deps:** Update dependency angular-html-parser from 10.10.0 to 10.11.0 ([#3261](https://github.com/dasch-swiss/dsp-app/issues/3261)) ([fe87599](https://github.com/dasch-swiss/dsp-app/commit/fe87599a7e2f1c809ea5c1252775a4b6c973a895))
* **deps:** Update dependency cypress from 15.18.0 to 15.18.1 ([#3253](https://github.com/dasch-swiss/dsp-app/issues/3253)) ([3d00493](https://github.com/dasch-swiss/dsp-app/commit/3d004935593a7983383a7d1b499df14773668549))
* **deps:** Update dependency eslint from 9.39.4 to 9.39.5 ([#3254](https://github.com/dasch-swiss/dsp-app/issues/3254)) ([f24af4e](https://github.com/dasch-swiss/dsp-app/commit/f24af4eb14427145ddc92accf06b7b338000d27a))
* **deps:** Update dependency mkdocs-material from 9.7.6 to 9.7.7 ([#3257](https://github.com/dasch-swiss/dsp-app/issues/3257)) ([4a274f2](https://github.com/dasch-swiss/dsp-app/commit/4a274f23139a840e5419ae134cccd8c32b664dd4))
* **deps:** Update dependency postcss from 8.5.20 to 8.5.22 ([#3275](https://github.com/dasch-swiss/dsp-app/issues/3275)) ([1270e85](https://github.com/dasch-swiss/dsp-app/commit/1270e850c0296ea6b57c82cdbf5d50cf406fa1db))
* **deps:** Update dependency prettier from 3.9.5 to 3.9.6 ([#3276](https://github.com/dasch-swiss/dsp-app/issues/3276)) ([c7a625b](https://github.com/dasch-swiss/dsp-app/commit/c7a625b190ac8f9d81a47575052477d6f5187d18))
* **deps:** Update grafana-faro-deps from 2.8.1 to 2.8.2 ([#3258](https://github.com/dasch-swiss/dsp-app/issues/3258)) ([ee0d075](https://github.com/dasch-swiss/dsp-app/commit/ee0d0752eb142431b82f0cadbd07c5dcf9553541))
* **deps:** Update postcss-deps ([#3259](https://github.com/dasch-swiss/dsp-app/issues/3259)) ([f8e4418](https://github.com/dasch-swiss/dsp-app/commit/f8e441843a98b4f06efb00d9bfb79901a2078771))
* **deps:** Update storybook monorepo from 10.5.2 to 10.5.3 ([#3266](https://github.com/dasch-swiss/dsp-app/issues/3266)) ([dde7792](https://github.com/dasch-swiss/dsp-app/commit/dde7792b45ad3417d82123c200f510fa540e9a04))
* **deps:** Update swc-deps ([#3269](https://github.com/dasch-swiss/dsp-app/issues/3269)) ([62c51f9](https://github.com/dasch-swiss/dsp-app/commit/62c51f93d4deda6ea7bbe75766fd8fb1d96e6598))
* **deps:** Update typescript-eslint monorepo from 8.62.1 to 8.65.0 ([#3270](https://github.com/dasch-swiss/dsp-app/issues/3270)) ([ef5ed9b](https://github.com/dasch-swiss/dsp-app/commit/ef5ed9b86fcc1f0f20412d948aa2bead47e632f6))
* **renovate:** run npm install twice for lock file maintenance ([#3280](https://github.com/dasch-swiss/dsp-app/issues/3280)) ([13140a0](https://github.com/dasch-swiss/dsp-app/commit/13140a099d0e7b8332397000697cdc26584e52db))
* **renovate:** treat eslint-plugin-storybook as part of the storybook monorepo set ([#3264](https://github.com/dasch-swiss/dsp-app/issues/3264)) ([9b3afa6](https://github.com/dasch-swiss/dsp-app/commit/9b3afa6ad0b83139c81b2032b0f807bc48377d82))

## [13.10.0](https://github.com/dasch-swiss/dsp-app/compare/v13.9.0...v13.10.0) (2026-07-20)


### Enhancements

* display FileValues with placeholder values (DEV-6568) ([#3239](https://github.com/dasch-swiss/dsp-app/issues/3239)) ([64a383d](https://github.com/dasch-swiss/dsp-app/commit/64a383d5ca250893804e6ffb7af0fba5b76d4b3f))
* **resource-editor:** legal-metadata title + loading spinner, trim Incoming Links spinner padding (DEV-6740) ([#3243](https://github.com/dasch-swiss/dsp-app/issues/3243)) ([9f61285](https://github.com/dasch-swiss/dsp-app/commit/9f61285e4d27634b4ca2c06a3df1c6a7ea6d0775))


### Bug Fixes

* adapt "close" button padding to the other filters ([#3241](https://github.com/dasch-swiss/dsp-app/issues/3241)) ([092f7dc](https://github.com/dasch-swiss/dsp-app/commit/092f7dc94a341ea2c5b3d0fd13c334f70f713c6d))
* clarify authorship input requires Enter, commit pending value on blur (DEV-6761) ([#3242](https://github.com/dasch-swiss/dsp-app/issues/3242)) ([545b372](https://github.com/dasch-swiss/dsp-app/commit/545b3726fea4b08b4ae0b05c4f8558970d9580f8))
* left-align License row in project description "Read more" slider ([#3238](https://github.com/dasch-swiss/dsp-app/issues/3238)) ([d07cee4](https://github.com/dasch-swiss/dsp-app/commit/d07cee42a7daf3092c315121f21c982b553ebc31))
* **legal:** show the already-set license immediately in Legal Settings ([#3245](https://github.com/dasch-swiss/dsp-app/issues/3245)) ([79a5360](https://github.com/dasch-swiss/dsp-app/commit/79a536038b1be0df2529aeb9524e693ddbc1fbf7))
* **project:** build the Description edit form without waiting on the all-projects fetch ([#3248](https://github.com/dasch-swiss/dsp-app/issues/3248)) ([c4e1972](https://github.com/dasch-swiss/dsp-app/commit/c4e1972aa3412a96f7dcebb7c0a2c00cc4db623c))
* **project:** render the Description settings submit button with the form ([#3247](https://github.com/dasch-swiss/dsp-app/issues/3247)) ([c947161](https://github.com/dasch-swiss/dsp-app/commit/c947161171fe936a71b6ca01d4398147cc7f0f5f))
* restore DaSCH blue save-confirmation snackbar (DEV-6747) ([#3244](https://github.com/dasch-swiss/dsp-app/issues/3244)) ([889d04e](https://github.com/dasch-swiss/dsp-app/commit/889d04eccbb31a57c162ff04f87801233301220c))


### Maintenances

* **deps:** update prettier 3.8.5 → 3.9.5 and reformat ([#3249](https://github.com/dasch-swiss/dsp-app/issues/3249)) ([1d1d94a](https://github.com/dasch-swiss/dsp-app/commit/1d1d94ab0598fd5708bef31e6d242501ae907a99))


### Documentation

* document lib-layer ownership, dual-client rule and OpenAPI deploy gate (DEV-6719) ([#3229](https://github.com/dasch-swiss/dsp-app/issues/3229)) ([853bd15](https://github.com/dasch-swiss/dsp-app/commit/853bd1524fb4315897d831058f1c466296f1944d))


### Tests

* stop flaky e2e ontology names colliding with reserved words (DEV-6764) ([#3246](https://github.com/dasch-swiss/dsp-app/issues/3246)) ([e8c94ab](https://github.com/dasch-swiss/dsp-app/commit/e8c94ab7219931fdbad01b45cbb4705e839c99ba))

## [13.9.0](https://github.com/dasch-swiss/dsp-app/compare/v13.8.1...v13.9.0) (2026-07-13)


### Enhancements

* adopt matchFulltext in the redesigned advanced search (DEV-6715) ([#3235](https://github.com/dasch-swiss/dsp-app/issues/3235)) ([dae1363](https://github.com/dasch-swiss/dsp-app/commit/dae1363270282125cfb3e4602fd0c950eb3bfff5))
* new design of advanced search in row ([#3236](https://github.com/dasch-swiss/dsp-app/issues/3236)) ([996c597](https://github.com/dasch-swiss/dsp-app/commit/996c597452fd3ef7234204ea84be20692dd59362))


### Bug Fixes

* **ci:** correct dsp-api wait-for-api.sh path in e2e workflow ([#3232](https://github.com/dasch-swiss/dsp-app/issues/3232)) ([1dbd982](https://github.com/dasch-swiss/dsp-app/commit/1dbd982856c34594d2ba24ab6e1b30714984e5bf))
* **legal:** correct the project Rights Statement display and holder clearing ([#3230](https://github.com/dasch-swiss/dsp-app/issues/3230)) ([a5e8a6b](https://github.com/dasch-swiss/dsp-app/commit/a5e8a6b17375f2889bc169224f5b52e3f39d5a74))
* **legal:** show rights statement to logged-out users and when any field is set (DEV-6723) ([#3231](https://github.com/dasch-swiss/dsp-app/issues/3231)) ([057d254](https://github.com/dasch-swiss/dsp-app/commit/057d25496c419c8c26921543d8cf489f82c97bd9))


### Maintenances

* **open-api:** bump dsp-api spec v36.4.0-5-g9df9bf5 → v36.4.0-9-g0edfb4b ([#3223](https://github.com/dasch-swiss/dsp-app/issues/3223)) ([f73f08a](https://github.com/dasch-swiss/dsp-app/commit/f73f08aff3bddf19f3f9beab85cd15af2a85b2eb))

## [13.8.1](https://github.com/dasch-swiss/dsp-app/compare/v13.8.0...v13.8.1) (2026-07-06)


### Bug Fixes

* no form should be required ([#3226](https://github.com/dasch-swiss/dsp-app/issues/3226)) ([953d2f8](https://github.com/dasch-swiss/dsp-app/commit/953d2f8351642869f2129a530466347aa32b4d3c))

## [13.8.0](https://github.com/dasch-swiss/dsp-app/compare/v13.7.1...v13.8.0) (2026-07-06)


### Enhancements

* add resource-side legal metadata UI (DEV-6663) ([#3178](https://github.com/dasch-swiss/dsp-app/issues/3178)) ([36e56e3](https://github.com/dasch-swiss/dsp-app/commit/36e56e3582c9ceaf9452b63a983739e5fa759d61))
* multi-language list-node labels with reactive language switch (DEV-6555) ([#3211](https://github.com/dasch-swiss/dsp-app/issues/3211)) ([f2b418d](https://github.com/dasch-swiss/dsp-app/commit/f2b418d12415a7425c1f8f83d73d46f157c97857))
* settings panel is on the left side ([#3207](https://github.com/dasch-swiss/dsp-app/issues/3207)) ([5ed1a55](https://github.com/dasch-swiss/dsp-app/commit/5ed1a554fa814a06266a0f5c595d9024e8dd77d4))


### Bug Fixes

* **ci:** deploy PR preview by image digest so pushes roll out ([#3215](https://github.com/dasch-swiss/dsp-app/issues/3215)) ([8a89fa8](https://github.com/dasch-swiss/dsp-app/commit/8a89fa876993aa48415d3f16c9f17781443f72fb))
* **e2e:** use unique entity names in data-model-class spec ([#3216](https://github.com/dasch-swiss/dsp-app/issues/3216)) ([d74ae52](https://github.com/dasch-swiss/dsp-app/commit/d74ae52c466f0d2171743eb61b7c8fadcc5f3e95))


### Maintenances

* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.39.0 to 2.39.1 ([#3224](https://github.com/dasch-swiss/dsp-app/issues/3224)) ([ad08120](https://github.com/dasch-swiss/dsp-app/commit/ad081207b2c0bdb2e0b5da73489517095e8561c4))
* **deps:** Update dependency @sentry/angular from 10.61.0 to 10.62.0 ([#3210](https://github.com/dasch-swiss/dsp-app/issues/3210)) ([659bf55](https://github.com/dasch-swiss/dsp-app/commit/659bf55c1674fc6daafc13c9a360696fb49aee3c))
* **deps:** Update dependency @sentry/cli from 3.5.1 to 3.6.0 ([#3212](https://github.com/dasch-swiss/dsp-app/issues/3212)) ([3824bf0](https://github.com/dasch-swiss/dsp-app/commit/3824bf03065b70493dddc0bdb812d74423e51a91))
* **deps:** Update dependency prettier from 3.8.4 to 3.8.5 ([#3209](https://github.com/dasch-swiss/dsp-app/issues/3209)) ([301b4b6](https://github.com/dasch-swiss/dsp-app/commit/301b4b6e8af13807fe35196a0fdeff3759148bb7))
* **deps:** Update grafana-faro-deps from 2.8.0 to 2.8.1 ([#3221](https://github.com/dasch-swiss/dsp-app/issues/3221)) ([876bdc6](https://github.com/dasch-swiss/dsp-app/commit/876bdc68012d51e4a590cc40494f2f0fe6825a8d))
* **deps:** Update grafana/grafana Docker tag to v13.1.0 ([#3219](https://github.com/dasch-swiss/dsp-app/issues/3219)) ([72ae15e](https://github.com/dasch-swiss/dsp-app/commit/72ae15e08880cc6fca916b315360975bad086162))
* **deps:** Update postcss-deps ([#3218](https://github.com/dasch-swiss/dsp-app/issues/3218)) ([c3f7313](https://github.com/dasch-swiss/dsp-app/commit/c3f7313550043360fd387fc489c76b9cc39ae86f))
* **deps:** Update typescript-eslint monorepo from 8.62.0 to 8.62.1 ([#3222](https://github.com/dasch-swiss/dsp-app/issues/3222)) ([6d6f392](https://github.com/dasch-swiss/dsp-app/commit/6d6f3924cf50311aad4a36bd7c60416772713547))

## [13.7.1](https://github.com/dasch-swiss/dsp-app/compare/v13.7.0...v13.7.1) (2026-06-29)


### Bug Fixes

* advanced search allows unsupported order by (DEV-6677) ([#3184](https://github.com/dasch-swiss/dsp-app/issues/3184)) ([c610af0](https://github.com/dasch-swiss/dsp-app/commit/c610af00854105df7121c2917f33d40af0e0aa0e))
* annotation hover preview is on several lines ([#3205](https://github.com/dasch-swiss/dsp-app/issues/3205)) ([2340cfe](https://github.com/dasch-swiss/dsp-app/commit/2340cfe78c887fa3024d3f82e6e46df48fb94f8e))
* annotation metadata has right padding ([#3206](https://github.com/dasch-swiss/dsp-app/issues/3206)) ([2ab1c50](https://github.com/dasch-swiss/dsp-app/commit/2ab1c501a3f3ada4460c48e2969fb86407b301a2))
* CJS interop fixes after application builder upgrade ([#3204](https://github.com/dasch-swiss/dsp-app/issues/3204)) ([2669888](https://github.com/dasch-swiss/dsp-app/commit/2669888b54f7342fecef1a4c0f99cc80a54197cf))


### Maintenances

* bind Romansch to English translations and remove rm.json (DEV-6629) ([#3188](https://github.com/dasch-swiss/dsp-app/issues/3188)) ([84a61e2](https://github.com/dasch-swiss/dsp-app/commit/84a61e27c547a50d6f0ed4ecc36a4a244156fefb))
* center the paginator ([#3186](https://github.com/dasch-swiss/dsp-app/issues/3186)) ([9cfa01c](https://github.com/dasch-swiss/dsp-app/commit/9cfa01ca22d6ae3356861f6a379c70cd442b9218))
* convert NX lint/test targets to inferred + align Node engines floor (DEV-6686) ([#3196](https://github.com/dasch-swiss/dsp-app/issues/3196)) ([d6ffc7b](https://github.com/dasch-swiss/dsp-app/commit/d6ffc7b1c1e7aaeef2f0596bc4dbdc13bb301afd))
* **deps:** Update dependency @sentry/angular from 10.60.0 to 10.61.0 ([#3201](https://github.com/dasch-swiss/dsp-app/issues/3201)) ([0210847](https://github.com/dasch-swiss/dsp-app/commit/0210847a049f6681b5544ee7d5563648dd5a5d81))
* **deps:** Update dependency @swc/core from 1.15.41 to 1.15.43 ([#3191](https://github.com/dasch-swiss/dsp-app/issues/3191)) ([ac32055](https://github.com/dasch-swiss/dsp-app/commit/ac320553b018912e95c9f995e5bb96fa539daddf))
* **deps:** Update dependency angular-html-parser from 10.9.0 to 10.10.0 ([#3202](https://github.com/dasch-swiss/dsp-app/issues/3202)) ([7b6e996](https://github.com/dasch-swiss/dsp-app/commit/7b6e996d300534e54cc3a5dbf7b3cd56a08dbcc3))
* **deps:** Update dependency autoprefixer from 10.5.1 to 10.5.2 ([#3200](https://github.com/dasch-swiss/dsp-app/issues/3200)) ([464fd3d](https://github.com/dasch-swiss/dsp-app/commit/464fd3d4e2ab153af36d03b606883a2d68db3d7f))
* **deps:** Update dependency zod from 4.3.6 to 4.4.3 ([#3192](https://github.com/dasch-swiss/dsp-app/issues/3192)) ([270205c](https://github.com/dasch-swiss/dsp-app/commit/270205c4a344dca8f587201fbe208295307dea09))
* **deps:** Update github-actions (major) ([#3187](https://github.com/dasch-swiss/dsp-app/issues/3187)) ([7479af6](https://github.com/dasch-swiss/dsp-app/commit/7479af6f7d6b6b317395a552dc794629cc357d66))
* **deps:** Update grafana-faro-deps from 2.7.1 to 2.8.0 ([#3203](https://github.com/dasch-swiss/dsp-app/issues/3203)) ([b04db24](https://github.com/dasch-swiss/dsp-app/commit/b04db2472cc4eb61a1fde6637dfcf75941516c82))
* **deps:** Update jest-deps ([#3193](https://github.com/dasch-swiss/dsp-app/issues/3193)) ([2a41678](https://github.com/dasch-swiss/dsp-app/commit/2a41678004277c516dce9ebf0d9958521341cc24))
* **deps:** update uuid to v14 (major) ([#3197](https://github.com/dasch-swiss/dsp-app/issues/3197)) ([f39aeb6](https://github.com/dasch-swiss/dsp-app/commit/f39aeb69f14ce7d7432feb0b2d7fc71333678e1d))
* migrate dsp-app to ESLint 9 flat config + ts-eslint 8 (DEV-6685) ([#3190](https://github.com/dasch-swiss/dsp-app/issues/3190)) ([b8b7a7c](https://github.com/dasch-swiss/dsp-app/commit/b8b7a7ccae7e8538ff6ec91fcd49926d245cb893))
* migrate esbuild application builder, drop ngx-build-plus (DEV-6687) ([#3195](https://github.com/dasch-swiss/dsp-app/issues/3195)) ([649ab3a](https://github.com/dasch-swiss/dsp-app/commit/649ab3a14007d4f0146c680bfd68468d23b3c905))
* **open-api:** bump dsp-api spec v36.0.0-3-g42c7a03 → v36.3.0-1-g9bd6eee ([#3199](https://github.com/dasch-swiss/dsp-app/issues/3199)) ([e745e78](https://github.com/dasch-swiss/dsp-app/commit/e745e78cfaf0b8992b68850498d8e7b4510a5c6f))
* upgrade Angular to v21 and NX to v23 (DEV-5699) ([#3189](https://github.com/dasch-swiss/dsp-app/issues/3189)) ([baef357](https://github.com/dasch-swiss/dsp-app/commit/baef357a0e1352798d731ca6c6917c259362848f))

## [13.7.0](https://github.com/dasch-swiss/dsp-app/compare/v13.6.0...v13.7.0) (2026-06-22)


### Enhancements

* display entities in the current language (DEV-6627) ([#3174](https://github.com/dasch-swiss/dsp-app/issues/3174)) ([1dae05a](https://github.com/dasch-swiss/dsp-app/commit/1dae05a370c7d24086ec14336f16e84504c9ce6c))
* translate advanced search and its displayed classes and properties (DEV-6645) ([#3177](https://github.com/dasch-swiss/dsp-app/issues/3177)) ([513cefe](https://github.com/dasch-swiss/dsp-app/commit/513cefe166c5b2d22f34220128843d57901ef9e6))


### Bug Fixes

* fix footer sticky position and hidden social icons (DEV-6644) ([#3176](https://github.com/dasch-swiss/dsp-app/issues/3176)) ([daea558](https://github.com/dasch-swiss/dsp-app/commit/daea558ba52ef0fa4153ed2c08daa08306223b6c))


### Maintenances

* add .kodus-readiness.yml to skip N/A agent-readiness criteria ([#3165](https://github.com/dasch-swiss/dsp-app/issues/3165)) ([868fe63](https://github.com/dasch-swiss/dsp-app/commit/868fe631fc9ae5c5fbecd475be7dcc82bd1e1d1b))
* avoid unnecessary re fetch on language (DEV-6628) ([#3172](https://github.com/dasch-swiss/dsp-app/issues/3172)) ([019cc44](https://github.com/dasch-swiss/dsp-app/commit/019cc448ff310378895a0f2d3ccc61a81dea59b2))
* **deps:** Lock file maintenance ([#3183](https://github.com/dasch-swiss/dsp-app/issues/3183)) ([60b783c](https://github.com/dasch-swiss/dsp-app/commit/60b783c328d381a4712e75a71536e7cdbaf9df31))
* **deps:** Update dependency @faker-js/faker from 10.4.0 to 10.5.0 ([#3180](https://github.com/dasch-swiss/dsp-app/issues/3180)) ([952b86b](https://github.com/dasch-swiss/dsp-app/commit/952b86b8818255c6651d5b3e5a738d9d6dceb7ed))
* **deps:** Update dependency @sentry/cli from 3.5.0 to 3.5.1 ([#3179](https://github.com/dasch-swiss/dsp-app/issues/3179)) ([d91e2f2](https://github.com/dasch-swiss/dsp-app/commit/d91e2f2adf220bb90b7b0297ed15e3e5c469aceb))
* **deps:** Update github-actions from v6.0.3 to v7.0.0 ([#3182](https://github.com/dasch-swiss/dsp-app/issues/3182)) ([126cd2f](https://github.com/dasch-swiss/dsp-app/commit/126cd2f64b80cba0475b61b5d8445c126b1483af))
* **deps:** Update sentry-javascript monorepo from 10.57.0 to 10.58.0 ([#3181](https://github.com/dasch-swiss/dsp-app/issues/3181)) ([4d5054e](https://github.com/dasch-swiss/dsp-app/commit/4d5054ece159b5aa1738862c234710a717d058d5))
* use DaSCH Bot App token for release-please ([#3160](https://github.com/dasch-swiss/dsp-app/issues/3160)) ([5750b11](https://github.com/dasch-swiss/dsp-app/commit/5750b116df1d1b31b0003486c1e65334b97f5a01))

## [13.6.0](https://github.com/dasch-swiss/dsp-app/compare/v13.5.1...v13.6.0) (2026-06-15)


### Enhancements

* advanced search restore list value v2 (DEV-6608) ([#3162](https://github.com/dasch-swiss/dsp-app/issues/3162)) ([9648598](https://github.com/dasch-swiss/dsp-app/commit/96485984fdd7725589cbb4f3b02dfa880744d068))


### Bug Fixes

* prevent destruction if the resource does not change (DEV-6611) ([#3164](https://github.com/dasch-swiss/dsp-app/issues/3164)) ([1414f50](https://github.com/dasch-swiss/dsp-app/commit/1414f507dbb2e09229c65dd8bb948c41e1fa2d6b))
* retry enabling auto-merge on openapi spec-bump PRs ([#3157](https://github.com/dasch-swiss/dsp-app/issues/3157)) ([7fad83d](https://github.com/dasch-swiss/dsp-app/commit/7fad83d798646314db247d60073b4ecec0874c06))
* streamline translations with current language (DEV-6607) ([#3115](https://github.com/dasch-swiss/dsp-app/issues/3115)) ([8b6bc68](https://github.com/dasch-swiss/dsp-app/commit/8b6bc68d656aeb6bef20ab81cbeea42cb64d3d86))


### Maintenances

* **deps:** Lock file maintenance ([#3170](https://github.com/dasch-swiss/dsp-app/issues/3170)) ([570bbde](https://github.com/dasch-swiss/dsp-app/commit/570bbde783ed65f3fd39b40a8691bf2d060d0758))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.34.0 to 2.38.0 ([#3168](https://github.com/dasch-swiss/dsp-app/issues/3168)) ([31efca1](https://github.com/dasch-swiss/dsp-app/commit/31efca1eab040e8d94c4c48d0f0d2d91998a4db3))
* **deps:** Update github-actions from v6.0.2 to v7.0.0 ([#3159](https://github.com/dasch-swiss/dsp-app/issues/3159)) ([1e5d1a0](https://github.com/dasch-swiss/dsp-app/commit/1e5d1a07d19f6f55f91e320d6db597c25848dd15))
* **deps:** Update prettier-deps from 3.8.3 to 3.8.4 ([#3166](https://github.com/dasch-swiss/dsp-app/issues/3166)) ([9fc5e62](https://github.com/dasch-swiss/dsp-app/commit/9fc5e626551e44b3f01063ee396e140f8731478c))
* **deps:** Update sentry-javascript monorepo from 10.56.0 to 10.57.0 ([#3169](https://github.com/dasch-swiss/dsp-app/issues/3169)) ([6d23a13](https://github.com/dasch-swiss/dsp-app/commit/6d23a13ce60f20de220ad583c3a32319c687f449))
* **deps:** Update swc-deps from 1.15.40 to 1.15.41 ([#3167](https://github.com/dasch-swiss/dsp-app/issues/3167)) ([83d3b11](https://github.com/dasch-swiss/dsp-app/commit/83d3b113a8b962d145f171747ac7d54fe4ba3d08))
* **main:** release dsp-js 12.0.1 ([#3054](https://github.com/dasch-swiss/dsp-app/issues/3054)) ([cf40c8f](https://github.com/dasch-swiss/dsp-app/commit/cf40c8f98bf98b7a58372919b5533c044e4c0cb8))
* **open-api:** bump dsp-api spec v35.10.0-13-g4349516 → v36.0.0-3-g42c7a03 ([#3163](https://github.com/dasch-swiss/dsp-app/issues/3163)) ([b985efa](https://github.com/dasch-swiss/dsp-app/commit/b985efa8de9c98acacdf4e8a6452250f8fd3a03d))

## [13.5.1](https://github.com/dasch-swiss/dsp-app/compare/v13.5.0...v13.5.1) (2026-06-08)


### Maintenances

* **deps:** Lock file maintenance ([#3152](https://github.com/dasch-swiss/dsp-app/issues/3152)) ([48dec18](https://github.com/dasch-swiss/dsp-app/commit/48dec1880f8525f1b5cf99c980772e88c66babe6))
* **deps:** Update angular-ecosystem-deps from 10.6.1 to 10.7.0 ([#3150](https://github.com/dasch-swiss/dsp-app/issues/3150)) ([27f2f86](https://github.com/dasch-swiss/dsp-app/commit/27f2f865b5285680bec54063b4c6464946af07e8))
* **deps:** Update dependency @sentry/cli from 3.4.3 to 3.5.0 ([#3151](https://github.com/dasch-swiss/dsp-app/issues/3151)) ([ef68ba5](https://github.com/dasch-swiss/dsp-app/commit/ef68ba59c8b7dd2e6bfe2fb0500894a83e697877))
* **deps:** Update dependency ng-mocks from 14.15.2 to 14.15.3 ([#3146](https://github.com/dasch-swiss/dsp-app/issues/3146)) ([e01a838](https://github.com/dasch-swiss/dsp-app/commit/e01a83859519c1985d7047b7c95d5443c1938c48))
* **deps:** Update docker-deps to v13.0.2 ([#3148](https://github.com/dasch-swiss/dsp-app/issues/3148)) ([0887712](https://github.com/dasch-swiss/dsp-app/commit/08877127954315fc916439034dbcb3fc0a501f2c))
* **deps:** Update grafana-faro-deps from 2.7.0 to 2.7.1 ([#3149](https://github.com/dasch-swiss/dsp-app/issues/3149)) ([f6a8c8c](https://github.com/dasch-swiss/dsp-app/commit/f6a8c8c45476450a6913fe44719fe1b17b10b93a))
* **open-api:** bump dsp-api spec v35.9.0-6-g4f0f308 → v35.10.0-13-g4349516 ([#3156](https://github.com/dasch-swiss/dsp-app/issues/3156)) ([287e789](https://github.com/dasch-swiss/dsp-app/commit/287e7896feeaddb34d8ec3be72192812ff21f783))
* openapi spec-bump PRs — trigger CI (App token), dedup, auto-merge ([#3155](https://github.com/dasch-swiss/dsp-app/issues/3155)) ([3f3ae96](https://github.com/dasch-swiss/dsp-app/commit/3f3ae96d73233b7eab0266ae40471904ea49c0b9))

## [13.5.0](https://github.com/dasch-swiss/dsp-app/compare/v13.4.0...v13.5.0) (2026-06-01)


### Enhancements

* add teaser image for 085F street-art ([#3125](https://github.com/dasch-swiss/dsp-app/issues/3125)) ([6d84895](https://github.com/dasch-swiss/dsp-app/commit/6d84895cf76f6a8ed1c82eae442c2384ec044ec1))
* show real X-of-N progress in Download dialog for large CSV exports ([#3135](https://github.com/dasch-swiss/dsp-app/issues/3135)) ([d1c1126](https://github.com/dasch-swiss/dsp-app/commit/d1c1126fefcbbb1e96710f503a2d1d6fd165a8e1))


### Bug Fixes

* advanced search and fulltext search pagination are not hidden by spinner ([#3145](https://github.com/dasch-swiss/dsp-app/issues/3145)) ([dc0c86b](https://github.com/dasch-swiss/dsp-app/commit/dc0c86bdfc30b21e36dbae8abbc2f56c6fb0cccc))
* **download-dialog:** call HttpClient directly for CSV export text st… ([#3141](https://github.com/dasch-swiss/dsp-app/issues/3141)) ([554380f](https://github.com/dasch-swiss/dsp-app/commit/554380fa228a6e2e3a3f44c8e2d80d519d6fe42c))


### Maintenances

* create ontology editor stories ([#3121](https://github.com/dasch-swiss/dsp-app/issues/3121)) ([1ea95f6](https://github.com/dasch-swiss/dsp-app/commit/1ea95f6536fcc69c537d0fa14d8fdbce682f5544))
* create stories for the project, settings & data browser libs ([#3123](https://github.com/dasch-swiss/dsp-app/issues/3123)) ([8de93b6](https://github.com/dasch-swiss/dsp-app/commit/8de93b6a9d36f5e485989ff0b9598b87b12c8ee9))
* **deps:** Lock file maintenance ([#3131](https://github.com/dasch-swiss/dsp-app/issues/3131)) ([91763c8](https://github.com/dasch-swiss/dsp-app/commit/91763c836126823e5d6fd49e2280f7712ef1e259))
* **deps:** Lock file maintenance ([#3144](https://github.com/dasch-swiss/dsp-app/issues/3144)) ([c3984cd](https://github.com/dasch-swiss/dsp-app/commit/c3984cd762e3ea5cd72dc774811f9c4ff3e14fb6))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.32.0 to 2.33.0 ([#3124](https://github.com/dasch-swiss/dsp-app/issues/3124)) ([f82f05b](https://github.com/dasch-swiss/dsp-app/commit/f82f05b6342ad965d5dc14065bce7cabd34cfb29))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.33.0 to 2.34.0 ([#3130](https://github.com/dasch-swiss/dsp-app/issues/3130)) ([5a46a03](https://github.com/dasch-swiss/dsp-app/commit/5a46a03b55d914c7fc28850934901b6d43392d40))
* **deps:** Update dependency @sentry/cli from 3.4.2 to 3.4.3 ([#3127](https://github.com/dasch-swiss/dsp-app/issues/3127)) ([1099932](https://github.com/dasch-swiss/dsp-app/commit/10999322d15eaad259192e190affc6b73189a90a))
* **deps:** Update dependency @swc/core from 1.15.33 to 1.15.40 ([#3136](https://github.com/dasch-swiss/dsp-app/issues/3136)) ([515f682](https://github.com/dasch-swiss/dsp-app/commit/515f6825d6b9687c82351ff3639c4f33603a794f))
* **deps:** Update dependency @swc/helpers from 0.5.21 to 0.5.23 ([#3142](https://github.com/dasch-swiss/dsp-app/issues/3142)) ([2a4609d](https://github.com/dasch-swiss/dsp-app/commit/2a4609df4c1b41fea55dd724c10f6414a5affd2f))
* **deps:** Update dependency mkdocs-include-markdown-plugin from 7.2.2 to 7.3.0 ([#3117](https://github.com/dasch-swiss/dsp-app/issues/3117)) ([00f56f8](https://github.com/dasch-swiss/dsp-app/commit/00f56f89d126ddd8b63a6ad5e5b0428a013496fd))
* **deps:** Update dependency ts-jest from 29.4.9 to 29.4.11 ([#3128](https://github.com/dasch-swiss/dsp-app/issues/3128)) ([47361e0](https://github.com/dasch-swiss/dsp-app/commit/47361e042121c14e9fd48fed0fbe2851f9278b5f))
* **deps:** Update postcss-deps ([#3129](https://github.com/dasch-swiss/dsp-app/issues/3129)) ([0a16ec0](https://github.com/dasch-swiss/dsp-app/commit/0a16ec0d73058f10843772a42ec5a699e98db795))
* **dsp-app:** add 085D project cover image ([#3120](https://github.com/dasch-swiss/dsp-app/issues/3120)) ([4522a72](https://github.com/dasch-swiss/dsp-app/commit/4522a72cc1e147fcba901390c62dc6d07add6c63))
* **dsp-app:** update footer link to DaSCH Statutes 2026 ([#3122](https://github.com/dasch-swiss/dsp-app/issues/3122)) ([d6abdb4](https://github.com/dasch-swiss/dsp-app/commit/d6abdb4582907f928bd4a3952907ef6962aef56a))
* **open-api:** bump dsp-api spec v35.8.1-5-g8360b63 → v35.9.0-6-g4f0f308 ([#3140](https://github.com/dasch-swiss/dsp-app/issues/3140)) ([64d5e5d](https://github.com/dasch-swiss/dsp-app/commit/64d5e5d3947d8e8ba8ea56c7091c43e49bd2405e))
* remove types/openseadragon and types/jsonld packages ([#3126](https://github.com/dasch-swiss/dsp-app/issues/3126)) ([0ca6684](https://github.com/dasch-swiss/dsp-app/commit/0ca668404dc807ef04c99719696e96d9ae06847a))
* **storybook:** disable preview source maps to fix webpack .map asset conflict ([#3138](https://github.com/dasch-swiss/dsp-app/issues/3138)) ([7bab76a](https://github.com/dasch-swiss/dsp-app/commit/7bab76a3a3a56b5a27887866e962352b9f934e45))

## [13.4.0](https://github.com/dasch-swiss/dsp-app/compare/v13.3.0...v13.4.0) (2026-05-18)


### Enhancements

* **advanced search:** enable escaping and searching of regex ([#3102](https://github.com/dasch-swiss/dsp-app/issues/3102)) ([aa89bd3](https://github.com/dasch-swiss/dsp-app/commit/aa89bd3a35e2ea3e25460ab879cc3ed98b85bea1))
* display loading spinner while searching ([#3096](https://github.com/dasch-swiss/dsp-app/issues/3096)) ([0be0583](https://github.com/dasch-swiss/dsp-app/commit/0be0583edbc927c59065532043f910de52dfd86c))


### Bug Fixes

* **download-dialog:** restore warning panel styling broken by M3 tokens (DEV-6423) ([#3097](https://github.com/dasch-swiss/dsp-app/issues/3097)) ([9a82807](https://github.com/dasch-swiss/dsp-app/commit/9a828075baba0f42feffb07e39f23c9794419ddb))
* enforce text-align left (DEV-6533) ([#3105](https://github.com/dasch-swiss/dsp-app/issues/3105)) ([9876a0a](https://github.com/dasch-swiss/dsp-app/commit/9876a0a078f0cf091985f6a397821d8fc5924aeb))
* **i18n:** add 15 missing translation keys (DEV-6239) ([#3114](https://github.com/dasch-swiss/dsp-app/issues/3114)) ([4f91e96](https://github.com/dasch-swiss/dsp-app/commit/4f91e96d2a372b36ddd43aa3e690e1d7a8050769))
* include color picker component in region creation dialog ([#3101](https://github.com/dasch-swiss/dsp-app/issues/3101)) ([cdb2297](https://github.com/dasch-swiss/dsp-app/commit/cdb2297b0594d2fd4d07298bc2d9a830f497a1f0))


### Maintenances

* **advanced-search:** use cascading nested menu (DEV-6523) ([#3106](https://github.com/dasch-swiss/dsp-app/issues/3106)) ([ba9a56c](https://github.com/dasch-swiss/dsp-app/commit/ba9a56ceb07f90bfb3b451fe59552bd0472111c2))
* **deps:** Lock file maintenance ([#3100](https://github.com/dasch-swiss/dsp-app/issues/3100)) ([530eca3](https://github.com/dasch-swiss/dsp-app/commit/530eca3a7d24ab581d735262ccc4705d25950d6b))
* **deps:** Lock file maintenance ([#3113](https://github.com/dasch-swiss/dsp-app/issues/3113)) ([ef1bc23](https://github.com/dasch-swiss/dsp-app/commit/ef1bc23a12c39a8c162542b97702a361c30a8533))
* **deps:** Update dependency @sentry/angular from 10.51.0 to 10.52.0 ([#3099](https://github.com/dasch-swiss/dsp-app/issues/3099)) ([7fe39bf](https://github.com/dasch-swiss/dsp-app/commit/7fe39bf0154c0d8cded2166999fc65e872953748))
* **deps:** Update dependency @sentry/angular from 10.52.0 to 10.53.1 ([#3111](https://github.com/dasch-swiss/dsp-app/issues/3111)) ([cfb248e](https://github.com/dasch-swiss/dsp-app/commit/cfb248ee15388678252123ddbe5d7016d5e44aea))
* **deps:** Update dependency @sentry/cli from 3.4.1 to 3.4.2 ([#3108](https://github.com/dasch-swiss/dsp-app/issues/3108)) ([455d4ae](https://github.com/dasch-swiss/dsp-app/commit/455d4ae7b0f17c672fec8f94c62f00568a218b4c))
* **deps:** Update dependency @swc/core from 1.15.32 to 1.15.33 ([#3090](https://github.com/dasch-swiss/dsp-app/issues/3090)) ([3943d8f](https://github.com/dasch-swiss/dsp-app/commit/3943d8fb97c429aff4c5d3bf017240ec839f79df))
* **deps:** Update dependency postcss from 8.5.13 to 8.5.14 ([#3098](https://github.com/dasch-swiss/dsp-app/issues/3098)) ([e768066](https://github.com/dasch-swiss/dsp-app/commit/e76806646202aacec43fa7025dd6393feb58c131))
* **deps:** Update dependency postcss-preset-env from 11.2.1 to 11.3.0 ([#3112](https://github.com/dasch-swiss/dsp-app/issues/3112)) ([5591881](https://github.com/dasch-swiss/dsp-app/commit/559188125b1e1e592e4c73ad2ba0564514ff1625))
* **deps:** Update dependency wait-on from 9.0.6 to 9.0.10 ([#3109](https://github.com/dasch-swiss/dsp-app/issues/3109)) ([0693782](https://github.com/dasch-swiss/dsp-app/commit/0693782a52f350f16f1ebef0a00ceb80618cf772))
* **deps:** Update grafana-faro-deps from 2.5.0 to 2.6.3 ([#3110](https://github.com/dasch-swiss/dsp-app/issues/3110)) ([845049c](https://github.com/dasch-swiss/dsp-app/commit/845049c3f0451b5ca32093689a0ce850a815ad14))
* **deps:** Update influxdb Docker tag to v2.9 ([#3103](https://github.com/dasch-swiss/dsp-app/issues/3103)) ([9fb0237](https://github.com/dasch-swiss/dsp-app/commit/9fb0237467e92dfe3e3a017c2dd3ec713ecff4b7))
* migrate learnings to dasch-specs repository ([#3093](https://github.com/dasch-swiss/dsp-app/issues/3093)) ([60ba75d](https://github.com/dasch-swiss/dsp-app/commit/60ba75d1f68d303c9334718eb1fb2383361eb707))
* **open-api:** bump dsp-api spec v35.4.0-11-g8b8a765 → v35.8.1-5-g8360b63 ([#3092](https://github.com/dasch-swiss/dsp-app/issues/3092)) ([07f8d8d](https://github.com/dasch-swiss/dsp-app/commit/07f8d8da1ed741990b04d6cdd4d94ca0ae1d902d))
* resource editor now splits from start with multiple resource-type elements ([#3089](https://github.com/dasch-swiss/dsp-app/issues/3089)) ([2a12c1d](https://github.com/dasch-swiss/dsp-app/commit/2a12c1d85b96a50a23233fdb78e36b39f0bcefd4))

## [13.3.0](https://github.com/dasch-swiss/dsp-app/compare/v13.2.0...v13.3.0) (2026-05-04)


### Enhancements

* **download-dialog:** warn user when CSV export may take a long time ([#3088](https://github.com/dasch-swiss/dsp-app/issues/3088)) ([f0fd4a7](https://github.com/dasch-swiss/dsp-app/commit/f0fd4a7ef950ba1ab89ebf2d632a402385d4595f))


### Bug Fixes

* **ci:** pin send-google-chat-webhook to v0.0.4 ([#3065](https://github.com/dasch-swiss/dsp-app/issues/3065)) ([33333f1](https://github.com/dasch-swiss/dsp-app/commit/33333f17c59adbb726a0824ff36b86e8258da230))


### Maintenances

* add npm overrides to prevent duplicate webpack instances ([#3083](https://github.com/dasch-swiss/dsp-app/issues/3083)) ([ea6d92d](https://github.com/dasch-swiss/dsp-app/commit/ea6d92db9a47cdf01fe4df3513c21801e68c0a5e))
* bump openseadragon to v6 and fix type errors ([#3073](https://github.com/dasch-swiss/dsp-app/issues/3073)) ([16c94fe](https://github.com/dasch-swiss/dsp-app/commit/16c94feff895fcf3bcb9309ae0dd21577764b042))
* **ci:** reduce fetch-depth in changes and e2e jobs ([#3077](https://github.com/dasch-swiss/dsp-app/issues/3077)) ([f813a75](https://github.com/dasch-swiss/dsp-app/commit/f813a756ea4345f4c308416ee2330f3683e4f0d8))
* **deps:** bump path-to-regexp from 0.1.12 to 0.1.13 ([#3070](https://github.com/dasch-swiss/dsp-app/issues/3070)) ([6b4a26f](https://github.com/dasch-swiss/dsp-app/commit/6b4a26f42063d8ad637dc6c982f4099805231e25))
* **deps:** Lock file maintenance ([#3082](https://github.com/dasch-swiss/dsp-app/issues/3082)) ([128e01e](https://github.com/dasch-swiss/dsp-app/commit/128e01eb7eb6e9015c52e6a9df847df46df72f06))
* **deps:** Update angular-ecosystem-deps (major) ([#3071](https://github.com/dasch-swiss/dsp-app/issues/3071)) ([2ee8431](https://github.com/dasch-swiss/dsp-app/commit/2ee8431888680bcfb34eb5e174f3ce2e56c52ddc))
* **deps:** Update dependency @openapitools/openapi-generator-cli from 2.31.1 to 2.32.0 ([#3080](https://github.com/dasch-swiss/dsp-app/issues/3080)) ([0e4e36e](https://github.com/dasch-swiss/dsp-app/commit/0e4e36eab79796c7e829f002b83f7658671dfb02))
* **deps:** Update dependency @sentry/angular from 10.49.0 to 10.50.0 ([#3067](https://github.com/dasch-swiss/dsp-app/issues/3067)) ([c6c49a8](https://github.com/dasch-swiss/dsp-app/commit/c6c49a8361c2cda3dfcc6f93e6df7f7fa22982f5))
* **deps:** Update dependency @sentry/angular from 10.50.0 to 10.51.0 ([#3081](https://github.com/dasch-swiss/dsp-app/issues/3081)) ([807e997](https://github.com/dasch-swiss/dsp-app/commit/807e997fbd97c5b7f0bbb69314672f4721f440cb))
* **deps:** Update dependency @sentry/cli from 3.4.0 to 3.4.1 ([#3078](https://github.com/dasch-swiss/dsp-app/issues/3078)) ([91335c7](https://github.com/dasch-swiss/dsp-app/commit/91335c72b8be0038ddbc256b8f9b1ea62d711217))
* **deps:** Update dependency @swc/core from 1.15.30 to 1.15.32 ([#3076](https://github.com/dasch-swiss/dsp-app/issues/3076)) ([54aa7bc](https://github.com/dasch-swiss/dsp-app/commit/54aa7bc8d8512392d41d8c64b813bf35c420ea22))
* **deps:** Update dependency jsonld from 8.3.3 to 9.0.0 ([#3069](https://github.com/dasch-swiss/dsp-app/issues/3069)) ([d2ad361](https://github.com/dasch-swiss/dsp-app/commit/d2ad36126a98249d3b2e4c8b74214c5930ebb5da))
* **deps:** Update dependency postcss from 8.5.11 to 8.5.12 ([#3074](https://github.com/dasch-swiss/dsp-app/issues/3074)) ([6f662e4](https://github.com/dasch-swiss/dsp-app/commit/6f662e40ab4c1b23eb6808217f33d360d605bdfc))
* **deps:** Update dependency postcss from 8.5.12 to 8.5.13 ([#3079](https://github.com/dasch-swiss/dsp-app/issues/3079)) ([74aa1eb](https://github.com/dasch-swiss/dsp-app/commit/74aa1eb780f3145602ed18eba38af931fcf288ef))
* **deps:** Update grafana-faro-deps from 2.3.1 to 2.4.0 ([#3068](https://github.com/dasch-swiss/dsp-app/issues/3068)) ([2ee7f45](https://github.com/dasch-swiss/dsp-app/commit/2ee7f45f7944f8449a11378dfccd53ab9371a92e))
* **renovate:** automerge lock file maintenance and manage webpack ecosystem ([#3086](https://github.com/dasch-swiss/dsp-app/issues/3086)) ([31ffed4](https://github.com/dasch-swiss/dsp-app/commit/31ffed41f9d372791f1c1744b719b2d9af06cb22))
* replace thin-wrapper third-party actions with native gh CLI ([#3075](https://github.com/dasch-swiss/dsp-app/issues/3075)) ([d8f2c8b](https://github.com/dasch-swiss/dsp-app/commit/d8f2c8b0a54684d96b040330ede9bbcaa7bc62be))

## [13.2.0](https://github.com/dasch-swiss/dsp-app/compare/v13.1.1...v13.2.0) (2026-04-27)


### Enhancements

* add image for project MSSL (086A) (DEV-6278) ([#3017](https://github.com/dasch-swiss/dsp-app/issues/3017)) ([26e4f1e](https://github.com/dasch-swiss/dsp-app/commit/26e4f1ec507ddfdcfb41b72d778eaab26eb34928))


### Bug Fixes

* **deps:** remove duplicate brace in renovate.json ([#3052](https://github.com/dasch-swiss/dsp-app/issues/3052)) ([9d8e932](https://github.com/dasch-swiss/dsp-app/commit/9d8e932a4e61398228a9cefbe294709464849bd3))
* **deps:** update dependency ts-md5 from 1.3.1 to 2.0.1 ([#3060](https://github.com/dasch-swiss/dsp-app/issues/3060)) ([29d77e8](https://github.com/dasch-swiss/dsp-app/commit/29d77e88460e75c179aa9a8e426dc89f90ecda21))
* **deps:** update dependency zod from 3.25.76 to 4.3.6 ([#3062](https://github.com/dasch-swiss/dsp-app/issues/3062)) ([b3726fc](https://github.com/dasch-swiss/dsp-app/commit/b3726fc27f4b9fa917cd2bf71b40b29d3da9025b))
* **dsp-js:** remove registry-url for OIDC authentication ([#3053](https://github.com/dasch-swiss/dsp-app/issues/3053)) ([8d13a63](https://github.com/dasch-swiss/dsp-app/commit/8d13a638415719c662db27297c5d6d7e4077e335))
* **dsp-js:** switch to npm trusted publishers (OIDC) ([#3049](https://github.com/dasch-swiss/dsp-app/issues/3049)) ([ff247dc](https://github.com/dasch-swiss/dsp-app/commit/ff247dc2978a056399839e9036891d6da3af85ac))
* **dsp-js:** use npx npm@11 for trusted publishers ([#3050](https://github.com/dasch-swiss/dsp-app/issues/3050)) ([6e9ec8b](https://github.com/dasch-swiss/dsp-app/commit/6e9ec8b661062b24f846b384982c8a69a1c636f2))


### Maintenances

* add auto-approve workflow for Renovate patch/minor PRs ([#3021](https://github.com/dasch-swiss/dsp-app/issues/3021)) ([e5b34ac](https://github.com/dasch-swiss/dsp-app/commit/e5b34ace069bdfe23e512fdbca0b7fee2302260c))
* add storybook stories for resource-editor ([#3023](https://github.com/dasch-swiss/dsp-app/issues/3023)) ([fd22a7e](https://github.com/dasch-swiss/dsp-app/commit/fd22a7e28939f759f60d27d010d73719c699d775))
* Change default background to white ([#3037](https://github.com/dasch-swiss/dsp-app/issues/3037)) ([6c290f2](https://github.com/dasch-swiss/dsp-app/commit/6c290f2c866eae7e0122cab40a73e17df3ebcba2))
* **deps-dev:** bump postcss from 8.5.10 to 8.5.11 ([#3059](https://github.com/dasch-swiss/dsp-app/issues/3059)) ([628ab5a](https://github.com/dasch-swiss/dsp-app/commit/628ab5a575e6b50a03193cf7c3c6f267522ed495))
* **deps:** automerge pip_requirements patch/minor updates ([#3033](https://github.com/dasch-swiss/dsp-app/issues/3033)) ([57f874e](https://github.com/dasch-swiss/dsp-app/commit/57f874e4455140caf9c48ab9609e8374061a13d7))
* **deps:** bump yaml ([#3058](https://github.com/dasch-swiss/dsp-app/issues/3058)) ([cebc137](https://github.com/dasch-swiss/dsp-app/commit/cebc1372699eaa4b75a243605b100777d330d32e))
* **deps:** disable Node.js and npm major updates in package.json engines field ([#3027](https://github.com/dasch-swiss/dsp-app/issues/3027)) ([6daeca1](https://github.com/dasch-swiss/dsp-app/commit/6daeca16374f23b36e6080947ccd74a4595002d0))
* **deps:** disable uuid major until Angular 21 / Jest 30 migration ([#3036](https://github.com/dasch-swiss/dsp-app/issues/3036)) ([f11272a](https://github.com/dasch-swiss/dsp-app/commit/f11272affe042f15398dfd345e41040effebcbfb))
* **deps:** tighten Renovate rules — Node.js, SWC, storybook/test-runner, devDep age guard ([#3048](https://github.com/dasch-swiss/dsp-app/issues/3048)) ([afb3fff](https://github.com/dasch-swiss/dsp-app/commit/afb3fff0841ec7098ac95fa31e1a8209c968450b))
* **deps:** update dependency @sentry/angular from 10.47.0 to 10.49.0 ([#3042](https://github.com/dasch-swiss/dsp-app/issues/3042)) ([072a8ca](https://github.com/dasch-swiss/dsp-app/commit/072a8caebd393478ea8795f8557f0b8fc2c48c05))
* **deps:** update dependency @sentry/cli from 3.3.5 to 3.4.0 ([#3043](https://github.com/dasch-swiss/dsp-app/issues/3043)) ([2c9f90a](https://github.com/dasch-swiss/dsp-app/commit/2c9f90a063cdd6bf7dfd71edaa8a45a08f4ed6c5))
* **deps:** update dependency @swc/core from 1.15.24 to 1.15.30 ([#3019](https://github.com/dasch-swiss/dsp-app/issues/3019)) ([976f0fb](https://github.com/dasch-swiss/dsp-app/commit/976f0fb975e61004a82416f7c31fe0f5ba2d2e20))
* **deps:** update dependency mkdocs-git-revision-date-plugin from 0.3.1 to 0.3.2 ([#3028](https://github.com/dasch-swiss/dsp-app/issues/3028)) ([4302441](https://github.com/dasch-swiss/dsp-app/commit/4302441e06e900d134721e20cd1ca26558b95436))
* **deps:** update dependency mkdocs-include-markdown-plugin from 7.1.8 to 7.2.2 ([#3045](https://github.com/dasch-swiss/dsp-app/issues/3045)) ([1c7f41d](https://github.com/dasch-swiss/dsp-app/commit/1c7f41d73542cc6a55923b55c22f219124a034ea))
* **deps:** update dependency nyc from 17.1.0 to 18.0.0 ([#3020](https://github.com/dasch-swiss/dsp-app/issues/3020)) ([62e12f1](https://github.com/dasch-swiss/dsp-app/commit/62e12f108c606b4b9889e7e756a83b9643ce3a9b))
* **deps:** update dependency prettier from 3.8.1 to 3.8.3 ([#3029](https://github.com/dasch-swiss/dsp-app/issues/3029)) ([853fa4a](https://github.com/dasch-swiss/dsp-app/commit/853fa4a38c518165a77f210685990f462b6c2850))
* **deps:** update dependency python from 3.11.15 to 3.14.4 ([#3046](https://github.com/dasch-swiss/dsp-app/issues/3046)) ([57abb04](https://github.com/dasch-swiss/dsp-app/commit/57abb04d953d98a61c9a6e3a739a329b550ba7d4))
* **deps:** update dependency wait-on from 9.0.4 to 9.0.5 ([#3031](https://github.com/dasch-swiss/dsp-app/issues/3031)) ([d28def1](https://github.com/dasch-swiss/dsp-app/commit/d28def13de0f3e44ac180f934d9b7c7f4949749a))
* **deps:** update googleapis/release-please-action action from v4 to v5 ([#3057](https://github.com/dasch-swiss/dsp-app/issues/3057)) ([e33a544](https://github.com/dasch-swiss/dsp-app/commit/e33a544e1168b2c34eaa0ceea98b9d0f0bcd4196))
* **deps:** update grafana/grafana docker tag to v13.0.1 ([#3032](https://github.com/dasch-swiss/dsp-app/issues/3032)) ([f52aa3e](https://github.com/dasch-swiss/dsp-app/commit/f52aa3ebf1eb0ddb9e6d1f825e6b875609ec9983))
* **deps:** update node.js from v22.12.0 to v22.22.2 ([#3047](https://github.com/dasch-swiss/dsp-app/issues/3047)) ([78a0e96](https://github.com/dasch-swiss/dsp-app/commit/78a0e96dd0a46c062529c79c8a2a321255fa52e0))
* **deps:** update postcss-deps ([#3056](https://github.com/dasch-swiss/dsp-app/issues/3056)) ([c41739c](https://github.com/dasch-swiss/dsp-app/commit/c41739c21e887cefed6e8489e520b072684451b5))
* **deps:** upgrade @faker-js/faker to v10 and fix breaking API usages ([#3041](https://github.com/dasch-swiss/dsp-app/issues/3041)) ([18d8cd4](https://github.com/dasch-swiss/dsp-app/commit/18d8cd4afda85d3b40daf3ed3d4d4bd887866879))
* **deps:** upgrade @types/openseadragon to 3.0.10 with type compatibility fixes ([#3026](https://github.com/dasch-swiss/dsp-app/issues/3026)) ([0e0707f](https://github.com/dasch-swiss/dsp-app/commit/0e0707f2be50fa354968ea628f34fd4e3eef594f))
* document CKEditor Renovate freeze rationale (DEV-6208) ([#3034](https://github.com/dasch-swiss/dsp-app/issues/3034)) ([0f28a7e](https://github.com/dasch-swiss/dsp-app/commit/0f28a7e19265c285859647bf811d837246a285d9))
* **dsp-js:** improve release notification with version info ([#3055](https://github.com/dasch-swiss/dsp-app/issues/3055)) ([1ff612d](https://github.com/dasch-swiss/dsp-app/commit/1ff612d63c4237b24b37c1793229e000f76ac395))
* enforce chore(deps): commit prefix for all Renovate PRs ([#3063](https://github.com/dasch-swiss/dsp-app/issues/3063)) ([9dc8cb6](https://github.com/dasch-swiss/dsp-app/commit/9dc8cb6184273a151603a0ae2b74034ad7c245d3))
* equate patch and minor production minimumReleaseAge ([#3061](https://github.com/dasch-swiss/dsp-app/issues/3061)) ([5e485bd](https://github.com/dasch-swiss/dsp-app/commit/5e485bd4e12a1a76edb56944fc84405be4668e8d))
* **main:** release dsp-js 12.0.0 ([#2934](https://github.com/dasch-swiss/dsp-app/issues/2934)) ([aee0690](https://github.com/dasch-swiss/dsp-app/commit/aee06902e73e740b094dd324062387db73315615))
* optimise CI workflow runs — skip checks where not applicable (DEV-6264) ([#3064](https://github.com/dasch-swiss/dsp-app/issues/3064)) ([1b12cea](https://github.com/dasch-swiss/dsp-app/commit/1b12ceab1a2ec52ff8aa8efc0f1fd38b7dcbd70f))
* use common stub factories in storybook ([#3039](https://github.com/dasch-swiss/dsp-app/issues/3039)) ([00698a4](https://github.com/dasch-swiss/dsp-app/commit/00698a4807e32d3d789067f799b8232ef9cbab98))

## [13.1.1](https://github.com/dasch-swiss/dsp-app/compare/v13.1.0...v13.1.1) (2026-04-20)


### Bug Fixes

* **deps:** anchor canvas@2.x to prevent lock-file hoisting conflict (DEV-6217) ([#3015](https://github.com/dasch-swiss/dsp-app/issues/3015)) ([e23dad4](https://github.com/dasch-swiss/dsp-app/commit/e23dad4b38e0eb191f21006a56c420d9b444a945))


### Maintenances

* add security label to Dependabot security alert PRs ([#2990](https://github.com/dasch-swiss/dsp-app/issues/2990)) ([71ac20d](https://github.com/dasch-swiss/dsp-app/commit/71ac20d3eb7426b7d3c3ef68da30b227fa10a96f))
* audit and clean up deprecated/redundant dependencies ([#2991](https://github.com/dasch-swiss/dsp-app/issues/2991)) ([e0ddac8](https://github.com/dasch-swiss/dsp-app/commit/e0ddac86e87d0121ea971b41f7b297b2861d6c7c))
* **ci:** add workflow_dispatch trigger to PR preview workflow ([#2992](https://github.com/dasch-swiss/dsp-app/issues/2992)) ([8a4f2c2](https://github.com/dasch-swiss/dsp-app/commit/8a4f2c2e9aa90f2d6c858205a1e068b592f61b94))
* **ci:** avoid missing git context in deploy-preview-manual ([#2999](https://github.com/dasch-swiss/dsp-app/issues/2999)) ([7a9015a](https://github.com/dasch-swiss/dsp-app/commit/7a9015a3eed328fa74264d3f6867afa9d83f8e2f))
* **ci:** post preview URL comment on PR when deploying via workflow_dispatch ([#2996](https://github.com/dasch-swiss/dsp-app/issues/2996)) ([5efa5fc](https://github.com/dasch-swiss/dsp-app/commit/5efa5fc9c87ba845ea43702687af1c746dcbc5ff))
* **ci:** remove workflow_dispatch input — resolve PR from selected branch ([#2998](https://github.com/dasch-swiss/dsp-app/issues/2998)) ([07f94a0](https://github.com/dasch-swiss/dsp-app/commit/07f94a0e7fb246f033a1229f8663de2ee975b06b))
* **ci:** use PR number as workflow_dispatch input instead of branch name ([#2997](https://github.com/dasch-swiss/dsp-app/issues/2997)) ([76d5be2](https://github.com/dasch-swiss/dsp-app/commit/76d5be25ff5c096f32a55de860eab3b026f80f4b))
* **config:** migrate Renovate config ([#2988](https://github.com/dasch-swiss/dsp-app/issues/2988)) ([cfe97a6](https://github.com/dasch-swiss/dsp-app/commit/cfe97a601a789be9789a0fceab1dc24256f5cd88))
* **deps:** bump docker/build-push-action from 6 to 7 ([#2977](https://github.com/dasch-swiss/dsp-app/issues/2977)) ([940d2d6](https://github.com/dasch-swiss/dsp-app/commit/940d2d646ee7c5c7f10513c94c160ed0067659ce))
* **deps:** bump follow-redirects from 1.15.11 to 1.16.0 ([#2987](https://github.com/dasch-swiss/dsp-app/issues/2987)) ([199b345](https://github.com/dasch-swiss/dsp-app/commit/199b34583a90300248a2483c638cc05740ff4719))
* **deps:** bump google-github-actions/auth from 2 to 3 ([#2978](https://github.com/dasch-swiss/dsp-app/issues/2978)) ([5f307ea](https://github.com/dasch-swiss/dsp-app/commit/5f307ea71edd1fdc33b34ebf76d3e22e92363409))
* **deps:** bump google-github-actions/deploy-cloudrun from 2 to 3 ([#2980](https://github.com/dasch-swiss/dsp-app/issues/2980)) ([7ffb0c6](https://github.com/dasch-swiss/dsp-app/commit/7ffb0c6da19e9ff479d0d60072d18c5c020b3f9c))
* **deps:** bump hono from 4.12.12 to 4.12.14 ([#2994](https://github.com/dasch-swiss/dsp-app/issues/2994)) ([7a90ede](https://github.com/dasch-swiss/dsp-app/commit/7a90edec87ffe632667ff53fe446199c5ff7c344))
* **deps:** bump peter-evans/create-or-update-comment from 4 to 5 ([#2981](https://github.com/dasch-swiss/dsp-app/issues/2981)) ([62adec1](https://github.com/dasch-swiss/dsp-app/commit/62adec1b8e128d2b97ead187b5a5bffc45729686))
* **deps:** bump peter-evans/find-comment from 3 to 4 ([#2979](https://github.com/dasch-swiss/dsp-app/issues/2979)) ([874fa76](https://github.com/dasch-swiss/dsp-app/commit/874fa76aab379e9d2606098bc10947a62cf53722))
* **deps:** bump protobufjs from 7.5.4 to 7.5.5 ([#3013](https://github.com/dasch-swiss/dsp-app/issues/3013)) ([89f85af](https://github.com/dasch-swiss/dsp-app/commit/89f85af5bae0f35936b4dd43030f2dd88790449d))
* **deps:** migrate github-actions and docker updates from Dependabot to Renovate ([#2989](https://github.com/dasch-swiss/dsp-app/issues/2989)) ([00f2d0b](https://github.com/dasch-swiss/dsp-app/commit/00f2d0ba3cf27338c9866e780405eedfa663cc63))
* **deps:** overhaul Renovate config — automerge tiers, grouping, and major-update constraints (DEV-6217) ([#3003](https://github.com/dasch-swiss/dsp-app/issues/3003)) ([aad21d0](https://github.com/dasch-swiss/dsp-app/commit/aad21d0111c191a2d93f9e95a04663abf2a27d8f))
* **deps:** tier automerge by dep type (DEV-6217) ([#2993](https://github.com/dasch-swiss/dsp-app/issues/2993)) ([40afe4e](https://github.com/dasch-swiss/dsp-app/commit/40afe4eeabe33915e57c73748857e1ef4f7288ac))
* **deps:** tune Renovate config with safety and UX improvements ([#2985](https://github.com/dasch-swiss/dsp-app/issues/2985)) ([3d8ac16](https://github.com/dasch-swiss/dsp-app/commit/3d8ac1676d841b1d31b23eda9461526ace007720))
* **deps:** update dependency @sentry/cli from 2.58.5 to 3.3.5 ([#3000](https://github.com/dasch-swiss/dsp-app/issues/3000)) ([515d5bc](https://github.com/dasch-swiss/dsp-app/commit/515d5bc2dc0bcc03ad65f52ed5fe0fdcbe9744d0))
* **deps:** update dependency eslint-plugin-ban from 1.6.0 to 2.0.0 ([#3002](https://github.com/dasch-swiss/dsp-app/issues/3002)) ([d5d7210](https://github.com/dasch-swiss/dsp-app/commit/d5d72104d0b41ec95e7285398ab47f20b50e65ea))
* **deps:** update dependency eslint-plugin-jsdoc from 48.11.0 to 62.9.0 ([#3004](https://github.com/dasch-swiss/dsp-app/issues/3004)) ([12c7962](https://github.com/dasch-swiss/dsp-app/commit/12c7962a1a6ac8174f0d329fcaf941994e0fccd0))
* **deps:** update dependency eslint-plugin-unused-imports from 3.2.0 to 4.4.1 ([#3005](https://github.com/dasch-swiss/dsp-app/issues/3005)) ([1510de2](https://github.com/dasch-swiss/dsp-app/commit/1510de283dcd4fc2a3a7d34465d4c30f4b8e72b0))
* **deps:** update dependency mkdocs-material from 6.0.1 to 9.7.6 ([#3006](https://github.com/dasch-swiss/dsp-app/issues/3006)) ([e3d4bcd](https://github.com/dasch-swiss/dsp-app/commit/e3d4bcda662a1ed58304681535174b623dad51dc))
* **deps:** update docker-deps (major) ([#3007](https://github.com/dasch-swiss/dsp-app/issues/3007)) ([2a334c6](https://github.com/dasch-swiss/dsp-app/commit/2a334c6f968c01a45c032e512c7a69402c5c24d2))
* **deps:** update github-actions (major) ([#3008](https://github.com/dasch-swiss/dsp-app/issues/3008)) ([2e165e7](https://github.com/dasch-swiss/dsp-app/commit/2e165e720d0a365efe18fba06d0c524a11f141a8))
* **deps:** update postcss-deps (major) ([#3010](https://github.com/dasch-swiss/dsp-app/issues/3010)) ([9f9965f](https://github.com/dasch-swiss/dsp-app/commit/9f9965f4bd0dec993ec28f3933aaa60751415da6))
* skip CodeQL analysis on release-please PRs ([#2984](https://github.com/dasch-swiss/dsp-app/issues/2984)) ([d2b2b54](https://github.com/dasch-swiss/dsp-app/commit/d2b2b544778138bd25733b8d519204a3921708d5))


### Documentation

* review and reorder README to surface most relevant sections first ([#2995](https://github.com/dasch-swiss/dsp-app/issues/2995)) ([e76de33](https://github.com/dasch-swiss/dsp-app/commit/e76de3345999595d1aecb8d83cf1cf2e74a51a85))

## [13.1.0](https://github.com/dasch-swiss/dsp-app/compare/v13.0.0...v13.1.0) (2026-04-13)


### Enhancements

* **landing-page:** add footer to project overview page ([#2969](https://github.com/dasch-swiss/dsp-app/issues/2969)) ([756841c](https://github.com/dasch-swiss/dsp-app/commit/756841cae71afd58f4e6376246b3c764d8c02ef2))
* unify annotation target icon behavior and show full context ([#2935](https://github.com/dasch-swiss/dsp-app/issues/2935)) ([e9028ed](https://github.com/dasch-swiss/dsp-app/commit/e9028edb1dc0b753aeb226788c82836b2cd2dcc6))


### Bug Fixes

* auto-update steps skipped when check exits with failure ([#2952](https://github.com/dasch-swiss/dsp-app/issues/2952)) ([7d2d89c](https://github.com/dasch-swiss/dsp-app/commit/7d2d89c1d2037b793bbce65996887db1b995b5e8))
* **ci:** allow skipped e2e result in aggregator ([#2957](https://github.com/dasch-swiss/dsp-app/issues/2957)) ([7ec43e1](https://github.com/dasch-swiss/dsp-app/commit/7ec43e18161cd54de35e319c4b2b838f6a479025))
* **deps:** add javascript label to Renovate npm PRs to match Dependabot convention ([#2983](https://github.com/dasch-swiss/dsp-app/issues/2983)) ([e623065](https://github.com/dasch-swiss/dsp-app/commit/e62306558a5a30f4ffeea0f51415e7a8ea4782bb))
* **deps:** improve Dependabot grouping, ignore rules and schedule ([#2962](https://github.com/dasch-swiss/dsp-app/issues/2962)) ([3a8e5e3](https://github.com/dasch-swiss/dsp-app/commit/3a8e5e3f1623c08392a8e205ca57e22b09175fed))
* improve separator between multiple property values ([#2949](https://github.com/dasch-swiss/dsp-app/issues/2949)) ([e57d550](https://github.com/dasch-swiss/dsp-app/commit/e57d5502deadb788decd8df17254734aa06f2a7f))
* use GITHUB_TOKEN for checkout, DASCHBOT_PAT for gh pr create ([#2967](https://github.com/dasch-swiss/dsp-app/issues/2967)) ([0eef58e](https://github.com/dasch-swiss/dsp-app/commit/0eef58e757ee484a87a6c96da40da4a0c973416c))


### Maintenances

* add Cloud Run PR preview deployment ([#2973](https://github.com/dasch-swiss/dsp-app/issues/2973)) ([4dcf3c0](https://github.com/dasch-swiss/dsp-app/commit/4dcf3c038eb18f26a2569e292ae74d659ea15714))
* add storybook and stories on UI components ([#2958](https://github.com/dasch-swiss/dsp-app/issues/2958)) ([8094b65](https://github.com/dasch-swiss/dsp-app/commit/8094b650d9770146714be7df1bb77b923bb51f8f))
* create auto-update PR on any branch, guard by version and open PR ([#2950](https://github.com/dasch-swiss/dsp-app/issues/2950)) ([529f492](https://github.com/dasch-swiss/dsp-app/commit/529f4921c4c5d345eb8653787e9f40abbba403b5))
* **deps-dev:** bump @hono/node-server from 1.19.11 to 1.19.13 ([#2970](https://github.com/dasch-swiss/dsp-app/issues/2970)) ([6dfb4b2](https://github.com/dasch-swiss/dsp-app/commit/6dfb4b2a631936056506720268d55f8aa2dd52c6))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.30.2 to 2.31.0 ([#2944](https://github.com/dasch-swiss/dsp-app/issues/2944)) ([1251bd0](https://github.com/dasch-swiss/dsp-app/commit/1251bd074c66c7ae942013e5ed27e4457468cbf6))
* **deps-dev:** bump brace-expansion from 1.1.12 to 1.1.13 ([#2947](https://github.com/dasch-swiss/dsp-app/issues/2947)) ([e8d5348](https://github.com/dasch-swiss/dsp-app/commit/e8d53489fa9b83635eb793822c359fdc91daeb7c))
* **deps-dev:** bump hono from 4.12.7 to 4.12.12 ([#2971](https://github.com/dasch-swiss/dsp-app/issues/2971)) ([b288db2](https://github.com/dasch-swiss/dsp-app/commit/b288db2ef2533d736bfbd1988a0857ae024295aa))
* **deps-dev:** bump the swc-deps group across 1 directory with 2 updates ([#2963](https://github.com/dasch-swiss/dsp-app/issues/2963)) ([5526a9f](https://github.com/dasch-swiss/dsp-app/commit/5526a9f141c48a97df89eb23f2f005110643d238))
* **deps-dev:** bump ts-jest from 29.4.6 to 29.4.9 in the jest-deps group across 1 directory ([#2965](https://github.com/dasch-swiss/dsp-app/issues/2965)) ([bd92563](https://github.com/dasch-swiss/dsp-app/commit/bd925634131402534ba80f042f3bd87730b3947e))
* **deps:** bump @sentry/angular from 10.45.0 to 10.46.0 in the sentry-deps group across 1 directory ([#2942](https://github.com/dasch-swiss/dsp-app/issues/2942)) ([de92fc0](https://github.com/dasch-swiss/dsp-app/commit/de92fc07eb9abbc2972c538e22e61914acca8817))
* **deps:** bump actions/cache from 4 to 5 ([#2964](https://github.com/dasch-swiss/dsp-app/issues/2964)) ([45d57a6](https://github.com/dasch-swiss/dsp-app/commit/45d57a62e12cf262938c00e2e7240f144bad8e97))
* **deps:** bump codecov/codecov-action from 5 to 6 ([#2939](https://github.com/dasch-swiss/dsp-app/issues/2939)) ([594b402](https://github.com/dasch-swiss/dsp-app/commit/594b402c9f539a11bcac9c815298a9d1a9beb599))
* **deps:** bump handlebars from 4.7.8 to 4.7.9 ([#2945](https://github.com/dasch-swiss/dsp-app/issues/2945)) ([315fb07](https://github.com/dasch-swiss/dsp-app/commit/315fb07f7ee0a7940d7f135fd05b50a2e48d19ab))
* **deps:** bump node-forge from 1.3.3 to 1.4.0 ([#2946](https://github.com/dasch-swiss/dsp-app/issues/2946)) ([54c6090](https://github.com/dasch-swiss/dsp-app/commit/54c6090d9752c00bbeb7e9d60cb4765fc4a6eaf0))
* **deps:** bump the angular-patches group across 1 directory with 4 updates ([#2966](https://github.com/dasch-swiss/dsp-app/issues/2966)) ([cc35b70](https://github.com/dasch-swiss/dsp-app/commit/cc35b70a22acc81aa501559ab6ffd421cba1509a))
* **deps:** bump the grafana-deps group across 1 directory with 3 updates ([#2941](https://github.com/dasch-swiss/dsp-app/issues/2941)) ([3d75a16](https://github.com/dasch-swiss/dsp-app/commit/3d75a1678dcb89f0cb1c340e48552ebe5d180abf))
* **deps:** migrate npm updates from Dependabot to Renovate ([#2975](https://github.com/dasch-swiss/dsp-app/issues/2975)) ([007040b](https://github.com/dasch-swiss/dsp-app/commit/007040b35b82fe5456b501f24ac731c96c1f746a))
* make storybook available globally, add readme ([#2976](https://github.com/dasch-swiss/dsp-app/issues/2976)) ([af29b63](https://github.com/dasch-swiss/dsp-app/commit/af29b63af89a2e1b4c03a5e0a4ca67a46f4bfeec))
* **open-api:** bump dsp-api spec v35.3.0-4-g5c5a4bb → v35.4.0-4-g0c816ba ([#2955](https://github.com/dasch-swiss/dsp-app/issues/2955)) ([5e645c8](https://github.com/dasch-swiss/dsp-app/commit/5e645c8130c4c2e18ef0ac5e41edcdb5a4b9a111))
* **open-api:** bump dsp-api spec v35.4.0-4-g0c816ba → v35.4.0-11-g8b8a765 ([#2959](https://github.com/dasch-swiss/dsp-app/issues/2959)) ([882b2c3](https://github.com/dasch-swiss/dsp-app/commit/882b2c39073a65c5f13f2eeb12fe50d7ba66f69f))


### Tests

* speed up e2e suite with parallel CI runners and reduced DB resets ([#2956](https://github.com/dasch-swiss/dsp-app/issues/2956)) ([fa4db66](https://github.com/dasch-swiss/dsp-app/commit/fa4db669d84f335a2acfefe28619bea8c73cf0d3))

## [13.0.0](https://github.com/dasch-swiss/dsp-app/compare/v12.10.0...v13.0.0) (2026-03-27)


### ⚠ BREAKING CHANGES

* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900))

### Enhancements

* **ck-editor:** enable URLs without protocol for external links (DEV-5146) ([#2929](https://github.com/dasch-swiss/dsp-app/issues/2929)) ([d955dcc](https://github.com/dasch-swiss/dsp-app/commit/d955dcca647fd5628ea9c96429e3c1c1784243c9))
* display list node comment in tooltip (DEV-5621) ([#2936](https://github.com/dasch-swiss/dsp-app/issues/2936)) ([10eb08b](https://github.com/dasch-swiss/dsp-app/commit/10eb08b4f1745347fefbeb3a42815a10fb961534))
* **footer:** update dsp-app footer to match dasch.swiss ([#2922](https://github.com/dasch-swiss/dsp-app/issues/2922)) ([9984f9b](https://github.com/dasch-swiss/dsp-app/commit/9984f9b00ed06d3fd35e4cd36ef79b4d51a00c59))
* introduce UI with vector scale support (Dev-6093) ([#2915](https://github.com/dasch-swiss/dsp-app/issues/2915)) ([2cbd5c7](https://github.com/dasch-swiss/dsp-app/commit/2cbd5c72ec2073f439d47fb831960fffe800f38a))
* **property-value:** display list node description (DEV-5621) ([#2927](https://github.com/dasch-swiss/dsp-app/issues/2927)) ([b5f1b60](https://github.com/dasch-swiss/dsp-app/commit/b5f1b6021ea0b3934916e56dc04242a9f59f120f))


### Bug Fixes

* add separator between multiple property values ([#2917](https://github.com/dasch-swiss/dsp-app/issues/2917)) ([ca9b656](https://github.com/dasch-swiss/dsp-app/commit/ca9b6565b94c02df21802d5c2ebacf9f9ca451d4))
* **ck-editor:** remove not supported protocols in rich text editor ([#2930](https://github.com/dasch-swiss/dsp-app/issues/2930)) ([ce397ff](https://github.com/dasch-swiss/dsp-app/commit/ce397ff7b94a50fa94100f525c6f50d23078ebc0))


### Maintenances

* **advanced search:** implement advanced search with minimal changes (DEV-6094) ([#2901](https://github.com/dasch-swiss/dsp-app/issues/2901)) ([9b9f07c](https://github.com/dasch-swiss/dsp-app/commit/9b9f07cb8d19b97af1c63c5bb23dd9d97bd31e77))
* **dsp-js:** align eslint rules ([#2923](https://github.com/dasch-swiss/dsp-app/issues/2923)) ([3e9067d](https://github.com/dasch-swiss/dsp-app/commit/3e9067d9454cd9745c7092ba42701c52dd03cd13))
* **dsp-js:** configure monorepo NPM publishing (DEV-6089) ([#2928](https://github.com/dasch-swiss/dsp-app/issues/2928)) ([f3cd427](https://github.com/dasch-swiss/dsp-app/commit/f3cd427d60168442cbf47a6ae0e82f46c582ca9a))
* **dsp-js:** Update tag pattern for release workflow ([#2932](https://github.com/dasch-swiss/dsp-app/issues/2932)) ([3bcbee6](https://github.com/dasch-swiss/dsp-app/commit/3bcbee67325b377fdf3b0da8ae82b0c937f3b656))
* exclude dsp-version-tag-from-being-a-build-tag-for-docker-i… ([#2937](https://github.com/dasch-swiss/dsp-app/issues/2937)) ([067409e](https://github.com/dasch-swiss/dsp-app/commit/067409e61958d72ce03da8cdb21fec5e9657f48a))
* improve OpenAPI check run ([#2925](https://github.com/dasch-swiss/dsp-app/issues/2925)) ([395cac6](https://github.com/dasch-swiss/dsp-app/commit/395cac68435a51cbccda2c87c612a24aa80aea4c))
* integrate dsp-js-lib into dsp-app monorepo ([#2900](https://github.com/dasch-swiss/dsp-app/issues/2900)) ([2046176](https://github.com/dasch-swiss/dsp-app/commit/2046176aae7b9e5a9d78927ceac3335f961ed3ef))
* **link-value-component:** Always show class labels if there are more than one classes possible as target ([#2938](https://github.com/dasch-swiss/dsp-app/issues/2938)) ([f16f092](https://github.com/dasch-swiss/dsp-app/commit/f16f0924b0c86ea916e3789cfe3faaa6fd94e81f))
* **main:** release dsp-js 11.0.0 ([#2931](https://github.com/dasch-swiss/dsp-app/issues/2931)) ([0614030](https://github.com/dasch-swiss/dsp-app/commit/06140304631cca08d1035cf3179954378f9374e8))
* post dsp-js merge update of package-lock.json ([#2918](https://github.com/dasch-swiss/dsp-app/issues/2918)) ([fec37fa](https://github.com/dasch-swiss/dsp-app/commit/fec37fab07c5a7ea15c5d6dc3be15789138bbf2d))
* remove build warnings ([#2913](https://github.com/dasch-swiss/dsp-app/issues/2913)) ([0938454](https://github.com/dasch-swiss/dsp-app/commit/0938454e86efefe6f1268a30990b2b426be03d8f))
* remove yalc references after dsp-js integration ([#2919](https://github.com/dasch-swiss/dsp-app/issues/2919)) ([32f729c](https://github.com/dasch-swiss/dsp-app/commit/32f729cecf21a576509022afb1e9edd5895fdf0f))
* Update openapi specs ([#2920](https://github.com/dasch-swiss/dsp-app/issues/2920)) ([b5bf264](https://github.com/dasch-swiss/dsp-app/commit/b5bf2649d7fbe5b72d11f37e6494eacc18895096))
* Update openapi specs ([#2924](https://github.com/dasch-swiss/dsp-app/issues/2924)) ([2cf6dd5](https://github.com/dasch-swiss/dsp-app/commit/2cf6dd5cd9f6e5896c002a389eafe73cd2f52cea))
* Update openapi specs ([#2926](https://github.com/dasch-swiss/dsp-app/issues/2926)) ([9dc2986](https://github.com/dasch-swiss/dsp-app/commit/9dc2986022319ff9dbaf422692f9a65642885429))
* update tag pattern for deployment workflow ([#2933](https://github.com/dasch-swiss/dsp-app/issues/2933)) ([c2c673b](https://github.com/dasch-swiss/dsp-app/commit/c2c673b48028be72952d3ea34f2c56a487035070))

## [12.10.0](https://github.com/dasch-swiss/dsp-app/compare/v12.9.0...v12.10.0) (2026-03-23)


### Enhancements

* Handle download restrictions for audio/video with restricted view permissions ([#2914](https://github.com/dasch-swiss/dsp-app/issues/2914)) ([4f6547d](https://github.com/dasch-swiss/dsp-app/commit/4f6547d866bb7b13a25bab43f7ce4d5d32e0d676))
* **link-value-component:** Add headers in search result if instances of several classes (DEV-4807) ([#2904](https://github.com/dasch-swiss/dsp-app/issues/2904)) ([0fae879](https://github.com/dasch-swiss/dsp-app/commit/0fae8799e9f841fdde53728a76f9467d8f6ef708))


### Bug Fixes

* center footer text on help page ([#2896](https://github.com/dasch-swiss/dsp-app/issues/2896)) ([14e4673](https://github.com/dasch-swiss/dsp-app/commit/14e46730e93d28c3316c75e9bd27f95219190402))
* **download:** make download dialog responsive on small screens ([#2898](https://github.com/dasch-swiss/dsp-app/issues/2898)) ([54ff263](https://github.com/dasch-swiss/dsp-app/commit/54ff2638997b6a7fa30c58babe87525eedbc9aba))
* **ontology-service:** only include port on localhost or 0.0.0.0 ([#2894](https://github.com/dasch-swiss/dsp-app/issues/2894)) ([275b35a](https://github.com/dasch-swiss/dsp-app/commit/275b35a382a125753ad4c75347f1bfeaaef08977))
* **resource-download:** narrow down scope of the dialog responsiveness ([#2911](https://github.com/dasch-swiss/dsp-app/issues/2911)) ([c400c97](https://github.com/dasch-swiss/dsp-app/commit/c400c97fcd069bc0b9113a1d5e3e67f893c3a309))


### Maintenances

* add dsp-js to dependabot ignore list ([#2912](https://github.com/dasch-swiss/dsp-app/issues/2912)) ([cf71c2b](https://github.com/dasch-swiss/dsp-app/commit/cf71c2b5be7a0004ae624a6e4e45c20755443a00))
* **deps-dev:** bump @swc/core from 1.15.18 to 1.15.21 in the swc-deps group ([#2907](https://github.com/dasch-swiss/dsp-app/issues/2907)) ([f2ecd74](https://github.com/dasch-swiss/dsp-app/commit/f2ecd7491fb2e26e2894543934a0e35834cbaabd))
* **deps-dev:** bump ng-mocks from 14.15.1 to 14.15.2 ([#2892](https://github.com/dasch-swiss/dsp-app/issues/2892)) ([5ac178d](https://github.com/dasch-swiss/dsp-app/commit/5ac178dc8c508d3aea5042665a0ef9365de9b548))
* **deps:** bump @sentry/angular from 10.43.0 to 10.45.0 in the sentry-deps group ([#2909](https://github.com/dasch-swiss/dsp-app/issues/2909)) ([ac5bd4c](https://github.com/dasch-swiss/dsp-app/commit/ac5bd4c44dd28e255dfba63af806101d25aab965))
* **deps:** bump flatted from 3.4.1 to 3.4.2 ([#2905](https://github.com/dasch-swiss/dsp-app/issues/2905)) ([27bf504](https://github.com/dasch-swiss/dsp-app/commit/27bf50400c6c5f0024ebed7d29369ce598299369))
* **deps:** bump the grafana-deps group with 3 updates ([#2908](https://github.com/dasch-swiss/dsp-app/issues/2908)) ([a08fd63](https://github.com/dasch-swiss/dsp-app/commit/a08fd63b4d8fdcd1ee2fa1825639e05ad88a97c0))
* speed up unit tests with SWC transformer (~50% faster) ([#2906](https://github.com/dasch-swiss/dsp-app/issues/2906)) ([e3be121](https://github.com/dasch-swiss/dsp-app/commit/e3be12144367e9d2afdc56a6770d5b5bd53d5d84))
* update dsp-api to v35.2.0-16-g512f91d ([#2899](https://github.com/dasch-swiss/dsp-app/issues/2899)) ([4697ccf](https://github.com/dasch-swiss/dsp-app/commit/4697ccf715632dcad6ce29bac670e0051f323686))


### Documentation

* direct external contributors to info@dasch.swiss ([#2897](https://github.com/dasch-swiss/dsp-app/issues/2897)) ([6daace1](https://github.com/dasch-swiss/dsp-app/commit/6daace18f6b49173694ffa969b45a407893f3400))

## [12.9.0](https://github.com/dasch-swiss/dsp-app/compare/v12.8.1...v12.9.0) (2026-03-16)


### Enhancements

* add teaser image for sva lenzburg (DEV-6016) ([#2886](https://github.com/dasch-swiss/dsp-app/issues/2886)) ([d353e65](https://github.com/dasch-swiss/dsp-app/commit/d353e65668ca1e778c08f8eb96e3550c67d89651))
* implement vector image support (DEV-5965) ([#2888](https://github.com/dasch-swiss/dsp-app/issues/2888)) ([a574e15](https://github.com/dasch-swiss/dsp-app/commit/a574e15eca9d894a85e59f5967c847b5d2b58252))
* **resource:** add ARK identifiers checkbox to CSV export (DEV-5942) ([#2884](https://github.com/dasch-swiss/dsp-app/issues/2884)) ([e0dcc70](https://github.com/dasch-swiss/dsp-app/commit/e0dcc705ec5353b30e62b6a3632681e9fd6e7785))


### Bug Fixes

* add correcty "copy link" button to resources ([#2890](https://github.com/dasch-swiss/dsp-app/issues/2890)) ([0382615](https://github.com/dasch-swiss/dsp-app/commit/038261540fa88d85a4d613662cec66ebc6e351dc))
* update dsp-das references after repo rename to dsp-app ([#2893](https://github.com/dasch-swiss/dsp-app/issues/2893)) ([a96e11a](https://github.com/dasch-swiss/dsp-app/commit/a96e11a2ee1d6c6cf6ecb8864d96b26d868f4e4a))
* video and audio streaming (DEV-6017) ([#2887](https://github.com/dasch-swiss/dsp-app/issues/2887)) ([0fa132b](https://github.com/dasch-swiss/dsp-app/commit/0fa132bd7e0ada680420f71b4b3b21ac3ee0f0c6))


### Maintenances

* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.30.0 to 2.30.2 ([#2875](https://github.com/dasch-swiss/dsp-app/issues/2875)) ([1a6a853](https://github.com/dasch-swiss/dsp-app/commit/1a6a853aeac6f868c18b1d5e090fff796add1d9b))
* **deps-dev:** bump hono from 4.12.5 to 4.12.7 ([#2881](https://github.com/dasch-swiss/dsp-app/issues/2881)) ([5954f35](https://github.com/dasch-swiss/dsp-app/commit/5954f35766004628b6d4f21e18c4103be1e0d0eb))
* **deps-dev:** bump postcss from 8.5.6 to 8.5.8 in the postcss-deps group ([#2873](https://github.com/dasch-swiss/dsp-app/issues/2873)) ([a93b9d9](https://github.com/dasch-swiss/dsp-app/commit/a93b9d96a42971c91b48c26ebcb762a7bbc4c967))
* **deps-dev:** bump tar from 7.5.10 to 7.5.11 ([#2883](https://github.com/dasch-swiss/dsp-app/issues/2883)) ([7470ede](https://github.com/dasch-swiss/dsp-app/commit/7470edef5ca255746780e05729123cc42ce3bbeb))
* **deps:** bump @sentry/angular from 10.41.0 to 10.42.0 in the sentry-deps group ([#2874](https://github.com/dasch-swiss/dsp-app/issues/2874)) ([fe35c8c](https://github.com/dasch-swiss/dsp-app/commit/fe35c8c382fc0e8c7c3c1cc961300c499bf48965))
* **deps:** bump docker/login-action from 3 to 4 ([#2877](https://github.com/dasch-swiss/dsp-app/issues/2877)) ([f5ddd05](https://github.com/dasch-swiss/dsp-app/commit/f5ddd05f6ecbfd0e5d3c7ac27a6a3b0db844102d))
* **deps:** bump docker/setup-buildx-action from 3 to 4 ([#2876](https://github.com/dasch-swiss/dsp-app/issues/2876)) ([7cde83e](https://github.com/dasch-swiss/dsp-app/commit/7cde83e7055372814dbc31092ba2b44f90d894ff))
* **deps:** bump flatted from 3.3.3 to 3.4.1 ([#2889](https://github.com/dasch-swiss/dsp-app/issues/2889)) ([5ac66d0](https://github.com/dasch-swiss/dsp-app/commit/5ac66d0bd7f0f3fb3339ce5511e1d2c8e5374088))
* **deps:** bump the grafana-deps group with 3 updates ([#2891](https://github.com/dasch-swiss/dsp-app/issues/2891)) ([5bb0370](https://github.com/dasch-swiss/dsp-app/commit/5bb0370da801da197fdad79ac13c0a1a72e96d06))

## [12.8.1](https://github.com/dasch-swiss/dsp-das/compare/v12.8.0...v12.8.1) (2026-03-10)


### Maintenances

* Revert "feat: add copy link button to file representation resources (… ([#2878](https://github.com/dasch-swiss/dsp-das/issues/2878)) ([fc52590](https://github.com/dasch-swiss/dsp-das/commit/fc525900632f83a8291293a45868e16e925e97ed))
* update openAPI ([#2879](https://github.com/dasch-swiss/dsp-das/issues/2879)) ([5d3bcf9](https://github.com/dasch-swiss/dsp-das/commit/5d3bcf979544bd389ada597f9826116634b894a7))

## [12.8.0](https://github.com/dasch-swiss/dsp-das/compare/v12.7.0...v12.8.0) (2026-03-09)


### Enhancements

* add copy link button to file representation resources ([#2867](https://github.com/dasch-swiss/dsp-das/issues/2867)) ([4efe494](https://github.com/dasch-swiss/dsp-das/commit/4efe4947c24b2eda177feeffc2dace183b429da4))


### Bug Fixes

* add project in fulltext search on second line ([#2872](https://github.com/dasch-swiss/dsp-das/issues/2872)) ([51adf15](https://github.com/dasch-swiss/dsp-das/commit/51adf153db90db5437f627f54c02e21b9118aff6))
* make the host element grow when there is a legal info ([#2866](https://github.com/dasch-swiss/dsp-das/issues/2866)) ([b9c19ea](https://github.com/dasch-swiss/dsp-das/commit/b9c19ea88b6ace972f5feb6100b86267c2fe0ad5))


### Maintenances

* **deps-dev:** bump @swc/core from 1.15.13 to 1.15.18 in the swc-deps group ([#2860](https://github.com/dasch-swiss/dsp-das/issues/2860)) ([28cf18f](https://github.com/dasch-swiss/dsp-das/commit/28cf18fd3ee5952ab91046050aec59e417d47e92))
* **deps-dev:** bump autoprefixer from 10.4.23 to 10.4.27 ([#2862](https://github.com/dasch-swiss/dsp-das/issues/2862)) ([9defdd3](https://github.com/dasch-swiss/dsp-das/commit/9defdd3dd7b65eae16275d38016eb989169a329e))
* **deps-dev:** bump ng-mocks from 14.15.0 to 14.15.1 ([#2863](https://github.com/dasch-swiss/dsp-das/issues/2863)) ([4787909](https://github.com/dasch-swiss/dsp-das/commit/47879092fb80948cb1bf33ca4641eba98e08934e))
* **deps:** bump @sentry/angular from 10.40.0 to 10.41.0 in the sentry-deps group ([#2861](https://github.com/dasch-swiss/dsp-das/issues/2861)) ([0838831](https://github.com/dasch-swiss/dsp-das/commit/0838831ac11f45c7fbe307b3b1d3939a7fc5f72f))
* **deps:** bump actions/upload-artifact from 6 to 7 ([#2864](https://github.com/dasch-swiss/dsp-das/issues/2864)) ([65eef26](https://github.com/dasch-swiss/dsp-das/commit/65eef26c9e12a53c6ef75b647eeafe61b6a5f2c9))
* **deps:** bump immutable from 5.1.3 to 5.1.5 ([#2868](https://github.com/dasch-swiss/dsp-das/issues/2868)) ([da69f23](https://github.com/dasch-swiss/dsp-das/commit/da69f23d19c92a1dcab99021cc5ea2c1e711d1ea))
* **deps:** bump svgo from 3.3.2 to 3.3.3 ([#2869](https://github.com/dasch-swiss/dsp-das/issues/2869)) ([b7e364e](https://github.com/dasch-swiss/dsp-das/commit/b7e364ec39d2fd2207de31179155fc33ae4287c5))
* **deps:** bump tar and @angular/cli ([#2870](https://github.com/dasch-swiss/dsp-das/issues/2870)) ([70e4a79](https://github.com/dasch-swiss/dsp-das/commit/70e4a797a6a12e38cfa773cf28168ba7bf74ef0c))

## [12.7.0](https://github.com/dasch-swiss/dsp-das/compare/v12.6.1...v12.7.0) (2026-03-02)


### Enhancements

* add /format-project-image Claude skill ([#2859](https://github.com/dasch-swiss/dsp-das/issues/2859)) ([54b8aef](https://github.com/dasch-swiss/dsp-das/commit/54b8aef80fc45164b4b32394453b580b30e2aa4d))
* add images for projects 085C, 0868, 0869 ([#2855](https://github.com/dasch-swiss/dsp-das/issues/2855)) ([e84bd97](https://github.com/dasch-swiss/dsp-das/commit/e84bd9725cc5b79ae483f6f1d144ed288697166f))


### Bug Fixes

* coerce filter value to string before calling toLowerCase ([#2849](https://github.com/dasch-swiss/dsp-das/issues/2849)) ([98975f3](https://github.com/dasch-swiss/dsp-das/commit/98975f373f11ca795e69921fb5846934ea060a7d))
* guard createNewList dialog response before navigating ([#2850](https://github.com/dasch-swiss/dsp-das/issues/2850)) ([ccdd62e](https://github.com/dasch-swiss/dsp-das/commit/ccdd62e3214e0d5e10513b30ad9d1af0ae05cd1b))
* guard date picker against invalid month 0 ([#2848](https://github.com/dasch-swiss/dsp-das/issues/2848)) ([769efe7](https://github.com/dasch-swiss/dsp-das/commit/769efe7ba876ccb959b20929585f480792a388a6))
* guard HasStillImageFileValue property access against undefined ([#2847](https://github.com/dasch-swiss/dsp-das/issues/2847)) ([4774d5c](https://github.com/dasch-swiss/dsp-das/commit/4774d5c3c209c8b84dd34060d12fae06a110faf6))
* handle null apiPort in help page version URL ([#2846](https://github.com/dasch-swiss/dsp-das/issues/2846)) ([5536624](https://github.com/dasch-swiss/dsp-das/commit/5536624bc0a4197a2660f493c08d3df758cf81e7))
* prevent PDF viewer race condition causing TypeError on resize ([#2844](https://github.com/dasch-swiss/dsp-das/issues/2844)) ([829f602](https://github.com/dasch-swiss/dsp-das/commit/829f602ae8712af796fe6c334f85273b8d1d5b43))


### Maintenances

* add .claude/worktrees/ to .gitignore ([#2851](https://github.com/dasch-swiss/dsp-das/issues/2851)) ([a102f5d](https://github.com/dasch-swiss/dsp-das/commit/a102f5d27bf8166bfa90e6fc412b0f778a10dce3))
* **deps-dev:** bump basic-ftp from 5.0.5 to 5.2.0 ([#2854](https://github.com/dasch-swiss/dsp-das/issues/2854)) ([6192db9](https://github.com/dasch-swiss/dsp-das/commit/6192db955ace8044524e923a918d89141cf40391))
* **deps-dev:** bump prettier from 3.8.0 to 3.8.1 in the prettier-deps group ([#2799](https://github.com/dasch-swiss/dsp-das/issues/2799)) ([4ee0fb1](https://github.com/dasch-swiss/dsp-das/commit/4ee0fb12dbfd4f5e62ce65cd0d88f844ae56d286))
* **deps-dev:** bump the swc-deps group across 1 directory with 2 updates ([#2853](https://github.com/dasch-swiss/dsp-das/issues/2853)) ([5d75e06](https://github.com/dasch-swiss/dsp-das/commit/5d75e06d352f0826e89a95a41865882cbc911381))
* **deps:** bump axios and @openapitools/openapi-generator-cli ([#2829](https://github.com/dasch-swiss/dsp-das/issues/2829)) ([e2633de](https://github.com/dasch-swiss/dsp-das/commit/e2633de794eef918f4c08468081ef8a07497766b))
* **deps:** bump qs, express and @cypress/request ([#2833](https://github.com/dasch-swiss/dsp-das/issues/2833)) ([fcc1465](https://github.com/dasch-swiss/dsp-das/commit/fcc1465c89ff766e062b1f47dab14254c9ed631f))
* **deps:** bump the grafana-deps group with 3 updates ([#2801](https://github.com/dasch-swiss/dsp-das/issues/2801)) ([d538dc3](https://github.com/dasch-swiss/dsp-das/commit/d538dc315ba3b1f168ba93da17f1020ae35923ae))
* **deps:** bump the sentry-deps group across 1 directory with 2 updates ([#2852](https://github.com/dasch-swiss/dsp-das/issues/2852)) ([fed415a](https://github.com/dasch-swiss/dsp-das/commit/fed415a29e9e27af8124605ad8a93ac3b7560933))
* **deps:** bump webpack and @angular-devkit/build-angular ([#2826](https://github.com/dasch-swiss/dsp-das/issues/2826)) ([b4546dc](https://github.com/dasch-swiss/dsp-das/commit/b4546dc83b8b745383549d5a3f820911a2709057))
* update dsp-api to v34.4.1-14-ga737202 ([#2858](https://github.com/dasch-swiss/dsp-das/issues/2858)) ([d53e816](https://github.com/dasch-swiss/dsp-das/commit/d53e81656e00f831260e762640f22fcfe11e6891))
* update OpenAPI spec from remote API ([#2845](https://github.com/dasch-swiss/dsp-das/issues/2845)) ([b897c62](https://github.com/dasch-swiss/dsp-das/commit/b897c62e820a249ec5cf4dcc1b435e7fd33cc93f))


### Documentation

* add value ordering learnings ([#2835](https://github.com/dasch-swiss/dsp-das/issues/2835)) ([8c5d836](https://github.com/dasch-swiss/dsp-das/commit/8c5d83641a04fdf9350f9515280f40573c2e1db5))

## [12.6.1](https://github.com/dasch-swiss/dsp-das/compare/v12.6.0...v12.6.1) (2026-02-17)


### Bug Fixes

* add stroke color to spinner ([#2839](https://github.com/dasch-swiss/dsp-das/issues/2839)) ([ff48a4d](https://github.com/dasch-swiss/dsp-das/commit/ff48a4d7f10b4ddf8513c4e0d96195820124e084))
* footnotes ordering ([#2841](https://github.com/dasch-swiss/dsp-das/issues/2841)) ([70358bc](https://github.com/dasch-swiss/dsp-das/commit/70358bc4a9a877439894e46b64feb057fd9a0c38))

## [12.6.0](https://github.com/dasch-swiss/dsp-das/compare/v12.5.4...v12.6.0) (2026-02-16)


### Enhancements

* add drag and drop to reorder values ([#2838](https://github.com/dasch-swiss/dsp-das/issues/2838)) ([43ccf24](https://github.com/dasch-swiss/dsp-das/commit/43ccf2451c3a1e9013965f7e10999fd38ed999ff))


### Bug Fixes

* allow saving boolean false value in property editor (DEV-5866) ([#2834](https://github.com/dasch-swiss/dsp-das/issues/2834)) ([89dab3c](https://github.com/dasch-swiss/dsp-das/commit/89dab3c6671c248a392e45b20ebae3f8f904a308))
* footnotes are displayed again ([#2837](https://github.com/dasch-swiss/dsp-das/issues/2837)) ([5a93a81](https://github.com/dasch-swiss/dsp-das/commit/5a93a818ad50e5b23e4af31d29ba9d2b47b00f3b))

## [12.5.4](https://github.com/dasch-swiss/dsp-das/compare/v12.5.3...v12.5.4) (2026-02-10)


### Bug Fixes

* infoJson can be id or [@id](https://github.com/id) ([#2830](https://github.com/dasch-swiss/dsp-das/issues/2830)) ([e605972](https://github.com/dasch-swiss/dsp-das/commit/e605972faa5379e3d21d1efaee3a3973df3cf64f))

## [12.5.3](https://github.com/dasch-swiss/dsp-das/compare/v12.5.2...v12.5.3) (2026-02-10)


### Bug Fixes

* add external iiif infojson validation ([#2827](https://github.com/dasch-swiss/dsp-das/issues/2827)) ([9b34a54](https://github.com/dasch-swiss/dsp-das/commit/9b34a545e5f3e6c00d1eb2b215ba555d9dfb75c0))

## [12.5.2](https://github.com/dasch-swiss/dsp-das/compare/v12.5.1...v12.5.2) (2026-02-03)


### Bug Fixes

* prevent list items from reloading after adding a new item ([#2823](https://github.com/dasch-swiss/dsp-das/issues/2823)) ([153fa53](https://github.com/dasch-swiss/dsp-das/commit/153fa533ec0dd796fbf4b2fdad06ca257896842e))


### Maintenances

* remove unused variable ([#2821](https://github.com/dasch-swiss/dsp-das/issues/2821)) ([162ac3b](https://github.com/dasch-swiss/dsp-das/commit/162ac3bdff87633a90677f959f3e9e3180dae3cb))

## [12.5.1](https://github.com/dasch-swiss/dsp-das/compare/v12.5.0...v12.5.1) (2026-01-28)


### Bug Fixes

* ng template error preventing the list from loading ([#2814](https://github.com/dasch-swiss/dsp-das/issues/2814)) ([6ae7bd1](https://github.com/dasch-swiss/dsp-das/commit/6ae7bd11340d6bfc5f0909cfc5079bd9470e78db))
* patch value in formcontrol if there is a value input ([#2818](https://github.com/dasch-swiss/dsp-das/issues/2818)) ([416c9d0](https://github.com/dasch-swiss/dsp-das/commit/416c9d00a597bbbd05d0c2d155d37e933c2daec9))
* reintroduce alphabetical sorting ([#2813](https://github.com/dasch-swiss/dsp-das/issues/2813)) ([69cd715](https://github.com/dasch-swiss/dsp-das/commit/69cd715c17ea1ced1d5de5fbf44f3678ff92c652))
* reintroduce sorting of class labels acc. to language ([#2812](https://github.com/dasch-swiss/dsp-das/issues/2812)) ([4926e25](https://github.com/dasch-swiss/dsp-das/commit/4926e251552d9ec959e1525ba253363d00e9b6c4))
* styling in resource class sidenav ([#2816](https://github.com/dasch-swiss/dsp-das/issues/2816)) ([983f1d8](https://github.com/dasch-swiss/dsp-das/commit/983f1d8276bf676073454a60dadf6d7b017067ed))
* update openapi ([#2819](https://github.com/dasch-swiss/dsp-das/issues/2819)) ([ef31708](https://github.com/dasch-swiss/dsp-das/commit/ef31708502435118b9841ab841526e45cd212c60))
* use standalone and import ([#2815](https://github.com/dasch-swiss/dsp-das/issues/2815)) ([0dbfa35](https://github.com/dasch-swiss/dsp-das/commit/0dbfa351ca528ab59d60083cffe751333c21b0c0))


### Maintenances

* fix and improve Claude Code workflow ([#2817](https://github.com/dasch-swiss/dsp-das/issues/2817)) ([00fd25e](https://github.com/dasch-swiss/dsp-das/commit/00fd25e4c55bfdc5758dad094e766321eb00c638))
* ownership ([#2806](https://github.com/dasch-swiss/dsp-das/issues/2806)) ([46c6640](https://github.com/dasch-swiss/dsp-das/commit/46c6640732ec554d5d85283f535f8ff68684622f))
* revert advanced search code to change git ownership ([#2804](https://github.com/dasch-swiss/dsp-das/issues/2804)) ([cf3484a](https://github.com/dasch-swiss/dsp-das/commit/cf3484af7c75bdc49558fab10fc5d888ee1de20f))
* revert advanced search refactor ([#2808](https://github.com/dasch-swiss/dsp-das/issues/2808)) ([43f50f8](https://github.com/dasch-swiss/dsp-das/commit/43f50f862a6e4b064e64aad0547b59293f9924aa))
* update Anthropic API key ([#2809](https://github.com/dasch-swiss/dsp-das/issues/2809)) ([34cf6c8](https://github.com/dasch-swiss/dsp-das/commit/34cf6c8c8bfb64d96e7198e56ba7ab156d648360))

## [12.5.0](https://github.com/dasch-swiss/dsp-das/compare/v12.4.2...v12.5.0) (2026-01-26)


### Enhancements

* add images for project 084D and 0850 ([#2784](https://github.com/dasch-swiss/dsp-das/issues/2784)) ([c288ce7](https://github.com/dasch-swiss/dsp-das/commit/c288ce74d81b8f5fd55f12b86b7953985a6a15e6))
* add project shortname in front of the result in fulltext search ([#2725](https://github.com/dasch-swiss/dsp-das/issues/2725)) ([c526d01](https://github.com/dasch-swiss/dsp-das/commit/c526d01ebc23fe1e72446cedfe632f67ba69e680))
* call logout method after JWT check fails on backend ([#2786](https://github.com/dasch-swiss/dsp-das/issues/2786)) ([ccd0c90](https://github.com/dasch-swiss/dsp-das/commit/ccd0c90ad06543405480aa418cef761189da8910))
* refactor and improve advanced search layout ([#2797](https://github.com/dasch-swiss/dsp-das/issues/2797)) ([62d37b0](https://github.com/dasch-swiss/dsp-das/commit/62d37b01aa8ed2e220156574f1a5e3a3f8c103eb))
* remove unused global component scss and improve representation file layout ([#2796](https://github.com/dasch-swiss/dsp-das/issues/2796)) ([386b24f](https://github.com/dasch-swiss/dsp-das/commit/386b24faea535c66ead59830b71b6b1ef1bc5ce1))


### Bug Fixes

* translation issues ([#2798](https://github.com/dasch-swiss/dsp-das/issues/2798)) ([ae05e75](https://github.com/dasch-swiss/dsp-das/commit/ae05e758a055f8974bc9837410d337b912c532e9))


### Maintenances

* add project ontologies v3 route  ([#2762](https://github.com/dasch-swiss/dsp-das/issues/2762)) ([23a9003](https://github.com/dasch-swiss/dsp-das/commit/23a900309e2dec92b8b5678fdaece3af22023f70))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.25.2 to 2.27.0 ([#2781](https://github.com/dasch-swiss/dsp-das/issues/2781)) ([807c6c6](https://github.com/dasch-swiss/dsp-das/commit/807c6c68f25a1a4e53320be43f89c75437a267c1))
* **deps-dev:** bump @types/jasmine from 4.6.5 to 4.6.6 in the jasmine-deps group ([#2788](https://github.com/dasch-swiss/dsp-das/issues/2788)) ([d2242b3](https://github.com/dasch-swiss/dsp-das/commit/d2242b3b7f6f1b7d54895dd1e921b96d07c95af9))
* **deps-dev:** bump ng-mocks from 14.14.0 to 14.15.0 ([#2780](https://github.com/dasch-swiss/dsp-das/issues/2780)) ([316c1de](https://github.com/dasch-swiss/dsp-das/commit/316c1de98a1ddd8b25a516628a09ab07b3b08477))
* **deps-dev:** bump the prettier-deps group with 2 updates ([#2787](https://github.com/dasch-swiss/dsp-das/issues/2787)) ([a2a34ec](https://github.com/dasch-swiss/dsp-das/commit/a2a34ec91a839fb825e86ae9dbb663d3e47a42f2))
* **deps:** bump @sentry/angular from 10.32.1 to 10.33.0 in the sentry-deps group ([#2779](https://github.com/dasch-swiss/dsp-das/issues/2779)) ([6a913b5](https://github.com/dasch-swiss/dsp-das/commit/6a913b54134f1bfd0f627c30d4930ab95b5307d0))
* **deps:** bump @sentry/angular from 10.33.0 to 10.35.0 in the sentry-deps group ([#2789](https://github.com/dasch-swiss/dsp-das/issues/2789)) ([814d594](https://github.com/dasch-swiss/dsp-das/commit/814d5946a2a0c99c8547e44372d652e3239069fd))
* **deps:** bump lodash from 4.17.21 to 4.17.23 ([#2793](https://github.com/dasch-swiss/dsp-das/issues/2793)) ([aa5e306](https://github.com/dasch-swiss/dsp-das/commit/aa5e3065cda7245b7051d96cdbaeb4c0b29dc0f5))
* **deps:** bump lodash-es from 4.17.21 to 4.17.23 ([#2792](https://github.com/dasch-swiss/dsp-das/issues/2792)) ([3b21045](https://github.com/dasch-swiss/dsp-das/commit/3b2104587af297c79c94a3d000299bf259f3cd44))
* Optimize bundle size ([#2783](https://github.com/dasch-swiss/dsp-das/issues/2783)) ([3051c41](https://github.com/dasch-swiss/dsp-das/commit/3051c41d267c28c8def766762cb81cb57669e933))
* replace links ([#2795](https://github.com/dasch-swiss/dsp-das/issues/2795)) ([2d5fb7c](https://github.com/dasch-swiss/dsp-das/commit/2d5fb7ce8e4da14552a2211e8b58f166b4663b01))
* revert CI workflows to on-push only ([#2782](https://github.com/dasch-swiss/dsp-das/issues/2782)) ([5949d45](https://github.com/dasch-swiss/dsp-das/commit/5949d4515389269a83cb058d8eeb555ae7dbfb4d))
* skip unnecessary jobs on release PRs ([#2778](https://github.com/dasch-swiss/dsp-das/issues/2778)) ([e632341](https://github.com/dasch-swiss/dsp-das/commit/e63234180d44cffcba9d2b5786fafd52bfd783e9))
* tweak CI workflows ([#2776](https://github.com/dasch-swiss/dsp-das/issues/2776)) ([feac010](https://github.com/dasch-swiss/dsp-das/commit/feac010239799e513e97ff2d4b2c5a056c0533e1))
* update openapi spec ([#2790](https://github.com/dasch-swiss/dsp-das/issues/2790)) ([20d1d4e](https://github.com/dasch-swiss/dsp-das/commit/20d1d4eff3abd8582d1a67e9925c477a5d7a3d39))

## [12.4.2](https://github.com/dasch-swiss/dsp-das/compare/v12.4.1...v12.4.2) (2026-01-12)


### Bug Fixes

* fix delete resource form width ([#2775](https://github.com/dasch-swiss/dsp-das/issues/2775)) ([a55a042](https://github.com/dasch-swiss/dsp-das/commit/a55a042f9cb55fdda8367f266edce8ff07fa4793))
* fix project shortname display on the browser tab ([#2774](https://github.com/dasch-swiss/dsp-das/issues/2774)) ([2be75a0](https://github.com/dasch-swiss/dsp-das/commit/2be75a0a79dcb94167d3b1cf1e70924f1e895651))
* include comments value changes by using the whole groups changes… ([#2770](https://github.com/dasch-swiss/dsp-das/issues/2770)) ([1ea83aa](https://github.com/dasch-swiss/dsp-das/commit/1ea83aa29e3bade840b0e2f4c45a734b21d349f2))
* set geoname value after resolving ([#2771](https://github.com/dasch-swiss/dsp-das/issues/2771)) ([25399e6](https://github.com/dasch-swiss/dsp-das/commit/25399e6acc0ae0f7f40b4ce93595d8c383892110))


### Maintenances

* **deps-dev:** bump autoprefixer from 10.4.22 to 10.4.23 ([#2755](https://github.com/dasch-swiss/dsp-das/issues/2755)) ([0e42759](https://github.com/dasch-swiss/dsp-das/commit/0e427590f94fa3f4dc4333a01930772d9a6d3cbd))
* **deps-dev:** bump the swc-deps group across 1 directory with 2 updates ([#2768](https://github.com/dasch-swiss/dsp-das/issues/2768)) ([c2a4b30](https://github.com/dasch-swiss/dsp-das/commit/c2a4b30ab7102404b4529222f089e6aff4b93cbf))
* **deps:** bump actions/upload-artifact from 5 to 6 ([#2756](https://github.com/dasch-swiss/dsp-das/issues/2756)) ([21805dd](https://github.com/dasch-swiss/dsp-das/commit/21805ddd773257f472f74345129d62485dee5471))
* **deps:** bump node-forge from 1.3.1 to 1.3.3 ([#2761](https://github.com/dasch-swiss/dsp-das/issues/2761)) ([325470f](https://github.com/dasch-swiss/dsp-das/commit/325470fbcdb173e89ab2a98a12ed56dffa57c547))
* **deps:** bump the grafana-deps group with 3 updates ([#2767](https://github.com/dasch-swiss/dsp-das/issues/2767)) ([e1fa0c2](https://github.com/dasch-swiss/dsp-das/commit/e1fa0c2505d5d1f1532267e3239ed1208aa66f0f))
* **deps:** bump the sentry-deps group with 2 updates ([#2754](https://github.com/dasch-swiss/dsp-das/issues/2754)) ([7adca8e](https://github.com/dasch-swiss/dsp-das/commit/7adca8eeede1317467e62e3b9b53921cbcd161aa))
* update dsp-api to v34.1.0-1-g91df139 ([#2772](https://github.com/dasch-swiss/dsp-das/issues/2772)) ([0ef67d8](https://github.com/dasch-swiss/dsp-das/commit/0ef67d8d4dd816a22fc53f4829b62ffc337d5013))

## [12.4.1](https://github.com/dasch-swiss/dsp-das/compare/v12.4.0...v12.4.1) (2025-12-18)


### Bug Fixes

* new image for alice in daschland project ([#2757](https://github.com/dasch-swiss/dsp-das/issues/2757)) ([211e201](https://github.com/dasch-swiss/dsp-das/commit/211e201175e4106c40dbf97c11e3489d2ee2332b))
* translation issue in video player ([#2758](https://github.com/dasch-swiss/dsp-das/issues/2758)) ([625a844](https://github.com/dasch-swiss/dsp-das/commit/625a844dc19087a61618ebaef58f1b61d30da3b5))


### Maintenances

* fix npm error code 135 ([#2765](https://github.com/dasch-swiss/dsp-das/issues/2765)) ([6fd3ad2](https://github.com/dasch-swiss/dsp-das/commit/6fd3ad24dcc5cc4e2445bdda614818922ab48a62))
* remove unused code ([#2766](https://github.com/dasch-swiss/dsp-das/issues/2766)) ([231751e](https://github.com/dasch-swiss/dsp-das/commit/231751e71ab9467fb59f01fb24a656911ce97389))
* skip unnecessary jobs in release PRs ([#2763](https://github.com/dasch-swiss/dsp-das/issues/2763)) ([f020fed](https://github.com/dasch-swiss/dsp-das/commit/f020fede564c90015273e0834751b461660707c8))
* update dsp-api to v34.0.0-4-gf2567e6 ([#2764](https://github.com/dasch-swiss/dsp-das/issues/2764)) ([8aa51a1](https://github.com/dasch-swiss/dsp-das/commit/8aa51a1b82fcdac64bf5357797e9fe3442186c03))


### Tests

* fix randomly failing e2e test ([#2759](https://github.com/dasch-swiss/dsp-das/issues/2759)) ([5551b44](https://github.com/dasch-swiss/dsp-das/commit/5551b44dc7aa8a819cc88253fd8595348cc0bfaa))

## [12.4.0](https://github.com/dasch-swiss/dsp-das/compare/v12.3.0...v12.4.0) (2025-12-15)


### Enhancements

* add download button for data export ([#2705](https://github.com/dasch-swiss/dsp-das/issues/2705)) ([dca56c6](https://github.com/dasch-swiss/dsp-das/commit/dca56c6ad94c0a6580b4b94532aae85b181073e4))


### Bug Fixes

* add dynamic resize for PDF viewer in multiple view ([#2739](https://github.com/dasch-swiss/dsp-das/issues/2739)) ([127f5f4](https://github.com/dasch-swiss/dsp-das/commit/127f5f42bcf5b4ab88ff6c2421613d6ecace32aa))
* cancel button and select all are working in download dialog ([#2745](https://github.com/dasch-swiss/dsp-das/issues/2745)) ([8c7690e](https://github.com/dasch-swiss/dsp-das/commit/8c7690e12602b7761d99473b57359f0f3ae09d5a))
* handle license checkboxes correctly ([#2733](https://github.com/dasch-swiss/dsp-das/issues/2733)) ([da65de1](https://github.com/dasch-swiss/dsp-das/commit/da65de1e75cd1d135ba13cfc0916615aaf35f9aa))
* improve tooltip on erase button when not possible ([#2751](https://github.com/dasch-swiss/dsp-das/issues/2751)) ([23c1a72](https://github.com/dasch-swiss/dsp-das/commit/23c1a72522a514b7f992b18ab4b6e2ecaedf73d7))
* make rich text editor window responsive but fixed width ([#2730](https://github.com/dasch-swiss/dsp-das/issues/2730)) ([14d678d](https://github.com/dasch-swiss/dsp-das/commit/14d678d16ca39ec0720221c9e3e884d02dfb98fa))
* the header titles are now links ([#2750](https://github.com/dasch-swiss/dsp-das/issues/2750)) ([277a042](https://github.com/dasch-swiss/dsp-das/commit/277a04242035f80ca28e9fa0604db35bbf3d9d49))
* update cookie policy style button ([#2735](https://github.com/dasch-swiss/dsp-das/issues/2735)) ([81c449d](https://github.com/dasch-swiss/dsp-das/commit/81c449d7d5e04a34caddca890aae9732b18edcb7))


### Maintenances

* CommonModule cleanup ([#2747](https://github.com/dasch-swiss/dsp-das/issues/2747)) ([4f50a9e](https://github.com/dasch-swiss/dsp-das/commit/4f50a9e264755aa994e653088b408a0bce89afe3))
* **deps-dev:** bump prettier from 3.7.3 to 3.7.4 in the prettier-deps group ([#2726](https://github.com/dasch-swiss/dsp-das/issues/2726)) ([cf53e27](https://github.com/dasch-swiss/dsp-das/commit/cf53e27bd1c8a44d01ec8b10bdd407cb3f6878d4))
* **deps-dev:** bump ts-jest from 29.4.5 to 29.4.6 in the jest-deps group ([#2727](https://github.com/dasch-swiss/dsp-das/issues/2727)) ([f321602](https://github.com/dasch-swiss/dsp-das/commit/f32160259b2d6722580d18525227dfd783b3858f))
* **deps:** bump @sentry/angular from 10.27.0 to 10.29.0 in the sentry-deps group ([#2728](https://github.com/dasch-swiss/dsp-das/issues/2728)) ([c73bdc5](https://github.com/dasch-swiss/dsp-das/commit/c73bdc5cd670008867bd814cfb15bbaaf95f253e))
* make resource editor lib standalone ([#2731](https://github.com/dasch-swiss/dsp-das/issues/2731)) ([3647504](https://github.com/dasch-swiss/dsp-das/commit/3647504637d0641dc479e396a55e7231af20cf1a))
* migrate data browser lib to standalone ([#2736](https://github.com/dasch-swiss/dsp-das/issues/2736)) ([3e88f97](https://github.com/dasch-swiss/dsp-das/commit/3e88f97e0e15fc1a6fbecbe103a02c4eb65ba1d7))
* migrate ngx-translate to standalone ([#2746](https://github.com/dasch-swiss/dsp-das/issues/2746)) ([36f77c9](https://github.com/dasch-swiss/dsp-das/commit/36f77c91885efe166033600de421185bccf53147))
* migrate ontology and list lib to standalone ([#2741](https://github.com/dasch-swiss/dsp-das/issues/2741)) ([9b6fa3f](https://github.com/dasch-swiss/dsp-das/commit/9b6fa3f1c11405637f09fec70dc0f3e116fbee81))
* migrate project library to standalone ([#2740](https://github.com/dasch-swiss/dsp-das/issues/2740)) ([655ffea](https://github.com/dasch-swiss/dsp-das/commit/655ffeade0c8a81c79efd61c921e54503b787176))
* remove standalone in the rest of the app ([#2743](https://github.com/dasch-swiss/dsp-das/issues/2743)) ([2662b5e](https://github.com/dasch-swiss/dsp-das/commit/2662b5e9a8f93ffdd1073ebc694f0986be568725))
* update maximum budget bundle to 9mb ([#2738](https://github.com/dasch-swiss/dsp-das/issues/2738)) ([8411bd4](https://github.com/dasch-swiss/dsp-das/commit/8411bd43a711e2756b7ac67577950813492697ce))
* update openapi ([#2737](https://github.com/dasch-swiss/dsp-das/issues/2737)) ([e5e3811](https://github.com/dasch-swiss/dsp-das/commit/e5e38115f41ec251f23b33a220f9a45cb27bc97d))
* update OpenApi spec to v33.2.0-2-g96cb6a3 ([#2734](https://github.com/dasch-swiss/dsp-das/issues/2734)) ([bd85006](https://github.com/dasch-swiss/dsp-das/commit/bd850064c0d25bfe2b18f44101ab4659cc60867e))


### Documentation

* remove user guide ([#2749](https://github.com/dasch-swiss/dsp-das/issues/2749)) ([df31c61](https://github.com/dasch-swiss/dsp-das/commit/df31c618ee5ddbb438b3c0768362ca65fdb6c257))

## [12.3.0](https://github.com/dasch-swiss/dsp-das/compare/v12.2.3...v12.3.0) (2025-12-08)


### Enhancements

* add images for project 0802, 0854 ([#2729](https://github.com/dasch-swiss/dsp-das/issues/2729)) ([0f2d98d](https://github.com/dasch-swiss/dsp-das/commit/0f2d98db5389afe265c8a12916ffb22b28c3aba6))
* improve tooltip message on resource deletion ([#2711](https://github.com/dasch-swiss/dsp-das/issues/2711)) ([b19d9c7](https://github.com/dasch-swiss/dsp-das/commit/b19d9c7b2b621f4a1293c10297894e25a36c6e56))
* update js lib version from 10.9.0 to 10.9.1 (DEV-5409) ([#2714](https://github.com/dasch-swiss/dsp-das/issues/2714)) ([e966f4b](https://github.com/dasch-swiss/dsp-das/commit/e966f4b1ce20e3fb1727145f161db8837839fe6a))


### Bug Fixes

* add translations for geoname placeholders ([#2710](https://github.com/dasch-swiss/dsp-das/issues/2710)) ([08eb3f3](https://github.com/dasch-swiss/dsp-das/commit/08eb3f3b3fdb3eba7b5c2543385e2a40ed07f978))
* **Link Object:** use limitToProject instead on-site filtering ([#2718](https://github.com/dasch-swiss/dsp-das/issues/2718)) ([825f077](https://github.com/dasch-swiss/dsp-das/commit/825f077cfedffe5830366096d6603121312060e8))
* rename property and class Comment to Description ([#2719](https://github.com/dasch-swiss/dsp-das/issues/2719)) ([ae88ad8](https://github.com/dasch-swiss/dsp-das/commit/ae88ad8ce7716f8c457aa539855a923f352925c3))
* resource links use routerLink for navigation ([#2723](https://github.com/dasch-swiss/dsp-das/issues/2723)) ([356351d](https://github.com/dasch-swiss/dsp-das/commit/356351d21821a86f0988f3bb4f5ea66638225266))


### Maintenances

* **deps-dev:** bump prettier from 3.6.2 to 3.7.3 in the prettier-deps group ([#2707](https://github.com/dasch-swiss/dsp-das/issues/2707)) ([2f9e41a](https://github.com/dasch-swiss/dsp-das/commit/2f9e41a0e2df841cae4870fc0dff85bc907ae730))
* **deps:** bump core-js from 3.46.0 to 3.47.0 ([#2709](https://github.com/dasch-swiss/dsp-das/issues/2709)) ([2d51869](https://github.com/dasch-swiss/dsp-das/commit/2d518694fb0c62a0f87a8553c6ab14cf583a4dcf))
* **deps:** bump express ([#2712](https://github.com/dasch-swiss/dsp-das/issues/2712)) ([75c3514](https://github.com/dasch-swiss/dsp-das/commit/75c3514b72b768db468d77f2491d2f9d9bbc77bf))
* **deps:** bump node-forge from 1.3.1 to 1.3.2 ([#2698](https://github.com/dasch-swiss/dsp-das/issues/2698)) ([90e00b2](https://github.com/dasch-swiss/dsp-das/commit/90e00b278534db540435c4d227585fd24965fd59))
* improve constructor dependency injections ([#2717](https://github.com/dasch-swiss/dsp-das/issues/2717)) ([251e256](https://github.com/dasch-swiss/dsp-das/commit/251e2567dc01b7c7713c3f32c7b13348aba8bf17))
* Make linting a separate action ([#2720](https://github.com/dasch-swiss/dsp-das/issues/2720)) ([349ef43](https://github.com/dasch-swiss/dsp-das/commit/349ef43a794c8aff768a9595e459c0a4eeaf1f04))
* merge resource editor libs together ([#2721](https://github.com/dasch-swiss/dsp-das/issues/2721)) ([67ec897](https://github.com/dasch-swiss/dsp-das/commit/67ec8979eb581e3a1a353a27f2dc6fff01aeca7a))
* remove Pendo Analytics Service ([#2724](https://github.com/dasch-swiss/dsp-das/issues/2724)) ([28150f0](https://github.com/dasch-swiss/dsp-das/commit/28150f06eacdef614d27d6e4b13cfda26958effe))
* remove redundant GH action ([#2722](https://github.com/dasch-swiss/dsp-das/issues/2722)) ([418f309](https://github.com/dasch-swiss/dsp-das/commit/418f309f39ef1f8d2bdcf84df6988aaab94ac17a))
* rewrite JDN calendar libs  ([#2716](https://github.com/dasch-swiss/dsp-das/issues/2716)) ([1dc3c86](https://github.com/dasch-swiss/dsp-das/commit/1dc3c865aa659618519fc08b97592cf2de1081b0))
* update grafana faro to v2 ([#2706](https://github.com/dasch-swiss/dsp-das/issues/2706)) ([aeafd67](https://github.com/dasch-swiss/dsp-das/commit/aeafd6718b8c5f798abc7562ed1f9f27f59e0589))
* update openapi spec to v33.1.1-3-g3039ed2 ([#2715](https://github.com/dasch-swiss/dsp-das/issues/2715)) ([fbe2d31](https://github.com/dasch-swiss/dsp-das/commit/fbe2d317b72283593455d0491adbe6ff310df2d0))

## [12.2.3](https://github.com/dasch-swiss/dsp-das/compare/v12.2.2...v12.2.3) (2025-12-01)


### Bug Fixes

* ckEditor selection works again ([#2701](https://github.com/dasch-swiss/dsp-das/issues/2701)) ([8988e4e](https://github.com/dasch-swiss/dsp-das/commit/8988e4e3b2897042db86239e5eab60969c1549f3))
* clean autocomplete properly while adding user to the project ([#2694](https://github.com/dasch-swiss/dsp-das/issues/2694)) ([c32539a](https://github.com/dasch-swiss/dsp-das/commit/c32539a32f901025ec8a463aca11158172a24bc2))
* disable delete button when item is required ([#2693](https://github.com/dasch-swiss/dsp-das/issues/2693)) ([66f1b68](https://github.com/dasch-swiss/dsp-das/commit/66f1b686f629c8dfb7cecda1574afc26104110dd))
* improve the copyright label visibility in all languages ([#2697](https://github.com/dasch-swiss/dsp-das/issues/2697)) ([2ee879d](https://github.com/dasch-swiss/dsp-das/commit/2ee879d2b0c408b627becb149133085090e099c8))
* project members and admin can create link object in search ([#2695](https://github.com/dasch-swiss/dsp-das/issues/2695)) ([b22f567](https://github.com/dasch-swiss/dsp-das/commit/b22f567b50cf35afdaeef19c50da950620f57e1e))
* request restricted PDF documents correctly ([#2704](https://github.com/dasch-swiss/dsp-das/issues/2704)) ([c1a31d3](https://github.com/dasch-swiss/dsp-das/commit/c1a31d30caccefd8b08448174df545e8c0e07839))
* **Resource Viewer:** display default page for classes w/o resources ([#2703](https://github.com/dasch-swiss/dsp-das/issues/2703)) ([c07c812](https://github.com/dasch-swiss/dsp-das/commit/c07c8123127d018c02c268aafbd678648ee0ae5d))


### Maintenances

* **deps-dev:** bump @swc/core from 1.15.1 to 1.15.2 in the swc-deps group ([#2672](https://github.com/dasch-swiss/dsp-das/issues/2672)) ([006d9f8](https://github.com/dasch-swiss/dsp-das/commit/006d9f8f52f0f59817be74289b1de79960a3c3b6))
* **deps-dev:** bump autoprefixer from 10.4.21 to 10.4.22 ([#2674](https://github.com/dasch-swiss/dsp-das/issues/2674)) ([2bfce09](https://github.com/dasch-swiss/dsp-das/commit/2bfce09676923abdd8ec60c42439748deec3004f))
* **deps:** bump actions/checkout from 5 to 6 ([#2691](https://github.com/dasch-swiss/dsp-das/issues/2691)) ([0e7571c](https://github.com/dasch-swiss/dsp-das/commit/0e7571cd1b453073e738a7f908382022dd96101b))
* **deps:** bump glob and @openapitools/openapi-generator-cli ([#2678](https://github.com/dasch-swiss/dsp-das/issues/2678)) ([51d0606](https://github.com/dasch-swiss/dsp-das/commit/51d0606cd1f9412b9563aed636d653c943b248e3))
* **deps:** bump the sentry-deps group with 2 updates ([#2673](https://github.com/dasch-swiss/dsp-das/issues/2673)) ([7063fbd](https://github.com/dasch-swiss/dsp-das/commit/7063fbda92c92b68ff2dc07280ce519e21bfc6da))
* **deps:** bump vite and @angular-devkit/build-angular ([#2645](https://github.com/dasch-swiss/dsp-das/issues/2645)) ([7220965](https://github.com/dasch-swiss/dsp-das/commit/7220965a39f98de9a7569edccc5b84e84269a81e))
* disable NX console ([#2686](https://github.com/dasch-swiss/dsp-das/issues/2686)) ([4c47191](https://github.com/dasch-swiss/dsp-das/commit/4c47191d2e710fc9eb259c1106e3cb42c2bce390))
* move user-settings, system, common-to-move libs to standalone ([#2699](https://github.com/dasch-swiss/dsp-das/issues/2699)) ([36f3602](https://github.com/dasch-swiss/dsp-das/commit/36f360253052714abe882f2dc2e39c3a8de0bcf3))
* rewrite Claude Code Operating Rules ([#2696](https://github.com/dasch-swiss/dsp-das/issues/2696)) ([95c2263](https://github.com/dasch-swiss/dsp-das/commit/95c22638d4ce2c734c1d6b277dcbf7d3f2f97d1e))
* update dsp-api_spec.yaml ([#2702](https://github.com/dasch-swiss/dsp-das/issues/2702)) ([06b23f5](https://github.com/dasch-swiss/dsp-das/commit/06b23f546f6b0f90b07dcb67dbd8c90f04765301))
* update openApi ([#2700](https://github.com/dasch-swiss/dsp-das/issues/2700)) ([bb1ba4f](https://github.com/dasch-swiss/dsp-das/commit/bb1ba4fd6f10c4832fe5e2b02da9a5fcbbbed19f))


### Tests

* improve testing and testing coverage setup ([#2682](https://github.com/dasch-swiss/dsp-das/issues/2682)) ([ab75119](https://github.com/dasch-swiss/dsp-das/commit/ab75119add7f0c742e138b0f7a79348b1862f5c6))

## [12.2.2](https://github.com/dasch-swiss/dsp-das/compare/v12.2.1...v12.2.2) (2025-11-24)


### Bug Fixes

* add type guards for language-tagged string literals ([#2671](https://github.com/dasch-swiss/dsp-das/issues/2671)) ([b0520fa](https://github.com/dasch-swiss/dsp-das/commit/b0520faadc86f11fc96036e94c18273313a30ceb))
* **ckEditor:** fix project cross-linking validation  ([#2668](https://github.com/dasch-swiss/dsp-das/issues/2668)) ([c113445](https://github.com/dasch-swiss/dsp-das/commit/c113445c3878c15077f9781c943c2170ea8f1f68))
* not matching password and its confirmation make the form fail ([#2653](https://github.com/dasch-swiss/dsp-das/issues/2653)) ([ea35814](https://github.com/dasch-swiss/dsp-das/commit/ea358146a383cc403822d4aefde558dce8f5ee4d))
* **Project Settings:** prevent project admin to edit user or change password ([#2685](https://github.com/dasch-swiss/dsp-das/issues/2685)) ([0bfff35](https://github.com/dasch-swiss/dsp-das/commit/0bfff3514079a0005afd4311c50d9d14e5e7b973))
* search results take the full screen height ([#2659](https://github.com/dasch-swiss/dsp-das/issues/2659)) ([ae4b6db](https://github.com/dasch-swiss/dsp-das/commit/ae4b6db9c6e7d37fd372848565584a1c4f647cef))
* the save button value updates visibility on control state change ([#2664](https://github.com/dasch-swiss/dsp-das/issues/2664)) ([9b84418](https://github.com/dasch-swiss/dsp-das/commit/9b844181c74cc21b73df61a183f596dcf712ca83))
* unsubscribe and not request inexisting ontologies ([#2680](https://github.com/dasch-swiss/dsp-das/issues/2680)) ([7f444e1](https://github.com/dasch-swiss/dsp-das/commit/7f444e10f76219dbfae97eec472b364568b6470e))
* **Video Viewer:** align annotation icon ([#2689](https://github.com/dasch-swiss/dsp-das/issues/2689)) ([2022ec6](https://github.com/dasch-swiss/dsp-das/commit/2022ec6a9cf3c4e743a745f2ec7f3915ca71e174))


### Maintenances

* improve login flow ([#2670](https://github.com/dasch-swiss/dsp-das/issues/2670)) ([8d48adb](https://github.com/dasch-swiss/dsp-das/commit/8d48adb3f61d84f3f3cc137c90d634d6f9c4ba6f))
* Improve translations (DEV-4899) ([#2683](https://github.com/dasch-swiss/dsp-das/issues/2683)) ([1d11b53](https://github.com/dasch-swiss/dsp-das/commit/1d11b534075c9aadce70ba12923326a66bd7a05e))
* update openApi spec ([#2688](https://github.com/dasch-swiss/dsp-das/issues/2688)) ([9b1cb90](https://github.com/dasch-swiss/dsp-das/commit/9b1cb90710ee4a64fb3069da1103e8e22cd885d5))

## [12.2.1](https://github.com/dasch-swiss/dsp-das/compare/v12.2.0...v12.2.1) (2025-11-17)


### Bug Fixes

* adapt to new StringLiteralV2 typing ([#2675](https://github.com/dasch-swiss/dsp-das/issues/2675)) ([42b80de](https://github.com/dasch-swiss/dsp-das/commit/42b80deb9c21c4f01e60b17ab2a0a54612ed0308))
* add missing translation in resource editor ([#2656](https://github.com/dasch-swiss/dsp-das/issues/2656)) ([bfeae68](https://github.com/dasch-swiss/dsp-das/commit/bfeae68d5c5d2ec25ceefd372ee164bbfd00f611))
* change detection issues (DEV-5448) ([#2660](https://github.com/dasch-swiss/dsp-das/issues/2660)) ([ce570d9](https://github.com/dasch-swiss/dsp-das/commit/ce570d9717041ca7a54bf469240847afdcdc733d))
* do not display create copyright holder dialog unexpectedly  ([#2661](https://github.com/dasch-swiss/dsp-das/issues/2661)) ([b93a787](https://github.com/dasch-swiss/dsp-das/commit/b93a787065f77611b6f64ab0d01d0d7f4f7dae93))
* pass project param for limiting to project ([#2658](https://github.com/dasch-swiss/dsp-das/issues/2658)) ([a4eb488](https://github.com/dasch-swiss/dsp-das/commit/a4eb488c77a5f1f35d6e08e5ceb360a8bf3a6c04))
* property value action buttons has a fixed value ([#2665](https://github.com/dasch-swiss/dsp-das/issues/2665)) ([8f320c0](https://github.com/dasch-swiss/dsp-das/commit/8f320c09f6a3635329161df2494c04caaa10ca10))
* route to nav (DEV-5595) ([#2657](https://github.com/dasch-swiss/dsp-das/issues/2657)) ([e237332](https://github.com/dasch-swiss/dsp-das/commit/e237332b8ebfc96657d8697f916d8ed6d18b1a62))
* standoff links resource viewer opens with the right resource ([#2662](https://github.com/dasch-swiss/dsp-das/issues/2662)) ([374002a](https://github.com/dasch-swiss/dsp-das/commit/374002a5989112e45ecd66f3eccfdbd588e9dd3b))
* user project counts is fixed in system admin ([#2663](https://github.com/dasch-swiss/dsp-das/issues/2663)) ([94ee272](https://github.com/dasch-swiss/dsp-das/commit/94ee272654ee649afb3b6a93d7607dfb020249e7))


### Maintenances

* **Claude Code:** update testing instructions ([#2667](https://github.com/dasch-swiss/dsp-das/issues/2667)) ([d5dc6d1](https://github.com/dasch-swiss/dsp-das/commit/d5dc6d1001ac46be8461f9b94581d1c5cc5cec33))
* **deps-dev:** bump @swc/core from 1.14.0 to 1.15.1 in the swc-deps group ([#2649](https://github.com/dasch-swiss/dsp-das/issues/2649)) ([2d9ca8e](https://github.com/dasch-swiss/dsp-das/commit/2d9ca8ee121cefa0c99c5f5d18cbc369a999cec2))
* **deps:** bump the sentry-deps group with 2 updates ([#2650](https://github.com/dasch-swiss/dsp-das/issues/2650)) ([669e8f0](https://github.com/dasch-swiss/dsp-das/commit/669e8f046e8e53d17a6764f57bb6e0b5f0f32538))
* do not comment about squash in claude reviews ([#2654](https://github.com/dasch-swiss/dsp-das/issues/2654)) ([dad4345](https://github.com/dasch-swiss/dsp-das/commit/dad434519b1c2c059a7dbf347a68356d9cc48df2))
* make ui/string-literals lib standalone ([#2640](https://github.com/dasch-swiss/dsp-das/issues/2640)) ([3fcce8d](https://github.com/dasch-swiss/dsp-das/commit/3fcce8d9537af016b1bd0b0c00457c13fa022174))
* remove unused blank lines ([#2655](https://github.com/dasch-swiss/dsp-das/issues/2655)) ([a406ea5](https://github.com/dasch-swiss/dsp-das/commit/a406ea51386e7526d8b68ff9e1fe860bfe45872c))
* update dsp api spec to v32.7.0-5-ge0abdce ([#2666](https://github.com/dasch-swiss/dsp-das/issues/2666)) ([82f84f4](https://github.com/dasch-swiss/dsp-das/commit/82f84f462778c49a3351a35bc38f914ec2bd0659))
* update openApi spec ([#2676](https://github.com/dasch-swiss/dsp-das/issues/2676)) ([1d805ea](https://github.com/dasch-swiss/dsp-das/commit/1d805ea3a245a2a50e01fa7b98f34774d7ef9d0c))


### Tests

* improve testing resource editing ([#2651](https://github.com/dasch-swiss/dsp-das/issues/2651)) ([9a5c68e](https://github.com/dasch-swiss/dsp-das/commit/9a5c68e583be0237e7301b70f0186d4fcc9bd45b))

## [12.2.0](https://github.com/dasch-swiss/dsp-das/compare/v12.1.3...v12.2.0) (2025-11-10)


### Enhancements

* add project image for 0108 ([#2630](https://github.com/dasch-swiss/dsp-das/issues/2630)) ([750e26c](https://github.com/dasch-swiss/dsp-das/commit/750e26c91dc5ac72b5dfd8faa63e71fd62de962e))


### Bug Fixes

* add missing translations ([#2631](https://github.com/dasch-swiss/dsp-das/issues/2631)) ([a6c008b](https://github.com/dasch-swiss/dsp-das/commit/a6c008b89968fde523568e308cded86abf0db551))
* **Cross-Linking Projects:** fix disabled button appearance ([#2639](https://github.com/dasch-swiss/dsp-das/issues/2639)) ([675ae89](https://github.com/dasch-swiss/dsp-das/commit/675ae896e0fe61f04d0373dc770b9c5868b77e7c))
* disable Faro tracking in configuration files ([#2622](https://github.com/dasch-swiss/dsp-das/issues/2622)) ([31b7692](https://github.com/dasch-swiss/dsp-das/commit/31b7692ac3788ddb0ea9cf7871aaf21b115b03b7))
* erase button is not shown if user is not project admin ([#2647](https://github.com/dasch-swiss/dsp-das/issues/2647)) ([ad020d8](https://github.com/dasch-swiss/dsp-das/commit/ad020d81ae2c6be5cf72d40740a972ef2dc459d1))
* prevent cross-linking in rich text editor ([#2629](https://github.com/dasch-swiss/dsp-das/issues/2629)) ([24f9197](https://github.com/dasch-swiss/dsp-das/commit/24f919717124a3ced889ef4b7ff515f2c619abc7))
* trace header cors urls are now regexp ([#2632](https://github.com/dasch-swiss/dsp-das/issues/2632)) ([cdcb2fc](https://github.com/dasch-swiss/dsp-das/commit/cdcb2fc1793e5b6b37c612732a7bce03b11cbc99))


### Maintenances

* add a project guard in project view ([#2637](https://github.com/dasch-swiss/dsp-das/issues/2637)) ([7b79f92](https://github.com/dasch-swiss/dsp-das/commit/7b79f92a04351b56c96d434e93639c7d93debf1b))
* add faro tracing cors urls whitelist ([#2628](https://github.com/dasch-swiss/dsp-das/issues/2628)) ([1e900e7](https://github.com/dasch-swiss/dsp-das/commit/1e900e72d743dc7d4c0f00871b12f8b6ac8f120b))
* **deps:** bump actions/checkout from 3 to 5 ([#2626](https://github.com/dasch-swiss/dsp-das/issues/2626)) ([8c4f147](https://github.com/dasch-swiss/dsp-das/commit/8c4f1470c2c62edbf3b35db18e8bd1feaab76ba9))
* **deps:** bump actions/upload-artifact from 4 to 5 ([#2627](https://github.com/dasch-swiss/dsp-das/issues/2627)) ([269cbf4](https://github.com/dasch-swiss/dsp-das/commit/269cbf48dbfdb10b402ad2c874c74c59c0d7ea8f))
* **deps:** bump github/codeql-action from 3 to 4 ([#2625](https://github.com/dasch-swiss/dsp-das/issues/2625)) ([ca1beb6](https://github.com/dasch-swiss/dsp-das/commit/ca1beb6dda0711d083df52fca7f674a04dd400f1))
* Improve review instructions in claude.yml ([#2646](https://github.com/dasch-swiss/dsp-das/issues/2646)) ([780ae89](https://github.com/dasch-swiss/dsp-das/commit/780ae89dabaa8873011c8b7b21c926f513a3bde9))
* migrate help page components to standalone ([#2642](https://github.com/dasch-swiss/dsp-das/issues/2642)) ([bd93cc5](https://github.com/dasch-swiss/dsp-das/commit/bd93cc5b8b20308f6014bd0e62bcc248183db85f))
* migrate ui/date-picker components to standalone ([#2641](https://github.com/dasch-swiss/dsp-das/issues/2641)) ([d00669d](https://github.com/dasch-swiss/dsp-das/commit/d00669d7dff13d6405075007ab45a2df3a85d322))
* migrate ui/progress-indicators to standalone ([#2621](https://github.com/dasch-swiss/dsp-das/issues/2621)) ([44a44c8](https://github.com/dasch-swiss/dsp-das/commit/44a44c8cc9f2b777854aa9cd0644089f3c660a55))
* post-upgrade release-please fix ([#2624](https://github.com/dasch-swiss/dsp-das/issues/2624)) ([6e761f0](https://github.com/dasch-swiss/dsp-das/commit/6e761f0d296cb449fad1d794b2a14fed227707b1))
* remove copyright header ([#2634](https://github.com/dasch-swiss/dsp-das/issues/2634)) ([8c23908](https://github.com/dasch-swiss/dsp-das/commit/8c23908c75a179ad88b658d92c6cfcbff46bf21d))
* split resource-toolbar into multiple comprehensive components ([#2644](https://github.com/dasch-swiss/dsp-das/issues/2644)) ([bdf063e](https://github.com/dasch-swiss/dsp-das/commit/bdf063e43ff46631014baa3ab1b24b5c21c09598))
* update Claude Code instructions ([#2635](https://github.com/dasch-swiss/dsp-das/issues/2635)) ([cfa5f10](https://github.com/dasch-swiss/dsp-das/commit/cfa5f105f552d5e8398af495a4d121086c4e1e09))
* update dsp-api routes to v32.6.0-7-gc68cb83 ([#2638](https://github.com/dasch-swiss/dsp-das/issues/2638)) ([8477082](https://github.com/dasch-swiss/dsp-das/commit/84770821eeb5682ed919418a8946159ad9b099ee))
* update openAPI spec ([#2648](https://github.com/dasch-swiss/dsp-das/issues/2648)) ([ad301ff](https://github.com/dasch-swiss/dsp-das/commit/ad301ffb712b13bade601472dbe14d389ab277d3))
* update README ([#2636](https://github.com/dasch-swiss/dsp-das/issues/2636)) ([ffcffb7](https://github.com/dasch-swiss/dsp-das/commit/ffcffb7d741a58db2f628e30eb0e79b3dbfcf46a))
* upgrade Release Please to v4 ([#2619](https://github.com/dasch-swiss/dsp-das/issues/2619)) ([af3b78c](https://github.com/dasch-swiss/dsp-das/commit/af3b78cdfc063d7de9d9d44c46269f1a8880096b))

## [12.1.3](https://github.com/dasch-swiss/dsp-das/compare/v12.1.2...v12.1.3) (2025-11-03)


### Bug Fixes

* setup pendo again ([#2620](https://github.com/dasch-swiss/dsp-das/issues/2620)) ([1ab353b](https://github.com/dasch-swiss/dsp-das/commit/1ab353ba1c0dfa7db3aa111def95f04742522286))


### Maintenances

* **deps-dev:** bump @swc/core from 1.13.5 to 1.14.0 in the swc-deps group ([#2618](https://github.com/dasch-swiss/dsp-das/issues/2618)) ([bf6620b](https://github.com/dasch-swiss/dsp-das/commit/bf6620bccec1a01d06c3d9f162b95c47c0a685e3))
* **deps-dev:** bump ng-mocks from 14.13.5 to 14.14.0 ([#2597](https://github.com/dasch-swiss/dsp-das/issues/2597)) ([7c1684c](https://github.com/dasch-swiss/dsp-das/commit/7c1684cde9a59af0fe7de856c588497a7b891ff7))
* **deps:** bump actions/setup-node from 3 to 6 ([#2616](https://github.com/dasch-swiss/dsp-das/issues/2616)) ([39b06ff](https://github.com/dasch-swiss/dsp-das/commit/39b06ffdc590a74059be160b8de6a66eb3cff3cf))
* **deps:** bump actions/setup-python from 4 to 6 ([#2615](https://github.com/dasch-swiss/dsp-das/issues/2615)) ([2bb14ec](https://github.com/dasch-swiss/dsp-das/commit/2bb14ecd3e97e85b9dd9e60dfbba1435247b3e74))
* **deps:** bump docker/login-action from 2 to 3 ([#2614](https://github.com/dasch-swiss/dsp-das/issues/2614)) ([17c07e5](https://github.com/dasch-swiss/dsp-das/commit/17c07e5f15d4c5ea95eedf7b968590791838318d))
* **deps:** bump docker/setup-buildx-action from 2 to 3 ([#2617](https://github.com/dasch-swiss/dsp-das/issues/2617)) ([5546a1e](https://github.com/dasch-swiss/dsp-das/commit/5546a1eb0f5a355ef52eebb55bd4064c6d7ae15a))
* **deps:** bump the sentry-deps group with 2 updates ([#2595](https://github.com/dasch-swiss/dsp-das/issues/2595)) ([b6e307e](https://github.com/dasch-swiss/dsp-das/commit/b6e307eb5fda6688325463430153304e2a3d450b))
* disable automatic Claude Code reviews ([#2609](https://github.com/dasch-swiss/dsp-das/issues/2609)) ([4b154da](https://github.com/dasch-swiss/dsp-das/commit/4b154da7922a066f4931302c277bb954923eb3c7))
* improve Dependabot rules ([#2611](https://github.com/dasch-swiss/dsp-das/issues/2611)) ([82de198](https://github.com/dasch-swiss/dsp-das/commit/82de19882940a2d33c46f080c00778f7312c1652))
* improve login and auto login process ([#2604](https://github.com/dasch-swiss/dsp-das/issues/2604)) ([b189b8a](https://github.com/dasch-swiss/dsp-das/commit/b189b8a476729b59d8f078b0d3166725c0b34a88))
* make UI lib standalone ([#2612](https://github.com/dasch-swiss/dsp-das/issues/2612)) ([c4e2309](https://github.com/dasch-swiss/dsp-das/commit/c4e2309a14cab403204b7cf7974b98797a161529))
* **observability:** Set up Grafana Faro ([#2588](https://github.com/dasch-swiss/dsp-das/issues/2588)) ([f614399](https://github.com/dasch-swiss/dsp-das/commit/f614399e97160dba24bdaedbbfd33e309cededc5))

## [12.1.2](https://github.com/dasch-swiss/dsp-das/compare/v12.1.1...v12.1.2) (2025-10-29)


### Bug Fixes

* add missing translations ([#2607](https://github.com/dasch-swiss/dsp-das/issues/2607)) ([152689f](https://github.com/dasch-swiss/dsp-das/commit/152689f8d5f53a0e41ebe7e1ad5b4f033babca02))
* disable hint in authorship ([#2606](https://github.com/dasch-swiss/dsp-das/issues/2606)) ([2489812](https://github.com/dasch-swiss/dsp-das/commit/2489812693adc44d83a48172eb67c08a18f6cfb8))

## [12.1.1](https://github.com/dasch-swiss/dsp-das/compare/v12.1.0...v12.1.1) (2025-10-28)


### Bug Fixes

* add missing translations ([#2601](https://github.com/dasch-swiss/dsp-das/issues/2601)) ([eadfc53](https://github.com/dasch-swiss/dsp-das/commit/eadfc53e117fa4399767bf6e4717bf21fbd2ca35))
* **FulltextSearch:** disallow linking resources from different projects ([#2598](https://github.com/dasch-swiss/dsp-das/issues/2598)) ([0610242](https://github.com/dasch-swiss/dsp-das/commit/0610242815678255b474bf400279819c6f8cb4fc))
* **LinkValue:** limit to searching for only current project resources ([#2602](https://github.com/dasch-swiss/dsp-das/issues/2602)) ([f9878f1](https://github.com/dasch-swiss/dsp-das/commit/f9878f1bbe9ca83328c6ee1a8e1cb971b3ed467a))
* translate resource class name ([#2600](https://github.com/dasch-swiss/dsp-das/issues/2600)) ([646206e](https://github.com/dasch-swiss/dsp-das/commit/646206e0409b7539e2b7d3d4dee7837f23d79996))


### Maintenances

* add Claude Code GitHub Workflow ([#2603](https://github.com/dasch-swiss/dsp-das/issues/2603)) ([4ae40c9](https://github.com/dasch-swiss/dsp-das/commit/4ae40c99bd8170c8628699258329444574fabb19))
* remove unused console log ([#2605](https://github.com/dasch-swiss/dsp-das/issues/2605)) ([a130e72](https://github.com/dasch-swiss/dsp-das/commit/a130e722e93a31fa8ccdd7cda9dde93e951f4b18))

## [12.1.0](https://github.com/dasch-swiss/dsp-das/compare/v12.0.1...v12.1.0) (2025-10-27)


### Enhancements

* translate the whole website ([#2590](https://github.com/dasch-swiss/dsp-das/issues/2590)) ([fd0696a](https://github.com/dasch-swiss/dsp-das/commit/fd0696a2243fda3cd9ba62a51a0fa207bef52862))


### Bug Fixes

* a project member can create link objects ([#2591](https://github.com/dasch-swiss/dsp-das/issues/2591)) ([1ae59a7](https://github.com/dasch-swiss/dsp-das/commit/1ae59a75365d729b2499fc4298126cd8dcbba800))
* remove unused communication service ([#2589](https://github.com/dasch-swiss/dsp-das/issues/2589)) ([90fa9cb](https://github.com/dasch-swiss/dsp-das/commit/90fa9cb6b34f387cce0270f5b5f1f45a8122411c))
* resource class description is translated ([#2592](https://github.com/dasch-swiss/dsp-das/issues/2592)) ([30e9eb8](https://github.com/dasch-swiss/dsp-das/commit/30e9eb8b25dafac45d331ea21ce461984c42ebe3))


### Maintenances

* **deps-dev:** bump @cypress/code-coverage from 3.14.6 to 3.14.7 in the test-coverage-deps group ([#2574](https://github.com/dasch-swiss/dsp-das/issues/2574)) ([342ef3c](https://github.com/dasch-swiss/dsp-das/commit/342ef3ca193b37d63f5f0cdc5cac6649e13fb482))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.24.0 to 2.25.0 ([#2586](https://github.com/dasch-swiss/dsp-das/issues/2586)) ([a1d7d5b](https://github.com/dasch-swiss/dsp-das/commit/a1d7d5bef1abc1167b48d41b22ae98beb45e3c35))
* **deps-dev:** bump @types/node from 22.18.8 to 22.18.10 in the types-deps group ([#2573](https://github.com/dasch-swiss/dsp-das/issues/2573)) ([afaa60d](https://github.com/dasch-swiss/dsp-das/commit/afaa60db0a723659f4258bcb284476531695ecc3))
* **deps-dev:** bump the jest-jasmine-deps group across 1 directory with 2 updates ([#2585](https://github.com/dasch-swiss/dsp-das/issues/2585)) ([eb1dce7](https://github.com/dasch-swiss/dsp-das/commit/eb1dce72e23df5912a37cd0af3763ef48835329a))
* **deps:** bump core-js from 3.45.1 to 3.46.0 ([#2576](https://github.com/dasch-swiss/dsp-das/issues/2576)) ([2c4f25e](https://github.com/dasch-swiss/dsp-das/commit/2c4f25e968638ee4aa45767895807e5df9e120a5))
* **deps:** bump the sentry-deps group with 2 updates ([#2572](https://github.com/dasch-swiss/dsp-das/issues/2572)) ([8f4b330](https://github.com/dasch-swiss/dsp-das/commit/8f4b330ca75554d9d4d194ee74905ead20295cae))
* enable unit test coverage ([#2587](https://github.com/dasch-swiss/dsp-das/issues/2587)) ([84448da](https://github.com/dasch-swiss/dsp-das/commit/84448da396a6535e7bed3fbb667faebeb2544734))

## [12.0.1](https://github.com/dasch-swiss/dsp-das/compare/v12.0.0...v12.0.1) (2025-10-20)


### Bug Fixes

* **Advanced Search:** fix search after navigating through the header (DEV-5519) ([#2583](https://github.com/dasch-swiss/dsp-das/issues/2583)) ([aea6d91](https://github.com/dasch-swiss/dsp-das/commit/aea6d91e1b22e7a1fb290e6a0ef8126f8f94518c))


### Maintenances

* bump mkdocs to v1.6.1 and mkdocs-include-markdown-plugin to v7… ([#2578](https://github.com/dasch-swiss/dsp-das/issues/2578)) ([d88600b](https://github.com/dasch-swiss/dsp-das/commit/d88600b5ffa1b8d4b28aeeafaa9a47cc8170a81d))
* update OpenApi specification to v32.4.0-9-g0217ee4 ([#2582](https://github.com/dasch-swiss/dsp-das/issues/2582)) ([8115908](https://github.com/dasch-swiss/dsp-das/commit/8115908a4032d6c1b257011665c04636d3365227))


### Documentation

* remove contribution ([#2579](https://github.com/dasch-swiss/dsp-das/issues/2579)) ([84d5e2a](https://github.com/dasch-swiss/dsp-das/commit/84d5e2ab02d684efd6e5749f42e760599dff8b61))

## [12.0.0](https://github.com/dasch-swiss/dsp-das/compare/v11.47.2...v12.0.0) (2025-10-13)


### ⚠ BREAKING CHANGES

* implement new design with tabs and better navigation ([#2536](https://github.com/dasch-swiss/dsp-das/issues/2536))

### Enhancements

* add a resource explorer dialog ([#2549](https://github.com/dasch-swiss/dsp-das/issues/2549)) ([b995913](https://github.com/dasch-swiss/dsp-das/commit/b9959134fd58dbde7bffabf5e213c0a7c6504f43))
* implement new design with tabs and better navigation ([#2536](https://github.com/dasch-swiss/dsp-das/issues/2536)) ([dd8dc43](https://github.com/dasch-swiss/dsp-das/commit/dd8dc436ee1f570818b5542d95b1922b8f3ef386))


### Bug Fixes

* add missing margins to some dialogs ([#2567](https://github.com/dasch-swiss/dsp-das/issues/2567)) ([f1673bb](https://github.com/dasch-swiss/dsp-das/commit/f1673bb591914912297262b7791cf3a8b1c941f9))
* color picker is clipped by parents (DEV-5464) ([#2554](https://github.com/dasch-swiss/dsp-das/issues/2554)) ([f0e22ff](https://github.com/dasch-swiss/dsp-das/commit/f0e22ff6d38dc99e485d38a32e4e7ae15cbc8434))
* resource tabs do not display a Y-axis scrollbar ([#2569](https://github.com/dasch-swiss/dsp-das/issues/2569)) ([561998f](https://github.com/dasch-swiss/dsp-das/commit/561998fcfe533fd7a4bdeb450a31dd7ddbea96d2))


### Maintenances

* **deps-dev:** bump @swc-node/register from 1.9.2 to 1.11.1 ([#2559](https://github.com/dasch-swiss/dsp-das/issues/2559)) ([7fd9c68](https://github.com/dasch-swiss/dsp-das/commit/7fd9c6880f6cddd80350febb4b05d76f5134c5d5))
* **deps-dev:** bump @swc/core from 1.13.3 to 1.13.5 ([#2558](https://github.com/dasch-swiss/dsp-das/issues/2558)) ([bbc551e](https://github.com/dasch-swiss/dsp-das/commit/bbc551efcde4f7d0783fef97faeee1f3b44adfc5))
* **deps-dev:** bump ng-packagr from 20.2.0 to 20.3.0 ([#2560](https://github.com/dasch-swiss/dsp-das/issues/2560)) ([b483e3f](https://github.com/dasch-swiss/dsp-das/commit/b483e3f562b487d0cf2cf6d07e1e4defc130a503))
* **deps:** bump @sentry/angular from 10.17.0 to 10.18.0 in the sentry-deps group ([#2556](https://github.com/dasch-swiss/dsp-das/issues/2556)) ([40364ea](https://github.com/dasch-swiss/dsp-das/commit/40364eaa81a71739e4262a475164033e7c6c16e7))
* fix vulnerable dependencies ([#2565](https://github.com/dasch-swiss/dsp-das/issues/2565)) ([7f0d461](https://github.com/dasch-swiss/dsp-das/commit/7f0d461108998cfc581e046f279021c38a7dbe9b))
* make all the DI parameters in constructor readonly and prefix private with _ ([#2568](https://github.com/dasch-swiss/dsp-das/issues/2568)) ([07ada8c](https://github.com/dasch-swiss/dsp-das/commit/07ada8cb84d538f83746bd0128709e4a3e0fc0e6))
* post Angular upgrades cleanup (DEV-5459) ([#2547](https://github.com/dasch-swiss/dsp-das/issues/2547)) ([2e2ea1a](https://github.com/dasch-swiss/dsp-das/commit/2e2ea1a9d4de343c04f84c90c29ff928adbaad38))
* remove Karma completely (DEV-5472) ([#2561](https://github.com/dasch-swiss/dsp-das/issues/2561)) ([06915d9](https://github.com/dasch-swiss/dsp-das/commit/06915d915495ff44eee9b06e7ae2f03a204b1632))
* remove nx-cloud (DEV-5485) ([#2562](https://github.com/dasch-swiss/dsp-das/issues/2562)) ([6f27247](https://github.com/dasch-swiss/dsp-das/commit/6f2724712ca0ec59bc9eb79439ce55ae39fd7746))
* skip e2e tests that should be run manually ([#2577](https://github.com/dasch-swiss/dsp-das/issues/2577)) ([ddd6f64](https://github.com/dasch-swiss/dsp-das/commit/ddd6f641619bc2772b7ecd9e8e8bc00154c2293c))
* update API v2.1.21 spec ([#2566](https://github.com/dasch-swiss/dsp-das/issues/2566)) ([1aede73](https://github.com/dasch-swiss/dsp-das/commit/1aede73c9c31576b3ce54ac6aea75f161b52c22c))
* upgrade OpenApi routes v2.1.21 ([#2571](https://github.com/dasch-swiss/dsp-das/issues/2571)) ([e885d24](https://github.com/dasch-swiss/dsp-das/commit/e885d249534547ebeccb7373eac2eea0e6869b46))

## [11.47.2](https://github.com/dasch-swiss/dsp-das/compare/v11.47.1...v11.47.2) (2025-10-07)


### Bug Fixes

* display menu when user can edit (DEV-5468) ([#2552](https://github.com/dasch-swiss/dsp-das/issues/2552)) ([488768a](https://github.com/dasch-swiss/dsp-das/commit/488768aacdbe1a71268b0dbd159f6ef20d7d0543))

## [11.47.1](https://github.com/dasch-swiss/dsp-das/compare/v11.47.0...v11.47.1) (2025-10-07)


### Bug Fixes

* do not subscribe to currentproject$ (DEV-5432) ([#2548](https://github.com/dasch-swiss/dsp-das/issues/2548)) ([78fde00](https://github.com/dasch-swiss/dsp-das/commit/78fde0076c2c9a28daf386cd084019c107d8efbc))
* reintroduce edit label for pages (DEV-5468) ([#2550](https://github.com/dasch-swiss/dsp-das/issues/2550)) ([d2fc4d2](https://github.com/dasch-swiss/dsp-das/commit/d2fc4d23b6da56d3d40e4d3708aa864ab901126b))

## [11.47.0](https://github.com/dasch-swiss/dsp-das/compare/v11.46.0...v11.47.0) (2025-10-06)


### Enhancements

* persist user preference for showing all comments ([#2546](https://github.com/dasch-swiss/dsp-das/issues/2546)) ([e26a77b](https://github.com/dasch-swiss/dsp-das/commit/e26a77bb6f5a7bf52773a175900932a033b1833e))
* show all properties it should remember the choice of user ([#2544](https://github.com/dasch-swiss/dsp-das/issues/2544)) ([6136e47](https://github.com/dasch-swiss/dsp-das/commit/6136e47545f003e4b276d12302434a83f881d3b9))


### Bug Fixes

* reintroduce edit toolbar and remove duplicated header (DEV-5453) ([#2545](https://github.com/dasch-swiss/dsp-das/issues/2545)) ([9f69542](https://github.com/dasch-swiss/dsp-das/commit/9f69542deed414c214ff32c546fd717ad8d30bc9))


### Maintenances

* **Angular:** Upgrade NX to v21.5.1 and Angular to v20.2.4 ([#2541](https://github.com/dasch-swiss/dsp-das/issues/2541)) ([b976abd](https://github.com/dasch-swiss/dsp-das/commit/b976abd94ca8c8657108e3dad8da3b30be769d35))
* disable Nx Cloud ([#2542](https://github.com/dasch-swiss/dsp-das/issues/2542)) ([e52775b](https://github.com/dasch-swiss/dsp-das/commit/e52775bc6206c6352c221413eb311dd15bae1449))

## [11.46.0](https://github.com/dasch-swiss/dsp-das/compare/v11.45.1...v11.46.0) (2025-09-29)


### Enhancements

* reintroduce backdrop color (DEV-5431) ([#2531](https://github.com/dasch-swiss/dsp-das/issues/2531)) ([90f0709](https://github.com/dasch-swiss/dsp-das/commit/90f0709f70e1f721148564723255cec137d7a624))
* switch to v2-resources-candelete route (DEV-5410) ([#2532](https://github.com/dasch-swiss/dsp-das/issues/2532)) ([0cba603](https://github.com/dasch-swiss/dsp-das/commit/0cba603b26cbc5a1a26459389785cfe593b2fa5a))


### Bug Fixes

* remove async validation for username and email in user form ([#2537](https://github.com/dasch-swiss/dsp-das/issues/2537)) ([5273685](https://github.com/dasch-swiss/dsp-das/commit/52736850551a62d836bf3da6a79345490e378a79))
* set whole sub toolbar conditionally (DEV-5430) ([#2530](https://github.com/dasch-swiss/dsp-das/issues/2530)) ([3a7771e](https://github.com/dasch-swiss/dsp-das/commit/3a7771e329a6d28b45b8d10f626706042e74285c))


### Maintenances

* **Angular:** Upgrade NX to v20.5.0 and Angular to v19.2.9 (DEV-5439) ([#2533](https://github.com/dasch-swiss/dsp-das/issues/2533)) ([2f4f8dd](https://github.com/dasch-swiss/dsp-das/commit/2f4f8dd101e91bfcd54de5484e3c67d43c016123))
* **Saas Dart:** Migrate imports and global built-in functions (DEV-5445) ([#2539](https://github.com/dasch-swiss/dsp-das/issues/2539)) ([23a1e53](https://github.com/dasch-swiss/dsp-das/commit/23a1e53dabbc95f7ea48a5f14645c42835c40d67))

## [11.45.1](https://github.com/dasch-swiss/dsp-das/compare/v11.45.0...v11.45.1) (2025-09-24)


### Bug Fixes

* improve project data handling in CreateResourceDialogComponent ([#2534](https://github.com/dasch-swiss/dsp-das/issues/2534)) ([64956ce](https://github.com/dasch-swiss/dsp-das/commit/64956ce49f4b2652da9c812d585c79c3b39d7207))

## [11.45.0](https://github.com/dasch-swiss/dsp-das/compare/v11.44.0...v11.45.0) (2025-09-23)


### Enhancements

* remove licenced info (DEV-5304) ([#2525](https://github.com/dasch-swiss/dsp-das/issues/2525)) ([6a896ac](https://github.com/dasch-swiss/dsp-das/commit/6a896accc60327b85c9a2c7d9e88ee75bb0dfab4))


### Bug Fixes

* can edit a resource class info in data model editor ([#2526](https://github.com/dasch-swiss/dsp-das/issues/2526)) ([5acfcbf](https://github.com/dasch-swiss/dsp-das/commit/5acfcbffb1a8d611168e4f32066a6d4e04a35a3b))
* dont resend create request in subscription (DEV-5433) ([#2529](https://github.com/dasch-swiss/dsp-das/issues/2529)) ([667dbc9](https://github.com/dasch-swiss/dsp-das/commit/667dbc91a3c52b1fa760606568e6f18f1b5b0af8))
* use open api (DEV-5435) ([#2528](https://github.com/dasch-swiss/dsp-das/issues/2528)) ([bfec3fe](https://github.com/dasch-swiss/dsp-das/commit/bfec3fec7badcb568939b747cce36e491b15e630))


### Maintenances

* **ESLint:** Enable prefer-control-flow rule ([#2523](https://github.com/dasch-swiss/dsp-das/issues/2523)) ([cf68766](https://github.com/dasch-swiss/dsp-das/commit/cf68766f524f7266e126125360d1d4c13f916889))

## [11.44.0](https://github.com/dasch-swiss/dsp-das/compare/v11.43.0...v11.44.0) (2025-09-22)


### Enhancements

* enhance performance of region loading (DEV-5278) ([#2472](https://github.com/dasch-swiss/dsp-das/issues/2472)) ([e3a8d48](https://github.com/dasch-swiss/dsp-das/commit/e3a8d4895581a82f07ce12ac32eae040fa3b06e0))
* warning unsupported property in ontology editor (DEV-5264) ([#2517](https://github.com/dasch-swiss/dsp-das/issues/2517)) ([c15fa98](https://github.com/dasch-swiss/dsp-das/commit/c15fa986d1bb00e9504250c9eedf890a765f5340))


### Bug Fixes

* add no results page to advanced search page ([#2521](https://github.com/dasch-swiss/dsp-das/issues/2521)) ([b2c97c1](https://github.com/dasch-swiss/dsp-das/commit/b2c97c105f0083eb5cb80a5a60da7787ba2d50ac))
* boolean value is correctly displayed ([#2520](https://github.com/dasch-swiss/dsp-das/issues/2520)) ([45a92b2](https://github.com/dasch-swiss/dsp-das/commit/45a92b212ff8210aad548f3591666f2b373ca84b))
* compare normalised ([#2513](https://github.com/dasch-swiss/dsp-das/issues/2513)) ([6fb011d](https://github.com/dasch-swiss/dsp-das/commit/6fb011d1381fe013e0cb099cdbff4faf5508deca))
* track by unique (DEV-5420) ([#2518](https://github.com/dasch-swiss/dsp-das/issues/2518)) ([f81d38e](https://github.com/dasch-swiss/dsp-das/commit/f81d38e9fe885894da73fc3d01154531a2caebcb))


### Maintenances

* NGXS leftovers cleanup ([#2522](https://github.com/dasch-swiss/dsp-das/issues/2522)) ([f99dcd3](https://github.com/dasch-swiss/dsp-das/commit/f99dcd3df5c9a99dc76d77915e3323a55a625181))

## [11.43.0](https://github.com/dasch-swiss/dsp-das/compare/v11.42.1...v11.43.0) (2025-09-15)


### Enhancements

* improve account page design, update user password dialog ([#2503](https://github.com/dasch-swiss/dsp-das/issues/2503)) ([6f15aa7](https://github.com/dasch-swiss/dsp-das/commit/6f15aa7286491441a29f8fc84335d3d04519def0))


### Bug Fixes

* correct template structure in resources-list component ([#2507](https://github.com/dasch-swiss/dsp-das/issues/2507)) ([a59756e](https://github.com/dasch-swiss/dsp-das/commit/a59756efa88b4f519aae2a0516759842bd1bc742))
* ensure keyword search is case-insensitive in resource list item component ([#2509](https://github.com/dasch-swiss/dsp-das/issues/2509)) ([6abbe56](https://github.com/dasch-swiss/dsp-das/commit/6abbe56fcd04f30e58e95bd06bc95d2a82349e9e))
* insert and move child list node is relative to parent and not ro… ([#2512](https://github.com/dasch-swiss/dsp-das/issues/2512)) ([32741c3](https://github.com/dasch-swiss/dsp-das/commit/32741c31dd5ec239de7c2d3ce256e5997773c765))
* remove unnecessary URL encoding in header component ([#2511](https://github.com/dasch-swiss/dsp-das/issues/2511)) ([e00a686](https://github.com/dasch-swiss/dsp-das/commit/e00a686a7c3f4f69ee34c1fab146c86bb2346367))
* **resource editor:** load resource logic(DEV-4895) ([#2468](https://github.com/dasch-swiss/dsp-das/issues/2468)) ([294f7e4](https://github.com/dasch-swiss/dsp-das/commit/294f7e4f248bd82d8c1533f99720582ff0e00f8d))


### Maintenances

* **Angular:** Control Flow syntax migration ([#2505](https://github.com/dasch-swiss/dsp-das/issues/2505)) ([609b3fe](https://github.com/dasch-swiss/dsp-das/commit/609b3febe6d8572b1598c38db9b8d4b848780614))
* **NGXS:** proper dependency removal ([44c2b6b](https://github.com/dasch-swiss/dsp-das/commit/44c2b6b5a65f5ac82dbae14ade7f352cd3dbbf26))
* **OpenAPI:** update DSP-API specification to version 2.1.20 ([#2508](https://github.com/dasch-swiss/dsp-das/issues/2508)) ([1eef65d](https://github.com/dasch-swiss/dsp-das/commit/1eef65d038dd6dae25fe16ae52114ba9a52a7a6e))
* set preserveWhitespace to default (false) ([#2506](https://github.com/dasch-swiss/dsp-das/issues/2506)) ([ac69514](https://github.com/dasch-swiss/dsp-das/commit/ac695144599f4940531b57e8b0d063f75439160f))
* update open api spec yaml ([#2510](https://github.com/dasch-swiss/dsp-das/issues/2510)) ([d8bf2b5](https://github.com/dasch-swiss/dsp-das/commit/d8bf2b5bdf7e2a07517213039a47d41580002a60))


### Tests

* **k6:** add store regression tests (DEV-5378) ([#2496](https://github.com/dasch-swiss/dsp-das/issues/2496)) ([d92ca79](https://github.com/dasch-swiss/dsp-das/commit/d92ca7946189f24339e361c0c3b25d2852269a99))

## [11.42.1](https://github.com/dasch-swiss/dsp-das/compare/v11.42.0...v11.42.1) (2025-09-04)


### Bug Fixes

* easy typing issues ([#2498](https://github.com/dasch-swiss/dsp-das/issues/2498)) ([deb4341](https://github.com/dasch-swiss/dsp-das/commit/deb43417793a337b093089ac2d7aa82c22800888))


### Maintenances

* remove typing issues and move DaschLanguage type to config ([#2499](https://github.com/dasch-swiss/dsp-das/issues/2499)) ([1e478fc](https://github.com/dasch-swiss/dsp-das/commit/1e478fcd25d25584397e9caa1e2e3a57f82b5706))
* remove unused video preview and av timeline component ([#2502](https://github.com/dasch-swiss/dsp-das/issues/2502)) ([9c47904](https://github.com/dasch-swiss/dsp-das/commit/9c479040965d314df6def8bea39780227fa059f5))
* replace userState by userService and remove ngxs ([#2497](https://github.com/dasch-swiss/dsp-das/issues/2497)) ([630f3f6](https://github.com/dasch-swiss/dsp-das/commit/630f3f6c8fbf77bf8eaf86330d945cd644d76aa8))

## [11.42.0](https://github.com/dasch-swiss/dsp-das/compare/v11.41.1...v11.42.0) (2025-09-01)


### Enhancements

* improve the project view with better selection ([#2479](https://github.com/dasch-swiss/dsp-das/issues/2479)) ([d18f525](https://github.com/dasch-swiss/dsp-das/commit/d18f525622831b50692c8bf0539c32205bf5de80))


### Bug Fixes

* advanced search select property without resource class (DEV-5259) ([#2489](https://github.com/dasch-swiss/dsp-das/issues/2489)) ([b4eba90](https://github.com/dasch-swiss/dsp-das/commit/b4eba90d9cd97ff60d2fd33110c28828aa879582))

## [11.41.1](https://github.com/dasch-swiss/dsp-das/compare/v11.41.0...v11.41.1) (2025-08-26)


### Bug Fixes

* add line break to paragraph viewer ([#2492](https://github.com/dasch-swiss/dsp-das/issues/2492)) ([dba0e33](https://github.com/dasch-swiss/dsp-das/commit/dba0e33b750de1987f99473093f8c91391ac66b2))
* html values are displayed correctly ([#2493](https://github.com/dasch-swiss/dsp-das/issues/2493)) ([d9e8781](https://github.com/dasch-swiss/dsp-das/commit/d9e8781ede42b0adc0aaeab636d8ec457a71dd01))


### Maintenances

* **CI:** update Node.js to v20.11.1 ([#2494](https://github.com/dasch-swiss/dsp-das/issues/2494)) ([af72c6c](https://github.com/dasch-swiss/dsp-das/commit/af72c6c15c1d9f8aca95ec2f25928143b19ea296))
* remove CODEOWNERS ([#2490](https://github.com/dasch-swiss/dsp-das/issues/2490)) ([f31e0f0](https://github.com/dasch-swiss/dsp-das/commit/f31e0f01e1ad6d25e5ee48b6f816aae578ecbb57))

## [11.41.0](https://github.com/dasch-swiss/dsp-das/compare/v11.40.0...v11.41.0) (2025-08-25)


### Enhancements

* add license caption mapping and subtitle image for project 0810 ([#2486](https://github.com/dasch-swiss/dsp-das/issues/2486)) ([9709d17](https://github.com/dasch-swiss/dsp-das/commit/9709d178be43d7abf2f3bdfb80d952329ad8603d))
* adjust resource-form size to contain action buttons ([#2487](https://github.com/dasch-swiss/dsp-das/issues/2487)) ([c440428](https://github.com/dasch-swiss/dsp-das/commit/c440428fa80a8b6fd70a30a1324c6e1180a74869))


### Bug Fixes

* display multiline comments correctly in resource editor ([#2484](https://github.com/dasch-swiss/dsp-das/issues/2484)) ([ee8b0d0](https://github.com/dasch-swiss/dsp-das/commit/ee8b0d053ffbe4c1523680dbea254a16cb42cc05))
* remove hover background color on incoming and standoff links pro… ([#2483](https://github.com/dasch-swiss/dsp-das/issues/2483)) ([c12501b](https://github.com/dasch-swiss/dsp-das/commit/c12501bd2118b6cb65d82219e2eb5374a83b28b8))
* set min-size for preventing shift (DEV-5327) ([#2469](https://github.com/dasch-swiss/dsp-das/issues/2469)) ([fd7bc8e](https://github.com/dasch-swiss/dsp-das/commit/fd7bc8e5cf14b2374d29a17eb53c3e65da684605))


### Maintenances

* add DSP-API openAPI specification check ([#2408](https://github.com/dasch-swiss/dsp-das/issues/2408)) ([e42fdce](https://github.com/dasch-swiss/dsp-das/commit/e42fdce01829cca514632cff52c66263a9ff84ac))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.21.0 to 2.22.0 ([#2473](https://github.com/dasch-swiss/dsp-das/issues/2473)) ([8af70d4](https://github.com/dasch-swiss/dsp-das/commit/8af70d4b582c255e835713b1a03e9e413ea564ca))
* **deps-dev:** bump @swc/core from 1.12.14 to 1.13.3 ([#2457](https://github.com/dasch-swiss/dsp-das/issues/2457)) ([1c3110e](https://github.com/dasch-swiss/dsp-das/commit/1c3110eda3dff5f0fb515df799cd937a6bf21b73))
* **deps-dev:** bump @types/node from 20.19.8 to 20.19.9 in the types-deps group ([#2422](https://github.com/dasch-swiss/dsp-das/issues/2422)) ([6a5f191](https://github.com/dasch-swiss/dsp-das/commit/6a5f1918782cc6bdc13480493ec5e3c126aa8112))
* **deps-dev:** bump the eslint-deps group with 2 updates ([#2424](https://github.com/dasch-swiss/dsp-das/issues/2424)) ([2621953](https://github.com/dasch-swiss/dsp-das/commit/26219537237595d325f1a5b26fef00f69fbe53f7))
* **deps:** bump @sentry/cli from 2.47.1 to 2.52.0 in the sentry-deps group across 1 directory ([#2475](https://github.com/dasch-swiss/dsp-das/issues/2475)) ([f40970f](https://github.com/dasch-swiss/dsp-das/commit/f40970f1e133ab5f2f4e8d4fe3178a99b2636481))
* fix mdc-button__label color ([#2481](https://github.com/dasch-swiss/dsp-das/issues/2481)) ([e26cf4d](https://github.com/dasch-swiss/dsp-das/commit/e26cf4d006a123ea2c9e62bb6204ba641a4a5b58))
* **OpenAPI:** remove generated files and add to gitignore ([#2471](https://github.com/dasch-swiss/dsp-das/issues/2471)) ([5ed6db2](https://github.com/dasch-swiss/dsp-das/commit/5ed6db2bed2fc4171fdee1a84a984036367fc7a2))
* remove angular cache in postinstall script ([#2474](https://github.com/dasch-swiss/dsp-das/issues/2474)) ([37d3e4a](https://github.com/dasch-swiss/dsp-das/commit/37d3e4ad2b529db3efb803c7ce4a8fb7c5a1c083))
* upgrade Angular to v18.2.9 & NX to v19.8.9 (DEV-4922) ([#2411](https://github.com/dasch-swiss/dsp-das/issues/2411)) ([9482c45](https://github.com/dasch-swiss/dsp-das/commit/9482c45c3a31bd2e5418c818b229f1c08acdcb96))
* upgrade node version and docs ([#2480](https://github.com/dasch-swiss/dsp-das/issues/2480)) ([821badf](https://github.com/dasch-swiss/dsp-das/commit/821badf7b7055bb76db3ed8600eddc3b445b5376))

## [11.40.0](https://github.com/dasch-swiss/dsp-das/compare/v11.39.0...v11.40.0) (2025-08-07)


### Enhancements

* add cover image for project 085E ([#2467](https://github.com/dasch-swiss/dsp-das/issues/2467)) ([94ca0c8](https://github.com/dasch-swiss/dsp-das/commit/94ca0c8d204109704e77decba7d99f7446983f64))
* add delete icon to delete a value if cardinality is n ([#2464](https://github.com/dasch-swiss/dsp-das/issues/2464)) ([cbeb2b8](https://github.com/dasch-swiss/dsp-das/commit/cbeb2b8ea9f15f38fbb7cf7fd72aa3ec6fae5e35))
* add new property placeholders ([#2460](https://github.com/dasch-swiss/dsp-das/issues/2460)) ([5e7af21](https://github.com/dasch-swiss/dsp-das/commit/5e7af21e1b8abd43eaf8b2f5b1bb112168e15e55))
* add spinner when loading geoname values ([#2465](https://github.com/dasch-swiss/dsp-das/issues/2465)) ([0c707ac](https://github.com/dasch-swiss/dsp-das/commit/0c707ac38b3f21a750cc9c8a10b1c111f6192cab))
* adjust tooltips according to canResourceBeDeleted (DEV-5236,  DEV-5240) ([#2461](https://github.com/dasch-swiss/dsp-das/issues/2461)) ([54f7da5](https://github.com/dasch-swiss/dsp-das/commit/54f7da5f314617f02e4cb4abb389706146f0cd86))
* footnotes are a bit smaller ([#2466](https://github.com/dasch-swiss/dsp-das/issues/2466)) ([2f228be](https://github.com/dasch-swiss/dsp-das/commit/2f228be7f78cbb63a09859b8de0d6fff2b00912f))
* ontology editor add backdrop to progress indicator (DEV-5223) ([#2458](https://github.com/dasch-swiss/dsp-das/issues/2458)) ([764111b](https://github.com/dasch-swiss/dsp-das/commit/764111b42bc709ed3663be1d42d0f377efee9ff1))
* ontology editor: introduce validation (DEV-5222) ([#2453](https://github.com/dasch-swiss/dsp-das/issues/2453)) ([7c862a1](https://github.com/dasch-swiss/dsp-das/commit/7c862a17e38c878456810798052c8c8b75a179d6))


### Bug Fixes

* footnote numbering is correct again ([#2462](https://github.com/dasch-swiss/dsp-das/issues/2462)) ([c87aaef](https://github.com/dasch-swiss/dsp-das/commit/c87aaefe8af9b411ad07d3adf8de599a2e9ee02c))
* make comment behaviour in resource editor consistent with resource creator ([#2463](https://github.com/dasch-swiss/dsp-das/issues/2463)) ([9720430](https://github.com/dasch-swiss/dsp-das/commit/972043060b04ba116c2bf27e5408bd579614cd75))


### Maintenances

* type strictly (DEV-5232) ([#2459](https://github.com/dasch-swiss/dsp-das/issues/2459)) ([fff941c](https://github.com/dasch-swiss/dsp-das/commit/fff941c8624f8d0b137ef842b6ff75aa01b607a6))

## [11.39.0](https://github.com/dasch-swiss/dsp-das/compare/v11.38.0...v11.39.0) (2025-08-04)


### Enhancements

* add cover image for project 0860 ([#2452](https://github.com/dasch-swiss/dsp-das/issues/2452)) ([ed8276b](https://github.com/dasch-swiss/dsp-das/commit/ed8276b76b690a1b2c50d58a7567380a1da018e4))
* disable multiple checkbox for boolean object type (DEV-5221) ([#2450](https://github.com/dasch-swiss/dsp-das/issues/2450)) ([6200fb3](https://github.com/dasch-swiss/dsp-das/commit/6200fb3dfbc5d6dd94f051f8011d296cf81323a2))
* ontology editor: dont highlight properties in view mode (DEV-5215) ([#2446](https://github.com/dasch-swiss/dsp-das/issues/2446)) ([39cd218](https://github.com/dasch-swiss/dsp-das/commit/39cd21807b88425241130affd42e92f7d0e3bf4b))
* Replace file upload spinner with progress bar ([#2442](https://github.com/dasch-swiss/dsp-das/issues/2442)) ([a798cd4](https://github.com/dasch-swiss/dsp-das/commit/a798cd45ea1bfb15a5f266accd246fd078614962))
* translate ontology editor (DEV-5202) ([#2441](https://github.com/dasch-swiss/dsp-das/issues/2441)) ([db90f2e](https://github.com/dasch-swiss/dsp-das/commit/db90f2e5ad4c2885f1c2c25a84375871991415cb))


### Bug Fixes

* include all paginated annotations in result ([#2451](https://github.com/dasch-swiss/dsp-das/issues/2451)) ([52fd8f2](https://github.com/dasch-swiss/dsp-das/commit/52fd8f20eb926108b2e39a0a7c4c4341353d5699))
* set empty list node to not required (DEV-5104) ([#2445](https://github.com/dasch-swiss/dsp-das/issues/2445)) ([02843eb](https://github.com/dasch-swiss/dsp-das/commit/02843ebba7f83c8d0ff897314f49e102a7c4a924))


### Maintenances

* cleanup, remove unused, remove unnecessary (DEV-5191) ([#2443](https://github.com/dasch-swiss/dsp-das/issues/2443)) ([4dd906f](https://github.com/dasch-swiss/dsp-das/commit/4dd906f061d917d245a8c5918dea094085b772ae))
* split resource creator and editor business logic ([#2378](https://github.com/dasch-swiss/dsp-das/issues/2378)) ([293ca65](https://github.com/dasch-swiss/dsp-das/commit/293ca65912c7676a7a2d6125b1b610afd257eb69))
* truncate acc. to min width ([#2449](https://github.com/dasch-swiss/dsp-das/issues/2449)) ([8cbbc3b](https://github.com/dasch-swiss/dsp-das/commit/8cbbc3bbf221672d7ce699c94c90cb33631d5271))

## [11.38.0](https://github.com/dasch-swiss/dsp-das/compare/v11.37.0...v11.38.0) (2025-07-28)


### Enhancements

* Add legal settings translations(DEV-4632) ([#2440](https://github.com/dasch-swiss/dsp-das/issues/2440)) ([6795ff9](https://github.com/dasch-swiss/dsp-das/commit/6795ff99856baee2641a3a1f9c9a097e43da793b))
* Add missing translations for resource metadata export ([#2431](https://github.com/dasch-swiss/dsp-das/issues/2431)) ([980e562](https://github.com/dasch-swiss/dsp-das/commit/980e56207c8cc047d63c2647b21ba1bb55c0a0e5))
* ontology editor property comments no longer visible (DEV-5152) ([#2420](https://github.com/dasch-swiss/dsp-das/issues/2420)) ([b8989f1](https://github.com/dasch-swiss/dsp-das/commit/b8989f116180caf23a1d52efa1ae3173110a52b6))
* rename license labels ([#2435](https://github.com/dasch-swiss/dsp-das/issues/2435)) ([d6127d8](https://github.com/dasch-swiss/dsp-das/commit/d6127d8c14b696a2883f3b9147f56f8a8d2e856a))
* translate lists label (DEV-5151) ([#2436](https://github.com/dasch-swiss/dsp-das/issues/2436)) ([11a941f](https://github.com/dasch-swiss/dsp-das/commit/11a941f598dd7748683227b07def02a64f33678b))


### Bug Fixes

* a user can be created and added to the project ([#2439](https://github.com/dasch-swiss/dsp-das/issues/2439)) ([6f10bf5](https://github.com/dasch-swiss/dsp-das/commit/6f10bf50f6562385ac8c828fba5f43fa187f9e9d))
* **create region:** Create comment as stringvalueAsXml ([#2414](https://github.com/dasch-swiss/dsp-das/issues/2414)) ([e9d5946](https://github.com/dasch-swiss/dsp-das/commit/e9d5946901124fe38063d02a633b4bd4d2ae77d3))
* introduce canBeDeleted check (DEV-5015) ([#2416](https://github.com/dasch-swiss/dsp-das/issues/2416)) ([438f22d](https://github.com/dasch-swiss/dsp-das/commit/438f22d30a44e1983dd5847fca5eda220ef23902))
* ontology editor linked external ontologies not displayed (DEV-5188) ([#2432](https://github.com/dasch-swiss/dsp-das/issues/2432)) ([6b8a065](https://github.com/dasch-swiss/dsp-das/commit/6b8a06577d20f759aef8a98eddb380918d9db618))
* react on changes to filter unused properties (DEV-5150) ([#2433](https://github.com/dasch-swiss/dsp-das/issues/2433)) ([001ab14](https://github.com/dasch-swiss/dsp-das/commit/001ab1468dd99de486f931da588a84a9bc6003ff))
* the project members list is updated when adding / removing a pro… ([#2438](https://github.com/dasch-swiss/dsp-das/issues/2438)) ([064bb43](https://github.com/dasch-swiss/dsp-das/commit/064bb43255a44009a80abef48535804d4e7d79a1))
* undefined property for property value ([#2437](https://github.com/dasch-swiss/dsp-das/issues/2437)) ([b766c13](https://github.com/dasch-swiss/dsp-das/commit/b766c13b248086f312c7442547665b32ab890c45))


### Maintenances

* Publish Docker `latest` tag ([#2444](https://github.com/dasch-swiss/dsp-das/issues/2444)) ([5d83197](https://github.com/dasch-swiss/dsp-das/commit/5d831970e358a37436a57b5492e740dc6b6ce45e))


### Tests

* add tests for data model and list editing (DEV-5190) ([#2429](https://github.com/dasch-swiss/dsp-das/issues/2429)) ([e731f37](https://github.com/dasch-swiss/dsp-das/commit/e731f378ab83369589b1a0f637fc08e33a10a71c))

## [11.37.0](https://github.com/dasch-swiss/dsp-das/compare/v11.36.1...v11.37.0) (2025-07-22)


### Enhancements

* add teaser image 0861 ([#2418](https://github.com/dasch-swiss/dsp-das/issues/2418)) ([3bfbc3d](https://github.com/dasch-swiss/dsp-das/commit/3bfbc3dad1de81525a392dbbf281de2f18851562))


### Bug Fixes

* change selector ([#2427](https://github.com/dasch-swiss/dsp-das/issues/2427)) ([3cad677](https://github.com/dasch-swiss/dsp-das/commit/3cad677d15a57467e0ed2056e9823c1a08091abb))
* reduce project 0861 image size ([#2428](https://github.com/dasch-swiss/dsp-das/issues/2428)) ([77a6d1d](https://github.com/dasch-swiss/dsp-das/commit/77a6d1dcfeaa27cfb9108590923a0d1e5fe8825b))


### Maintenances

* Add .nvmrc file for Node.js version specification ([#2415](https://github.com/dasch-swiss/dsp-das/issues/2415)) ([7e2158a](https://github.com/dasch-swiss/dsp-das/commit/7e2158a55a0e61f45b252a5a7cebc956b6078369))
* rewrite user project management and user management ([#2413](https://github.com/dasch-swiss/dsp-das/issues/2413)) ([5989d62](https://github.com/dasch-swiss/dsp-das/commit/5989d6208adf9eec44a9b8c19ee64c21f9a01a4b))
* use new double-chip component where it's possible ([#2405](https://github.com/dasch-swiss/dsp-das/issues/2405)) ([1aa5195](https://github.com/dasch-swiss/dsp-das/commit/1aa5195677c11c44361dd01a82a68880497012cc))


### Tests

* avoid faker for label (5185) ([#2417](https://github.com/dasch-swiss/dsp-das/issues/2417)) ([20a622e](https://github.com/dasch-swiss/dsp-das/commit/20a622ed1d97edab7f5b8174b51237099827aaf7))

## [11.36.1](https://github.com/dasch-swiss/dsp-das/compare/v11.36.0...v11.36.1) (2025-07-21)


### Bug Fixes

* routing to "edit description" page works again ([#2409](https://github.com/dasch-swiss/dsp-das/issues/2409)) ([12adbf7](https://github.com/dasch-swiss/dsp-das/commit/12adbf7fc7c4c57a1f9892abc554e1f9ff1ecdfc))


### Maintenances

* **deps-dev:** bump @swc/core from 1.12.11 to 1.12.14 ([#2404](https://github.com/dasch-swiss/dsp-das/issues/2404)) ([09544ae](https://github.com/dasch-swiss/dsp-das/commit/09544ae47040480379ee9b6d7bf623cd66b3e186))
* **deps-dev:** bump @types/node from 20.19.6 to 20.19.7 in the types-deps group ([#2403](https://github.com/dasch-swiss/dsp-das/issues/2403)) ([50a3f09](https://github.com/dasch-swiss/dsp-das/commit/50a3f09ad8fcac4438f1e944d6562152defe74cc))
* **deps-dev:** bump chai from 5.2.0 to 5.2.1 ([#2401](https://github.com/dasch-swiss/dsp-das/issues/2401)) ([64d3ad7](https://github.com/dasch-swiss/dsp-das/commit/64d3ad79ddd5af5270c64c97855befd1c7f13dfb))
* **deps:** bump on-headers and compression ([#2412](https://github.com/dasch-swiss/dsp-das/issues/2412)) ([e7d977e](https://github.com/dasch-swiss/dsp-das/commit/e7d977ec2948eeb1759995b36c0dd16cc283dc08))
* **deps:** bump the grafana-deps group with 2 updates ([#2402](https://github.com/dasch-swiss/dsp-das/issues/2402)) ([e0f802d](https://github.com/dasch-swiss/dsp-das/commit/e0f802d7576def2e8b4c7266e2166ef0ac354fe1))
* **deps:** bump zod from 3.25.75 to 3.25.76 ([#2400](https://github.com/dasch-swiss/dsp-das/issues/2400)) ([1702af1](https://github.com/dasch-swiss/dsp-das/commit/1702af1d10015df616686390e020ba66e42bdc9b))
* update CODEOWNERS ([#2407](https://github.com/dasch-swiss/dsp-das/issues/2407)) ([2daf005](https://github.com/dasch-swiss/dsp-das/commit/2daf005faaede254d603c0a653004bba51242e76))
* upgrade NGXS to 18.1.0 (DEV-5114) ([#2395](https://github.com/dasch-swiss/dsp-das/issues/2395)) ([37ed820](https://github.com/dasch-swiss/dsp-das/commit/37ed82026a81ccfea6589a16f82ec260f0102b2e))


### Tests

* add testing of the class type created (DEV-5149) ([#2394](https://github.com/dasch-swiss/dsp-das/issues/2394)) ([1a67cbf](https://github.com/dasch-swiss/dsp-das/commit/1a67cbfd38f387b0df42ed9cf86dcca85a31e3fa))

## [11.36.0](https://github.com/dasch-swiss/dsp-das/compare/v11.35.1...v11.36.0) (2025-07-14)


### Enhancements

* add new cover images for projects ([#2398](https://github.com/dasch-swiss/dsp-das/issues/2398)) ([96c1338](https://github.com/dasch-swiss/dsp-das/commit/96c133841af0dee1c88608af3524f07ce5799e78))


### Bug Fixes

* can add a resource class of different types ([#2392](https://github.com/dasch-swiss/dsp-das/issues/2392)) ([7ba952c](https://github.com/dasch-swiss/dsp-das/commit/7ba952c3a7570601c0906a2f4aa5c2e0d35f947f))
* make first of the ontologies lists expanded by default (DEV-5147) ([#2397](https://github.com/dasch-swiss/dsp-das/issues/2397)) ([1abadb0](https://github.com/dasch-swiss/dsp-das/commit/1abadb0c3370de9fe765fc51fae0e798cfd53fa1))
* update condition on displaying that a resource is deleted ([#2365](https://github.com/dasch-swiss/dsp-das/issues/2365)) ([d7bce87](https://github.com/dasch-swiss/dsp-das/commit/d7bce870576bdf1ee32af63879c801e6d9de59c3))
* users list ([#2391](https://github.com/dasch-swiss/dsp-das/issues/2391)) ([aaae800](https://github.com/dasch-swiss/dsp-das/commit/aaae8001aa0536e0e9c0e25440c7088196bacda8))


### Maintenances

* alignment in copyright holder ([#2396](https://github.com/dasch-swiss/dsp-das/issues/2396)) ([827ae80](https://github.com/dasch-swiss/dsp-das/commit/827ae801f606b6d31bd2235f780757a2d37696b8))
* **deps-dev:** bump @swc/core from 1.11.31 to 1.12.11 ([#2389](https://github.com/dasch-swiss/dsp-das/issues/2389)) ([7e0015d](https://github.com/dasch-swiss/dsp-das/commit/7e0015dc1026b2d67842245e73a42b598e1b8bf5))
* **deps-dev:** bump @types/node from 20.19.2 to 20.19.4 in the types-deps group ([#2381](https://github.com/dasch-swiss/dsp-das/issues/2381)) ([9ec7972](https://github.com/dasch-swiss/dsp-das/commit/9ec797226a7a35c19cb644dab0aee555b6561b8c))
* **deps-dev:** bump @typescript-eslint/utils from 8.34.0 to 8.36.0 ([#2390](https://github.com/dasch-swiss/dsp-das/issues/2390)) ([78a5907](https://github.com/dasch-swiss/dsp-das/commit/78a5907919c3b629e0ee1f48084c03ddab0cd2e5))
* **deps:** bump @sentry/cli from 2.46.0 to 2.47.0 in the sentry-deps group ([#2388](https://github.com/dasch-swiss/dsp-das/issues/2388)) ([6a17e7e](https://github.com/dasch-swiss/dsp-das/commit/6a17e7e8d8457dddc44a61636386d018cf9a3c7a))
* **deps:** bump core-js from 3.43.0 to 3.44.0 ([#2382](https://github.com/dasch-swiss/dsp-das/issues/2382)) ([c4f1e41](https://github.com/dasch-swiss/dsp-das/commit/c4f1e41074d2919c40aed6be3566240cbf91328b))
* **deps:** bump zod from 3.25.67 to 3.25.75 ([#2384](https://github.com/dasch-swiss/dsp-das/issues/2384)) ([bb9d269](https://github.com/dasch-swiss/dsp-das/commit/bb9d2699114ea6dd41c960164a81cba3975c513b))
* refactor ontology (DEV-4581) ([#2105](https://github.com/dasch-swiss/dsp-das/issues/2105)) ([50b8c19](https://github.com/dasch-swiss/dsp-das/commit/50b8c1915d5ebbd3368d925f8a2752141581a661))
* split project members and system admin users list ([#2399](https://github.com/dasch-swiss/dsp-das/issues/2399)) ([75a9872](https://github.com/dasch-swiss/dsp-das/commit/75a98725e807cdad05bfbdefcdcb35a7b75bbe54))
* update CODEOWNERS ([#2393](https://github.com/dasch-swiss/dsp-das/issues/2393)) ([6bc3695](https://github.com/dasch-swiss/dsp-das/commit/6bc36952ab5bff9f1834a72e51f7a4d344f13ee2))
* upgrade RxJS to v7.8.0 & dsp-js to v10.8.1 (DEV-5113) ([#2387](https://github.com/dasch-swiss/dsp-das/issues/2387)) ([40ffd6a](https://github.com/dasch-swiss/dsp-das/commit/40ffd6a209b39cfc24ac1368a7b0a3f95b87698f))

## [11.35.1](https://github.com/dasch-swiss/dsp-das/compare/v11.35.0...v11.35.1) (2025-07-07)


### Bug Fixes

* legal routes with pagination are expanded till all data is fetched ([#2373](https://github.com/dasch-swiss/dsp-das/issues/2373)) ([a93bad8](https://github.com/dasch-swiss/dsp-das/commit/a93bad864d2f28f1e63709ac7e40569054763552))


### Maintenances

* **deps-dev:** bump @cypress/code-coverage from 3.14.4 to 3.14.5 in the test-coverage-deps group ([#2371](https://github.com/dasch-swiss/dsp-das/issues/2371)) ([090da40](https://github.com/dasch-swiss/dsp-das/commit/090da400ee8ad9388ce87aae5d4ca02358771f49))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.20.2 to 2.21.0 ([#2375](https://github.com/dasch-swiss/dsp-das/issues/2375)) ([92b52b2](https://github.com/dasch-swiss/dsp-das/commit/92b52b28275f6d3e6a5063f267f27c2a685e1202))
* **deps-dev:** bump @types/node from 20.19.1 to 20.19.2 in the types-deps group ([#2368](https://github.com/dasch-swiss/dsp-das/issues/2368)) ([cef2f73](https://github.com/dasch-swiss/dsp-das/commit/cef2f73ecef516ce9b14777955353748bbcbf8fa))
* **deps-dev:** bump the eslint-deps group with 2 updates ([#2374](https://github.com/dasch-swiss/dsp-das/issues/2374)) ([8c63e53](https://github.com/dasch-swiss/dsp-das/commit/8c63e5319b5a0987eb49b1af302b55dae241758f))
* fix eslint deps grouping ([#2372](https://github.com/dasch-swiss/dsp-das/issues/2372)) ([c5a747e](https://github.com/dasch-swiss/dsp-das/commit/c5a747e9626976d60a47a8f3a662216649d75182))
* migrate Angular to self-closing tags (DEV-5119) ([#2377](https://github.com/dasch-swiss/dsp-das/issues/2377)) ([5856634](https://github.com/dasch-swiss/dsp-das/commit/585663418ab7baa0d462ed914afe86903d847589))
* refactor SystemComponent, UsersComponents and UsersListComponents (DEV-4931) ([#2354](https://github.com/dasch-swiss/dsp-das/issues/2354)) ([9e369dc](https://github.com/dasch-swiss/dsp-das/commit/9e369dc54ac067cc5785643e063156ed13110a7b))

## [11.35.0](https://github.com/dasch-swiss/dsp-das/compare/v11.34.0...v11.35.0) (2025-06-30)


### Enhancements

* resource editor removes version if resource displayed is on current version ([#2344](https://github.com/dasch-swiss/dsp-das/issues/2344)) ([24f512b](https://github.com/dasch-swiss/dsp-das/commit/24f512b915d0ac4707f78d9b480df39ad2a5a02c))


### Bug Fixes

* Do not preset the time field (DEV-5004) ([#2359](https://github.com/dasch-swiss/dsp-das/issues/2359)) ([e42d2f1](https://github.com/dasch-swiss/dsp-das/commit/e42d2f11b8869cc2ba33875d9b23d43c93b6ef45))
* racing condition by implementing facade with population on demand (DEV-5088) ([#2362](https://github.com/dasch-swiss/dsp-das/issues/2362)) ([094c47d](https://github.com/dasch-swiss/dsp-das/commit/094c47d89eb780a723974915d0340641af8c7828))
* **resource toolbars:** Erase toolbar button only available to project admins (DEV-5012) ([#2357](https://github.com/dasch-swiss/dsp-das/issues/2357)) ([50b7248](https://github.com/dasch-swiss/dsp-das/commit/50b7248d771fe1ec7542e45fb8f3673d0a2681ce))
* set app language according to user or browser language (DEV-4858) ([#2360](https://github.com/dasch-swiss/dsp-das/issues/2360)) ([de696e3](https://github.com/dasch-swiss/dsp-das/commit/de696e386cd54c139129f039b2ec0e06b1c92bbd))
* unsupported link to Representation subclasses is displayed as link property; disable editing of uneditable fields (DEV-5086) ([#2361](https://github.com/dasch-swiss/dsp-das/issues/2361)) ([6a6d6df](https://github.com/dasch-swiss/dsp-das/commit/6a6d6df5e1383349f606d83f5f48c0a948dc66d8))


### Maintenances

* **deps-dev:** bump @types/node from 20.19.0 to 20.19.1 in the types-deps group ([#2346](https://github.com/dasch-swiss/dsp-das/issues/2346)) ([d5343e1](https://github.com/dasch-swiss/dsp-das/commit/d5343e1bca22b89b61944cb674e88b0ff38479ef))
* **deps-dev:** bump brace-expansion from 1.1.11 to 1.1.12 ([#2340](https://github.com/dasch-swiss/dsp-das/issues/2340)) ([dc20950](https://github.com/dasch-swiss/dsp-das/commit/dc2095031d1e6923ff3a37915ca1a1a94ab13248))
* **deps-dev:** bump postcss from 8.5.4 to 8.5.6 in the postcss-deps group ([#2345](https://github.com/dasch-swiss/dsp-das/issues/2345)) ([774711c](https://github.com/dasch-swiss/dsp-das/commit/774711c87e8c121afb7d2e22f49a98fcb5bc9faa))
* **deps-dev:** bump ts-jest from 29.3.4 to 29.4.0 in the jest-deps group ([#2347](https://github.com/dasch-swiss/dsp-das/issues/2347)) ([5aa97a0](https://github.com/dasch-swiss/dsp-das/commit/5aa97a034b98600bbadf21fbc6651517c3ad3ba7))
* **deps:** bump zod from 3.25.56 to 3.25.67 ([#2356](https://github.com/dasch-swiss/dsp-das/issues/2356)) ([d7bf013](https://github.com/dasch-swiss/dsp-das/commit/d7bf0134c0aa19ef3ec5c2e86b327c5faa69c024))
* Initilaize Claude Code ([#2364](https://github.com/dasch-swiss/dsp-das/issues/2364)) ([8ce8ba3](https://github.com/dasch-swiss/dsp-das/commit/8ce8ba33fa2062d66a302c4cbf3c36585b455dd0))

## [11.34.0](https://github.com/dasch-swiss/dsp-das/compare/v11.33.0...v11.34.0) (2025-06-23)


### Enhancements

* add EPUB, HTM abd HTML filetypes support (DEV-5081) ([#2355](https://github.com/dasch-swiss/dsp-das/issues/2355)) ([d38d320](https://github.com/dasch-swiss/dsp-das/commit/d38d320f18608252c1d320910e3e054e080b45c6))


### Bug Fixes

* does not display default authorhships if they are already used  ([#2350](https://github.com/dasch-swiss/dsp-das/issues/2350)) ([a1fd798](https://github.com/dasch-swiss/dsp-das/commit/a1fd798b2de183ca1957bcc85443337a38c83ea7))
* link to licenses is correct ([#2349](https://github.com/dasch-swiss/dsp-das/issues/2349)) ([8478a09](https://github.com/dasch-swiss/dsp-das/commit/8478a09b16449ed9dd8cd79278e57e2bc03bfa58))


### Maintenances

* unit tests are working again in the CI ([#2352](https://github.com/dasch-swiss/dsp-das/issues/2352)) ([235e6f2](https://github.com/dasch-swiss/dsp-das/commit/235e6f21afe4e7ccef02713dd5df712bd83e2d22))

## [11.33.0](https://github.com/dasch-swiss/dsp-das/compare/v11.32.0...v11.33.0) (2025-06-16)


### Enhancements

* Add Project Resources Metadata export feature (DEV-4938) ([#2312](https://github.com/dasch-swiss/dsp-das/issues/2312)) ([6366ffa](https://github.com/dasch-swiss/dsp-das/commit/6366ffa72243340082a47774291d55c98f76ef5e))
* default values are added in the copyright legal settings ([#2321](https://github.com/dasch-swiss/dsp-das/issues/2321)) ([0f6a27e](https://github.com/dasch-swiss/dsp-das/commit/0f6a27e0ce75681303f30cc789bad9fababd1e7f))
* make metadata export user friendly and improve the code (DEV-4938) ([#2331](https://github.com/dasch-swiss/dsp-das/issues/2331)) ([1b82296](https://github.com/dasch-swiss/dsp-das/commit/1b82296cca7182b53147fbfe0d8c145a89d17141))
* **ontology editor:** translate classes for linkToClass (DEV-4891) ([#2296](https://github.com/dasch-swiss/dsp-das/issues/2296)) ([5ead1eb](https://github.com/dasch-swiss/dsp-das/commit/5ead1eb92ddca9a6885e2e350daf4dbe708d54da))
* remove temporarily external links in list values ([#2339](https://github.com/dasch-swiss/dsp-das/issues/2339)) ([762bf18](https://github.com/dasch-swiss/dsp-das/commit/762bf18d8b9f364c4f6b9d2121ed75ad9838a6b7))


### Bug Fixes

* add missing licenses images ([#2343](https://github.com/dasch-swiss/dsp-das/issues/2343)) ([1094fa9](https://github.com/dasch-swiss/dsp-das/commit/1094fa9c584c516e2f3a4d9b683e76ed385bca36))
* do not show user projects for a system admin user ([#2320](https://github.com/dasch-swiss/dsp-das/issues/2320)) ([84af8ab](https://github.com/dasch-swiss/dsp-das/commit/84af8ab255c40f9ff293c100b585762e39980fe8))
* fix incoming links pager labels (4990) ([#2337](https://github.com/dasch-swiss/dsp-das/issues/2337)) ([eb372dd](https://github.com/dasch-swiss/dsp-das/commit/eb372ddfd280423448d0cd012f711d377dbf98a0))
* Prevent JWT tokens from being sent to Pendo analytics (DEV-5006) ([#2329](https://github.com/dasch-swiss/dsp-das/issues/2329)) ([41a7dec](https://github.com/dasch-swiss/dsp-das/commit/41a7dec9b98f9d7cf05eb4d1dfe5d7dc1bf5c1fa))
* replace LicenseDto with ProjectLicenseDto (DEV-5018) ([#2328](https://github.com/dasch-swiss/dsp-das/issues/2328)) ([6c94f3c](https://github.com/dasch-swiss/dsp-das/commit/6c94f3c5172543791d0bde322f10658ee0232505))
* resource-legal handles getFileValue is null case ([#2338](https://github.com/dasch-swiss/dsp-das/issues/2338)) ([345ae6a](https://github.com/dasch-swiss/dsp-das/commit/345ae6a3d7b25b2200d876a6e081308b71e97fbc))
* show link selected resources button according to unique project … ([#2294](https://github.com/dasch-swiss/dsp-das/issues/2294)) ([a9a3ce6](https://github.com/dasch-swiss/dsp-das/commit/a9a3ce67cc86b058b159b2ff801f3cae3c6802d9))


### Maintenances

* **deps-dev:** bump @cypress/code-coverage from 3.14.3 to 3.14.4 in the test-coverage-deps group ([#2325](https://github.com/dasch-swiss/dsp-das/issues/2325)) ([cb5b4c7](https://github.com/dasch-swiss/dsp-das/commit/cb5b4c7b5988df427919143195a893ebc9090f00))
* **deps-dev:** bump @swc/core from 1.11.29 to 1.11.31 ([#2333](https://github.com/dasch-swiss/dsp-das/issues/2333)) ([d43c148](https://github.com/dasch-swiss/dsp-das/commit/d43c148f30cca5a857e1bd06ff7c937adc0fea0d))
* **deps-dev:** bump @types/node from 20.17.50 to 20.17.57 in the types-deps group ([#2326](https://github.com/dasch-swiss/dsp-das/issues/2326)) ([8d7dfb3](https://github.com/dasch-swiss/dsp-das/commit/8d7dfb31077209ec9dbf27f6c31326319d3e7394))
* **deps-dev:** bump @types/node from 20.17.57 to 20.19.0 in the types-deps group ([#2334](https://github.com/dasch-swiss/dsp-das/issues/2334)) ([5a7d4bc](https://github.com/dasch-swiss/dsp-das/commit/5a7d4bc17667089329be75af762c73b14f7846b9))
* **deps-dev:** bump @typescript-eslint/utils from 8.32.1 to 8.33.1 ([#2335](https://github.com/dasch-swiss/dsp-das/issues/2335)) ([807f10c](https://github.com/dasch-swiss/dsp-das/commit/807f10c51e0ee69445e1dfcd6b9db3946b5b01bf))
* **deps-dev:** bump eslint-plugin-prettier from 5.4.0 to 5.4.1 ([#2324](https://github.com/dasch-swiss/dsp-das/issues/2324)) ([ad06434](https://github.com/dasch-swiss/dsp-das/commit/ad06434fd9b44ca0471b0e4ce4e9f69ec5340592))
* **deps-dev:** bump postcss from 8.5.3 to 8.5.4 in the postcss-deps group ([#2327](https://github.com/dasch-swiss/dsp-das/issues/2327)) ([d9491cc](https://github.com/dasch-swiss/dsp-das/commit/d9491ccebe9dc56d040fde1c8299ba55bbc1aacf))
* **deps:** bump @sentry/cli from 2.45.0 to 2.46.0 in the sentry-deps group ([#2323](https://github.com/dasch-swiss/dsp-das/issues/2323)) ([ea7c18c](https://github.com/dasch-swiss/dsp-das/commit/ea7c18cf844fb27b857732c8af106a3465cf899a))
* **deps:** bump core-js from 3.42.0 to 3.43.0 ([#2336](https://github.com/dasch-swiss/dsp-das/issues/2336)) ([5bc97ef](https://github.com/dasch-swiss/dsp-das/commit/5bc97ef643b84909b82d2056bbf21660d447d89a))
* **deps:** bump zod from 3.25.14 to 3.25.56 ([#2332](https://github.com/dasch-swiss/dsp-das/issues/2332)) ([2edcb12](https://github.com/dasch-swiss/dsp-das/commit/2edcb12c7de9f804be1344dfff3e5c75776b9ee0))
* use DialogDrawerConfig to manage dialog size ([#2293](https://github.com/dasch-swiss/dsp-das/issues/2293)) ([8150493](https://github.com/dasch-swiss/dsp-das/commit/8150493bf6306ba1e03ab4031cc0b3c4261f4a73))


### Documentation

* add export resource metadata ([#2342](https://github.com/dasch-swiss/dsp-das/issues/2342)) ([c68abc3](https://github.com/dasch-swiss/dsp-das/commit/c68abc3497acb526f89f2a3149e7224f92b8e2fa))
* update legal settings ([#2341](https://github.com/dasch-swiss/dsp-das/issues/2341)) ([3814080](https://github.com/dasch-swiss/dsp-das/commit/3814080d8524a88d2db473b480b19247b35168d8))

## [11.32.0](https://github.com/dasch-swiss/dsp-das/compare/v11.31.2...v11.32.0) (2025-05-28)


### Enhancements

* add new licenses logo for CC0 and CC PDM 1.0 ([#2305](https://github.com/dasch-swiss/dsp-das/issues/2305)) ([703e7bb](https://github.com/dasch-swiss/dsp-das/commit/703e7bbc366693632680cf19828348ab9fe874d3))
* redesign landing page (DEV-4854) ([#2279](https://github.com/dasch-swiss/dsp-das/issues/2279)) ([8d385ed](https://github.com/dasch-swiss/dsp-das/commit/8d385edaf46791e0e4f125d17fcd9ef9e4181fbe))


### Bug Fixes

* add copyright legals to compound viewer ([#2302](https://github.com/dasch-swiss/dsp-das/issues/2302)) ([498601c](https://github.com/dasch-swiss/dsp-das/commit/498601cfd784e1f3c4ba38cd7ee7b17b21b3a556))
* advanced search, use previous search functionality (DEV-4923) ([#2310](https://github.com/dasch-swiss/dsp-das/issues/2310)) ([2f4de98](https://github.com/dasch-swiss/dsp-das/commit/2f4de9826de7a5e1973b01f2aeb0c99e2b3434c3))
* image cover background styling ([#2313](https://github.com/dasch-swiss/dsp-das/issues/2313)) ([6b25769](https://github.com/dasch-swiss/dsp-das/commit/6b257693940ae65597adbec4aeda23e8c5c8309d))
* resource editor displays a message when resource access is unauthorized ([#2306](https://github.com/dasch-swiss/dsp-das/issues/2306)) ([0b122cd](https://github.com/dasch-swiss/dsp-das/commit/0b122cdf9874441d609d8ddece7e8fda1c9e55f3))
* restored rm language (DEV-4883) ([#2311](https://github.com/dasch-swiss/dsp-das/issues/2311)) ([7800794](https://github.com/dasch-swiss/dsp-das/commit/78007942f33a590e7d641d8c320fd02468aad2cb))
* the grid does not overlap on card hover ([#2316](https://github.com/dasch-swiss/dsp-das/issues/2316)) ([b4101e0](https://github.com/dasch-swiss/dsp-das/commit/b4101e0a36e5b660fab6eafe027e7c74654513b0))


### Maintenances

* add tsc errors script in missing libs ([#2308](https://github.com/dasch-swiss/dsp-das/issues/2308)) ([245bde0](https://github.com/dasch-swiss/dsp-das/commit/245bde06e259e69101a7cf4c8ed29415fac15ac8))
* **deps-dev:** bump @cypress/code-coverage from 3.14.2 to 3.14.3 in the test-coverage-deps group ([#2318](https://github.com/dasch-swiss/dsp-das/issues/2318)) ([661bf07](https://github.com/dasch-swiss/dsp-das/commit/661bf0784fcb0f3e080bad78e6fd10bb3807debd))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.20.0 to 2.20.2 ([#2300](https://github.com/dasch-swiss/dsp-das/issues/2300)) ([25920d9](https://github.com/dasch-swiss/dsp-das/commit/25920d9a8f577da3cb18b5270013281ba7f9fed5))
* **deps-dev:** bump @swc/core from 1.11.24 to 1.11.29 ([#2319](https://github.com/dasch-swiss/dsp-das/issues/2319)) ([b8eb4ff](https://github.com/dasch-swiss/dsp-das/commit/b8eb4ffcac621b18d2bdf7ac0442ecc8cbdd9cf4))
* **deps-dev:** bump @types/node from 20.17.46 to 20.17.48 in the types-deps group ([#2298](https://github.com/dasch-swiss/dsp-das/issues/2298)) ([cb00688](https://github.com/dasch-swiss/dsp-das/commit/cb00688cc77978b6a462187a2c9877e66bae8b72))
* **deps-dev:** bump @types/node from 20.17.48 to 20.17.50 in the types-deps group ([#2314](https://github.com/dasch-swiss/dsp-das/issues/2314)) ([a49b48a](https://github.com/dasch-swiss/dsp-das/commit/a49b48a07e94308cda3b738c2da406b2556171a3))
* **deps-dev:** bump @typescript-eslint/utils from 8.32.0 to 8.32.1 ([#2299](https://github.com/dasch-swiss/dsp-das/issues/2299)) ([5d7d0c9](https://github.com/dasch-swiss/dsp-das/commit/5d7d0c974e86619ef376db1f83734c9255bee369))
* **deps-dev:** bump ng-mocks from 14.13.4 to 14.13.5 ([#2315](https://github.com/dasch-swiss/dsp-das/issues/2315)) ([f6ed51f](https://github.com/dasch-swiss/dsp-das/commit/f6ed51f194a3ce8bafe8940383224bf30fd9bd66))
* **deps-dev:** bump ts-jest from 29.3.2 to 29.3.4 in the jest-deps group ([#2297](https://github.com/dasch-swiss/dsp-das/issues/2297)) ([56e52e7](https://github.com/dasch-swiss/dsp-das/commit/56e52e7f489939100532ee2b566bae451812839b))
* **deps:** bump the grafana-deps group with 2 updates ([#2317](https://github.com/dasch-swiss/dsp-das/issues/2317)) ([daf08eb](https://github.com/dasch-swiss/dsp-das/commit/daf08ebd132529780766dbdafeefe8081cdcd20e))
* **deps:** bump zod from 3.24.3 to 3.25.1 ([#2301](https://github.com/dasch-swiss/dsp-das/issues/2301)) ([03ec278](https://github.com/dasch-swiss/dsp-das/commit/03ec2785cb87dd717ee0e36e08302656f8b24856))
* OnPush cd strategy for UI components (DEV-4955) ([#2322](https://github.com/dasch-swiss/dsp-das/issues/2322)) ([8e7d66f](https://github.com/dasch-swiss/dsp-das/commit/8e7d66f40adce890b47cc91a56b75bd32b24ec80))
* OnPush for search components (DEV-4914) ([#2307](https://github.com/dasch-swiss/dsp-das/issues/2307)) ([d2397aa](https://github.com/dasch-swiss/dsp-das/commit/d2397aa8c3543b81df843d0f987c9d105000bd6d))
* refactor Membership, Projects, EraseProjectDialog, SortButton Components (DEV-4931) ([#2304](https://github.com/dasch-swiss/dsp-das/issues/2304)) ([e76d3be](https://github.com/dasch-swiss/dsp-das/commit/e76d3be723f9d867c70f8c74579519a2c4a60d15))

## [11.31.2](https://github.com/dasch-swiss/dsp-das/compare/v11.31.1...v11.31.2) (2025-05-14)


### Bug Fixes

* advanced search property dropdown list (DEV-4776) ([#2288](https://github.com/dasch-swiss/dsp-das/issues/2288)) ([fbd67e5](https://github.com/dasch-swiss/dsp-das/commit/fbd67e5e4eb9d707a3a24d4834fc61c6ef002ae7))
* name and family name of the resource author is displayed as a priority (DEV-4837) ([#2277](https://github.com/dasch-swiss/dsp-das/issues/2277)) ([5aa5aed](https://github.com/dasch-swiss/dsp-das/commit/5aa5aedca6270603b017dba89f063a6dadc8e146))


### Maintenances

* **deps-dev:** bump eslint-plugin-prettier from 5.2.6 to 5.4.0 ([#2285](https://github.com/dasch-swiss/dsp-das/issues/2285)) ([353a0f5](https://github.com/dasch-swiss/dsp-das/commit/353a0f5d0686e03eee54e1d4b90a812263f80773))
* **deps:** bump @sentry/cli from 2.44.0 to 2.45.0 in the sentry-deps group ([#2286](https://github.com/dasch-swiss/dsp-das/issues/2286)) ([6a645e0](https://github.com/dasch-swiss/dsp-das/commit/6a645e0f96b7e47f94a440a3ccd91580d2784c8c))
* replace getStillImageRepresentationsForCompoundResource with dedicated endpoints (DEV-4836)  ([#2292](https://github.com/dasch-swiss/dsp-das/issues/2292)) ([8585f31](https://github.com/dasch-swiss/dsp-das/commit/8585f315e9b11c78a37348b968acdd71812d9280))

## [11.31.1](https://github.com/dasch-swiss/dsp-das/compare/v11.31.0...v11.31.1) (2025-05-13)


### Bug Fixes

* edit resource warning validator ([#2290](https://github.com/dasch-swiss/dsp-das/issues/2290)) ([361abbc](https://github.com/dasch-swiss/dsp-das/commit/361abbc11e60b7be999b0ee6a64b636432392cb9))
* use project shortcode instead of iri in link value links ([#2289](https://github.com/dasch-swiss/dsp-das/issues/2289)) ([a0517b5](https://github.com/dasch-swiss/dsp-das/commit/a0517b5b4a7ead4548f0e8c98775efdbb0dac632))


### Maintenances

* **deps-dev:** bump @cypress/code-coverage from 3.14.0 to 3.14.1 in the test-coverage-deps group ([#2283](https://github.com/dasch-swiss/dsp-das/issues/2283)) ([ae84e70](https://github.com/dasch-swiss/dsp-das/commit/ae84e706e52edc38260680b14a451f4aaf32f188))
* **deps-dev:** bump @types/node from 20.17.32 to 20.17.46 in the types-deps group ([#2282](https://github.com/dasch-swiss/dsp-das/issues/2282)) ([050e626](https://github.com/dasch-swiss/dsp-das/commit/050e6260d1fda13eb1ed2f3dd3af6524cd5026a6))
* **deps:** bump the grafana-deps group with 2 updates ([#2284](https://github.com/dasch-swiss/dsp-das/issues/2284)) ([4bfcf82](https://github.com/dasch-swiss/dsp-das/commit/4bfcf82d18a5fba783698100ab213a9c88fd700f))

## [11.31.0](https://github.com/dasch-swiss/dsp-das/compare/v11.30.0...v11.31.0) (2025-05-12)


### Enhancements

* add copyright holders, licenses and authorship to file values ([#2253](https://github.com/dasch-swiss/dsp-das/issues/2253)) ([ab0ec0c](https://github.com/dasch-swiss/dsp-das/commit/ab0ec0c6ff76af9504174cbce7e608fdd6749e5a))
* break texts ([#2256](https://github.com/dasch-swiss/dsp-das/issues/2256)) ([559f10f](https://github.com/dasch-swiss/dsp-das/commit/559f10f0a73c07b63124b3bf245eb0d4b5662227))
* improve still image controls ([#2278](https://github.com/dasch-swiss/dsp-das/issues/2278)) ([7fb0556](https://github.com/dasch-swiss/dsp-das/commit/7fb055608d9871cab8a71b96037e631708f4db47))
* licenses without logos don't have external links ([#2281](https://github.com/dasch-swiss/dsp-das/issues/2281)) ([cfb2a0c](https://github.com/dasch-swiss/dsp-das/commit/cfb2a0c80f52a770842361250b489c2aad0e0622))
* the user can search for lists in the list view of resource editor ([#2228](https://github.com/dasch-swiss/dsp-das/issues/2228)) ([8f4f13a](https://github.com/dasch-swiss/dsp-das/commit/8f4f13af40c3c642e5291aba943bfba08bfcff43))
* unrestrict the use of linkTo properties by removing the subject… ([#2266](https://github.com/dasch-swiss/dsp-das/issues/2266)) ([a8592e0](https://github.com/dasch-swiss/dsp-das/commit/a8592e0f58e2213ac6aca4ebb692c5311fbe3aaa))


### Bug Fixes

* advanced search properties list (DEV-4776)  ([#2271](https://github.com/dasch-swiss/dsp-das/issues/2271)) ([c1fbdb9](https://github.com/dasch-swiss/dsp-das/commit/c1fbdb98a3a795f9b6f12a830f5be5f558085836))
* any dialog is visible in the resource tab ([#2255](https://github.com/dasch-swiss/dsp-das/issues/2255)) ([1e9fc72](https://github.com/dasch-swiss/dsp-das/commit/1e9fc72042298bdb802eff0c5390923b94f059f5))
* label sorting (DEV-4786) ([#2265](https://github.com/dasch-swiss/dsp-das/issues/2265)) ([bb411be](https://github.com/dasch-swiss/dsp-das/commit/bb411bea032c325c875b298f03145b74ceb74b2f))
* no results css (DEV-4802) ([#2267](https://github.com/dasch-swiss/dsp-das/issues/2267)) ([2551e25](https://github.com/dasch-swiss/dsp-das/commit/2551e25c681015971e29d50bcee60d07273bf341))
* reload search results after query change (DEV-4772) ([#2257](https://github.com/dasch-swiss/dsp-das/issues/2257)) ([d3a8742](https://github.com/dasch-swiss/dsp-das/commit/d3a8742d1aba0440de974977bc1a6a5fb9e23538))
* resource-editor property title does not overlap with buttons ([#2268](https://github.com/dasch-swiss/dsp-das/issues/2268)) ([5949139](https://github.com/dasch-swiss/dsp-das/commit/5949139c162d1138b4cbbe01afcf4d8a997f41a8))


### Maintenances

* add docker healthcheck (INFRA-776) ([#2182](https://github.com/dasch-swiss/dsp-das/issues/2182)) ([2c32c8f](https://github.com/dasch-swiss/dsp-das/commit/2c32c8faba371afd5885449206a4ae9c490963a4))
* align items vertically ([#2280](https://github.com/dasch-swiss/dsp-das/issues/2280)) ([0bf5172](https://github.com/dasch-swiss/dsp-das/commit/0bf517296cf2dde529643133c0b0bb5f0c1eb793))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.19.1 to 2.20.0 ([#2261](https://github.com/dasch-swiss/dsp-das/issues/2261)) ([096397f](https://github.com/dasch-swiss/dsp-das/commit/096397f1bb72d37120e564720827c7bd06e5ff03))
* **deps-dev:** bump @swc/core from 1.11.21 to 1.11.24 ([#2275](https://github.com/dasch-swiss/dsp-das/issues/2275)) ([38eb77e](https://github.com/dasch-swiss/dsp-das/commit/38eb77eb4482c645529bb4065ca87a433529d6b7))
* **deps-dev:** bump @types/node from 20.17.30 to 20.17.32 in the types-deps group ([#2260](https://github.com/dasch-swiss/dsp-das/issues/2260)) ([3068ee4](https://github.com/dasch-swiss/dsp-das/commit/3068ee49ed7251576dde41c539d5446002132d1c))
* **deps-dev:** bump @typescript-eslint/utils from 8.31.0 to 8.31.1 ([#2274](https://github.com/dasch-swiss/dsp-das/issues/2274)) ([3241fa7](https://github.com/dasch-swiss/dsp-das/commit/3241fa742ae7b43d7ef64db4b0577285032329a1))
* **deps:** bump @sentry/cli from 2.43.0 to 2.43.1 in the sentry-deps group ([#2262](https://github.com/dasch-swiss/dsp-das/issues/2262)) ([e20f87e](https://github.com/dasch-swiss/dsp-das/commit/e20f87ed0efe053c511e376d5da4880f7049c6ff))
* **deps:** bump @sentry/cli from 2.43.1 to 2.44.0 in the sentry-deps group ([#2270](https://github.com/dasch-swiss/dsp-das/issues/2270)) ([cb3c4a2](https://github.com/dasch-swiss/dsp-das/commit/cb3c4a23fa8730f8ec4f3fae97e8b83883e07c05))
* **deps:** bump core-js from 3.41.0 to 3.42.0 ([#2272](https://github.com/dasch-swiss/dsp-das/issues/2272)) ([369c385](https://github.com/dasch-swiss/dsp-das/commit/369c38581daf22df29eec035009717c868885638))
* **deps:** bump the grafana-deps group with 2 updates ([#2259](https://github.com/dasch-swiss/dsp-das/issues/2259)) ([a874b70](https://github.com/dasch-swiss/dsp-das/commit/a874b70d5bc4520b7ccb3bb70f525f379e721e21))
* **deps:** bump the grafana-deps group with 2 updates ([#2273](https://github.com/dasch-swiss/dsp-das/issues/2273)) ([edbd8a8](https://github.com/dasch-swiss/dsp-das/commit/edbd8a8f531a566d44cd45b92d12cfa90a467054))
* **deps:** bump vite from 5.4.18 to 5.4.19 ([#2276](https://github.com/dasch-swiss/dsp-das/issues/2276)) ([5fa92db](https://github.com/dasch-swiss/dsp-das/commit/5fa92db1f42fc820cbdcb64b480185c900cc35c2))
* remove file representation interface and complex usage ([#2269](https://github.com/dasch-swiss/dsp-das/issues/2269)) ([46730ee](https://github.com/dasch-swiss/dsp-das/commit/46730ee9650336200dde34cebd7cf911732d12de))
* replace getIncomingRegions with dedicated endpoint (DEV-4824)  ([#2264](https://github.com/dasch-swiss/dsp-das/issues/2264)) ([8240d83](https://github.com/dasch-swiss/dsp-das/commit/8240d832faabcb549f3082ec73366b61578c5f80))

## [11.30.0](https://github.com/dasch-swiss/dsp-das/compare/v11.29.2...v11.30.0) (2025-04-28)


### Enhancements

* a user can see a resource with previous versionning ([#2248](https://github.com/dasch-swiss/dsp-das/issues/2248)) ([8bdb7da](https://github.com/dasch-swiss/dsp-das/commit/8bdb7da1a91f4db068aebedab93a0388af6e388a))


### Bug Fixes

* a loaded resource is only fetched once ([#2239](https://github.com/dasch-swiss/dsp-das/issues/2239)) ([663c533](https://github.com/dasch-swiss/dsp-das/commit/663c533e532134cbbb34b5336c24010a33e29acc))
* bool expression (DEV-4826) ([#2254](https://github.com/dasch-swiss/dsp-das/issues/2254)) ([c9f771d](https://github.com/dasch-swiss/dsp-das/commit/c9f771de21211f22f6acf4d76bd6b39e0fc332cd))
* ontology class sorting (DEV-4786) ([#2242](https://github.com/dasch-swiss/dsp-das/issues/2242)) ([368a708](https://github.com/dasch-swiss/dsp-das/commit/368a708be31dfa90ed9d4369d424254d83aa4a2c))


### Maintenances

* **deps-dev:** bump @typescript-eslint/utils from 8.26.1 to 8.29.1 ([#2236](https://github.com/dasch-swiss/dsp-das/issues/2236)) ([f7c8fc8](https://github.com/dasch-swiss/dsp-das/commit/f7c8fc885c6d1836d4cd211ae078dbd422abc8d9))
* **deps-dev:** bump ts-jest from 29.3.1 to 29.3.2 in the jest-deps group ([#2235](https://github.com/dasch-swiss/dsp-das/issues/2235)) ([556d3f7](https://github.com/dasch-swiss/dsp-das/commit/556d3f7697899efa1e1d17e71d2334a9c805491f))
* **deps:** bump core-js from 3.40.0 to 3.41.0 ([#2237](https://github.com/dasch-swiss/dsp-das/issues/2237)) ([17082bc](https://github.com/dasch-swiss/dsp-das/commit/17082bc89bf57a56cbfb302c22445e8e297c78e4))
* **deps:** bump the grafana-deps group with 2 updates ([#2234](https://github.com/dasch-swiss/dsp-das/issues/2234)) ([ff0f3df](https://github.com/dasch-swiss/dsp-das/commit/ff0f3df9a041b01b828c408a0be0268e7ec7d85e))
* **deps:** bump the grafana-deps group with 2 updates ([#2244](https://github.com/dasch-swiss/dsp-das/issues/2244)) ([1860fb7](https://github.com/dasch-swiss/dsp-das/commit/1860fb7cb924b029d59ca2a7a8a7668ed664b108))
* remove unused api services ([#2240](https://github.com/dasch-swiss/dsp-das/issues/2240)) ([4ec7737](https://github.com/dasch-swiss/dsp-das/commit/4ec77375ad28b68f1deab90aec266cbb4193c6bb))
* translation labels (DEV-4735) ([#2216](https://github.com/dasch-swiss/dsp-das/issues/2216)) ([45bf3a1](https://github.com/dasch-swiss/dsp-das/commit/45bf3a17e2b1af11b821fc28e5857ccc60bb9af4))
* update openapi generated code ([#2241](https://github.com/dasch-swiss/dsp-das/issues/2241)) ([f8979e7](https://github.com/dasch-swiss/dsp-das/commit/f8979e70577460e5e441758c36135ef1a5a0edfd))
* update swc and types/jwc-decode dependencies ([#2250](https://github.com/dasch-swiss/dsp-das/issues/2250)) ([f2900f8](https://github.com/dasch-swiss/dsp-das/commit/f2900f8eedc0df0e8eb7292e64601994710f4c18))


### Documentation

* update translations README ([#2251](https://github.com/dasch-swiss/dsp-das/issues/2251)) ([9c5ea0a](https://github.com/dasch-swiss/dsp-das/commit/9c5ea0aa98f9f97184afbb5ee7e3c85d791adfb5))

## [11.29.2](https://github.com/dasch-swiss/dsp-das/compare/v11.29.1...v11.29.2) (2025-04-14)


### Maintenances

* update the rule when PRs should be triggered ([#2232](https://github.com/dasch-swiss/dsp-das/issues/2232)) ([a780476](https://github.com/dasch-swiss/dsp-das/commit/a780476c703f419215bae153732ec2a7f5dc7e10))

## [11.29.1](https://github.com/dasch-swiss/dsp-das/compare/v11.29.0...v11.29.1) (2025-04-08)


### Bug Fixes

* side nav css (DEV-4725) ([#2220](https://github.com/dasch-swiss/dsp-das/issues/2220)) ([c12bb8f](https://github.com/dasch-swiss/dsp-das/commit/c12bb8fd3d40a038afc7ff6f32d5696ff3b9b4b6))


### Maintenances

* **deps-dev:** bump chai from 5.1.2 to 5.2.0 ([#2227](https://github.com/dasch-swiss/dsp-das/issues/2227)) ([4324382](https://github.com/dasch-swiss/dsp-das/commit/43243820dc3d4dadfcb0687922d2840dd9cfe6b3))
* **deps-dev:** bump prettier from 3.5.1 to 3.5.3 ([#2224](https://github.com/dasch-swiss/dsp-das/issues/2224)) ([ddc4e47](https://github.com/dasch-swiss/dsp-das/commit/ddc4e477ab45d081f79d4c6fc17da23cf1237bf6))
* **deps:** bump json2typescript from 1.5.1 to 1.6.1 ([#2226](https://github.com/dasch-swiss/dsp-das/issues/2226)) ([3be4f8b](https://github.com/dasch-swiss/dsp-das/commit/3be4f8bec7a79cb198df90d407651a9aa4c9cd39))
* **deps:** bump the grafana-deps group with 2 updates ([#2223](https://github.com/dasch-swiss/dsp-das/issues/2223)) ([973c7c4](https://github.com/dasch-swiss/dsp-das/commit/973c7c4a31ae6763a041421985828b87b6c1dc53))
* improve resource fetcher logic ([#2202](https://github.com/dasch-swiss/dsp-das/issues/2202)) ([dfedd05](https://github.com/dasch-swiss/dsp-das/commit/dfedd052ca3d8ab82ac7c12a5422988058d74b2b))
* use ReadResource when it's possible rather than DspResource. ([#2222](https://github.com/dasch-swiss/dsp-das/issues/2222)) ([2109943](https://github.com/dasch-swiss/dsp-das/commit/2109943068d2945c8f4893cd47a8deb94963e8d8))

## [11.29.0](https://github.com/dasch-swiss/dsp-das/compare/v11.28.0...v11.29.0) (2025-04-04)


### Enhancements

* only display active project tiles ([#2209](https://github.com/dasch-swiss/dsp-das/issues/2209)) ([5fae9b9](https://github.com/dasch-swiss/dsp-das/commit/5fae9b99571d1eb888b58a254ddfe2ce7762532a))
* only show annotations tab when there is an annotation to show ([#2208](https://github.com/dasch-swiss/dsp-das/issues/2208)) ([36337a4](https://github.com/dasch-swiss/dsp-das/commit/36337a4dade5eb01c63a14ae1f46f17734d27c9d))
* use dedicated  endpoint for querying incoming links instead of Gravsearch (DEV-4729) ([#2204](https://github.com/dasch-swiss/dsp-das/issues/2204)) ([13c514f](https://github.com/dasch-swiss/dsp-das/commit/13c514fd2b76f6ab8c796dcf49ce870fc0e67882))


### Bug Fixes

* align footnotes ([#2217](https://github.com/dasch-swiss/dsp-das/issues/2217)) ([d1b97e1](https://github.com/dasch-swiss/dsp-das/commit/d1b97e1ea9d1d325fe741f0f1653f1f92a892e37))
* footnotes display works again ([#2215](https://github.com/dasch-swiss/dsp-das/issues/2215)) ([f1e2488](https://github.com/dasch-swiss/dsp-das/commit/f1e2488b94ed340780d7bd98efa321554a85c5be))


### Maintenances

* **deps-dev:** bump @types/node from 20.17.24 to 20.17.28 in the types-deps group ([#2213](https://github.com/dasch-swiss/dsp-das/issues/2213)) ([0f660c9](https://github.com/dasch-swiss/dsp-das/commit/0f660c91b495da93228cc6eabddcaa2d3f2e3372))
* **deps-dev:** bump ts-jest from 29.2.6 to 29.3.0 in the jest-deps group ([#2211](https://github.com/dasch-swiss/dsp-das/issues/2211)) ([7dadd23](https://github.com/dasch-swiss/dsp-das/commit/7dadd2397a03a07536055632a676483c19c001d6))
* **deps:** bump @sentry/cli from 2.42.3 to 2.43.0 in the sentry-deps group ([#2212](https://github.com/dasch-swiss/dsp-das/issues/2212)) ([4bf48d1](https://github.com/dasch-swiss/dsp-das/commit/4bf48d1252e0e3960fe17b1d8c9c171dda26bfee))
* **deps:** bump axios and @openapitools/openapi-generator-cli ([#2206](https://github.com/dasch-swiss/dsp-das/issues/2206)) ([8e8b863](https://github.com/dasch-swiss/dsp-das/commit/8e8b86369c8590e3a30b5a606f993230779a4a46))
* move mathjax lib files ([#2219](https://github.com/dasch-swiss/dsp-das/issues/2219)) ([2470fd0](https://github.com/dasch-swiss/dsp-das/commit/2470fd0e8322f47997593c3118b1549546ebcd17))
* updating the file is done in replace-file-dialog. ([#2210](https://github.com/dasch-swiss/dsp-das/issues/2210)) ([6287663](https://github.com/dasch-swiss/dsp-das/commit/6287663488b4340a8c41bb75f43dac01254e2ea8))

## [11.28.0](https://github.com/dasch-swiss/dsp-das/compare/v11.27.0...v11.28.0) (2025-03-31)


### Enhancements

* Unify resource annotations wording (DEV-4393) ([#2188](https://github.com/dasch-swiss/dsp-das/issues/2188)) ([bc05517](https://github.com/dasch-swiss/dsp-das/commit/bc05517866593e3e7599cb6d2f21c4756e81f6f1))


### Bug Fixes

* adds sorting to project selectors (DEV-4626) ([#2170](https://github.com/dasch-swiss/dsp-das/issues/2170)) ([6a71b66](https://github.com/dasch-swiss/dsp-das/commit/6a71b667bb358998663dd50659c6e7dacf46a157))
* align buttons and icons (DEV-4384) ([#1929](https://github.com/dasch-swiss/dsp-das/issues/1929)) ([909d01a](https://github.com/dasch-swiss/dsp-das/commit/909d01a509542b52f998220364cbf7f713912897))
* change not system admin language (DEV-4707) ([#2197](https://github.com/dasch-swiss/dsp-das/issues/2197)) ([c3a01d3](https://github.com/dasch-swiss/dsp-das/commit/c3a01d34fe557f387a607672409d831d8f479e5b))
* class list item style (DEV-4629) ([#2164](https://github.com/dasch-swiss/dsp-das/issues/2164)) ([f5c887b](https://github.com/dasch-swiss/dsp-das/commit/f5c887b8603e454103698f6698b98609e706aaf7))
* hide/show button depending on the parent resources editing right… ([#2196](https://github.com/dasch-swiss/dsp-das/issues/2196)) ([875ba94](https://github.com/dasch-swiss/dsp-das/commit/875ba94f3773d2f176c48e50f72915fb01d6ebe5))
* open segment form as side dialog ([#2198](https://github.com/dasch-swiss/dsp-das/issues/2198)) ([b8f3c60](https://github.com/dasch-swiss/dsp-das/commit/b8f3c609d736fdd6f4dd5e3fe7a72c0634228885))
* prevents from creating linked resource with multiple attached projects (DEV-4557) ([#2126](https://github.com/dasch-swiss/dsp-das/issues/2126)) ([de16d6c](https://github.com/dasch-swiss/dsp-das/commit/de16d6ce03f9fedea19771a6045f386d644991f5))
* register custom icon ([#2205](https://github.com/dasch-swiss/dsp-das/issues/2205)) ([eae4abe](https://github.com/dasch-swiss/dsp-das/commit/eae4abe9b29e4b1d713f7647b3d837f0e87779a9))
* suspend user action (DEV-4603) ([#2171](https://github.com/dasch-swiss/dsp-das/issues/2171)) ([d4b6e44](https://github.com/dasch-swiss/dsp-das/commit/d4b6e44cc54f7b32da8644bfa407faa1136aa10c))
* translations (DEV-4726) ([#2203](https://github.com/dasch-swiss/dsp-das/issues/2203)) ([1b44368](https://github.com/dasch-swiss/dsp-das/commit/1b44368672ba1fd918bb205716373de10f76a907))
* video cinema mode (DEV-4668) ([#2199](https://github.com/dasch-swiss/dsp-das/issues/2199)) ([af5dd1e](https://github.com/dasch-swiss/dsp-das/commit/af5dd1e43eaa7ad8df6d28851fa130712a054cee))


### Maintenances

* create new resource-editor/properties-display lib ([#2200](https://github.com/dasch-swiss/dsp-das/issues/2200)) ([110bd15](https://github.com/dasch-swiss/dsp-das/commit/110bd15c6a5b77a25abbaae12801ce6a4c6de211))
* improve row styling of resource editor ([#2201](https://github.com/dasch-swiss/dsp-das/issues/2201)) ([d63c108](https://github.com/dasch-swiss/dsp-das/commit/d63c108e4135f4882a9218658714e6bab1749622))

## [11.27.0](https://github.com/dasch-swiss/dsp-das/compare/v11.26.3...v11.27.0) (2025-03-24)


### Enhancements

* add missing translations for EN, DE, FR and IT languages (DEV-4647) ([#2163](https://github.com/dasch-swiss/dsp-das/issues/2163)) ([2e43da7](https://github.com/dasch-swiss/dsp-das/commit/2e43da7c0e413de93d3bdfcd3fe2d87b4a77b91d))


### Bug Fixes

* adds autocomplete control for property list value in advanced search (DEV-4694) ([#2191](https://github.com/dasch-swiss/dsp-das/issues/2191)) ([513e02a](https://github.com/dasch-swiss/dsp-das/commit/513e02a3d25d9a3655bf1cb9272b282c774c59c4))
* fix resource permissions label translation (DEV-4708) ([#2185](https://github.com/dasch-swiss/dsp-das/issues/2185)) ([1fe197e](https://github.com/dasch-swiss/dsp-das/commit/1fe197ea096e62af76e8136ddce1ffb82b319acc))
* footnotes are displayed even wrapped (bold, italic, ..) ([#2189](https://github.com/dasch-swiss/dsp-das/issues/2189)) ([205b7f4](https://github.com/dasch-swiss/dsp-das/commit/205b7f4a03c37312187cd4f99f85ebb54d1a9ae4))
* selected ontology in advanced search (DEV-4696) ([#2180](https://github.com/dasch-swiss/dsp-das/issues/2180)) ([9ef0459](https://github.com/dasch-swiss/dsp-das/commit/9ef0459acf09ac6723e0c682c3b2dd7423a51bd1))
* updates resources count on resource deletion ([#2186](https://github.com/dasch-swiss/dsp-das/issues/2186)) ([006c01b](https://github.com/dasch-swiss/dsp-das/commit/006c01b6ce2935e56b7d337d34590235cc6dde22))


### Maintenances

* adapt to js lib new typing ([#2150](https://github.com/dasch-swiss/dsp-das/issues/2150)) ([b02753c](https://github.com/dasch-swiss/dsp-das/commit/b02753c773a78a8e4ac56830ea942e6cc80bd418))
* **deps-dev:** bump @typescript-eslint/utils from 8.26.0 to 8.26.1 ([#2184](https://github.com/dasch-swiss/dsp-das/issues/2184)) ([fee5133](https://github.com/dasch-swiss/dsp-das/commit/fee513383b8a7d14ac244868260a48051f6b501e))
* **deps:** bump @sentry/cli from 2.42.2 to 2.42.3 in the sentry-deps group ([#2183](https://github.com/dasch-swiss/dsp-das/issues/2183)) ([2228ed5](https://github.com/dasch-swiss/dsp-das/commit/2228ed54a67665e261ff6d4e25f8630ffa5bbb75))


### Documentation

* Add content about footnotes ([#2190](https://github.com/dasch-swiss/dsp-das/issues/2190)) ([2f44e89](https://github.com/dasch-swiss/dsp-das/commit/2f44e893a23b43ab9471e79ceb28378ac0bf389e))
* Add content about segment support ([#2175](https://github.com/dasch-swiss/dsp-das/issues/2175)) ([fb1778c](https://github.com/dasch-swiss/dsp-das/commit/fb1778c53d060372407c0639693ce590fcf63147))
* add legal settings ([#2192](https://github.com/dasch-swiss/dsp-das/issues/2192)) ([4621223](https://github.com/dasch-swiss/dsp-das/commit/46212230631fb9e31049f56b0321a9b932d99166))
* Add missing documentation about IIIF images ([#2174](https://github.com/dasch-swiss/dsp-das/issues/2174)) ([e373022](https://github.com/dasch-swiss/dsp-das/commit/e37302276f09c48aa5c126fdefb42ee5a3adbc00))

## [11.26.3](https://github.com/dasch-swiss/dsp-das/compare/v11.26.2...v11.26.3) (2025-03-17)


### Bug Fixes

* allows resource linking for project admin (DEV-4551) ([#2116](https://github.com/dasch-swiss/dsp-das/issues/2116)) ([9aa2f1a](https://github.com/dasch-swiss/dsp-das/commit/9aa2f1a801bde3f1d549e8e0ea8565fcc9cb7837))
* bring back, fix and improve some translations (DEV-4676) ([#2161](https://github.com/dasch-swiss/dsp-das/issues/2161)) ([68ebf71](https://github.com/dasch-swiss/dsp-das/commit/68ebf718c30a832acae70bc0673e89b746373ec1))
* displays property list child  items in advanced search (DEV-4694) ([#2173](https://github.com/dasch-swiss/dsp-das/issues/2173)) ([298106e](https://github.com/dasch-swiss/dsp-das/commit/298106ea08ee589b5724083f77e07676295914de))
* encode url ([#2158](https://github.com/dasch-swiss/dsp-das/issues/2158)) ([83fd37a](https://github.com/dasch-swiss/dsp-das/commit/83fd37a72247df2d537efc8301832706c04a7aca))
* incoming links not working properly when creating a new one ([#2176](https://github.com/dasch-swiss/dsp-das/issues/2176)) ([64788d9](https://github.com/dasch-swiss/dsp-das/commit/64788d9900af8a1a9ed014c42b3184818a0de2da))
* load ontology action (DEV-4608) ([#2162](https://github.com/dasch-swiss/dsp-das/issues/2162)) ([5dcd0e0](https://github.com/dasch-swiss/dsp-das/commit/5dcd0e0e902c95cca5f8e05d0aefd472a22de977))
* **ontology editor:** create page number as seqnum subproperty ([#2157](https://github.com/dasch-swiss/dsp-das/issues/2157)) ([3edce46](https://github.com/dasch-swiss/dsp-das/commit/3edce46c378a2d7fb005f07675c4b16271a8c95a))
* pass viewContainerRef (DEV-4671) ([#2154](https://github.com/dasch-swiss/dsp-das/issues/2154)) ([a0a0717](https://github.com/dasch-swiss/dsp-das/commit/a0a071765a245e3e42c0bcfb98cd8b456a82f15a))
* pendo only receives data from 'prod' ([#2160](https://github.com/dasch-swiss/dsp-das/issues/2160)) ([6fc9812](https://github.com/dasch-swiss/dsp-das/commit/6fc9812251c68ccefee8cad3221b8da98771a720))
* properties style alignment ([#2153](https://github.com/dasch-swiss/dsp-das/issues/2153)) ([9c495d2](https://github.com/dasch-swiss/dsp-das/commit/9c495d20420f02c1314da55bb7aa6be3ae077aa1))
* remove unused translations (DEV-4598) ([#2148](https://github.com/dasch-swiss/dsp-das/issues/2148)) ([3542562](https://github.com/dasch-swiss/dsp-das/commit/35425629754487beacdcc575b3a39f114691980c))
* set loading status ([#2155](https://github.com/dasch-swiss/dsp-das/issues/2155)) ([98ac9b3](https://github.com/dasch-swiss/dsp-das/commit/98ac9b369ff63fc4f20fa5ebbb53e44d645343f5))


### Maintenances

* add entries to Dependabot file ([#2141](https://github.com/dasch-swiss/dsp-das/issues/2141)) ([41640b6](https://github.com/dasch-swiss/dsp-das/commit/41640b6a14b4dbc8d6cfbc9f44f553234e58d6a2))
* change align-items values from start to flex-start ([#2156](https://github.com/dasch-swiss/dsp-das/issues/2156)) ([6e1bbba](https://github.com/dasch-swiss/dsp-das/commit/6e1bbba65107e6093fbf74adf4ec72412d194aac))
* **deps-dev:** bump @cypress/code-coverage from 3.13.11 to 3.13.12 in the test-coverage-deps group ([#2166](https://github.com/dasch-swiss/dsp-das/issues/2166)) ([86c4575](https://github.com/dasch-swiss/dsp-das/commit/86c45753760ee319996cd87227ecb8202c6a9b8f))
* **deps-dev:** bump @types/node from 20.17.19 to 20.17.23 in the types-deps group ([#2147](https://github.com/dasch-swiss/dsp-das/issues/2147)) ([b025f59](https://github.com/dasch-swiss/dsp-das/commit/b025f59c3a4c4be01ed90481898f798ca7a9ecaf))
* **deps-dev:** bump @types/node from 20.17.23 to 20.17.24 in the types-deps group ([#2165](https://github.com/dasch-swiss/dsp-das/issues/2165)) ([b9e8910](https://github.com/dasch-swiss/dsp-das/commit/b9e8910bcf724a3f25473ecdfa7253c5d1d967dc))
* **deps-dev:** bump @typescript-eslint/utils from 8.24.0 to 8.26.0 ([#2169](https://github.com/dasch-swiss/dsp-das/issues/2169)) ([e0da061](https://github.com/dasch-swiss/dsp-das/commit/e0da0614875deda4a077bf86e08bbe90685fe10c))
* **deps-dev:** bump autoprefixer from 10.4.20 to 10.4.21 ([#2168](https://github.com/dasch-swiss/dsp-das/issues/2168)) ([c2cbb88](https://github.com/dasch-swiss/dsp-das/commit/c2cbb8890f6bb5cd7d439b1d19072850629ff5ea))
* **deps-dev:** bump ng-mocks from 14.13.2 to 14.13.3 ([#2167](https://github.com/dasch-swiss/dsp-das/issues/2167)) ([11b0ec3](https://github.com/dasch-swiss/dsp-das/commit/11b0ec38be611c01c6552774c8cb6f05de9eb2a0))
* **deps-dev:** bump postcss from 8.5.2 to 8.5.3 in the postcss-deps group ([#2144](https://github.com/dasch-swiss/dsp-das/issues/2144)) ([95fdf7b](https://github.com/dasch-swiss/dsp-das/commit/95fdf7b8fe74dbecc467edfcb117396701858ee0))
* **deps-dev:** bump ts-jest from 29.2.5 to 29.2.6 in the jest-deps group ([#2143](https://github.com/dasch-swiss/dsp-das/issues/2143)) ([f3de978](https://github.com/dasch-swiss/dsp-das/commit/f3de9781b3113c40cbd5a52c99cb20d49d38dc7c))
* **deps:** bump @sentry/cli from 2.41.1 to 2.42.2 in the sentry-deps group ([#2145](https://github.com/dasch-swiss/dsp-das/issues/2145)) ([199aa1e](https://github.com/dasch-swiss/dsp-das/commit/199aa1e310ecc0d8b4f3f0c34f2dcebb0b0f398d))
* **deps:** bump the grafana-deps group with 2 updates ([#2142](https://github.com/dasch-swiss/dsp-das/issues/2142)) ([a07b14a](https://github.com/dasch-swiss/dsp-das/commit/a07b14a5978e2e79fe37b7d42f3512c46f2905c6))
* fix some tsc issues in resource editor ([#2132](https://github.com/dasch-swiss/dsp-das/issues/2132)) ([7866c88](https://github.com/dasch-swiss/dsp-das/commit/7866c88270052f93a420578a93111f959981cb41))
* move some user components to the right lib ([#2149](https://github.com/dasch-swiss/dsp-das/issues/2149)) ([2d09530](https://github.com/dasch-swiss/dsp-das/commit/2d09530ad7a09649b210f5656c7a2d379b1a4ec1))
* remove unused code ([#2151](https://github.com/dasch-swiss/dsp-das/issues/2151)) ([96d9dfb](https://github.com/dasch-swiss/dsp-das/commit/96d9dfbbe94d3cb211a11bb6a9fac547dd65326e))

## [11.26.2](https://github.com/dasch-swiss/dsp-das/compare/v11.26.1...v11.26.2) (2025-03-03)


### Bug Fixes

* compoundService reset on change of resource ([#2135](https://github.com/dasch-swiss/dsp-das/issues/2135)) ([768f687](https://github.com/dasch-swiss/dsp-das/commit/768f6872db350bdfcdab2be6a067248354f5bfdf))
* highlights value from route and redesign the properties in the resource editor ([#2134](https://github.com/dasch-swiss/dsp-das/issues/2134)) ([ac6186d](https://github.com/dasch-swiss/dsp-das/commit/ac6186d31509830ba5fef52b19852ae6a814fcb4))
* navigate after deletion ([#2125](https://github.com/dasch-swiss/dsp-das/issues/2125)) ([08ca25b](https://github.com/dasch-swiss/dsp-das/commit/08ca25b097426d1d7680490c3b0c5ae75fd3f881))
* resource editor manages its own resource deletion ([#2138](https://github.com/dasch-swiss/dsp-das/issues/2138)) ([097b620](https://github.com/dasch-swiss/dsp-das/commit/097b6207386d2aeeb676cb72d466480bd402393d))


### Maintenances

* e2e tests can have code coverage option ([#2127](https://github.com/dasch-swiss/dsp-das/issues/2127)) ([9930f7a](https://github.com/dasch-swiss/dsp-das/commit/9930f7a74b018de6f671b7979e3b18f1a470d5be))
* remove unused code ([#2137](https://github.com/dasch-swiss/dsp-das/issues/2137)) ([6c9d1b0](https://github.com/dasch-swiss/dsp-das/commit/6c9d1b01cd59e55c77087299f8490ffe43db73a7))
* remove unused route ([#2139](https://github.com/dasch-swiss/dsp-das/issues/2139)) ([593c19d](https://github.com/dasch-swiss/dsp-das/commit/593c19d9aef5ea58076b40b5d07928f0f527a024))

## [11.26.1](https://github.com/dasch-swiss/dsp-das/compare/v11.26.0...v11.26.1) (2025-02-24)


### Bug Fixes

* can navigate to internal links ([#2133](https://github.com/dasch-swiss/dsp-das/issues/2133)) ([9574905](https://github.com/dasch-swiss/dsp-das/commit/957490523f76f1b03d0a8fda1063b875af7adeba))
* incoming links update properly ([#2130](https://github.com/dasch-swiss/dsp-das/issues/2130)) ([d1731d8](https://github.com/dasch-swiss/dsp-das/commit/d1731d83a202b63efcbc2532ec3d838fd53b0bc2))
* loading is happening inside the incoming links property row ([#2128](https://github.com/dasch-swiss/dsp-das/issues/2128)) ([c2e7020](https://github.com/dasch-swiss/dsp-das/commit/c2e702016ab08bc1548b5a4bf3472805482f2548))
* select search (DEV-4498) ([#2129](https://github.com/dasch-swiss/dsp-das/issues/2129)) ([fe8e6b7](https://github.com/dasch-swiss/dsp-das/commit/fe8e6b71393afa89d471299d8e944f6efa8529ed))


### Maintenances

* **deps-dev:** bump @types/jasmine from 4.6.4 to 4.6.5 in the jasmine-karma-deps group ([#2118](https://github.com/dasch-swiss/dsp-das/issues/2118)) ([61e1356](https://github.com/dasch-swiss/dsp-das/commit/61e13566299496875b0b5aff87bac31ca680df81))
* **deps-dev:** bump @types/node from 20.17.17 to 20.17.19 in the types-deps group ([#2120](https://github.com/dasch-swiss/dsp-das/issues/2120)) ([db6a742](https://github.com/dasch-swiss/dsp-das/commit/db6a7423df5d395b72e72db9b9ce5c2963a7c7b0))
* **deps-dev:** bump postcss from 8.5.1 to 8.5.2 in the postcss-deps group ([#2119](https://github.com/dasch-swiss/dsp-das/issues/2119)) ([88b6f8a](https://github.com/dasch-swiss/dsp-das/commit/88b6f8ac6c54cffd3dae68aa8c691dd2ba85e1cf))
* **deps-dev:** bump prettier from 3.5.0 to 3.5.1 ([#2121](https://github.com/dasch-swiss/dsp-das/issues/2121)) ([3975ec5](https://github.com/dasch-swiss/dsp-das/commit/3975ec5b1887e2b145f39ebb810feafaf566cee4))

## [11.26.0](https://github.com/dasch-swiss/dsp-das/compare/v11.25.1...v11.26.0) (2025-02-17)


### Enhancements

* adds mat autocomplete control to the advanced search (DEV-4498) ([#2101](https://github.com/dasch-swiss/dsp-das/issues/2101)) ([81f7f78](https://github.com/dasch-swiss/dsp-das/commit/81f7f78c4244fa8efa0d69a1fb7d6c0a4e5f4d6e))


### Bug Fixes

* does not display empty rows ([#2122](https://github.com/dasch-swiss/dsp-das/issues/2122)) ([f042d0f](https://github.com/dasch-swiss/dsp-das/commit/f042d0f8a631918a198921115be842db823a934a))
* json parsing issue in en.json ([#2117](https://github.com/dasch-swiss/dsp-das/issues/2117)) ([5e5d22a](https://github.com/dasch-swiss/dsp-das/commit/5e5d22a3f8dc28fa8d77ae8a203c499044ac3d3f))
* link value style is consistent with the other select areas ([#2113](https://github.com/dasch-swiss/dsp-das/issues/2113)) ([3e654b6](https://github.com/dasch-swiss/dsp-das/commit/3e654b697db3e31a9fa49a1a6381962d0e2e454a))
* paging of incoming links works again ([#2108](https://github.com/dasch-swiss/dsp-das/issues/2108)) ([3e26477](https://github.com/dasch-swiss/dsp-das/commit/3e26477cc1d06f5fb5326138030a64d954e3392f))
* show delete resource value bubble icon permissions (DEV-4564) ([#2090](https://github.com/dasch-swiss/dsp-das/issues/2090)) ([6ca8378](https://github.com/dasch-swiss/dsp-das/commit/6ca83783fd438c45faab075287d559e509c87510))
* split area container (DEV-4577) ([#2107](https://github.com/dasch-swiss/dsp-das/issues/2107)) ([2247444](https://github.com/dasch-swiss/dsp-das/commit/224744438eb25f790472f4515a78a21e12399138))
* update footnote plugin (ckeditor5) to 2.1.5 ([#2096](https://github.com/dasch-swiss/dsp-das/issues/2096)) ([28e249f](https://github.com/dasch-swiss/dsp-das/commit/28e249f5bf83479f35ca49d7a614cba929b4482e))


### Maintenances

* add CODEOWNERS file ([#2095](https://github.com/dasch-swiss/dsp-das/issues/2095)) ([03a4747](https://github.com/dasch-swiss/dsp-das/commit/03a4747e25efca76c5194a7339d189d2b244f4c1))
* add environments list excluded from tracking by Sentry ([#2102](https://github.com/dasch-swiss/dsp-das/issues/2102)) ([8632ff3](https://github.com/dasch-swiss/dsp-das/commit/8632ff3dd0949593b7f0b4bab4e39a128490627e))
* add tsc command to nx projects ([#2097](https://github.com/dasch-swiss/dsp-das/issues/2097)) ([672009d](https://github.com/dasch-swiss/dsp-das/commit/672009d6b352b9ec8f11a11f87ba67aba4e02b8d))
* **deps-dev:** bump @types/node from 20.17.16 to 20.17.17 in the types-deps group ([#2092](https://github.com/dasch-swiss/dsp-das/issues/2092)) ([bebc116](https://github.com/dasch-swiss/dsp-das/commit/bebc116cb18db6252ea672d350d873daf8c7eb68))
* **deps-dev:** bump @typescript-eslint/utils from 8.22.0 to 8.24.0 ([#2099](https://github.com/dasch-swiss/dsp-das/issues/2099)) ([cae2ffa](https://github.com/dasch-swiss/dsp-das/commit/cae2ffa752a302de02861b195ed1a5509afcc2b5))
* **deps-dev:** bump prettier from 3.4.2 to 3.5.0 ([#2094](https://github.com/dasch-swiss/dsp-das/issues/2094)) ([8e44e92](https://github.com/dasch-swiss/dsp-das/commit/8e44e924f209e522e01658d3bc28f540d645dadc))
* **deps:** bump the grafana-deps group across 1 directory with 2 updates ([#2100](https://github.com/dasch-swiss/dsp-das/issues/2100)) ([6a8d407](https://github.com/dasch-swiss/dsp-das/commit/6a8d407a5f1547df9692e64032a35e8502ff7d4e))
* path to generate openapi was broken ([#2114](https://github.com/dasch-swiss/dsp-das/issues/2114)) ([9ebf9ec](https://github.com/dasch-swiss/dsp-das/commit/9ebf9ec4fdaa843615368f7298d929e47d33c67c))
* remove settings nx library and move files to project library ([#2106](https://github.com/dasch-swiss/dsp-das/issues/2106)) ([204eb32](https://github.com/dasch-swiss/dsp-das/commit/204eb32f38147f065f5e753782d259fdefa1ac1e))
* remove unused code ([#2112](https://github.com/dasch-swiss/dsp-das/issues/2112)) ([79a3812](https://github.com/dasch-swiss/dsp-das/commit/79a38124622570c144319c6b34c4bfa47c4a9a86))
* update openApi generated code to 2.1.15 ([#2115](https://github.com/dasch-swiss/dsp-das/issues/2115)) ([5670459](https://github.com/dasch-swiss/dsp-das/commit/56704593d9980930ef6a7cb6bf7a3c69f25a9378))


### Tests

* remove not reliable footnote test ([#2109](https://github.com/dasch-swiss/dsp-das/issues/2109)) ([c12b8ea](https://github.com/dasch-swiss/dsp-das/commit/c12b8ea419cb759a6fb493ba4364a9ff32b3d90b))

## [11.25.1](https://github.com/dasch-swiss/dsp-das/compare/v11.25.0...v11.25.1) (2025-02-10)


### Bug Fixes

* footnotes escape html only once ([#2088](https://github.com/dasch-swiss/dsp-das/issues/2088)) ([cc85f14](https://github.com/dasch-swiss/dsp-das/commit/cc85f148233f416cd21ade77672d939e09866b8e))
* internal links and external work with ckeditor footnotes  ([#2084](https://github.com/dasch-swiss/dsp-das/issues/2084)) ([58676b9](https://github.com/dasch-swiss/dsp-das/commit/58676b96e4f8dca1083c94284fee7ec15287cb39))
* selected region click only fires when a region iri is found ([#2089](https://github.com/dasch-swiss/dsp-das/issues/2089)) ([5bdb9fc](https://github.com/dasch-swiss/dsp-das/commit/5bdb9fcf548324856df7636014610fce037f5927))


### Maintenances

* **deps:** bump the grafana-deps group across 1 directory with 2 updates ([#2080](https://github.com/dasch-swiss/dsp-das/issues/2080)) ([27165aa](https://github.com/dasch-swiss/dsp-das/commit/27165aa05ad4629583045a00a5aeb2abfaf01c9d))
* remove unused variables ([#2086](https://github.com/dasch-swiss/dsp-das/issues/2086)) ([8c72abc](https://github.com/dasch-swiss/dsp-das/commit/8c72abc74043d533ab769e62d0aa64eaa7dced6d))
* replace internal links with pipe rather than directive  ([#2082](https://github.com/dasch-swiss/dsp-das/issues/2082)) ([80d5c0b](https://github.com/dasch-swiss/dsp-das/commit/80d5c0bcf45d3acbcc6466cf75d3812846539f18))
* update github/codeql-action to v3 ([#2087](https://github.com/dasch-swiss/dsp-das/issues/2087)) ([4af3800](https://github.com/dasch-swiss/dsp-das/commit/4af38005dafb292cc56a881d980da5dbc8e36d94))

## [11.25.0](https://github.com/dasch-swiss/dsp-das/compare/v11.24.0...v11.25.0) (2025-02-04)


### Enhancements

* reimplement a progress indicator (DEV-4544) ([#2076](https://github.com/dasch-swiss/dsp-das/issues/2076)) ([2d27657](https://github.com/dasch-swiss/dsp-das/commit/2d27657d058c4cb3cf37ade37b16771904db91d2))


### Bug Fixes

* rollback ckeditor5 version to 2.0.0 ([#2079](https://github.com/dasch-swiss/dsp-das/issues/2079)) ([e3d582a](https://github.com/dasch-swiss/dsp-das/commit/e3d582aa5afdf84ebe433a3577482202958e552f))


### Maintenances

* remove useless errors ([#2075](https://github.com/dasch-swiss/dsp-das/issues/2075)) ([bc69443](https://github.com/dasch-swiss/dsp-das/commit/bc69443ef2e505bb39d9dd2e238f66aa5caa3e70))


### Tests

* skip footnote test ([#2081](https://github.com/dasch-swiss/dsp-das/issues/2081)) ([dea09c0](https://github.com/dasch-swiss/dsp-das/commit/dea09c0cd35162bd26b7e4350f49e583439b89f0))

## [11.24.0](https://github.com/dasch-swiss/dsp-das/compare/v11.23.0...v11.24.0) (2025-02-03)


### Enhancements

* add footnotes functionnality to richtext ([#2071](https://github.com/dasch-swiss/dsp-das/issues/2071)) ([d8b71d7](https://github.com/dasch-swiss/dsp-das/commit/d8b71d76976c6795b38c487b26ebac36806fac05))


### Bug Fixes

* detect changes in Archive Component ([#2066](https://github.com/dasch-swiss/dsp-das/issues/2066)) ([82b3045](https://github.com/dasch-swiss/dsp-das/commit/82b304514fbb2be6eb1a1338c2739f001bcb50fd))
* jumps to selected annotation region (DEV-4542) ([#2074](https://github.com/dasch-swiss/dsp-das/issues/2074)) ([d7f48a6](https://github.com/dasch-swiss/dsp-das/commit/d7f48a67cb0d248dce46544cfabe11cb7a5079fb))
* remove side gap from main content (DEV-3756) ([#2068](https://github.com/dasch-swiss/dsp-das/issues/2068)) ([acdcbc9](https://github.com/dasch-swiss/dsp-das/commit/acdcbc9a99acfd0d9123c9417b7dff7ec0d270dd))
* rollback ckeditor version to not include footnotes plugin ([#2073](https://github.com/dasch-swiss/dsp-das/issues/2073)) ([e0f721b](https://github.com/dasch-swiss/dsp-das/commit/e0f721b735aeb351e11871dd434bfdcd8a11483c))
* standoff links work again ([#2072](https://github.com/dasch-swiss/dsp-das/issues/2072)) ([1ce0477](https://github.com/dasch-swiss/dsp-das/commit/1ce0477c86516fd2ab36fd120db096c3775ab3a6))
* update paginator style ([#2069](https://github.com/dasch-swiss/dsp-das/issues/2069)) ([057f16c](https://github.com/dasch-swiss/dsp-das/commit/057f16c6806f29120ad04c847d3f3b2a496e3f5d))


### Maintenances

* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.15.3 to 2.16.3 ([#2064](https://github.com/dasch-swiss/dsp-das/issues/2064)) ([8039d66](https://github.com/dasch-swiss/dsp-das/commit/8039d661524163d06c9744cd96f02fe4d831f493))
* **deps-dev:** bump @types/node from 20.17.14 to 20.17.16 in the types-deps group ([#2063](https://github.com/dasch-swiss/dsp-das/issues/2063)) ([8fb321c](https://github.com/dasch-swiss/dsp-das/commit/8fb321cf032dffbecf5d8950cc3c50f67d774f5f))
* selectors all start with app- instead of dasch-swiss ([#2060](https://github.com/dasch-swiss/dsp-das/issues/2060)) ([3dc5364](https://github.com/dasch-swiss/dsp-das/commit/3dc5364c643d89a0fea349764492a3d63d4d4124))
* selectors are one liner when possible ([#2062](https://github.com/dasch-swiss/dsp-das/issues/2062)) ([7ebac68](https://github.com/dasch-swiss/dsp-das/commit/7ebac68a472ffdb856601b0b9d0520cfedccbda7))


### Tests

* remove user from a project (DEV-2328) ([#2067](https://github.com/dasch-swiss/dsp-das/issues/2067)) ([07a8dc4](https://github.com/dasch-swiss/dsp-das/commit/07a8dc43c438c5c94ed28ad80a090b5d479ec271))

## [11.23.0](https://github.com/dasch-swiss/dsp-das/compare/v11.22.6...v11.23.0) (2025-01-27)


### Enhancements

* improve paging of search results (DEV-2468) ([#1995](https://github.com/dasch-swiss/dsp-das/issues/1995)) ([8c9d77c](https://github.com/dasch-swiss/dsp-das/commit/8c9d77cfee2004687d76480d3d5b068d4e9346d2))


### Bug Fixes

* cardinalities change in resource class info component (DEV-4514) ([#2052](https://github.com/dasch-swiss/dsp-das/issues/2052)) ([bca5922](https://github.com/dasch-swiss/dsp-das/commit/bca5922ccb1663cd3e0e3216e8f156426ca6b258))
* remove problematic and unused property (DEV-4513) ([#2044](https://github.com/dasch-swiss/dsp-das/issues/2044)) ([b35f9fe](https://github.com/dasch-swiss/dsp-das/commit/b35f9fe3b6af78b8ea4e62d66f6475af23937f05))
* **still image:** drawing a region does not break mouse nav on canvas (DEV-4445) ([#2024](https://github.com/dasch-swiss/dsp-das/issues/2024)) ([c7fb551](https://github.com/dasch-swiss/dsp-das/commit/c7fb55115ed5df07b2a19d39aeac0e4d421030c4))
* use getters (DEV-4507) ([#2050](https://github.com/dasch-swiss/dsp-das/issues/2050)) ([44fbbe4](https://github.com/dasch-swiss/dsp-das/commit/44fbbe42e39b6a4f4e0ddbfc26318e9cea18b0b3))


### Maintenances

* add more specific rule for [@angular-devkit](https://github.com/angular-devkit) ([#2055](https://github.com/dasch-swiss/dsp-das/issues/2055)) ([ab7b6d9](https://github.com/dasch-swiss/dsp-das/commit/ab7b6d9b881415c5ea582f21143489e8337e8b2c))
* **deps-dev:** bump @types/node from 20.17.12 to 20.17.14 in the types-deps group ([#2048](https://github.com/dasch-swiss/dsp-das/issues/2048)) ([ac7d616](https://github.com/dasch-swiss/dsp-das/commit/ac7d6165503f0f9dd1312b6e14dda8a21f4ea1fd))
* **deps-dev:** bump @typescript-eslint/utils from 8.20.0 to 8.21.0 ([#2057](https://github.com/dasch-swiss/dsp-das/issues/2057)) ([df2f899](https://github.com/dasch-swiss/dsp-das/commit/df2f89905f7c7ef36845be2fb019722caf645109))
* **deps-dev:** bump eslint-plugin-prettier from 5.2.1 to 5.2.3 ([#2058](https://github.com/dasch-swiss/dsp-das/issues/2058)) ([8d961bf](https://github.com/dasch-swiss/dsp-das/commit/8d961bf2b7532d8bb2c7bf61ff6f16565aeb4e05))
* **deps-dev:** bump undici from 5.28.4 to 5.28.5 ([#2053](https://github.com/dasch-swiss/dsp-das/issues/2053)) ([29d440e](https://github.com/dasch-swiss/dsp-das/commit/29d440e5a69ad950a22eabb016f283fda53c28d2))
* **deps:** bump @sentry/cli from 2.40.0 to 2.41.0 in the sentry-deps group ([#2047](https://github.com/dasch-swiss/dsp-das/issues/2047)) ([7a3e55d](https://github.com/dasch-swiss/dsp-das/commit/7a3e55daea096bd5b6e219da02af5e3f095d307f))
* **deps:** bump @sentry/cli from 2.41.0 to 2.41.1 in the sentry-deps group ([#2056](https://github.com/dasch-swiss/dsp-das/issues/2056)) ([6a34e40](https://github.com/dasch-swiss/dsp-das/commit/6a34e40781abfc5cb4768bcc82c756cde7bb4878))
* **deps:** bump the grafana-deps group with 2 updates ([#2046](https://github.com/dasch-swiss/dsp-das/issues/2046)) ([85bf73a](https://github.com/dasch-swiss/dsp-das/commit/85bf73abc17ce7d0e7ec8dffd8c95280723960ed))
* group nx libs ([#2041](https://github.com/dasch-swiss/dsp-das/issues/2041)) ([1cbcd39](https://github.com/dasch-swiss/dsp-das/commit/1cbcd39843282c9c0b851f977b90d12caf9a6c65))


### Documentation

* add all class types to user guide ([#2042](https://github.com/dasch-swiss/dsp-das/issues/2042)) ([81b19db](https://github.com/dasch-swiss/dsp-das/commit/81b19dba9e4c3acba9e3fde1bab181f51e33050c))
* add explanation for classes and subclasses ([#2043](https://github.com/dasch-swiss/dsp-das/issues/2043)) ([b310318](https://github.com/dasch-swiss/dsp-das/commit/b310318bd24f8e47f28c2bbbd93151a301b846e7))


### Tests

* resource project admin e2e tests with populated data (DEV-4438) ([#2027](https://github.com/dasch-swiss/dsp-das/issues/2027)) ([a192978](https://github.com/dasch-swiss/dsp-das/commit/a192978fb55eee40e8b9dcf0ccaa2a484bf7bf6d))

## [11.22.6](https://github.com/dasch-swiss/dsp-das/compare/v11.22.5...v11.22.6) (2025-01-15)


### Bug Fixes

* advanced search mat select controls (DEV-4498) ([#2035](https://github.com/dasch-swiss/dsp-das/issues/2035)) ([9702e36](https://github.com/dasch-swiss/dsp-das/commit/9702e3689a02d8476049694f9e083209986c6d27))
* each haslinktoclass property is displayed as linked resource ([#2038](https://github.com/dasch-swiss/dsp-das/issues/2038)) ([bb9d254](https://github.com/dasch-swiss/dsp-das/commit/bb9d2549e8f834da1e3cadc18cd551c98bec3e7d))


### Maintenances

* **deps-dev:** bump @typescript-eslint/utils from 8.19.1 to 8.20.0 ([#2040](https://github.com/dasch-swiss/dsp-das/issues/2040)) ([87f3f6f](https://github.com/dasch-swiss/dsp-das/commit/87f3f6ff9736490b960b1b27256be6d2655277ea))
* **deps-dev:** bump ng-mocks from 14.13.1 to 14.13.2 ([#2034](https://github.com/dasch-swiss/dsp-das/issues/2034)) ([c83af92](https://github.com/dasch-swiss/dsp-das/commit/c83af92b3ba640328f6cf51229d04ac25e927f15))
* **deps-dev:** bump postcss from 8.4.49 to 8.5.1 in the postcss-deps group ([#2039](https://github.com/dasch-swiss/dsp-das/issues/2039)) ([01681c4](https://github.com/dasch-swiss/dsp-das/commit/01681c4189c94384e81a4b401aa3549269c6a89b))
* **deps:** bump @sentry/angular-ivy from 7.120.2 to 7.120.3 in the sentry-deps group ([#2033](https://github.com/dasch-swiss/dsp-das/issues/2033)) ([4b477ca](https://github.com/dasch-swiss/dsp-das/commit/4b477cad8a8947d43b5c8d2eb8dfbb525ae8e3d5))
* fix angular-eslint versions and bump node.js on the CLI to v20.9.0 ([#2037](https://github.com/dasch-swiss/dsp-das/issues/2037)) ([8dcdb52](https://github.com/dasch-swiss/dsp-das/commit/8dcdb52ceea86449aeed77795728782b7e0cfe88))
* move api, open-api, analytics, string literal nx libs ([#2025](https://github.com/dasch-swiss/dsp-das/issues/2025)) ([5600339](https://github.com/dasch-swiss/dsp-das/commit/5600339e570589b48e82407f5c87e2d0a40781f2))

## [11.22.5](https://github.com/dasch-swiss/dsp-das/compare/v11.22.4...v11.22.5) (2025-01-10)


### Bug Fixes

* CORS for external resources in OSD viewer (dev-4482) ([#2022](https://github.com/dasch-swiss/dsp-das/issues/2022)) ([1ec12e1](https://github.com/dasch-swiss/dsp-das/commit/1ec12e1d3b9decf7a84bd8c529d60375582b268a))
* make ontology class list numbers smaller (DEV -4444) ([#2031](https://github.com/dasch-swiss/dsp-das/issues/2031)) ([1df4483](https://github.com/dasch-swiss/dsp-das/commit/1df448399d679d6d48d4ae2cf046df538058fb9f))
* update Google Maps pin to properly show new location (DEV-4483) ([#2029](https://github.com/dasch-swiss/dsp-das/issues/2029)) ([081ec22](https://github.com/dasch-swiss/dsp-das/commit/081ec22751fcc14ba28ad737948b3935fe81ce38))


### Maintenances

* decrease Dependabot PRs number and interval ([#2030](https://github.com/dasch-swiss/dsp-das/issues/2030)) ([8126503](https://github.com/dasch-swiss/dsp-das/commit/81265031d6c9e06db6904901572f69fa006b153e))
* **deps-dev:** bump @types/node from 20.17.10 to 20.17.11 in the types-deps group ([#2020](https://github.com/dasch-swiss/dsp-das/issues/2020)) ([672beca](https://github.com/dasch-swiss/dsp-das/commit/672becae58455c3c58d29e8bfa1bf92cd94ad438))
* **deps-dev:** bump @types/node from 20.17.11 to 20.17.12 in the types-deps group ([#2023](https://github.com/dasch-swiss/dsp-das/issues/2023)) ([ced7ead](https://github.com/dasch-swiss/dsp-das/commit/ced7eadce1637e242692985ae22b8cef0933b36d))
* **deps-dev:** bump @types/node from 20.17.9 to 20.17.10 ([#2005](https://github.com/dasch-swiss/dsp-das/issues/2005)) ([2688f85](https://github.com/dasch-swiss/dsp-das/commit/2688f85742d53d39e9a930fe31fde9f82a9993c9))
* **deps-dev:** bump @typescript-eslint/utils from 8.17.0 to 8.19.0 ([#2019](https://github.com/dasch-swiss/dsp-das/issues/2019)) ([3443738](https://github.com/dasch-swiss/dsp-das/commit/34437386ab16625f9876068281b55387ace1ba21))
* **deps-dev:** bump @typescript-eslint/utils from 8.19.0 to 8.19.1 ([#2026](https://github.com/dasch-swiss/dsp-das/issues/2026)) ([3090641](https://github.com/dasch-swiss/dsp-das/commit/30906414c349b4a6541fe2057eff3ee060ffe266))
* **deps-dev:** bump cypress from 13.16.1 to 13.17.0 ([#2017](https://github.com/dasch-swiss/dsp-das/issues/2017)) ([3b6a31e](https://github.com/dasch-swiss/dsp-das/commit/3b6a31ecf7b74fc86f6202ad369fa96f84bcf1f3))
* **deps-dev:** bump karma-chrome-launcher from 3.1.1 to 3.2.0 in the jasmine-karma-deps group ([#2016](https://github.com/dasch-swiss/dsp-das/issues/2016)) ([a7aed40](https://github.com/dasch-swiss/dsp-das/commit/a7aed4007df9998f252c8e11760c09c8f9139a4b))
* **deps:** bump @sentry/angular-ivy from 7.120.1 to 7.120.2 ([#2009](https://github.com/dasch-swiss/dsp-das/issues/2009)) ([d5bade4](https://github.com/dasch-swiss/dsp-das/commit/d5bade476e8a2fe2b2c5867b82a77a99256a38ed))
* **deps:** bump @sentry/cli from 2.39.1 to 2.40.0 in the sentry-deps group ([#2021](https://github.com/dasch-swiss/dsp-das/issues/2021)) ([c375c21](https://github.com/dasch-swiss/dsp-das/commit/c375c21d7017d9721be4cf0c9f6f232427a5d2f5))
* **deps:** bump core-js from 3.39.0 to 3.40.0 ([#2028](https://github.com/dasch-swiss/dsp-das/issues/2028)) ([0c5e980](https://github.com/dasch-swiss/dsp-das/commit/0c5e98019aa6fc820893a401118d0e13c331e960))
* **deps:** bump zod from 3.23.8 to 3.24.1 ([#2002](https://github.com/dasch-swiss/dsp-das/issues/2002)) ([6743623](https://github.com/dasch-swiss/dsp-das/commit/6743623187821e90cd350dfb50b96930107da731))
* divide packages into Dependabot groups ([#2007](https://github.com/dasch-swiss/dsp-das/issues/2007)) ([3d75fab](https://github.com/dasch-swiss/dsp-das/commit/3d75faba2d7a50ca824d1628953b6a6c75bf1182))

## [11.22.4](https://github.com/dasch-swiss/dsp-das/compare/v11.22.3...v11.22.4) (2024-12-17)


### Bug Fixes

* file name decoding from response headers (DEV-4401) ([#1996](https://github.com/dasch-swiss/dsp-das/issues/1996)) ([07b003f](https://github.com/dasch-swiss/dsp-das/commit/07b003f7e6f6c29253bf6bb340b67e3b07354af3))
* project linting (DEV-4446) ([#1973](https://github.com/dasch-swiss/dsp-das/issues/1973)) ([9b2cbb5](https://github.com/dasch-swiss/dsp-das/commit/9b2cbb56402429ab09e9b84d89e9f88b6e24a5e8))
* save and replace external IIIF image (DEV-4227) ([#2013](https://github.com/dasch-swiss/dsp-das/issues/2013)) ([e844083](https://github.com/dasch-swiss/dsp-das/commit/e8440838d8ebb28480ecb24cd1f540fccf2ab264))
* update annotations tab when switching to a compound without page (DEV-4171) ([#1997](https://github.com/dasch-swiss/dsp-das/issues/1997)) ([1f1b80a](https://github.com/dasch-swiss/dsp-das/commit/1f1b80a93e4e113f3a75b11c0586b93be4a08b98))


### Maintenances

* improve Dependabot rules and grouping ([#2003](https://github.com/dasch-swiss/dsp-das/issues/2003)) ([790f74b](https://github.com/dasch-swiss/dsp-das/commit/790f74b8a519b3329c18feade58428f7f033d66d))
* update DaSCH address (DEV-4440) ([#2008](https://github.com/dasch-swiss/dsp-das/issues/2008)) ([8428d77](https://github.com/dasch-swiss/dsp-das/commit/8428d77177408d6138bf85637dd0b61b18f511e0))
* update nx to v19.0.8 ([#1983](https://github.com/dasch-swiss/dsp-das/issues/1983)) ([ffecefd](https://github.com/dasch-swiss/dsp-das/commit/ffecefd24036d6057183d2e69c29b8caa380b74e))

## [11.22.3](https://github.com/dasch-swiss/dsp-das/compare/v11.22.2...v11.22.3) (2024-12-09)


### Bug Fixes

* advanced search results for specific project (DEV-4326) ([#1902](https://github.com/dasch-swiss/dsp-das/issues/1902)) ([77365b9](https://github.com/dasch-swiss/dsp-das/commit/77365b9cedaf26eb77975042d33d64c4b8928045))
* allows to download original asset (DEV-4402) ([#1953](https://github.com/dasch-swiss/dsp-das/issues/1953)) ([517bceb](https://github.com/dasch-swiss/dsp-das/commit/517bcebd1f1dbc45e41218585bdebf02b59d38a2))
* close edit state of values on save and after resource changes (DEV-4372) ([#1899](https://github.com/dasch-swiss/dsp-das/issues/1899)) ([d16ab47](https://github.com/dasch-swiss/dsp-das/commit/d16ab47cf5f11c9b35f35ccfaa3b47fff7d0e4ee))
* create resource class default data (DEV-4377) ([#1917](https://github.com/dasch-swiss/dsp-das/issues/1917)) ([a9e092f](https://github.com/dasch-swiss/dsp-das/commit/a9e092ff61f077ea8bf493592730d56cf22d1b73))
* display compound without incoming resources, i.e. a book without pages (DEV-4171) ([#1928](https://github.com/dasch-swiss/dsp-das/issues/1928)) ([f5dc69a](https://github.com/dasch-swiss/dsp-das/commit/f5dc69a4378eb87bb918edda2bfddd4d883b0840))
* get the template on changes (DEV-4228) ([#1963](https://github.com/dasch-swiss/dsp-das/issues/1963)) ([8267306](https://github.com/dasch-swiss/dsp-das/commit/82673060f6b9c82c9456ad02e2445b06508aa2ad))
* linked property label (#DEV-4379) ([#1904](https://github.com/dasch-swiss/dsp-das/issues/1904)) ([6533df3](https://github.com/dasch-swiss/dsp-das/commit/6533df375e2794657b4473b0bcc5f0871f971071))
* prevents still image component from crashing when image is not p… ([#1971](https://github.com/dasch-swiss/dsp-das/issues/1971)) ([6e4e035](https://github.com/dasch-swiss/dsp-das/commit/6e4e0357c72195d7974412431d8c959a115be3f1))
* removed withCredentials in representation service ([#1965](https://github.com/dasch-swiss/dsp-das/issues/1965)) ([3b0feab](https://github.com/dasch-swiss/dsp-das/commit/3b0feabd63ea0ec193afcbc4a7981737e209f2ef))
* reset zoom (DEV-4376) ([#1914](https://github.com/dasch-swiss/dsp-das/issues/1914)) ([6ef3507](https://github.com/dasch-swiss/dsp-das/commit/6ef3507c980cbb231782d88632acfdb7df7a5d20))
* reusable list item form validation (DEV-4374) ([#1969](https://github.com/dasch-swiss/dsp-das/issues/1969)) ([70dfdc3](https://github.com/dasch-swiss/dsp-das/commit/70dfdc30972e6cb5606446b758d0217336c0cb9f))
* segment creation dialog is a side dialog ([#1903](https://github.com/dasch-swiss/dsp-das/issues/1903)) ([9c1ebab](https://github.com/dasch-swiss/dsp-das/commit/9c1ebab884613bca5678890f625da019bc75a28d))
* use correct class and translate the label (DEV-4373) ([#1922](https://github.com/dasch-swiss/dsp-das/issues/1922)) ([b1ae8b0](https://github.com/dasch-swiss/dsp-das/commit/b1ae8b06aff5305e86f1b261a9c73e699e7a7749))


### Maintenances

* add 409 error handling ([#1923](https://github.com/dasch-swiss/dsp-das/issues/1923)) ([378ec69](https://github.com/dasch-swiss/dsp-das/commit/378ec6942e709515bc8b76e6f39715417c35d0ee))
* add ckeditor5-custom-build to dependabot ignored list ([#1930](https://github.com/dasch-swiss/dsp-das/issues/1930)) ([a554717](https://github.com/dasch-swiss/dsp-das/commit/a554717a29ff943241f242f40698a17c12396f99))
* cleanup legacy and unused (DEV-4368) ([#1891](https://github.com/dasch-swiss/dsp-das/issues/1891)) ([4da6a85](https://github.com/dasch-swiss/dsp-das/commit/4da6a85d5cbb9e5e97dead4411f9c1e12109a5c7))
* **deps-dev:** bump @angular-eslint/eslint-plugin from 17.2.1 to 17.5.3 ([#1939](https://github.com/dasch-swiss/dsp-das/issues/1939)) ([6f19a6e](https://github.com/dasch-swiss/dsp-das/commit/6f19a6edc52fdcb81ab216c0e1c4e81e45356e94))
* **deps-dev:** bump @angular-eslint/eslint-plugin-template from 16.0.2 to 16.3.1 ([#1937](https://github.com/dasch-swiss/dsp-das/issues/1937)) ([dd4417c](https://github.com/dasch-swiss/dsp-das/commit/dd4417cd2b3ae4ff95a5afd82869dfe7cf9f3951))
* **deps-dev:** bump @angular-eslint/template-parser from 16.0.2 to 16.3.1 ([#1933](https://github.com/dasch-swiss/dsp-das/issues/1933)) ([8ef7604](https://github.com/dasch-swiss/dsp-das/commit/8ef760463541f2b6c94b4e4a1e9c6838f5e0fa00))
* **deps-dev:** bump @angular/cli from 16.1.4 to 16.2.16 ([#1936](https://github.com/dasch-swiss/dsp-das/issues/1936)) ([51e4617](https://github.com/dasch-swiss/dsp-das/commit/51e461706af44bd03067761714642446bd4ca7ed))
* **deps-dev:** bump @nx/js from 16.5.3 to 16.10.0 ([#1927](https://github.com/dasch-swiss/dsp-das/issues/1927)) ([d52786c](https://github.com/dasch-swiss/dsp-das/commit/d52786cd6c7bc915aac4463ff1460939bac38f08))
* **deps-dev:** bump @nx/workspace from 16.5.3 to 16.10.0 ([#1934](https://github.com/dasch-swiss/dsp-das/issues/1934)) ([b0900ec](https://github.com/dasch-swiss/dsp-das/commit/b0900ec2787934df29b1e15e8eb26987e16127a7))
* **deps-dev:** bump @openapitools/openapi-generator-cli from 2.13.13 to 2.15.3 ([#1957](https://github.com/dasch-swiss/dsp-das/issues/1957)) ([7c04fd7](https://github.com/dasch-swiss/dsp-das/commit/7c04fd77104fc46507a6436630db41ac564051fa))
* **deps-dev:** bump @types/jasmine from 4.3.6 to 4.6.4 ([#1943](https://github.com/dasch-swiss/dsp-das/issues/1943)) ([9600970](https://github.com/dasch-swiss/dsp-das/commit/96009702c723205c28616c87dbf2ca25907c5153))
* **deps-dev:** bump @types/jest from 29.5.13 to 29.5.14 ([#1938](https://github.com/dasch-swiss/dsp-das/issues/1938)) ([300d75a](https://github.com/dasch-swiss/dsp-das/commit/300d75a0d6f835572335b1e222c4894bf0b248ee))
* **deps-dev:** bump @types/node from 20.16.10 to 20.17.8 ([#1924](https://github.com/dasch-swiss/dsp-das/issues/1924)) ([414c492](https://github.com/dasch-swiss/dsp-das/commit/414c492d74a0267bf6c477da3468352fd2c7e553))
* **deps-dev:** bump @types/node from 20.17.8 to 20.17.9 ([#1955](https://github.com/dasch-swiss/dsp-das/issues/1955)) ([f6cf8d6](https://github.com/dasch-swiss/dsp-das/commit/f6cf8d644ae41c71fccfcb6e815562c549c66570))
* **deps-dev:** bump jest-preset-angular from 13.1.1 to 13.1.6 ([#1949](https://github.com/dasch-swiss/dsp-das/issues/1949)) ([c2b4459](https://github.com/dasch-swiss/dsp-das/commit/c2b4459e46626c2cf6d2aaa3b55d734ca3ba647d))
* **deps-dev:** bump ng-mocks from 14.11.0 to 14.13.1 ([#1920](https://github.com/dasch-swiss/dsp-das/issues/1920)) ([d3369da](https://github.com/dasch-swiss/dsp-das/commit/d3369da2b37ac2293973e99721579b921f7e528e))
* **deps-dev:** bump ng-packagr from 16.1.0 to 16.2.3 ([#1946](https://github.com/dasch-swiss/dsp-das/issues/1946)) ([49c851a](https://github.com/dasch-swiss/dsp-das/commit/49c851a807f13e5bc8ff12f87a8294970c5827d3))
* **deps-dev:** bump postcss from 8.4.47 to 8.4.49 ([#1944](https://github.com/dasch-swiss/dsp-das/issues/1944)) ([23cc6f0](https://github.com/dasch-swiss/dsp-das/commit/23cc6f0095aec69d9a86465ce097678f44776b61))
* **deps-dev:** bump postcss-preset-env from 8.3.3 to 8.5.1 ([#1921](https://github.com/dasch-swiss/dsp-das/issues/1921)) ([37f3565](https://github.com/dasch-swiss/dsp-das/commit/37f3565e07df6635724c92992bd1fac95e7176af))
* **deps-dev:** bump prettier from 3.3.3 to 3.4.1 ([#1932](https://github.com/dasch-swiss/dsp-das/issues/1932)) ([e0b462e](https://github.com/dasch-swiss/dsp-das/commit/e0b462ebf39fe0a910c173873a8353c887733d80))
* **deps-dev:** bump prettier from 3.4.1 to 3.4.2 ([#1966](https://github.com/dasch-swiss/dsp-das/issues/1966)) ([df878be](https://github.com/dasch-swiss/dsp-das/commit/df878be848684c5d54c97fb5062b152d135af613))
* **deps-dev:** bump ts-jest from 29.1.0 to 29.2.5 ([#1918](https://github.com/dasch-swiss/dsp-das/issues/1918)) ([401d2d8](https://github.com/dasch-swiss/dsp-das/commit/401d2d84c03ad878ac3a49bc7a703659f0ef0ff5))
* **deps:** bump @grafana/faro-web-sdk from 1.10.2 to 1.12.2 ([#1945](https://github.com/dasch-swiss/dsp-das/issues/1945)) ([c9bc08b](https://github.com/dasch-swiss/dsp-das/commit/c9bc08bdd1e50f80df1f85d9fdf4988ab247ea0a))
* **deps:** bump @grafana/faro-web-tracing from 1.10.2 to 1.12.2 ([#1947](https://github.com/dasch-swiss/dsp-das/issues/1947)) ([8ad589e](https://github.com/dasch-swiss/dsp-das/commit/8ad589eb96b8e5bed011811d8474eefa00c3b122))
* **deps:** bump @nx/angular from 16.5.3 to 16.10.0 ([#1941](https://github.com/dasch-swiss/dsp-das/issues/1941)) ([09c7019](https://github.com/dasch-swiss/dsp-das/commit/09c70198d242e5a08f4b50d7c34c84151a97d7e4))
* **deps:** bump @nx/nx-darwin-arm64 from 16.5.3 to 16.10.0 ([#1940](https://github.com/dasch-swiss/dsp-das/issues/1940)) ([b09e8c9](https://github.com/dasch-swiss/dsp-das/commit/b09e8c95ac2fa82c41f778bb169b969f591d40e3))
* **deps:** bump @nx/nx-darwin-x64 from 16.5.3 to 16.10.0 ([#1935](https://github.com/dasch-swiss/dsp-das/issues/1935)) ([ac7060a](https://github.com/dasch-swiss/dsp-das/commit/ac7060a71cf8e2cdb9395f01d9224b51c8d73e65))
* **deps:** bump @nx/nx-win32-x64-msvc from 16.5.3 to 16.10.0 ([#1926](https://github.com/dasch-swiss/dsp-das/issues/1926)) ([e1ce838](https://github.com/dasch-swiss/dsp-das/commit/e1ce838c09b1cc75b95e6b95a4b11279e39dab62))
* **deps:** bump @sentry/angular-ivy from 7.119.1 to 7.120.0 ([#1948](https://github.com/dasch-swiss/dsp-das/issues/1948)) ([3985c4a](https://github.com/dasch-swiss/dsp-das/commit/3985c4a104b87231f6570c1223fc5e1fe4ae11f7))
* **deps:** bump @sentry/cli from 2.36.6 to 2.39.1 ([#1931](https://github.com/dasch-swiss/dsp-das/issues/1931)) ([b0b8e6b](https://github.com/dasch-swiss/dsp-das/commit/b0b8e6b750d2ba120501c36d93e07b58bf59a073))
* **deps:** bump core-js from 3.38.1 to 3.39.0 ([#1919](https://github.com/dasch-swiss/dsp-das/issues/1919)) ([a6bcc8f](https://github.com/dasch-swiss/dsp-das/commit/a6bcc8fadf9eba53225ac7b27c86e40c94e1d2ee))
* move styles to elements, remove usage of ngdeep (DEV-4378) ([#1907](https://github.com/dasch-swiss/dsp-das/issues/1907)) ([6150bbd](https://github.com/dasch-swiss/dsp-das/commit/6150bbd5d041f95ed2e292caf6be02aaf3ba5b3b))
* regroup resource editor nx libs ([#1916](https://github.com/dasch-swiss/dsp-das/issues/1916)) ([243da18](https://github.com/dasch-swiss/dsp-das/commit/243da18d605d92df8621bb4ef25a1c1c29484162))
* update eslint to v18.4.2 ([#1950](https://github.com/dasch-swiss/dsp-das/issues/1950)) ([a1bddb0](https://github.com/dasch-swiss/dsp-das/commit/a1bddb01163e394eb6bc429fb73e873a5ad04a5b))
* update nx to v18.2.0 and angular to v17.3.0 (DEV-4406) ([#1952](https://github.com/dasch-swiss/dsp-das/issues/1952)) ([1718fb0](https://github.com/dasch-swiss/dsp-das/commit/1718fb0a767adf53d39661c690d1606c6ea0a970))

## [11.22.2](https://github.com/dasch-swiss/dsp-das/compare/v11.22.1...v11.22.2) (2024-11-25)


### Maintenances

* **dependabot:** temporarily change updates interval and remove grouping ([#1906](https://github.com/dasch-swiss/dsp-das/issues/1906)) ([748672b](https://github.com/dasch-swiss/dsp-das/commit/748672bedde0ed0ee07f4090868c843f581c6d91))
* **deps-dev:** bump @nx/linter from 16.5.3 to 16.10.0 ([#1910](https://github.com/dasch-swiss/dsp-das/issues/1910)) ([9f010e6](https://github.com/dasch-swiss/dsp-das/commit/9f010e606fb3338e328985f718d5552cbe1d5dfd))
* **deps:** bump @nx/nx-linux-x64-gnu from 16.5.3 to 16.10.0 ([#1913](https://github.com/dasch-swiss/dsp-das/issues/1913)) ([63a48ff](https://github.com/dasch-swiss/dsp-das/commit/63a48ff6f684c1f99cb98c3eb1bdf1b4f2cf6be8))
* **deps:** bump cookie, engine.io and express ([#1867](https://github.com/dasch-swiss/dsp-das/issues/1867)) ([3ce4f35](https://github.com/dasch-swiss/dsp-das/commit/3ce4f35bc8a659f4b853382f771f32369654a270))
* **deps:** bump cross-spawn from 7.0.3 to 7.0.6 ([#1895](https://github.com/dasch-swiss/dsp-das/issues/1895)) ([9dc43ce](https://github.com/dasch-swiss/dsp-das/commit/9dc43cec01eba3cef294f83f69116540c3ad4567))
* **deps:** bump http-proxy-middleware from 2.0.6 to 2.0.7 ([#1870](https://github.com/dasch-swiss/dsp-das/issues/1870)) ([53a0faf](https://github.com/dasch-swiss/dsp-das/commit/53a0faf919e3940a15d64d49ed48b898e1eb7022))
* **deps:** bump openseadragon from 4.1.0 to 4.1.1 ([#1911](https://github.com/dasch-swiss/dsp-das/issues/1911)) ([3e89b69](https://github.com/dasch-swiss/dsp-das/commit/3e89b6951bacb2a255770c8fc7e1d407ceab023f))
* **deps:** bump pdfjs-dist and ng2-pdf-viewer ([#1877](https://github.com/dasch-swiss/dsp-das/issues/1877)) ([2c2192d](https://github.com/dasch-swiss/dsp-das/commit/2c2192d712cb95a87a9b4c2bf74339e690370b84))
* **deps:** bump tslib from 2.7.0 to 2.8.1 ([#1909](https://github.com/dasch-swiss/dsp-das/issues/1909)) ([613e750](https://github.com/dasch-swiss/dsp-das/commit/613e750815e2394c6c4dc0d929a99a886ba245e2))
* **deps:** bump uuid from 9.0.0 to 9.0.1 ([#1912](https://github.com/dasch-swiss/dsp-das/issues/1912)) ([d0dcc93](https://github.com/dasch-swiss/dsp-das/commit/d0dcc938e06f66edb53e021ee3ba64f898c56d3f))
* install updated deps ([52e40c0](https://github.com/dasch-swiss/dsp-das/commit/52e40c0bab2ac4f78d31cff3b8af8041588724fe))


### Tests

* **e2e:** disable failing admin project resource tests (DEV-2380) ([#1900](https://github.com/dasch-swiss/dsp-das/issues/1900)) ([75554ff](https://github.com/dasch-swiss/dsp-das/commit/75554ff8a13ddade0587c5c905b79c0106699bcc))

## [11.22.1](https://github.com/dasch-swiss/dsp-das/compare/v11.22.0...v11.22.1) (2024-11-19)


### Bug Fixes

* detect changes after initial load ([#1897](https://github.com/dasch-swiss/dsp-das/issues/1897)) ([963c070](https://github.com/dasch-swiss/dsp-das/commit/963c07030278af8d1027628c486d5a9680160d56))
* image download (DEV-4321) (DEV-4318) ([#1885](https://github.com/dasch-swiss/dsp-das/issues/1885)) ([4752285](https://github.com/dasch-swiss/dsp-das/commit/475228529a8e0db453f93cba6fe4f09db525b308))
* open as side dialog (DEV-4226) ([#1889](https://github.com/dasch-swiss/dsp-das/issues/1889)) ([6778ced](https://github.com/dasch-swiss/dsp-das/commit/6778ced67a3ee9712f4b58055546f609f4aa79b1))
* osd navigator 401 issue (DEV-4317) ([#1886](https://github.com/dasch-swiss/dsp-das/issues/1886)) ([380a494](https://github.com/dasch-swiss/dsp-das/commit/380a49433f40a86a6e8896afb461d593e3d53538))
* react on input changes (DEV-4370) ([#1896](https://github.com/dasch-swiss/dsp-das/issues/1896)) ([6a0bac8](https://github.com/dasch-swiss/dsp-das/commit/6a0bac8d466542d474a7188e568a0df38cb09869))
* remove button width ([#1881](https://github.com/dasch-swiss/dsp-das/issues/1881)) ([1c84022](https://github.com/dasch-swiss/dsp-das/commit/1c84022a2da2640c8db83e4e4a2b26439b6d6810))
* updating multiple cardinalities in a row (DEV-4213) ([#1859](https://github.com/dasch-swiss/dsp-das/issues/1859)) ([2e5a1e8](https://github.com/dasch-swiss/dsp-das/commit/2e5a1e83966451ad80442ac4f42e9b0f869ceb59))


### Maintenances

* add cypress dependencies to project package.json ([#1893](https://github.com/dasch-swiss/dsp-das/issues/1893)) ([3baff81](https://github.com/dasch-swiss/dsp-das/commit/3baff8165d0959b022bedd159c306f84500950df))
* ngxs comments, removed current page state ([#1888](https://github.com/dasch-swiss/dsp-das/issues/1888)) ([e6f58c7](https://github.com/dasch-swiss/dsp-das/commit/e6f58c7732a024457e3a2b874e96b9d8914b0baf))
* resource editor (DEV-4339) ([#1890](https://github.com/dasch-swiss/dsp-das/issues/1890)) ([39d176c](https://github.com/dasch-swiss/dsp-das/commit/39d176c4f0c812f502c4f431a959b2c67703e1d3))


### Tests

* Added resource basic member tests, updated project admin tests (… ([#1880](https://github.com/dasch-swiss/dsp-das/issues/1880)) ([4d6a3b0](https://github.com/dasch-swiss/dsp-das/commit/4d6a3b002c15e169b07e98ba3e7854bffb607e36))

## [11.22.0](https://github.com/dasch-swiss/dsp-das/compare/v11.21.0...v11.22.0) (2024-11-06)


### Enhancements

* Allow JSON files as text files (DEV-4222) ([#1854](https://github.com/dasch-swiss/dsp-das/issues/1854)) ([b6f698f](https://github.com/dasch-swiss/dsp-das/commit/b6f698f4ebf23f72bcf7cb46587bd587a0d49f30))


### Bug Fixes

* collect classes of all ontologies using a property (DEV-4240) ([#1860](https://github.com/dasch-swiss/dsp-das/issues/1860)) ([1bd0145](https://github.com/dasch-swiss/dsp-das/commit/1bd01458173b08c51b0f4c09aadc3fd01f5e581a))
* display class name (DEV-4214) ([#1864](https://github.com/dasch-swiss/dsp-das/issues/1864)) ([042a18a](https://github.com/dasch-swiss/dsp-das/commit/042a18afd1b50aec8da32a6c28eb013cdf841fde))
* display form only for admins (DEV-4185) ([#1863](https://github.com/dasch-swiss/dsp-das/issues/1863)) ([c2d04c6](https://github.com/dasch-swiss/dsp-das/commit/c2d04c6fa4e0a4684352aff0eb21141cdc901fba))
* open as side dialog (DEV-4226) ([#1861](https://github.com/dasch-swiss/dsp-das/issues/1861)) ([bef3342](https://github.com/dasch-swiss/dsp-das/commit/bef33420a4fa779b2ee49448e1682ae2d4c44b03))
* toolbar icons paddings are smaller ([#1878](https://github.com/dasch-swiss/dsp-das/issues/1878)) ([883f6eb](https://github.com/dasch-swiss/dsp-das/commit/883f6eb8476723f4ddc34b4fe356036689399e99))


### Maintenances

* bump js lib version (4269) ([#1862](https://github.com/dasch-swiss/dsp-das/issues/1862)) ([c23d39c](https://github.com/dasch-swiss/dsp-das/commit/c23d39c2083920ff47c3c8aa5e1c5956d26b8861))
* property info component (DEV-4240) ([#1869](https://github.com/dasch-swiss/dsp-das/issues/1869)) ([830504f](https://github.com/dasch-swiss/dsp-das/commit/830504f0ff984cf26abfea66abebcb27ff16e773))
* regions service ([#1875](https://github.com/dasch-swiss/dsp-das/issues/1875)) ([a2afd80](https://github.com/dasch-swiss/dsp-das/commit/a2afd805582d2e786bfa62ddb25b26e5d6740a33))
* resource editor and still image ([#1872](https://github.com/dasch-swiss/dsp-das/issues/1872)) ([6346a08](https://github.com/dasch-swiss/dsp-das/commit/6346a08ad5edd2f9de9d735c5c5d2aa9b37fffe1))


### Tests

* remove unreliable parts (DEV-4272) ([#1866](https://github.com/dasch-swiss/dsp-das/issues/1866)) ([dfaf236](https://github.com/dasch-swiss/dsp-das/commit/dfaf236f48e09788bd6b3b53b84b0bb6cd9704d4))
* View an existing resource e2e tests (DEV-2380) ([#1845](https://github.com/dasch-swiss/dsp-das/issues/1845)) ([a232efc](https://github.com/dasch-swiss/dsp-das/commit/a232efc5cc3967cc931827f7640d388bf97eba65))

## [11.21.0](https://github.com/dasch-swiss/dsp-das/compare/v11.20.4...v11.21.0) (2024-10-07)


### Enhancements

* accept encoded segments for region, size and rotation (DEV-4140) ([#1835](https://github.com/dasch-swiss/dsp-das/issues/1835)) ([0f25d13](https://github.com/dasch-swiss/dsp-das/commit/0f25d13df55a3b7e1e9cbc7eab89d36e9b97b729))
* implement download original functionality (DEV-4102) ([#1803](https://github.com/dasch-swiss/dsp-das/issues/1803)) ([807fd70](https://github.com/dasch-swiss/dsp-das/commit/807fd704eeb9645eba2c224884bd80073466b410))
* order resource list by label (DEV-4164) ([#1821](https://github.com/dasch-swiss/dsp-das/issues/1821)) ([f79eca8](https://github.com/dasch-swiss/dsp-das/commit/f79eca869bec6113b5ffae5300c99e488a668fd5))
* prohibit use of internal images (DEV-4092) ([#1774](https://github.com/dasch-swiss/dsp-das/issues/1774)) ([0202485](https://github.com/dasch-swiss/dsp-das/commit/02024850129a9c01ae17600911262efef8338246))


### Bug Fixes

* initialise with empty function, call onChange also if invalid ([#1848](https://github.com/dasch-swiss/dsp-das/issues/1848)) ([041d1d2](https://github.com/dasch-swiss/dsp-das/commit/041d1d230413e37ebd9712ed2149c42127fd482c))
* sets property form default language  (DEV-4182) ([#1837](https://github.com/dasch-swiss/dsp-das/issues/1837)) ([bd8f5f0](https://github.com/dasch-swiss/dsp-das/commit/bd8f5f028b6cbd9036613de11cce260d1e43e8be))
* shows 403 status error when incoming resource representation cannot be loaded due to lack of permissions (DEV-4146) ([#1832](https://github.com/dasch-swiss/dsp-das/issues/1832)) ([8275019](https://github.com/dasch-swiss/dsp-das/commit/8275019ff7b78bef9c0b51abf189902f1c3074ad))


### Maintenances

* add a isolated manage project membership dialog ([#1840](https://github.com/dasch-swiss/dsp-das/issues/1840)) ([e33c99e](https://github.com/dasch-swiss/dsp-das/commit/e33c99e80458ac4d59e422ecf66b601eadca334f))
* add a isolated replace file dialog ([#1844](https://github.com/dasch-swiss/dsp-das/issues/1844)) ([08157cd](https://github.com/dasch-swiss/dsp-das/commit/08157cd6934e63d38a4eef52c9f654911cbd5475))
* add an isolated "edit password" dialog ([#1817](https://github.com/dasch-swiss/dsp-das/issues/1817)) ([de77096](https://github.com/dasch-swiss/dsp-das/commit/de7709681a0d79b9d7ace279d49f7686eb2f2474))
* add an isolated add a region dialog ([#1838](https://github.com/dasch-swiss/dsp-das/issues/1838)) ([9c225ba](https://github.com/dasch-swiss/dsp-das/commit/9c225ba806cd38fb5003beeb69ea68dc67cba4c4))
* add an isolated link resource component ([#1849](https://github.com/dasch-swiss/dsp-das/issues/1849)) ([d12133a](https://github.com/dasch-swiss/dsp-das/commit/d12133ad0fffdad70e30bf8088ed82a5b3faef6a))
* add Google space notifications ([#1829](https://github.com/dasch-swiss/dsp-das/issues/1829)) ([38724bd](https://github.com/dasch-swiss/dsp-das/commit/38724bd8da314db712a0b0d8d8570117a0503ad4))
* add test section to changelog ([#1836](https://github.com/dasch-swiss/dsp-das/issues/1836)) ([f1fe6e0](https://github.com/dasch-swiss/dsp-das/commit/f1fe6e033bb867bbd81ed3ce71674be1ad173353))
* **deps-dev:** bump postcss from 8.4.32 to 8.4.47 ([#1798](https://github.com/dasch-swiss/dsp-das/issues/1798)) ([a6d968b](https://github.com/dasch-swiss/dsp-das/commit/a6d968b50fd71677ceb503b1f4bdaa495df91542))
* **deps:** bump @sentry/browser and @sentry/angular-ivy ([#1846](https://github.com/dasch-swiss/dsp-das/issues/1846)) ([d95ef43](https://github.com/dasch-swiss/dsp-das/commit/d95ef4342b46ef677c28221fa17f37bf96b2e13c))
* **deps:** bump axios and @openapitools/openapi-generator-cli ([#1841](https://github.com/dasch-swiss/dsp-das/issues/1841)) ([a6425c3](https://github.com/dasch-swiss/dsp-das/commit/a6425c38fbb0b5db9cdcff82f07cc9e5a90ec9e9))
* **deps:** bump ejs from 3.1.9 to 3.1.10 ([#1842](https://github.com/dasch-swiss/dsp-das/issues/1842)) ([02b20b6](https://github.com/dasch-swiss/dsp-das/commit/02b20b6b799f4d2d01d2ed1df0ac1142bd71ca91))
* **deps:** bump micromatch from 4.0.5 to 4.0.8 ([#1780](https://github.com/dasch-swiss/dsp-das/issues/1780)) ([860ade6](https://github.com/dasch-swiss/dsp-das/commit/860ade6d54ce41237a7c39c71078e3d0d0433d8d))
* **deps:** bump rollup from 3.29.4 to 3.29.5 ([#1820](https://github.com/dasch-swiss/dsp-das/issues/1820)) ([8fd37a7](https://github.com/dasch-swiss/dsp-das/commit/8fd37a749fef9a9e0e14db0bf5ce81b585ebe41b))
* **deps:** bump serve-static and express ([#1781](https://github.com/dasch-swiss/dsp-das/issues/1781)) ([6912139](https://github.com/dasch-swiss/dsp-das/commit/69121399c9b955c6db89bc9428da70dc1309b7ca))
* **deps:** bump webpack and @angular-devkit/build-angular ([#1815](https://github.com/dasch-swiss/dsp-das/issues/1815)) ([d371092](https://github.com/dasch-swiss/dsp-das/commit/d3710925761ba4d02eef527d9add6908c3b3d035))
* **deps:** install updated deps & reduce security issues ([#1843](https://github.com/dasch-swiss/dsp-das/issues/1843)) ([414bf4b](https://github.com/dasch-swiss/dsp-das/commit/414bf4bb125582f42a15396fab7194c39f1a9325))
* update Dependabot rules ([#1806](https://github.com/dasch-swiss/dsp-das/issues/1806)) ([306aa45](https://github.com/dasch-swiss/dsp-das/commit/306aa4588c5ba6ac70f302a374f3e75c1239137e))


### Tests

* a logged out user cannot add a resource ([#1839](https://github.com/dasch-swiss/dsp-das/issues/1839)) ([460226a](https://github.com/dasch-swiss/dsp-das/commit/460226af8479a5dd49a3e04796778c0460ba62a4))
* a non authorized user cannot access the data model class ([#1834](https://github.com/dasch-swiss/dsp-das/issues/1834)) ([d26786e](https://github.com/dasch-swiss/dsp-das/commit/d26786ec15da0175b8766777151f815cc4ef061f))

## [11.20.4](https://github.com/dasch-swiss/dsp-das/compare/v11.20.3...v11.20.4) (2024-09-27)


### Bug Fixes

* add support for uppercase file extensions (DEV-4148) ([#1827](https://github.com/dasch-swiss/dsp-das/issues/1827)) ([0fe1b1b](https://github.com/dasch-swiss/dsp-das/commit/0fe1b1b5d029060d96ac47471addfcafcb588a45))
* compound resource is refreshed on change ([#1831](https://github.com/dasch-swiss/dsp-das/issues/1831)) ([4d6ed80](https://github.com/dasch-swiss/dsp-das/commit/4d6ed80cee80d2dafc786410dcbdbd842870a48f))
* renamed usages of app-date-value-handler to dasch-swiss-date-val… ([#1830](https://github.com/dasch-swiss/dsp-das/issues/1830)) ([6d03420](https://github.com/dasch-swiss/dsp-das/commit/6d03420b3f9e82ff53b9ca42460e0b237b3f2ff2))

## [11.20.3](https://github.com/dasch-swiss/dsp-das/compare/v11.20.2...v11.20.3) (2024-09-26)


### Bug Fixes

* annotations are reset on resource change ([#1825](https://github.com/dasch-swiss/dsp-das/issues/1825)) ([08bb85f](https://github.com/dasch-swiss/dsp-das/commit/08bb85f702ad408a85b95678d610a62bb4660bcb))
* restored image format change (DEV-4143) ([#1822](https://github.com/dasch-swiss/dsp-das/issues/1822)) ([4d2f37c](https://github.com/dasch-swiss/dsp-das/commit/4d2f37cfa18fa9fb87f0527da088c3a5e6afea7b))
* updates parent resource after replacing resource file (DEV-4172) ([#1824](https://github.com/dasch-swiss/dsp-das/issues/1824)) ([da81631](https://github.com/dasch-swiss/dsp-das/commit/da81631349e3242e96714bbe014e28b31ac5e255))

## [11.20.2](https://github.com/dasch-swiss/dsp-das/compare/v11.20.1...v11.20.2) (2024-09-24)


### Bug Fixes

* can replace a file in representations (DEV-4118) ([#1804](https://github.com/dasch-swiss/dsp-das/issues/1804)) ([c5a1d85](https://github.com/dasch-swiss/dsp-das/commit/c5a1d850db37170166f49c42467c58fde5ae782b))
* deletes current resource data from the state when resource fetch… ([#1818](https://github.com/dasch-swiss/dsp-das/issues/1818)) ([a2e64b1](https://github.com/dasch-swiss/dsp-das/commit/a2e64b1287d6c11610e29b9f534002fe8ae008e5))

## [11.20.1](https://github.com/dasch-swiss/dsp-das/compare/v11.20.0...v11.20.1) (2024-09-23)


### Bug Fixes

* advanced search order by not list properties only (DEV-4096) ([#1800](https://github.com/dasch-swiss/dsp-das/issues/1800)) ([4b650cf](https://github.com/dasch-swiss/dsp-das/commit/4b650cfd9bb1bad9eb0173858dfc0b5ae2115fe0))
* can create a property with a link to another class ([#1810](https://github.com/dasch-swiss/dsp-das/issues/1810)) ([6baafd9](https://github.com/dasch-swiss/dsp-das/commit/6baafd9e56910a93b5e53baadd8e01a527e1e12f))
* disables download button, if resource is not loaded (DEV-4020) ([#1811](https://github.com/dasch-swiss/dsp-das/issues/1811)) ([e13a364](https://github.com/dasch-swiss/dsp-das/commit/e13a3649bc753579ea8d3421c8a7f79ec0fb0b9a))
* display condition of outgoing standoff links  (DEV-4032) ([#1813](https://github.com/dasch-swiss/dsp-das/issues/1813)) ([68267d4](https://github.com/dasch-swiss/dsp-das/commit/68267d46248c7072c2d31832d2cc9bc453ca6f91))
* encode filename properly during the file upload (DEV-4099) ([#1801](https://github.com/dasch-swiss/dsp-das/issues/1801)) ([7cc2c42](https://github.com/dasch-swiss/dsp-das/commit/7cc2c4259cb312ce4524786bd2ea2a6f468065b4))
* prevents from throwing viewer exceptions (DEV-4083) ([#1809](https://github.com/dasch-swiss/dsp-das/issues/1809)) ([c920bd3](https://github.com/dasch-swiss/dsp-das/commit/c920bd3c186b6e6bc20c3944671606adb9eaf1c3))
* resets link value control if linked value is not saved using dia… ([#1802](https://github.com/dasch-swiss/dsp-das/issues/1802)) ([780d9d4](https://github.com/dasch-swiss/dsp-das/commit/780d9d4a7cba4235783ee2076b5bf0ca60d61ee9))
* type error in link property ([#1799](https://github.com/dasch-swiss/dsp-das/issues/1799)) ([d351f44](https://github.com/dasch-swiss/dsp-das/commit/d351f447b43f2d7f8df33ed8a3473a6ed92232f1))

## [11.20.0](https://github.com/dasch-swiss/dsp-das/compare/v11.19.0...v11.20.0) (2024-09-16)


### Enhancements

* added feature flags configurations, allowEraseProjects variable (DEV-4011) ([#1766](https://github.com/dasch-swiss/dsp-das/issues/1766)) ([eca4222](https://github.com/dasch-swiss/dsp-das/commit/eca422202fd5653569b6cff2abdf6a327aa2b49f))
* implement editing of third party iiif images (DEV-3967) ([#1770](https://github.com/dasch-swiss/dsp-das/issues/1770)) ([b5ba0ba](https://github.com/dasch-swiss/dsp-das/commit/b5ba0baadb88711abadee32d0a45159170d57ccb))


### Bug Fixes

* all input fields have an asterisk when required ([#1768](https://github.com/dasch-swiss/dsp-das/issues/1768)) ([1603e6c](https://github.com/dasch-swiss/dsp-das/commit/1603e6c5477d93f0951ffe1b1bb0b9f2b6398927))
* allows sysadmin to create link object from search (DEV-4054) ([#1771](https://github.com/dasch-swiss/dsp-das/issues/1771)) ([04a3d39](https://github.com/dasch-swiss/dsp-das/commit/04a3d3960461a7f2eebb06deeda34844652723ef))
* cache reloaded only when ontology is available (DEV-4089) ([#1793](https://github.com/dasch-swiss/dsp-das/issues/1793)) ([8baa413](https://github.com/dasch-swiss/dsp-das/commit/8baa413d393fed15d7051df3095e909fac89c61a))
* clears dsp-js cache before loading the resource (DEV-4059) ([#1775](https://github.com/dasch-swiss/dsp-das/issues/1775)) ([6abfd72](https://github.com/dasch-swiss/dsp-das/commit/6abfd723593890a0f860091b5a4bca67429bdfd6))
* geoname displayName exception (DEV-4105) ([#1797](https://github.com/dasch-swiss/dsp-das/issues/1797)) ([cd96451](https://github.com/dasch-swiss/dsp-das/commit/cd964514961f1437216ff222feceed929b05dcb9))
* gravSearch does not equal operator for list value (DEV-4097) ([#1794](https://github.com/dasch-swiss/dsp-das/issues/1794)) ([92db185](https://github.com/dasch-swiss/dsp-das/commit/92db18538eec857011484fa506673f920d85327c))
* returns false if user is logging out and permissions is unavaila… ([#1796](https://github.com/dasch-swiss/dsp-das/issues/1796)) ([6148a61](https://github.com/dasch-swiss/dsp-das/commit/6148a6108ce82f013cc1d7be65f8f9d70e60ef58))
* revert "fix: sentry typeerror: cannot read properties of undefined re… ([#1795](https://github.com/dasch-swiss/dsp-das/issues/1795)) ([96b10bf](https://github.com/dasch-swiss/dsp-das/commit/96b10bfdb0136405d7d094e45a104fcd369e95e5))
* sentry typeerror: cannot read properties of undefined reading ([#1778](https://github.com/dasch-swiss/dsp-das/issues/1778)) ([073ebf7](https://github.com/dasch-swiss/dsp-das/commit/073ebf711478b429a14af4fe9de912f2a5cd985d))


### Maintenance

* **deps-dev:** bump cypress to 13.14.2 (fixes compatability with Firefox 130) ([#1779](https://github.com/dasch-swiss/dsp-das/issues/1779)) ([84a5d01](https://github.com/dasch-swiss/dsp-das/commit/84a5d01aa849c95ba991a5ee52901d9ea02de45d))
* Fix nginx configuration to provide the right value for the Permission-Policy header ([#1791](https://github.com/dasch-swiss/dsp-das/issues/1791)) ([e679186](https://github.com/dasch-swiss/dsp-das/commit/e679186b1088313abd36b6a38caa8a9834fe60c7))
* move logic from app to nx libs ([#1764](https://github.com/dasch-swiss/dsp-das/issues/1764)) ([1c09e2f](https://github.com/dasch-swiss/dsp-das/commit/1c09e2fa910f98f0858c4b3610e959b025031772))
* Remove Feature-Policy header ([#1792](https://github.com/dasch-swiss/dsp-das/issues/1792)) ([645e19a](https://github.com/dasch-swiss/dsp-das/commit/645e19ae09ae6bf0d026e9b6c6cc547b03d9621a))
* show tooltip on parent div, position on the cursor (DEV-4051) ([#1772](https://github.com/dasch-swiss/dsp-das/issues/1772)) ([56c04f4](https://github.com/dasch-swiss/dsp-das/commit/56c04f45495af7f1e0b4882481092d0d5ff89764))
* Use k6chaijs for assertions ([#1773](https://github.com/dasch-swiss/dsp-das/issues/1773)) ([292e3ee](https://github.com/dasch-swiss/dsp-das/commit/292e3eee15f70ce7379c90ca237717ee65c7d34a))
* use local nx runner ([#1777](https://github.com/dasch-swiss/dsp-das/issues/1777)) ([454eac6](https://github.com/dasch-swiss/dsp-das/commit/454eac65dccb4fae61419e74130463031520a349))

## [11.19.0](https://github.com/dasch-swiss/dsp-das/compare/v11.18.2...v11.19.0) (2024-09-05)


### Enhancements

* **iiif validation:** fetch retry without HEAD (DEV-4075) ([#1762](https://github.com/dasch-swiss/dsp-das/issues/1762)) ([dc06c81](https://github.com/dasch-swiss/dsp-das/commit/dc06c81a519bacb211dd0131d7146e4dc1102a53))


### Bug Fixes

* add missing brackets (DEV-4069) ([#1763](https://github.com/dasch-swiss/dsp-das/issues/1763)) ([9bd2df5](https://github.com/dasch-swiss/dsp-das/commit/9bd2df50203655ebb0c798e83e89cc21c9c91094))
* DEV-4069 ([#1765](https://github.com/dasch-swiss/dsp-das/issues/1765)) ([7af6eb8](https://github.com/dasch-swiss/dsp-das/commit/7af6eb88df084591a0fb00658feefb2e7701c0a6))
* **iiif url validation:** add support for V1 (DEV-4074) ([#1761](https://github.com/dasch-swiss/dsp-das/issues/1761)) ([050e289](https://github.com/dasch-swiss/dsp-das/commit/050e289a7867030a5df5e9875906146737239efc))
* reloads resources when language is changed (DEV-4059) ([#1756](https://github.com/dasch-swiss/dsp-das/issues/1756)) ([d8b057f](https://github.com/dasch-swiss/dsp-das/commit/d8b057f77513c24a286cfea995d6e9d435e42347))


### Maintenance

* ontology edit dialog (DEV-3966) ([#1750](https://github.com/dasch-swiss/dsp-das/issues/1750)) ([f610a6c](https://github.com/dasch-swiss/dsp-das/commit/f610a6cb15826f0ffb218208b3f0ee48bec29f04))

## [11.18.2](https://github.com/dasch-swiss/dsp-das/compare/v11.18.1...v11.18.2) (2024-09-02)


### Bug Fixes

* display asterisks for marking a field as required (DEV-4053) ([#1759](https://github.com/dasch-swiss/dsp-das/issues/1759)) ([756cb2a](https://github.com/dasch-swiss/dsp-das/commit/756cb2a055603107f253b3ad16c79b41e18314eb))
* pass projectUuid via input (DEV-4055) ([#1757](https://github.com/dasch-swiss/dsp-das/issues/1757)) ([d84fed5](https://github.com/dasch-swiss/dsp-das/commit/d84fed5b86c9b4c221bfd97bfd18a9e492b78aca))

## [11.18.1](https://github.com/dasch-swiss/dsp-das/compare/v11.18.0...v11.18.1) (2024-08-29)


### Bug Fixes

* refresh still image after replacing file ([#1754](https://github.com/dasch-swiss/dsp-das/issues/1754)) ([bf5d54d](https://github.com/dasch-swiss/dsp-das/commit/bf5d54d09adaa12d356a731eb1ddd17a5caccf8b))
* segments are displayed correctly when the video is changed ([#1751](https://github.com/dasch-swiss/dsp-das/issues/1751)) ([ec7da29](https://github.com/dasch-swiss/dsp-das/commit/ec7da296aaabdbce12acc6de604636cfaca6c82e))
* updates class list labels on language change (DEV-4052) ([#1755](https://github.com/dasch-swiss/dsp-das/issues/1755)) ([f482a73](https://github.com/dasch-swiss/dsp-das/commit/f482a73d0e4cb2e3bd06455d1c0a4084a883eb40))
* use correct property(DEV-4056) ([#1753](https://github.com/dasch-swiss/dsp-das/issues/1753)) ([680eae8](https://github.com/dasch-swiss/dsp-das/commit/680eae81fdfd6a980d34ef933f14d9de8d1972b0))

## [11.18.0](https://github.com/dasch-swiss/dsp-das/compare/v11.17.1...v11.18.0) (2024-08-27)


### Enhancements

* add mathjax to html value properties ([#1732](https://github.com/dasch-swiss/dsp-das/issues/1732)) ([2e60d13](https://github.com/dasch-swiss/dsp-das/commit/2e60d13ceec846704d13e31134377bb593c18449))
* add segments to video and audio players ([#1693](https://github.com/dasch-swiss/dsp-das/issues/1693)) ([07d8e2b](https://github.com/dasch-swiss/dsp-das/commit/07d8e2bf7d265c7e836e7458f4d8cf551b291eff))
* implement third party iiif image ([#1722](https://github.com/dasch-swiss/dsp-das/issues/1722)) ([bfb1ebe](https://github.com/dasch-swiss/dsp-das/commit/bfb1ebec819df366192a1aec166fa0fd58e24d59))
* transparent status bar ([#1744](https://github.com/dasch-swiss/dsp-das/issues/1744)) ([da5e8bd](https://github.com/dasch-swiss/dsp-das/commit/da5e8bd7dcbdb9e09f8ffa1be627d83dea06c2e1))
* use rich text comments in segment / annotation  creation and link object ([#1747](https://github.com/dasch-swiss/dsp-das/issues/1747)) ([02c1c85](https://github.com/dasch-swiss/dsp-das/commit/02c1c85cab9f93b120b9333ecd001316d51ecc91))


### Bug Fixes

* a comment on a created region is of type: rich text ([#1746](https://github.com/dasch-swiss/dsp-das/issues/1746)) ([5948719](https://github.com/dasch-swiss/dsp-das/commit/5948719260f022f8d8dd949989bfbeb5ab51c8b9))
* highlights resource value if url parameter provided (DEV-4033) ([#1748](https://github.com/dasch-swiss/dsp-das/issues/1748)) ([3756453](https://github.com/dasch-swiss/dsp-das/commit/3756453ffc262cdbc69408e44479479a52957611))
* **ontology editor:** new link properties do not have a constraint (DEV-4029) ([#1743](https://github.com/dasch-swiss/dsp-das/issues/1743)) ([d8dcb2d](https://github.com/dasch-swiss/dsp-das/commit/d8dcb2dc0329c1207cd2b1e1064876ba134bae96))

## [11.17.1](https://github.com/dasch-swiss/dsp-das/compare/v11.17.0...v11.17.1) (2024-08-19)


### Maintenance

* fix publishing to Docker Hub ([#1740](https://github.com/dasch-swiss/dsp-das/issues/1740)) ([4eb3ab1](https://github.com/dasch-swiss/dsp-das/commit/4eb3ab1d7af4feb29cc0e98bf038ef6000f1e098))

## [11.17.0](https://github.com/dasch-swiss/dsp-das/compare/v11.16.4...v11.17.0) (2024-08-19)


### Enhancements

* nullable switch toggle (DEV-3954) ([#1727](https://github.com/dasch-swiss/dsp-das/issues/1727)) ([fe1fae3](https://github.com/dasch-swiss/dsp-das/commit/fe1fae3452259810e760daada30be96726ccdb46))
* update dsp-js to 10.1.0 from npm registry ([#1736](https://github.com/dasch-swiss/dsp-das/issues/1736)) ([9c3b9a9](https://github.com/dasch-swiss/dsp-das/commit/9c3b9a9917bda75b422467de7d14b97e07dcbb6f))


### Bug Fixes

* **add resource component:** display label, remove whole unnecessary logic and simplify ([#1730](https://github.com/dasch-swiss/dsp-das/issues/1730)) ([a7b0cfb](https://github.com/dasch-swiss/dsp-das/commit/a7b0cfb5dd94d4e654237c8037b1437061698642))
* allows to add list item without comments (DEV-4016) ([#1739](https://github.com/dasch-swiss/dsp-das/issues/1739)) ([0c347b2](https://github.com/dasch-swiss/dsp-das/commit/0c347b2b4d3944179a3337edaeec68ed8228199d))
* **cardinality toggles:** disable if not project or sys admin ([#1734](https://github.com/dasch-swiss/dsp-das/issues/1734)) ([d0a0205](https://github.com/dasch-swiss/dsp-das/commit/d0a02051db1589e82e77b1581bafbc06bc862fad))
* create new property type (DEV-4008) ([#1735](https://github.com/dasch-swiss/dsp-das/issues/1735)) ([32314f3](https://github.com/dasch-swiss/dsp-das/commit/32314f3e133c4306304b3f950dcc3683bad5b9b1))
* Remove redundant brace from Content-Type ([#1731](https://github.com/dasch-swiss/dsp-das/issues/1731)) ([b9f5797](https://github.com/dasch-swiss/dsp-das/commit/b9f57974348435374c55f65856dc54a356947371))
* **update group membership:** trigger update after each change (DEV-3857) ([#1741](https://github.com/dasch-swiss/dsp-das/issues/1741)) ([05ee687](https://github.com/dasch-swiss/dsp-das/commit/05ee687e73398a255c462ec7f10866ac650f1be0))
* update user membership (DEV-3857) ([#1733](https://github.com/dasch-swiss/dsp-das/issues/1733)) ([2e5efee](https://github.com/dasch-swiss/dsp-das/commit/2e5efee21b14b7a57b5b429b916788ff64522b47))


### Documentation

* improve README ([#1738](https://github.com/dasch-swiss/dsp-das/issues/1738)) ([24e92d4](https://github.com/dasch-swiss/dsp-das/commit/24e92d412486c6e932deb5b02e3318dc29b1b7eb))

## [11.16.4](https://github.com/dasch-swiss/dsp-das/compare/v11.16.3...v11.16.4) (2024-08-07)


### Bug Fixes

* reimplement cardinality change ([#1688](https://github.com/dasch-swiss/dsp-das/issues/1688)) ([9c8d94c](https://github.com/dasch-swiss/dsp-das/commit/9c8d94c0cd18f54c7be91ce224b39bd188eec573))
* updated localization service, translations, language switching (DEV-3961) ([#1726](https://github.com/dasch-swiss/dsp-das/issues/1726)) ([19cdf99](https://github.com/dasch-swiss/dsp-das/commit/19cdf999e3bd77b6a904db5b0c4b6a1d5e651355))


### Maintenance

* separate display logic from business logic ([#1723](https://github.com/dasch-swiss/dsp-das/issues/1723)) ([a5227eb](https://github.com/dasch-swiss/dsp-das/commit/a5227ebfdac37564ceed8c6f402f912da990649d))

## [11.16.3](https://github.com/dasch-swiss/dsp-das/compare/v11.16.2...v11.16.3) (2024-07-31)


### Bug Fixes

* added check for invalidValueItems before creating a resource (DE… ([#1718](https://github.com/dasch-swiss/dsp-das/issues/1718)) ([d7d3880](https://github.com/dasch-swiss/dsp-das/commit/d7d3880371345d548126197ad0080a89614ac1b1))
* added linked resource autocomplete loading progress bar (DEV-3938) ([#1717](https://github.com/dasch-swiss/dsp-das/issues/1717)) ([d3b1ccb](https://github.com/dasch-swiss/dsp-das/commit/d3b1ccbd5d77bf319eeafbfadde6fe07752cb453))
* create resource with edited properties only (DEV-3937) ([#1715](https://github.com/dasch-swiss/dsp-das/issues/1715)) ([c9f2644](https://github.com/dasch-swiss/dsp-das/commit/c9f26441df42d678a9fb87642015bd560f13db5a))
* **list property:** introduce an empty option for new values ([#1719](https://github.com/dasch-swiss/dsp-das/issues/1719)) ([24926a5](https://github.com/dasch-swiss/dsp-das/commit/24926a581496182f8f06eb945a3e3c93c423bf48))

## [11.16.2](https://github.com/dasch-swiss/dsp-das/compare/v11.16.1...v11.16.2) (2024-07-29)


### Bug Fixes

* create user as system administrator (DEV-3934) ([#1713](https://github.com/dasch-swiss/dsp-das/issues/1713)) ([26853e9](https://github.com/dasch-swiss/dsp-das/commit/26853e97a413c17a8552cdc88628868448ee4419))

## [11.16.1](https://github.com/dasch-swiss/dsp-das/compare/v11.16.0...v11.16.1) (2024-07-29)


### Bug Fixes

* allows resource property types to be added and used properly (DE… ([#1711](https://github.com/dasch-swiss/dsp-das/issues/1711)) ([a23eeab](https://github.com/dasch-swiss/dsp-das/commit/a23eeab730bb5a98aa39541c01a7ea9e5dce442f))
* create resource issue (DEV-3913) ([#1705](https://github.com/dasch-swiss/dsp-das/issues/1705)) ([79cd6de](https://github.com/dasch-swiss/dsp-das/commit/79cd6def4a07e1cfda8eccaaced41f091c77c69b))
* creating resource issue (DEV-3915)  ([#1708](https://github.com/dasch-swiss/dsp-das/issues/1708)) ([963d5fa](https://github.com/dasch-swiss/dsp-das/commit/963d5fab1395de81887db6c88adcb127fd1de3f1))
* displays all data model properties when new resource is created … ([#1710](https://github.com/dasch-swiss/dsp-das/issues/1710)) ([e2d88e4](https://github.com/dasch-swiss/dsp-das/commit/e2d88e48480afd4673a3268d755942357de0dcce))
* prevents from saving empty property values (DEV-3919) ([#1709](https://github.com/dasch-swiss/dsp-das/issues/1709)) ([dd30cff](https://github.com/dasch-swiss/dsp-das/commit/dd30cfff9bb94fa64c21ee467e5a6fd1d20b1fce))
* removed decimal property default value (DEV-3923) ([#1712](https://github.com/dasch-swiss/dsp-das/issues/1712)) ([53f85ce](https://github.com/dasch-swiss/dsp-das/commit/53f85ce21601afa7a3cbb019ab5b2652a81d0c6e))
* side dialog position (DEV-3914) ([#1707](https://github.com/dasch-swiss/dsp-das/issues/1707)) ([14a7e14](https://github.com/dasch-swiss/dsp-das/commit/14a7e14641c58a29b071a6e9fb7dbddf8183c6bc))

## [11.16.0](https://github.com/dasch-swiss/dsp-das/compare/v11.15.0...v11.16.0) (2024-07-23)


### Enhancements

* recursive incoming links loading (DEV-3792) ([#1699](https://github.com/dasch-swiss/dsp-das/issues/1699)) ([58072ad](https://github.com/dasch-swiss/dsp-das/commit/58072adf5ec5f603418cc5cc23b4ecd0f815a0fa))


### Bug Fixes

* added localization service ([#1702](https://github.com/dasch-swiss/dsp-das/issues/1702)) ([b2d3df3](https://github.com/dasch-swiss/dsp-das/commit/b2d3df360ceff609b2577234a2ab2e212c851708))
* adding new property boolean value (DEV-3833) ([#1700](https://github.com/dasch-swiss/dsp-das/issues/1700)) ([281212d](https://github.com/dasch-swiss/dsp-das/commit/281212d9ae28078d68a0430f589d8a00baa93232))
* compound object page reset when loading a new resource  ([#1698](https://github.com/dasch-swiss/dsp-das/issues/1698)) ([8680542](https://github.com/dasch-swiss/dsp-das/commit/868054281cf952ab9c37e9b3b8d9c061ee37d8a9))
* in seach, reload the selected resource after editing ([#1703](https://github.com/dasch-swiss/dsp-das/issues/1703)) ([3e92399](https://github.com/dasch-swiss/dsp-das/commit/3e92399399cc831d62857a1ed1e247bdd33b2e03))
* projectRestrictedViewSettings selector (DEV-3888) ([#1696](https://github.com/dasch-swiss/dsp-das/issues/1696)) ([6ca419c](https://github.com/dasch-swiss/dsp-das/commit/6ca419ca5615d7fc4a9411bf44daddfda1d7cd1d))
* resource property create dialog, resource info bar project data … ([#1701](https://github.com/dasch-swiss/dsp-das/issues/1701)) ([199e585](https://github.com/dasch-swiss/dsp-das/commit/199e585f0da33b7fbbca26b90b0c21766d36222a))


### Maintenance

* remove unused ([#1684](https://github.com/dasch-swiss/dsp-das/issues/1684)) ([b4932aa](https://github.com/dasch-swiss/dsp-das/commit/b4932aa0f5a394f70368dbf027e9ab4565644a37))

## [11.15.0](https://github.com/dasch-swiss/dsp-das/compare/v11.14.0...v11.15.0) (2024-07-12)


### Enhancements

* resource image format settings (DEV-3834) ([#1687](https://github.com/dasch-swiss/dsp-das/issues/1687)) ([2a4175d](https://github.com/dasch-swiss/dsp-das/commit/2a4175db7a122e9d145624c9032dcd1f342eae07))


### Bug Fixes

* does not preserve image format on resource change (DEV-3834) ([#1692](https://github.com/dasch-swiss/dsp-das/issues/1692)) ([ff35be7](https://github.com/dasch-swiss/dsp-das/commit/ff35be7ff25b191d79adc271d5364d5315ea8ad5))
* opening Salsah links  (DEV-3830) ([#1689](https://github.com/dasch-swiss/dsp-das/issues/1689)) ([c54a249](https://github.com/dasch-swiss/dsp-das/commit/c54a2496f6cbd5eb0691959dc2c88fb8b354dcfc))
* remove link value that is marked as deleted ([#1685](https://github.com/dasch-swiss/dsp-das/issues/1685)) ([8b74f0a](https://github.com/dasch-swiss/dsp-das/commit/8b74f0a56463e3557687a3fd5f64a2b0045ccb69))
* Url encode ingest upload url in order to support special characters in filenames (DEV-3865) ([#1691](https://github.com/dasch-swiss/dsp-das/issues/1691)) ([b6c1f4c](https://github.com/dasch-swiss/dsp-das/commit/b6c1f4cc37eaba6fe01a4dfafb957863fff66d3a))


### Maintenance

* **test:** Use docker compose in justfile instead of deprecated docker-compose ([#1690](https://github.com/dasch-swiss/dsp-das/issues/1690)) ([0536a23](https://github.com/dasch-swiss/dsp-das/commit/0536a23287c7bbc2e2b4ee6e441fd9ed47f31845))

## [11.14.0](https://github.com/dasch-swiss/dsp-das/compare/v11.13.0...v11.14.0) (2024-07-08)


### Enhancements

* Add k6 brower performance test ([#1666](https://github.com/dasch-swiss/dsp-das/issues/1666)) ([6fb4787](https://github.com/dasch-swiss/dsp-das/commit/6fb478788af1f868e5ea0f63d7c91c21f247993b))
* erase project confirmation dialog + translations (DEV-3734) ([#1679](https://github.com/dasch-swiss/dsp-das/issues/1679)) ([e4b7ef0](https://github.com/dasch-swiss/dsp-das/commit/e4b7ef0341bd7fb711a8317e9da40fd7b6b313ff))


### Bug Fixes

* **cardinality change:** include other properties, set the new cardinality ([#1678](https://github.com/dasch-swiss/dsp-das/issues/1678)) ([3ce729e](https://github.com/dasch-swiss/dsp-das/commit/3ce729e4f2a36da39e4b5f0116cb4a7a5a09da09))
* editing a stillimage properties keep the same page active ([#1677](https://github.com/dasch-swiss/dsp-das/issues/1677)) ([acfa48e](https://github.com/dasch-swiss/dsp-das/commit/acfa48e247197c0d8cbebeeff78b69ec25d47256))
* erase project short code validation (DEV-3734) ([#1683](https://github.com/dasch-swiss/dsp-das/issues/1683)) ([ce13e25](https://github.com/dasch-swiss/dsp-das/commit/ce13e2502064646fd68f20ca51df3f7ba32b4064))
* remove closed bracket in href link ([#1682](https://github.com/dasch-swiss/dsp-das/issues/1682)) ([aebd0ed](https://github.com/dasch-swiss/dsp-das/commit/aebd0ed35378fba459245dccb29aec691fc27de6))


### Maintenance

* **add user form:** remove validation and error msgs ([#1675](https://github.com/dasch-swiss/dsp-das/issues/1675)) ([ada9505](https://github.com/dasch-swiss/dsp-das/commit/ada950568e6a3488062c1da3753a0dbdeb402c8e))

## [11.13.0](https://github.com/dasch-swiss/dsp-das/compare/v11.12.1...v11.13.0) (2024-07-01)


### Enhancements

* erase project + translations (DEV-3734) ([#1674](https://github.com/dasch-swiss/dsp-das/issues/1674)) ([a439b78](https://github.com/dasch-swiss/dsp-das/commit/a439b783ffaa55270cd3fd5aea35563bc11b3021))
* incoming links paging and pager component (DEV-3792) ([#1668](https://github.com/dasch-swiss/dsp-das/issues/1668)) ([aabb7c6](https://github.com/dasch-swiss/dsp-das/commit/aabb7c64ed32ab6d47b3d9cff4792b9d3504a71e))


### Bug Fixes

* add comment label in properties comment fields ([#1667](https://github.com/dasch-swiss/dsp-das/issues/1667)) ([9348ba8](https://github.com/dasch-swiss/dsp-das/commit/9348ba83052e0254b9c4ec397a56dfb4dce619f6))
* change notification error message ([#1661](https://github.com/dasch-swiss/dsp-das/issues/1661)) ([8a3eb23](https://github.com/dasch-swiss/dsp-das/commit/8a3eb2380de64281245d4d9c477ba91a77db3eac))
* loader displayed on top when editing property values ([#1669](https://github.com/dasch-swiss/dsp-das/issues/1669)) ([3ac1dd0](https://github.com/dasch-swiss/dsp-das/commit/3ac1dd046272fb7e21b8a0d379c871d9ecc6ccc7))
* prevents from scrolling exception (DEV-3774) ([#1673](https://github.com/dasch-swiss/dsp-das/issues/1673)) ([ba4e4dd](https://github.com/dasch-swiss/dsp-das/commit/ba4e4dd89be8f1aa0bdcfee9b6c08d3c92ab14e9))
* project selectors (DEV-3793) ([#1670](https://github.com/dasch-swiss/dsp-das/issues/1670)) ([9e69670](https://github.com/dasch-swiss/dsp-das/commit/9e696705db357d62fb033413481061fb93d3fb2c))
* **properties:** prevent toolbar buttons to trigger unnecessary requests ([#1664](https://github.com/dasch-swiss/dsp-das/issues/1664)) ([823ae59](https://github.com/dasch-swiss/dsp-das/commit/823ae5940784866ccff0fa71006fd6f10946c622))
* **resource permissions:** check resource permissions for replacing files ([#1662](https://github.com/dasch-swiss/dsp-das/issues/1662)) ([ed18c35](https://github.com/dasch-swiss/dsp-das/commit/ed18c35496a120695add38c0e1a04344574a904d))
* slide toggle flickering issue (DEV-3752) ([#1659](https://github.com/dasch-swiss/dsp-das/issues/1659)) ([4910aea](https://github.com/dasch-swiss/dsp-das/commit/4910aea431740fb9a5b9d1a4f3b841909b56103e))
* tab do not change when a resource is reloaded ([#1672](https://github.com/dasch-swiss/dsp-das/issues/1672)) ([f25f513](https://github.com/dasch-swiss/dsp-das/commit/f25f5138426e246584232858d017c9e2d16c7c10))
* TypeError: Cannot read properties of undefined (reading 'waterma… ([#1671](https://github.com/dasch-swiss/dsp-das/issues/1671)) ([66de497](https://github.com/dasch-swiss/dsp-das/commit/66de497c76904fff7f702b39c9e917316046aa8b))


### Maintenance

* **result list:** make list items more responsive (DEV-3771) ([#1663](https://github.com/dasch-swiss/dsp-das/issues/1663)) ([f98b3c1](https://github.com/dasch-swiss/dsp-das/commit/f98b3c197cce0510539b789e143074f88c5d0b55))


### Documentation

* Update documentation ([#1645](https://github.com/dasch-swiss/dsp-das/issues/1645)) ([81c6240](https://github.com/dasch-swiss/dsp-das/commit/81c62404bbd63da2c40fe411eab1d4266adb6dba))

## [11.12.1](https://github.com/dasch-swiss/dsp-das/compare/v11.12.0...v11.12.1) (2024-06-19)


### Bug Fixes

* no duplicates in compound, no isRegionOf property for annotation ([#1657](https://github.com/dasch-swiss/dsp-das/issues/1657)) ([b85f6a4](https://github.com/dasch-swiss/dsp-das/commit/b85f6a4ee0dd4c45b22e2c79f1634f9fe6bf8491))
* resource link form (DEV-3767) ([#1656](https://github.com/dasch-swiss/dsp-das/issues/1656)) ([43d1edb](https://github.com/dasch-swiss/dsp-das/commit/43d1edbceced151a3048c158729f8b253063bb46))

## [11.12.0](https://github.com/dasch-swiss/dsp-das/compare/v11.11.0...v11.12.0) (2024-06-18)


### Enhancements

* displays slide toggle for boolean property (DEV-3752) ([#1648](https://github.com/dasch-swiss/dsp-das/issues/1648)) ([f4d5765](https://github.com/dasch-swiss/dsp-das/commit/f4d5765a4e0e2a50f495452e4f625d81000e8e43))


### Bug Fixes

* **dialog:** set height to make dialog scroll ([#1653](https://github.com/dasch-swiss/dsp-das/issues/1653)) ([fb6a9d6](https://github.com/dasch-swiss/dsp-das/commit/fb6a9d65f2c989a4b349a24ad58e870ddf075eee))
* display all properties in compound resource ([#1654](https://github.com/dasch-swiss/dsp-das/issues/1654)) ([36184bb](https://github.com/dasch-swiss/dsp-das/commit/36184bbc941bac8e520bb98b2c46121b562db6a8))
* display ontology labels in prefffered language (DEV-3739) ([#1651](https://github.com/dasch-swiss/dsp-das/issues/1651)) ([2dfd44d](https://github.com/dasch-swiss/dsp-das/commit/2dfd44d37ea972c62968150638130cfef2b26da1))
* load ontologies (DEV-3758) ([#1652](https://github.com/dasch-swiss/dsp-das/issues/1652)) ([9d55966](https://github.com/dasch-swiss/dsp-das/commit/9d5596613a99d6c4319679d7dbaf74b3821d37c4))
* property value gap adjustment (DEV-3718) ([#1655](https://github.com/dasch-swiss/dsp-das/issues/1655)) ([22b8471](https://github.com/dasch-swiss/dsp-das/commit/22b8471a80debdb71e1ca976108fe835731c1175))


### Maintenance

* move list and dialog into nx libraries ([#1649](https://github.com/dasch-swiss/dsp-das/issues/1649)) ([ad0cfb6](https://github.com/dasch-swiss/dsp-das/commit/ad0cfb67dc5bab22983d5d703c42ab6aa448399b))

## [11.11.0](https://github.com/dasch-swiss/dsp-das/compare/v11.10.3...v11.11.0) (2024-06-13)


### Enhancements

* add labels to every input ([#1644](https://github.com/dasch-swiss/dsp-das/issues/1644)) ([6e463ae](https://github.com/dasch-swiss/dsp-das/commit/6e463aebb5995cbba6d4a263c0bf1b31819c8a20))
* link value autocomplete, property values css adjustments (DEV-3718) ([#1647](https://github.com/dasch-swiss/dsp-das/issues/1647)) ([fcea70c](https://github.com/dasch-swiss/dsp-das/commit/fcea70cd558bae703ac0d9a5c3d8bf4a02c66f80))
* property values row colour (DEV-3732) ([#1640](https://github.com/dasch-swiss/dsp-das/issues/1640)) ([bd0f6e4](https://github.com/dasch-swiss/dsp-das/commit/bd0f6e48cde14ae82ea1db95e27c5152e2d8fce3))


### Bug Fixes

* better display interval properties ([#1641](https://github.com/dasch-swiss/dsp-das/issues/1641)) ([45d5edb](https://github.com/dasch-swiss/dsp-das/commit/45d5edbde0653b314372eec30c1b876363f318f0))
* search autocomplete adjustments (DEV-3718) ([#1642](https://github.com/dasch-swiss/dsp-das/issues/1642)) ([9c5559a](https://github.com/dasch-swiss/dsp-das/commit/9c5559a826b29cfdf0697bdbfe2d78e0e7c4b363))
* some dialogs are displayed as drawers ([#1638](https://github.com/dasch-swiss/dsp-das/issues/1638)) ([1cd713e](https://github.com/dasch-swiss/dsp-das/commit/1cd713e23d9684664d8690ea311a13e8e08eb659))


### Maintenance

* split video component with its features ([#1643](https://github.com/dasch-swiss/dsp-das/issues/1643)) ([6f6d1f8](https://github.com/dasch-swiss/dsp-das/commit/6f6d1f87c03209ba78b5a6eca4a484caa7802055))

## [11.10.3](https://github.com/dasch-swiss/dsp-das/compare/v11.10.2...v11.10.3) (2024-06-06)


### Bug Fixes

* allows resource related project member or admin to edit its properties (DEV-3723) ([#1636](https://github.com/dasch-swiss/dsp-das/issues/1636)) ([a04bb41](https://github.com/dasch-swiss/dsp-das/commit/a04bb41abd6634063cc83bb36f0f87965598b448))

## [11.10.2](https://github.com/dasch-swiss/dsp-das/compare/v11.10.1...v11.10.2) (2024-06-06)


### Bug Fixes

* resource switching ([#1634](https://github.com/dasch-swiss/dsp-das/issues/1634)) ([173aaa0](https://github.com/dasch-swiss/dsp-das/commit/173aaa030bc1ae40a395ddf5b2435babdd6a5d0e))

## [11.10.1](https://github.com/dasch-swiss/dsp-das/compare/v11.10.0...v11.10.1) (2024-06-05)


### Bug Fixes

* highlighting image region after creating new one (#DEV-3700)  ([#1632](https://github.com/dasch-swiss/dsp-das/issues/1632)) ([ec9807c](https://github.com/dasch-swiss/dsp-das/commit/ec9807c1c001bd30aa5ed7db454e1aeab8e90d03))
* highlights selected image region (#DEV-3700) ([#1630](https://github.com/dasch-swiss/dsp-das/issues/1630)) ([b0b8feb](https://github.com/dasch-swiss/dsp-das/commit/b0b8feb1f794c9f5d0d1a2bd8241c77e64ea4ec1))
* on resource change, display first tab ([#1629](https://github.com/dasch-swiss/dsp-das/issues/1629)) ([bd31f3e](https://github.com/dasch-swiss/dsp-das/commit/bd31f3e603bb620e0eb6412d250857828eba34a0))
* property value add button permissions (#DEV-3723) ([#1633](https://github.com/dasch-swiss/dsp-das/issues/1633)) ([4119a07](https://github.com/dasch-swiss/dsp-das/commit/4119a07d476b4d932a9afcc4301db5a528d106e2))

## [11.10.0](https://github.com/dasch-swiss/dsp-das/compare/v11.9.1...v11.10.0) (2024-05-30)


### Enhancements

* assigns new project to the current user automatically, if creat…(DEV-3658) ([#1600](https://github.com/dasch-swiss/dsp-das/issues/1600)) ([823531c](https://github.com/dasch-swiss/dsp-das/commit/823531cd1a8a1de6ed1bdff951015ea1ab1a1434))
* landing page (DEV-3502) ([#1615](https://github.com/dasch-swiss/dsp-das/issues/1615)) ([c8017bc](https://github.com/dasch-swiss/dsp-das/commit/c8017bc64203595766d98207936e00e7a55bc9bf))
* skeleton loader on landing page (#DEV-3569) ([#1568](https://github.com/dasch-swiss/dsp-das/issues/1568)) ([39eee91](https://github.com/dasch-swiss/dsp-das/commit/39eee91920f6d7395a11ca7d1791bb0b8cd7651b))


### Bug Fixes

* add incoming and standoff links ([#1583](https://github.com/dasch-swiss/dsp-das/issues/1583)) ([5f10868](https://github.com/dasch-swiss/dsp-das/commit/5f108687b1ede529b55c1c11b680873962175932))
* add loader to link value and erase dialog form ([#1597](https://github.com/dasch-swiss/dsp-das/issues/1597)) ([882f5ac](https://github.com/dasch-swiss/dsp-das/commit/882f5ac83b96c9eed4e864165a21a53beda7ad13))
* add loaders on edit label resource and file upload  ([#1619](https://github.com/dasch-swiss/dsp-das/issues/1619)) ([0416259](https://github.com/dasch-swiss/dsp-das/commit/041625959020eadbdad510507a0d432c3b7ee1f0))
* add paragraph support for text value ([#1574](https://github.com/dasch-swiss/dsp-das/issues/1574)) ([24b5763](https://github.com/dasch-swiss/dsp-das/commit/24b5763c0e19fc13e287d858ac3a018f8887a192))
* add regions on image after it is loaded ([#1623](https://github.com/dasch-swiss/dsp-das/issues/1623)) ([ec48b27](https://github.com/dasch-swiss/dsp-das/commit/ec48b2706b7a0bc13066b2de7bde86b32dee7017))
* annotation list refresh (#DEV-3631) ([#1578](https://github.com/dasch-swiss/dsp-das/issues/1578)) ([d4ea5fb](https://github.com/dasch-swiss/dsp-das/commit/d4ea5fbdcedc2de43e91ee4af3a010e28e3d9b33))
* annotation tab is only displayed on image or compound object ([#1624](https://github.com/dasch-swiss/dsp-das/issues/1624)) ([5253bc1](https://github.com/dasch-swiss/dsp-das/commit/5253bc14834efcef45ec831034fdd255bd44bf4e))
* annotations are displayed after opening an image resource ([#1626](https://github.com/dasch-swiss/dsp-das/issues/1626)) ([f44d67c](https://github.com/dasch-swiss/dsp-das/commit/f44d67c23b26c8c835a080773967ab7d7145e43f))
* **annotations:** load the correct resource for annotations ([#1588](https://github.com/dasch-swiss/dsp-das/issues/1588)) ([0f46425](https://github.com/dasch-swiss/dsp-das/commit/0f464251cc55160dab2e8ba977e492ce4966b0b3))
* avoir input loop in resource tabs ([#1611](https://github.com/dasch-swiss/dsp-das/issues/1611)) ([d85dcc4](https://github.com/dasch-swiss/dsp-das/commit/d85dcc4b9386d7ce002ed731bffdacd4ce9f4d37))
* better display projects in searchbar ([#1625](https://github.com/dasch-swiss/dsp-das/issues/1625)) ([2c25d06](https://github.com/dasch-swiss/dsp-das/commit/2c25d06d698c57c370a0b8aac0cb6384fa7b2528))
* bug when updating property value ([#1593](https://github.com/dasch-swiss/dsp-das/issues/1593)) ([ae309bd](https://github.com/dasch-swiss/dsp-das/commit/ae309bd80cdf4de884c3b1f6ce88c1ea96c16101))
* change how text values are handled (html) ([#1579](https://github.com/dasch-swiss/dsp-das/issues/1579)) ([d806de6](https://github.com/dasch-swiss/dsp-das/commit/d806de67d1cfcb4d5e76091ada3a939043781430))
* cli commands ([#1596](https://github.com/dasch-swiss/dsp-das/issues/1596)) ([264ba37](https://github.com/dasch-swiss/dsp-das/commit/264ba37a5f446be65c653e8f822366ba7e37008e))
* comparison viewer changes on different resources inputs ([#1621](https://github.com/dasch-swiss/dsp-das/issues/1621)) ([0032af7](https://github.com/dasch-swiss/dsp-das/commit/0032af78466d6ae2a633f595b2369c2929198196))
* comparison viewer works again ([#1613](https://github.com/dasch-swiss/dsp-das/issues/1613)) ([bed5e85](https://github.com/dasch-swiss/dsp-das/commit/bed5e8529b3f2306234a71cc6087dadde46fb980))
* dates are correctly displayed ([#1598](https://github.com/dasch-swiss/dsp-das/issues/1598)) ([145d73f](https://github.com/dasch-swiss/dsp-das/commit/145d73f824ac798e5c7626a4f92ceade54e66e8a))
* disable name field in data model class ([#1584](https://github.com/dasch-swiss/dsp-das/issues/1584)) ([16dc008](https://github.com/dasch-swiss/dsp-das/commit/16dc0080122afc96689fee41a4842eacc7dc8167))
* display label on compound objects ([#1622](https://github.com/dasch-swiss/dsp-das/issues/1622)) ([223fdf8](https://github.com/dasch-swiss/dsp-das/commit/223fdf8b40f66f497672088a4751f2290f372a3e))
* end full text search menu items with three dots instead of cropping (DEV-3648) ([#1592](https://github.com/dasch-swiss/dsp-das/issues/1592)) ([23b75f8](https://github.com/dasch-swiss/dsp-das/commit/23b75f829fd54a9695402a12f1c8d8587393ac32))
* **erasing resource:** reintroduce necessary comment ([#1581](https://github.com/dasch-swiss/dsp-das/issues/1581)) ([f65fd44](https://github.com/dasch-swiss/dsp-das/commit/f65fd44ba0befdf7e0b14a619e81d44b821a71ec))
* Fix setting 'status' undefined error ([#1605](https://github.com/dasch-swiss/dsp-das/issues/1605)) ([f8fa04a](https://github.com/dasch-swiss/dsp-das/commit/f8fa04a8775431fb35ef5e70c427cf3e5df665a4))
* include a comment when creating a new value ([#1580](https://github.com/dasch-swiss/dsp-das/issues/1580)) ([09dc783](https://github.com/dasch-swiss/dsp-das/commit/09dc783d9166a9ed5f3c2bf4b132890ff3cf59c2))
* incoming and standoff links are ordered alphabetically ([#1594](https://github.com/dasch-swiss/dsp-das/issues/1594)) ([aa66e31](https://github.com/dasch-swiss/dsp-das/commit/aa66e311f472013db95cf92b1690bf4922558f34))
* incoming resources without permissions also skips incoming resou… ([#1606](https://github.com/dasch-swiss/dsp-das/issues/1606)) ([1075dd6](https://github.com/dasch-swiss/dsp-das/commit/1075dd69b99a220d0307e352d6d175b334dc7674))
* **loading state:** use correct loading state ([#1569](https://github.com/dasch-swiss/dsp-das/issues/1569)) ([ce81f99](https://github.com/dasch-swiss/dsp-das/commit/ce81f99c5d56bf49dc6c7775abb1d29b28a5b957))
* **menu:** display only when an action is possible ([#1582](https://github.com/dasch-swiss/dsp-das/issues/1582)) ([8666fd6](https://github.com/dasch-swiss/dsp-das/commit/8666fd68fc2b604ea3d7eb013a04bfdccac0b28a))
* only use pendo in production ([#1577](https://github.com/dasch-swiss/dsp-das/issues/1577)) ([cc24204](https://github.com/dasch-swiss/dsp-das/commit/cc24204d20e7a4ea4dff96533054ffd2fb8ea9ab))
* permissions in property values ([#1595](https://github.com/dasch-swiss/dsp-das/issues/1595)) ([f3b9789](https://github.com/dasch-swiss/dsp-das/commit/f3b9789da371f5d73811bff76a25fdabbe416048))
* project link (DEV-3666) ([#1603](https://github.com/dasch-swiss/dsp-das/issues/1603)) ([c600c2c](https://github.com/dasch-swiss/dsp-das/commit/c600c2c6b956a935a2f2b6aaa1def12130a07b5c))
* **project members list:** force reload project membership ([#1571](https://github.com/dasch-swiss/dsp-das/issues/1571)) ([5a05e82](https://github.com/dasch-swiss/dsp-das/commit/5a05e820faa0e6521aa2e07d8626503c42a0be44))
* project settings ([#1627](https://github.com/dasch-swiss/dsp-das/issues/1627)) ([948fd33](https://github.com/dasch-swiss/dsp-das/commit/948fd33da227d14f5713f06ff3d4bf77f046a37a))
* property info edit permission (#DEV-3601), property form controls ux improvement (#DEV-3595) ([#1575](https://github.com/dasch-swiss/dsp-das/issues/1575)) ([595a958](https://github.com/dasch-swiss/dsp-das/commit/595a95854585beebed31a66f232aea155b894915))
* refresh incoming resource (DEV-3676) ([#1609](https://github.com/dasch-swiss/dsp-das/issues/1609)) ([999fb33](https://github.com/dasch-swiss/dsp-das/commit/999fb33950b66e436923f95bb2c4989c34ebc935))
* reloads user projects after update (#DEV-3653) ([#1591](https://github.com/dasch-swiss/dsp-das/issues/1591)) ([4ea6647](https://github.com/dasch-swiss/dsp-das/commit/4ea66472e569a7d21bef69bd0ead50406d1323e8))
* replace resource image (DEV-3679) ([#1614](https://github.com/dasch-swiss/dsp-das/issues/1614)) ([dab4e85](https://github.com/dasch-swiss/dsp-das/commit/dab4e8519a878a9f4c7a0ac4368390d9c583a68d))
* resource action permissions (DEV-3654) ([#1599](https://github.com/dasch-swiss/dsp-das/issues/1599)) ([51841cb](https://github.com/dasch-swiss/dsp-das/commit/51841cbc486077058cd87c2c39eb17ffb7ef65db))
* resource class form bug ([#1610](https://github.com/dasch-swiss/dsp-das/issues/1610)) ([74e9ad6](https://github.com/dasch-swiss/dsp-das/commit/74e9ad66b49b2eed87a1e353c2093ad745976b05))
* **resource component:** use getter ([#1576](https://github.com/dasch-swiss/dsp-das/issues/1576)) ([9a24be0](https://github.com/dasch-swiss/dsp-das/commit/9a24be0bf506b1d45c059cd1b153c1edf1d260a8))
* resource initialisation (DEV-3656) ([#1590](https://github.com/dasch-swiss/dsp-das/issues/1590)) ([381d4f2](https://github.com/dasch-swiss/dsp-das/commit/381d4f2532c33b579a70e6b7f41bf846b1b2e6c4))
* resource is not reloaded after label update (#DEV-3607) ([#1589](https://github.com/dasch-swiss/dsp-das/issues/1589)) ([3a8799d](https://github.com/dasch-swiss/dsp-das/commit/3a8799db9deb11e5015a52a471352ffe1055eb86))
* resource list update (DEV-3691) ([#1616](https://github.com/dasch-swiss/dsp-das/issues/1616)) ([eb521c2](https://github.com/dasch-swiss/dsp-das/commit/eb521c2d7348b002d64ffd3f4702bea0508358bf))
* resource metadata are loaded ([#1618](https://github.com/dasch-swiss/dsp-das/issues/1618)) ([58f87bd](https://github.com/dasch-swiss/dsp-das/commit/58f87bd1a1b2dbc87f0ea2174ca0b2c72dddef5f))
* standoff links are clickable ([#1585](https://github.com/dasch-swiss/dsp-das/issues/1585)) ([2494a60](https://github.com/dasch-swiss/dsp-das/commit/2494a604c2144193f84689019cf0556a51f7b9ea))
* title label update (DEV-3664) ([#1601](https://github.com/dasch-swiss/dsp-das/issues/1601)) ([f3dea4d](https://github.com/dasch-swiss/dsp-das/commit/f3dea4df847b170940e7e4ed1bfa7b2d4e22a3ba))
* Various add/edit resource property value bugs (DEV-3667) ([#1604](https://github.com/dasch-swiss/dsp-das/issues/1604)) ([c784da1](https://github.com/dasch-swiss/dsp-das/commit/c784da165e1edaf1b7d48b0ea47f948e2e0ebb77))
* video resource TimeRange exception (DEV-3677) ([#1612](https://github.com/dasch-swiss/dsp-das/issues/1612)) ([770ab9f](https://github.com/dasch-swiss/dsp-das/commit/770ab9f63c4de02592b59aef76b65d1427e25037))


### Maintenance

* ontologies / properties editor ([#1564](https://github.com/dasch-swiss/dsp-das/issues/1564)) ([ebd3245](https://github.com/dasch-swiss/dsp-das/commit/ebd3245e843cf7fc208408fc81a25b7f571c8e8d))
* remove unused code ([#1586](https://github.com/dasch-swiss/dsp-das/issues/1586)) ([0b4b554](https://github.com/dasch-swiss/dsp-das/commit/0b4b55426a695fd1afb1ea7e8fc6e5174f78799d))
* remove unused service value operation event ([#1617](https://github.com/dasch-swiss/dsp-das/issues/1617)) ([65c94c3](https://github.com/dasch-swiss/dsp-das/commit/65c94c33ed5c0216b819ad98144bb88536b70d99))
* separate compound and region views business logic ([#1607](https://github.com/dasch-swiss/dsp-das/issues/1607)) ([5a0d891](https://github.com/dasch-swiss/dsp-das/commit/5a0d8911251f2c8248b7db5b23d4bf3cb3bcb478))
* tidy up resource.component ([#1587](https://github.com/dasch-swiss/dsp-das/issues/1587)) ([7a2a274](https://github.com/dasch-swiss/dsp-das/commit/7a2a274d0d40f9423c2533a7c27274150266f3ef))
* Use dsp-ingest for file upload (DEV-2628) ([#1602](https://github.com/dasch-swiss/dsp-das/issues/1602)) ([e8ab798](https://github.com/dasch-swiss/dsp-das/commit/e8ab798957d65b124a3eee5229cc562f577787d5))

## [11.9.1](https://github.com/dasch-swiss/dsp-das/compare/v11.9.0...v11.9.1) (2024-05-03)


### Bug Fixes

* alerts user when a resource cannnot be erased ([#1560](https://github.com/dasch-swiss/dsp-das/issues/1560)) ([9ebc9cf](https://github.com/dasch-swiss/dsp-das/commit/9ebc9cf6c6d05894d4eec2f94e3068400e6c447b))
* allows project admin to add members to the project (#DEV-3414) ([#1558](https://github.com/dasch-swiss/dsp-das/issues/1558)) ([6a8850c](https://github.com/dasch-swiss/dsp-das/commit/6a8850ca5ac81000bdaa277a62a786d0abc73bb7))
* resource label (#DEV-3550) ([#1565](https://github.com/dasch-swiss/dsp-das/issues/1565)) ([9186424](https://github.com/dasch-swiss/dsp-das/commit/9186424e122649a9c838bc91223c9d2850a9e02f))
* **system component:** don't dispatch loading state for users; faster loading, prevent reloads on tab change  ([#1562](https://github.com/dasch-swiss/dsp-das/issues/1562)) ([26bb3f4](https://github.com/dasch-swiss/dsp-das/commit/26bb3f45ef5ba017f6b8f2774a7c7b59ae4d1a3c))
* **user form:** set form to required (DEV-3527) ([#1559](https://github.com/dasch-swiss/dsp-das/issues/1559)) ([6c5ead8](https://github.com/dasch-swiss/dsp-das/commit/6c5ead87a46f3866271217d958f945e9a5d04abe))


### Maintenance

* update dsp-js to v9.1.18 ([#1567](https://github.com/dasch-swiss/dsp-das/issues/1567)) ([6ac8de6](https://github.com/dasch-swiss/dsp-das/commit/6ac8de687d13a7c4cf0442847a060d370f6af642))

## [11.9.0](https://github.com/dasch-swiss/dsp-das/compare/v11.8.0...v11.9.0) (2024-04-19)


### Enhancements

* use mat label in mat-form-field ([#1545](https://github.com/dasch-swiss/dsp-das/issues/1545)) ([2dd7f7d](https://github.com/dasch-swiss/dsp-das/commit/2dd7f7d94ce04d29db9fd4a562f4e519bec0222b))
* ux-improvements (DEV-) ([#1542](https://github.com/dasch-swiss/dsp-das/issues/1542)) ([2f45316](https://github.com/dasch-swiss/dsp-das/commit/2f4531665d3cc8ab10d43d0e9d6175d935465477))


### Bug Fixes

* color picker style (DEV-3476) ([#1551](https://github.com/dasch-swiss/dsp-das/issues/1551)) ([aca8800](https://github.com/dasch-swiss/dsp-das/commit/aca8800849cc7ae834f41990bafe3d2731fc8091))
* data-model-class e2e (DEV-) ([#1547](https://github.com/dasch-swiss/dsp-das/issues/1547)) ([9287674](https://github.com/dasch-swiss/dsp-das/commit/9287674aae806f6e6df72fd82db31d74d443bd74))
* filters out "has image file" property (DEV-3477) ([#1548](https://github.com/dasch-swiss/dsp-das/issues/1548)) ([2cd4f60](https://github.com/dasch-swiss/dsp-das/commit/2cd4f6067028390cc3ba573172292d559707a651))
* project member resource edit permissions (#DEV-3479) ([#1554](https://github.com/dasch-swiss/dsp-das/issues/1554)) ([c0909cd](https://github.com/dasch-swiss/dsp-das/commit/c0909cd57ff8a6471074bfb99583550482b53164))
* removed mergeTableCells functionality from CKEditor (#DEV-3473) ([#1552](https://github.com/dasch-swiss/dsp-das/issues/1552)) ([b503cfc](https://github.com/dasch-swiss/dsp-das/commit/b503cfc8390a22b978611b1be6bbc361d7e80e88))
* resource tooltip fit content (#DEV-3383) ([#1553](https://github.com/dasch-swiss/dsp-das/issues/1553)) ([63d9f17](https://github.com/dasch-swiss/dsp-das/commit/63d9f1720dfd2c0b2a082b341943b401c16894bc))


### Maintenance

* Update dsp-js to v9.1.17 ([#1555](https://github.com/dasch-swiss/dsp-das/issues/1555)) ([cefdda0](https://github.com/dasch-swiss/dsp-das/commit/cefdda08bf3bd0f5647c6bb263a6963b2e6d5fca))
* **user-form:** Refactor user form and make proper use of dialog ([#1503](https://github.com/dasch-swiss/dsp-das/issues/1503)) ([4375f44](https://github.com/dasch-swiss/dsp-das/commit/4375f4400f65cbe225b8b677712e5622c45033bc))

## [11.8.0](https://github.com/dasch-swiss/dsp-das/compare/v11.7.5...v11.8.0) (2024-04-05)


### Enhancements

* IIIf image edit component ([#1534](https://github.com/dasch-swiss/dsp-das/issues/1534)) ([bc4c95c](https://github.com/dasch-swiss/dsp-das/commit/bc4c95ce080996dfd0cf2bec5907ea13139dd30d))


### Maintenance

* update dsp-js to v9.1.15 ([#1541](https://github.com/dasch-swiss/dsp-das/issues/1541)) ([85ebd69](https://github.com/dasch-swiss/dsp-das/commit/85ebd6994238d91c063d7e1b3d3a36fa269172a8))

## [11.7.5](https://github.com/dasch-swiss/dsp-das/compare/v11.7.4...v11.7.5) (2024-03-27)


### Bug Fixes

* initialize pendo on app start ([#1535](https://github.com/dasch-swiss/dsp-das/issues/1535)) ([76e5356](https://github.com/dasch-swiss/dsp-das/commit/76e5356b3fd48f1359c51b7fc28bb329fb8c93ad))

## [11.7.4](https://github.com/dasch-swiss/dsp-das/compare/v11.7.3...v11.7.4) (2024-03-22)


### Bug Fixes

* add user by project admin (DEV-3414) ([#1519](https://github.com/dasch-swiss/dsp-das/issues/1519)) ([bc7160d](https://github.com/dasch-swiss/dsp-das/commit/bc7160dac22d43a6b821bea44217857e8ca33c34))
* resource attached project retrieving (#DEV-3424) ([#1525](https://github.com/dasch-swiss/dsp-das/issues/1525)) ([f603c00](https://github.com/dasch-swiss/dsp-das/commit/f603c00b6b5e47aeaf30fbfbf938004e1fa3be9b))
* resource item list value (DEV-3248) ([#1517](https://github.com/dasch-swiss/dsp-das/issues/1517)) ([a415410](https://github.com/dasch-swiss/dsp-das/commit/a415410e395986affc9b7195dd761dea592777c4))
* resource item properties update (DEV-3393) ([#1512](https://github.com/dasch-swiss/dsp-das/issues/1512)) ([da48b72](https://github.com/dasch-swiss/dsp-das/commit/da48b72eb761e0f0e41a984db20cbac80e82689f))


### Maintenance

* update dsp-js to v9.1.14 ([#1530](https://github.com/dasch-swiss/dsp-das/issues/1530)) ([7c8d761](https://github.com/dasch-swiss/dsp-das/commit/7c8d7610af2887e253197e030dfa7309ee76d81b))

## [11.7.3](https://github.com/dasch-swiss/dsp-das/compare/v11.7.2...v11.7.3) (2024-03-12)


### Bug Fixes

* image settings restriction note ([#1518](https://github.com/dasch-swiss/dsp-das/issues/1518)) ([c486dcb](https://github.com/dasch-swiss/dsp-das/commit/c486dcb944e489d0464ede2feed6323e71e60fa6))
* incoming resource gravsearch query comment field set as optional (DEV-3315) ([#1509](https://github.com/dasch-swiss/dsp-das/issues/1509)) ([4695b8b](https://github.com/dasch-swiss/dsp-das/commit/4695b8b9ac0d6a6f33589f89ed7f6eb6d6107dac))

## [11.7.2](https://github.com/dasch-swiss/dsp-das/compare/v11.7.1...v11.7.2) (2024-03-08)


### Bug Fixes

* remove sentry sourcemap on deploy ([#1513](https://github.com/dasch-swiss/dsp-das/issues/1513)) ([8a753f8](https://github.com/dasch-swiss/dsp-das/commit/8a753f8c94eec7ae91c12fe618c9e123623dce98))

## [11.7.1](https://github.com/dasch-swiss/dsp-das/compare/v11.7.0...v11.7.1) (2024-03-08)


### Maintenance

* Update dsp js to v9.1.13 ([#1510](https://github.com/dasch-swiss/dsp-das/issues/1510)) ([2a11675](https://github.com/dasch-swiss/dsp-das/commit/2a11675baa989bc1013217845dd57bbb8596d333))

## [11.7.0](https://github.com/dasch-swiss/dsp-das/compare/v11.6.5...v11.7.0) (2024-03-07)


### Enhancements

* resource state management (DEV-3358) ([#1496](https://github.com/dasch-swiss/dsp-das/issues/1496)) ([48b06bc](https://github.com/dasch-swiss/dsp-das/commit/48b06bc700dcfa219f001e9601078085b325c355))
* watermark with radios and inputs (DEV-3313) ([#1502](https://github.com/dasch-swiss/dsp-das/issues/1502)) ([99096da](https://github.com/dasch-swiss/dsp-das/commit/99096da361ee7be70b94824ee461f77dcd43c761))
* watermark with radios and inputs (DEV-3313) ([#1506](https://github.com/dasch-swiss/dsp-das/issues/1506)) ([6397d37](https://github.com/dasch-swiss/dsp-das/commit/6397d37d7ec0ce511f54540c02eed10f6c61b6b0))


### Bug Fixes

* **docs:** fix dead links in docs ([#1492](https://github.com/dasch-swiss/dsp-das/issues/1492)) ([4558e34](https://github.com/dasch-swiss/dsp-das/commit/4558e343aa5b3f693e925bc295c8e9e8e59c5f8e))
* hotfix for list is undefined (sentry JA-1) ([#1508](https://github.com/dasch-swiss/dsp-das/issues/1508)) ([79301da](https://github.com/dasch-swiss/dsp-das/commit/79301dabf84e058f0e64d90a401481a316364e35))
* image region  comment field  validation removed(DEV-3315) ([#1487](https://github.com/dasch-swiss/dsp-das/issues/1487)) ([985bcd0](https://github.com/dasch-swiss/dsp-das/commit/985bcd05fb157a938bd9ad6da95c186fb080f751))
* refresh image viewer after new item was added (DEV-3277) ([#1491](https://github.com/dasch-swiss/dsp-das/issues/1491)) ([7706ce7](https://github.com/dasch-swiss/dsp-das/commit/7706ce77c2233f15bce51e356cfccabd01178b40))
* removed absolute image size restriction, added sample image (DEV-3304) ([#1484](https://github.com/dasch-swiss/dsp-das/issues/1484)) ([00021a8](https://github.com/dasch-swiss/dsp-das/commit/00021a88b806ef4ad3823fc5beaa2cdb28abccc3))
* resource class item autocomplete refresh and loading (DEV-3371) ([#1504](https://github.com/dasch-swiss/dsp-das/issues/1504)) ([c87de3c](https://github.com/dasch-swiss/dsp-das/commit/c87de3c4f12df37ca497db6329c672960eeda731))


### Maintenance

* add sentry error tracker ([#1507](https://github.com/dasch-swiss/dsp-das/issues/1507)) ([bbcd255](https://github.com/dasch-swiss/dsp-das/commit/bbcd2558994e90032f7fc1bd4ca94f5a934b8f0e))
* cypress cloud only runs after release-please PR is merged ([#1499](https://github.com/dasch-swiss/dsp-das/issues/1499)) ([9920587](https://github.com/dasch-swiss/dsp-das/commit/99205872c43a38248022b10f1e472e8b6d55b2eb))
* forms using multi language inputs should be typed ([#1494](https://github.com/dasch-swiss/dsp-das/issues/1494)) ([17333d0](https://github.com/dasch-swiss/dsp-das/commit/17333d094175b1be20bd30a8cee7a73d679b8191))
* remove unused code in ontology component ([#1472](https://github.com/dasch-swiss/dsp-das/issues/1472)) ([bae7609](https://github.com/dasch-swiss/dsp-das/commit/bae76097ae590fba810b979cc2aa2af47e4ba6a2))
* remove unused unit tests ([#1497](https://github.com/dasch-swiss/dsp-das/issues/1497)) ([5499904](https://github.com/dasch-swiss/dsp-das/commit/5499904806673723fdec02942e905e3a6b2fd9a9))
* run e2e tests after release please actions on cypress cloud  ([#1498](https://github.com/dasch-swiss/dsp-das/issues/1498)) ([5cc4577](https://github.com/dasch-swiss/dsp-das/commit/5cc4577ee41f8d189811be486e2c4ae78624e0a8))
* type chip list input component ([#1501](https://github.com/dasch-swiss/dsp-das/issues/1501)) ([1c75ca5](https://github.com/dasch-swiss/dsp-das/commit/1c75ca5157dd6d97bee44abde4bad83b105f97e1))
* type common input ([#1500](https://github.com/dasch-swiss/dsp-das/issues/1500)) ([860a430](https://github.com/dasch-swiss/dsp-das/commit/860a4305bf86f774f7df074adb54364573b576b4))
* type multi language controls ([#1489](https://github.com/dasch-swiss/dsp-das/issues/1489)) ([42d5112](https://github.com/dasch-swiss/dsp-das/commit/42d51121a06d36b3eeaf88cc975f30b595e88869))


### Documentation

* comply to dsp-docs markdown requirements ([#1490](https://github.com/dasch-swiss/dsp-das/issues/1490)) ([4e99390](https://github.com/dasch-swiss/dsp-das/commit/4e993900defe0ae322185e77a08f8e3d97866dfe))

## [11.6.5](https://github.com/dasch-swiss/dsp-das/compare/v11.6.4...v11.6.5) (2024-02-27)


### Bug Fixes

* submit button on upload resource does not load indefinitely  ([#1485](https://github.com/dasch-swiss/dsp-das/issues/1485)) ([e1a51b5](https://github.com/dasch-swiss/dsp-das/commit/e1a51b5a224bf532f3a3f0ff8e6b4a49c9b42bd2))

## [11.6.4](https://github.com/dasch-swiss/dsp-das/compare/v11.6.3...v11.6.4) (2024-02-23)


### Bug Fixes

* new list node field error is not displayed ([#1481](https://github.com/dasch-swiss/dsp-das/issues/1481)) ([1ef0823](https://github.com/dasch-swiss/dsp-das/commit/1ef082364c13ead5a537bc32a734372744f1cbda))
* ontology initialisation (DEV-3317) ([#1483](https://github.com/dasch-swiss/dsp-das/issues/1483)) ([be6ec9a](https://github.com/dasch-swiss/dsp-das/commit/be6ec9a5f4b16f4992b79ee69754da74f8b71178))

## [11.6.3](https://github.com/dasch-swiss/dsp-das/compare/v11.6.2...v11.6.3) (2024-02-23)


### Bug Fixes

* highlits section by clicked region in image viewer (DEV-3277) ([#1468](https://github.com/dasch-swiss/dsp-das/issues/1468)) ([50a5db5](https://github.com/dasch-swiss/dsp-das/commit/50a5db556f544f3beaf8b23a26caabd0d7328a85))
* initiates new search when user is logged in sucessfully (DEV-3293) ([#1469](https://github.com/dasch-swiss/dsp-das/issues/1469)) ([70f7f25](https://github.com/dasch-swiss/dsp-das/commit/70f7f25f373e0e054c7cd4240ce969c07450efb0))


### Maintenance

* update dsp-js to v.9.1.12 ([#1478](https://github.com/dasch-swiss/dsp-das/issues/1478)) ([a99cfeb](https://github.com/dasch-swiss/dsp-das/commit/a99cfebbec6aeea49277a32ec6bc52486a564de5))

## [11.6.2](https://github.com/dasch-swiss/dsp-das/compare/v11.6.1...v11.6.2) (2024-02-14)


### Bug Fixes

* link to edit a project ([#1465](https://github.com/dasch-swiss/dsp-das/issues/1465)) ([0acda9e](https://github.com/dasch-swiss/dsp-das/commit/0acda9efd04d5670ee6f1b0ae5790a2702efbfea))
* slider is accessible ([#1467](https://github.com/dasch-swiss/dsp-das/issues/1467)) ([0cd8f3d](https://github.com/dasch-swiss/dsp-das/commit/0cd8f3d789671bba88ba02d7d2140c9d900a7d72))

## [11.6.1](https://github.com/dasch-swiss/dsp-das/compare/v11.6.0...v11.6.1) (2024-02-13)


### Bug Fixes

* improve multi language input touched behavior, add validators ([#1463](https://github.com/dasch-swiss/dsp-das/issues/1463)) ([c70e1cf](https://github.com/dasch-swiss/dsp-das/commit/c70e1cf39ec31780183ebc08cc82193c185a7f01))
* search result list item style (DEV-3280) ([#1464](https://github.com/dasch-swiss/dsp-das/issues/1464)) ([a36fee0](https://github.com/dasch-swiss/dsp-das/commit/a36fee02800d6740d459bd8d1d9b901a7124c514))
* temporary remove image settings tab ([#1461](https://github.com/dasch-swiss/dsp-das/issues/1461)) ([6cbec6b](https://github.com/dasch-swiss/dsp-das/commit/6cbec6bd7317c115310eeff0d21fc3a323ea2c62))

## [11.6.0](https://github.com/dasch-swiss/dsp-das/compare/v11.5.1...v11.6.0) (2024-02-13)


### Enhancements

* **dsp-app:** image settings updates and fixes (DEV-2995) ([#1451](https://github.com/dasch-swiss/dsp-das/issues/1451)) ([f67d528](https://github.com/dasch-swiss/dsp-das/commit/f67d5283cb773da40378a12e848c4a6a9ce3160b))


### Bug Fixes

* add instrumentation to faro sdk ([#1455](https://github.com/dasch-swiss/dsp-das/issues/1455)) ([758ad8e](https://github.com/dasch-swiss/dsp-das/commit/758ad8eab84dcb71c6a45160ec5e77bf8b4587e1))
* **dsp-das:** image viewer padding, arrows style. Resource list name css adjustments (DEV-3276) ([#1456](https://github.com/dasch-swiss/dsp-das/issues/1456)) ([332f8d5](https://github.com/dasch-swiss/dsp-das/commit/332f8d53314933b2075941f78bc8e85ab3481964))
* image settings updates (DEV-2995) ([#1458](https://github.com/dasch-swiss/dsp-das/issues/1458)) ([6cc1ada](https://github.com/dasch-swiss/dsp-das/commit/6cc1ada11b36ea2b162d4b4afed5c40239550d4d))
* loads all projects when membership dialog is opened (DEV-3268) ([#1450](https://github.com/dasch-swiss/dsp-das/issues/1450)) ([3abb8fd](https://github.com/dasch-swiss/dsp-das/commit/3abb8fd7ac98247b23935cd8a763a16eee8eb506))
* remove old "edit project" page url ([#1452](https://github.com/dasch-swiss/dsp-das/issues/1452)) ([3500c22](https://github.com/dasch-swiss/dsp-das/commit/3500c2272f2cfde6ad033c6796a89f03fa2dcc3c))


### Maintenance

* image settings ([#1460](https://github.com/dasch-swiss/dsp-das/issues/1460)) ([238b979](https://github.com/dasch-swiss/dsp-das/commit/238b97949f7ee8ea2f1f69aa7bb69b3d412a51e3))

## [11.5.1](https://github.com/dasch-swiss/dsp-das/compare/v11.5.0...v11.5.1) (2024-02-09)


### Maintenance

* update dsp-js to v9.1.11 ([#1447](https://github.com/dasch-swiss/dsp-das/issues/1447)) ([eb4dfa5](https://github.com/dasch-swiss/dsp-das/commit/eb4dfa5d3ba60ab6761e362dbb13e684d1939b2f))

## [11.5.0](https://github.com/dasch-swiss/dsp-das/compare/v11.4.1...v11.5.0) (2024-02-09)


### Enhancements

* **dsp-das:** image settings (DEV-2995) ([#1440](https://github.com/dasch-swiss/dsp-das/issues/1440)) ([3609b52](https://github.com/dasch-swiss/dsp-das/commit/3609b52c1c31a83f980862d72e7206f58802df4d))
* **dsp-das:** project menu items highlighting (DEV-3103) ([#1444](https://github.com/dasch-swiss/dsp-das/issues/1444)) ([c78ddf7](https://github.com/dasch-swiss/dsp-das/commit/c78ddf7fdffca9c547902bc4d2ed618e1bd2ae87))


### Bug Fixes

* list item delete (DEV-3267) ([#1446](https://github.com/dasch-swiss/dsp-das/issues/1446)) ([affd20f](https://github.com/dasch-swiss/dsp-das/commit/affd20f61e11437c4ddd4062df6287d22117c01e))
* styling issue in project membership ([#1443](https://github.com/dasch-swiss/dsp-das/issues/1443)) ([7825d3d](https://github.com/dasch-swiss/dsp-das/commit/7825d3d772701c18dbe7ea117d5ac9ae11d53721))
* user can create a project if no active project exists ([#1441](https://github.com/dasch-swiss/dsp-das/issues/1441)) ([3cc36d9](https://github.com/dasch-swiss/dsp-das/commit/3cc36d947770741e0650be2c28c77fc194cca163))

## [11.4.1](https://github.com/dasch-swiss/dsp-das/compare/v11.4.0...v11.4.1) (2024-02-07)


### Bug Fixes

* authentication with email works ([#1438](https://github.com/dasch-swiss/dsp-das/issues/1438)) ([cbcdf30](https://github.com/dasch-swiss/dsp-das/commit/cbcdf30ae3847d29adc8d9056976594fc8f6210c))

## [11.4.0](https://github.com/dasch-swiss/dsp-das/compare/v11.3.4...v11.4.0) (2024-02-06)


### Enhancements

* add openApi generated code ([#1431](https://github.com/dasch-swiss/dsp-das/issues/1431)) ([0bffe04](https://github.com/dasch-swiss/dsp-das/commit/0bffe04bf47cff016499a4e6606caa690c1a70d1))


### Bug Fixes

* list node gets updated ([#1437](https://github.com/dasch-swiss/dsp-das/issues/1437)) ([6b8aa08](https://github.com/dasch-swiss/dsp-das/commit/6b8aa088dc959ba6ed0af68d3e6e89860c07a414))
* login works with specific api errors  ([#1433](https://github.com/dasch-swiss/dsp-das/issues/1433)) ([bb60878](https://github.com/dasch-swiss/dsp-das/commit/bb60878e348a753aa53ab7578894508bd40298d8))


### Maintenance

* flex slider in parent element ([#1429](https://github.com/dasch-swiss/dsp-das/issues/1429)) ([e0279fd](https://github.com/dasch-swiss/dsp-das/commit/e0279fdecff98744e6cb0305106d8df7a7d63a01))
* update eslint packages ([#1430](https://github.com/dasch-swiss/dsp-das/issues/1430)) ([64658ce](https://github.com/dasch-swiss/dsp-das/commit/64658ce054e1805bbf9514ffc8ec0ca93299c9a5))

## [11.3.4](https://github.com/dasch-swiss/dsp-das/compare/v11.3.3...v11.3.4) (2024-02-01)


### Bug Fixes

* **dsp-das:** Enables rich text saving when creating new text value f…  d48bf85 …or property. (DEV-3247) ([#1427](https://github.com/dasch-swiss/dsp-das/issues/1427)) ([f8739ba](https://github.com/dasch-swiss/dsp-das/commit/f8739ba655c7bfbda2cdbb7946951efbcd069e06))

## [11.3.3](https://github.com/dasch-swiss/dsp-das/compare/v11.3.2...v11.3.3) (2024-02-01)


### Bug Fixes

* add cookie auth for iiif resources ([#1425](https://github.com/dasch-swiss/dsp-das/issues/1425)) ([dfeec97](https://github.com/dasch-swiss/dsp-das/commit/dfeec97c78ac0dcd5d262d09a67198e0854173d0))

## [11.3.2](https://github.com/dasch-swiss/dsp-das/compare/v11.3.1...v11.3.2) (2024-02-01)


### Bug Fixes

* string instead of enum for environment config ([#1423](https://github.com/dasch-swiss/dsp-das/issues/1423)) ([fc92eaa](https://github.com/dasch-swiss/dsp-das/commit/fc92eaa88f768338dcc1e2fa07295c93c03098b2))

## [11.3.1](https://github.com/dasch-swiss/dsp-das/compare/v11.3.0...v11.3.1) (2024-01-31)


### Bug Fixes

* display resource permission warning message ([#1414](https://github.com/dasch-swiss/dsp-das/issues/1414)) ([5a8d739](https://github.com/dasch-swiss/dsp-das/commit/5a8d7393ee164ee4a4bee4bb5b6d0a7f4596cdd8))
* **dsp-app:** resource link permissions (DEV-3252) ([#1419](https://github.com/dasch-swiss/dsp-das/issues/1419)) ([72132f0](https://github.com/dasch-swiss/dsp-das/commit/72132f035b3ed7f269539d947c150d868bb6248c))
* **dsp-das:** Enables rich text saving when creating new text value f… ([#1417](https://github.com/dasch-swiss/dsp-das/issues/1417)) ([f3c9204](https://github.com/dasch-swiss/dsp-das/commit/f3c92049d53668d2915313f37c61959fa7e91d73))
* no bearer auth on iiif images ([#1410](https://github.com/dasch-swiss/dsp-das/issues/1410)) ([a5a00e9](https://github.com/dasch-swiss/dsp-das/commit/a5a00e9dbcdc5ee6d5a27948ac9da00f284ca73f))
* no faro in dev ([#1412](https://github.com/dasch-swiss/dsp-das/issues/1412)) ([22ce0eb](https://github.com/dasch-swiss/dsp-das/commit/22ce0eb1c55de424f519a025d8b1b929a45471a6))
* test pass instrumentation validation ([#1421](https://github.com/dasch-swiss/dsp-das/issues/1421)) ([36fd44a](https://github.com/dasch-swiss/dsp-das/commit/36fd44a56d4ba4b121b95dedb42185ae110c98a6))
* testing passes ([#1422](https://github.com/dasch-swiss/dsp-das/issues/1422)) ([66fd88e](https://github.com/dasch-swiss/dsp-das/commit/66fd88e59f8f5e56e5b5e5a169c976326454aa1b))
* various errors ([#1416](https://github.com/dasch-swiss/dsp-das/issues/1416)) ([534e96b](https://github.com/dasch-swiss/dsp-das/commit/534e96bd7b5140aa7e078c39140d2dd88e90e3a0))
* various fixes ([#1418](https://github.com/dasch-swiss/dsp-das/issues/1418)) ([c2db7bf](https://github.com/dasch-swiss/dsp-das/commit/c2db7bf1adf64076f7f9897e56d0f37dab17b1c1))
* various fixes ([#1420](https://github.com/dasch-swiss/dsp-das/issues/1420)) ([d88aa17](https://github.com/dasch-swiss/dsp-das/commit/d88aa175c1bf469eb265b044cbf0c0a0e24a5bc2))


### Maintenance

* **boolean-value:** assign class to get the same height as other forms ([#1415](https://github.com/dasch-swiss/dsp-das/issues/1415)) ([7768c2d](https://github.com/dasch-swiss/dsp-das/commit/7768c2d14d1f07614437c0aaa9fa4729e762574b))
* remove datadog ([#1413](https://github.com/dasch-swiss/dsp-das/issues/1413)) ([bda4786](https://github.com/dasch-swiss/dsp-das/commit/bda4786bdb6ac96e2bf937c086e9adb7d89aac3d))

## [11.3.0](https://github.com/dasch-swiss/dsp-das/compare/v11.2.0...v11.3.0) (2024-01-30)


### Enhancements

* add Grafana faro ([#1407](https://github.com/dasch-swiss/dsp-das/issues/1407)) ([67534ab](https://github.com/dasch-swiss/dsp-das/commit/67534abce0fec994358b1e9de049349e12cc36a6))


### Bug Fixes

* Add empty bearer token by default for JS LIB ([#1406](https://github.com/dasch-swiss/dsp-das/issues/1406)) ([f424623](https://github.com/dasch-swiss/dsp-das/commit/f4246231dca1409e19c26472becc9c175154ae4d))
* add faro instrumentaton ([#1409](https://github.com/dasch-swiss/dsp-das/issues/1409)) ([25701c6](https://github.com/dasch-swiss/dsp-das/commit/25701c6e639a4cdb2e8cf0ac27b2f84815a1a887))
* auth guard waits for autologin to happen ([#1399](https://github.com/dasch-swiss/dsp-das/issues/1399)) ([20eb7cf](https://github.com/dasch-swiss/dsp-das/commit/20eb7cfa9d9f4cfeca14db5de9ab0548f4d6e036))
* autologin logs in with iri from jwt ([#1397](https://github.com/dasch-swiss/dsp-das/issues/1397)) ([d8314ea](https://github.com/dasch-swiss/dsp-das/commit/d8314eaf6854ae9ed2757c5b0de3a7e563bf3e51))
* display error on error handler ([#1401](https://github.com/dasch-swiss/dsp-das/issues/1401)) ([d0d0ac4](https://github.com/dasch-swiss/dsp-das/commit/d0d0ac4f5632e046e226b743946711e3c670e171))
* **dsp-app:** fixes no search results section (DEV-3240) ([#1398](https://github.com/dasch-swiss/dsp-das/issues/1398)) ([60def06](https://github.com/dasch-swiss/dsp-das/commit/60def061946d82bc584740603da8a18b0b2332df))
* **dsp-app:** Moved reusable form validators to single place. (#DEV-3222) ([#1381](https://github.com/dasch-swiss/dsp-das/issues/1381)) ([1d0f53b](https://github.com/dasch-swiss/dsp-das/commit/1d0f53be56d45263996a210521939f990d91e529))
* **dsp-app:** performs gravsearch count from advanced search ([#1404](https://github.com/dasch-swiss/dsp-das/issues/1404)) ([07a9686](https://github.com/dasch-swiss/dsp-das/commit/07a9686d85ce15b1eaf6eabcfc27391a161bab2b))
* error handler display errors ([#1403](https://github.com/dasch-swiss/dsp-das/issues/1403)) ([e7f0ddd](https://github.com/dasch-swiss/dsp-das/commit/e7f0dddd18c5b7950faabfdc37f3c83a868b82a2))
* language input bug for list item ([#1405](https://github.com/dasch-swiss/dsp-das/issues/1405)) ([79f6bd8](https://github.com/dasch-swiss/dsp-das/commit/79f6bd800b8afb689a38596042fcd4267d934a1e))
* list item language can be changed ([#1402](https://github.com/dasch-swiss/dsp-das/issues/1402)) ([98d56bd](https://github.com/dasch-swiss/dsp-das/commit/98d56bd6a2f9452f9af88b52989e74882b7cd572))


### Maintenance

* authentication flow improved, watch localStorage for changes ([#1393](https://github.com/dasch-swiss/dsp-das/issues/1393)) ([edf4dfa](https://github.com/dasch-swiss/dsp-das/commit/edf4dfa2fa2909306791f410a97ba0f58d77e089))
* new AppErrorHandler ([#1396](https://github.com/dasch-swiss/dsp-das/issues/1396)) ([b679646](https://github.com/dasch-swiss/dsp-das/commit/b679646bbfd5ce6f4a2dd0c29ce72a89accd07ec))
* remove ngxs storage plugin package ([#1395](https://github.com/dasch-swiss/dsp-das/issues/1395)) ([7e44b14](https://github.com/dasch-swiss/dsp-das/commit/7e44b14c60b4c0c4d4b0b249f7ee9f15f2e0c06a))

## [11.2.0](https://github.com/dasch-swiss/dsp-das/compare/v11.1.7...v11.2.0) (2024-01-26)


### Enhancements

* create api routes for /admin ([#1318](https://github.com/dasch-swiss/dsp-das/issues/1318)) ([da5f289](https://github.com/dasch-swiss/dsp-das/commit/da5f2894d24be67ec5106696ac11f2848062b0f5))
* **dsp-app:** introduced ontology class item count from state ([#1358](https://github.com/dasch-swiss/dsp-das/issues/1358)) ([f8984e4](https://github.com/dasch-swiss/dsp-das/commit/f8984e4c2bb488043e71892e9a8e4ac9af315492))
* **project form:** creating a new project with an existing short code (DEV-3204) ([#1368](https://github.com/dasch-swiss/dsp-das/issues/1368)) ([d231c51](https://github.com/dasch-swiss/dsp-das/commit/d231c519bc3d6e5d6429ea57ae55e9a128513432))
* **projects:** caches projects loading, removed readProjects from state model. #DEV-2913 ([#1341](https://github.com/dasch-swiss/dsp-das/issues/1341)) ([7ebd126](https://github.com/dasch-swiss/dsp-das/commit/7ebd126e46ea2522351247a764eaa64f20a1a64c))
* update @dasch-swiss/jdnconvertiblecalendar and @dasch-swiss/jdnconvertiblecalendardateadapter ([#1362](https://github.com/dasch-swiss/dsp-das/issues/1362)) ([cf1cd76](https://github.com/dasch-swiss/dsp-das/commit/cf1cd769740589cd4012d326661ba5c5276031dd))


### Bug Fixes

* #DEV-3111, #DEV-3108, #DEV-3118 project initialisation from url ([#1316](https://github.com/dasch-swiss/dsp-das/issues/1316)) ([4e5c19a](https://github.com/dasch-swiss/dsp-das/commit/4e5c19a992d00a7593534d72e3e96506b269c86c))
* add icon to common input ([#1333](https://github.com/dasch-swiss/dsp-das/issues/1333)) ([7d58e69](https://github.com/dasch-swiss/dsp-das/commit/7d58e6987fd4b0fd7cd1a213e2e6cda4817eca76))
* add min and max length to keywords validators ([#1379](https://github.com/dasch-swiss/dsp-das/issues/1379)) ([2c4852b](https://github.com/dasch-swiss/dsp-das/commit/2c4852b787667a7af56dd6733f9220f7972e7d44))
* add tooltip on non accessible list ([#1345](https://github.com/dasch-swiss/dsp-das/issues/1345)) ([a96f40b](https://github.com/dasch-swiss/dsp-das/commit/a96f40bbac242efb497900d18364d052f616beb4))
* adding new value for optional resource #DEV-3031 ([#1360](https://github.com/dasch-swiss/dsp-das/issues/1360)) ([420a564](https://github.com/dasch-swiss/dsp-das/commit/420a564a8371396f70c196a645e7a25d93a4c78d))
* advanced search number of results bug ([#1388](https://github.com/dasch-swiss/dsp-das/issues/1388)) ([2ad2be0](https://github.com/dasch-swiss/dsp-das/commit/2ad2be011f7c3c0d16ecd78efbd212cff13a3a15))
* api url loaded from environment ([#1332](https://github.com/dasch-swiss/dsp-das/issues/1332)) ([568f078](https://github.com/dasch-swiss/dsp-das/commit/568f07851d0d837a5ec6c9c93f7f7f4b0296f9bc))
* audio slider moves on time change ([#1376](https://github.com/dasch-swiss/dsp-das/issues/1376)) ([0abdfc6](https://github.com/dasch-swiss/dsp-das/commit/0abdfc62a00edad7aa3ad1d7b60513b0e78d93ba))
* cancel button in project form goes back to previous page ([#1385](https://github.com/dasch-swiss/dsp-das/issues/1385)) ([604b2f0](https://github.com/dasch-swiss/dsp-das/commit/604b2f03dd2c78e5fe862d458f504fa10dd602b5))
* class instance adding and preview.  ([#1317](https://github.com/dasch-swiss/dsp-das/issues/1317)) ([3c1e684](https://github.com/dasch-swiss/dsp-das/commit/3c1e684f7b334f35724e13891d89badc81f6a35c))
* close dialog after update ([#1352](https://github.com/dasch-swiss/dsp-das/issues/1352)) ([41d3bb0](https://github.com/dasch-swiss/dsp-das/commit/41d3bb059ccf22038f3008d00f537c12710200d2))
* delete failing e2e test ([3dbca58](https://github.com/dasch-swiss/dsp-das/commit/3dbca58a0575e6f44c1f88530b7e4769656f0266))
* **dsp-app:** handles project edit errors (#DEV-3205) ([#1369](https://github.com/dasch-swiss/dsp-das/issues/1369)) ([27f58b3](https://github.com/dasch-swiss/dsp-das/commit/27f58b3de4c7548c22d549f889e9a48b67412d1d))
* **dsp-app:** manage user membership (#DEV-3218) ([#1373](https://github.com/dasch-swiss/dsp-das/issues/1373)) ([1c0ba4a](https://github.com/dasch-swiss/dsp-das/commit/1c0ba4afa5449bf4f3a2423c8e485b7db641ee1c))
* **dsp-app:** new projects have 20 characters shortcode ([#1279](https://github.com/dasch-swiss/dsp-das/issues/1279)) ([cd3be0d](https://github.com/dasch-swiss/dsp-das/commit/cd3be0d7cafe4ba7c8c5783ba37afd877b82e2f9))
* **dsp-app:** ontology loading, ontology clases refresh, reloads proj… ([#1346](https://github.com/dasch-swiss/dsp-das/issues/1346)) ([9e4fcd3](https://github.com/dasch-swiss/dsp-das/commit/9e4fcd331d739428fea44a017517f464c1d8b24e))
* **dsp-app:** reloads resource list when resource is changed, separates projects and membership loading.. ([#1343](https://github.com/dasch-swiss/dsp-das/issues/1343)) ([b4bd34b](https://github.com/dasch-swiss/dsp-das/commit/b4bd34b3f3cf7f3eaf5c3089df94d7afba549bb5))
* **dsp-app:** Resolves DEV-2687 ([#1336](https://github.com/dasch-swiss/dsp-das/issues/1336)) ([d6211f9](https://github.com/dasch-swiss/dsp-das/commit/d6211f91169d25e1edcbeefc1251b64acfb36616))
* **dsp-app:** resource class form validation (#DEV-3132) ([#1370](https://github.com/dasch-swiss/dsp-das/issues/1370)) ([94e7a48](https://github.com/dasch-swiss/dsp-das/commit/94e7a482904f31347fc47b72a646eaddd67b3ed4))
* **dsp-app:** resource link form (#DEV-3203) ([#1377](https://github.com/dasch-swiss/dsp-das/issues/1377)) ([a0f9afb](https://github.com/dasch-swiss/dsp-das/commit/a0f9afbbc3313c5ae2c9558a9fb7b31057b9ef6b))
* fixed loading coumpound resources #DEV-3096 ([#1326](https://github.com/dasch-swiss/dsp-das/issues/1326)) ([490513e](https://github.com/dasch-swiss/dsp-das/commit/490513ee35a97db4c3446a01bedd694247de261f))
* flickering button ([#1371](https://github.com/dasch-swiss/dsp-das/issues/1371)) ([ec0a850](https://github.com/dasch-swiss/dsp-das/commit/ec0a8500327d923c213d3426b086c65767f9bbc8))
* geoname property lookup ([#1334](https://github.com/dasch-swiss/dsp-das/issues/1334)) ([a491062](https://github.com/dasch-swiss/dsp-das/commit/a491062ea97e617653a5712a555f0724ccfd1f95))
* keywords chip inputs cannot be duplicated ([#1382](https://github.com/dasch-swiss/dsp-das/issues/1382)) ([ac5298a](https://github.com/dasch-swiss/dsp-das/commit/ac5298af507e6f4c157288adc775c9e1705d11b4))
* links to incunabula project ([#1311](https://github.com/dasch-swiss/dsp-das/issues/1311)) ([31a6458](https://github.com/dasch-swiss/dsp-das/commit/31a6458477e1167a0d8e2be9f64c889dff47b7f7))
* list item comment get updated ([#1386](https://github.com/dasch-swiss/dsp-das/issues/1386)) ([1bb85a7](https://github.com/dasch-swiss/dsp-das/commit/1bb85a7887c61a515eb3fd9b37852d1896f35af5))
* **list-view:** correct display logic ([#1378](https://github.com/dasch-swiss/dsp-das/issues/1378)) ([b68f8db](https://github.com/dasch-swiss/dsp-das/commit/b68f8dbf64e4f15afdf5e5ba3fcaa18015054b61))
* loaders, refactored project component getters ([#1361](https://github.com/dasch-swiss/dsp-das/issues/1361)) ([f87c96b](https://github.com/dasch-swiss/dsp-das/commit/f87c96ba8a19e682af44b0723addcbf722ed3ed3))
* merge conflict ([#1308](https://github.com/dasch-swiss/dsp-das/issues/1308)) ([818dcd6](https://github.com/dasch-swiss/dsp-das/commit/818dcd6049171d4c0ff956bb3ff9f88b3bee54ff))
* more readable error message ([#1383](https://github.com/dasch-swiss/dsp-das/issues/1383)) ([c426d92](https://github.com/dasch-swiss/dsp-das/commit/c426d923f9fc88589930076976d72f4bbcda6ab1))
* multi language forms first selection bug ([#1344](https://github.com/dasch-swiss/dsp-das/issues/1344)) ([47a161c](https://github.com/dasch-swiss/dsp-das/commit/47a161c509a51a647f62504c0bba59ca5781fbd9))
* multi-language form default language ([#1353](https://github.com/dasch-swiss/dsp-das/issues/1353)) ([e5fb2fe](https://github.com/dasch-swiss/dsp-das/commit/e5fb2fe1bc40d0d93040c1de6ebe2fddd6a304ee))
* no retry in edit user form ([#1367](https://github.com/dasch-swiss/dsp-das/issues/1367)) ([1f03e7d](https://github.com/dasch-swiss/dsp-das/commit/1f03e7d2a3c1886a57d07f670dd8bb524b3ba858))
* ontology resource create and display ([#1322](https://github.com/dasch-swiss/dsp-das/issues/1322)) ([adfc304](https://github.com/dasch-swiss/dsp-das/commit/adfc3042ccc83293b77e6aad602dc0c31fd8b2bf))
* Project initialisation from url ([#1306](https://github.com/dasch-swiss/dsp-das/issues/1306)) ([6d8e1a3](https://github.com/dasch-swiss/dsp-das/commit/6d8e1a36e973489c5a25402e1cd3c4034ab982e3))
* Project Member cannot add instances of resources #DEV-3121 ([#1327](https://github.com/dasch-swiss/dsp-das/issues/1327)) ([e0f57fe](https://github.com/dasch-swiss/dsp-das/commit/e0f57fe33db9c717e15404abe8576e94e4eb5e83))
* **projects list:** deactivating-a-project-not-possible (DEV-3206) ([#1366](https://github.com/dasch-swiss/dsp-das/issues/1366)) ([ad76437](https://github.com/dasch-swiss/dsp-das/commit/ad76437e915e7400853d600df27187c125262015))
* property value refresh #DEV-3106 ([#1329](https://github.com/dasch-swiss/dsp-das/issues/1329)) ([f41b375](https://github.com/dasch-swiss/dsp-das/commit/f41b375de5ec28dbc637c5186cd7fd4c99a39ad6))
* redirection to home issue when session is not valid ([#1359](https://github.com/dasch-swiss/dsp-das/issues/1359)) ([45e0625](https://github.com/dasch-swiss/dsp-das/commit/45e0625ee24db55a51ed22b1fba9d8e36f61b4c0))
* remove unused validator on project form ([#1339](https://github.com/dasch-swiss/dsp-das/issues/1339)) ([0b9ad0c](https://github.com/dasch-swiss/dsp-das/commit/0b9ad0c762142835dae8a790dab185811310c57c))
* removeFromProjectMembership API http method, project membership … ([#1330](https://github.com/dasch-swiss/dsp-das/issues/1330)) ([c1ab00c](https://github.com/dasch-swiss/dsp-das/commit/c1ab00ca5b16bcd3b0ee3e6f4bf39b112a002fa1))
* send gravsearch and search-count request simultaniously ([#1380](https://github.com/dasch-swiss/dsp-das/issues/1380)) ([89b91ec](https://github.com/dasch-swiss/dsp-das/commit/89b91ecb7a28fc46be5cd879b9204489f926d597))
* shortcode issue gravsearch ([#1315](https://github.com/dasch-swiss/dsp-das/issues/1315)) ([814fb98](https://github.com/dasch-swiss/dsp-das/commit/814fb9839d76f9309f92f7e5c5122a8fe94ee962))
* shortcode issue in gravsearch ([#1314](https://github.com/dasch-swiss/dsp-das/issues/1314)) ([1b69de4](https://github.com/dasch-swiss/dsp-das/commit/1b69de4832142aaff0209baddb65d288731daf22))
* **still image:** User without permission can draw a region ([#1372](https://github.com/dasch-swiss/dsp-das/issues/1372)) ([7da5827](https://github.com/dasch-swiss/dsp-das/commit/7da582775c2d4e12908b0f2f5430853312801ed2))
* various bugs ([#1312](https://github.com/dasch-swiss/dsp-das/issues/1312)) ([9f55ce1](https://github.com/dasch-swiss/dsp-das/commit/9f55ce15a8c12929e22041a46dbaaa6a2d4538f0))
* various bugs ([#1313](https://github.com/dasch-swiss/dsp-das/issues/1313)) ([1d90cf7](https://github.com/dasch-swiss/dsp-das/commit/1d90cf7aea3f99a71ebf1a54a50b515b2e0174c7))


### Maintenance

* add confirm dialog service ([#1335](https://github.com/dasch-swiss/dsp-das/issues/1335)) ([3bc2b6c](https://github.com/dasch-swiss/dsp-das/commit/3bc2b6c6e9664e4a3b88f62ea52fd7b1526978b1))
* add prettier basic configuration ([#1309](https://github.com/dasch-swiss/dsp-das/issues/1309)) ([99276a6](https://github.com/dasch-swiss/dsp-das/commit/99276a64c3247af424a0cadfea020c2ac0c3de8a))
* add prettier general style ([#1310](https://github.com/dasch-swiss/dsp-das/issues/1310)) ([8567eda](https://github.com/dasch-swiss/dsp-das/commit/8567eda20202d58ab402fa3ab699b37b05214fa9))
* add recommended linting rules again ([#1323](https://github.com/dasch-swiss/dsp-das/issues/1323)) ([2fb7c3f](https://github.com/dasch-swiss/dsp-das/commit/2fb7c3f09ec4f5ac0b36b99215a01fe13dfc0173))
* add rule nx enforce-module-boundaries ([#1325](https://github.com/dasch-swiss/dsp-das/issues/1325)) ([1b1fd77](https://github.com/dasch-swiss/dsp-das/commit/1b1fd77abfb5bade3f738d8eff218fd64cf9ee00))
* confirm dialog, multi language input, project-form, resource-form, list-info-form ([#1328](https://github.com/dasch-swiss/dsp-das/issues/1328)) ([4c520cd](https://github.com/dasch-swiss/dsp-das/commit/4c520cd4ba33d9eaf77dc5ec648b7e8e4970c215))
* **dsp-api:** created api-entity-helper ([#1337](https://github.com/dasch-swiss/dsp-das/issues/1337)) ([3befc8e](https://github.com/dasch-swiss/dsp-das/commit/3befc8efc5c1472c6ad655958407a504d33bd6ce))
* **linter:** use standard angular linter ([#1276](https://github.com/dasch-swiss/dsp-das/issues/1276)) ([e7251d1](https://github.com/dasch-swiss/dsp-das/commit/e7251d1e632a7bf4560faaec0897a3f350706ced))
* make list forms files clearer ([#1338](https://github.com/dasch-swiss/dsp-das/issues/1338)) ([c5ac901](https://github.com/dasch-swiss/dsp-das/commit/c5ac901710fd4cf0e2ed7adac3b319c18744e506))
* reinforce linter ([#1320](https://github.com/dasch-swiss/dsp-das/issues/1320)) ([5e60532](https://github.com/dasch-swiss/dsp-das/commit/5e605321b149468767ad4aa8c35e023e1f4d9f18))
* remove dateAdapter app ([#1324](https://github.com/dasch-swiss/dsp-das/issues/1324)) ([28e8ee4](https://github.com/dasch-swiss/dsp-das/commit/28e8ee4f6c48d7e86cecf6e052467fe53b6f9fc6))
* remove unused external-link-directive ([#1340](https://github.com/dasch-swiss/dsp-das/issues/1340)) ([bf9aecc](https://github.com/dasch-swiss/dsp-das/commit/bf9aecc697b38f258921e52eea8bd1a53d1fa957))
* run prettier linter on apps and libs folders ([#1319](https://github.com/dasch-swiss/dsp-das/issues/1319)) ([786753d](https://github.com/dasch-swiss/dsp-das/commit/786753dc4200f0ffc7073fa3bf36169cf9ce6199))
* set max line length to 120 characters ([#1321](https://github.com/dasch-swiss/dsp-das/issues/1321)) ([fa379d0](https://github.com/dasch-swiss/dsp-das/commit/fa379d0ea99f8c44787791947c8a67c56cfc449e))
* Update dsp-js to v9.1.10 ([#1389](https://github.com/dasch-swiss/dsp-das/issues/1389)) ([f1489d6](https://github.com/dasch-swiss/dsp-das/commit/f1489d6acf1941f51f343c000c702a53b7d9089b))

## [11.1.7](https://github.com/dasch-swiss/dsp-das/compare/v11.1.6...v11.1.7) (2023-12-08)


### Bug Fixes

* add GH packages access for docker publish ([#1304](https://github.com/dasch-swiss/dsp-das/issues/1304)) ([bef179d](https://github.com/dasch-swiss/dsp-das/commit/bef179d1176c9590a17dc049922bfb84d7bc7f0a))
* removing/adding users from/to project, project activation/deactivation. ([#1302](https://github.com/dasch-swiss/dsp-das/issues/1302)) ([a084369](https://github.com/dasch-swiss/dsp-das/commit/a084369c2d87925ae672f3c3124a872cfdcea8a3))
* resource loading issue ([#1303](https://github.com/dasch-swiss/dsp-das/issues/1303)) ([c9dc099](https://github.com/dasch-swiss/dsp-das/commit/c9dc099b8725b1fbf4206403e0e0a05a96c2ede2))


### Maintenance

* Update dsp-js to v9.1.9 ([#1305](https://github.com/dasch-swiss/dsp-das/issues/1305)) ([494d026](https://github.com/dasch-swiss/dsp-das/commit/494d026aa84b9ed47a407369f136ae28648994c0))
* use github packages in dsp-pp ([#1291](https://github.com/dasch-swiss/dsp-das/issues/1291)) ([6ceb41a](https://github.com/dasch-swiss/dsp-das/commit/6ceb41a7318a54d5f65186f73d809e8deaa737ce))

## [11.1.6](https://github.com/dasch-swiss/dsp-das/compare/v11.1.5...v11.1.6) (2023-12-05)


### Bug Fixes

* **dsp-app:** prevent x overflow in dialog ([#1283](https://github.com/dasch-swiss/dsp-das/issues/1283)) ([ed43e09](https://github.com/dasch-swiss/dsp-das/commit/ed43e09ef215a1bc24eafc582c45d2254bb031e1))


### Maintenance

* created isFalsy pipe to handle no-negated-async linting rule ([#1299](https://github.com/dasch-swiss/dsp-das/issues/1299)) ([41f6f7f](https://github.com/dasch-swiss/dsp-das/commit/41f6f7fb15e456727832e63f54aadc917637d0e9))
* **session-service:** add reactivity ([#1165](https://github.com/dasch-swiss/dsp-das/issues/1165)) ([d518fa8](https://github.com/dasch-swiss/dsp-das/commit/d518fa8b26e8f714ea2c5cece102708b47dc53d6))
* update package-lock ([#1297](https://github.com/dasch-swiss/dsp-das/issues/1297)) ([b62b072](https://github.com/dasch-swiss/dsp-das/commit/b62b072dd23fe629523e0ca7033d8980cedf5d28))

## [11.1.5](https://github.com/dasch-swiss/dsp-das/compare/v11.1.4...v11.1.5) (2023-11-23)


### Bug Fixes

* **app/properties:** remove number of incoming links in pagination (DEV-2474) ([#1270](https://github.com/dasch-swiss/dsp-das/issues/1270)) ([021cf29](https://github.com/dasch-swiss/dsp-das/commit/021cf291d45d55fd3fc6bf59ef9818fc2fb95af3))
* **dsp-app:** loading variable ([#1271](https://github.com/dasch-swiss/dsp-das/issues/1271)) ([7bef1a9](https://github.com/dasch-swiss/dsp-das/commit/7bef1a98b65e57d57b75c960468be0c36a73dd7c))

## [11.1.4](https://github.com/dasch-swiss/dsp-das/compare/v11.1.3...v11.1.4) (2023-11-23)


### Maintenance

* update dsp-js to v9.0.3 ([#1273](https://github.com/dasch-swiss/dsp-das/issues/1273)) ([24f3611](https://github.com/dasch-swiss/dsp-das/commit/24f3611589de55ada3894fcddacaaed475c07b63))

## [11.1.3](https://github.com/dasch-swiss/dsp-das/compare/v11.1.2...v11.1.3) (2023-11-16)


### Bug Fixes

* **date-picker:** date-picker doesn't show in advanced search ([#1267](https://github.com/dasch-swiss/dsp-das/issues/1267)) ([3d2778f](https://github.com/dasch-swiss/dsp-das/commit/3d2778f32337fc2e07d32cbf474fc802b1edc20a))

## [11.1.2](https://github.com/dasch-swiss/dsp-das/compare/v11.1.1...v11.1.2) (2023-11-15)


### Bug Fixes

* **advanced-search:** undefined error leads to blank page ([#1264](https://github.com/dasch-swiss/dsp-das/issues/1264)) ([a176ce0](https://github.com/dasch-swiss/dsp-das/commit/a176ce04c9b039fb05d0358d46b9c15237e02aad))
* **results:** go back to search form button fix ([#1266](https://github.com/dasch-swiss/dsp-das/issues/1266)) ([b2b18fe](https://github.com/dasch-swiss/dsp-das/commit/b2b18fe3fd8ecdf665fc799107148462c586fe37))

## [11.1.1](https://github.com/dasch-swiss/dsp-das/compare/v11.1.0...v11.1.1) (2023-11-14)


### Bug Fixes

* **activate/deactivate project:** subscribe to the observable ([#1261](https://github.com/dasch-swiss/dsp-das/issues/1261)) ([92431d4](https://github.com/dasch-swiss/dsp-das/commit/92431d45bf1ae1b39d5afabf10f358b4dc3e7eb6))
* **results:** user unable to execute second fulltext search ([#1262](https://github.com/dasch-swiss/dsp-das/issues/1262)) ([baba2f4](https://github.com/dasch-swiss/dsp-das/commit/baba2f471fdc8246fb9047a870bb49a613e87dc0))

## [11.1.0](https://github.com/dasch-swiss/dsp-das/compare/v11.0.0...v11.1.0) (2023-11-10)


### Enhancements

* **advanced-search:** allow ordering by URI value ([#1248](https://github.com/dasch-swiss/dsp-das/issues/1248)) ([e5cfebe](https://github.com/dasch-swiss/dsp-das/commit/e5cfebe723ddda057ee7e01dec749f9d27f5f253))
* **expert search:** implement default gravsearch as placeholder ([#1247](https://github.com/dasch-swiss/dsp-das/issues/1247)) ([5132f4d](https://github.com/dasch-swiss/dsp-das/commit/5132f4d48215cb53a8468dd8431a131f42bcad83))
* **list-value:** make list menu resemble a dropdrown ([#1256](https://github.com/dasch-swiss/dsp-das/issues/1256)) ([f7a7a8c](https://github.com/dasch-swiss/dsp-das/commit/f7a7a8c802fb55c744c0b7c4fefdefa9d2129301))
* **project description:** order project descriptions by language ([#1250](https://github.com/dasch-swiss/dsp-das/issues/1250)) ([f2c5dc9](https://github.com/dasch-swiss/dsp-das/commit/f2c5dc92a677929aba2aaa61f342d0da69c3cfac))


### Bug Fixes

* **app/help:** fix links to releases ([#1253](https://github.com/dasch-swiss/dsp-das/issues/1253)) ([e2ddcdd](https://github.com/dasch-swiss/dsp-das/commit/e2ddcddfbca0e79ae6cb436deb8769e6fe6bc6f5))
* **app/resource:** removed developer feature that created annotation bug ([#1254](https://github.com/dasch-swiss/dsp-das/issues/1254)) ([7b908b0](https://github.com/dasch-swiss/dsp-das/commit/7b908b0e646918f091aefa7881472578d92b51d4))
* **type errors:** fix type errors ([#1255](https://github.com/dasch-swiss/dsp-das/issues/1255)) ([389eccb](https://github.com/dasch-swiss/dsp-das/commit/389eccbbe68caf0c5419e1f017adadabdda34e15))


### Maintenance

* **date picker:** implement date picker as standalone component ([#1251](https://github.com/dasch-swiss/dsp-das/issues/1251)) ([e89dba8](https://github.com/dasch-swiss/dsp-das/commit/e89dba8b862eec8eb4c6c8985d3fa9d15a0bdfce))
* **ontology-class-item:** change how long labels are handled ([#1257](https://github.com/dasch-swiss/dsp-das/issues/1257)) ([f6d42dc](https://github.com/dasch-swiss/dsp-das/commit/f6d42dc50181cd2be6f10124455138597c880405))
* update dsp-js to v9.0.2 ([#1258](https://github.com/dasch-swiss/dsp-das/issues/1258)) ([cb86ebf](https://github.com/dasch-swiss/dsp-das/commit/cb86ebf695ddbdd0f6dc8de59b79d50fa4b200a1))

## [11.0.0](https://github.com/dasch-swiss/dsp-das/compare/v10.24.2...v11.0.0) (2023-10-27)


### ⚠ BREAKING CHANGES

* **deps:** bump js-lib to 9.0.0 ([#1241](https://github.com/dasch-swiss/dsp-das/issues/1241))

### Enhancements

* **advanced-search:** make list menu resemble a dropdown ([#1243](https://github.com/dasch-swiss/dsp-das/issues/1243)) ([96eab7f](https://github.com/dasch-swiss/dsp-das/commit/96eab7fb1021eb7a0c5671773497412332aa1361))
* restore previous advanced search that user executed ([#1226](https://github.com/dasch-swiss/dsp-das/issues/1226)) ([8c5eec9](https://github.com/dasch-swiss/dsp-das/commit/8c5eec97354365a945c9de5cffb74d68712e9af3))


### Bug Fixes

* **advanced search link:** Add route constant ([#1238](https://github.com/dasch-swiss/dsp-das/issues/1238)) ([db3e22a](https://github.com/dasch-swiss/dsp-das/commit/db3e22a4186e0c86f346c84401b3dbc8d501d86d))


### Maintenance

* cleanup routes and unused components ([#1239](https://github.com/dasch-swiss/dsp-das/issues/1239)) ([2ce9065](https://github.com/dasch-swiss/dsp-das/commit/2ce9065b568bf023bba030a2b2f080adb298abd4))
* **deps:** bump js-lib to 9.0.0 ([#1241](https://github.com/dasch-swiss/dsp-das/issues/1241)) ([94b7f26](https://github.com/dasch-swiss/dsp-das/commit/94b7f267b18ce75621e0a790395f5cc8e34b7ce7))
* **deps:** bump js-lib to 9.0.1 ([#1244](https://github.com/dasch-swiss/dsp-das/issues/1244)) ([4fc6a40](https://github.com/dasch-swiss/dsp-das/commit/4fc6a40f463845bfa95ed6310aa858d49d3a7a05))
* **routing:** apply route constants ([#1227](https://github.com/dasch-swiss/dsp-das/issues/1227)) ([0b0dff5](https://github.com/dasch-swiss/dsp-das/commit/0b0dff586da77200bdd33ecd865b74e6c40a43fb))
* **routing:** cleanup unused routes ([#1240](https://github.com/dasch-swiss/dsp-das/issues/1240)) ([caa1819](https://github.com/dasch-swiss/dsp-das/commit/caa181998e2ae5cbae77c11ee10934feda52093d))

## [10.24.2](https://github.com/dasch-swiss/dsp-das/compare/v10.24.1...v10.24.2) (2023-10-20)


### Bug Fixes

* **date-picker:** fix YYYY-MM-dd formatting ([#1235](https://github.com/dasch-swiss/dsp-das/issues/1235)) ([f641ccb](https://github.com/dasch-swiss/dsp-das/commit/f641ccb9a71bb03c4adaff34f0f7cbb9f6fe5283))
* **gravsearch-service:** incorrect gravsearch generated when searching for a linked property ([#1232](https://github.com/dasch-swiss/dsp-das/issues/1232)) ([200bbc0](https://github.com/dasch-swiss/dsp-das/commit/200bbc085c9ac3d67b06c3d2217faaa4bb7a203e))
* **project:** host listener triggers when user types in an input or textarea ([#1233](https://github.com/dasch-swiss/dsp-das/issues/1233)) ([9f2a790](https://github.com/dasch-swiss/dsp-das/commit/9f2a7905db8967f32b60124bce13604f65e68f27))


### Maintenance

* Reconfigure all "zio" endpoints to use the original address ([#1222](https://github.com/dasch-swiss/dsp-das/issues/1222)) ([eaaefc9](https://github.com/dasch-swiss/dsp-das/commit/eaaefc915757800b9156e6d33754e3814735d7ce))

## [10.24.1](https://github.com/dasch-swiss/dsp-das/compare/v10.24.0...v10.24.1) (2023-10-17)


### Bug Fixes

* **advanced-search:** generate correct gravsearch for linked resources with property values ([#1229](https://github.com/dasch-swiss/dsp-das/issues/1229)) ([2caa0a2](https://github.com/dasch-swiss/dsp-das/commit/2caa0a2b576eff4206557b65512bf5fc4a162cda))


### Maintenance

* **string literal component:** move app string literal component into shared lib ([#1209](https://github.com/dasch-swiss/dsp-das/issues/1209)) ([3f2a562](https://github.com/dasch-swiss/dsp-das/commit/3f2a562b4999bcf625e257b425e2f75e47079bc1))

## [10.24.0](https://github.com/dasch-swiss/dsp-das/compare/v10.23.7...v10.24.0) (2023-10-13)


### Enhancements

* **advanced-search:** advanced search library ([#1131](https://github.com/dasch-swiss/dsp-das/issues/1131)) ([7e0a550](https://github.com/dasch-swiss/dsp-das/commit/7e0a5505610cacc5af3deeee4fb4fcc1e0049c0a))
* dev-2557-update-the-documentation-1 ([#1221](https://github.com/dasch-swiss/dsp-das/issues/1221)) ([e1c741d](https://github.com/dasch-swiss/dsp-das/commit/e1c741dea08a835a21f69e1740bcdd520a672e7d))


### Maintenance

* update dsp-js to v8.3.6 ([#1224](https://github.com/dasch-swiss/dsp-das/issues/1224)) ([543c0d8](https://github.com/dasch-swiss/dsp-das/commit/543c0d8d59a828a8f14e1671f320898c9f15dbf0))

## [10.23.7](https://github.com/dasch-swiss/dsp-das/compare/v10.23.6...v10.23.7) (2023-10-04)


### Bug Fixes

* **resource:** resources do not load from url ([#1214](https://github.com/dasch-swiss/dsp-das/issues/1214)) ([689acbe](https://github.com/dasch-swiss/dsp-das/commit/689acbe6933e3da508268c8c65dfd76c74afeeb9))

## [10.23.6](https://github.com/dasch-swiss/dsp-das/compare/v10.23.5...v10.23.6) (2023-10-03)


### Bug Fixes

* **ontology form:** remove the input decorator ([#1212](https://github.com/dasch-swiss/dsp-das/issues/1212)) ([64100e7](https://github.com/dasch-swiss/dsp-das/commit/64100e7385f0985e1b7eca7b087e99c413a85368))

## [10.23.5](https://github.com/dasch-swiss/dsp-das/compare/v10.23.4...v10.23.5) (2023-09-29)


### Bug Fixes

* **app:** sort incoming links for more than 25 ([#1203](https://github.com/dasch-swiss/dsp-das/issues/1203)) ([7a17d7c](https://github.com/dasch-swiss/dsp-das/commit/7a17d7c8569e5005f48ed1011bd6f26053d5a989))
* **link to controlled vocabulary:** Link to correct route ([#1207](https://github.com/dasch-swiss/dsp-das/issues/1207)) ([51bae4b](https://github.com/dasch-swiss/dsp-das/commit/51bae4bba2588f138b7ca95434895ab105fe4c1f))


### Maintenance

* **app-global, app-routing-module:** Replaces string literals with constants ([#1210](https://github.com/dasch-swiss/dsp-das/issues/1210)) ([a70388c](https://github.com/dasch-swiss/dsp-das/commit/a70388cee52e4ad56c68019da048e33bba4b5435))
* **deps:** bump js-lib version to 8.3.5 ([#1211](https://github.com/dasch-swiss/dsp-das/issues/1211)) ([a6682e9](https://github.com/dasch-swiss/dsp-das/commit/a6682e9e05f498df83f65c0c0ed47e09bacbf8da))
* **progress indicator:** move app progress indicator into shared lib ([#1204](https://github.com/dasch-swiss/dsp-das/issues/1204)) ([95d843d](https://github.com/dasch-swiss/dsp-das/commit/95d843d9c1c3231244c67f4712d0bbfc2365a2fa))
* **project edit dialog:** remove dialog and replace in component ([#1202](https://github.com/dasch-swiss/dsp-das/issues/1202)) ([7a42167](https://github.com/dasch-swiss/dsp-das/commit/7a421679caab8405a1e0a8d112656c3b06a2bc53))

## [10.23.4](https://github.com/dasch-swiss/dsp-das/compare/v10.23.3...v10.23.4) (2023-09-15)


### Maintenance

* **CI:** add PR title check ([#1205](https://github.com/dasch-swiss/dsp-das/issues/1205)) ([3acf5be](https://github.com/dasch-swiss/dsp-das/commit/3acf5be36bf2ab28d554b652729758b4579d7dc0))
* **deps-dev:** bump @types/node from 18.15.9 to 20.5.9 ([#1200](https://github.com/dasch-swiss/dsp-das/issues/1200)) ([81c666e](https://github.com/dasch-swiss/dsp-das/commit/81c666ed66c4eb30a3f9383147363adf8cef2847))
* update dsp-js to v8.3.4 ([#1206](https://github.com/dasch-swiss/dsp-das/issues/1206)) ([2ce2fe1](https://github.com/dasch-swiss/dsp-das/commit/2ce2fe1cf3dc6fc5500c604d33efe4081e0ce723))

## [10.23.3](https://github.com/dasch-swiss/dsp-das/compare/v10.23.2...v10.23.3) (2023-09-01)


### Bug Fixes

* **sorting:** sorts incoming links by res class then res label ([#1197](https://github.com/dasch-swiss/dsp-das/issues/1197)) ([85f1af6](https://github.com/dasch-swiss/dsp-das/commit/85f1af699385674df6d5c414ea8ed30a499d6c80))


### Maintenance

* update dsp-js-lib to v8.3.3 ([#1199](https://github.com/dasch-swiss/dsp-das/issues/1199)) ([a0717c2](https://github.com/dasch-swiss/dsp-das/commit/a0717c22f0c832356fa35ae66ce74c92524accca))

## [10.23.2](https://github.com/dasch-swiss/dsp-das/compare/v10.23.1...v10.23.2) (2023-08-18)


### Bug Fixes

* **regions:** reload the resource after deletion of regions ([#1185](https://github.com/dasch-swiss/dsp-das/issues/1185)) ([c5a14e6](https://github.com/dasch-swiss/dsp-das/commit/c5a14e62009f8ed4ecbfa9dd5076bdd16d142091))
* **runtime errors:** fix errors thrown ([#1178](https://github.com/dasch-swiss/dsp-das/issues/1178)) ([55f56cd](https://github.com/dasch-swiss/dsp-das/commit/55f56cd1a1b86850b8be26ee1877071bb8d26a2e))
* **session service:** destroy session and return of false if an error… ([#1183](https://github.com/dasch-swiss/dsp-das/issues/1183)) ([3ead94d](https://github.com/dasch-swiss/dsp-das/commit/3ead94d4a1c971d446136fa9a8d0d016a86e2731))


### Maintenance

* **deps:** bump js-lib to 8.3.2 ([#1187](https://github.com/dasch-swiss/dsp-das/issues/1187)) ([d5ba644](https://github.com/dasch-swiss/dsp-das/commit/d5ba6443fca26dda9fac4055e3f8ab09b3dbab3f))
* **msg text:** Change notification message text for 404 not found ([#1184](https://github.com/dasch-swiss/dsp-das/issues/1184)) ([20d5d0b](https://github.com/dasch-swiss/dsp-das/commit/20d5d0b81b6773107f1960b38a3e31216c36785b))


### Documentation

* fix expert search docs ([#1180](https://github.com/dasch-swiss/dsp-das/issues/1180)) ([2b786a6](https://github.com/dasch-swiss/dsp-das/commit/2b786a6d310ddc9a00ec970d358d2fea3535d3f9))

## [10.23.1](https://github.com/dasch-swiss/dsp-das/compare/v10.23.0...v10.23.1) (2023-08-04)


### Maintenance

* move date-picker out into a library ([#1172](https://github.com/dasch-swiss/dsp-das/issues/1172)) ([ab847bd](https://github.com/dasch-swiss/dsp-das/commit/ab847bd06f9a5eeb5531a8279e370b3e9a109cb1))
* update js-lib to v8.3.1 ([#1175](https://github.com/dasch-swiss/dsp-das/issues/1175)) ([63c9105](https://github.com/dasch-swiss/dsp-das/commit/63c910591969c24a4d771ba9a9ed7e27d7a211a0))

## [10.23.0](https://github.com/dasch-swiss/dsp-das/compare/v10.22.0...v10.23.0) (2023-07-26)


### Enhancements

* **remove property menu:** add skeleton to mat menu until content loaded ([#1148](https://github.com/dasch-swiss/dsp-das/issues/1148)) ([659f0f4](https://github.com/dasch-swiss/dsp-das/commit/659f0f490cd8711be76ee3598801da04bcf1df17))
* **upload image:** add snackbar message if upload to sipi temp failed ([#1166](https://github.com/dasch-swiss/dsp-das/issues/1166)) ([6df61e9](https://github.com/dasch-swiss/dsp-das/commit/6df61e9931c6116435ef23f0e924e71bbaa37040))


### Bug Fixes

* **action bubble position:** reposition the action bubble ([#1147](https://github.com/dasch-swiss/dsp-das/issues/1147)) ([cc5b66c](https://github.com/dasch-swiss/dsp-das/commit/cc5b66c40cff5875abe70ee0f77b8279501cee9a))
* **add-value:** paragraph not showing as textarea ([#1155](https://github.com/dasch-swiss/dsp-das/issues/1155)) ([83a0854](https://github.com/dasch-swiss/dsp-das/commit/83a08541ec691c88e0a83a4af8252a728d8b2f7e))
* **app/ontology:** stop ontology service from spamming errors ([#1144](https://github.com/dasch-swiss/dsp-das/issues/1144)) ([fecf296](https://github.com/dasch-swiss/dsp-das/commit/fecf296beccce49b81fe505402aa992b14fc1e08))
* **delete value button:** evaluate users permissions to enable/disable delete button ([#1138](https://github.com/dasch-swiss/dsp-das/issues/1138)) ([6736942](https://github.com/dasch-swiss/dsp-das/commit/6736942502def96427aa703ba62a16d83ce01ce5))
* **geonames search results:** filter out properties instead of error ([#1164](https://github.com/dasch-swiss/dsp-das/issues/1164)) ([7c478d6](https://github.com/dasch-swiss/dsp-das/commit/7c478d68074dcb29d1e9f020952bbbf551ebe28f))
* **ontology:** Ontology cache is not updated when adding property to resource class ([#1156](https://github.com/dasch-swiss/dsp-das/issues/1156)) ([162b52e](https://github.com/dasch-swiss/dsp-das/commit/162b52eb68938d8a12ad8aa3d1691814675b376e))
* **pdf viewer:** menubar is broken ([#1160](https://github.com/dasch-swiss/dsp-das/issues/1160)) ([22e99e5](https://github.com/dasch-swiss/dsp-das/commit/22e99e5c0fed9b69faad1ca5b4ce2b165eaf1d6e))
* **project list items:** users project list items display elements correctly ([#1141](https://github.com/dasch-swiss/dsp-das/issues/1141)) ([f7eca25](https://github.com/dasch-swiss/dsp-das/commit/f7eca2507725c3a3b1a3c0c48bb3a0e19737e719))
* **resource-list:** remove erroneous text before each label ([#1154](https://github.com/dasch-swiss/dsp-das/issues/1154)) ([2177437](https://github.com/dasch-swiss/dsp-das/commit/2177437c3015b47d8207aac5a7884a719dc3cc25))
* **runtime errors:** fix forms error, ExpressionChangedAfterItHasBeenChecked and properties of undefined ([#1168](https://github.com/dasch-swiss/dsp-das/issues/1168)) ([3f6a253](https://github.com/dasch-swiss/dsp-das/commit/3f6a253434617740f858fee52fda98233f2ecc2a))
* **text values:** open all non internal links in a new tab ([#1167](https://github.com/dasch-swiss/dsp-das/issues/1167)) ([ea6ccff](https://github.com/dasch-swiss/dsp-das/commit/ea6ccffcc7434d24dad0b37dcd6ccc0ea895be19))
* **type error:** check existence of internal context ([#1136](https://github.com/dasch-swiss/dsp-das/issues/1136)) ([c32f8b8](https://github.com/dasch-swiss/dsp-das/commit/c32f8b86384cfef1c6c9bba0a22eccf177d8d1c3))
* **type error:** check existence of ReadOntology instances ([#1140](https://github.com/dasch-swiss/dsp-das/issues/1140)) ([c8d8024](https://github.com/dasch-swiss/dsp-das/commit/c8d8024f055048b2e6c36c86a96ee340be136b2d))


### Maintenance

* add pendo analytics ([#1157](https://github.com/dasch-swiss/dsp-das/issues/1157)) ([15f7a33](https://github.com/dasch-swiss/dsp-das/commit/15f7a33de7d0f48f5e6094aa3be72cf63e958c49))
* **deps:** bump semver from 5.7.1 to 5.7.2 ([#1143](https://github.com/dasch-swiss/dsp-das/issues/1143)) ([46351b0](https://github.com/dasch-swiss/dsp-das/commit/46351b0ad324b00ff5c5ca0d23a3c916689fe6c4))
* **deps:** bump word-wrap from 1.2.3 to 1.2.5 ([#1158](https://github.com/dasch-swiss/dsp-das/issues/1158)) ([884d6c3](https://github.com/dasch-swiss/dsp-das/commit/884d6c3ee5d48c97454975b09dc1a069cd909821))
* **empty comment:** Keep empty comments placeholder unstyled ([#1169](https://github.com/dasch-swiss/dsp-das/issues/1169)) ([a96215c](https://github.com/dasch-swiss/dsp-das/commit/a96215cfd10ebbc5f705f92947acfc65a6de84b7))
* **error logging:** do not throw error on failed login attempt ([#1142](https://github.com/dasch-swiss/dsp-das/issues/1142)) ([e548344](https://github.com/dasch-swiss/dsp-das/commit/e548344d4c02709264dda5d57beadff8ffd6d1b4))
* **mdc-migration:** migrate material formfield, input, select, autocomplete ([#1122](https://github.com/dasch-swiss/dsp-das/issues/1122)) ([41dd432](https://github.com/dasch-swiss/dsp-das/commit/41dd4320f2cf1ffc3abfaed62145eb31f42e49b5))
* **representation components:** set the text color of the menu items ([#1162](https://github.com/dasch-swiss/dsp-das/issues/1162)) ([b1f510e](https://github.com/dasch-swiss/dsp-das/commit/b1f510e482af908306efddc31668ce6eac0e0d9a))
* **resource list:** prevent shift/overlap of checkboxes ([#1149](https://github.com/dasch-swiss/dsp-das/issues/1149)) ([e2d1582](https://github.com/dasch-swiss/dsp-das/commit/e2d15829c4007c55af1a1ac02e8a8cc8ba9bfda5))
* **test console output:** Mock components to avoid spamming ([#1152](https://github.com/dasch-swiss/dsp-das/issues/1152)) ([fd3ff9e](https://github.com/dasch-swiss/dsp-das/commit/fd3ff9e2531786d14f2d606562503b3d1fede1bc))
* upgrade angular to 16 ([#1153](https://github.com/dasch-swiss/dsp-das/issues/1153)) ([08c17fa](https://github.com/dasch-swiss/dsp-das/commit/08c17fa9665c9fe1a6607f8aa0bcb7cba2414fe3))
* **user membership:** Clip long project names with overflow ellipsis ([#1150](https://github.com/dasch-swiss/dsp-das/issues/1150)) ([f219e84](https://github.com/dasch-swiss/dsp-das/commit/f219e84c619982cb26f5803ebb5f5cbb50078fa5))

## [10.22.0](https://github.com/dasch-swiss/dsp-das/compare/v10.21.0...v10.22.0) (2023-07-07)


### Bug Fixes

* **app:** navigate to home after logout ([#1125](https://github.com/dasch-swiss/dsp-das/issues/1125)) ([bfdd7ce](https://github.com/dasch-swiss/dsp-das/commit/bfdd7ce1a45c71f2dbb5a30fd83c8a923aeb0304))
* **image navigation:** remove flickering, remove in between load images ([#1127](https://github.com/dasch-swiss/dsp-das/issues/1127)) ([d7b0922](https://github.com/dasch-swiss/dsp-das/commit/d7b0922571fae560e19c293fe06f00570953298f))
* **password-form:** add better error handling ([#1128](https://github.com/dasch-swiss/dsp-das/issues/1128)) ([e131a39](https://github.com/dasch-swiss/dsp-das/commit/e131a39195876dd95b34ce43868321a81732e601))
* **visibility of menu entries:** Utilise proper editing permissions for enabling/disabling editing menu items ([#1129](https://github.com/dasch-swiss/dsp-das/issues/1129)) ([a59e85e](https://github.com/dasch-swiss/dsp-das/commit/a59e85e855abdba1420005c2091715edebecfaba))


### Enhancements

* **app/migration:** migrate snackbar ([#1116](https://github.com/dasch-swiss/dsp-das/issues/1116)) ([76f495b](https://github.com/dasch-swiss/dsp-das/commit/76f495b43ce2b225aa9843e28d381a2517b6e8d6))
* **error-handler:** move error-handler and all its dependencies into library ([#1126](https://github.com/dasch-swiss/dsp-das/issues/1126)) ([e720bb2](https://github.com/dasch-swiss/dsp-das/commit/e720bb21cb540ad233b43cee004b5bf6b4365777))


### Maintenance

* angular mdc migration slider ([#1119](https://github.com/dasch-swiss/dsp-das/issues/1119)) ([27c7d86](https://github.com/dasch-swiss/dsp-das/commit/27c7d8681ba7f153524292e84813df945811048f))
* **app-state-service:** move Application State Service to a library ([#1120](https://github.com/dasch-swiss/dsp-das/issues/1120)) ([fe5718f](https://github.com/dasch-swiss/dsp-das/commit/fe5718f3b6b0873ba3b07781b342903c6248f6e9))
* **deps:** bump socket.io-parser from 4.2.2 to 4.2.4 ([#1078](https://github.com/dasch-swiss/dsp-das/issues/1078)) ([3fb0647](https://github.com/dasch-swiss/dsp-das/commit/3fb06476f912a78f4d2af66e71ff2418cd34e4ea))
* **mat-menu:** apply black background to representation menu ([#1118](https://github.com/dasch-swiss/dsp-das/issues/1118)) ([f367394](https://github.com/dasch-swiss/dsp-das/commit/f3673943c82073be4bcd079f41bd23d4ab69aac0))
* update js-lib to v8.2.7 ([#1133](https://github.com/dasch-swiss/dsp-das/issues/1133)) ([52340c4](https://github.com/dasch-swiss/dsp-das/commit/52340c4a9649581854d4c9b232792c0ae8078c97))

## [10.21.0](https://github.com/dasch-swiss/dsp-das/compare/v10.20.3...v10.21.0) (2023-06-23)


### Bug Fixes

* **freeze:** Remove/replace freezing request ([#1110](https://github.com/dasch-swiss/dsp-das/issues/1110)) ([6a9e259](https://github.com/dasch-swiss/dsp-das/commit/6a9e2594667bc00ab2459a23e3fe6fe6dab61278))
* **freezing:** app freeze if sipi does not respond (DEV-1562) ([#1099](https://github.com/dasch-swiss/dsp-das/issues/1099)) ([aaaa887](https://github.com/dasch-swiss/dsp-das/commit/aaaa887359937dd0b139de80af37b19b088fea79))


### Enhancements

* add skeleton loading to onto class items ([#1107](https://github.com/dasch-swiss/dsp-das/issues/1107)) ([e3d7a79](https://github.com/dasch-swiss/dsp-das/commit/e3d7a790b581514e2ca7024b615f6b52bd3ff963))
* **dsp-app:** fixed wrong error-messages in update forms ([#1106](https://github.com/dasch-swiss/dsp-das/issues/1106)) ([c9e5d3f](https://github.com/dasch-swiss/dsp-das/commit/c9e5d3fe56ffddeeecaf1503344951fe86dd36eb))
* **video component:** enhance video component ([#1108](https://github.com/dasch-swiss/dsp-das/issues/1108)) ([0236a5e](https://github.com/dasch-swiss/dsp-das/commit/0236a5ea64a3bf50f72697e5b3191c69b46f387d))


### Maintenance

* allow access to app locally on host 0.0.0.0 ([#1111](https://github.com/dasch-swiss/dsp-das/issues/1111)) ([e193e78](https://github.com/dasch-swiss/dsp-das/commit/e193e786b97bdd2e3605d8f292ef856471a74c2a))
* angular mdc migration list ([#1109](https://github.com/dasch-swiss/dsp-das/issues/1109)) ([9a59633](https://github.com/dasch-swiss/dsp-das/commit/9a59633adfdb7dfb7ecbac4c6c4faf21ff058d5d))
* angular mdc migration menu ([#1082](https://github.com/dasch-swiss/dsp-das/issues/1082)) ([e6097bd](https://github.com/dasch-swiss/dsp-das/commit/e6097bdab000df751170245f008cd3c430105c36))
* angular mdc migration paginator ([#1097](https://github.com/dasch-swiss/dsp-das/issues/1097)) ([f873d24](https://github.com/dasch-swiss/dsp-das/commit/f873d2460ef4acb6b7fa4ca3ce9b0b957a512b7e))
* angular mdc migration progress bar ([#1098](https://github.com/dasch-swiss/dsp-das/issues/1098)) ([5465070](https://github.com/dasch-swiss/dsp-das/commit/54650706f297f6bf90fd1415e76b2e0216f201db))
* angular mdc migration slide toggle ([#1089](https://github.com/dasch-swiss/dsp-das/issues/1089)) ([a06d06f](https://github.com/dasch-swiss/dsp-das/commit/a06d06ff4b038b33e3426c9f1d9d22f0b77a2684))
* angular mdc migration tabs ([#1094](https://github.com/dasch-swiss/dsp-das/issues/1094)) ([237291d](https://github.com/dasch-swiss/dsp-das/commit/237291d4c49f282b248f14c9894a5735a628f46e))
* **app:** delete unused MatProgressSpinnerModule ([#1084](https://github.com/dasch-swiss/dsp-das/issues/1084)) ([09d3256](https://github.com/dasch-swiss/dsp-das/commit/09d32560bf155ba8db29567e7b346ac878a4f80d))
* **deps:** bump JS-LIB to 8.2.6 ([#1112](https://github.com/dasch-swiss/dsp-das/issues/1112)) ([2082da1](https://github.com/dasch-swiss/dsp-das/commit/2082da14902d625b49884c8940df5104d1aa202b))
* move session service to a lib ([#1101](https://github.com/dasch-swiss/dsp-das/issues/1101)) ([152ca06](https://github.com/dasch-swiss/dsp-das/commit/152ca063adc111c3622d79e873cb174eca437f51))
* refactor cache service ([#1073](https://github.com/dasch-swiss/dsp-das/issues/1073)) ([1e8f67d](https://github.com/dasch-swiss/dsp-das/commit/1e8f67dffaf4df190166ab3d1d42b3059e051540))
* remove unused components ([#1100](https://github.com/dasch-swiss/dsp-das/issues/1100)) ([6d9f1c6](https://github.com/dasch-swiss/dsp-das/commit/6d9f1c67f44cce9ef7cc2194d15dfccd40443eee))

## [10.20.3](https://github.com/dasch-swiss/dsp-das/compare/v10.20.2...v10.20.3) (2023-06-09)


### Maintenance

* improve logging ([#1093](https://github.com/dasch-swiss/dsp-das/issues/1093)) ([7fb9dc2](https://github.com/dasch-swiss/dsp-das/commit/7fb9dc2621327303a639221ebd80e887da755448))

## [10.20.2](https://github.com/dasch-swiss/dsp-das/compare/v10.20.1...v10.20.2) (2023-06-09)


### Bug Fixes

* **app-config:** add type safety checks ([#1072](https://github.com/dasch-swiss/dsp-das/issues/1072)) ([a4d451c](https://github.com/dasch-swiss/dsp-das/commit/a4d451c4b8f53e82cc2a44e66c802d80174305f7))


### Maintenance

* angular mdc migration tooltip ([#1085](https://github.com/dasch-swiss/dsp-das/issues/1085)) ([65159ae](https://github.com/dasch-swiss/dsp-das/commit/65159ae9dde34b6cc7cd1bc3648053826e895e35))
* **app-config:** improve type-safety of parsed configuration ([#1074](https://github.com/dasch-swiss/dsp-das/issues/1074)) ([01662fd](https://github.com/dasch-swiss/dsp-das/commit/01662fd02f0e4b69a1dbe69927e7679473ef6d62))
* **app-config:** move out into a library ([#1068](https://github.com/dasch-swiss/dsp-das/issues/1068)) ([62d68d1](https://github.com/dasch-swiss/dsp-das/commit/62d68d13683a0b1e77d416ecf50e325e8b498aaa))
* **app-logs:** add datadog application logging ([#1080](https://github.com/dasch-swiss/dsp-das/issues/1080)) ([e5046d4](https://github.com/dasch-swiss/dsp-das/commit/e5046d48697122c277226532f6cfdfa6d0cd8ebc))
* **app:** delete unused MatTable module ([#1083](https://github.com/dasch-swiss/dsp-das/issues/1083)) ([0df731f](https://github.com/dasch-swiss/dsp-das/commit/0df731f2cf30f871a34c50bbb1c36a4d65fbf638))
* **app:** delete unused module ([#1077](https://github.com/dasch-swiss/dsp-das/issues/1077)) ([70d8bdc](https://github.com/dasch-swiss/dsp-das/commit/70d8bdce4366c053ea05038ec2212c370e45ddec))
* **CI:** fix configuration ([fca6722](https://github.com/dasch-swiss/dsp-das/commit/fca67227efa9c21f7cac6f44293355954b7fa156))
* **CI:** fix configuration ([1dfaf6c](https://github.com/dasch-swiss/dsp-das/commit/1dfaf6c8ecf209b708114818f87ba279cee0d2c4))
* fix ci ([#1087](https://github.com/dasch-swiss/dsp-das/issues/1087)) ([626be72](https://github.com/dasch-swiss/dsp-das/commit/626be721f3e9f046c92715b089c1d76dd7e0763f))
* improve logging ([895e3fa](https://github.com/dasch-swiss/dsp-das/commit/895e3fa184f1af41488422050108f795a1ef7d82))
* improve logging ([3e2d884](https://github.com/dasch-swiss/dsp-das/commit/3e2d884280d35a309bdcc9d512f99f555a20ddf7))
* improve logging ([#1081](https://github.com/dasch-swiss/dsp-das/issues/1081)) ([da08b54](https://github.com/dasch-swiss/dsp-das/commit/da08b54754a235b9f89a9b64e0b600c262beb379))
* improve logging ([#1086](https://github.com/dasch-swiss/dsp-das/issues/1086)) ([d6b9ad0](https://github.com/dasch-swiss/dsp-das/commit/d6b9ad0256697a27a3b02b4fe38ef1e7456a0e6a))
* improve logging ([#1088](https://github.com/dasch-swiss/dsp-das/issues/1088)) ([27111c2](https://github.com/dasch-swiss/dsp-das/commit/27111c2147ec91e871288fe16b7fb3ebbfbde4b2))
* update dsp-js to v8.3.5 ([#1090](https://github.com/dasch-swiss/dsp-das/issues/1090)) ([cc1ed2b](https://github.com/dasch-swiss/dsp-das/commit/cc1ed2bd611e542a5a694364201f32bfcd0feec5))

## [10.20.1](https://github.com/dasch-swiss/dsp-das/compare/v10.20.0...v10.20.1) (2023-05-31)


### Maintenance

* bump NX version ([#1064](https://github.com/dasch-swiss/dsp-das/issues/1064)) ([d321060](https://github.com/dasch-swiss/dsp-das/commit/d3210607ffbd4b3aa7f1f2c974948b3389cb4a6a))
* **deploy:** rename admin to app (INFRA-285) ([#1063](https://github.com/dasch-swiss/dsp-das/issues/1063)) ([bb4dc48](https://github.com/dasch-swiss/dsp-das/commit/bb4dc483484cc0c48e42ee2abf03ba71489905b5))
* **deps:** bump JS-LIB to 8.2.4 ([#1069](https://github.com/dasch-swiss/dsp-das/issues/1069)) ([dcb9683](https://github.com/dasch-swiss/dsp-das/commit/dcb9683cb08fd4c85c9e199dc85da37dd0e80939))

## [10.20.0](https://github.com/dasch-swiss/dsp-das/compare/v10.19.2...v10.20.0) (2023-05-23)


### Bug Fixes

* **add-user:** resize and center cancel button (DEV-2073) ([#1050](https://github.com/dasch-swiss/dsp-das/issues/1050)) ([7ef68f0](https://github.com/dasch-swiss/dsp-das/commit/7ef68f008db27752fca2f5d5dfc63cb52855700d))
* **app:** button activated for date search ([#1051](https://github.com/dasch-swiss/dsp-das/issues/1051)) ([42fe1d1](https://github.com/dasch-swiss/dsp-das/commit/42fe1d1f3cefe21936ab76068b952300ad1b95fd))
* **app:** Full text search shows next 25 results ([#1047](https://github.com/dasch-swiss/dsp-das/issues/1047)) ([b3f60c6](https://github.com/dasch-swiss/dsp-das/commit/b3f60c640e1a5b36dc72880b7353a32ae6db3b0e))
* **boolean property comment:** Comment field is always enabled ([#1053](https://github.com/dasch-swiss/dsp-das/issues/1053)) ([e3ab3e1](https://github.com/dasch-swiss/dsp-das/commit/e3ab3e152abf01ab37638d3d2ec75684d0ebc402))
* **resource-list:** set a fix width within mat-list-item ([#1057](https://github.com/dasch-swiss/dsp-das/issues/1057)) ([b6b3672](https://github.com/dasch-swiss/dsp-das/commit/b6b36724ddcc6130192d3d638419fc15c10e14ae))
* **standoff html links:** every mouse button opens the resource (DEV-2092) ([#1042](https://github.com/dasch-swiss/dsp-das/issues/1042)) ([2f63340](https://github.com/dasch-swiss/dsp-das/commit/2f63340a3ad3fb90dc475b3ddd8d1a88459bd735))


### Enhancements

* **boolean icon:** change checkbox into toggle in read mode (DEV-2178) ([#1052](https://github.com/dasch-swiss/dsp-das/issues/1052)) ([55b276b](https://github.com/dasch-swiss/dsp-das/commit/55b276b184a3753333f82e151ba6d6a790c1e3ca))
* **boolean properties:** change checkboxes into toggles ([#1049](https://github.com/dasch-swiss/dsp-das/issues/1049)) ([80c0305](https://github.com/dasch-swiss/dsp-das/commit/80c03059b03c3813197c5e53d4bb7fde1f693711))
* **boolean values:** implement removal of boolean values ([#1034](https://github.com/dasch-swiss/dsp-das/issues/1034)) ([da423be](https://github.com/dasch-swiss/dsp-das/commit/da423bea5bf85086669d0b96d8d66ef432aa0b62))


### Maintenance

* angular mdc migration - dialog ([#1004](https://github.com/dasch-swiss/dsp-das/issues/1004)) ([5e0204f](https://github.com/dasch-swiss/dsp-das/commit/5e0204fd1f9abc20439e5dc238dac790d7041c8b))
* **deps-dev:** bump @nrwl/eslint-plugin-nx from 15.8.9 to 16.2.1 ([#1055](https://github.com/dasch-swiss/dsp-das/issues/1055)) ([5c6d2d5](https://github.com/dasch-swiss/dsp-das/commit/5c6d2d5f0600ee511354468951b10cc7ca5ccbb9))
* **deps-dev:** bump @nrwl/nx-cloud from 15.3.2 to 16.0.5 ([#1030](https://github.com/dasch-swiss/dsp-das/issues/1030)) ([162a1bb](https://github.com/dasch-swiss/dsp-das/commit/162a1bb1008c9e1b318caf6bb52feb59e90eeaf5))
* **deps-dev:** bump @types/jasmine from 3.8.2 to 4.3.1 ([#1006](https://github.com/dasch-swiss/dsp-das/issues/1006)) ([9ea23e5](https://github.com/dasch-swiss/dsp-das/commit/9ea23e5804fe67abd69c7b5af58708a79e1732f3))
* **deps-dev:** bump postcss-preset-env from 7.5.0 to 8.3.2 ([#1010](https://github.com/dasch-swiss/dsp-das/issues/1010)) ([97fefa7](https://github.com/dasch-swiss/dsp-das/commit/97fefa7268ab06779ba9821e1ad78efcbbd1b48d))
* **deps:** bump engine.io from 6.4.1 to 6.4.2 ([#1035](https://github.com/dasch-swiss/dsp-das/issues/1035)) ([72fb3ce](https://github.com/dasch-swiss/dsp-das/commit/72fb3ce3f150f0772b89d4719bbbde9f0f480def))

## [10.19.2](https://github.com/dasch-swiss/dsp-das/compare/v10.19.1...v10.19.2) (2023-05-15)


### Bug Fixes

* **app/resource:** show region on first load ([#1040](https://github.com/dasch-swiss/dsp-das/issues/1040)) ([a7e1975](https://github.com/dasch-swiss/dsp-das/commit/a7e197562f7f4a0162682b9425d49d22626fdc5e))
* **app:** top-level-domain with 63 chars ([#1045](https://github.com/dasch-swiss/dsp-das/issues/1045)) ([19dc886](https://github.com/dasch-swiss/dsp-das/commit/19dc8864d7406eed0d6b276ca936e1b14c647627))
* **date-picker:** don't display error message without input ([#1038](https://github.com/dasch-swiss/dsp-das/issues/1038)) ([0be2229](https://github.com/dasch-swiss/dsp-das/commit/0be2229cff192de444222588313439fda35c2883))
* **pdf-viewer:** pdf viewer not sending cookie (dev-2136) ([#1039](https://github.com/dasch-swiss/dsp-das/issues/1039)) ([f51479b](https://github.com/dasch-swiss/dsp-das/commit/f51479be94ddc544c1a4bd9e6b0ce9640e78d0b9))
* **pdf-viewer:** pdf viewer not sending cookie (dev-2136) ([#1039](https://github.com/dasch-swiss/dsp-das/issues/1039)) ([5f884f4](https://github.com/dasch-swiss/dsp-das/commit/5f884f4c8f216c86643f9343d062971b0405ad4c))
* **pdf-viewer:** pdf viewer not sending cookie (Dev-2136) ([#1039](https://github.com/dasch-swiss/dsp-das/issues/1039)) ([c990c4f](https://github.com/dasch-swiss/dsp-das/commit/c990c4faef911061cc1f817fd86b60ecf24da117))
* **pdf-viewer:** pdf viewer not sending cookie (Dev-2136) ([#1039](https://github.com/dasch-swiss/dsp-das/issues/1039)) ([6e3453d](https://github.com/dasch-swiss/dsp-das/commit/6e3453d8265084534f19d1926b447ffba64606bd))
* **resource viewer:** images flickering or not loading ([#1033](https://github.com/dasch-swiss/dsp-das/issues/1033)) ([6fdb14b](https://github.com/dasch-swiss/dsp-das/commit/6fdb14b820c15b21deeeec165724b21dfcc6c465))


### Maintenance

* **app/footer:** update link and center content ([#1041](https://github.com/dasch-swiss/dsp-das/issues/1041)) ([1f4c16e](https://github.com/dasch-swiss/dsp-das/commit/1f4c16e8c45cd7cd05b2995f4fb85b83628eca51))
* eliminate eslint unused vars ([#1037](https://github.com/dasch-swiss/dsp-das/issues/1037)) ([0076d1d](https://github.com/dasch-swiss/dsp-das/commit/0076d1dfeffb0198267370aff9ae033330b659b4))
* overview and project tile refactor ([#1031](https://github.com/dasch-swiss/dsp-das/issues/1031)) ([1fabbd0](https://github.com/dasch-swiss/dsp-das/commit/1fabbd056049920c003459c2c494f67fdd08478e))
* **unused lifecycle hooks:** remove unused lifecycle hooks ([#1043](https://github.com/dasch-swiss/dsp-das/issues/1043)) ([1c79877](https://github.com/dasch-swiss/dsp-das/commit/1c79877a19b6e40213e7d43830e50f4fb01c216e))
* update dsp-js-lib to 8.2.3 ([#1046](https://github.com/dasch-swiss/dsp-das/issues/1046)) ([508cf48](https://github.com/dasch-swiss/dsp-das/commit/508cf480e077214a00b9d5772b4a383797828046))

## [10.19.1](https://github.com/dasch-swiss/dsp-das/compare/v10.19.0...v10.19.1) (2023-04-28)


### Bug Fixes

* gravsearch incoming links filtering out isPartOf ([#1026](https://github.com/dasch-swiss/dsp-das/issues/1026)) ([4571c31](https://github.com/dasch-swiss/dsp-das/commit/4571c31a8af6e25e41fcba67519c60bacce47f35))


### Maintenance

* update js-lib to 8.2.2 ([#1029](https://github.com/dasch-swiss/dsp-das/issues/1029)) ([18b9663](https://github.com/dasch-swiss/dsp-das/commit/18b96637a5194f4effc86806750efd5384d9b616))

## [10.19.0](https://github.com/dasch-swiss/dsp-das/compare/v10.18.0...v10.19.0) (2023-04-25)


### Bug Fixes

* app breaks when on /account route ([#1014](https://github.com/dasch-swiss/dsp-das/issues/1014)) ([2dca23b](https://github.com/dasch-swiss/dsp-das/commit/2dca23b28ebdf8ce868e5fa895038ce5185bdb48))
* **app/resource-instance-form:** fix same value for property bug ([#1012](https://github.com/dasch-swiss/dsp-das/issues/1012)) ([a8b0f71](https://github.com/dasch-swiss/dsp-das/commit/a8b0f7101c86ef10cb5a615622aabd0dbf025d1e))
* **CD:** get tag before changes happen (INFRA-241) ([#1003](https://github.com/dasch-swiss/dsp-das/issues/1003)) ([d8fec4b](https://github.com/dasch-swiss/dsp-das/commit/d8fec4b3cb15ffbe02bc13f388c0cc4a334ff228))
* **CD:** use correct service string (INFRA-241) ([#1002](https://github.com/dasch-swiss/dsp-das/issues/1002)) ([b8f31ee](https://github.com/dasch-swiss/dsp-das/commit/b8f31ee6ba8d7425db17f7dd34cf806523e14e2d))
* **list-view:** next page of results not showing ([#1017](https://github.com/dasch-swiss/dsp-das/issues/1017)) ([52b6d95](https://github.com/dasch-swiss/dsp-das/commit/52b6d95d342cc5a6a67d52b92c084bcc0faf8cb2))
* padding on both sides ([#1011](https://github.com/dasch-swiss/dsp-das/issues/1011)) ([edc4d2d](https://github.com/dasch-swiss/dsp-das/commit/edc4d2d1edd3c88d9dc2474970db992d6611a942))
* **sidenav:** set background color for selected list-item ([#998](https://github.com/dasch-swiss/dsp-das/issues/998)) ([218f64c](https://github.com/dasch-swiss/dsp-das/commit/218f64cbd1fc02c6ee11354bcd6149df483d959d))
* unauthorized users can access the create resource form ([#1016](https://github.com/dasch-swiss/dsp-das/issues/1016)) ([679a95d](https://github.com/dasch-swiss/dsp-das/commit/679a95d0c125801c2dd8650b73be14806dfc5a9c))
* Update dsp release version to 2023.04.02 (DEV-2044) ([#1001](https://github.com/dasch-swiss/dsp-das/issues/1001)) ([441ff4a](https://github.com/dasch-swiss/dsp-das/commit/441ff4ac67bb781dea87cea3b91edbc7128f125d))
* **user menu:** bypass cache; get user from the api and set in cache (DEV-2024) ([#997](https://github.com/dasch-swiss/dsp-das/issues/997)) ([a8190d1](https://github.com/dasch-swiss/dsp-das/commit/a8190d14b9788426aa387c0df3031489fe3bfd8d))


### Enhancements

* **CD:** deploy to DEV after every commit (INFRA-241) ([#999](https://github.com/dasch-swiss/dsp-das/issues/999)) ([df4793a](https://github.com/dasch-swiss/dsp-das/commit/df4793ad06f609f9015e953a3a85e64130b43966))


### Maintenance

* adjust linter rules for dsp-app ([#1022](https://github.com/dasch-swiss/dsp-das/issues/1022)) ([771c534](https://github.com/dasch-swiss/dsp-das/commit/771c534e5b960832ddb0044cfe69bb211f29bc52))
* **deps-dev:** bump @angular-devkit/core from 15.2.4 to 15.2.6 ([#1009](https://github.com/dasch-swiss/dsp-das/issues/1009)) ([80f373e](https://github.com/dasch-swiss/dsp-das/commit/80f373e3a513f2fa16e85bb3f84c07cdeeab14cb))
* **deps-dev:** bump @angular-devkit/schematics from 15.2.4 to 15.2.6 ([#1007](https://github.com/dasch-swiss/dsp-das/issues/1007)) ([abbcd25](https://github.com/dasch-swiss/dsp-das/commit/abbcd25ba769561a04532ce9617ed663382c91e3))
* **deps-dev:** bump eslint from 8.36.0 to 8.38.0 ([#1019](https://github.com/dasch-swiss/dsp-das/issues/1019)) ([d4d7130](https://github.com/dasch-swiss/dsp-das/commit/d4d71300373e1aa2bb2c164628c5625b99ebc15e))
* **deps-dev:** bump postcss from 8.4.21 to 8.4.22 ([#1008](https://github.com/dasch-swiss/dsp-das/issues/1008)) ([b7c51c4](https://github.com/dasch-swiss/dsp-das/commit/b7c51c47bd9ade62b578f89919101e704a1a4e92))
* **deps:** bump rxjs from 6.5.5 to 6.6.7 ([#1020](https://github.com/dasch-swiss/dsp-das/issues/1020)) ([d95c826](https://github.com/dasch-swiss/dsp-das/commit/d95c826eb8482bae50c26fc7ca919fe56a40ad98))
* fix buttons on start page (more or less) ([#1021](https://github.com/dasch-swiss/dsp-das/issues/1021)) ([824e025](https://github.com/dasch-swiss/dsp-das/commit/824e0259a5caf9d51e529058b212454399ce362b))
* **fulltext-search:** filter out deactivated projects and system projects ([#1015](https://github.com/dasch-swiss/dsp-das/issues/1015)) ([13895f7](https://github.com/dasch-swiss/dsp-das/commit/13895f76f8271f7896b97e81a0d7e1840024141b))
* progress indicator spinner ([#1023](https://github.com/dasch-swiss/dsp-das/issues/1023)) ([218ee42](https://github.com/dasch-swiss/dsp-das/commit/218ee426e3d79f8c7235a5977861978c83e1d8bf))

## [10.18.0](https://github.com/dasch-swiss/dsp-app/compare/v10.17.0...v10.18.0) (2023-04-14)


### Bug Fixes

* **dsp-app/upload:** File upload fix to allow same input after error ([#983](https://github.com/dasch-swiss/dsp-app/issues/983)) ([a9bf4e3](https://github.com/dasch-swiss/dsp-app/commit/a9bf4e3a05a7999c90e06faa0f4b95b3f5ba9869))
* handle 400 error during fulltext search ([#984](https://github.com/dasch-swiss/dsp-app/issues/984)) ([2aefc9d](https://github.com/dasch-swiss/dsp-app/commit/2aefc9d62dc4dbefb862ec1a0b0029f0c81c7ebf))
* no autocomplete for username ([#991](https://github.com/dasch-swiss/dsp-app/issues/991)) ([7a132e2](https://github.com/dasch-swiss/dsp-app/commit/7a132e27515d5cb370b389efb860992d6bbb2da3))


### Enhancements

* activate not-exists for link prop ([#992](https://github.com/dasch-swiss/dsp-app/issues/992)) ([25be262](https://github.com/dasch-swiss/dsp-app/commit/25be26228eb8f1980e95d326d2eea1d5abbe6564))
* **editing properties:** user feedback (DEV-1616) ([#973](https://github.com/dasch-swiss/dsp-app/issues/973)) ([1b905e4](https://github.com/dasch-swiss/dsp-app/commit/1b905e439556dc40ab64d6c31012573634f9657b))


### Maintenance

* angular mdc migration -  chips ([#993](https://github.com/dasch-swiss/dsp-app/issues/993)) ([367f853](https://github.com/dasch-swiss/dsp-app/commit/367f85356746510c1b744c6d3c61fc765cd1fd6b))
* angular mdc migration - button ([#989](https://github.com/dasch-swiss/dsp-app/issues/989)) ([dac96bc](https://github.com/dasch-swiss/dsp-app/commit/dac96bc373c08f47e6c1f2d5f021bfebfeb34c05))
* angular mdc migration - card ([#994](https://github.com/dasch-swiss/dsp-app/issues/994)) ([f5b7fce](https://github.com/dasch-swiss/dsp-app/commit/f5b7fce37f395e7d41ce1cec269f1a8c7c293dbb))
* angular mdc migration - checkbox ([#995](https://github.com/dasch-swiss/dsp-app/issues/995)) ([5cba244](https://github.com/dasch-swiss/dsp-app/commit/5cba244abe7660168cd165ceb6cdbcc4cf6de16f))
* **header:** adjust logo ([#985](https://github.com/dasch-swiss/dsp-app/issues/985)) ([879c26f](https://github.com/dasch-swiss/dsp-app/commit/879c26f40349ff9ca3c04ef8dd5c5dc47e0443af))
* make eslint throw errors on ignored tests ([#986](https://github.com/dasch-swiss/dsp-app/issues/986)) ([a1c9ec6](https://github.com/dasch-swiss/dsp-app/commit/a1c9ec627da292eaaab3cd628cac46793b037c12))
* overview component bottom padding ([#982](https://github.com/dasch-swiss/dsp-app/issues/982)) ([11518d3](https://github.com/dasch-swiss/dsp-app/commit/11518d317c745e0885baa9b36dc1b2837a1605b3))
* update js-lib to 8.2.1 ([#996](https://github.com/dasch-swiss/dsp-app/issues/996)) ([252ceff](https://github.com/dasch-swiss/dsp-app/commit/252ceffdaa5557f154140832ad831be47fcc6b1e))

## [10.17.0](https://github.com/dasch-swiss/dsp-app/compare/v10.16.0...v10.17.0) (2023-03-31)


### Bug Fixes

* login button remains after sys admin login ([#975](https://github.com/dasch-swiss/dsp-app/issues/975)) ([5034931](https://github.com/dasch-swiss/dsp-app/commit/503493123334a0b7e2187d0c10f0782a710b0edc))
* store CookieBanner in LocalStorage (DEV-1953) ([#970](https://github.com/dasch-swiss/dsp-app/issues/970)) ([d2d25da](https://github.com/dasch-swiss/dsp-app/commit/d2d25da21aeb435f8284b58c509280c844e5e080))
* user guide for cardinalities (DEV-1568) ([#978](https://github.com/dasch-swiss/dsp-app/issues/978)) ([f762546](https://github.com/dasch-swiss/dsp-app/commit/f76254666fe85714b8e9a491aac9d0b97027bab8))


### Enhancements

* introduction of not-exists operator (DEV-1845) ([#969](https://github.com/dasch-swiss/dsp-app/issues/969)) ([63c5136](https://github.com/dasch-swiss/dsp-app/commit/63c5136207dddaadcfe622a5d757d0ba948d3dfc))
* **submit cardinnalities:** disable double click ([#972](https://github.com/dasch-swiss/dsp-app/issues/972)) ([864a656](https://github.com/dasch-swiss/dsp-app/commit/864a65609526a8871a2c291b60a094a25dfdc69e))


### Documentation

* Add the operator "not exists" ([#974](https://github.com/dasch-swiss/dsp-app/issues/974)) ([b1c2062](https://github.com/dasch-swiss/dsp-app/commit/b1c20622d684937bc5e3b7e32d7a1f5e045798bd))
* Update documentation to include the data browser ([#971](https://github.com/dasch-swiss/dsp-app/issues/971)) ([eb8e6c2](https://github.com/dasch-swiss/dsp-app/commit/eb8e6c262ce8cdf44e3503d92d20269861728bc3))
* Update the user guide regarding the full-text search section ([#951](https://github.com/dasch-swiss/dsp-app/issues/951)) ([e0f5061](https://github.com/dasch-swiss/dsp-app/commit/e0f506144a830d93ae69c7948faee2e8872795df))


### Maintenance

* add default background color to release badge (DEV-1918) ([#958](https://github.com/dasch-swiss/dsp-app/issues/958)) ([17c94d7](https://github.com/dasch-swiss/dsp-app/commit/17c94d7a5f49e0e2b8031ddae71225bd011a7ddc))
* add JDNConvertibleCalendarDateAdapter and JDNConvertibleCalendar to monorepo ([#968](https://github.com/dasch-swiss/dsp-app/issues/968)) ([07b9694](https://github.com/dasch-swiss/dsp-app/commit/07b9694b78e0a97f702e941a66e2fc5e4ba5e0b7))
* build docker image by first building app outside ([0946246](https://github.com/dasch-swiss/dsp-app/commit/094624684d2707006a64f820ffe3a80bde08b948))
* bump js-lib to 8.2.0 ([#979](https://github.com/dasch-swiss/dsp-app/issues/979)) ([74c14c1](https://github.com/dasch-swiss/dsp-app/commit/74c14c12bef2d38fd25f8f5cd446951148811bac))
* bump nginx-server version ([#964](https://github.com/dasch-swiss/dsp-app/issues/964)) ([934c6e4](https://github.com/dasch-swiss/dsp-app/commit/934c6e4c0c0168231676cf11e37d00246a613dbc))
* convert dsp-app into monorepo using nx (DEV-1888) ([#961](https://github.com/dasch-swiss/dsp-app/issues/961)) ([0614a77](https://github.com/dasch-swiss/dsp-app/commit/0614a77214a6d27818773e5e0b744d3e6495dd93))
* fix overview page bottom padding ([#977](https://github.com/dasch-swiss/dsp-app/issues/977)) ([a1e7cc6](https://github.com/dasch-swiss/dsp-app/commit/a1e7cc6084346394c690ea139d59adc103333881))
* rename all occurrences of list to controlled vocabulary ([#976](https://github.com/dasch-swiss/dsp-app/issues/976)) ([53b027d](https://github.com/dasch-swiss/dsp-app/commit/53b027deae2f89b797e28a3d61c71640120a8b36))
* upgrade Angular to 15 ([#953](https://github.com/dasch-swiss/dsp-app/issues/953)) ([e521db4](https://github.com/dasch-swiss/dsp-app/commit/e521db41ab86d7946af977f95aacc056c8843c92))

## [10.16.0](https://github.com/dasch-swiss/dsp-app/compare/v10.15.0...v10.16.0) (2023-03-17)


### Bug Fixes

* **cardinalities:** dealing with 409 errors (DEV-1793) ([#949](https://github.com/dasch-swiss/dsp-app/issues/949)) ([7430d68](https://github.com/dasch-swiss/dsp-app/commit/7430d6886fdbabd6db32c900de12179e8ed83764))
* **cardinalities:** enable the required toggle programmatically (DEV-1790) ([#942](https://github.com/dasch-swiss/dsp-app/issues/942)) ([860cae2](https://github.com/dasch-swiss/dsp-app/commit/860cae20ed15c322b5d0340a2f1af9cc4429dfb7))
* **cardinalities:** wrong user feedback before correct one (DEV-1971) ([#941](https://github.com/dasch-swiss/dsp-app/issues/941)) ([e7d23a9](https://github.com/dasch-swiss/dsp-app/commit/e7d23a9005f5ba36599c80f963b89624591875d6))
* **document:** fix PDF viewer zoom out issue (DEV-1855) ([#947](https://github.com/dasch-swiss/dsp-app/issues/947)) ([b8e9a73](https://github.com/dasch-swiss/dsp-app/commit/b8e9a7314d183de2a683110dbf62292e35458692))
* **forms:** hide form after submit (DEV-1476) ([#940](https://github.com/dasch-swiss/dsp-app/issues/940)) ([64315fb](https://github.com/dasch-swiss/dsp-app/commit/64315fb5a589fd77d2da97b645be8f265db3aa1d))
* **lists:** error messages only appear after focus (DEV-1692) ([#937](https://github.com/dasch-swiss/dsp-app/issues/937)) ([82793a2](https://github.com/dasch-swiss/dsp-app/commit/82793a23b8cbac8afc1e2e5a7b679a6829aa6d40))


### Enhancements

* allow upload ODD and RNG file types (DEV-1271) ([#945](https://github.com/dasch-swiss/dsp-app/issues/945)) ([c66954e](https://github.com/dasch-swiss/dsp-app/commit/c66954e4116d91879e0b7ae6c0896bedcdafeb2e))
* **linked:** help text for linked resources (DEV-1480) ([#939](https://github.com/dasch-swiss/dsp-app/issues/939)) ([3149060](https://github.com/dasch-swiss/dsp-app/commit/31490600986f128b1c5cc09168334ac12c52eeb9))


### Maintenance

* bump js-lip to 8.1.1 ([#956](https://github.com/dasch-swiss/dsp-app/issues/956)) ([8bf7450](https://github.com/dasch-swiss/dsp-app/commit/8bf74503e83a78d3de727c24492d383bfff339e4))
* **document:** fix pdf viewer css (DEV-1821) ([#946](https://github.com/dasch-swiss/dsp-app/issues/946)) ([c370f68](https://github.com/dasch-swiss/dsp-app/commit/c370f6831947fb9bc1604e835311cc61aa8a84af))
* **material:** update material icons (DEV-1778) ([#932](https://github.com/dasch-swiss/dsp-app/issues/932)) ([8936427](https://github.com/dasch-swiss/dsp-app/commit/89364276dc2eee23c61774d64eeb54d161376f36))

## [10.15.0](https://github.com/dasch-swiss/dsp-app/compare/v10.14.0...v10.15.0) (2023-03-03)


### Enhancements

* **cardinalities:** incorporate new routes in dsp app (DEV-1710) ([#929](https://github.com/dasch-swiss/dsp-app/issues/929)) ([d4ee7c6](https://github.com/dasch-swiss/dsp-app/commit/d4ee7c61066735830c6f108a87fd780c3909e5df))


### Maintenance

* **deps:** update js-lib to version 8.1.0 ([#936](https://github.com/dasch-swiss/dsp-app/issues/936)) ([f2f4111](https://github.com/dasch-swiss/dsp-app/commit/f2f41117acede888f4ea25ee645961a0234ba6b6))
* fix typo on publish make target ([#925](https://github.com/dasch-swiss/dsp-app/issues/925)) ([e4d09ac](https://github.com/dasch-swiss/dsp-app/commit/e4d09acd6f44e67c872d3df0daaf66eec33b55aa))

## [10.14.0](https://github.com/dasch-swiss/dsp-app/compare/v10.13.0...v10.14.0) (2023-02-17)


### Enhancements

* **cardinalities:** implement cardinalities user workflow (Dev-1615 ) ([#917](https://github.com/dasch-swiss/dsp-app/issues/917)) ([4f0347a](https://github.com/dasch-swiss/dsp-app/commit/4f0347a12eeacad37b5b01b39aae011fc59df2d1))


### Documentation

* Fix broken links ([#921](https://github.com/dasch-swiss/dsp-app/issues/921)) ([ad368aa](https://github.com/dasch-swiss/dsp-app/commit/ad368aaf00e1926e1c5bcfc64ab0e04ccc2ca0de))


### Maintenance

* bump js-lib to 8.0.0 ([#923](https://github.com/dasch-swiss/dsp-app/issues/923)) ([f7c4847](https://github.com/dasch-swiss/dsp-app/commit/f7c48476a765626777a5d754d05516cbc2fc96b5))
* **deps:** fix breaking changes from js-lib v8.0.0 ([#918](https://github.com/dasch-swiss/dsp-app/issues/918)) ([f2d14be](https://github.com/dasch-swiss/dsp-app/commit/f2d14be3c0fd7dd6014839870e12b34351b850a5))
* enable publishing docker image arm64 and amd64 architectures (DEV-1701) ([#915](https://github.com/dasch-swiss/dsp-app/issues/915)) ([65d3120](https://github.com/dasch-swiss/dsp-app/commit/65d31208217a747dac12e3d4b909c1c38fd46d87))

## [10.13.0](https://github.com/dasch-swiss/dsp-app/compare/v10.12.1...v10.13.0) (2023-02-03)


### Bug Fixes

* adapt link to search doc ([#907](https://github.com/dasch-swiss/dsp-app/issues/907)) ([dc294af](https://github.com/dasch-swiss/dsp-app/commit/dc294af95501dc7c5c8557c28a4c227ef7d28eda))
* fix disappeared buttons colors (DEV-1686) ([#906](https://github.com/dasch-swiss/dsp-app/issues/906)) ([9594a6e](https://github.com/dasch-swiss/dsp-app/commit/9594a6ef73816ba2302cbfb48dcdc4aeb9a2532d))
* **project:** disable closing sidenav with esc key (DEV-1687) ([#909](https://github.com/dasch-swiss/dsp-app/issues/909)) ([1dea40f](https://github.com/dasch-swiss/dsp-app/commit/1dea40f21cc006f0056df5e7a6c3acd87b0fa829))


### Maintenance

* fix test logs (DEV-1610) ([#893](https://github.com/dasch-swiss/dsp-app/issues/893)) ([681fc7a](https://github.com/dasch-swiss/dsp-app/commit/681fc7ad476834e31cac7c324bd5967e72992dc4))
* make possible to publish manually to DockerHub using GH Actions ([#911](https://github.com/dasch-swiss/dsp-app/issues/911)) ([5f72fa9](https://github.com/dasch-swiss/dsp-app/commit/5f72fa93726f2c67ea3ca544f75baea034d64041))
* **ontology editor:** restyle ontology editor for cardinalities (DEV-1614) ([#900](https://github.com/dasch-swiss/dsp-app/issues/900)) ([57b41d9](https://github.com/dasch-swiss/dsp-app/commit/57b41d9521fb50bdabe66e10b4561b4e0ec21997))


### Enhancements

* **zio:** add support for new zio routes (DEV-1636) ([#898](https://github.com/dasch-swiss/dsp-app/issues/898)) ([d4e2a94](https://github.com/dasch-swiss/dsp-app/commit/d4e2a94dc816a796801045eea4e38165043de4dc))

## [10.12.1](https://github.com/dasch-swiss/dsp-app/compare/v10.12.0...v10.12.1) (2023-01-23)


### Bug Fixes

* **create-link-resource:** fix issue when creating a new linked resource (DEV-1637) ([#899](https://github.com/dasch-swiss/dsp-app/issues/899)) ([cf9008a](https://github.com/dasch-swiss/dsp-app/commit/cf9008a71085d806e91f527e2d5179ce26b2e74c))

## [10.12.0](https://github.com/dasch-swiss/dsp-app/compare/v10.11.2...v10.12.0) (2023-01-20)


### Bug Fixes

* firefox audio representation (DEV 1553) ([#884](https://github.com/dasch-swiss/dsp-app/issues/884)) ([420d54f](https://github.com/dasch-swiss/dsp-app/commit/420d54f8819692fd1c32b35ab411c522b09a622a))
* **fulltext-search:** don't allow search queries of less than 3 characters (DEV-1602) ([#890](https://github.com/dasch-swiss/dsp-app/issues/890)) ([5b6a131](https://github.com/dasch-swiss/dsp-app/commit/5b6a13104194432a240f6282a1e1067053795cb3))
* **ontology:** fix old view ontology editor not appearing (DEV-1603) ([#891](https://github.com/dasch-swiss/dsp-app/issues/891)) ([00ad45e](https://github.com/dasch-swiss/dsp-app/commit/00ad45e517df38b891147d6c4bf192a76fac4216))
* **project:** Prevent adding new data model for deactivated projects (DEV-1582) ([#892](https://github.com/dasch-swiss/dsp-app/issues/892)) ([c5fcc30](https://github.com/dasch-swiss/dsp-app/commit/c5fcc3028f7d143f9dd786c29efbe5354cd80a82))


### Enhancements

* **releasenotes:** Integrate releasenotes (DEV-1600) ([#895](https://github.com/dasch-swiss/dsp-app/issues/895)) ([64ef14b](https://github.com/dasch-swiss/dsp-app/commit/64ef14ba63b18a458aa897448ae25df440aa2714))


### Maintenance

* bump JS-LIB to v7.4.10 ([#896](https://github.com/dasch-swiss/dsp-app/issues/896)) ([775b012](https://github.com/dasch-swiss/dsp-app/commit/775b0128019fc77e67c9b41451ece6664870317f))
* **deps:** bump engine.io from 6.2.0 to 6.2.1 ([#872](https://github.com/dasch-swiss/dsp-app/issues/872)) ([3e208a5](https://github.com/dasch-swiss/dsp-app/commit/3e208a5ad30e184e32e99435f0b3e9a74af2ab3b))
* **deps:** bump json5 from 1.0.1 to 1.0.2 ([#886](https://github.com/dasch-swiss/dsp-app/issues/886)) ([6064d42](https://github.com/dasch-swiss/dsp-app/commit/6064d4297a5b404b40587f12e82db6943e988dbb))
* **deps:** bump loader-utils from 2.0.2 to 2.0.4 ([#866](https://github.com/dasch-swiss/dsp-app/issues/866)) ([2dfaa61](https://github.com/dasch-swiss/dsp-app/commit/2dfaa6177587b0120180a8649c3c28650962fb75))

## [10.11.2](https://github.com/dasch-swiss/dsp-app/compare/v10.11.1...v10.11.2) (2023-01-09)


### Bug Fixes

* fix gravsearch results infinite loading (DEV-1541) ([#887](https://github.com/dasch-swiss/dsp-app/issues/887)) ([3c8e1a9](https://github.com/dasch-swiss/dsp-app/commit/3c8e1a9d623acdef5cd6e6c59624b28099d82e18))
* **ontology:** Displaying ontology on click (DEV-1545) ([#882](https://github.com/dasch-swiss/dsp-app/issues/882)) ([479c1e8](https://github.com/dasch-swiss/dsp-app/commit/479c1e8207ed4308d2897441e428ed1a2bf727b5))


### Maintenance

* bump JS-LIB to v7.4.9 ([#888](https://github.com/dasch-swiss/dsp-app/issues/888)) ([4b958e2](https://github.com/dasch-swiss/dsp-app/commit/4b958e21193a272fd9474fb3644cccd8df74e805))
* **header:** Logo & favicon (DEV-1574) ([#885](https://github.com/dasch-swiss/dsp-app/issues/885)) ([384d8ef](https://github.com/dasch-swiss/dsp-app/commit/384d8efd58d599aa9ae2ac09e5babc1799d2c6bf))

## [10.11.1](https://github.com/dasch-swiss/dsp-app/compare/v10.11.0...v10.11.1) (2022-12-07)


### Bug Fixes

* **properties:** fixing incoming links bug in compound view (DEV-1493) ([#873](https://github.com/dasch-swiss/dsp-app/issues/873)) ([d606cf0](https://github.com/dasch-swiss/dsp-app/commit/d606cf0ce7055dbc2d1f544d161334e61a91492b))


### Maintenance

* bump js-lib to v7.4.8 ([#880](https://github.com/dasch-swiss/dsp-app/issues/880)) ([c412dfd](https://github.com/dasch-swiss/dsp-app/commit/c412dfda1dcf71b2b9da60e28a07172ad3174a02))
* project IRI refactor (DEV-1468) ([#862](https://github.com/dasch-swiss/dsp-app/issues/862)) ([d898109](https://github.com/dasch-swiss/dsp-app/commit/d898109cfc781c53a4283d050e48d3064c29e80b))
* **representations:** move repeated code to a shared service (DEV-1488) ([#869](https://github.com/dasch-swiss/dsp-app/issues/869)) ([c2dcb17](https://github.com/dasch-swiss/dsp-app/commit/c2dcb17f4d86fdab198941edeb26954476a4ab3c))
* **text-value-as-string:** no longer account for richText gui attribute (DEV-1471) ([#874](https://github.com/dasch-swiss/dsp-app/issues/874)) ([21f7c6c](https://github.com/dasch-swiss/dsp-app/commit/21f7c6c00ccf212e52c0032a7c6888c0a9ef8f8a))

## [10.11.0](https://github.com/dasch-swiss/dsp-app/compare/v10.10.2...v10.11.0) (2022-11-02)


### Bug Fixes

* **css:** adjust css of form error message (DEV-1458) ([#861](https://github.com/dasch-swiss/dsp-app/issues/861)) ([54e15d0](https://github.com/dasch-swiss/dsp-app/commit/54e15d06019be450145f1fadc06002d850c3f06f))
* **ontology:** list of class properties sometimes not loading correctly (DEV-1435) ([#857](https://github.com/dasch-swiss/dsp-app/issues/857)) ([302d83b](https://github.com/dasch-swiss/dsp-app/commit/302d83be8431a9508c47aa393ce06f34350b24e0))


### Enhancements

* **link-value, search-link-value:** add debouncing to search requests (DEV-1463) ([#860](https://github.com/dasch-swiss/dsp-app/issues/860)) ([a49af8e](https://github.com/dasch-swiss/dsp-app/commit/a49af8e70490b6cf272e808c9617dfe78c18e203))
* **result list:** Internal links open resource in new window (DEV-1405) ([#855](https://github.com/dasch-swiss/dsp-app/issues/855)) ([3396701](https://github.com/dasch-swiss/dsp-app/commit/3396701ed8559efccbb1301a6990204f76ef714f))

## [10.10.2](https://github.com/dasch-swiss/dsp-app/compare/v10.10.1...v10.10.2) (2022-10-21)


### Bug Fixes

* **edit-list-item:** only send delete comment request if necessary (DEV-1406) ([#850](https://github.com/dasch-swiss/dsp-app/issues/850)) ([a2bddfc](https://github.com/dasch-swiss/dsp-app/commit/a2bddfc6c4c25ecb6b62d8108fec12c3617b914c))
* **list-value:** fix payload for API request to update a link value (DEV-1420) ([#854](https://github.com/dasch-swiss/dsp-app/issues/854)) ([e350d21](https://github.com/dasch-swiss/dsp-app/commit/e350d21264657ceae028daf50ae4b496e8cb8940))


### Maintenance

* **deps:** bump JS-LIB to 7.4.7 ([#856](https://github.com/dasch-swiss/dsp-app/issues/856)) ([d10f9c4](https://github.com/dasch-swiss/dsp-app/commit/d10f9c451eb7087ee6e169efa255b182bc8575e4))
* **project workspace:** Remove grid view from the project workspace (DEV-1318) ([#849](https://github.com/dasch-swiss/dsp-app/issues/849)) ([1083512](https://github.com/dasch-swiss/dsp-app/commit/1083512abd7f7b3aa842c4d8c4a1ef3fedf5acb7))
* replace substr with substring (DEV-1409) ([#853](https://github.com/dasch-swiss/dsp-app/issues/853)) ([5b94d3b](https://github.com/dasch-swiss/dsp-app/commit/5b94d3bcc92ae13baa93604a59b8751d6e5d14b8))

## [10.10.1](https://github.com/dasch-swiss/dsp-app/compare/v10.10.0...v10.10.1) (2022-10-07)


### Bug Fixes

* **list-info-form:** fix project iri generation (DEV-1387) ([#845](https://github.com/dasch-swiss/dsp-app/issues/845)) ([79c4791](https://github.com/dasch-swiss/dsp-app/commit/79c4791fde91c10b2c2266ef5c081bb3f8c35e27))


### Maintenance

* **deps:** bump JS-LIB to 7.4.6 ([#847](https://github.com/dasch-swiss/dsp-app/issues/847)) ([17d3af1](https://github.com/dasch-swiss/dsp-app/commit/17d3af1114f2f62b534f3b3d6a65491c6c82670f))

## [10.10.0](https://github.com/dasch-swiss/dsp-app/compare/v10.9.1...v10.10.0) (2022-10-06)


### Bug Fixes

* **sidenav:** sort data models (DEV-1359) ([#841](https://github.com/dasch-swiss/dsp-app/issues/841)) ([75087b5](https://github.com/dasch-swiss/dsp-app/commit/75087b57c2e781015dcab1345b3e0aabfa2bac47))
* **upload:** convert file extensions to lowercase before checking for validity (DEV-1391) ([#844](https://github.com/dasch-swiss/dsp-app/issues/844)) ([61005c6](https://github.com/dasch-swiss/dsp-app/commit/61005c62a9c43b93baa107b55155732fd259ac19))


### Maintenance

* maintain dependencies (DEV-1358) ([#839](https://github.com/dasch-swiss/dsp-app/issues/839)) ([e8c5140](https://github.com/dasch-swiss/dsp-app/commit/e8c5140e78595990a71c093f3915d573cb5293a8))
* update release-please-action to v3 ([#837](https://github.com/dasch-swiss/dsp-app/issues/837)) ([9b1e7e1](https://github.com/dasch-swiss/dsp-app/commit/9b1e7e1c0455ea35d7d8f466fa3795deaaf47ffc))
* upgrade Angular and Material to v14 (DEV-1322) ([#830](https://github.com/dasch-swiss/dsp-app/issues/830)) ([a46609f](https://github.com/dasch-swiss/dsp-app/commit/a46609f6453a5ad461ce17dd00e95abda4221572))


### Enhancements

* add support for Romansh language (DEV-557) ([#840](https://github.com/dasch-swiss/dsp-app/issues/840)) ([1ec8cff](https://github.com/dasch-swiss/dsp-app/commit/1ec8cff510e5d91a31209be57d9c9b7fd8c8b0eb))
* **forms:** Comments are disabled or highlighted to be not saved if there is a invalid or an empty property value (DEV-1124) ([#836](https://github.com/dasch-swiss/dsp-app/issues/836)) ([f5b7abd](https://github.com/dasch-swiss/dsp-app/commit/f5b7abd26186d99d2f5d3f83f33698a7023b7655))

### [10.9.1](https://www.github.com/dasch-swiss/dsp-app/compare/v10.9.0...v10.9.1) (2022-09-26)


### Bug Fixes

* **project:** fix route to lists ([#834](https://www.github.com/dasch-swiss/dsp-app/issues/834)) ([1d32a03](https://www.github.com/dasch-swiss/dsp-app/commit/1d32a03a8f2a4e182a6032fce7c81b5e2c50cf3a))

## [10.9.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.8.1...v10.9.0) (2022-09-26)


### Bug Fixes

* **list-view:** refresh list view after a resource is deleted or erased (DEV-1353) ([#828](https://www.github.com/dasch-swiss/dsp-app/issues/828)) ([c15d87b](https://www.github.com/dasch-swiss/dsp-app/commit/c15d87b079b55e0a3caf64b121b9340feb492e5d))
* Onto editor 404 error (DEV-1355) ([#831](https://www.github.com/dasch-swiss/dsp-app/issues/831)) ([e7836a9](https://www.github.com/dasch-swiss/dsp-app/commit/e7836a92a18f402049e9b99e7dbd2fc6a7f671c9))
* Ontologies displayed twice (DEV-1325) ([#832](https://www.github.com/dasch-swiss/dsp-app/issues/832)) ([ba35d6f](https://www.github.com/dasch-swiss/dsp-app/commit/ba35d6fb41407b3d3abff8fed62b2e9c1febad06))
* **property-form:** set the cache after the ontology changes with the new lastModificationDate to prevent 409 http errors ([#824](https://www.github.com/dasch-swiss/dsp-app/issues/824)) ([0304943](https://www.github.com/dasch-swiss/dsp-app/commit/03049436333056ca5db28ae45bc3d2c2a9898266))


### Enhancements

* **lists:** read mode project member (DEV-1343) ([#825](https://www.github.com/dasch-swiss/dsp-app/issues/825)) ([b818288](https://www.github.com/dasch-swiss/dsp-app/commit/b81828840428ca21e3cf6819c6beea8aca1540e0))


### Maintenance

* update js-lib to v7.4.5 ([#833](https://www.github.com/dasch-swiss/dsp-app/issues/833)) ([6d14ca7](https://www.github.com/dasch-swiss/dsp-app/commit/6d14ca736422169016fca2579176fc21ac02041e))

### [10.8.1](https://www.github.com/dasch-swiss/dsp-app/compare/v10.8.0...v10.8.1) (2022-09-14)


### Bug Fixes

* make deactivated projects invisible for all except sysadmin (DEV-1261) ([#821](https://www.github.com/dasch-swiss/dsp-app/issues/821)) ([88a2cbd](https://www.github.com/dasch-swiss/dsp-app/commit/88a2cbd93cee29f2191bd4eff924f20d1a9bc5ae))
* **properties:** resolve 409 conflict ([#822](https://www.github.com/dasch-swiss/dsp-app/issues/822)) ([bf0ed83](https://www.github.com/dasch-swiss/dsp-app/commit/bf0ed8388c9845eb6e8760e5f6f8d1a0bec07552))

## [10.8.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.7.0...v10.8.0) (2022-09-09)


### Bug Fixes

* **audio:** download audio file with original filename ([#810](https://www.github.com/dasch-swiss/dsp-app/issues/810)) ([8001fab](https://www.github.com/dasch-swiss/dsp-app/commit/8001fab46b4395a8367a134387d09e7272d65e25))
* **int-value:** fix int-value validation (DEV-1277) ([#815](https://www.github.com/dasch-swiss/dsp-app/issues/815)) ([d86dc7b](https://www.github.com/dasch-swiss/dsp-app/commit/d86dc7b61ac4cc70fb28393da65bbc8cc5480921))
* **ontology:** don't show 403 error is user is a system admin or project admin and not a project member ([#816](https://www.github.com/dasch-swiss/dsp-app/issues/816)) ([ffe00c0](https://www.github.com/dasch-swiss/dsp-app/commit/ffe00c054148fd7bb2030f16c2e2b902ae179ae9))
* **resource:** fix properties sorting (DEV-1204) ([#818](https://www.github.com/dasch-swiss/dsp-app/issues/818)) ([fbee603](https://www.github.com/dasch-swiss/dsp-app/commit/fbee603b5aefd61e76f39676af5c39d85389b7b0))
* **resource:** reinit representationsToDisplay array to fix undefined issue in template ([#813](https://www.github.com/dasch-swiss/dsp-app/issues/813)) ([375166a](https://www.github.com/dasch-swiss/dsp-app/commit/375166a1fb58ee8e317cce80dc782bb76eacc17a))
* rollbar fixes (DEV-1324) ([#817](https://www.github.com/dasch-swiss/dsp-app/issues/817)) ([e79eee5](https://www.github.com/dasch-swiss/dsp-app/commit/e79eee53bc0f3bca3e21c8efb557218a214f1022))


### Enhancements

* **document:** document viewer for non-pdf documents (DEV-1303) ([#812](https://www.github.com/dasch-swiss/dsp-app/issues/812)) ([36008c6](https://www.github.com/dasch-swiss/dsp-app/commit/36008c6f8d5883e92492bd39e7e85564310fae36))


### Maintenance

* **deps:** bump js-lib to 7.4.4 ([#820](https://www.github.com/dasch-swiss/dsp-app/issues/820)) ([57e3ccf](https://www.github.com/dasch-swiss/dsp-app/commit/57e3ccfa8658e10bee45ba851a658883c79e7fbc))
* **deps:** bump js-lib version to 7.4.3 ([#814](https://www.github.com/dasch-swiss/dsp-app/issues/814)) ([c97c569](https://www.github.com/dasch-swiss/dsp-app/commit/c97c5696ab423e727fc1868c6efdaff086b9e603))
* **upload:** use file extensions for valid file types instead of MIME types (DEV-1203) ([#808](https://www.github.com/dasch-swiss/dsp-app/issues/808)) ([448e783](https://www.github.com/dasch-swiss/dsp-app/commit/448e7832aef7c97439a88e55482993abf1fb56ee))


### Documentation

* Add documentation about the different file types and their functionalities ([#804](https://www.github.com/dasch-swiss/dsp-app/issues/804)) ([8c64276](https://www.github.com/dasch-swiss/dsp-app/commit/8c642767a76232fb22cc261367d04490d5917fa6))
* Reorganise the main menu and the data menu ([#807](https://www.github.com/dasch-swiss/dsp-app/issues/807)) ([f8ef81d](https://www.github.com/dasch-swiss/dsp-app/commit/f8ef81d506aaf8fd4a0c29ddc28474f0bf93215d))

## [10.7.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.6.0...v10.7.0) (2022-08-24)


### Enhancements

* **list-value:** show hierarchy of list node (DEV-1092) ([#805](https://www.github.com/dasch-swiss/dsp-app/issues/805)) ([26e88c3](https://www.github.com/dasch-swiss/dsp-app/commit/26e88c300badaf539c2e3baaac61d8134480dea0))

## [10.6.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.5.0...v10.6.0) (2022-08-19)


### Bug Fixes

* **list:** hide title ([#801](https://www.github.com/dasch-swiss/dsp-app/issues/801)) ([19fcaba](https://www.github.com/dasch-swiss/dsp-app/commit/19fcabaf3d4d4610eff307b0994c7c1219fa66c6))


### Documentation

* Update the section Linkage and annotation ([#802](https://www.github.com/dasch-swiss/dsp-app/issues/802)) ([5f4d52f](https://www.github.com/dasch-swiss/dsp-app/commit/5f4d52f0b936d5e1da2efb097920c39649bc18fa))


### Enhancements

* **ontology:** ontology editor read mode (DEV-1183) ([#799](https://www.github.com/dasch-swiss/dsp-app/issues/799)) ([02b5a48](https://www.github.com/dasch-swiss/dsp-app/commit/02b5a489b539c555d557d8f78d03a88b30470fc6))
* **video:** add download button and overlay to video player (DEV-1151) ([#798](https://www.github.com/dasch-swiss/dsp-app/issues/798)) ([ac06f6b](https://www.github.com/dasch-swiss/dsp-app/commit/ac06f6b9225ad343443116c552e8019781e60388))


### Maintenance

* **file-representation:** add credentials to all file download requests ([#803](https://www.github.com/dasch-swiss/dsp-app/issues/803)) ([b247f85](https://www.github.com/dasch-swiss/dsp-app/commit/b247f859179847023fe882791d402546dead5cfa))

## [10.5.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.4.3...v10.5.0) (2022-08-15)


### Bug Fixes

* **login-form:** keep user on same page after login (DEV-1158) ([#788](https://www.github.com/dasch-swiss/dsp-app/issues/788)) ([9ec6870](https://www.github.com/dasch-swiss/dsp-app/commit/9ec6870eee3d8101676cbf44f778f3cb4be4e0a8))
* **notification:** fix snackbar notification only appearing for a split second ([#794](https://www.github.com/dasch-swiss/dsp-app/issues/794)) ([110039d](https://www.github.com/dasch-swiss/dsp-app/commit/110039d8bc5d590ab8c22375f37a55215c995661))
* **resource view:** dsp app the resource viewer does not reload properly after deselecting a resource from the comparison viewer(Dev-1123) ([#793](https://www.github.com/dasch-swiss/dsp-app/issues/793)) ([f690a37](https://www.github.com/dasch-swiss/dsp-app/commit/f690a37e35abc13792de1bd4121c29f332ef756d))


### Enhancements

* **archive:** new archive representation view (DEV-1084) ([#785](https://www.github.com/dasch-swiss/dsp-app/issues/785)) ([db40310](https://www.github.com/dasch-swiss/dsp-app/commit/db40310092f5dd55f0531444703d6fdd9ae4f9af))
* **audio:** Make changes to audio component (DEV-1148) ([#796](https://www.github.com/dasch-swiss/dsp-app/issues/796)) ([0cabfe3](https://www.github.com/dasch-swiss/dsp-app/commit/0cabfe32cdda3a7c528d9742dcac66637187258d))
* **document:** changes to pdf viewer (DEV-1149) ([#789](https://www.github.com/dasch-swiss/dsp-app/issues/789)) ([d39ed14](https://www.github.com/dasch-swiss/dsp-app/commit/d39ed1471fc9b513e98e2a8ce5578d258f213fe4))
* **document:** make changes to text component (DEV-1147) ([#791](https://www.github.com/dasch-swiss/dsp-app/issues/791)) ([e8adde9](https://www.github.com/dasch-swiss/dsp-app/commit/e8adde9e25f0e578eace12cb25115d7830b6b86b))
* **projects:** changes to nav bar (DEV-1101) ([#790](https://www.github.com/dasch-swiss/dsp-app/issues/790)) ([d9570b9](https://www.github.com/dasch-swiss/dsp-app/commit/d9570b96e4230fb6b114c040260253e6fc812758))
* **still-image:** new still-image viewer (DEV-1150) ([#792](https://www.github.com/dasch-swiss/dsp-app/issues/792)) ([2eccd8a](https://www.github.com/dasch-swiss/dsp-app/commit/2eccd8a6afc5bb78e6a9fd8cf4bd3e718cb4c78a))


### Maintenance

* **file-representations:** adjust styling of file representation components ([#797](https://www.github.com/dasch-swiss/dsp-app/issues/797)) ([18aa134](https://www.github.com/dasch-swiss/dsp-app/commit/18aa134a6fe6e854f7695e176c2748560f2b53ed))

### [10.4.3](https://www.github.com/dasch-swiss/dsp-app/compare/v10.4.2...v10.4.3) (2022-07-29)


### Bug Fixes

* **property-form:** only send API request to change the guiElement for TextValue object types ([#783](https://www.github.com/dasch-swiss/dsp-app/issues/783)) ([109ca05](https://www.github.com/dasch-swiss/dsp-app/commit/109ca05717962c792214991fe791eb0462ddaac8))

### [10.4.2](https://www.github.com/dasch-swiss/dsp-app/compare/v10.4.1...v10.4.2) (2022-07-28)


### Bug Fixes

* package.json & package-lock.json to reduce vulnerabilities ([#775](https://www.github.com/dasch-swiss/dsp-app/issues/775)) ([064a7dc](https://www.github.com/dasch-swiss/dsp-app/commit/064a7dc6e634ea17d5e7a129d5f9b12d6a3437ac))


### Maintenance

* **deps:** bump moment from 2.29.2 to 2.29.4 ([#774](https://www.github.com/dasch-swiss/dsp-app/issues/774)) ([2831255](https://www.github.com/dasch-swiss/dsp-app/commit/2831255128071a8883a077944d95adaa67e8ea3e))
* **login-form:** don't redirect user if they are a member of only one project AND they are a sysAdmin ([#782](https://www.github.com/dasch-swiss/dsp-app/issues/782)) ([1a103ba](https://www.github.com/dasch-swiss/dsp-app/commit/1a103ba8273ada9e913c7a1a541d446b9c74121a))

### [10.4.1](https://www.github.com/dasch-swiss/dsp-app/compare/v10.4.0...v10.4.1) (2022-07-28)


### Maintenance

* **routing:** home button should direct to overview page (DEV-1152) ([#779](https://www.github.com/dasch-swiss/dsp-app/issues/779)) ([d3011ae](https://www.github.com/dasch-swiss/dsp-app/commit/d3011ae166fc9ce1f1212314034c48fc0869dd58))

## [10.4.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.3.3...v10.4.0) (2022-07-27)


### Enhancements

* **overview:** add overview and project tile components (DEV-984) ([#777](https://www.github.com/dasch-swiss/dsp-app/issues/777)) ([a64359b](https://www.github.com/dasch-swiss/dsp-app/commit/a64359b33f7c5e73efb2c3e602ebeb3ade8cc02e))

### [10.3.3](https://www.github.com/dasch-swiss/dsp-app/compare/v10.3.2...v10.3.3) (2022-07-19)


### Documentation

* Update the user guide (DEV-1049) ([#769](https://www.github.com/dasch-swiss/dsp-app/issues/769)) ([12d0edc](https://www.github.com/dasch-swiss/dsp-app/commit/12d0edce949976b223cee5dd9c9346fc3a929857))

### [10.3.2](https://www.github.com/dasch-swiss/dsp-app/compare/v10.3.1...v10.3.2) (2022-06-30)


### Bug Fixes

* **date-value-handler:** add some null checks to ensure component has everything it needs before trying to use a property ([#771](https://www.github.com/dasch-swiss/dsp-app/issues/771)) ([4076f3e](https://www.github.com/dasch-swiss/dsp-app/commit/4076f3e94a94b10467817ce6e17aab8ef0e774b9))


### Maintenance

* **deps:** bump version of js-lib ([#773](https://www.github.com/dasch-swiss/dsp-app/issues/773)) ([9a5252d](https://www.github.com/dasch-swiss/dsp-app/commit/9a5252d071f5a8ff4b02e207a4ffdc3088c4a032))

### [10.3.1](https://www.github.com/dasch-swiss/dsp-app/compare/v10.3.0...v10.3.1) (2022-06-23)


### Bug Fixes

* **link-value:** add onto iri to api request ([#770](https://www.github.com/dasch-swiss/dsp-app/issues/770)) ([d16e5b5](https://www.github.com/dasch-swiss/dsp-app/commit/d16e5b5032268dc99c6f46e55de10ed10127c530))
* update broken links of the main README file ([#767](https://www.github.com/dasch-swiss/dsp-app/issues/767)) ([a3408f6](https://www.github.com/dasch-swiss/dsp-app/commit/a3408f60fb7b4c4a17d24e6b73b34b1693f38595))

## [10.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.2.0...v10.3.0) (2022-06-16)


### Bug Fixes

* **docs:** resolve dead links to documentation ([#764](https://www.github.com/dasch-swiss/dsp-app/issues/764)) ([9c83b7e](https://www.github.com/dasch-swiss/dsp-app/commit/9c83b7ef80c08de2e28fc9a79920618249b9ac05))
* **link-value:** loop through all ontologies of a project to create list of resource classes ([#766](https://www.github.com/dasch-swiss/dsp-app/issues/766)) ([7c824bf](https://www.github.com/dasch-swiss/dsp-app/commit/7c824bf84775c3dc7db98c55cecf61491aab7635))


### Maintenance

* change codeowner before I leave ([#762](https://www.github.com/dasch-swiss/dsp-app/issues/762)) ([5884f51](https://www.github.com/dasch-swiss/dsp-app/commit/5884f51502a382979504f391498459247842b715))
* **link-value:** recursively loop through all of a superclass's subclasses ([#763](https://www.github.com/dasch-swiss/dsp-app/issues/763)) ([5efed72](https://www.github.com/dasch-swiss/dsp-app/commit/5efed7213f8c2746924e21430dc6113d06bbc907))


### Enhancements

* **project:** proof of new project workflow concept (DEV-1001) ([#765](https://www.github.com/dasch-swiss/dsp-app/issues/765)) ([fb29253](https://www.github.com/dasch-swiss/dsp-app/commit/fb29253f1ab9cbdd0f18cbca703d10db0ee3427f))
* **project:** proof of new project workflow concept (DEV-985) ([#760](https://www.github.com/dasch-swiss/dsp-app/issues/760)) ([2391f2a](https://www.github.com/dasch-swiss/dsp-app/commit/2391f2a107ce3c760167f21f786f9369501a9535))
* **resource:** create new resource instance directly from ontology's class (DEV-959) ([#755](https://www.github.com/dasch-swiss/dsp-app/issues/755)) ([5f30719](https://www.github.com/dasch-swiss/dsp-app/commit/5f30719e0a1a6fd77f228aa43d03a3d26450fa9e))

## [10.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.1.0...v10.2.0) (2022-06-02)


### Bug Fixes

* **ontology:** check if value exists without refreshing the page (DEV-923) ([#756](https://www.github.com/dasch-swiss/dsp-app/issues/756)) ([3c2409a](https://www.github.com/dasch-swiss/dsp-app/commit/3c2409a4e5cf985d00b6be91ccc2d9ce728b2581))
* **user:** bring back password field and resolve loading issue (DEV-967) ([#753](https://www.github.com/dasch-swiss/dsp-app/issues/753)) ([694cb06](https://www.github.com/dasch-swiss/dsp-app/commit/694cb0626a5a5166656414a30f39dac9dfd6ee25))


### Maintenance

* **form:** replace matAutosize by cdkAutosize (DEV-968) ([#754](https://www.github.com/dasch-swiss/dsp-app/issues/754)) ([449493b](https://www.github.com/dasch-swiss/dsp-app/commit/449493bbdcad316e0c86390ee3ea46d593dd257f))


### Enhancements

* **list:** add support for deleting child node comments (DEV-965) ([#758](https://www.github.com/dasch-swiss/dsp-app/issues/758)) ([50c2d17](https://www.github.com/dasch-swiss/dsp-app/commit/50c2d17b5ec4c2546c1063a4488ec50b7dc6d36d))
* **text-file:** add support for text file representations (DEV-920) ([#751](https://www.github.com/dasch-swiss/dsp-app/issues/751)) ([84975d7](https://www.github.com/dasch-swiss/dsp-app/commit/84975d7a2b7b6ae3b547da9d0780bc58f4979e50))
* **value:** improve list value (DEV-951) ([#757](https://www.github.com/dasch-swiss/dsp-app/issues/757)) ([4d9b747](https://www.github.com/dasch-swiss/dsp-app/commit/4d9b74727f8b6eac8be9170b3cc2fcbef30685b0))

## [10.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v10.0.0...v10.1.0) (2022-05-23)


### Bug Fixes

* **representation:** resolve timeline issue when resizing window (DEV-819) ([#741](https://www.github.com/dasch-swiss/dsp-app/issues/741)) ([da985fc](https://www.github.com/dasch-swiss/dsp-app/commit/da985fc6b9a3ff81ce34babaaf1c60afaeb5ff53))


### Maintenance

* **classes:** sort resource classes by label (DEV-952) ([#748](https://www.github.com/dasch-swiss/dsp-app/issues/748)) ([e060cce](https://www.github.com/dasch-swiss/dsp-app/commit/e060cce97e6931c69c625273863042ed5e1626a4))
* **resource:** display incoming links the same way as prop values (DEV-567) ([#747](https://www.github.com/dasch-swiss/dsp-app/issues/747)) ([7d2f6f3](https://www.github.com/dasch-swiss/dsp-app/commit/7d2f6f3157308ebb2feb222d73899b2026bf3da4))


### Enhancements

* **resource:** open annotation (region) the correct way (DEV-785) ([#749](https://www.github.com/dasch-swiss/dsp-app/issues/749)) ([3983f9b](https://www.github.com/dasch-swiss/dsp-app/commit/3983f9b5cdef2ce3f262c1e3c77c7f957d26ada0))
* **resource:** open resource instances from ontology class (DEV-950) ([#746](https://www.github.com/dasch-swiss/dsp-app/issues/746)) ([e937b5f](https://www.github.com/dasch-swiss/dsp-app/commit/e937b5f04377a175c50380706086269e229bae73))

## [10.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.8.1...v10.0.0) (2022-05-18)


### ⚠ BREAKING CHANGES

* **representation:** new navigation in still-image viewer (DEV-895) (#742)

### Bug Fixes

* **error:** resolve error handler issues (DEV-938) ([#744](https://www.github.com/dasch-swiss/dsp-app/issues/744)) ([ceebf7b](https://www.github.com/dasch-swiss/dsp-app/commit/ceebf7bab1ac2e825ae01207441a9b56fe05a306))
* **ontology:** unsupported property type was displayed wrong (DEV-936) ([#740](https://www.github.com/dasch-swiss/dsp-app/issues/740)) ([87124e9](https://www.github.com/dasch-swiss/dsp-app/commit/87124e9be7e53a6d4d4e831dfdf339dd9e88fce2))


### Maintenance

* **message:** use only one static error component (DEV-900) ([#727](https://www.github.com/dasch-swiss/dsp-app/issues/727)) ([404f1f6](https://www.github.com/dasch-swiss/dsp-app/commit/404f1f6da03e1de695bbe8a06db9e555eb0d5a92))
* **project:** resolve issues in lists and with status 204 ([#738](https://www.github.com/dasch-swiss/dsp-app/issues/738)) ([52f904b](https://www.github.com/dasch-swiss/dsp-app/commit/52f904b953f4e6cf603d72a3d1378221edc8c532))


### Enhancements

* **error:** add file representation error message (DEV-791) ([#729](https://www.github.com/dasch-swiss/dsp-app/issues/729)) ([462771e](https://www.github.com/dasch-swiss/dsp-app/commit/462771e9b5916cb0233b34f72dd19fcea32b24db))
* **error:** handle 504 timeout error with snackbar (DEV-751) ([#739](https://www.github.com/dasch-swiss/dsp-app/issues/739)) ([8f6c409](https://www.github.com/dasch-swiss/dsp-app/commit/8f6c4092f12e53e6a831968b1fd451c0bec30d9b))
* **hint:** display hint about fulltext search (DEV-901) ([#734](https://www.github.com/dasch-swiss/dsp-app/issues/734)) ([f54dafc](https://www.github.com/dasch-swiss/dsp-app/commit/f54dafc4498a3bec43049a32bd9d91cc2bce6572))
* **link-value:** UI now shows that there are no search results ([#736](https://www.github.com/dasch-swiss/dsp-app/issues/736)) ([88b81bf](https://www.github.com/dasch-swiss/dsp-app/commit/88b81bf39ee192bf8738824147a241022ef68365))
* **ontology:** select link class from all ontologies (DEV-688) ([#737](https://www.github.com/dasch-swiss/dsp-app/issues/737)) ([8dcdd8f](https://www.github.com/dasch-swiss/dsp-app/commit/8dcdd8f7b15bf918777da3f1b046da2c4031053c))
* **representation:** new navigation in still-image viewer (DEV-895) ([#742](https://www.github.com/dasch-swiss/dsp-app/issues/742)) ([dbc75ff](https://www.github.com/dasch-swiss/dsp-app/commit/dbc75ff5283ef995d4d9757e12c9391d17b7c493))

### [9.8.1](https://www.github.com/dasch-swiss/dsp-app/compare/v9.8.0...v9.8.1) (2022-05-09)


### Bug Fixes

* **representation:** disable progress indicator correctly (DEV-905) ([#730](https://www.github.com/dasch-swiss/dsp-app/issues/730)) ([92efbeb](https://www.github.com/dasch-swiss/dsp-app/commit/92efbeb94ebe542b031a23abc17b158366957796))

## [9.8.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.7.0...v9.8.0) (2022-05-05)


### Bug Fixes

* **ontology-editor:** bring back the gui-attr for pulldown (DEV-856) ([#719](https://www.github.com/dasch-swiss/dsp-app/issues/719)) ([0c2a43d](https://www.github.com/dasch-swiss/dsp-app/commit/0c2a43d7b9420a7c9327d0975eef2b100fc97d8e))
* **resource:** show progress indicator until whole resource is loaded (DEV-638) ([#725](https://www.github.com/dasch-swiss/dsp-app/issues/725)) ([946af20](https://www.github.com/dasch-swiss/dsp-app/commit/946af2059f38ca3decec616b81ee59509384cff2))


### Maintenance

* clean up jsDocs and delete deprecated methods (DEV-741) ([#722](https://www.github.com/dasch-swiss/dsp-app/issues/722)) ([8457119](https://www.github.com/dasch-swiss/dsp-app/commit/84571196dfe22af624b315aae9c47cbcaf335aeb))
* **ontology:** crop loooong ontology labels (DEV-493) ([#723](https://www.github.com/dasch-swiss/dsp-app/issues/723)) ([1b7384f](https://www.github.com/dasch-swiss/dsp-app/commit/1b7384fb5ca2c47cd68ff058877c9427484d74e9))


### Enhancements

* **ontology:** add properties to a class from other ontologies (DEV-689 / DEV-880) ([#721](https://www.github.com/dasch-swiss/dsp-app/issues/721)) ([b90fc70](https://www.github.com/dasch-swiss/dsp-app/commit/b90fc70912b6d5e1f10a00f0b01ea61567128bd6))

## [9.7.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.6.0...v9.7.0) (2022-04-22)


### Bug Fixes

* package.json & package-lock.json to reduce vulnerabilities ([#714](https://www.github.com/dasch-swiss/dsp-app/issues/714)) ([0e90296](https://www.github.com/dasch-swiss/dsp-app/commit/0e90296404880e9b774f4bd02582ebfaad5d0560))
* **text-value-as-string:** links in text values (DEV-797) ([#718](https://www.github.com/dasch-swiss/dsp-app/issues/718)) ([af3cdc2](https://www.github.com/dasch-swiss/dsp-app/commit/af3cdc26015483b164c053b45edf31c7f6aedbf5))


### Maintenance

* **deps:** bump async from 2.6.3 to 2.6.4 ([#716](https://www.github.com/dasch-swiss/dsp-app/issues/716)) ([c77c208](https://www.github.com/dasch-swiss/dsp-app/commit/c77c2087a337005710b6ae97e024997b5290328f))


### Enhancements

* **representation:** implement video player incl. preview (DEV-701) ([#698](https://www.github.com/dasch-swiss/dsp-app/issues/698)) ([86fc2a7](https://www.github.com/dasch-swiss/dsp-app/commit/86fc2a7d58e9d3227e3e94b01f14f469d45829b3))

## [9.6.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.5.0...v9.6.0) (2022-04-13)


### Bug Fixes

* **create-link-value:** bring back functionality to create a new link resource instance when adding a new value to a linked resource class property ([#709](https://www.github.com/dasch-swiss/dsp-app/issues/709)) ([c6fe803](https://www.github.com/dasch-swiss/dsp-app/commit/c6fe8031f138cc9b87bd0938eb9db1c0848d3cc6))
* **link-value:** re-validate form when cancel button is clicked ([#711](https://www.github.com/dasch-swiss/dsp-app/issues/711)) ([7768fb9](https://www.github.com/dasch-swiss/dsp-app/commit/7768fb9dc05847d8109e1073357d34e9bc356bb5))
* **ontology:** display all classes in a property (DEV-564) ([#701](https://www.github.com/dasch-swiss/dsp-app/issues/701)) ([f90aedc](https://www.github.com/dasch-swiss/dsp-app/commit/f90aedcaf55ce9d0acc57272441a73b9dc32b99b))
* package.json & package-lock.json to reduce vulnerabilities ([#704](https://www.github.com/dasch-swiss/dsp-app/issues/704)) ([5d4bb7c](https://www.github.com/dasch-swiss/dsp-app/commit/5d4bb7cce7f854eed20ae1f50bc6ba36d1154bf2))
* **region:** highlight info of clicked region (DEV-724) ([#703](https://www.github.com/dasch-swiss/dsp-app/issues/703)) ([2d98369](https://www.github.com/dasch-swiss/dsp-app/commit/2d983696a754871f298e724a45a8ef412f7bd025))
* **resource-instance-form:** disable "next" button when form is not valid (DEV-803) ([#713](https://www.github.com/dasch-swiss/dsp-app/issues/713)) ([124b953](https://www.github.com/dasch-swiss/dsp-app/commit/124b953e2160e0d017c2deeaf5489f6fdba881c8))


### Enhancements

* **link-value:** add progress indicator (DEV-605) ([#708](https://www.github.com/dasch-swiss/dsp-app/issues/708)) ([5efd981](https://www.github.com/dasch-swiss/dsp-app/commit/5efd9816c7623014ef5460b16e6016ef4c806208))
* **link-value:** enter newly created value automatically ([#710](https://www.github.com/dasch-swiss/dsp-app/issues/710)) ([5ccd18d](https://www.github.com/dasch-swiss/dsp-app/commit/5ccd18d17e33d3b89f38365d5d9f4add7e25dede))
* **resource:** upload video (DEV-204) ([#577](https://www.github.com/dasch-swiss/dsp-app/issues/577)) ([29201d4](https://www.github.com/dasch-swiss/dsp-app/commit/29201d40b224d4bbf72f0ffdb1874f6ee94c429a))


### Maintenance

* **gh-ci:** add style to the release notes ([#706](https://www.github.com/dasch-swiss/dsp-app/issues/706)) ([8e9e143](https://www.github.com/dasch-swiss/dsp-app/commit/8e9e143ca56a16d332a78f8bf4692a319264bc1a))
* **help:** update support links (DEV-779) ([#700](https://www.github.com/dasch-swiss/dsp-app/issues/700)) ([d97113f](https://www.github.com/dasch-swiss/dsp-app/commit/d97113feecae60d61a2aa72893401bc6e263462e))
* **resource:** display class label of incoming link (DEV-568) ([#702](https://www.github.com/dasch-swiss/dsp-app/issues/702)) ([aad1c5a](https://www.github.com/dasch-swiss/dsp-app/commit/aad1c5a0ba1859d1ccf82cb808b4fcf80792cc33))
* use constants from js-lib directly (DEV-799) ([#712](https://www.github.com/dasch-swiss/dsp-app/issues/712)) ([374b5a8](https://www.github.com/dasch-swiss/dsp-app/commit/374b5a80cfadf85b6a818c72e46f6bc7ae3a8425))

## [9.5.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.4.0...v9.5.0) (2022-04-04)


### Bug Fixes

* **mkdocs:** update version of mkdocs ([#696](https://www.github.com/dasch-swiss/dsp-app/issues/696)) ([e154fa3](https://www.github.com/dasch-swiss/dsp-app/commit/e154fa33d6e83cd8e6be1eb8e031e759f0e8daf4))


### Enhancements

* **replace-file:** Replace Uploaded Files (DEV-684) ([#695](https://www.github.com/dasch-swiss/dsp-app/issues/695)) ([df9de8c](https://www.github.com/dasch-swiss/dsp-app/commit/df9de8c5781e11fb2d8dfbcbcd011cbc7bbd4bc5))

## [9.4.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.3.0...v9.4.0) (2022-03-23)


### Bug Fixes

* **help:** refactor version number and fix dead link (DEV-678) ([#693](https://www.github.com/dasch-swiss/dsp-app/issues/693)) ([e255ac9](https://www.github.com/dasch-swiss/dsp-app/commit/e255ac93eb2e47e784f12fa21d858030f08d4355))


### Enhancements

* **resource-instance:** add subclass creation support (DEV-553) ([#686](https://www.github.com/dasch-swiss/dsp-app/issues/686)) ([d0a260d](https://www.github.com/dasch-swiss/dsp-app/commit/d0a260dabd086996b0fd24f9ed7f20be88224ad1))
* **still-image:** IIIF URL copy button (DEV-524) ([#690](https://www.github.com/dasch-swiss/dsp-app/issues/690)) ([b0d72a6](https://www.github.com/dasch-swiss/dsp-app/commit/b0d72a646efb53d00a1616beb90d5ac452284ffa))
* **still-image:** new draw region icon (DEV-569) ([#689](https://www.github.com/dasch-swiss/dsp-app/issues/689)) ([bee5caf](https://www.github.com/dasch-swiss/dsp-app/commit/bee5cafffabd94d9c2ee777eed806b5fa910ade6))


### Maintenance

* clean up code, tests and packages ([#694](https://www.github.com/dasch-swiss/dsp-app/issues/694)) ([1ad0879](https://www.github.com/dasch-swiss/dsp-app/commit/1ad08792a1607b9898396b6d493c6559f2c8ee10))
* **deps:** bump node-forge from 1.2.1 to 1.3.0 ([#692](https://www.github.com/dasch-swiss/dsp-app/issues/692)) ([cf58030](https://www.github.com/dasch-swiss/dsp-app/commit/cf5803018af9716c0ebc8d83d8fc76eb186a4c08))

## [9.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.2.1...v9.3.0) (2022-03-21)


### Bug Fixes

* **error:** display 500 server error when the api is not healthy (DEV-475) ([#673](https://www.github.com/dasch-swiss/dsp-app/issues/673)) ([b374a3b](https://www.github.com/dasch-swiss/dsp-app/commit/b374a3be3cb75c55f83e5141763cf66012a43b39))
* **gravsearch:** cleanse gravsearch date query ([#681](https://www.github.com/dasch-swiss/dsp-app/issues/681)) ([a0f34ce](https://www.github.com/dasch-swiss/dsp-app/commit/a0f34ce12ae0098a3b24e8e78e9d01ec98511a06))
* **gravsearch:** fix list value restriction (DEV-486) ([#682](https://www.github.com/dasch-swiss/dsp-app/issues/682)) ([1eccfc0](https://www.github.com/dasch-swiss/dsp-app/commit/1eccfc09af6db875564f500f8f8d4c0f3cd96c43))
* **permission-info:** close permission info on scrolling (DEV-552) ([#671](https://www.github.com/dasch-swiss/dsp-app/issues/671)) ([8ac1d25](https://www.github.com/dasch-swiss/dsp-app/commit/8ac1d2555d4e5d742375c45d0823f981b99dbaff))
* **value:** do not use linkify in text value as html (DEV-563) ([#683](https://www.github.com/dasch-swiss/dsp-app/issues/683)) ([3b159b5](https://www.github.com/dasch-swiss/dsp-app/commit/3b159b5ff9189c002502b24db589f9ad51e506d7))


### Enhancements

* **advanced-search:** support subclasses in cross-resource query ([#685](https://www.github.com/dasch-swiss/dsp-app/issues/685)) ([fde5d99](https://www.github.com/dasch-swiss/dsp-app/commit/fde5d995eb02ef9b1bf56f386cb64c51785619d6))
* **archive-value:** Download archive files with original filename (DEV-295) ([#677](https://www.github.com/dasch-swiss/dsp-app/issues/677)) ([a87dfae](https://www.github.com/dasch-swiss/dsp-app/commit/a87dfae3b0f427ed58442221c724e3daab83820d))
* **ontology:** adjust tooltip text when property is inherited (DEV-323) ([#674](https://www.github.com/dasch-swiss/dsp-app/issues/674)) ([d3a1e49](https://www.github.com/dasch-swiss/dsp-app/commit/d3a1e494e928d593f1d22df982456a04069e7325))


### Maintenance

* **deps-dev:** bump karma from 6.3.14 to 6.3.16 ([#678](https://www.github.com/dasch-swiss/dsp-app/issues/678)) ([df0ef65](https://www.github.com/dasch-swiss/dsp-app/commit/df0ef65adae88784d127dc02eac93c1d4a6ca756))
* **deps:** bump angular to version 13 (DEV-631) ([#679](https://www.github.com/dasch-swiss/dsp-app/issues/679)) ([a7d2098](https://www.github.com/dasch-swiss/dsp-app/commit/a7d2098b2577cebff8974a12168f87bc8c14a315))
* **deps:** bump js-lib to latest (DEV-669) ([#687](https://www.github.com/dasch-swiss/dsp-app/issues/687)) ([b4836b8](https://www.github.com/dasch-swiss/dsp-app/commit/b4836b856db2e0b4bd99d1c913e966820f226310))
* **deps:** bump url-parse from 1.5.7 to 1.5.10 ([#676](https://www.github.com/dasch-swiss/dsp-app/issues/676)) ([150e8ae](https://www.github.com/dasch-swiss/dsp-app/commit/150e8aeead118a196d5209f32d7d0ce27df8ca85))
* **dockerfile:** add dependabot config to keep base image up-to-date (INFRA-13) ([#670](https://www.github.com/dasch-swiss/dsp-app/issues/670)) ([485a57e](https://www.github.com/dasch-swiss/dsp-app/commit/485a57eda564a92bbdf5927e3752e18d86a59ee0))
* **error:** use error handler everywhere (DEV-475) ([#688](https://www.github.com/dasch-swiss/dsp-app/issues/688)) ([eabfa64](https://www.github.com/dasch-swiss/dsp-app/commit/eabfa64dae4a7d7280ff176561ee86ac0adf914b))
* **value:** remove old date value components (DEV-633) ([#684](https://www.github.com/dasch-swiss/dsp-app/issues/684)) ([76233ea](https://www.github.com/dasch-swiss/dsp-app/commit/76233ea58367001fde548b8a97417dc9a7b4e23e))

### [9.2.1](https://www.github.com/dasch-swiss/dsp-app/compare/v9.2.0...v9.2.1) (2022-02-21)


### Bug Fixes

* **permission-info:** better permission string handling (DEV-537) ([#667](https://www.github.com/dasch-swiss/dsp-app/issues/667)) ([8be1efe](https://www.github.com/dasch-swiss/dsp-app/commit/8be1efe7427cac81309b895c3d56cd1bc0b047b1))
* **resource:** resource viewer is broken if fileRepresentation has restricted view (DEV-455) ([#666](https://www.github.com/dasch-swiss/dsp-app/issues/666)) ([6a360ac](https://www.github.com/dasch-swiss/dsp-app/commit/6a360acd50cdceff5a75dceea116839a3648b1f0))
* **still-image:** fix image displayed as black square (DEV-525) ([#668](https://www.github.com/dasch-swiss/dsp-app/issues/668)) ([33833f6](https://www.github.com/dasch-swiss/dsp-app/commit/33833f6d8efe06335a755547cfba2d505683799b))


### Maintenance

* **deps:** bump url-parse from 1.5.4 to 1.5.7 ([#664](https://www.github.com/dasch-swiss/dsp-app/issues/664)) ([54a348f](https://www.github.com/dasch-swiss/dsp-app/commit/54a348f4e86f64c86579d84ef79ca86a4bb8d3de))
* **rollbar:** add environment to the config ([#669](https://www.github.com/dasch-swiss/dsp-app/issues/669)) ([8a587b9](https://www.github.com/dasch-swiss/dsp-app/commit/8a587b9b91a32727cd05db980a42b55d09e10722))

## [9.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.1.0...v9.2.0) (2022-02-17)


### Bug Fixes

* **ontology-editor:** display sub-properties the correct way (DEV-530) ([#661](https://www.github.com/dasch-swiss/dsp-app/issues/661)) ([a2cf6e0](https://www.github.com/dasch-swiss/dsp-app/commit/a2cf6e074698553aab51667461345e04a3b7928b))


### Enhancements

* **resource:** display permissions (DEV-454) ([#660](https://www.github.com/dasch-swiss/dsp-app/issues/660)) ([13a3a49](https://www.github.com/dasch-swiss/dsp-app/commit/13a3a49574a5d2b73d8427606b724eec5eaabc8b))

## [9.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v9.0.1...v9.1.0) (2022-02-15)


### Enhancements

* **add-link-resource-button:** Add Link Resource Button (DEV-404) ([#645](https://www.github.com/dasch-swiss/dsp-app/issues/645)) ([f762c3c](https://www.github.com/dasch-swiss/dsp-app/commit/f762c3ce8c06bb09d644474d01cc8548197aa2d3))


### Maintenance

* **deps-dev:** bump karma from 6.3.13 to 6.3.14 ([#653](https://www.github.com/dasch-swiss/dsp-app/issues/653)) ([1794e47](https://www.github.com/dasch-swiss/dsp-app/commit/1794e47406114e054c5393effe940d0db4b43add))
* **deps:** bump follow-redirects from 1.14.7 to 1.14.8 ([#656](https://www.github.com/dasch-swiss/dsp-app/issues/656)) ([8554764](https://www.github.com/dasch-swiss/dsp-app/commit/8554764b3562868c6fcee9462e89325e3fd5c2c6))
* **google fonts:** switches back to self hosting google fonts ([#654](https://www.github.com/dasch-swiss/dsp-app/issues/654)) ([938721b](https://www.github.com/dasch-swiss/dsp-app/commit/938721b9ae9e28f08c7b0af7742c44a1ed843799))
* **open-sea-dragon:** updates package to v3.0.0 ([#658](https://www.github.com/dasch-swiss/dsp-app/issues/658)) ([42bffa6](https://www.github.com/dasch-swiss/dsp-app/commit/42bffa6fa542babc06a1086324eae10931a9de78))

### [9.0.1](https://www.github.com/dasch-swiss/dsp-app/compare/v9.0.0...v9.0.1) (2022-02-09)


### Bug Fixes

* **main:** bug fix in configuration file in case of prod mode (DEV-491) ([#651](https://www.github.com/dasch-swiss/dsp-app/issues/651)) ([a6c9e87](https://www.github.com/dasch-swiss/dsp-app/commit/a6c9e87d74d47f00450f1cb64d6f533d7191496d))

## [9.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.5.0...v9.0.0) (2022-02-02)


### ⚠ BREAKING CHANGES

* display dsp release number (DEV-420) (#644)

### Bug Fixes

* **ontology:** support subproperty in ontology editor (DEV-332) ([#643](https://www.github.com/dasch-swiss/dsp-app/issues/643)) ([c838043](https://www.github.com/dasch-swiss/dsp-app/commit/c838043b273739ed444d77b42bc9a919a94078a7))


### Enhancements

* display dsp release number (DEV-420) ([#644](https://www.github.com/dasch-swiss/dsp-app/issues/644)) ([b6c9f1c](https://www.github.com/dasch-swiss/dsp-app/commit/b6c9f1c12c62e2610811f96f890032ba6ce18080))


### Maintenance

* **deps:** bump log4js from 6.3.0 to 6.4.1 ([#648](https://www.github.com/dasch-swiss/dsp-app/issues/648)) ([dd2eebe](https://www.github.com/dasch-swiss/dsp-app/commit/dd2eebe3eb3c6aba1a456ebfaa1548097e90d667))
* **deps:** bump nanoid from 3.1.30 to 3.2.0 ([#647](https://www.github.com/dasch-swiss/dsp-app/issues/647)) ([13c6f2a](https://www.github.com/dasch-swiss/dsp-app/commit/13c6f2a0898359bd68dac2cd24901454c754a7d8))
* **deps:** update packages ([#650](https://www.github.com/dasch-swiss/dsp-app/issues/650)) ([cc60b0b](https://www.github.com/dasch-swiss/dsp-app/commit/cc60b0b374aa608b15605d07a5bf84e636112d58))

## [8.5.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.4.0...v8.5.0) (2022-01-19)


### Bug Fixes

* **project:** better project form validation (DEV-336) ([#641](https://www.github.com/dasch-swiss/dsp-app/issues/641)) ([a7563a3](https://www.github.com/dasch-swiss/dsp-app/commit/a7563a3d1cc629c7144c3fe35d1d3812a72f9c06))


### Maintenance

* **angular:** optimize ng s in dev mode ([#640](https://www.github.com/dasch-swiss/dsp-app/issues/640)) ([9812b9c](https://www.github.com/dasch-swiss/dsp-app/commit/9812b9ca71d95744bb90335eff6f4bf9a3351280))
* **deps:** fix security vulnerability ([#638](https://www.github.com/dasch-swiss/dsp-app/issues/638)) ([f19434e](https://www.github.com/dasch-swiss/dsp-app/commit/f19434e74570aa62b6fa9ee73436f47d88a27182))


### Enhancements

* **ontology:** support partOf value to create book res class (DEV-180) ([#634](https://www.github.com/dasch-swiss/dsp-app/issues/634)) ([3051a67](https://www.github.com/dasch-swiss/dsp-app/commit/3051a6737b97c84af6b194bf4303d680455f64c6))

## [8.4.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.3.3...v8.4.0) (2022-01-17)


### Bug Fixes

* **advanced search:** update comparison operators in case of rich text (DEV-326) ([#633](https://www.github.com/dasch-swiss/dsp-app/issues/633)) ([cd01d87](https://www.github.com/dasch-swiss/dsp-app/commit/cd01d875217116a20c198e73f41c4a1a6bf114ec))
* **archive representation:** a resource with an archive representation now loads correctly again ([#630](https://www.github.com/dasch-swiss/dsp-app/issues/630)) ([299ecf9](https://www.github.com/dasch-swiss/dsp-app/commit/299ecf97c684f5ce74f7a477ef507b33c8624cac))
* **date-value:** do not submit in case of period button (DEV-373) ([#635](https://www.github.com/dasch-swiss/dsp-app/issues/635)) ([d7ac1b6](https://www.github.com/dasch-swiss/dsp-app/commit/d7ac1b6c261b2a0cebb4a86174f7692559e6e5f1))


### Maintenance

* clean up after bump dsp-js ([#628](https://www.github.com/dasch-swiss/dsp-app/issues/628)) ([374fc78](https://www.github.com/dasch-swiss/dsp-app/commit/374fc789507d9f3896356a5e70fe78b174809410))
* **ontology:** clean up unused code (DEV-304) ([#629](https://www.github.com/dasch-swiss/dsp-app/issues/629)) ([3d029a1](https://www.github.com/dasch-swiss/dsp-app/commit/3d029a1e57179c6b0797a26767443c51ffdec6cb))


### Enhancements

* **resource:** display deleted resource (DEV-299) ([#632](https://www.github.com/dasch-swiss/dsp-app/issues/632)) ([2c5fd80](https://www.github.com/dasch-swiss/dsp-app/commit/2c5fd8064f79d5da202b1274813acbebe16020ea))

### [8.3.3](https://www.github.com/dasch-swiss/dsp-app/compare/v8.3.2...v8.3.3) (2022-01-04)


### Bug Fixes

* **resource:** bug fix in pdf viewer (DEV-338) ([#626](https://www.github.com/dasch-swiss/dsp-app/issues/626)) ([4b5d5d5](https://www.github.com/dasch-swiss/dsp-app/commit/4b5d5d5992cb5c3f9bd75a358f16f2aca2efefb3))

### [8.3.2](https://www.github.com/dasch-swiss/dsp-app/compare/v8.3.1...v8.3.2) (2021-12-16)


### Bug Fixes

* **authentication:** set active datadog rum user (DEV-325) ([#624](https://www.github.com/dasch-swiss/dsp-app/issues/624)) ([69308e0](https://www.github.com/dasch-swiss/dsp-app/commit/69308e08010cceba80c40fe5a568b417f5326bb3))

### [8.3.1](https://www.github.com/dasch-swiss/dsp-app/compare/v8.3.0...v8.3.1) (2021-12-15)


### Bug Fixes

* **upload:** fix thumbnail preview (DEV-268) ([#619](https://www.github.com/dasch-swiss/dsp-app/issues/619)) ([7cb8505](https://www.github.com/dasch-swiss/dsp-app/commit/7cb8505dd6886c22996bf6d2121e5eedae51f980))


### Maintenance

* **authentication:** new login / logout structure (DEV-325) ([#622](https://www.github.com/dasch-swiss/dsp-app/issues/622)) ([e8bec98](https://www.github.com/dasch-swiss/dsp-app/commit/e8bec983f1681a0d107106682114ac01b32a7301))
* **fonts:** delete fonts and icons (DEV-327) ([#623](https://www.github.com/dasch-swiss/dsp-app/issues/623)) ([08e088b](https://www.github.com/dasch-swiss/dsp-app/commit/08e088b77a99904e3b5fae08f0a28bf64274246b))
* **google fonts:** switch to using fonts hosted by google ([#620](https://www.github.com/dasch-swiss/dsp-app/issues/620)) ([daa4167](https://www.github.com/dasch-swiss/dsp-app/commit/daa41672e9019f6dd19db2a10c20cdadb803898f))

## [8.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.2.0...v8.3.0) (2021-12-09)


### Bug Fixes

* **resource:** update lastModificationDate after editing label (DEV-315) ([#616](https://www.github.com/dasch-swiss/dsp-app/issues/616)) ([3b9d93b](https://www.github.com/dasch-swiss/dsp-app/commit/3b9d93be2596e407f825ccf4b1a3b19bdcb4cedd))


### Enhancements

* **still-image:** display iiif url under the image caption (DEV-243) ([#613](https://www.github.com/dasch-swiss/dsp-app/issues/613)) ([109978f](https://www.github.com/dasch-swiss/dsp-app/commit/109978f779536bd10013d66169bdb57f20af3e04))


### Maintenance

* **metadata:** remove "old" implementation of the project metadata (DEV-282) ([#615](https://www.github.com/dasch-swiss/dsp-app/issues/615)) ([29acf3a](https://www.github.com/dasch-swiss/dsp-app/commit/29acf3a34aa1a17df0d35fa4f46bbb55baeef92f))

### [8.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.1.2...v8.2.0) (2021-12-08)

### Bug Fixes

* **ontology:** bug fix in ontology form (DEV-280) ([#603](https://www.github.com/dasch-swiss/dsp-app/issues/603)) ([4c1bc24](https://www.github.com/dasch-swiss/dsp-app/commit/4c1bc248d5020ea62b57dbac5a83294481275442))
* **resource:** create resource iri from route only in certain cases (DEV-306) ([#605](https://www.github.com/dasch-swiss/dsp-app/issues/605)) ([a38abd0](https://www.github.com/dasch-swiss/dsp-app/commit/a38abd01f24ef98518042d6d8136f21ad0bc5368))
* **value:** fix linkify pipe (DEV-270) ([#602](https://www.github.com/dasch-swiss/dsp-app/issues/602)) ([f2c8d7a](https://www.github.com/dasch-swiss/dsp-app/commit/f2c8d7a57811c8eb7b1989a534d6e27f2955f984))


### Enhancements

* **representation:** add support for uploading and viewing archive files (DEV-18) ([#600](https://www.github.com/dasch-swiss/dsp-app/issues/600)) ([9bb63d7](https://www.github.com/dasch-swiss/dsp-app/commit/9bb63d71234fc49f2afcb959603b8bcd4deb4429))


### Maintenance

* **deps:** update outdated angular packages ([#604](https://www.github.com/dasch-swiss/dsp-app/issues/604)) ([80b3f93](https://www.github.com/dasch-swiss/dsp-app/commit/80b3f934c5c04e8c4ba284e6a173d265e3fd9e0d))
* **deps:** use correct nginx-server (DEV-263) ([#610](https://www.github.com/dasch-swiss/dsp-app/issues/610)) ([ccae958](https://www.github.com/dasch-swiss/dsp-app/commit/ccae9587ac7bf1eb46cb6f34b99568feab78d256))
* **angular:** fix budget in prod mode ([#606](https://www.github.com/dasch-swiss/dsp-app/issues/606)) ([5072948](https://www.github.com/dasch-swiss/dsp-app/commit/507294887a7dd8868cbecfd20ad0509fb80bd674))


### [8.1.2](https://www.github.com/dasch-swiss/dsp-app/compare/v8.1.1...v8.1.2) (2021-12-01)


### Maintenance

* **lists:** adds changes required for lists to work due to the change in js-lib ([#599](https://www.github.com/dasch-swiss/dsp-app/issues/599)) ([ca83584](https://www.github.com/dasch-swiss/dsp-app/commit/ca8358451624c8b8af4a3a58051b3f60140378eb))
* **projects:** don't use the cache when refreshing the projects list. Also renames some labels and methods to clarify that these things are for deactivating a project as opposed to deleting a project. ([#597](https://www.github.com/dasch-swiss/dsp-app/issues/597)) ([faebe3e](https://www.github.com/dasch-swiss/dsp-app/commit/faebe3e20953d6c2afc12cff9bf94a670db50ced))

### [8.1.1](https://www.github.com/dasch-swiss/dsp-app/compare/v8.1.0...v8.1.1) (2021-11-19)


### Bug Fixes

* **results:** display xml a better way (DEV-96) ([#593](https://www.github.com/dasch-swiss/dsp-app/issues/593)) ([d968f2f](https://www.github.com/dasch-swiss/dsp-app/commit/d968f2faca57f579efdbcb014797ad411b1b0067))
* **value:** bug fix in text-value-as-string (DEV-242) ([#595](https://www.github.com/dasch-swiss/dsp-app/issues/595)) ([0fb95ee](https://www.github.com/dasch-swiss/dsp-app/commit/0fb95ee82bd634ebd904af70330a919b449275d5))

## [8.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v8.0.0...v8.1.0) (2021-11-18)


### Bug Fixes

* **fulltext-search:** updates the projects list when a new project is created (DEV-212) ([#586](https://www.github.com/dasch-swiss/dsp-app/issues/586)) ([43fcbfa](https://www.github.com/dasch-swiss/dsp-app/commit/43fcbfa55efdfd85746d00eec5e1793d0c0c20f7))
* **ontology:** resolve gui order issue (DEV-222) ([#590](https://www.github.com/dasch-swiss/dsp-app/issues/590)) ([4ddbf7c](https://www.github.com/dasch-swiss/dsp-app/commit/4ddbf7c2fe84260ba58017aabec069dd9e6f7943))
* **ontology:** send modified label (DEV-221) ([#589](https://www.github.com/dasch-swiss/dsp-app/issues/589)) ([9d7ffea](https://www.github.com/dasch-swiss/dsp-app/commit/9d7ffea6c50ea1d26d6ff77112c0cc507175159f))
* **text-value:** resource-instance-form and display-edit components now correctly display a paragraph text with line breaks (DEV-211) ([#584](https://www.github.com/dasch-swiss/dsp-app/issues/584)) ([be9d6f4](https://www.github.com/dasch-swiss/dsp-app/commit/be9d6f4ea76cfc90852237ff916bac8b4a7e99d3))


### Maintenance

* **deps:** update angular to v12 ([#588](https://www.github.com/dasch-swiss/dsp-app/issues/588)) ([37e65a8](https://www.github.com/dasch-swiss/dsp-app/commit/37e65a8d087223c7bc7e3302eaf828061f69ef45))


### Enhancements

* **properties:** ckEditor Internal Links (DEV-118) ([#591](https://www.github.com/dasch-swiss/dsp-app/issues/591)) ([cac988b](https://www.github.com/dasch-swiss/dsp-app/commit/cac988b2ddfe87e8ce7d3b64956cdc153302c483))
* update UI on region color change (DEV-215) ([#583](https://www.github.com/dasch-swiss/dsp-app/issues/583)) ([b497d0e](https://www.github.com/dasch-swiss/dsp-app/commit/b497d0ead475d520ff3d02e620128cac4947694b))

## [8.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v7.0.1...v8.0.0) (2021-11-10)


### ⚠ BREAKING CHANGES

* **resource:** new resource route (DEV-196) (#581)

### Maintenance

* small code improvements ([#579](https://www.github.com/dasch-swiss/dsp-app/issues/579)) ([d19e353](https://www.github.com/dasch-swiss/dsp-app/commit/d19e353bd070b07d069ef5d1347c64592d029be6))


### Enhancements

* **resource:** add additional routing for an ark url of a value (DEV-196) ([#575](https://www.github.com/dasch-swiss/dsp-app/issues/575)) ([c1b0b94](https://www.github.com/dasch-swiss/dsp-app/commit/c1b0b94972760c3552c1ebcef8f2a8bffd7431b5))
* **resource:** new resource route (DEV-196) ([#581](https://www.github.com/dasch-swiss/dsp-app/issues/581)) ([3fbd94c](https://www.github.com/dasch-swiss/dsp-app/commit/3fbd94cdfd62e78ee7b6e7a718663e12d222f897))
* **still-image:** uses the color of the color property for the line color if a color property for the region exists ([#580](https://www.github.com/dasch-swiss/dsp-app/issues/580)) ([7680353](https://www.github.com/dasch-swiss/dsp-app/commit/768035399438c3857c2b08ec547483850700bd45))

### [7.0.1](https://www.github.com/dasch-swiss/dsp-app/compare/v7.0.0...v7.0.1) (2021-11-05)


### Bug Fixes

* **error:** resolve error handler in case of server error (DEV-205) ([#576](https://www.github.com/dasch-swiss/dsp-app/issues/576)) ([ff9d097](https://www.github.com/dasch-swiss/dsp-app/commit/ff9d0971bf2f613591ddd446a006e64a5ca96203))
* **ontology:** class and property name has to be unique (DEV-183) ([#569](https://www.github.com/dasch-swiss/dsp-app/issues/569)) ([059dd2a](https://www.github.com/dasch-swiss/dsp-app/commit/059dd2a48a8346b0f8835223c5d9fb86e05cefed))
* **value:** display ckEditor in case of rich-text property (DEV-182) ([#571](https://www.github.com/dasch-swiss/dsp-app/issues/571)) ([6bfe254](https://www.github.com/dasch-swiss/dsp-app/commit/6bfe25403d42fe76b3239fda088b7029c78c1912))


### Maintenance

* annotations will now only be drawn when the user is on the annotations tab ([#574](https://www.github.com/dasch-swiss/dsp-app/issues/574)) ([bddc2f1](https://www.github.com/dasch-swiss/dsp-app/commit/bddc2f1bddfa51182a8855cf395ae922edc494c8))
* **deps:** use release of ckeditor custom build (DEV-189) ([#570](https://www.github.com/dasch-swiss/dsp-app/issues/570)) ([fb55fd7](https://www.github.com/dasch-swiss/dsp-app/commit/fb55fd730506b3275ff70a536edb6f86d66a5df6))
* **main:** use version route (DEV-124) ([#565](https://www.github.com/dasch-swiss/dsp-app/issues/565)) ([16f26ce](https://www.github.com/dasch-swiss/dsp-app/commit/16f26ce37f5118715faae60bb8481cf1b82eac8d))
* move datadog rum methods to service (DEV-190) ([#572](https://www.github.com/dasch-swiss/dsp-app/issues/572)) ([77191cb](https://www.github.com/dasch-swiss/dsp-app/commit/77191cb7ad21ace706eb0335bb4b1eba72325c8a))
* refactors upload-file service to use the string generated in the iiif-config file and changes the public class members in app-init service to private with getters. ([#573](https://www.github.com/dasch-swiss/dsp-app/issues/573)) ([c39ca5b](https://www.github.com/dasch-swiss/dsp-app/commit/c39ca5bcee02eca52ea17f660cc83670fec0d86a))

## [7.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.5.0...v7.0.0) (2021-10-28)


### ⚠ BREAKING CHANGES

* **error logging:** rollbar implementation (DEV-20) (#543)

### Bug Fixes

* **ontology:** use correct label (DEV-168) ([#564](https://www.github.com/dasch-swiss/dsp-app/issues/564)) ([70cc7d8](https://www.github.com/dasch-swiss/dsp-app/commit/70cc7d8b1f0a870791edc52974d4c2be13b54ec8))


### Maintenance

* **gh:** update issue templates ([#562](https://www.github.com/dasch-swiss/dsp-app/issues/562)) ([6d510c7](https://www.github.com/dasch-swiss/dsp-app/commit/6d510c7cc511d1d8e11d04bc70d9395846927ba7))


### Enhancements

* **error logging:** rollbar implementation (DEV-20) ([#543](https://www.github.com/dasch-swiss/dsp-app/issues/543)) ([d0a9e3f](https://www.github.com/dasch-swiss/dsp-app/commit/d0a9e3f98c83e7834febd1c4e4a06f09e44e5e91))

## [6.5.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.4.1...v6.5.0) (2021-10-21)


### Enhancements

* **ontology:** bring back the name input field (DEV-157) ([#559](https://www.github.com/dasch-swiss/dsp-app/issues/559)) ([51e539d](https://www.github.com/dasch-swiss/dsp-app/commit/51e539d88553a635bb4663dc8d185d79699ec03d))

### [6.4.1](https://www.github.com/dasch-swiss/dsp-app/compare/v6.4.0...v6.4.1) (2021-10-20)


### Bug Fixes

* **value:** fix boolean value issue ([#557](https://www.github.com/dasch-swiss/dsp-app/issues/557)) ([4d35cd2](https://www.github.com/dasch-swiss/dsp-app/commit/4d35cd26152313f79399ff280cc59619d0d2372e))


### Maintenance

* **deps:** bump mkdocs from 1.1.2 to 1.2.3 in /docs ([#556](https://www.github.com/dasch-swiss/dsp-app/issues/556)) ([5f8213c](https://www.github.com/dasch-swiss/dsp-app/commit/5f8213c3fccf4988fbf10ce1e011b6bdc261cb72))

## [6.4.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.3.0...v6.4.0) (2021-10-20)


### Enhancements

* **ontology:** delete property from resource class (DSP-1854 / DEV-28) ([#499](https://www.github.com/dasch-swiss/dsp-app/issues/499)) ([436c270](https://www.github.com/dasch-swiss/dsp-app/commit/436c2704717d66fbb817589dda4c12ac50f6fece))
* **value:** refactor boolean value (DEV-98) ([#554](https://www.github.com/dasch-swiss/dsp-app/issues/554)) ([7affa5e](https://www.github.com/dasch-swiss/dsp-app/commit/7affa5e7c94b35929d795e29380fb31b9906c520))

## [6.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.2.0...v6.3.0) (2021-10-15)


### Bug Fixes

* disable edit/delete action in deactivated projects (DEV-52) ([#550](https://www.github.com/dasch-swiss/dsp-app/issues/550)) ([d7bec78](https://www.github.com/dasch-swiss/dsp-app/commit/d7bec78ed703b513fa5d24fd895d4781e51af3cb))
* **properties:** do not submit res instance form by adding new value (DEV-150) ([#553](https://www.github.com/dasch-swiss/dsp-app/issues/553)) ([99a3022](https://www.github.com/dasch-swiss/dsp-app/commit/99a3022af5a72a3409415c8453e8ec8ee730386d))
* **value:** fix broken time value component (DEV-147) ([#552](https://www.github.com/dasch-swiss/dsp-app/issues/552)) ([fb846f9](https://www.github.com/dasch-swiss/dsp-app/commit/fb846f9d82a208f633e8ddb219dfc38a5f351a3a))


### Enhancements

* datadog RUM implementation (DEV-50) ([#546](https://www.github.com/dasch-swiss/dsp-app/issues/546)) ([ec59ee5](https://www.github.com/dasch-swiss/dsp-app/commit/ec59ee5b8ac1bd7d95cefab09c91e1383c990a0a))
* **resource:** new date picker (DEV-112) ([#532](https://www.github.com/dasch-swiss/dsp-app/issues/532)) ([04e4b32](https://www.github.com/dasch-swiss/dsp-app/commit/04e4b32be6b9e836eade4ee9b0666ead5582b47d))

## [6.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.1.0...v6.2.0) (2021-10-08)


### Bug Fixes

* **error:** improve the current error handler in DSP-APP (DSP-1911) ([#540](https://www.github.com/dasch-swiss/dsp-app/issues/540)) ([0eb621b](https://www.github.com/dasch-swiss/dsp-app/commit/0eb621bbf9aa182d17b09df3ead46c34d357e0e5))
* gravsearch results now appear after page refresh ([#542](https://www.github.com/dasch-swiss/dsp-app/issues/542)) ([a88dd79](https://www.github.com/dasch-swiss/dsp-app/commit/a88dd790e6bf35931e9443a6745a5d75f47ce502))
* **resource-instance-form:** reloads cached resource to show changes made to the data model ([#547](https://www.github.com/dasch-swiss/dsp-app/issues/547)) ([37bb2a7](https://www.github.com/dasch-swiss/dsp-app/commit/37bb2a75cceeafffd8ee74f19af18648020e9704))


### Enhancements

* **ontology:** display id / name in property and class (DEV-37) ([#544](https://www.github.com/dasch-swiss/dsp-app/issues/544)) ([0a2bcfb](https://www.github.com/dasch-swiss/dsp-app/commit/0a2bcfbd5121bb9d49c18d3b45b0567ab7350e05))
* **search:** add missing search resource component (DEV-95) ([#548](https://www.github.com/dasch-swiss/dsp-app/issues/548)) ([79abd10](https://www.github.com/dasch-swiss/dsp-app/commit/79abd10d46f5398f2bc0a9170ea852b82f75f158))


### Maintenance

* **fulltext-search:** persist fulltext search term in input field (DSP-1674) ([#539](https://www.github.com/dasch-swiss/dsp-app/issues/539)) ([67a52a3](https://www.github.com/dasch-swiss/dsp-app/commit/67a52a32ef8285e16b37f6cd069a72ded763deab))
* **resource:** improve still image annotation form (DEV-53) ([#549](https://www.github.com/dasch-swiss/dsp-app/issues/549)) ([38bbe41](https://www.github.com/dasch-swiss/dsp-app/commit/38bbe4192add49171688df230eaa2df8f0aaa633))

## [6.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v6.0.0...v6.1.0) (2021-09-20)


### Bug Fixes

* **annotations:** empty annotations on upload of new region ([#536](https://www.github.com/dasch-swiss/dsp-app/issues/536)) ([075e6b1](https://www.github.com/dasch-swiss/dsp-app/commit/075e6b187a9a8886ce8ff56f0f0045210e0f2854))
* **links:** trust the external links (DSP-1904) ([#537](https://www.github.com/dasch-swiss/dsp-app/issues/537)) ([303ac3d](https://www.github.com/dasch-swiss/dsp-app/commit/303ac3dd450c52fc7468b90844244274a549b7b0))
* **resource-instance-form:** resource class name now updates correctly in the event that the name was changed and the page was not refreshed ([#531](https://www.github.com/dasch-swiss/dsp-app/issues/531)) ([5783d27](https://www.github.com/dasch-swiss/dsp-app/commit/5783d27b2e7641b8491f28d6f0245de4421bfc1f))
* **resource:** increase width of space between entries of incoming links (DSP-1908) ([#538](https://www.github.com/dasch-swiss/dsp-app/issues/538)) ([79b4d29](https://www.github.com/dasch-swiss/dsp-app/commit/79b4d2978161ae21ec5256c43f7a305a42ab2fe7))
* **still-image-viewer:** fix zoom buttons (DSP-1798) ([#533](https://www.github.com/dasch-swiss/dsp-app/issues/533)) ([b07ec63](https://www.github.com/dasch-swiss/dsp-app/commit/b07ec63f71ad96d92f0f7b562dd2804926fd9465))


### Enhancements

* **resource:** draw regions (DSP-1845) ([#524](https://www.github.com/dasch-swiss/dsp-app/issues/524)) ([f08706b](https://www.github.com/dasch-swiss/dsp-app/commit/f08706ba2e4e6c26022371c4345646884d19acca))
* textarea is now provided is the gui-element is a textarea ([#529](https://www.github.com/dasch-swiss/dsp-app/issues/529)) ([e80a4d2](https://www.github.com/dasch-swiss/dsp-app/commit/e80a4d27fbb364a9d752153e3ce73a7290b8336a))


### Maintenance

* **modules:** clean up imports and npm packages ([#535](https://www.github.com/dasch-swiss/dsp-app/issues/535)) ([4310ff7](https://www.github.com/dasch-swiss/dsp-app/commit/4310ff727dace99a275bf43bf3ca8ea3a480849b))
* openseadragon prod build fix (DSP-1779) ([#534](https://www.github.com/dasch-swiss/dsp-app/issues/534)) ([0a34eaa](https://www.github.com/dasch-swiss/dsp-app/commit/0a34eaac785a6d2d99a300483353ba59b65075f2))

## [6.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v5.3.0...v6.0.0) (2021-09-08)


### ⚠ BREAKING CHANGES

* **config:** update config file for better iiif support (DSP-1880) (#511)

### Bug Fixes

* **audio:** sanitize audio url (DSP-1819) ([#513](https://www.github.com/dasch-swiss/dsp-app/issues/513)) ([35871cd](https://www.github.com/dasch-swiss/dsp-app/commit/35871cdfd79e733d0692bf65e83141d1a09e0cbc))
* **deps:** fix security vulnerability ([#514](https://www.github.com/dasch-swiss/dsp-app/issues/514)) ([d793fb8](https://www.github.com/dasch-swiss/dsp-app/commit/d793fb885a60c76691bc1daefe771807d0eb6746))


### Enhancements

* **config:** update config file for better iiif support (DSP-1880) ([#511](https://www.github.com/dasch-swiss/dsp-app/issues/511)) ([b799600](https://www.github.com/dasch-swiss/dsp-app/commit/b799600b7345e6adf07fa784810e3f57abc91ac7))
* **resource:** display incoming links (DSP-1846) ([#507](https://www.github.com/dasch-swiss/dsp-app/issues/507)) ([9c3abce](https://www.github.com/dasch-swiss/dsp-app/commit/9c3abce7a01a509d041cbd569d603ab52c931dda))
* **resource:** optimize resource instance form (DSP-1256) ([#518](https://www.github.com/dasch-swiss/dsp-app/issues/518)) ([5151677](https://www.github.com/dasch-swiss/dsp-app/commit/51516773a81d97960d6340889b5455094d771cc7))


### Maintenance

* **action:** migrate action module (DSP-1852) ([#509](https://www.github.com/dasch-swiss/dsp-app/issues/509)) ([725c45e](https://www.github.com/dasch-swiss/dsp-app/commit/725c45eef3e56de5f3cbe1be4117b83ffa29ea0f))
* **core:** migrate core module from UI-lib (DSP-1853) ([#505](https://www.github.com/dasch-swiss/dsp-app/issues/505)) ([ea1cd55](https://www.github.com/dasch-swiss/dsp-app/commit/ea1cd55c1a0946915fd34278ff7fc10d3cc966d2))
* **deps:** bump dsp-js to latest version (DSP-1883) ([#521](https://www.github.com/dasch-swiss/dsp-app/issues/521)) ([c956d4b](https://www.github.com/dasch-swiss/dsp-app/commit/c956d4bdb609c1cc95baa3ffcecc0d57c30c1668))
* **deps:** bump dsp-ui to latest ([#502](https://www.github.com/dasch-swiss/dsp-app/issues/502)) ([5d79065](https://www.github.com/dasch-swiss/dsp-app/commit/5d790653243f8afd0fb8591658706d84e6294f9f))
* fix style in resource, search-panel and progress-indicator (DSP-1887) ([#520](https://www.github.com/dasch-swiss/dsp-app/issues/520)) ([854aff2](https://www.github.com/dasch-swiss/dsp-app/commit/854aff2d47bc601019239d4b855bde3b20b01d06))
* **gh-ci:** split workflow tasks ([#515](https://www.github.com/dasch-swiss/dsp-app/issues/515)) ([83d5874](https://www.github.com/dasch-swiss/dsp-app/commit/83d58748600daeb5eb98b1a53660981bb4a665d6))
* **login:** add autocomplete to login form (DSP-1892) ([#527](https://www.github.com/dasch-swiss/dsp-app/issues/527)) ([dd6be15](https://www.github.com/dasch-swiss/dsp-app/commit/dd6be150786cdcc2204cf2841f49fb05c8d1e090))
* **project:** handle mandatory keyword field (DSP-1829) ([#503](https://www.github.com/dasch-swiss/dsp-app/issues/503)) ([35f6e7b](https://www.github.com/dasch-swiss/dsp-app/commit/35f6e7b31c5c6bd25deb0751810cb5ac66809204))
* remove CoreModule dependency (DSP-1884) ([#519](https://www.github.com/dasch-swiss/dsp-app/issues/519)) ([8549104](https://www.github.com/dasch-swiss/dsp-app/commit/8549104be4bfdbe9bdc4362a1a82db0f0c1619c7))
* remove ViewerModule dependency (DSP-1890) ([#525](https://www.github.com/dasch-swiss/dsp-app/issues/525)) ([a99546e](https://www.github.com/dasch-swiss/dsp-app/commit/a99546ed52ecb5cdbbf2ebfae735a10738c04df4))
* removes ActionModule dependency ([#523](https://www.github.com/dasch-swiss/dsp-app/issues/523)) ([bd60f00](https://www.github.com/dasch-swiss/dsp-app/commit/bd60f00a77baef4909f30cc869b31ab849665ee0))
* removes SearchModule dependency ([#522](https://www.github.com/dasch-swiss/dsp-app/issues/522)) ([269be23](https://www.github.com/dasch-swiss/dsp-app/commit/269be23620e731c16db7c42f975f3667da0283e9))
* **resource:** migrate viewer from UI-lib (DSP-1850) ([#504](https://www.github.com/dasch-swiss/dsp-app/issues/504)) ([b742a98](https://www.github.com/dasch-swiss/dsp-app/commit/b742a987e2293bdc18bcf14e1b1174ee1f5c8180))
* **search:** migrate search module (DSP-1851) ([#510](https://www.github.com/dasch-swiss/dsp-app/issues/510)) ([fc7ea5c](https://www.github.com/dasch-swiss/dsp-app/commit/fc7ea5c5f1b6b225c20e41cbd3273aa8a1acc4d0))
* update imports step 1 (DSP-1882) ([#516](https://www.github.com/dasch-swiss/dsp-app/issues/516)) ([e7a2c4f](https://www.github.com/dasch-swiss/dsp-app/commit/e7a2c4f750ed166b23753ea8e34c4f695fad83e2))
* update remaining dsp-ui imports (DSP-1891) ([#526](https://www.github.com/dasch-swiss/dsp-app/issues/526)) ([43888a6](https://www.github.com/dasch-swiss/dsp-app/commit/43888a67497e3aa93b5031f00c2bc719221eca8c))

## [5.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v5.2.1...v5.3.0) (2021-08-12)


### Maintenance

* **header:** clean up code and use notification service after login ([#498](https://www.github.com/dasch-swiss/dsp-app/issues/498)) ([fb6c368](https://www.github.com/dasch-swiss/dsp-app/commit/fb6c36890f78ea7612f86c2a2978d9c6908b890d))
* **ontology:** update create ontology tooltip for unique name (DSP-1139) ([#500](https://www.github.com/dasch-swiss/dsp-app/issues/500)) ([946d00f](https://www.github.com/dasch-swiss/dsp-app/commit/946d00f494e7f03651084909f5c37c80b394669f))


### Enhancements

* **resource:** create link / collection resource (DSP-1835) ([#501](https://www.github.com/dasch-swiss/dsp-app/issues/501)) ([8060756](https://www.github.com/dasch-swiss/dsp-app/commit/8060756d4b13abdcd26f822f4caec25702c88466))
* **workspace:** add intermediate view (DSP-1834) ([#494](https://www.github.com/dasch-swiss/dsp-app/issues/494)) ([d0e475a](https://www.github.com/dasch-swiss/dsp-app/commit/d0e475adfb55e5538164b16d169e0b9a4e6be702))

### [5.2.1](https://www.github.com/dasch-swiss/dsp-app/compare/v5.2.0...v5.2.1) (2021-08-03)


### Maintenance

* **deps:** bump dsp-ui to latest version (DSP-1838) ([#495](https://www.github.com/dasch-swiss/dsp-app/issues/495)) ([4adc49a](https://www.github.com/dasch-swiss/dsp-app/commit/4adc49a039b325906a27a20a8cc1002796105b45))

## [5.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v5.1.0...v5.2.0) (2021-08-02)


### Enhancements

* **resource:** add comparison view (DSP-1796) ([#490](https://www.github.com/dasch-swiss/dsp-app/issues/490)) ([731ea04](https://www.github.com/dasch-swiss/dsp-app/commit/731ea04a8f20eae809f8d8d184af5c19e40ecabf))
* **resource:** update resource's label (DSP-1801) ([#492](https://www.github.com/dasch-swiss/dsp-app/issues/492)) ([e2c9867](https://www.github.com/dasch-swiss/dsp-app/commit/e2c98678c31712054fafe6c9193b8ca5865792a4))
* improve error handler and fix search results issue (DSP-1826 / DSP-1831) ([#493](https://www.github.com/dasch-swiss/dsp-app/issues/493)) ([fa2f4b0](https://github.com/dasch-swiss/dsp-app/commit/70a263c0cb324d82a82070de5fb7c3dedfa2f4b0))


## [5.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v5.0.0...v5.1.0) (2021-07-26)


### Bug Fixes

* **ontology:** fix regex pattern in ontology form (DSP-1139) ([#483](https://www.github.com/dasch-swiss/dsp-app/issues/483)) ([4d0703f](https://www.github.com/dasch-swiss/dsp-app/commit/4d0703fde8d42d55a2bf90ecd62c40c269251abd))


### Documentation

* **user-guide:** update user-guide about ontology (DSP-976) ([#480](https://www.github.com/dasch-swiss/dsp-app/issues/480)) ([e12f196](https://www.github.com/dasch-swiss/dsp-app/commit/e12f1966a4c354a2e613d9a4deb6989196482dfc))


### Maintenance

* **ontology:** better regex for onto name (DSP-1139) ([#488](https://www.github.com/dasch-swiss/dsp-app/issues/488)) ([ec881ef](https://www.github.com/dasch-swiss/dsp-app/commit/ec881ef60a2c802a2b65a3e047a40d768bc08cf6))
* **resource:** hide file value in properties (DSP-1261) ([#484](https://www.github.com/dasch-swiss/dsp-app/issues/484)) ([4ade17f](https://www.github.com/dasch-swiss/dsp-app/commit/4ade17f86e91d28b9a751e63b4d6480dfa1d5939))


### Enhancements

* **resource:** add document viewer with download (DSP-1791) ([#485](https://www.github.com/dasch-swiss/dsp-app/issues/485)) ([ce51bce](https://www.github.com/dasch-swiss/dsp-app/commit/ce51bce48b63fc7abb4bb6f55ea2de0de435ece9))
* **resource:** audio player (DSP-1805) ([#487](https://www.github.com/dasch-swiss/dsp-app/issues/487)) ([bf372dc](https://www.github.com/dasch-swiss/dsp-app/commit/bf372dc41c7da0a4c2e3263f1d3cace5e7eedc64))
* **resource:** delete and erase resource (DSP-1228) ([#489](https://www.github.com/dasch-swiss/dsp-app/issues/489)) ([8b1fdba](https://www.github.com/dasch-swiss/dsp-app/commit/8b1fdbae18e112a81af0150cb9ac102a5e408628))
* **resource:** upload audio (DSP-1799) ([#486](https://www.github.com/dasch-swiss/dsp-app/issues/486)) ([d865df5](https://www.github.com/dasch-swiss/dsp-app/commit/d865df5fc95a9c26a02aafbd18b8ed9621f81d0e))
* **resource:** upload pdf document (DSP-1776) ([#481](https://www.github.com/dasch-swiss/dsp-app/issues/481)) ([d916b4b](https://www.github.com/dasch-swiss/dsp-app/commit/d916b4be6189fb764a6e4a92aa0999a88d71f40a))

## [5.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.11.1...v5.0.0) (2021-07-05)


### ⚠ BREAKING CHANGES

* **upload:** add upload form for still images (DSP-1761) (#472)
* **config:** add geoname config (DSP-1672) (#473)

### Documentation

* **ontology:** update docs and show hint in ontology-form (DSP-1139) ([#476](https://www.github.com/dasch-swiss/dsp-app/issues/476)) ([927237d](https://www.github.com/dasch-swiss/dsp-app/commit/927237ddc5d36ea5ff6f59a48465890d607ba8c0))


### Enhancements

* **config:** add geoname config (DSP-1672) ([#473](https://www.github.com/dasch-swiss/dsp-app/issues/473)) ([d4222ba](https://www.github.com/dasch-swiss/dsp-app/commit/d4222bacb3e8d85ecaf23eb9881e81c183f96681))
* **ontology:** add property to res class that is in use (DSP-1631) ([#477](https://www.github.com/dasch-swiss/dsp-app/issues/477)) ([b18e6ec](https://www.github.com/dasch-swiss/dsp-app/commit/b18e6ecba2afb3059ef75fb20c3d5699468e8335))
* **ontology:** change gui element for text value properties ([#478](https://www.github.com/dasch-swiss/dsp-app/issues/478)) ([6af1f7e](https://www.github.com/dasch-swiss/dsp-app/commit/6af1f7e74dd9199bda236a5d088a59a17b2dc5d8))
* **ontology:** display description for default and existing props (DSP-1154) ([#475](https://www.github.com/dasch-swiss/dsp-app/issues/475)) ([8be7e55](https://www.github.com/dasch-swiss/dsp-app/commit/8be7e5514f548b2f7be8cd53dbc2ca749ccda9c5))
* **upload:** add upload form for still images (DSP-1761) ([#472](https://www.github.com/dasch-swiss/dsp-app/issues/472)) ([2f314a2](https://www.github.com/dasch-swiss/dsp-app/commit/2f314a281cd257671c6c789d90e31936c87da01f))


### Maintenance

* **deps:** bump jdnconvertiblecalendar to v0.0.7 (DSP-1770) ([#479](https://www.github.com/dasch-swiss/dsp-app/issues/479)) ([b2ec64a](https://www.github.com/dasch-swiss/dsp-app/commit/b2ec64a7193159237009db30baccff51d540405f))

### [4.11.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.11.0...v4.11.1) (2021-06-23)


### Documentation

* **search:** add advanced search user guide (DSP-1662) ([#470](https://www.github.com/dasch-swiss/dsp-app/issues/470)) ([30edc96](https://www.github.com/dasch-swiss/dsp-app/commit/30edc96a3568ee45424b557ad2a6eea6381e486a))
* **user-guide:** fix navigation links ([#468](https://www.github.com/dasch-swiss/dsp-app/issues/468)) ([49c68f8](https://www.github.com/dasch-swiss/dsp-app/commit/49c68f803b646761a38deb00cd29681e40cf7d62))


### Maintenance

* fix dead links to the documentation ([#471](https://www.github.com/dasch-swiss/dsp-app/issues/471)) ([d7ae022](https://www.github.com/dasch-swiss/dsp-app/commit/d7ae0223b75fc21ab9b976ea831adbd86ec32a5c))

## [4.11.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.10.1...v4.11.0) (2021-06-22)


### Enhancements

* **ontology:** check if an ontology, a class or a property can be deleted (DSP-1750) ([#457](https://www.github.com/dasch-swiss/dsp-app/issues/457)) ([fb0c275](https://www.github.com/dasch-swiss/dsp-app/commit/fb0c275c224a58823ab00a76460c83c024ef735b))


### Maintenance

* empty landing page instead login (DSP-1756) ([#466](https://www.github.com/dasch-swiss/dsp-app/issues/466)) ([32cd462](https://www.github.com/dasch-swiss/dsp-app/commit/32cd4622624799ae4884f5cede342629b2ab5719))
* **gh-ci:** update docs deployment (DSP-1741) ([#463](https://www.github.com/dasch-swiss/dsp-app/issues/463)) ([6415152](https://www.github.com/dasch-swiss/dsp-app/commit/6415152debca4ed218c917ab0243d100e31d0708))


### Documentation

* refactor documentation and set correct links ([#467](https://www.github.com/dasch-swiss/dsp-app/issues/467)) ([cbeb274](https://www.github.com/dasch-swiss/dsp-app/commit/cbeb274f5cf871df2362003f30a5a3bf474ec81b))

### [4.10.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.10.0...v4.10.1) (2021-06-15)


### Documentation

* fix dead links and replace screenshots in project ([#460](https://www.github.com/dasch-swiss/dsp-app/issues/460)) ([a13b8ba](https://www.github.com/dasch-swiss/dsp-app/commit/a13b8bafaf3771a406d5d3264c70bebb917baedc))
* prepare documentation for docs.dasch.swiss (DSP-1721) ([#458](https://www.github.com/dasch-swiss/dsp-app/issues/458)) ([09259f1](https://www.github.com/dasch-swiss/dsp-app/commit/09259f1ad5badc1bd0eb910776417f07fdc62c68))


### Maintenance

* **analytics:** add fathom ([#462](https://www.github.com/dasch-swiss/dsp-app/issues/462)) ([f1e0244](https://www.github.com/dasch-swiss/dsp-app/commit/f1e0244289f58810dbdd269aa73fb00c15a012ea))
* **cookie-policy:** reactivate the cookie policy banner (DSP-1727) ([#461](https://www.github.com/dasch-swiss/dsp-app/issues/461)) ([ac99fbc](https://www.github.com/dasch-swiss/dsp-app/commit/ac99fbc74c0322eaa50a6bb510124714c72aa070))

## [4.10.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.9.1...v4.10.0) (2021-06-07)


### Enhancements

* **ontology:** new cardinality workflow (DSP-1652) ([#455](https://www.github.com/dasch-swiss/dsp-app/issues/455)) ([f1d049c](https://www.github.com/dasch-swiss/dsp-app/commit/f1d049cce629ce212a80b00c857a1b9778977f4f))

### [4.9.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.9.0...v4.9.1) (2021-05-26)


### Maintenance

* **resource:** improve list of properties in resource viewer ([#453](https://www.github.com/dasch-swiss/dsp-app/issues/453)) ([49d9b7f](https://www.github.com/dasch-swiss/dsp-app/commit/49d9b7f2c1689c7fa7f572e09b47516253c05b60))

## [4.9.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.8.0...v4.9.0) (2021-05-26)


### Bug Fixes

* disable progress bar if search results are empty (DSP-1575) ([#442](https://www.github.com/dasch-swiss/dsp-app/issues/442)) ([8c67d60](https://www.github.com/dasch-swiss/dsp-app/commit/8c67d6007f5d268bac337c6e9702a39ca01704ad))
* **resource:** add if condition (DSP-1655) ([#448](https://www.github.com/dasch-swiss/dsp-app/issues/448)) ([656da04](https://www.github.com/dasch-swiss/dsp-app/commit/656da04effaedb8cb62c8cd6ad31081a4763adc0))


### Documentation

* update documentation about contribution (DSP-1657) ([#449](https://www.github.com/dasch-swiss/dsp-app/issues/449)) ([c25280d](https://www.github.com/dasch-swiss/dsp-app/commit/c25280db676b7d5e9fd59583b1151b846f64ce8e))


### Enhancements

* **resource:** display region annotations in still images (DSP-1585) ([#445](https://www.github.com/dasch-swiss/dsp-app/issues/445)) ([86e75b9](https://www.github.com/dasch-swiss/dsp-app/commit/86e75b9fc540dde01590257d786fb65ee7af2c9c))
* **search:** specify linked resource in advanced search (DSP-1661) ([#451](https://www.github.com/dasch-swiss/dsp-app/issues/451)) ([3f0d6d9](https://www.github.com/dasch-swiss/dsp-app/commit/3f0d6d9a29a9ec299bf38cfa7782ef2eaec151bb))


### Maintenance

* **deps:** update packages to resolve security issues ([#450](https://www.github.com/dasch-swiss/dsp-app/issues/450)) ([8e927f7](https://www.github.com/dasch-swiss/dsp-app/commit/8e927f777c9c9801ab724d4750f6fccd2bcd97d0))
* **project:** resolve regex term (DSP-1654) ([#444](https://www.github.com/dasch-swiss/dsp-app/issues/444)) ([739beba](https://www.github.com/dasch-swiss/dsp-app/commit/739bebab58e6a89cb79a8d85cf1d3d5f514f23f0))

## [4.8.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.7.0...v4.8.0) (2021-05-21)


### Maintenance

* **CD/CI:** automatically detect common vulnerabilities and coding errors ([#438](https://www.github.com/dasch-swiss/dsp-app/issues/438)) ([af02332](https://www.github.com/dasch-swiss/dsp-app/commit/af023322f1fd03c2659c7127adcd856ac9e6f25d))
* **compiler:** enable strict template (DSP-1403) ([#432](https://www.github.com/dasch-swiss/dsp-app/issues/432)) ([583a338](https://www.github.com/dasch-swiss/dsp-app/commit/583a338d99fa8dca74c07182d0471219c382f9d1))
* **environment:** add test-server config (DSP-1650) ([#443](https://www.github.com/dasch-swiss/dsp-app/issues/443)) ([a56a45b](https://www.github.com/dasch-swiss/dsp-app/commit/a56a45ba84f3f62e7b5b1d32fc42954099827280))
* Replace favicon and term Knora by DSP (DSP-1181 / DSP-1342) ([#441](https://www.github.com/dasch-swiss/dsp-app/issues/441)) ([3b038b6](https://www.github.com/dasch-swiss/dsp-app/commit/3b038b688f8db9da86aa74c2811d93250541d860))


### Enhancements

* **ontology:** new method to change gui order (DSP-1567/DSP-1646) ([#440](https://www.github.com/dasch-swiss/dsp-app/issues/440)) ([dfd0ce0](https://www.github.com/dasch-swiss/dsp-app/commit/dfd0ce094fbfb047a16d86c59e4edc6f005281d2))

## [4.7.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.6.0...v4.7.0) (2021-05-07)


### Maintenance

* **search results:** disable grid view (DSP-1597) ([#435](https://www.github.com/dasch-swiss/dsp-app/issues/435)) ([c4726fe](https://www.github.com/dasch-swiss/dsp-app/commit/c4726fe08db97a907a2b98dc38d3287323ffa55e))


### Enhancements

* **DMP:** own resource viewer (DSP-1586) ([#434](https://www.github.com/dasch-swiss/dsp-app/issues/434)) ([35bd7b3](https://www.github.com/dasch-swiss/dsp-app/commit/35bd7b342424e1db6d6c788cf3dff0c4c4e5d446))

## [4.6.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.5.2...v4.6.0) (2021-04-27)


### Enhancements

* **DMP:** bring back the workspace ([#431](https://www.github.com/dasch-swiss/dsp-app/issues/431)) ([e8b1c8e](https://www.github.com/dasch-swiss/dsp-app/commit/e8b1c8e97c244152b7e7df172c2e9932ee4991ae))

### [4.5.2](https://www.github.com/dasch-swiss/dsp-app/compare/v4.5.1...v4.5.2) (2021-04-22)


### Bug Fixes

* **list:** list no longer displays after deletion if it was the only list among lists ([#429](https://www.github.com/dasch-swiss/dsp-app/issues/429)) ([b05484e](https://www.github.com/dasch-swiss/dsp-app/commit/b05484ee2407ce52e2bc61f18907e5c21ff3e94c))
* **project:** bug fix in project member management (DSP-1563) ([#425](https://www.github.com/dasch-swiss/dsp-app/issues/425)) ([ac820dd](https://www.github.com/dasch-swiss/dsp-app/commit/ac820dd54637430b4bdbcebfbfa8ccdf9f4dea22))


### Maintenance

* **ontology:** disable ontology graph view (DSP-1560) ([#427](https://www.github.com/dasch-swiss/dsp-app/issues/427)) ([0a567d2](https://www.github.com/dasch-swiss/dsp-app/commit/0a567d2cfdba6a9824fe6707b3c1130877fc13d7))
* **ontology:** disable rti image class (DSP-1559) ([#430](https://www.github.com/dasch-swiss/dsp-app/issues/430)) ([48c3c76](https://www.github.com/dasch-swiss/dsp-app/commit/48c3c761d146d78f349b6ed711cffeeea6e354bb))
* **ontology:** rename boolean prop type (DSP-1561) ([#426](https://www.github.com/dasch-swiss/dsp-app/issues/426)) ([4dd23d3](https://www.github.com/dasch-swiss/dsp-app/commit/4dd23d3027af7e32b5df57d84bd8df0d8c20832c))

### [4.5.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.5.0...v4.5.1) (2021-04-20)


### Bug Fixes

* **ontology:** bug fix in create ontology process (DSP-1558) ([#423](https://www.github.com/dasch-swiss/dsp-app/issues/423)) ([bbd825b](https://www.github.com/dasch-swiss/dsp-app/commit/bbd825b659aa695b6b1ba9d58fe5a09b91071a8b))

## [4.5.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.4.3...v4.5.0) (2021-04-20)


### Bug Fixes

* **users:** update session the correct way (DSP-690) ([#419](https://www.github.com/dasch-swiss/dsp-app/issues/419)) ([3ec049e](https://www.github.com/dasch-swiss/dsp-app/commit/3ec049e76df1c66a80026f0cb1d83bfea5178319))


### Enhancements

* **project:** better error handler in case a project does not exist (DSP-1401) ([#421](https://www.github.com/dasch-swiss/dsp-app/issues/421)) ([d7470a0](https://www.github.com/dasch-swiss/dsp-app/commit/d7470a0807688ef19209f43185d6bebbe890f991))

### [4.4.3](https://www.github.com/dasch-swiss/dsp-app/compare/v4.4.2...v4.4.3) (2021-04-14)


### Bug Fixes

* **ontology:** Bug fix in ontology form ([#417](https://www.github.com/dasch-swiss/dsp-app/issues/417)) ([96dc804](https://www.github.com/dasch-swiss/dsp-app/commit/96dc8042a6dc07c50f55c2992b48f196adf0f093))

### [4.4.2](https://www.github.com/dasch-swiss/dsp-app/compare/v4.4.1...v4.4.2) (2021-04-12)


### Maintenance

* **migrate to angular11:** changes (DSP-1471) ([#415](https://www.github.com/dasch-swiss/dsp-app/issues/415)) ([3271ece](https://www.github.com/dasch-swiss/dsp-app/commit/3271ece225148d23512dc00c7f3b88ee2ff23385))

### [4.4.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.4.0...v4.4.1) (2021-04-08)


### Maintenance

* **migrate to angular10:** changes (DSP-1415) ([#412](https://www.github.com/dasch-swiss/dsp-app/issues/412)) ([cec564d](https://www.github.com/dasch-swiss/dsp-app/commit/cec564d9eb00c1e11d7fb93b3c8e94a56dc33c39))

## [4.4.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.3.1...v4.4.0) (2021-03-23)


### Bug Fixes

* **deps:** package dependency build errors (DSP-1400) ([#410](https://www.github.com/dasch-swiss/dsp-app/issues/410)) ([17e0e1a](https://www.github.com/dasch-swiss/dsp-app/commit/17e0e1ab2beefc0a9a6ca5bce0cc77c9c4196db4))


### Maintenance

* **list-editor:** new list form refactor (DSP-1392) ([#403](https://www.github.com/dasch-swiss/dsp-app/issues/403)) ([8824682](https://www.github.com/dasch-swiss/dsp-app/commit/88246828c2e0868a058ce10f3b8e80f7802ff06d))
* **ontology:** improve ontology editor design (DSP-1376) ([#401](https://www.github.com/dasch-swiss/dsp-app/issues/401)) ([6de83b8](https://www.github.com/dasch-swiss/dsp-app/commit/6de83b801b0414311112e13e90298308c6c6df79))
* **project landing page:** update metadata typings (DSP-1393) ([#407](https://www.github.com/dasch-swiss/dsp-app/issues/407)) ([b4f101b](https://www.github.com/dasch-swiss/dsp-app/commit/b4f101b0425f12919cfa071903fc788ea44aa561))
* **project metadata page:** enable error handler ([#411](https://www.github.com/dasch-swiss/dsp-app/issues/411)) ([a4004ed](https://www.github.com/dasch-swiss/dsp-app/commit/a4004eddbb22dc92a7b81c32214c0a3956fbe6ca))


### Enhancements

* **eslint:** migrate tslint to eslint (DSP-1372) ([#394](https://www.github.com/dasch-swiss/dsp-app/issues/394)) ([6ffc3b6](https://www.github.com/dasch-swiss/dsp-app/commit/6ffc3b6b8803ddf0e47a1f921ff85b7881f027d2))
* **ontology:** edit data model info (DSP-1208) ([#385](https://www.github.com/dasch-swiss/dsp-app/issues/385)) ([86a5fb8](https://www.github.com/dasch-swiss/dsp-app/commit/86a5fb819146707d8b44d5f027f2fccfb4b00791))
* **ontology:** form to create and edit property (DSP-1210) ([#406](https://www.github.com/dasch-swiss/dsp-app/issues/406)) ([91ebb68](https://www.github.com/dasch-swiss/dsp-app/commit/91ebb6845838f7370b320b805877c829904ded0e))

### [4.3.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.3.0...v4.3.1) (2021-03-03)


### Bug Fixes

* **project:** disable error handler in metadata request (DSP-1395) ([#404](https://www.github.com/dasch-swiss/dsp-app/issues/404)) ([86ebfcf](https://www.github.com/dasch-swiss/dsp-app/commit/86ebfcf6a6d62e7ddc0e45899726d24f0b1a0c4a))

## [4.3.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.2.1...v4.3.0) (2021-03-02)


### Bug Fixes

* **ontology:** set the cache earlier in case of only one ontology (DSP-1374) ([#397](https://www.github.com/dasch-swiss/dsp-app/issues/397)) ([c23ae61](https://www.github.com/dasch-swiss/dsp-app/commit/c23ae6101bb307273cf3a267248eb4ac4976b4c2))


### Enhancements

* **list-editor:** insert a child node at a specific position (DSP-1301) ([#395](https://www.github.com/dasch-swiss/dsp-app/issues/395)) ([5107200](https://www.github.com/dasch-swiss/dsp-app/commit/5107200dc769d5690f5356bb467f05143a05abd1))
* **ontology:** separate list of ontology properties (DSP-1364) ([#391](https://www.github.com/dasch-swiss/dsp-app/issues/391)) ([0f94df6](https://www.github.com/dasch-swiss/dsp-app/commit/0f94df6a32554c58e02ed863458724a6d4e0bb8c))


### Maintenance

* **deps:** bump three from 0.118.3 to 0.125.0 ([#402](https://www.github.com/dasch-swiss/dsp-app/issues/402)) ([5ab9c49](https://www.github.com/dasch-swiss/dsp-app/commit/5ab9c4904c609e77ff208adaced55ddd8f569270))
* **gh-ci:** update release please configuration (DSP-1381) ([#399](https://www.github.com/dasch-swiss/dsp-app/issues/399)) ([040df19](https://www.github.com/dasch-swiss/dsp-app/commit/040df19bad31cc4cbdf13f8253e8bde23bdf144c))
* **project landing page:** use metadata endpoint to get data from backend (DSP-1199) ([#400](https://www.github.com/dasch-swiss/dsp-app/issues/400)) ([5dde42f](https://www.github.com/dasch-swiss/dsp-app/commit/5dde42f2d5a1e2e47d5f60bc734d74200c425dea))
* **tests:** script to find ignored tests ([#396](https://www.github.com/dasch-swiss/dsp-app/issues/396)) ([9ca249d](https://www.github.com/dasch-swiss/dsp-app/commit/9ca249d35de895cd96d9bc08a82f3957f6945e8e))

### [4.2.1](https://www.github.com/dasch-swiss/dsp-app/compare/v4.2.0...v4.2.1) (2021-02-24)


### Bug Fixes

* **ontology:** bug fix in list property (DSP-1368) ([#390](https://www.github.com/dasch-swiss/dsp-app/issues/390)) ([2fb448e](https://www.github.com/dasch-swiss/dsp-app/commit/2fb448e5ae7d0a96d6e1edbd42717ea837371c20))

## [4.2.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.1.0...v4.2.0) (2021-02-22)


### Enhancements

* **list-editor:** add deletion functionality (DSP-1334) ([#378](https://www.github.com/dasch-swiss/dsp-app/issues/378)) ([34c74a6](https://www.github.com/dasch-swiss/dsp-app/commit/34c74a6474aead06f0ee822488df7d4a702385e8))
* **list-editor:** delete list root node (DSP-1356) ([#386](https://www.github.com/dasch-swiss/dsp-app/issues/386)) ([5d5eabf](https://www.github.com/dasch-swiss/dsp-app/commit/5d5eabf2521bd71a2b3055fc1f8b5b0c6ff043a5))
* **list-editor:** reposition a child node amongst its siblings (DSP-1340) ([#388](https://www.github.com/dasch-swiss/dsp-app/issues/388)) ([0a9be0e](https://www.github.com/dasch-swiss/dsp-app/commit/0a9be0ea8f73dfe72bf34bdc86c941bf7ac93c41))
* **ontology:** default language for property label ([#382](https://www.github.com/dasch-swiss/dsp-app/issues/382)) ([97230d1](https://www.github.com/dasch-swiss/dsp-app/commit/97230d1a3bba0ff27dc33674a47cfba126e19434))
* **ontology:** edit res class info (DSP-1209) ([#380](https://www.github.com/dasch-swiss/dsp-app/issues/380)) ([2debd03](https://www.github.com/dasch-swiss/dsp-app/commit/2debd036db2da4e224625ddb793133fb0fde5668))
* **ontology:** refactor list of properties in resource class (DSP-1360) ([#389](https://www.github.com/dasch-swiss/dsp-app/issues/389)) ([aa565b3](https://www.github.com/dasch-swiss/dsp-app/commit/aa565b3f5265cc0416e05282db400bfe9194836e))

## [4.1.0](https://www.github.com/dasch-swiss/dsp-app/compare/v4.0.0...v4.1.0) (2021-02-12)


### Documentation

* init mkdocs and move documentation from DSP-DOCS into DSP-APP repo (DSP-380) ([#379](https://www.github.com/dasch-swiss/dsp-app/issues/379)) ([07f5067](https://www.github.com/dasch-swiss/dsp-app/commit/07f50678c75d1da4cfc2c4792917b13840b5eaf6))


### Maintenance

* bumps DSP-JS to 1.3.0 and DSP-UI to 1.2.1 ([#374](https://www.github.com/dasch-swiss/dsp-app/issues/374)) ([7b795ee](https://www.github.com/dasch-swiss/dsp-app/commit/7b795ee56026fa3a9e2f44e9c43a4d3502b5d764))
* **deps:** bump socket.io from 2.3.0 to 2.4.1 ([#367](https://www.github.com/dasch-swiss/dsp-app/issues/367)) ([8133d87](https://www.github.com/dasch-swiss/dsp-app/commit/8133d876bb4f606293604a4a63111fddd8993e1a))


### Enhancements

* **list editor:** Adds support for editing lists (DSP-741) ([#365](https://www.github.com/dasch-swiss/dsp-app/issues/365)) ([5b6ee4b](https://www.github.com/dasch-swiss/dsp-app/commit/5b6ee4be19b1b900fcb58a789d1e2cff44cb79e6))
* **ontology:** update cardinality in resource class (DSP-1266) ([#377](https://www.github.com/dasch-swiss/dsp-app/issues/377)) ([5a766c1](https://www.github.com/dasch-swiss/dsp-app/commit/5a766c1db06d862b2edfba49347a659f4233d1c2))

## [4.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v3.0.0...v4.0.0) (2021-01-28)


### ⚠ BREAKING CHANGES

* set up the login page as a starting page (DSP-1292) (#370)
* **app+main:** comment out the search and everything related to resources (DSP-1291) (#371)

### Bug Fixes

* **dialog:** Diaolog box height issue fixed ([#358](https://www.github.com/dasch-swiss/dsp-app/issues/358)) ([15d1182](https://www.github.com/dasch-swiss/dsp-app/commit/15d11820ef7a3b063f2f706d9bfce7e51c9ea514))
* **routing:** bring back the route handler in main component (DSP-1303) ([#373](https://www.github.com/dasch-swiss/dsp-app/issues/373)) ([8492c1a](https://www.github.com/dasch-swiss/dsp-app/commit/8492c1acd23da73ed143e160388eb0080ff60b17))


### Maintenance

* update pr template (DSP-1189) ([#353](https://www.github.com/dasch-swiss/dsp-app/issues/353)) ([f348e70](https://www.github.com/dasch-swiss/dsp-app/commit/f348e70c4fa4dc0aeb2573aba4e1aa62fc1725a6))
* update the dsp-ui and dsp-js versions to the latest ([#364](https://www.github.com/dasch-swiss/dsp-app/issues/364)) ([66931f0](https://www.github.com/dasch-swiss/dsp-app/commit/66931f088d4a9ad07da219c4a6e8e81d39f4596e))


### Enhancements

* display metadata on project landing page (DSP-1065) ([#348](https://www.github.com/dasch-swiss/dsp-app/issues/348)) ([3012ef5](https://www.github.com/dasch-swiss/dsp-app/commit/3012ef5e767dea3a16c7ae380bf3f1a4b3385c9e))
* **error:** Server error handler (DSP-710) ([#355](https://www.github.com/dasch-swiss/dsp-app/issues/355)) ([d5b77bf](https://www.github.com/dasch-swiss/dsp-app/commit/d5b77bf89470d5bb63b7850ce1b98dbc02d87223))
* **new-resource-form:** make visible the required prop fields (DSP-1115) ([#342](https://www.github.com/dasch-swiss/dsp-app/issues/342)) ([5885b04](https://www.github.com/dasch-swiss/dsp-app/commit/5885b041c2c7c223277a50ccc0495872b1d099fe))
* **project landing page:** add copy to clipboard functionality (DSP-1248) ([#368](https://www.github.com/dasch-swiss/dsp-app/issues/368)) ([17bf71c](https://www.github.com/dasch-swiss/dsp-app/commit/17bf71c4502074264070bd513301139c43976a58))
* **select-resource-class:** allow accented character (DSP-1241) ([#363](https://www.github.com/dasch-swiss/dsp-app/issues/363)) ([8a2654b](https://www.github.com/dasch-swiss/dsp-app/commit/8a2654b75f3194292b2fada9239c29ffa44fe8db))


### refactor

* **app+main:** comment out the search and everything related to resources (DSP-1291) ([#371](https://www.github.com/dasch-swiss/dsp-app/issues/371)) ([50b1309](https://www.github.com/dasch-swiss/dsp-app/commit/50b13091e6437a68ea2a45bb7b50a4e655f5d85d))
* set up the login page as a starting page (DSP-1292) ([#370](https://www.github.com/dasch-swiss/dsp-app/issues/370)) ([46dfdbb](https://www.github.com/dasch-swiss/dsp-app/commit/46dfdbba13adff1dc40eb5bb8422a3093b1e8b74))

## [3.0.0](https://www.github.com/dasch-swiss/dsp-app/compare/v2.0.1...v3.0.0) (2020-12-18)


### ⚠ BREAKING CHANGES

* Prepare next big release (#350)

### Bug Fixes

* **header:** Replace search-panel with fulltext-search ([#313](https://www.github.com/dasch-swiss/dsp-app/issues/313)) ([d234fa7](https://www.github.com/dasch-swiss/dsp-app/commit/d234fa7be480f0769474c39ae39169d2ad3d4c4f))
* **node_modules:** Update dependencies ([#318](https://www.github.com/dasch-swiss/dsp-app/issues/318)) ([f85e4a2](https://www.github.com/dasch-swiss/dsp-app/commit/f85e4a2a0c727c7b44f5659b05d11d139fb26236))
* **project:** Bug fix in project view when not logged-in ([#339](https://www.github.com/dasch-swiss/dsp-app/issues/339)) ([ce5acf1](https://www.github.com/dasch-swiss/dsp-app/commit/ce5acf11b28309674e75fdaf15ead60dbb4bcc96))
* **workspace:** Fix broken link ([#306](https://www.github.com/dasch-swiss/dsp-app/issues/306)) ([52b324d](https://www.github.com/dasch-swiss/dsp-app/commit/52b324db05a6fb62675e43733b1f5bc19f99f29f))
* Open external link in new tab ([#297](https://www.github.com/dasch-swiss/dsp-app/issues/297)) ([99f188e](https://www.github.com/dasch-swiss/dsp-app/commit/99f188ece067d509e6f177e259bbb97b2d49983a))
* Replaced reset buttons with cancel button ([#284](https://www.github.com/dasch-swiss/dsp-app/issues/284)) ([1481018](https://www.github.com/dasch-swiss/dsp-app/commit/14810180c63cf3a44f1f3950105ffb87db335c02))
* Update docker environment ([#294](https://www.github.com/dasch-swiss/dsp-app/issues/294)) ([db6d277](https://www.github.com/dasch-swiss/dsp-app/commit/db6d277cdf5bbb5372a63e64eeb7b53684338eff))


### Documentation

* Update README ([#292](https://www.github.com/dasch-swiss/dsp-app/issues/292)) ([fa72ee1](https://www.github.com/dasch-swiss/dsp-app/commit/fa72ee1efc3da54c7f04f23ddd6c7513a607cc53))


### Enhancements

* Prepare next big release ([#350](https://www.github.com/dasch-swiss/dsp-app/issues/350)) ([6a39180](https://www.github.com/dasch-swiss/dsp-app/commit/6a391800c09684ae79b9a88dc31a6f1f75c54716))
* **header:** display form link when the session is active ([#332](https://www.github.com/dasch-swiss/dsp-app/issues/332)) ([d609bd5](https://www.github.com/dasch-swiss/dsp-app/commit/d609bd506e08fe86a84af74b6c7fcaf7362fde84))
* **header+dialog:** create button in the header + dialog box ([#320](https://www.github.com/dasch-swiss/dsp-app/issues/320)) ([5e4890d](https://www.github.com/dasch-swiss/dsp-app/commit/5e4890d55f1b2e8d9cff030ea2481344ac004e6f))
* **PR:** Add template for PRs ([#305](https://www.github.com/dasch-swiss/dsp-app/issues/305)) ([1468ee1](https://www.github.com/dasch-swiss/dsp-app/commit/1468ee1daec724ece8c84e96b3a53854577a16d9))


### Maintenance

* **ci:** Update package-name in gh actions workflow ([#352](https://www.github.com/dasch-swiss/dsp-app/issues/352)) ([3d9bb13](https://www.github.com/dasch-swiss/dsp-app/commit/3d9bb13b6a0fd8ab9a57d1e11e6ce77be7ae2433))
* Update js- and ui-lib version ([#293](https://www.github.com/dasch-swiss/dsp-app/issues/293)) ([5409d9b](https://www.github.com/dasch-swiss/dsp-app/commit/5409d9bdb2f72b2f269ba0a7ba039d3cbcae472b))
