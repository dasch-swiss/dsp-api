# Changelog

## [41.5.0](https://github.com/dasch-swiss/dsp-api/compare/v41.4.1...v41.5.0) (2026-12-23)


### Maintenances

* **admin:** Write the top-left correction queries as sparql templates (DEV-7309) ([9fe06c7](https://github.com/dasch-swiss/dsp-api/commit/9fe06c7c5f49ca9ecc95c09abdac5a56db6f5326))
* **build-toolchain:** Fetch Maven artifacts from a Maven Central mirror first (DEV-8604) ([2ecb3a4](https://github.com/dasch-swiss/dsp-api/commit/2ecb3a496bcf440f3f9e006c24b19398a52ce669))
* **ci:** Serve PR previews from one host through a preview router (DEV-8582) ([5b9da6b](https://github.com/dasch-swiss/dsp-api/commit/5b9da6be8a439404960ba5a2af73a95ba88bee3d))
* **ci:** Submit Bazel's Maven dependencies to the dependency graph ([0097703](https://github.com/dasch-swiss/dsp-api/commit/0097703382f0b49e11baa8f7ab397308ba5a085c))
* **common:** Drop RDF4J SparqlBuilder from webapi (DEV-7309) ([ac49792](https://github.com/dasch-swiss/dsp-api/commit/ac497923e3e019c05bfb2bda43b55e15af686734))
* **deps:** Add the Nimbus OAuth 2.0 / OpenID Connect SDK (DEV-8626) ([1231de4](https://github.com/dasch-swiss/dsp-api/commit/1231de4599d6e38e563326c195f44487b557b849))
* **deps:** Remove ehcache (DEV-8598) ([00fe3fb](https://github.com/dasch-swiss/dsp-api/commit/00fe3fbf7240744f398a11bdcd12e43671c6cedb))
* **infrastructure:** Back the in-memory caches with a JDK LRU map (DEV-8598) ([946b687](https://github.com/dasch-swiss/dsp-api/commit/946b687280b88e212387c0a2da160cec13599ee7))
* **ontology:** Write the usage check queries as sparql templates (DEV-7309) ([1ef1a3b](https://github.com/dasch-swiss/dsp-api/commit/1ef1a3b283878fc3f8f6c3b865a9f6a029e66efd))
* **resources:** Write the list usage queries as sparql templates (DEV-7309) ([eaa8a5c](https://github.com/dasch-swiss/dsp-api/commit/eaa8a5ce2fb752653328f48d3dc6a0625b4f7afc))
* **resources:** Write the resource insert query as a sparql template (DEV-7308) ([699c452](https://github.com/dasch-swiss/dsp-api/commit/699c452c255e570f238bc428338cf25e7fba12f0))
* **resources:** Write the value insert query as a sparql template (DEV-7308) ([5ad0cde](https://github.com/dasch-swiss/dsp-api/commit/5ad0cdec9266e31bda3a8e79d1bad79d0d29c234))
* **search:** Write the built-in Gravsearch queries as sparql templates (DEV-7309) ([4ad4f05](https://github.com/dasch-swiss/dsp-api/commit/4ad4f0570a740c80e2cdbc09b2d2dae644412179))
* **standoff:** Keep the XSLT and mapping caches in zio-cache (DEV-8598) ([253422d](https://github.com/dasch-swiss/dsp-api/commit/253422db4cf2d1a2ef6d651018a9f9cd7f8c0c87))
* **triplestore:** Accept only rendered queries in TriplestoreService (DEV-7309) ([6fc46ff](https://github.com/dasch-swiss/dsp-api/commit/6fc46ff3619a97f16a42773d6494cdca70fc4055))


### Documentation

* **security:** Map the edu-ID sign-in in ARCH-MAP.md and name public_id (DEV-8626) ([fc9de24](https://github.com/dasch-swiss/dsp-api/commit/fc9de242f402fb2a1b4161ed93c114ca3e7a811e))
* **sparql-builder:** Describe the sparql interpolator as the only query style (DEV-7309) ([b16b7c2](https://github.com/dasch-swiss/dsp-api/commit/b16b7c2407fdb7e862d6b69d19ebf012f62ee664))


### Enhancements

* **ontology:** System admins lift a project's description property to knora-base:hasDescription (DEV-7437) ([49007c3](https://github.com/dasch-swiss/dsp-api/commit/49007c39715842c8918a5d78e7457c4a381bbf8a))
* **security:** Add the edu-ID OIDC client behind the allow-edu-id-login flag (DEV-8626) ([543a1e7](https://github.com/dasch-swiss/dsp-api/commit/543a1e7fcdf7a411807e7d72f297e4e527b728ed))
* **security:** Show a user the claims of their last edu-ID sign-in (DEV-8626) ([9b18eb2](https://github.com/dasch-swiss/dsp-api/commit/9b18eb2759357c37e834c74db219e49072fcf345))
* **security:** Sign in with edu-ID through the /oidc routes (DEV-8626) ([811267e](https://github.com/dasch-swiss/dsp-api/commit/811267e52fb63e125fa97b0f6c113548fee558bd))


### Bug Fixes

* **admin:** Keep the user, project and group caches coherent with writes (DEV-8508) ([6d32d1f](https://github.com/dasch-swiss/dsp-api/commit/6d32d1ff7aeef3423329caad54580de9180eee97))
* **admin:** Serve no stale cached user after a user IRI replacement (DEV-8599) ([0b33b90](https://github.com/dasch-swiss/dsp-api/commit/0b33b901d8c5ff71150ca3af43aef2b33d93a444))
* **deps:** Pin Jackson 3 at 3.2.4, past seven advisories ([0c45365](https://github.com/dasch-swiss/dsp-api/commit/0c453653e824b6b47ff982195722486b97ce292f))
* **resources:** End the read of a resource whose region previews form a cycle (DEV-8585) ([65e7857](https://github.com/dasch-swiss/dsp-api/commit/65e7857cc2428aa5e99382fc643639444a81db91))
* **security,ingest:** Keep a logged-out token rejected until it expires (DEV-8595) ([80028a4](https://github.com/dasch-swiss/dsp-api/commit/80028a47a34e26371648f05a27518d77fe567a1d))
* **standoff:** Answer 400, not 500, for client errors in standoff mappings (DEV-8606) ([9932111](https://github.com/dasch-swiss/dsp-api/commit/993211188600f8835c54846f75176ac661e4a422))

## [41.4.1](https://github.com/dasch-swiss/dsp-api/compare/v41.4.0...v41.4.1) (2026-12-15)


### Maintenances

* **ci:** Post a DSP-APP release to Google Chat despite the skipped change check (DEV-8574) ([94266e3](https://github.com/dasch-swiss/dsp-api/commit/94266e3d876ef7ed3029477def2c574c0ff0faad))
* **ci:** Run no app suite for a non-CI app workflow or the app docs alone (DEV-8573) ([fbcf7e5](https://github.com/dasch-swiss/dsp-api/commit/fbcf7e55b5b36381dcb1c4f5fea781265be5a188))


### Documentation

* **admin:** Say the list candelete route answers for any list node (DEV-8154) ([da4bb14](https://github.com/dasch-swiss/dsp-api/commit/da4bb14b7b6d2e8a68e1d21d276e45ac28fd35fb))

## [41.4.0](https://github.com/dasch-swiss/dsp-api/compare/v41.3.0...v41.4.0) (2026-12-14)


### Maintenances

* **ci:** Delete a PR's app preview on close whatever its final diff (DEV-8553) ([1d94247](https://github.com/dasch-swiss/dsp-api/commit/1d942470e53e9f570f920e47870cff84f7080593))
* **ci:** Deploy no app preview from a draft PR or a title or body edit (DEV-8553) ([24a42d1](https://github.com/dasch-swiss/dsp-api/commit/24a42d1674245aae49f9b793e6671c6ab406dd49))


### Enhancements

* **resources:** Accept an elevation as POINT Z on geolocation values (DEV-8499) ([423f413](https://github.com/dasch-swiss/dsp-api/commit/423f413302d516b5a93a67e99ea98523099e1322))

## [41.3.0](https://github.com/dasch-swiss/dsp-api/compare/v41.2.0...v41.3.0) (2026-12-14)


### Maintenances

* **build-toolchain:** Keep the dev shell's PATH out of Linux action keys (DEV-8493) ([eaae633](https://github.com/dasch-swiss/dsp-api/commit/eaae6336bdd06fe135384478b8d3fad39dd256c9))
* **build-toolchain:** Lint the app's agent docs in just check (DEV-8496) ([4adc241](https://github.com/dasch-swiss/dsp-api/commit/4adc241958f764768405b6e120b1ba587700fba8))
* **build-toolchain:** Run openapi_files_test in just test-unit ([2f62033](https://github.com/dasch-swiss/dsp-api/commit/2f62033774add24238bdb07523bc4a6f7e4b32fd))
* **ci:** Call the preparation action by local path, so every action ref is a SHA pin (DEV-8494) ([91a8cb2](https://github.com/dasch-swiss/dsp-api/commit/91a8cb25a3ab4ab731c04b6c69cc81b803995137))
* **ci:** Drop the app's npm-era agent permissions, and the Pixeleye required-check claim (DEV-8496) ([18ffb25](https://github.com/dasch-swiss/dsp-api/commit/18ffb2577de2056c61933d2754854f69d3037e93))
* **ci:** Let Dependabot move the SHA-pinned actions monthly (DEV-8494) ([5e0e214](https://github.com/dasch-swiss/dsp-api/commit/5e0e2147eb72a998f637f5f22f3f8abf9e8683d8))
* **ci:** Pin every external GitHub Action to a commit SHA (DEV-8494) ([1caeaeb](https://github.com/dasch-swiss/dsp-api/commit/1caeaeb806b1b2cd920cf427ae4718f83ccce1de))
* **ci:** Post release notifications to Google Chat with curl, not actions (DEV-8494) ([83335e6](https://github.com/dasch-swiss/dsp-api/commit/83335e6c67ce812f7da1dbf5ae5382d9c7f9360a))
* **ci:** Remind agents to curate a PR when it leaves draft, not to lint it (DEV-8223) ([2f800fa](https://github.com/dasch-swiss/dsp-api/commit/2f800fab6e71127e50e4522484177a4c72fda47d))
* **ci:** Run no suite on a draft PR, and the full run when it leaves draft (DEV-8224) ([afd4b9e](https://github.com/dasch-swiss/dsp-api/commit/afd4b9e85b9e10460dd150ec2dc9b5f565fdd2a2))
* **ci:** Run no suite on release-please PRs or on the app's and dsp-js's release merges (DEV-8493) ([4df19bb](https://github.com/dasch-swiss/dsp-api/commit/4df19bb7fe5d61b81370557b4ee9e9faab6abcfa))
* **ci:** Skip the API suites and the API image on main pushes that cannot affect them (DEV-8493) ([c5921e9](https://github.com/dasch-swiss/dsp-api/commit/c5921e9885a769de5a0045067f8655d7d8a6a702))
* **frontend:** Remove the files the move left behind in frontend/ (DEV-8496) ([58ec3d2](https://github.com/dasch-swiss/dsp-api/commit/58ec3d2a6e99749ec0565018bd34455b0f4091f7))
* **release:** Keep the app's and dsp-js's release commits out of the API changelog (DEV-8492) ([26f3302](https://github.com/dasch-swiss/dsp-api/commit/26f33029d076f801ac77ece3429e8d8442703b85))


### Documentation

* **admin:** Plan and journal for the per-project resource descriptions setting (DEV-8161) ([bfbb0d4](https://github.com/dasch-swiss/dsp-api/commit/bfbb0d45680c79c080307c577d1b024c2669042c))
* **ci:** Add the plan to skip the API suites and image on main pushes that cannot affect them (DEV-8493) ([fe75d8c](https://github.com/dasch-swiss/dsp-api/commit/fe75d8ca881f976c3a00efec3adcf45bea57739c))
* **docs:** Document image_header_unreadable and the BigTIFF pixel limit (DEV-8478) ([0f65512](https://github.com/dasch-swiss/dsp-api/commit/0f65512abefb58c7b05a2e5c527edbab38cf9e9a))
* **docs:** Move the commit conventions to docs/ and drop the append-only ADR rule (DEV-8186) ([53c1a92](https://github.com/dasch-swiss/dsp-api/commit/53c1a92521cbb3c6533285c0b5b0db82f9e1f94a))
* **docs:** Point the root docs at the app under frontend/ (DEV-8496) ([e795535](https://github.com/dasch-swiss/dsp-api/commit/e795535b2117e3b1f986964e93bd59327bc7036e))
* **docs:** Record provider contracts, gateways and the Bulk Import saga (DEV-8186) ([86a63cb](https://github.com/dasch-swiss/dsp-api/commit/86a63cb768700337b0e9e516a57237ab905698d3))
* **frontend:** Name only public repositories in frontend ADR-0007 (DEV-8186) ([3cd162c](https://github.com/dasch-swiss/dsp-api/commit/3cd162c173fffa2a7554b978a17880c19a7e864a))


### Enhancements

* **admin:** Store a per-project setting for whether resource descriptions are switched on (DEV-8161) ([d3c3f6a](https://github.com/dasch-swiss/dsp-api/commit/d3c3f6a20b71730816718a47e8dee0400bbac34b))
* **project:** Let system admins switch resource descriptions on for a project (DEV-8164) ([9751b24](https://github.com/dasch-swiss/dsp-api/commit/9751b2477d3076d1f86ce2064abaf5c26973a654))


### Bug Fixes

* **ingest:** Apply the pixel limit to BigTIFFs and reject unreadable headers when it is set (DEV-8478) ([616091e](https://github.com/dasch-swiss/dsp-api/commit/616091efc5b64d4e2082d1e977f8e9506177a1b6))
* **sipi:** Pin sipi v11.0.0 ([fdf21b1](https://github.com/dasch-swiss/dsp-api/commit/fdf21b1a907bd1442f39ae25d3334e0634c8e450))


### Performance Improvements

* **build-toolchain:** Read the stamped BuildInfo values at runtime ([01c7da8](https://github.com/dasch-swiss/dsp-api/commit/01c7da8e9cac19a05701a2ebb02d48462401634d))
* **ci:** Capture the Pixeleye snapshots in shards on the NativeLink workers ([1c2f280](https://github.com/dasch-swiss/dsp-api/commit/1c2f28061e122c3593b5d2d08311721e16342569))
* **ci:** Capture the Pixeleye snapshots with Playwright and upload them in batches ([60f9a74](https://github.com/dasch-swiss/dsp-api/commit/60f9a741d0bfa636df7fcff114443389a762f7d4))
* **resources:** Scope the erase-resource query to the project graph (DEV-8531) ([f8cc8d3](https://github.com/dasch-swiss/dsp-api/commit/f8cc8d3613c1be64e8f2aa11fa843e834c268c01))


### Tests

* **build-tooling:** Serve pdf.js's worker from the Storybook ([48c53b5](https://github.com/dasch-swiss/dsp-api/commit/48c53b52db5cf6f9f15682cdc2d3a10c62bcf6b5))
* **resources,testkit:** Run the batch resources spec and require @RunWith in the guides (DEV-8222) ([9b98f6c](https://github.com/dasch-swiss/dsp-api/commit/9b98f6c18d1ccd1c3edff19640a21e2c6f0e3b77))

## [41.2.0](https://github.com/dasch-swiss/dsp-api/compare/v41.1.0...v41.2.0) (2026-12-07)


### Maintenances

* **api:** Share the OpenAPI render and make its examples constant (DEV-8149) ([2b2b309](https://github.com/dasch-swiss/dsp-api/commit/2b2b3094881e7f5e8610cf2a7e93a8a7c328c035))
* **build-toolchain:** Build the app from the root Bazel module (DEV-8148) ([5eedf84](https://github.com/dasch-swiss/dsp-api/commit/5eedf846d77a28559c2617afbae38c2cd26041c2))
* **build-toolchain:** Build the test images and the tests in one Bazel invocation (DEV-8138) ([170ddf1](https://github.com/dasch-swiss/dsp-api/commit/170ddf1e66b1cd8982be030e3f14eca3a2415834))
* **build-toolchain:** Move to Bazel 9.3.1 with dsp-app's bazel_skylib and platforms versions (DEV-7931) ([717bcb3](https://github.com/dasch-swiss/dsp-api/commit/717bcb3bc21b32dffd8d9da045c8f314f1d449a2))
* **build-toolchain:** Run the scalafmt format checks against the remote cache (DEV-8138) ([26b4b5c](https://github.com/dasch-swiss/dsp-api/commit/26b4b5c364590640529372f438d65fa7609dd03f))
* **ci:** Converge the bazel-rbe action with dsp-app's (DEV-7932) ([6b34d20](https://github.com/dasch-swiss/dsp-api/commit/6b34d2073857057c68f1ea03dae82d690cf154b3))
* **ci:** Key the Bazel repository cache on every download pin and save it from one job (DEV-8138) ([27edad3](https://github.com/dasch-swiss/dsp-api/commit/27edad3e57b07e79ecbcc03eeaa78db57125a33c))
* **ci:** Release, publish and deploy the app from dsp-api (DEV-8148) ([93b43b2](https://github.com/dasch-swiss/dsp-api/commit/93b43b2624dcfdf9c63ab6341c5ff58c08ff4433))
* **ci:** Remove the app's OpenAPI spec sync and its bot approval (DEV-8149) ([ed6617c](https://github.com/dasch-swiss/dsp-api/commit/ed6617c3fbf9888fc4a6b4b3a84a175f1855626e))
* **ci:** Run only the checks a change can affect (DEV-8178) ([1bb214a](https://github.com/dasch-swiss/dsp-api/commit/1bb214a8b9f8a0a6d47a3142d0cbacfb8bdca966))
* **ci:** Run the app's CI and bot workflows from dsp-api (DEV-8148) ([5f0f1bc](https://github.com/dasch-swiss/dsp-api/commit/5f0f1bcae095d12f28399514197d22aca06d1370))
* **ci:** Run the app's unit tests and E2E for a change to the API (DEV-8149) ([d1bc327](https://github.com/dasch-swiss/dsp-api/commit/d1bc3277620393ab099c4aeb01c099ba16404580))
* **ci:** Skip the API test jobs for a PR that touches only frontend/ (DEV-8062) ([d92beea](https://github.com/dasch-swiss/dsp-api/commit/d92beea47d3b7a692af9e7efafb1ab1dbfc74636))
* **frontend:** Add the script that rebuilds the dsp-app import (DEV-7930) ([d906ce5](https://github.com/dasch-swiss/dsp-api/commit/d906ce5ad454ec04bf23f46cae6129ee7cd5655d))
* **frontend:** Run the app's commands from frontend/ in the root flake's shell (DEV-8148) ([d81b1a7](https://github.com/dasch-swiss/dsp-api/commit/d81b1a7eec77b58d9b4d634253b1308b7c4aa77e))
* **fuseki:** Keep the Fuseki image digest stable across releases (DEV-8190) ([4fcf3d6](https://github.com/dasch-swiss/dsp-api/commit/4fcf3d6b8c70e40a05eb76134ae0f861244eab79))
* **ingest:** Give the /info example constant values (DEV-8149) ([df53a5c](https://github.com/dasch-swiss/dsp-api/commit/df53a5cdb3746ef86259e57c36814cef59b607dc))
* **main:** Release dsp-app 14.4.0 ([e9ccd46](https://github.com/dasch-swiss/dsp-api/commit/e9ccd460dd95044279827ef0f877a6f8edafd2d0))


### Documentation

* **api:** Tell endpoint authors that the app's client is generated from their spec (DEV-8149) ([950e647](https://github.com/dasch-swiss/dsp-api/commit/950e6471168f39565116cabb963bc4f113066ceb))
* **docs:** Plan the app's client and E2E from the same commit (DEV-8149) ([e0da479](https://github.com/dasch-swiss/dsp-api/commit/e0da479849cb79dad069d5e014daedc2d1f861c2))
* **docs:** Plan the move of dsp-app into dsp-api under frontend/ (DEV-7930) ([be48f8a](https://github.com/dasch-swiss/dsp-api/commit/be48f8a46f87948968b64effb346be75e44378fa))
* **frontend:** Describe the client and E2E built from the same commit (DEV-8149) ([78c869f](https://github.com/dasch-swiss/dsp-api/commit/78c869f7cde64fae8c46d80d63f8bad3ff567eaa))
* **frontend:** Point readers and agents at the app in frontend/ (DEV-8148) ([f58ad5d](https://github.com/dasch-swiss/dsp-api/commit/f58ad5de57b7adb97197b5db40c1cfae8c21af54))


### Enhancements

* **api:** Emit the OpenAPI spec from a Bazel target (DEV-8149) ([07e5b89](https://github.com/dasch-swiss/dsp-api/commit/07e5b8990c4c1ec692509b88ca3f5b3eac89ae00))
* **app,api:** Answer 503 with Retry-After while Fuseki is unreachable (DEV-8190) ([9403094](https://github.com/dasch-swiss/dsp-api/commit/9403094f40325b1dae240eeb1e3e0ccfdaa53074))
* **app:** Drain running requests and refuse new ones while the API stops (DEV-8190) ([c0b5ea5](https://github.com/dasch-swiss/dsp-api/commit/c0b5ea5325b39268a439bcd3d2854b53bfde10a0))
* **ingest:** Clean up leftover temp folders when the API starts (DEV-8190) ([0b9a9b0](https://github.com/dasch-swiss/dsp-api/commit/0b9a9b0111a5fa9e011a31013b21d4db67183942))
* **search:** Scope Lucene lookups to the projects of the query's resource classes (DEV-8172) ([f669782](https://github.com/dasch-swiss/dsp-api/commit/f6697829fada0d4cc050efdecd4fe789c52ea2b7))
* **triplestore:** Track whether Fuseki is reachable (DEV-8190) ([ff824da](https://github.com/dasch-swiss/dsp-api/commit/ff824dabea44ccaa8749564881675f35c0060190))


### Bug Fixes

* **ingest:** Remove a half-ingested asset when the ingest is interrupted (DEV-8190) ([d739086](https://github.com/dasch-swiss/dsp-api/commit/d73908657353173a4139fa1c8668bb2968f3ec06))
* **search:** Reject a Gravsearch class that is not a class of this server (DEV-8169) ([7296371](https://github.com/dasch-swiss/dsp-api/commit/72963712009c3ae6842f49828bc854e554962b27))


### Performance Improvements

* **search:** Let a UNION of Lucene-anchored branches lead the prequery group (DEV-7913) ([f8effb7](https://github.com/dasch-swiss/dsp-api/commit/f8effb7f2d5d3a0b91339d6bb038e9cbbe9c3daa))


### Tests

* **dsp-app-e2e:** Run the app's E2E against the images built from the same checkout (DEV-8149) ([5b0c7a9](https://github.com/dasch-swiss/dsp-api/commit/5b0c7a991bc68a2c0c1dfc0a0140bf7a085b4d02))
* **testkit,app:** Stop each E2E spec's server without Netty's 2 s shutdown quiet period (DEV-8138) ([205329a](https://github.com/dasch-swiss/dsp-api/commit/205329aba4cb0f7080e5f735e26b6957a2caaf8b))
* **testkit,test-it,test-e2e:** Hash the test users' passwords at bcrypt cost 4 (DEV-8145) ([73dcf82](https://github.com/dasch-swiss/dsp-api/commit/73dcf821c0e70c671eed489bf047839c5c8d7268))

## [41.1.0](https://github.com/dasch-swiss/dsp-api/compare/v41.0.0...v41.1.0) (2026-11-30)


### Maintenances

* **ci:** Check one commit per scope per slice, at most 100 per PR ([5e3ef20](https://github.com/dasch-swiss/dsp-api/commit/5e3ef20d619e6544bdc361ba84737da1f37e0d84))


### Documentation

* **admin:** Record the stored predicate of a file value's filename (DEV-8096) ([7551475](https://github.com/dasch-swiss/dsp-api/commit/75514755a324b49518c6115ca424f6443c4ed967))
* **app:** Record that a tapir defect skips endpoint interceptor headers (DEV-8106) ([987c702](https://github.com/dasch-swiss/dsp-api/commit/987c70269a18888e1e5a43a9995c762cfb8fba62))
* **build-toolchain:** Document the rules_oci "credentials not found" pull failure ([e476a8a](https://github.com/dasch-swiss/dsp-api/commit/e476a8a4a101f83ce4020ab32451389fe6db7044))
* **ci:** Align the commit conventions with dsp-repository ([e105a9a](https://github.com/dasch-swiss/dsp-api/commit/e105a9a1c651f84c7a5e435f4804a374f3f6fe30))
* **docs:** Keep learnings in docs/learnings/, outside the docs site ([0f12b30](https://github.com/dasch-swiss/dsp-api/commit/0f12b307dbad782680545d3d873a1d3df4f24d65))
* **docs:** Require a Docker-compatible runtime, not Docker Desktop ([6a4c268](https://github.com/dasch-swiss/dsp-api/commit/6a4c2681a82e71ac2193a04b699e2952cd749f5b))
* **ingest:** Record why upload temp folders need a unique ID (DEV-8100) ([72dc4c8](https://github.com/dasch-swiss/dsp-api/commit/72dc4c8bc7866349ecf66316b24a06f9903f2470))
* **sipi:** Record the Git LFS pointer check for a sipi image (DEV-8099) ([c184cdf](https://github.com/dasch-swiss/dsp-api/commit/c184cdf5f19222ee702775305c4d80a5d594502c))
* **standoff:** Record why validateAndEscapeIri rejects Wayback URLs (DEV-8095) ([0ba0bd3](https://github.com/dasch-swiss/dsp-api/commit/0ba0bd3680767c6055376f252d54d4c26989c5f5))


### Enhancements

* **admin:** Find a project's unreferenced assets (DEV-8096) ([b85e1ba](https://github.com/dasch-swiss/dsp-api/commit/b85e1bae0ef6d1de40a7d5d321f0c571b10c36d2))
* **api:** Report a project's unreferenced assets (DEV-8096) ([c3ea372](https://github.com/dasch-swiss/dsp-api/commit/c3ea372f2b0f116a03c0d8e370a6dfab0bfb0054))
* **export:** Export a chosen set of resources (DEV-8047) ([65c87b7](https://github.com/dasch-swiss/dsp-api/commit/65c87b76474c7e27897d3869d87f6f92b0427548))
* **ingest:** List the files a bulk ingest failed on, with the reason (DEV-8130) ([d968e41](https://github.com/dasch-swiss/dsp-api/commit/d968e412b14ad4bdd88aa6f5446da2ebfac61ad4))
* **resources:** Apply a bulk edit in one request with a batch route (DEV-8048) ([3d4a075](https://github.com/dasch-swiss/dsp-api/commit/3d4a075794cb27e16aaae1f3a5c68353b709775c))
* **resources:** Route v2 resource and value writes through the object-access gate (DEV-7727, DEV-7730) ([6db5144](https://github.com/dasch-swiss/dsp-api/commit/6db51448d36b7837704fd296b361a9270e0f789e))


### Bug Fixes

* **app:** Close the connection when a streamed upload's logic fails (DEV-8106) ([ef141d4](https://github.com/dasch-swiss/dsp-api/commit/ef141d49502759519fed54470855fcb6be5c5c73))
* **ingest:** Answer ingest failures with a structured error body (DEV-8105, DEV-8123) ([f546f41](https://github.com/dasch-swiss/dsp-api/commit/f546f411c38152f5c47deb065c84bebbecce1ba1))
* **ingest:** Answer sipi failures with 422 or 500 and sipi's error code (DEV-8105) ([b66acc3](https://github.com/dasch-swiss/dsp-api/commit/b66acc39a9fe94999743204b487583c1305a6684))
* **ingest:** Give every upload its own temporary folder (DEV-8100) ([3c5807c](https://github.com/dasch-swiss/dsp-api/commit/3c5807c8f029c7365b093b67aea750ce94167427))
* **ingest:** Reject images above the pixel limit before conversion (DEV-8101) ([07a4a70](https://github.com/dasch-swiss/dsp-api/commit/07a4a70a172b83bb8bfe140debfc3c5e76e3ce89))
* **ingest:** Say why an upload's filename or file type is rejected (DEV-8094) ([a67669c](https://github.com/dasch-swiss/dsp-api/commit/a67669c3f891cf6c06d1c895bd1eda4911abb288))
* **ontology:** Accept the placeholder license in the bulk data import (DEV-8079) ([90547bb](https://github.com/dasch-swiss/dsp-api/commit/90547bb94438f89f01a8c48a3b7424bb506bfdc9))
* **resources,common:** Say that a text value is empty (DEV-8098) ([c00e317](https://github.com/dasch-swiss/dsp-api/commit/c00e31737bc41333fd5ee4fbb684d16a09453f00))
* **resources:** Name the property in the value erase success message ([950b715](https://github.com/dasch-swiss/dsp-api/commit/950b715c3fc478d8913ec49656549377cdf827ae))
* **sipi:** Pin sipi v10.2.0, whose binary has no Git LFS pointer text (DEV-8099) ([1b08953](https://github.com/dasch-swiss/dsp-api/commit/1b0895354c523e20c0a2dd1a5fddec64cf7b7878))
* **standoff:** Accept Wayback Machine URLs in standoff links (DEV-8095) ([e12285d](https://github.com/dasch-swiss/dsp-api/commit/e12285dbc094e57b5bf136077fe5c0f48d9d56d5))
* Treat a property whose values were all deleted as empty in batch edits (DEV-8048) ([0c8159e](https://github.com/dasch-swiss/dsp-api/commit/0c8159eb8032035bbc1d05aa9e872afd2ef4beca))


### Performance Improvements

* **resources:** Keep stored-XML resource reads correlated with LATERAL (DEV-8129) ([47e5fda](https://github.com/dasch-swiss/dsp-api/commit/47e5fdac267971deda36d157d58374dd2ad56e9b))


### Tests

* **security:** Give each authorization matrix project its own shortcode ([c9c0c2b](https://github.com/dasch-swiss/dsp-api/commit/c9c0c2b237677e888cc0ba3568f2588e26dddb94))
* **security:** Let the denied cells of an authorization matrix row share one target ([9fcfb6e](https://github.com/dasch-swiss/dsp-api/commit/9fcfb6ea9dfcafff818705b62b4fd7682f1b204b))

## [41.0.0](https://github.com/dasch-swiss/dsp-api/compare/v40.7.0...v41.0.0) (2026-11-23)


### ⚠ BREAKING CHANGES

* **ingest:** the dsp-ingest image and service are gone. Ingest is served by dsp-api under /ingest/ and configured with INGEST_* variables; KNORA_WEBAPI_DSP_INGEST_BASE_URL, _EXTERNAL_BASE_URL and _ASSET_DIR are removed.

### Maintenances

* **api:** Enforce the one-way dependency on slice/api (DEV-7643) ([7e8858d](https://github.com/dasch-swiss/dsp-api/commit/7e8858de0970b71d1ac563763a2e26508a5bc245))
* **ci:** Add eng.yaml (DEV-7643) ([faddfd3](https://github.com/dasch-swiss/dsp-api/commit/faddfd3b0c730f84d8cc4b17d569b5ed868991a6))


### Documentation

* **docs:** Add a security policy and .env.example, fix agent docs (DEV-7643) ([7b38b10](https://github.com/dasch-swiss/dsp-api/commit/7b38b105b2a91e650d34c5088ca419fa59584897))
* **docs:** Align the convention docs with each other and the code ([65d173f](https://github.com/dasch-swiss/dsp-api/commit/65d173f414e50e3d451a4ce88cc81ff1ca453c45))
* **docs:** Rename the conventions doc and fix references to renamed docs ([52dee11](https://github.com/dasch-swiss/dsp-api/commit/52dee11d8fb679ee2d1b56ea6326f98ab86366b5))
* **docs:** Triage the agent-readiness baseline gaps (DEV-7643) ([1a3d210](https://github.com/dasch-swiss/dsp-api/commit/1a3d210906e9b588cd5ed89ad47b0f650f394041))
* **observability:** Link the Gravsearch dashboard from the trace runbook (DEV-6673) ([689bb22](https://github.com/dasch-swiss/dsp-api/commit/689bb226e2779a9f1cfd673a79904fdfc771e38a))
* **search:** Mark the ResourceSearch port split as a target (DEV-7643) ([8d6c38f](https://github.com/dasch-swiss/dsp-api/commit/8d6c38f5642b8ee1a4b73658ce64d70165437ff6))


### Enhancements

* **export:** Let a trusted service export projects without a user account (DEV-7936) ([8010435](https://github.com/dasch-swiss/dsp-api/commit/801043531b83de189fc443a6bf5a58a5725ef099))
* **export:** Validate bulk imports against the project ontology (DEV-7290) ([b32eca1](https://github.com/dasch-swiss/dsp-api/commit/b32eca1ed48b114a66f38b2ffb6903e618241477))
* **ingest:** Serve ingest from dsp-api under /ingest/ ([d958ce0](https://github.com/dasch-swiss/dsp-api/commit/d958ce0825c14240a87b80eda0ba6e0df6a1725b))
* **standoff:** Serve the stored XML of formatted text values (DEV-7810) ([58879fb](https://github.com/dasch-swiss/dsp-api/commit/58879fba982e8274eaf91843e9a5b296d13fc189))


### Bug Fixes

* **app,fuseki:** Run the amd64 images on Temurin 25.0.5.1 to fix Java4Shell (DEV-7966) ([76fb25b](https://github.com/dasch-swiss/dsp-api/commit/76fb25bb33169b647c67b1af960ef638eaec18f7))
* **deps:** Bump vulnerable Maven dependencies flagged by Dependabot ([8270884](https://github.com/dasch-swiss/dsp-api/commit/827088497cfb6355ff320d8a88b6604abb9371f1))
* **resources:** Reject a link that already exists with 400 instead of 500 (DEV-7755) ([7de9cc1](https://github.com/dasch-swiss/dsp-api/commit/7de9cc1afffaba59a206f871164d40d660610955))

## [40.7.0](https://github.com/dasch-swiss/dsp-api/compare/v40.6.1...v40.7.0) (2026-11-16)


### Maintenances

* **build-toolchain:** Bound Bazel worker and server memory on developer machines ([3d70005](https://github.com/dasch-swiss/dsp-api/commit/3d70005998866ddfee42be1baf487b25c601a19b))
* **build-toolchain:** Share a disk cache across local checkouts and worktrees ([e6d783a](https://github.com/dasch-swiss/dsp-api/commit/e6d783a6fcc994e5e7f5253668c351bb88dd5bbb))
* **ci:** End the squash-merge grace period ([5a8b56a](https://github.com/dasch-swiss/dsp-api/commit/5a8b56af4811d09d555210b8465f908d6ef57028))
* **ci:** Switch to rebase merge with a short squash grace period ([38cf818](https://github.com/dasch-swiss/dsp-api/commit/38cf8186b48005ac6cbdeaf76d64d1a5aef9b445))
* Declare the authorization policies that needed a decision (batch 3) ([#4429](https://github.com/dasch-swiss/dsp-api/issues/4429)) ([abea221](https://github.com/dasch-swiss/dsp-api/commit/abea2217158882e70f31540049921967dbad1620))
* **deps:** Disable Renovate ([a8d8451](https://github.com/dasch-swiss/dsp-api/commit/a8d845185c90d7012ba597b69821774b3107265b))
* **release:** Migrate release-please to v4 with config files ([73f0646](https://github.com/dasch-swiss/dsp-api/commit/73f0646734d954346a3b4ff7744ed52dc691c332))


### Documentation

* **docs:** Drop the dsp-api- prefix from the docs/development files ([7fcc375](https://github.com/dasch-swiss/dsp-api/commit/7fcc3754ea31585c4e2b647594fff624a62c6d47))


### Enhancements

* **export:** Make the bulk and migration import safe for the API heap (DEV-7440) ([#4428](https://github.com/dasch-swiss/dsp-api/issues/4428)) ([e20226e](https://github.com/dasch-swiss/dsp-api/commit/e20226e083b1ddfe931ae5d42f177c3918c10824))
* **export:** Require valueHasXml on formatted text values in SHACL validation ([7581ad3](https://github.com/dasch-swiss/dsp-api/commit/7581ad3c6ea801491d305a7b70d659958d891899))


### Bug Fixes

* Accept knora-api:isMainResource in the Gravsearch WHERE clause and return 400 instead of 500 for invalid queries (DEV-7739) ([#4421](https://github.com/dasch-swiss/dsp-api/issues/4421)) ([d9962e5](https://github.com/dasch-swiss/dsp-api/commit/d9962e5e988cd5386fe570f06d0c49d0c69acbc4))
* **search:** Harden the fulltext breadth guard for Gravsearch traffic (DEV-7623) ([5ab251f](https://github.com/dasch-swiss/dsp-api/commit/5ab251f4d3400d539a99b0270e36885b78b5a053))

## [40.6.1](https://github.com/dasch-swiss/dsp-api/compare/v40.6.0...v40.6.1) (2026-11-04)


### Maintenances

* add grants and factories for the remaining project-scoped endpoints (batch 2) ([#4419](https://github.com/dasch-swiss/dsp-api/issues/4419)) ([2a2e497](https://github.com/dasch-swiss/dsp-api/commit/2a2e49776afca03c3e4deaf06e328fe8095a5d9c))
* bump sipi to v10.0.1 ([#4414](https://github.com/dasch-swiss/dsp-api/issues/4414)) ([3de56a6](https://github.com/dasch-swiss/dsp-api/commit/3de56a69d2dd5fb59970e72138a68759d4c32a71))
* declare authorization policies with the existing factories (batch 1) ([#4415](https://github.com/dasch-swiss/dsp-api/issues/4415)) ([e3cc19c](https://github.com/dasch-swiss/dsp-api/commit/e3cc19c44c82d9925d381a8c372106dc7c32f175))


### Bug Fixes

* close the triaged authorization gaps and make every endpoint declare its authorization policy ([#4410](https://github.com/dasch-swiss/dsp-api/issues/4410)) ([984f74c](https://github.com/dasch-swiss/dsp-api/commit/984f74c956d750a53463763192444cea745cbdd9))

## [40.6.0](https://github.com/dasch-swiss/dsp-api/compare/v40.5.0...v40.6.0) (2026-11-02)


### Maintenances

* bump sipi to v10.0.0 ([#4404](https://github.com/dasch-swiss/dsp-api/issues/4404)) ([cafe3c1](https://github.com/dasch-swiss/dsp-api/commit/cafe3c1caa174352ca173fa0b28d16b72767421e))
* **ci:** add the readiness regression check ([#4395](https://github.com/dasch-swiss/dsp-api/issues/4395)) ([6946ab5](https://github.com/dasch-swiss/dsp-api/commit/6946ab5b9375fa01f44b5164e2894c26dac7136a))


### Documentation

* correct stale role requirements in endpoint docs and descriptions ([#4409](https://github.com/dasch-swiss/dsp-api/issues/4409)) ([86b8732](https://github.com/dasch-swiss/dsp-api/commit/86b87324b60c32079219b6f6a379895c29805e3f))


### Enhancements

* add cutoff and project-wide listing to GET /v2/resources/info for incremental sync (DEV-7632) ([#4402](https://github.com/dasch-swiss/dsp-api/issues/4402)) ([d465883](https://github.com/dasch-swiss/dsp-api/commit/d4658839f21953899b819dc936ca6fcebadb3412))
* **gravsearch:** lift the matchFulltext hit cap everywhere, behind the fulltext breadth guard (DEV-7492) ([#4399](https://github.com/dasch-swiss/dsp-api/issues/4399)) ([a3abe94](https://github.com/dasch-swiss/dsp-api/commit/a3abe947cd4f00ec3c0dddbf15d8a88ee020aea8))
* **gravsearch:** pass the Lucene hit limit in project-scoped matchFulltext lookups (DEV-7492) ([#4398](https://github.com/dasch-swiss/dsp-api/issues/4398)) ([ae6e6af](https://github.com/dasch-swiss/dsp-api/commit/ae6e6afa6298a003bcb020b471f92e8c5006e241))
* **search:** project-scope the /v2/searchbylabel Lucene lookup via GRAPH &lt;projectDataGraph&gt; (DEV-7613) ([#4401](https://github.com/dasch-swiss/dsp-api/issues/4401)) ([de91822](https://github.com/dasch-swiss/dsp-api/commit/de918229cf2641fe9c2b2c0032828121f02698d1))

## [40.5.0](https://github.com/dasch-swiss/dsp-api/compare/v40.4.0...v40.5.0) (2026-10-23)


### Documentation

* update the resource FAIR landing pages plan for the dsp-app and ops-deploy work (DEV-7420) ([#4391](https://github.com/dasch-swiss/dsp-api/issues/4391)) ([e9a327f](https://github.com/dasch-swiss/dsp-api/commit/e9a327f070e9a509af60b515d69739f9b29d8b99))


### Enhancements

* **fuseki:** install dsp-repo.ttl from the image on every start and rebuild the Lucene index when it changed (DEV-7589) ([#4394](https://github.com/dasch-swiss/dsp-api/issues/4394)) ([014103c](https://github.com/dasch-swiss/dsp-api/commit/014103c4d010e81abc91f1a95e04f678bad8b835))
* **fuseki:** store the graph in the Lucene index so text:query can be GRAPH-scoped (DEV-7377) ([#4393](https://github.com/dasch-swiss/dsp-api/issues/4393)) ([7bdbfdb](https://github.com/dasch-swiss/dsp-api/commit/7bdbfdb2fd39c63b2ecb5e42f51f466da4b27749))
* project-scope the Lucene lookup in Gravsearch and /v2/search via GRAPH &lt;projectDataGraph&gt; (DEV-7594) ([#4396](https://github.com/dasch-swiss/dsp-api/issues/4396)) ([3b42d89](https://github.com/dasch-swiss/dsp-api/commit/3b42d89c756c4c52aba91152b805bbf748964e0c))
* serve FAIR metadata and Signposting on the resource pages ARKs resolve to (DEV-7420) ([#4385](https://github.com/dasch-swiss/dsp-api/issues/4385)) ([72dd893](https://github.com/dasch-swiss/dsp-api/commit/72dd89360f2ea0591d7a7253d83165553fe5b805))


### Bug Fixes

* count user link values in the restrictions overview (DEV-7390) ([#4392](https://github.com/dasch-swiss/dsp-api/issues/4392)) ([97f1108](https://github.com/dasch-swiss/dsp-api/commit/97f11083feff692cf028c4cd3bb58a56e81ec5fa))


### Tests

* prove stored valueHasXml equals served XML across write paths (DEV-7327) ([#4397](https://github.com/dasch-swiss/dsp-api/issues/4397)) ([3e0e2f1](https://github.com/dasch-swiss/dsp-api/commit/3e0e2f1ed484f0fdd575bc9d7d38842ccea7ca7b))

## [40.4.0](https://github.com/dasch-swiss/dsp-api/compare/v40.3.0...v40.4.0) (2026-10-09)


### Enhancements

* backfill the canonical XML on existing formatted text values (DEV-7458) ([#4380](https://github.com/dasch-swiss/dsp-api/issues/4380)) ([dc9e159](https://github.com/dasch-swiss/dsp-api/commit/dc9e159cc23c9d441b143f29d558cf9d9b594181))


### Bug Fixes

* declare knora-base externalUrl as xsd:string to match stored data (DEV-7299) ([#4381](https://github.com/dasch-swiss/dsp-api/issues/4381)) ([458c79d](https://github.com/dasch-swiss/dsp-api/commit/458c79da1fc4859b851300a3d17ad90d91557a98))
* **gravsearch:** escape user literals and regex patterns in generated SPARQL (DEV-7493) ([#4387](https://github.com/dasch-swiss/dsp-api/issues/4387)) ([c58ef20](https://github.com/dasch-swiss/dsp-api/commit/c58ef200287f668af0d3f3b472ed0ec422f0fb2f))
* **gravsearch:** pass an explicit Lucene hit limit in matchText and matchLabel (DEV-6824) ([#4386](https://github.com/dasch-swiss/dsp-api/issues/4386)) ([f6ddfa4](https://github.com/dasch-swiss/dsp-api/commit/f6ddfa4e98d4a2b22c3ac4db4b6530cf8f710728))
* serve the correct internal-reference target ID in textValueAsXml (DEV-7468) ([#4384](https://github.com/dasch-swiss/dsp-api/issues/4384)) ([c05431c](https://github.com/dasch-swiss/dsp-api/commit/c05431ceb1c8ab90ea786ce4b02bb6b1c719e023))


### Performance Improvements

* **gravsearch:** port the fulltext-search rewrite to the matchFulltext prequery (DEV-7491) ([#4389](https://github.com/dasch-swiss/dsp-api/issues/4389)) ([c06f4c4](https://github.com/dasch-swiss/dsp-api/commit/c06f4c4e62eb1f518af26f13f97b4c571ce334f9))

## [40.3.0](https://github.com/dasch-swiss/dsp-api/compare/v40.2.1...v40.3.0) (2026-10-05)


### Maintenances

* give each repository update plan entry a unique name ([#4376](https://github.com/dasch-swiss/dsp-api/issues/4376)) ([40cbbbb](https://github.com/dasch-swiss/dsp-api/commit/40cbbbba1a5dcad264080f67b89c297d8ca4d27d))
* require an HTTP method on every endpoint at compile time (DEV-6839) ([#4374](https://github.com/dasch-swiss/dsp-api/issues/4374)) ([2447a66](https://github.com/dasch-swiss/dsp-api/commit/2447a6603c262aa7c20acf52f412eb2ed7361cbe))


### Documentation

* organise dsp-api specs in per-work folders ([#4377](https://github.com/dasch-swiss/dsp-api/issues/4377)) ([619cc34](https://github.com/dasch-swiss/dsp-api/commit/619cc343723163dc6f700346eaae76ff4ee30d9a))


### Enhancements

* **dsp-api:** validate and canonicalize GeolocationValue on bulk import ([#4367](https://github.com/dasch-swiss/dsp-api/issues/4367)) ([a4271d2](https://github.com/dasch-swiss/dsp-api/commit/a4271d239f6008ac94b9a16d4a54ebbb75b7599e))
* store canonical XML on write for formatted text values (DEV-7326) ([#4379](https://github.com/dasch-swiss/dsp-api/issues/4379)) ([e9838a6](https://github.com/dasch-swiss/dsp-api/commit/e9838a60b7d551acbb27c1e15dd2fefaeae3b0f3))


### Bug Fixes

* bump knora-base to v59 so existing repositories load hasDescription ([#4375](https://github.com/dasch-swiss/dsp-api/issues/4375)) ([5c30888](https://github.com/dasch-swiss/dsp-api/commit/5c30888901b157b975b17d94bc9b1bcf67e7fc7b))
* restrict method-less endpoints to their HTTP method (DEV-6839) ([#4372](https://github.com/dasch-swiss/dsp-api/issues/4372)) ([ca93276](https://github.com/dasch-swiss/dsp-api/commit/ca93276ed5592ff671adce8a62f2f0d665e3672f))

## [40.2.1](https://github.com/dasch-swiss/dsp-api/compare/v40.2.0...v40.2.1) (2026-09-30)


### Maintenances

* bump sipi to v9.1.1 ([#4371](https://github.com/dasch-swiss/dsp-api/issues/4371)) ([7b100be](https://github.com/dasch-swiss/dsp-api/commit/7b100be9020baa42f14b5cdb89bcc2657a17b124))


### Bug Fixes

* reject an invalid regex in a Gravsearch query with 400 instead of 500 ([#4368](https://github.com/dasch-swiss/dsp-api/issues/4368)) ([0853a47](https://github.com/dasch-swiss/dsp-api/commit/0853a47c275adbb0b918f5f905fc44f9ded97360))

## [40.2.0](https://github.com/dasch-swiss/dsp-api/compare/v40.1.0...v40.2.0) (2026-09-29)


### Enhancements

* add valueHasXml predicate and canonical-XML helper (DEV-7325) ([#4363](https://github.com/dasch-swiss/dsp-api/issues/4363)) ([8d7c6bb](https://github.com/dasch-swiss/dsp-api/commit/8d7c6bbd129d5289e0d4ca50a2ff6d3e5426f461))
* **dsp-api:** make hasDescription available on every resource ([#4362](https://github.com/dasch-swiss/dsp-api/issues/4362)) ([e948e95](https://github.com/dasch-swiss/dsp-api/commit/e948e950a46248df5fcc23c4880fffb44313a723))


### Bug Fixes

* skip data SHACL validation in migration import (DEV-7439) ([#4369](https://github.com/dasch-swiss/dsp-api/issues/4369)) ([e56433d](https://github.com/dasch-swiss/dsp-api/commit/e56433dacfdddb89ad9031688a4ce9e567911b0e))

## [40.1.0](https://github.com/dasch-swiss/dsp-api/compare/v40.0.0...v40.1.0) (2026-09-28)


### Maintenances

* route text-value-type IRI through one shared mapping (DEV-7260) ([#4353](https://github.com/dasch-swiss/dsp-api/issues/4353)) ([908dfc6](https://github.com/dasch-swiss/dsp-api/commit/908dfc63e8d08017432b4cd20cf355fe201d1aeb))
* trim tapir request metrics to cut billed series ([#4356](https://github.com/dasch-swiss/dsp-api/issues/4356)) ([0bd87fa](https://github.com/dasch-swiss/dsp-api/commit/0bd87fa2c9ac3fddba91721e0a8016daf44c10bb))


### Documentation

* add SHACL shape conventions ([#4364](https://github.com/dasch-swiss/dsp-api/issues/4364)) ([5d175ed](https://github.com/dasch-swiss/dsp-api/commit/5d175edfc85b272a45b0326690699004397ffc12))
* **shacl:** add sh:description to complex validation shapes ([#4359](https://github.com/dasch-swiss/dsp-api/issues/4359)) ([4864e54](https://github.com/dasch-swiss/dsp-api/commit/4864e54c8a6cd4a4bacb4fa026612725fe097f3c))


### Enhancements

* **grafana:** restructure the response-duration dashboard and add request-duration percentiles ([#4355](https://github.com/dasch-swiss/dsp-api/issues/4355)) ([d7ca112](https://github.com/dasch-swiss/dsp-api/commit/d7ca1126fb8793cdf56e24b422528cbcaae07b1c))


### Bug Fixes

* canonicalize scalar literals on the import + create paths (DEV-7195, DEV-7259) ([#4352](https://github.com/dasch-swiss/dsp-api/issues/4352)) ([e30ac13](https://github.com/dasch-swiss/dsp-api/commit/e30ac137fd566133d3ef85a6ed0237b548607f34))
* **dsp-api:** render value types as bare scalars in the OpenAPI spec (DEV-7292) ([#4360](https://github.com/dasch-swiss/dsp-api/issues/4360)) ([4823ba0](https://github.com/dasch-swiss/dsp-api/commit/4823ba04865bfb0c01fcfb1c35a71674ec3b7a16))
* harden bulk-import parity — SystemUser exemption + creationDate (DEV-7197) ([#4351](https://github.com/dasch-swiss/dsp-api/issues/4351)) ([42f44d0](https://github.com/dasch-swiss/dsp-api/commit/42f44d0a8bf0e4587557449ca534e6bf4bdae93e))
* resolve v3 exports by id so an erased project cannot wedge the slot (DEV-6766) ([#4357](https://github.com/dasch-swiss/dsp-api/issues/4357)) ([04838ae](https://github.com/dasch-swiss/dsp-api/commit/04838ae08bbd6c5ee88c52514dfcbd7d155b9a76))

## [40.0.0](https://github.com/dasch-swiss/dsp-api/compare/v39.0.0...v40.0.0) (2026-09-21)


### ⚠ BREAKING CHANGES

* **admin:** return an asset access decision instead of a permission code ([#4329](https://github.com/dasch-swiss/dsp-api/issues/4329))

### Maintenances

* **ci:** keep the docs job's checkout unshallowed (DEV-7265) ([#4336](https://github.com/dasch-swiss/dsp-api/issues/4336)) ([ea7369e](https://github.com/dasch-swiss/dsp-api/commit/ea7369ea5cd89b9074e19e0c08459377c1a39f16))
* depend on spring-security-crypto instead of spring-security-core (DEV-7303) ([#4344](https://github.com/dasch-swiss/dsp-api/issues/4344)) ([c100935](https://github.com/dasch-swiss/dsp-api/commit/c10093519d4fa55a66b6aff858b7217cc1f751f6))
* deterministic Gravsearch inference variable names and golden prequery snapshots (DEV-7288) ([#4348](https://github.com/dasch-swiss/dsp-api/issues/4348)) ([9a2efa8](https://github.com/dasch-swiss/dsp-api/commit/9a2efa8852680d8afa22d59ca89404b3a79d4d5b))
* drop six declared dependencies that nothing imports (DEV-7303) ([#4346](https://github.com/dasch-swiss/dsp-api/issues/4346)) ([c62ae32](https://github.com/dasch-swiss/dsp-api/commit/c62ae32ba6b3ec3741642e7b010b0cf6f1d19aa4))
* migrate admin-data export, data-graph-exists and replace-cardinalities queries to interpolated SPARQL DSL (DEV-7214) ([#4305](https://github.com/dasch-swiss/dsp-api/issues/4305)) ([7d64cfc](https://github.com/dasch-swiss/dsp-api/commit/7d64cfc7e38556c47ae1810fdf5614d81874d7b4))
* migrate file-value permissions lookup and by-property view-restrictions queries to interpolated SPARQL DSL (DEV-7230) ([#4320](https://github.com/dasch-swiss/dsp-api/issues/4320)) ([8df495c](https://github.com/dasch-swiss/dsp-api/commit/8df495c7b00a1df8a704125651abc1f676713f81))
* migrate legal-info authorship, project export and resource metadata queries to interpolated SPARQL DSL (DEV-7221) ([#4312](https://github.com/dasch-swiss/dsp-api/issues/4312)) ([2ae5fa9](https://github.com/dasch-swiss/dsp-api/commit/2ae5fa9927223875fabfae51ff9fc8cce9615d56))
* migrate link-value queries to interpolated SPARQL DSL (DEV-7218) ([#4309](https://github.com/dasch-swiss/dsp-api/issues/4309)) ([34160d2](https://github.com/dasch-swiss/dsp-api/commit/34160d2765d543f5b03d6719e3b1eda6cf5da0a8))
* migrate list-node creation, duplicate-order check and erase-resource queries to interpolated SPARQL DSL (DEV-7215) ([#4306](https://github.com/dasch-swiss/dsp-api/issues/4306)) ([64b1214](https://github.com/dasch-swiss/dsp-api/commit/64b1214787d765fb01c0158ee5da54c28a6f6076))
* migrate Lucene search queries and export resource finder to interpolated SPARQL DSL (DEV-7224) ([#4315](https://github.com/dasch-swiss/dsp-api/issues/4315)) ([4ba7fa3](https://github.com/dasch-swiss/dsp-api/commit/4ba7fa38e8f87ded474a4ac9b5a262e4877571ea))
* migrate ontology entity creation and add-cardinalities queries to interpolated SPARQL DSL (DEV-7212) ([#4303](https://github.com/dasch-swiss/dsp-api/issues/4303)) ([80e2130](https://github.com/dasch-swiss/dsp-api/commit/80e213054afcffe597a10cc5c402403ec6e1b333))
* migrate ontology label/comment and GUI-element change queries to interpolated SPARQL DSL (DEV-7210) ([#4301](https://github.com/dasch-swiss/dsp-api/issues/4301)) ([85095c3](https://github.com/dasch-swiss/dsp-api/commit/85095c3cf0399c5e7b57a4691df9cb9f001ef297))
* migrate ontology mapping and XSL-transformation metadata queries to interpolated SPARQL DSL (DEV-7211) ([#4302](https://github.com/dasch-swiss/dsp-api/issues/4302)) ([7bfec66](https://github.com/dasch-swiss/dsp-api/commit/7bfec660ab3f4bb9c8e925845b5cf9fca3b4b546))
* migrate project export graph queries to interpolated SPARQL DSL (DEV-7213) ([#4304](https://github.com/dasch-swiss/dsp-api/issues/4304)) ([15a3113](https://github.com/dasch-swiss/dsp-api/commit/15a31135abbb12b7de1c3024a75f212d293a7e93))
* migrate resource metadata, class-browsing prequery and delete-link queries to interpolated SPARQL DSL (DEV-7217) ([#4308](https://github.com/dasch-swiss/dsp-api/issues/4308)) ([f910218](https://github.com/dasch-swiss/dsp-api/commit/f910218c7db8d14b260f5d1f34c515b35e4916b2))
* migrate resource repo query objects to interpolated SPARQL DSL (DEV-7223) ([#4314](https://github.com/dasch-swiss/dsp-api/issues/4314)) ([9f1c224](https://github.com/dasch-swiss/dsp-api/commit/9f1c224f269a23c0b20b2ad08b5b16fc0137f840))
* migrate standoff mapping and resource authorship queries to interpolated SPARQL DSL (DEV-7216) ([#4307](https://github.com/dasch-swiss/dsp-api/issues/4307)) ([0aadb2f](https://github.com/dasch-swiss/dsp-api/commit/0aadb2f5f0bcf8e227d5bbf5fb3c5e263926d867))
* migrate the admin entity repositories to interpolated SPARQL DSL (DEV-7234) ([#4324](https://github.com/dasch-swiss/dsp-api/issues/4324)) ([d7dc683](https://github.com/dasch-swiss/dsp-api/commit/d7dc683a13f5ac47b9c6e59876fc0f3ceac57dae))
* migrate the class-based view-restrictions report queries to interpolated SPARQL DSL (DEV-7233) ([#4323](https://github.com/dasch-swiss/dsp-api/issues/4323)) ([540603d](https://github.com/dasch-swiss/dsp-api/commit/540603d3d1735caf77d677f13064e507d727865c))
* migrate the ResourcesRepoLive read queries to interpolated SPARQL DSL (DEV-7229) ([#4319](https://github.com/dasch-swiss/dsp-api/issues/4319)) ([dd9136d](https://github.com/dasch-swiss/dsp-api/commit/dd9136d0c0a5b8873184f419ed231c18ebbc2ca4))
* migrate the SPARQL-update upgrade plugins to interpolated SPARQL DSL (DEV-7222) ([#4313](https://github.com/dasch-swiss/dsp-api/issues/4313)) ([e9ccba7](https://github.com/dasch-swiss/dsp-api/commit/e9ccba7803bca4775e6fdcaabfc88b3d08b84638))
* migrate the ValueRepo queries to interpolated SPARQL DSL (DEV-7228) ([#4318](https://github.com/dasch-swiss/dsp-api/issues/4318)) ([bf4cd28](https://github.com/dasch-swiss/dsp-api/commit/bf4cd28b11d069d55e89e6b466a320725ed53ae7))
* migrate user-IRI maintenance actions and the permission-in-use guard to interpolated SPARQL DSL (DEV-7220) ([#4310](https://github.com/dasch-swiss/dsp-api/issues/4310)) ([7a20c68](https://github.com/dasch-swiss/dsp-api/commit/7a20c681ca114a64dc4b04bd50b7ebd3acd214e6))
* narrow the rdf4j dependency to what is actually imported (DEV-7304) ([#4343](https://github.com/dasch-swiss/dsp-api/issues/4343)) ([5fe76b5](https://github.com/dasch-swiss/dsp-api/commit/5fe76b55ec68ff224604ae6f26b8df5633655f24))


### Documentation

* add ARCH-MAP.md and CONTEXT.md, adopt ADR-0011 ports contract, move ADRs to docs/adr ([#4331](https://github.com/dasch-swiss/dsp-api/issues/4331)) ([fe032f1](https://github.com/dasch-swiss/dsp-api/commit/fe032f1b34d42e68de427c1dfb65290e70852d7a))


### Enhancements

* add the geolocation value type (DEV-7285) ([#4340](https://github.com/dasch-swiss/dsp-api/issues/4340)) ([c756b09](https://github.com/dasch-swiss/dsp-api/commit/c756b0998379d9854c79fe2ce12889301b8d61d1))
* **admin:** return an asset access decision instead of a permission code ([#4329](https://github.com/dasch-swiss/dsp-api/issues/4329)) ([9ddad36](https://github.com/dasch-swiss/dsp-api/commit/9ddad36b771c393b94e5438f3ea2cd5ea9cab31d))
* bulk-import permission parity — honor payload hasPermissions and resolve per-entity DOAPs ([#4330](https://github.com/dasch-swiss/dsp-api/issues/4330)) ([699ce12](https://github.com/dasch-swiss/dsp-api/commit/699ce12fe6022c3afb42680e6ecabff27932b3cc))
* **grafana:** add proposed comparison panels to the response-duration dashboard ([#4347](https://github.com/dasch-swiss/dsp-api/issues/4347)) ([ded89ed](https://github.com/dasch-swiss/dsp-api/commit/ded89ed9ae151b81275e7dc529746a6bd500cf48))
* record the generated Gravsearch prequery as a gravsearch.prequery trace event (DEV-7302) ([#4342](https://github.com/dasch-swiss/dsp-api/issues/4342)) ([cd88f04](https://github.com/dasch-swiss/dsp-api/commit/cd88f04b5d7fffac75ed5b0e3ab0397f428ea35d))
* validate knora-base structure with SHACL data-shapes (DEV-7289) ([#4341](https://github.com/dasch-swiss/dsp-api/issues/4341)) ([44de1cd](https://github.com/dasch-swiss/dsp-api/commit/44de1cd4922a3c00763cb5ca869d6c3787957c09))


### Bug Fixes

* **ci:** health-gate API startup and dump logs on healthcheck failure ([#4327](https://github.com/dasch-swiss/dsp-api/issues/4327)) ([610cff0](https://github.com/dasch-swiss/dsp-api/commit/610cff0bdae1662224f2963d33288c24e3f77c5e))
* conform ontology SHACL shapes to W3C SHACL-SPARQL syntax rules ([#4338](https://github.com/dasch-swiss/dsp-api/issues/4338)) ([49383fa](https://github.com/dasch-swiss/dsp-api/commit/49383fab1efe02992baec66c980b452e6f3efe28))
* **ingest:** write JSON sidecars atomically ([#4332](https://github.com/dasch-swiss/dsp-api/issues/4332)) ([c332051](https://github.com/dasch-swiss/dsp-api/commit/c3320514b87dd4838561131411e68d71f6f725e8))


### Performance Improvements

* order Gravsearch prequery patterns by connectivity from bound anchors (DEV-7287) ([#4349](https://github.com/dasch-swiss/dsp-api/issues/4349)) ([a523c82](https://github.com/dasch-swiss/dsp-api/commit/a523c827c0404a2ce94e00304b79f9910ff9517a))
* refine candidate eligibility in the Gravsearch prequery ordering pass (DEV-7287) ([#4354](https://github.com/dasch-swiss/dsp-api/issues/4354)) ([e8a4b14](https://github.com/dasch-swiss/dsp-api/commit/e8a4b14eac70dadde2226ff893a3c4aad6337cfd))

## [39.0.0](https://github.com/dasch-swiss/dsp-api/compare/v38.1.0...v39.0.0) (2026-09-11)


### ⚠ BREAKING CHANGES

* remove the project active/inactive concept (DEV-7039) ([#4288](https://github.com/dasch-swiss/dsp-api/issues/4288))

### Maintenances

* **ci:** remove dead magic-nix-cache-action step ([#4326](https://github.com/dasch-swiss/dsp-api/issues/4326)) ([75414c1](https://github.com/dasch-swiss/dsp-api/commit/75414c1e71de6a959168f82c24dc07b725ecd94a))
* dsp-api dependency maintenance — Jena/Fuseki 6.2.0, RDF4J 6.0.1, OTel 2.31.1 (DEV-6934) ([#4293](https://github.com/dasch-swiss/dsp-api/issues/4293)) ([4e9cd6f](https://github.com/dasch-swiss/dsp-api/commit/4e9cd6fb67da91e48eb7f109e096c1dc5b240902))
* migrate list-node deletion and existence-check queries to interpolated SPARQL DSL (DEV-7207) ([#4299](https://github.com/dasch-swiss/dsp-api/issues/4299)) ([f2d42b9](https://github.com/dasch-swiss/dsp-api/commit/f2d42b94850b69a66df2ca3360028b0fae3dd6ec))
* migrate list-node read queries to interpolated SPARQL DSL (DEV-7205) ([#4296](https://github.com/dasch-swiss/dsp-api/issues/4296)) ([9de6ea2](https://github.com/dasch-swiss/dsp-api/commit/9de6ea250415c91305172a3436b8b9710d6f5777))
* migrate list-node write queries to interpolated SPARQL DSL (DEV-7206) ([#4298](https://github.com/dasch-swiss/dsp-api/issues/4298)) ([1f2a1eb](https://github.com/dasch-swiss/dsp-api/commit/1f2a1eb4ea3843eefb410e196d50fe90492daffb))
* migrate ontology comment queries to interpolated SPARQL DSL (DEV-7153) ([#4290](https://github.com/dasch-swiss/dsp-api/issues/4290)) ([873a7b9](https://github.com/dasch-swiss/dsp-api/commit/873a7b9f6cad75eb9ed2bda1b13bfa35c1c64301))
* migrate ontology entity deletion and property-usage count queries to interpolated SPARQL DSL (DEV-7209) ([#4300](https://github.com/dasch-swiss/dsp-api/issues/4300)) ([fa5ac67](https://github.com/dasch-swiss/dsp-api/commit/fa5ac67fdfd60fcf7e2ff1d72e114e3e315fabe5))
* migrate ontology lifecycle and metadata queries to interpolated SPARQL DSL (DEV-7203) ([#4295](https://github.com/dasch-swiss/dsp-api/issues/4295)) ([48117e0](https://github.com/dasch-swiss/dsp-api/commit/48117e05d76e0409cdd9a9da2924b646998ef834))
* remove the fix-markdownlint skill and widen the markdownlint gate (DEV-7119) ([#4283](https://github.com/dasch-swiss/dsp-api/issues/4283)) ([7fd6958](https://github.com/dasch-swiss/dsp-api/commit/7fd695805aaf15f4328334503a3fc8c1325a35f8))


### Documentation

* point the SPARQL conventions section at the sparql"..." interpolator ([#4287](https://github.com/dasch-swiss/dsp-api/issues/4287)) ([503c5f8](https://github.com/dasch-swiss/dsp-api/commit/503c5f84d713dba1d567294def803133440b0cd0))


### Enhancements

* **dsp-api:** MigrateSizes command for backfilling missing mime types (DEV-7124) ([#4292](https://github.com/dasch-swiss/dsp-api/issues/4292)) ([a0661a5](https://github.com/dasch-swiss/dsp-api/commit/a0661a5d38403724ff1fb60c9bbcb55755a4b311))
* remove the project active/inactive concept (DEV-7039) ([#4288](https://github.com/dasch-swiss/dsp-api/issues/4288)) ([35a36e3](https://github.com/dasch-swiss/dsp-api/commit/35a36e335ac7763fbaa28935aabe6a5fcb6e16d4))


### Bug Fixes

* **dsp-api:** local stack bring-up starts what it names (DEV-7199) ([#4311](https://github.com/dasch-swiss/dsp-api/issues/4311)) ([cd8a664](https://github.com/dasch-swiss/dsp-api/commit/cd8a664410f5da775a77476c2c28768fdaa4fd6b))
* **import:** align bulk-import output with v2-create (parity fixes A–E) ([#4294](https://github.com/dasch-swiss/dsp-api/issues/4294)) ([2567510](https://github.com/dasch-swiss/dsp-api/commit/2567510ce3b1eee90d3816e6ff75a7386f8471d7))


### Tests

* **import:** bulk-import vs single-create parity E2E test (DEV-7149) ([#4289](https://github.com/dasch-swiss/dsp-api/issues/4289)) ([dd6be00](https://github.com/dasch-swiss/dsp-api/commit/dd6be00c048321b38c22c03570674ef5c1387b8b))

## [38.1.0](https://github.com/dasch-swiss/dsp-api/compare/v38.0.0...v38.1.0) (2026-09-07)


### Documentation

* trim the CLAUDE.md memory files and move the SIPI bump into the docs ([#4275](https://github.com/dasch-swiss/dsp-api/issues/4275)) ([cc71c4a](https://github.com/dasch-swiss/dsp-api/commit/cc71c4af526e0517f45f5bf56606c41c4cd67470))


### Enhancements

* attribute imported data to an on-behalf-of project user (DEV-6941) ([#4281](https://github.com/dasch-swiss/dsp-api/issues/4281)) ([f814ae1](https://github.com/dasch-swiss/dsp-api/commit/f814ae1007014db9432f8d6e1f06192fa7bc0321))
* derive valueHasString for RegionPreview, Geom, and Interval values (DEV-6936) ([#4274](https://github.com/dasch-swiss/dsp-api/issues/4274)) ([394cd9c](https://github.com/dasch-swiss/dsp-api/commit/394cd9c149c4c51ed082ea0ad21ac345ccc8e52a))
* **dsp-api:** transform rich-text TextValues to standoff in the import pipeline ([#4276](https://github.com/dasch-swiss/dsp-api/issues/4276)) ([2ed4436](https://github.com/dasch-swiss/dsp-api/commit/2ed4436d01fd87932806e36c1d32b5efd447cacd))
* **import:** permit existing list nodes and require project ontologies (DEV-6942) ([#4285](https://github.com/dasch-swiss/dsp-api/issues/4285)) ([df2abf9](https://github.com/dasch-swiss/dsp-api/commit/df2abf98f51a9af1def09132939a09751c021c0a))
* SPARQL interpolator library — port of the builder spike, RDF4J SparqlBuilder ratchet ([#4272](https://github.com/dasch-swiss/dsp-api/issues/4272)) ([9f68c31](https://github.com/dasch-swiss/dsp-api/commit/9f68c318a465aa3a7f22a3f55264c7d23d20678a))
* transform file values for pre-ingested assets in the import pipeline (DEV-6939) ([#4280](https://github.com/dasch-swiss/dsp-api/issues/4280)) ([192e954](https://github.com/dasch-swiss/dsp-api/commit/192e9546cd044839c4f247c7275827aa6641d833))


### Bug Fixes

* **export:** exclude deleted values and dangling links from the data export (DEV-7008) ([#4277](https://github.com/dasch-swiss/dsp-api/issues/4277)) ([2104099](https://github.com/dasch-swiss/dsp-api/commit/2104099870b070bc5cc2b72077c03460962aa74d))
* label knora-base:Region "Image Annotation" in the UI (DEV-6853) ([#4284](https://github.com/dasch-swiss/dsp-api/issues/4284)) ([d71ab26](https://github.com/dasch-swiss/dsp-api/commit/d71ab26c67ad4545e4ca2df39f64abaef13c1026))
* **view-restrictions:** stop the class report timing out on large projects ([#4282](https://github.com/dasch-swiss/dsp-api/issues/4282)) ([4acc839](https://github.com/dasch-swiss/dsp-api/commit/4acc839ee2ca68e4a989a28060fd86c748614152))


### Performance Improvements

* pin isResourceInUse so candelete skips project-wide scans (DEV-6885) ([#4286](https://github.com/dasch-swiss/dsp-api/issues/4286)) ([a2142bb](https://github.com/dasch-swiss/dsp-api/commit/a2142bb33aec4988fab99de0add372da6232ef01))

## [38.0.0](https://github.com/dasch-swiss/dsp-api/compare/v37.8.0...v38.0.0) (2026-08-31)


### ⚠ BREAKING CHANGES

* stepped view-restrictions report, and a property-grouped sibling ([#4270](https://github.com/dasch-swiss/dsp-api/issues/4270))

### Maintenances

* bump sipi to v8.0.0 ([#4278](https://github.com/dasch-swiss/dsp-api/issues/4278)) ([9a831cc](https://github.com/dasch-swiss/dsp-api/commit/9a831ccf8861edd650ef3b57bfb7d3d3d607bcbe))
* enable the admin SPARQL passthrough in run-with-dev-db (DEV-6734) ([#4273](https://github.com/dasch-swiss/dsp-api/issues/4273)) ([475a7bf](https://github.com/dasch-swiss/dsp-api/commit/475a7bf01e0f00193cff7c8c05067c64ebc23e15))


### Enhancements

* emit the target project(s) on the Gravsearch root span (DEV-7031) ([#4269](https://github.com/dasch-swiss/dsp-api/issues/4269)) ([3b1ca79](https://github.com/dasch-swiss/dsp-api/commit/3b1ca79fa7430532597ff22adef1872d2cdcb398))
* **export:** expose sidecar file metadata on the OAI export (DEV-7025) ([#4266](https://github.com/dasch-swiss/dsp-api/issues/4266)) ([02193d1](https://github.com/dasch-swiss/dsp-api/commit/02193d1a281d24aea9a876fddf83008baf676fb4))
* **grafana:** response-duration dashboard — route scoping, Gravsearch trace panel, table fix (DEV-7032) ([#4268](https://github.com/dasch-swiss/dsp-api/issues/4268)) ([024da64](https://github.com/dasch-swiss/dsp-api/commit/024da641fbe0f416904c0c452a60b8574f8fbb19))
* stepped view-restrictions report, and a property-grouped sibling ([#4270](https://github.com/dasch-swiss/dsp-api/issues/4270)) ([e1c71e1](https://github.com/dasch-swiss/dsp-api/commit/e1c71e1a17f8b57ec27d866fd305fa3974914067))


### Bug Fixes

* **admin:** whole-subject findAll query with resilient skip-and-log (DEV-6798) ([#4271](https://github.com/dasch-swiss/dsp-api/issues/4271)) ([06cbc60](https://github.com/dasch-swiss/dsp-api/commit/06cbc6021694e76d50171ebfb9baddda6f607a41))

## [37.8.0](https://github.com/dasch-swiss/dsp-api/compare/v37.7.0...v37.8.0) (2026-08-24)


### Maintenances

* bump sipi to v6.4.1 ([#4261](https://github.com/dasch-swiss/dsp-api/issues/4261)) ([40249a3](https://github.com/dasch-swiss/dsp-api/commit/40249a390c7afb7a829be0f60b254d558498091b))
* fix the release-publish scalac worker crash (8 MB stack + run publish over RBE) ([#4257](https://github.com/dasch-swiss/dsp-api/issues/4257)) ([4b62762](https://github.com/dasch-swiss/dsp-api/commit/4b62762528f67e6f51a3d92eaeaac718bad0d164))
* **grafana:** refresh SIPI dashboard for two-lane admission control ([#4259](https://github.com/dasch-swiss/dsp-api/issues/4259)) ([36dd953](https://github.com/dasch-swiss/dsp-api/commit/36dd9530f567c29b3880111e6378debb0d4a4575))
* revert: trace every SPARQL request and view-restrictions stage ([#4264](https://github.com/dasch-swiss/dsp-api/issues/4264)) ([#4265](https://github.com/dasch-swiss/dsp-api/issues/4265)) ([91bf1ed](https://github.com/dasch-swiss/dsp-api/commit/91bf1ed4f1887046087bb9404ebcf0e4f517faba))
* **sipi:** remove dead Lua scripts, routes, and config (DEV-7013) ([#4263](https://github.com/dasch-swiss/dsp-api/issues/4263)) ([4e3acf3](https://github.com/dasch-swiss/dsp-api/commit/4e3acf396b476322d71f9863bf612dcf82b41efc))
* trace every SPARQL request and view-restrictions stage ([#4264](https://github.com/dasch-swiss/dsp-api/issues/4264)) ([365bbb3](https://github.com/dasch-swiss/dsp-api/commit/365bbb3b2624f465ff3a7a35473cb92765318a96))


### Enhancements

* **ingest:** backfill sidecar sizes for existing assets (DEV-6957) ([#4258](https://github.com/dasch-swiss/dsp-api/issues/4258)) ([6129beb](https://github.com/dasch-swiss/dsp-api/commit/6129beb18b731ef3b1a9984dbe26f293846570f9))


### Bug Fixes

* **docs:** stop emitting docs.dasch.swiss/latest links (DEV-6964) ([#4254](https://github.com/dasch-swiss/dsp-api/issues/4254)) ([fbd308a](https://github.com/dasch-swiss/dsp-api/commit/fbd308a91165f4be2f0c3708838c07fe8f357e4b))


### Performance Improvements

* **admin:** trim the view-restrictions permission probes and bound the grouped counts (DEV-6778) ([#4260](https://github.com/dasch-swiss/dsp-api/issues/4260)) ([2fee568](https://github.com/dasch-swiss/dsp-api/commit/2fee5684ede972b9809c0ecd90715cb9e31a3f33))

## [37.7.0](https://github.com/dasch-swiss/dsp-api/compare/v37.6.0...v37.7.0) (2026-08-17)


### Maintenances

* **ci:** rebuild the review gate — blocking predicate, --effort medium, corrected tool set ([#4252](https://github.com/dasch-swiss/dsp-api/issues/4252)) ([e1f8a61](https://github.com/dasch-swiss/dsp-api/commit/e1f8a614420a2665fc21e595139568497e8f1587))
* **ci:** verify constructed strings against spec preconditions, pin review to --effort high ([#4249](https://github.com/dasch-swiss/dsp-api/issues/4249)) ([7245f8e](https://github.com/dasch-swiss/dsp-api/commit/7245f8e5758741321bfc483946dbcd01e5a16396))


### Enhancements

* Store size for original/derivative in sidecars (DEV-6957) ([#4255](https://github.com/dasch-swiss/dsp-api/issues/4255)) ([86f3d49](https://github.com/dasch-swiss/dsp-api/commit/86f3d49c22eb4e1af27128e43afce550a7a16626))


### Bug Fixes

* **admin:** make the view-restrictions endpoints usable on real projects (DEV-6778) ([#4251](https://github.com/dasch-swiss/dsp-api/issues/4251)) ([5a9d3a5](https://github.com/dasch-swiss/dsp-api/commit/5a9d3a50ab9cda5b69e8cdfbb0f6bce5018f6041))
* **ci:** gate the Claude workflow to org members (DEV-6884) ([#4253](https://github.com/dasch-swiss/dsp-api/issues/4253)) ([67ab064](https://github.com/dasch-swiss/dsp-api/commit/67ab06441122e23fef24ec38b4df4af84f605319))

## [37.6.0](https://github.com/dasch-swiss/dsp-api/compare/v37.5.2...v37.6.0) (2026-08-07)


### Maintenances

* **ci:** roll the review prompt back to baseline and patch it against false flags ([#4248](https://github.com/dasch-swiss/dsp-api/issues/4248)) ([8885eec](https://github.com/dasch-swiss/dsp-api/commit/8885eec5f9a6e9a81b45f06ae120df36fc7165d7))
* **ci:** skip CI on release-please merge commits and drop graphite trigger ([#4244](https://github.com/dasch-swiss/dsp-api/issues/4244)) ([40297c2](https://github.com/dasch-swiss/dsp-api/commit/40297c27acf0dd553a668087f6d404e942b9c7a1))


### Enhancements

* **admin:** view-restrictions reporting API (DEV-6778) ([#4239](https://github.com/dasch-swiss/dsp-api/issues/4239)) ([e8dcdc8](https://github.com/dasch-swiss/dsp-api/commit/e8dcdc8d1a67415d8f87c0f327ad82324a8ed4ce))
* **dashboards:** bring the dsp-api dashboards under Git Sync ([#4246](https://github.com/dasch-swiss/dsp-api/issues/4246)) ([84d4062](https://github.com/dasch-swiss/dsp-api/commit/84d406291f8239c43d9f5985eb64338da2b6bcef))
* **dsp-api:** admin SPARQL query passthrough, read-only (DEV-6734) ([#4219](https://github.com/dasch-swiss/dsp-api/issues/4219)) ([e4ef2e3](https://github.com/dasch-swiss/dsp-api/commit/e4ef2e3487790d71c78e0fe5ff3b536f69512325))

## [37.5.2](https://github.com/dasch-swiss/dsp-api/compare/v37.5.1...v37.5.2) (2026-08-04)


### Maintenances

* **sipi:** bump SIPI base image to v6.3.1 ([#4242](https://github.com/dasch-swiss/dsp-api/issues/4242)) ([7695f95](https://github.com/dasch-swiss/dsp-api/commit/7695f9521091e66086782c608548d2f5346c205b))

## [37.5.1](https://github.com/dasch-swiss/dsp-api/compare/v37.5.0...v37.5.1) (2026-08-04)


### Maintenances

* **sipi:** downgrade SIPI base image to v6.2.3 ([#4241](https://github.com/dasch-swiss/dsp-api/issues/4241)) ([d381ada](https://github.com/dasch-swiss/dsp-api/commit/d381ada803bbdf1317fc9a587b36a9faf83ad952))


### Bug Fixes

* **testkit:** build the E2E server layer interruptibly so request handlers match production (DEV-6864) ([#4234](https://github.com/dasch-swiss/dsp-api/issues/4234)) ([e8eb3d6](https://github.com/dasch-swiss/dsp-api/commit/e8eb3d615ac014ab83dd00f1849799077e5278c4))

## [37.5.0](https://github.com/dasch-swiss/dsp-api/compare/v37.4.0...v37.5.0) (2026-08-03)


### Maintenances

* **ci:** add a dedicated Claude review job with a false-flag-resistant prompt ([#4235](https://github.com/dasch-swiss/dsp-api/issues/4235)) ([34c99b6](https://github.com/dasch-swiss/dsp-api/commit/34c99b6b582cc2e0dba1ff71364d9e6e67c5a404))
* **ci:** raise the review timeout, notify on cancellation, and run review on Sonnet ([#4237](https://github.com/dasch-swiss/dsp-api/issues/4237)) ([fc6e8ee](https://github.com/dasch-swiss/dsp-api/commit/fc6e8ee2d6b6878bd16495b9ad0b52a7dae8afd4))
* **dsp-api:** bootstrap Metals/Bloop in fresh checkouts and worktrees ([#4217](https://github.com/dasch-swiss/dsp-api/issues/4217)) ([687c75f](https://github.com/dasch-swiss/dsp-api/commit/687c75f59ccfb7645f4a252041411fb904d1bbc0))
* **fuseki:** version image by release-please; surface Jena version in Grafana ([#4231](https://github.com/dasch-swiss/dsp-api/issues/4231)) ([912a856](https://github.com/dasch-swiss/dsp-api/commit/912a856147dd2f9730ebc6bda5773590e1264fcd))
* remove sbt; Bazel now owns compile, test, formatting, linting, and deps ([#4228](https://github.com/dasch-swiss/dsp-api/issues/4228)) ([8b22a69](https://github.com/dasch-swiss/dsp-api/commit/8b22a691c92c418ff5cd329df3d03d37ea6caf2a))
* **sipi:** bump SIPI base image to v6.2.3 ([#4230](https://github.com/dasch-swiss/dsp-api/issues/4230)) ([3175d81](https://github.com/dasch-swiss/dsp-api/commit/3175d812272f4d903c3006453e290c1a152c9557))
* **sipi:** bump SIPI base image to v6.3.0 ([#4238](https://github.com/dasch-swiss/dsp-api/issues/4238)) ([0c9db28](https://github.com/dasch-swiss/dsp-api/commit/0c9db28c5d0470db714f6e87cb9c10bc8b66d3c4))


### Documentation

* add Fuseki engine facts 10 and 11 from the search-query work (DEV-6803) ([#4218](https://github.com/dasch-swiss/dsp-api/issues/4218)) ([af08ff5](https://github.com/dasch-swiss/dsp-api/commit/af08ff5dea4219117f7b4694ff4c59328fdd8d57))
* dsp-api domain model, glossary, and modularization plan ([#4185](https://github.com/dasch-swiss/dsp-api/issues/4185)) ([1b30163](https://github.com/dasch-swiss/dsp-api/commit/1b3016376aeed79b18f3062af13517ad84a37526))


### Enhancements

* **grafana:** add Allocator row to the SIPI dashboard ([#4232](https://github.com/dasch-swiss/dsp-api/issues/4232)) ([6f9d74e](https://github.com/dasch-swiss/dsp-api/commit/6f9d74e058a44c8cc8139a7d55523bf978f88ccf))
* **grafana:** git-synced SIPI dashboard on OTLP metrics ([#4224](https://github.com/dasch-swiss/dsp-api/issues/4224)) ([8595dbf](https://github.com/dasch-swiss/dsp-api/commit/8595dbf9366cb54d80f2b816227365b615856d97))
* **Observability:** make the originating Gravsearch query retrievable from a slow trace (DEV-6858) ([#4227](https://github.com/dasch-swiss/dsp-api/issues/4227)) ([dbf94c6](https://github.com/dasch-swiss/dsp-api/commit/dbf94c693866cf8cb3dfe548e4da4ca30715406c))


### Bug Fixes

* **admin:** don't key the asset-permission cache on the decorative shortcode ([#4236](https://github.com/dasch-swiss/dsp-api/issues/4236)) ([f1aef54](https://github.com/dasch-swiss/dsp-api/commit/f1aef54d627a4e265e99622a325707bbf5d40722))
* **grafana:** plot SIPI working set, not usage-incl-page-cache ([#4226](https://github.com/dasch-swiss/dsp-api/issues/4226)) ([0189c9e](https://github.com/dasch-swiss/dsp-api/commit/0189c9e1d9c6cbaa5b62f124f406f3a1b849b61a))
* **grafana:** scope SIPI panels to the primary VRE host ([#4229](https://github.com/dasch-swiss/dsp-api/issues/4229)) ([01e9bb3](https://github.com/dasch-swiss/dsp-api/commit/01e9bb362d3b0f29ee52b3f77e6f5687c1dbc61f))
* **search:** fix HTTP 500 on common fulltext search terms (DEV-6864) ([#4233](https://github.com/dasch-swiss/dsp-api/issues/4233)) ([8cf16d9](https://github.com/dasch-swiss/dsp-api/commit/8cf16d902334978841c381f9c2f1793f056fb1fa))

## [37.4.0](https://github.com/dasch-swiss/dsp-api/compare/v37.3.0...v37.4.0) (2026-07-27)


### Enhancements

* add experimental /v2/standoff/canonicalize endpoint for rich-text change detection ([#4215](https://github.com/dasch-swiss/dsp-api/issues/4215)) ([6cb36e3](https://github.com/dasch-swiss/dsp-api/commit/6cb36e3329aa98d3d3f79947324f61c8734f6b27))


### Bug Fixes

* correct search-by-label class restriction, standoff filter and count query (DEV-6833) ([#4216](https://github.com/dasch-swiss/dsp-api/issues/4216)) ([9501462](https://github.com/dasch-swiss/dsp-api/commit/9501462eef99a01973761e787732d12f920870ab))

## [37.3.0](https://github.com/dasch-swiss/dsp-api/compare/v37.2.0...v37.3.0) (2026-07-27)


### Maintenances

* bump Sipi to v6.0.0 ([#4205](https://github.com/dasch-swiss/dsp-api/issues/4205)) ([88ad67a](https://github.com/dasch-swiss/dsp-api/commit/88ad67aa1a3a4c86558596d9292ec942464135cd))
* bump Sipi to v6.1.0 ([#4206](https://github.com/dasch-swiss/dsp-api/issues/4206)) ([823533d](https://github.com/dasch-swiss/dsp-api/commit/823533dcd0a43fd403f51910bed6b1ce7bab96b1))
* bump Sipi to v6.2.0 ([#4213](https://github.com/dasch-swiss/dsp-api/issues/4213)) ([857ad6a](https://github.com/dasch-swiss/dsp-api/commit/857ad6a918a7f160d29aa7a0033e308145b3b00e))
* bump Sipi to v6.2.1 ([#4220](https://github.com/dasch-swiss/dsp-api/issues/4220)) ([caa5cb9](https://github.com/dasch-swiss/dsp-api/commit/caa5cb97a975a814d58085179ba6594d0642092d))
* **ci:** attach the Bazel build event JSON to the test jobs ([#4221](https://github.com/dasch-swiss/dsp-api/issues/4221)) ([0e9d1e7](https://github.com/dasch-swiss/dsp-api/commit/0e9d1e7dba2acabc98a99e4b38c2fa25e8787084))
* Dependency updates (patch + minor + all, combined) ([#4194](https://github.com/dasch-swiss/dsp-api/issues/4194)) ([66409db](https://github.com/dasch-swiss/dsp-api/commit/66409db50b2da8d3d713cc685bce0d4d082a3b75))
* **dsp-api:** sync Bazel/sbt maven versions and add drift-sync tooling ([#4210](https://github.com/dasch-swiss/dsp-api/issues/4210)) ([44055bc](https://github.com/dasch-swiss/dsp-api/commit/44055bc4c8b023773dfafadb73d928041993df2b))
* fix misleading object-class-constraint error message ([#4214](https://github.com/dasch-swiss/dsp-api/issues/4214)) ([b8e268b](https://github.com/dasch-swiss/dsp-api/commit/b8e268b4fcad35e2ba4aaa819cfc6c9b217e3def))
* **sipi:** bump SIPI base image to v6.2.2 ([#4222](https://github.com/dasch-swiss/dsp-api/issues/4222)) ([0da9f21](https://github.com/dasch-swiss/dsp-api/commit/0da9f2114e0bba7f38210c165fdee423c8abcd53))


### Documentation

* add Fuseki query-execution engine facts from the SPARQL audit (DEV-6803) ([#4209](https://github.com/dasch-swiss/dsp-api/issues/4209)) ([c85ecc9](https://github.com/dasch-swiss/dsp-api/commit/c85ecc92ef929c4e4974587f3abd47cd1d565ae6))
* capture SPARQL pattern-order conventions from the tile-permission regression (DEV-6800) ([#4201](https://github.com/dasch-swiss/dsp-api/issues/4201)) ([efddb04](https://github.com/dasch-swiss/dsp-api/commit/efddb045e0b92aee529fff8846dd129827d5db2c))
* correct stale metadata-source reference in SipiService comment ([#4202](https://github.com/dasch-swiss/dsp-api/issues/4202)) ([c0e0ee4](https://github.com/dasch-swiss/dsp-api/commit/c0e0ee48fc4c591a34e165b4a088b5ba8ace3ceb))


### Enhancements

* **dsp-api:** cache file permission checks on the image-serving path (DEV-6806) ([#4208](https://github.com/dasch-swiss/dsp-api/issues/4208)) ([bf9f471](https://github.com/dasch-swiss/dsp-api/commit/bf9f471f3dab369bbb987a9cd072200710049fc0))


### Bug Fixes

* **oai:** use public dsp-ingest hostname for OAI file links (DEV-6774) ([#4204](https://github.com/dasch-swiss/dsp-api/issues/4204)) ([21a7f0b](https://github.com/dasch-swiss/dsp-api/commit/21a7f0bc7eb7561cb34c27ba42251ff3c369ce20))
* pass explicit Lucene hit limit in search queries to prevent silent 10k truncation (DEV-6823) ([#4207](https://github.com/dasch-swiss/dsp-api/issues/4207)) ([8351746](https://github.com/dasch-swiss/dsp-api/commit/8351746af891435e9fdfcab383ea417b99158dfe))

## [37.2.0](https://github.com/dasch-swiss/dsp-api/compare/v37.1.0...v37.2.0) (2026-07-22)


### Maintenances

* bazelify the build with rules_scala + rules_oci ([#4187](https://github.com/dasch-swiss/dsp-api/issues/4187)) ([045d739](https://github.com/dasch-swiss/dsp-api/commit/045d7392e8c10abcb9aed12e6005293e35368aba))
* group all scala-steward updates into a single PR ([#4197](https://github.com/dasch-swiss/dsp-api/issues/4197)) ([e1abb9f](https://github.com/dasch-swiss/dsp-api/commit/e1abb9f802b3ba1bc724b254a855efbe2c9a1e90))


### Enhancements

* **dsp-api:** implement Region Preview values (DEV-6758) ([#4193](https://github.com/dasch-swiss/dsp-api/issues/4193)) ([9d1080c](https://github.com/dasch-swiss/dsp-api/commit/9d1080cf750a4cbc9dc671003cf0bbe531d19d24))


### Bug Fixes

* place selective pattern before OPTIONAL blocks in generated entity queries (DEV-6796) ([#4199](https://github.com/dasch-swiss/dsp-api/issues/4199)) ([8dba714](https://github.com/dasch-swiss/dsp-api/commit/8dba714c0476ab905d70b89979942cd28d30a89c))


### Performance Improvements

* skip project lookup in asset-permission check unless restricted view applies (DEV-6797) ([#4200](https://github.com/dasch-swiss/dsp-api/issues/4200)) ([b2c203a](https://github.com/dasch-swiss/dsp-api/commit/b2c203a3174e84361016b9c163baae7ae742e9fb))

## [37.1.0](https://github.com/dasch-swiss/dsp-api/compare/v37.0.0...v37.1.0) (2026-07-12)


### Maintenances

* build the Sipi image with Bazel (rules_oci) instead of sbt ([#4159](https://github.com/dasch-swiss/dsp-api/issues/4159)) ([aa7a42b](https://github.com/dasch-swiss/dsp-api/commit/aa7a42b80c104108fcb727d9d73016941ca0fcaf))
* **build:** move fuseki, ingest, sipi, webapi under modules/ ([#4183](https://github.com/dasch-swiss/dsp-api/issues/4183)) ([d84f7ed](https://github.com/dasch-swiss/dsp-api/commit/d84f7edec0c53b8786e3ea5dd1c9f2ffb2a53122))


### Documentation

* capture ontology, SPARQL and lenient-read conventions from the legal-metadata reviews (DEV-6719) ([#4182](https://github.com/dasch-swiss/dsp-api/issues/4182)) ([afa1e94](https://github.com/dasch-swiss/dsp-api/commit/afa1e940a93b559642af0b5cb72667d8bb2167d0))
* prefer opt.fold over opt.map(...).getOrElse in Scala conventions ([#4188](https://github.com/dasch-swiss/dsp-api/issues/4188)) ([751f5c3](https://github.com/dasch-swiss/dsp-api/commit/751f5c3ee5b88064b1d51e0d85512d80460eb083))


### Enhancements

* add POST /v2/resources/batch to fetch multiple resources by IRI (DEV-6730) ([#4189](https://github.com/dasch-swiss/dsp-api/issues/4189)) ([2237e0f](https://github.com/dasch-swiss/dsp-api/commit/2237e0ff3a746fb43c61ed96c767e25158a6a866))
* eliminate redundant asset compression in project-migration export (DEV-6592) ([#4190](https://github.com/dasch-swiss/dsp-api/issues/4190)) ([af90a88](https://github.com/dasch-swiss/dsp-api/commit/af90a887318407c7c80714a60124962ac73a67f8))
* **gravsearch:** add matchFulltext function ([#4184](https://github.com/dasch-swiss/dsp-api/issues/4184)) ([d2d13d2](https://github.com/dasch-swiss/dsp-api/commit/d2d13d24d1099b52a9bad4199bff244591ad0c5c))
* include resource-side legal info in the CSV download when legal metadata is set (DEV-6721) ([#4186](https://github.com/dasch-swiss/dsp-api/issues/4186)) ([85ca121](https://github.com/dasch-swiss/dsp-api/commit/85ca1215a661be38823748949209b646cddca66f))
* **oai:** expose mime type and direct file link in OAI metadata records (DEV-6684) ([#4166](https://github.com/dasch-swiss/dsp-api/issues/4166)) ([4eac14e](https://github.com/dasch-swiss/dsp-api/commit/4eac14e87fed81734a37bfa5150326655f267471))

## [37.0.0](https://github.com/dasch-swiss/dsp-api/compare/v36.4.0...v37.0.0) (2026-07-06)


### ⚠ BREAKING CHANGES

* rename project legal-info dataAuthorship to defaultDataAuthorship ([#4174](https://github.com/dasch-swiss/dsp-api/issues/4174))

### Maintenances

* add checked-in Metals MCP server for agent workflows ([#4176](https://github.com/dasch-swiss/dsp-api/issues/4176)) ([104f83f](https://github.com/dasch-swiss/dsp-api/commit/104f83fc8de275d0f92d33b6bd0594c81b307143))
* integrate dependency updates ([#4127](https://github.com/dasch-swiss/dsp-api/issues/4127), [#4128](https://github.com/dasch-swiss/dsp-api/issues/4128), [#4129](https://github.com/dasch-swiss/dsp-api/issues/4129), [#4149](https://github.com/dasch-swiss/dsp-api/issues/4149)) ([#4165](https://github.com/dasch-swiss/dsp-api/issues/4165)) ([a91c1be](https://github.com/dasch-swiss/dsp-api/commit/a91c1be2ab5186a048e4ddcf959c8cb433257f62))
* rename project legal-info dataAuthorship to defaultDataAuthorship ([#4174](https://github.com/dasch-swiss/dsp-api/issues/4174)) ([0edfb4b](https://github.com/dasch-swiss/dsp-api/commit/0edfb4b0500c37bed1bae9f20ca8083c6bfcb31b))


### Documentation

* consolidate AGENTS.md into CLAUDE.md ([#4178](https://github.com/dasch-swiss/dsp-api/issues/4178)) ([61131d6](https://github.com/dasch-swiss/dsp-api/commit/61131d664151744f81c13470744b02ac38b3329b))


### Enhancements

* add per-resource authorship property with read and write-on-create (DEV-6662) ([#4157](https://github.com/dasch-swiss/dsp-api/issues/4157)) ([ca9273c](https://github.com/dasch-swiss/dsp-api/commit/ca9273c5cc4e812caaed42d8295e1797d9dbac12))
* add post-create resource authorship edit endpoint (DEV-6669) ([#4158](https://github.com/dasch-swiss/dsp-api/issues/4158)) ([9df9bf5](https://github.com/dasch-swiss/dsp-api/commit/9df9bf5b640586b4607daeb5caf35ee9f20626eb))
* add project-level resource-side legal metadata fields and endpoint (DEV-6661) ([#4156](https://github.com/dasch-swiss/dsp-api/issues/4156)) ([117f5ba](https://github.com/dasch-swiss/dsp-api/commit/117f5ba77f3fd33fea0622ab1590b00101d69ebe))
* RegionPreviewValue support (DEV-6300) ([#4110](https://github.com/dasch-swiss/dsp-api/issues/4110)) ([2901a77](https://github.com/dasch-swiss/dsp-api/commit/2901a772e7e62523fbce945bc91c26aba7edd9ef))


### Bug Fixes

* don't inject order index into JSON-LD value objects on resource create ([#4173](https://github.com/dasch-swiss/dsp-api/issues/4173)) ([a16368d](https://github.com/dasch-swiss/dsp-api/commit/a16368d4a7fb39b58f187a3581403e8ca21bb8fa))
* prevent lost requests on keep-alive connections (root cause of e2e CI flakiness) ([#4179](https://github.com/dasch-swiss/dsp-api/issues/4179)) ([d5d79bd](https://github.com/dasch-swiss/dsp-api/commit/d5d79bd4204afec1c55d56289f3f153b011ef1f4))
* raise ingest export/import timeout to 2 hours (DEV-6717) ([#4180](https://github.com/dasch-swiss/dsp-api/issues/4180)) ([c711ef1](https://github.com/dasch-swiss/dsp-api/commit/c711ef144c8e94060d5323835c267ade89d03445))


### Tests

* dedupe e2e console logger and harden flaky replace-user-iri auth tests ([#4175](https://github.com/dasch-swiss/dsp-api/issues/4175)) ([4c64031](https://github.com/dasch-swiss/dsp-api/commit/4c64031915249245a6101a4a8df86bcc01e624f9))
* fix ~60s e2e suite teardown hang from forked server fiber ([#4172](https://github.com/dasch-swiss/dsp-api/issues/4172)) ([ca5b21f](https://github.com/dasch-swiss/dsp-api/commit/ca5b21f4ba043d0c5bca6a40de22b1dae9baefa0))
* harden flaky maintenance replace-user-iri auth e2e tests ([#4169](https://github.com/dasch-swiss/dsp-api/issues/4169)) ([bbf41e5](https://github.com/dasch-swiss/dsp-api/commit/bbf41e5cd078338e84af6ebc4cc8d58a118a3ae6))
* remove ExportStreamingIT benchmark sweep from CI ([#4177](https://github.com/dasch-swiss/dsp-api/issues/4177)) ([25e61dd](https://github.com/dasch-swiss/dsp-api/commit/25e61dd4ff6d177758f23491df6deecb5a09e4c7))

## [36.4.0](https://github.com/dasch-swiss/dsp-api/compare/v36.3.0...v36.4.0) (2026-06-29)


### Maintenances

* skip CI checks on the release PR (DEV-6678) ([#4162](https://github.com/dasch-swiss/dsp-api/issues/4162)) ([13ee9b6](https://github.com/dasch-swiss/dsp-api/commit/13ee9b64374f63564507af5074a071a47c844d1c))


### Documentation

* **observability:** Gravsearch trace runbook, TraceQL + instrumentation recipes (DEV-6636) ([#4161](https://github.com/dasch-swiss/dsp-api/issues/4161)) ([334fc01](https://github.com/dasch-swiss/dsp-api/commit/334fc01427a5ffd1d1e080dcc7ff003b020a837f))


### Enhancements

* **lists:** add allLanguages query parameter ([#4163](https://github.com/dasch-swiss/dsp-api/issues/4163)) ([9bd6eee](https://github.com/dasch-swiss/dsp-api/commit/9bd6eee4f9278717fba1844c27b7537d8e8e5b45))

## [36.3.0](https://github.com/dasch-swiss/dsp-api/compare/v36.2.0...v36.3.0) (2026-06-22)


### Enhancements

* **Observability:** instrument SearchResponderV2 with per-stage Gravsearch spans (DEV-6635) ([#4155](https://github.com/dasch-swiss/dsp-api/issues/4155)) ([4bfff0f](https://github.com/dasch-swiss/dsp-api/commit/4bfff0f5ec3b0cb0aa9fe451f2d55c9f7473e968))

## [36.2.0](https://github.com/dasch-swiss/dsp-api/compare/v36.1.0...v36.2.0) (2026-06-19)


### Maintenances

* add .kodus-readiness.yml to skip N/A agent-readiness criteria ([#4148](https://github.com/dasch-swiss/dsp-api/issues/4148)) ([c461e80](https://github.com/dasch-swiss/dsp-api/commit/c461e80cad544a80354888ff03ef672bfd446822))


### Documentation

* clarify project data import is unrelated to project migration ([#4151](https://github.com/dasch-swiss/dsp-api/issues/4151)) ([ca13a81](https://github.com/dasch-swiss/dsp-api/commit/ca13a81544965f448eb4ee32c126daf335879785))


### Enhancements

* **maintenance:** increase the time-out for the `TriplestoreService` in the maintenance endpoint (DEV-6655) ([#4154](https://github.com/dasch-swiss/dsp-api/issues/4154)) ([e67ea33](https://github.com/dasch-swiss/dsp-api/commit/e67ea33f244ecc89b5dcfb835479249387bfd79c))


### Bug Fixes

* **maintenance:** allow built-in user IRIs as oldIri in replace-user-iri-in-project (DEV-6650) ([#4152](https://github.com/dasch-swiss/dsp-api/issues/4152)) ([68efd47](https://github.com/dasch-swiss/dsp-api/commit/68efd473dd889f4ea96dd5e6f259fe5c92c943c7))


### Tests

* **Observability:** add span-assertion test harness ([#4153](https://github.com/dasch-swiss/dsp-api/issues/4153)) ([9da239a](https://github.com/dasch-swiss/dsp-api/commit/9da239a6244150ac6cb615309ecea4decdaf27b6))

## [36.1.0](https://github.com/dasch-swiss/dsp-api/compare/v36.0.0...v36.1.0) (2026-06-11)


### Enhancements

* **maintenance:** add POST /admin/maintenance/users/replace-iri endpoint ([#4146](https://github.com/dasch-swiss/dsp-api/issues/4146)) ([d736166](https://github.com/dasch-swiss/dsp-api/commit/d736166d5ee78374aaa0c9c2eff96b40c6461f16))
* **maintenance:** add replace-user-iri-in-project endpoint ([#4147](https://github.com/dasch-swiss/dsp-api/issues/4147)) ([42c7a03](https://github.com/dasch-swiss/dsp-api/commit/42c7a03f89fd83538ee4da125d7aa0e96fe099ea))


### Bug Fixes

* **search:** Skip non-resource IRIs in incoming-links search (DEV-6604) ([#4144](https://github.com/dasch-swiss/dsp-api/issues/4144)) ([e482084](https://github.com/dasch-swiss/dsp-api/commit/e4820841bacbb033704bc02ddaf6cbe497cc6e81))

## [36.0.0](https://github.com/dasch-swiss/dsp-api/compare/v35.10.0...v36.0.0) (2026-06-08)


### ⚠ BREAKING CHANGES

* **sipi:** adopt v5.0.0 (CLI subcommands + distroless base) ([#4084](https://github.com/dasch-swiss/dsp-api/issues/4084))

### Maintenances

* bump Sipi to v5.0.1 ([#4141](https://github.com/dasch-swiss/dsp-api/issues/4141)) ([2d6fabf](https://github.com/dasch-swiss/dsp-api/commit/2d6fabfd4b4fd4514f6d3e19760d5135c9d99fe1))
* Dependency updates ([#4130](https://github.com/dasch-swiss/dsp-api/issues/4130)) ([54c485a](https://github.com/dasch-swiss/dsp-api/commit/54c485a28d96244636c6fa89087ffe0307f1360b))
* isolate coverage upload in its own CI job ([#4143](https://github.com/dasch-swiss/dsp-api/issues/4143)) ([24b009d](https://github.com/dasch-swiss/dsp-api/commit/24b009dfcee286a481bed6d60676c3377835c0a1))


### Documentation

* Add CONVENTIONS.md and REVIEW.md ([#4125](https://github.com/dasch-swiss/dsp-api/issues/4125)) ([d084544](https://github.com/dasch-swiss/dsp-api/commit/d0845448176730ce918b74b77f7801a0e5de9600))


### Enhancements

* Add create-only project data-graph import endpoints (v3) ([#4140](https://github.com/dasch-swiss/dsp-api/issues/4140)) ([e71d787](https://github.com/dasch-swiss/dsp-api/commit/e71d78735348a8934e553ee83818c4a65cac114d))
* **ontology:** Reify LinkValues in transformer ([#4138](https://github.com/dasch-swiss/dsp-api/issues/4138)) ([9ab70c0](https://github.com/dasch-swiss/dsp-api/commit/9ab70c0fc36c2ee02616b46eeb75856a06700c41))
* **ontology:** Synthesise resource and value metadata in transformer ([#4134](https://github.com/dasch-swiss/dsp-api/issues/4134)) ([dbb1787](https://github.com/dasch-swiss/dsp-api/commit/dbb1787d85256a242abb1d0841a0656febdcfcb8))
* **ontology:** Synthesise valueHasString and convert dates to JDN in transformer ([#4136](https://github.com/dasch-swiss/dsp-api/issues/4136)) ([6869d6d](https://github.com/dasch-swiss/dsp-api/commit/6869d6d214d89d8ecba380ca484ab5db9c17ad5c))
* optional explicit value order on create (DEV-6573) ([#4126](https://github.com/dasch-swiss/dsp-api/issues/4126)) ([916d1bc](https://github.com/dasch-swiss/dsp-api/commit/916d1bc2fc93c07592b414672b51217d7e488f21))
* **project-migration:** log progress while packing BagIt export payloads ([#4139](https://github.com/dasch-swiss/dsp-api/issues/4139)) ([580999f](https://github.com/dasch-swiss/dsp-api/commit/580999fded8af4f6e84bdaccd07d8c74965fd3a7))
* **sipi:** adopt v5.0.0 (CLI subcommands + distroless base) ([#4084](https://github.com/dasch-swiss/dsp-api/issues/4084)) ([74c565a](https://github.com/dasch-swiss/dsp-api/commit/74c565ac627614ba1e0876f3fcd6903039bc7d33))


### Bug Fixes

* **ci:** Repair Codecov coverage reporting ([#4131](https://github.com/dasch-swiss/dsp-api/issues/4131)) ([347fbb8](https://github.com/dasch-swiss/dsp-api/commit/347fbb8c97ee9639e9a04d428cb61992780acbdf))

## [35.10.0](https://github.com/dasch-swiss/dsp-api/compare/v35.9.0...v35.10.0) (2026-06-01)


### Maintenances

* Dependency updates ([#4120](https://github.com/dasch-swiss/dsp-api/issues/4120)) ([54a9e27](https://github.com/dasch-swiss/dsp-api/commit/54a9e27633d651ec8236150fc3ee275917bf02fd))
* Upgrade Apache Jena Fuseki to 6.1.0 (DEV-5935) ([#4121](https://github.com/dasch-swiss/dsp-api/issues/4121)) ([1a475ed](https://github.com/dasch-swiss/dsp-api/commit/1a475edeeb127ac417d05e6c2d2945384977e86f))
* Upgrade Jena to 6.1.0 and TopBraid SHACL to 1.5.0 ([#4123](https://github.com/dasch-swiss/dsp-api/issues/4123)) ([b054b54](https://github.com/dasch-swiss/dsp-api/commit/b054b549e3258f5903012e7e58dfd4a09578e39c))


### Enhancements

* Add OntologyTransformer for JSON-LD to Knora base conversion ([#4133](https://github.com/dasch-swiss/dsp-api/issues/4133)) ([5158c32](https://github.com/dasch-swiss/dsp-api/commit/5158c32d39bb069980efe867013919dcdc9aa43f))
* Add placeholder for FileValue and introduce allow-placeholder feature switch (DEV-6567) ([#4119](https://github.com/dasch-swiss/dsp-api/issues/4119)) ([caee0e6](https://github.com/dasch-swiss/dsp-api/commit/caee0e6209af2cf246bbe79108b36b0b77fa2cff))
* stream CSV export response chunked from dsp-api ([#4124](https://github.com/dasch-swiss/dsp-api/issues/4124)) ([4f0f308](https://github.com/dasch-swiss/dsp-api/commit/4f0f3087672cb5ebcd961804c0ff0be4c004963d))


### Bug Fixes

* **export:** lower CSV export batch-size default to 100 (DEV-6336) ([#4132](https://github.com/dasch-swiss/dsp-api/issues/4132)) ([c2c3522](https://github.com/dasch-swiss/dsp-api/commit/c2c3522ffeaa30b674cc4c6d22dd98e55a5eafe8))

## [35.9.0](https://github.com/dasch-swiss/dsp-api/compare/v35.8.1...v35.9.0) (2026-05-12)


### Maintenances

* Add .worktreeinclude for Claude Code worktrees ([#4106](https://github.com/dasch-swiss/dsp-api/issues/4106)) ([2a1dae4](https://github.com/dasch-swiss/dsp-api/commit/2a1dae443cfad1840df80d52a8a445d59df58577))
* auto-symlink .env in worktrees for run-with-dev-db ([#4099](https://github.com/dasch-swiss/dsp-api/issues/4099)) ([26458dc](https://github.com/dasch-swiss/dsp-api/commit/26458dc818368cc68728ad9f63782649dcf0fa5c))
* Extract StandoffMappingService and remove MessageRelay usage ([#4112](https://github.com/dasch-swiss/dsp-api/issues/4112)) ([b515fff](https://github.com/dasch-swiss/dsp-api/commit/b515fffddbbef0db21c93316f3d0e67f648cb6ac))
* migrate learnings to dasch-specs repository ([#4111](https://github.com/dasch-swiss/dsp-api/issues/4111)) ([4fb5449](https://github.com/dasch-swiss/dsp-api/commit/4fb544912528d8f45be5fd9e5a02a645682185a3))
* Remove claude-flow from .claude/settings.json configuration ([#4109](https://github.com/dasch-swiss/dsp-api/issues/4109)) ([7c3cbff](https://github.com/dasch-swiss/dsp-api/commit/7c3cbff831d88a9cc4f0a944dbc3e2e6145b2dea))
* Remove IIIFRequestMessageHandler indirection ([#4104](https://github.com/dasch-swiss/dsp-api/issues/4104)) ([620e8e2](https://github.com/dasch-swiss/dsp-api/commit/620e8e2e9f80d3e7187318815c0a24147723351a))
* Remove MessageRelay and MessageHandler abstractions ([#4113](https://github.com/dasch-swiss/dsp-api/issues/4113)) ([07609cc](https://github.com/dasch-swiss/dsp-api/commit/07609cc1b03f77b727cd35b030b3047ec02a40bf))
* Remove MessageRelay from OntologyResponderV2 ([#4107](https://github.com/dasch-swiss/dsp-api/issues/4107)) ([c559467](https://github.com/dasch-swiss/dsp-api/commit/c559467ee41eefeba78c0694e3918818e855a64d))
* Remove UnsafeZioRun utility class ([#4114](https://github.com/dasch-swiss/dsp-api/issues/4114)) ([3848e3c](https://github.com/dasch-swiss/dsp-api/commit/3848e3ca08e0f2b490d201878d88153651f67fff))
* Remove unused dependencies from QueryTraverser ([#4103](https://github.com/dasch-swiss/dsp-api/issues/4103)) ([807c050](https://github.com/dasch-swiss/dsp-api/commit/807c050688e418df1a19ea223d423cce759b7b0d))
* Replace String|IRI|SmartIri with type ValueIri ([#4101](https://github.com/dasch-swiss/dsp-api/issues/4101)) ([fb4c94c](https://github.com/dasch-swiss/dsp-api/commit/fb4c94ca3e358c9a3861e89be1f9b15f937c21f9))
* Replace ZioHelper utilities with native ZIO operations ([#4115](https://github.com/dasch-swiss/dsp-api/issues/4115)) ([9def755](https://github.com/dasch-swiss/dsp-api/commit/9def755b5645c15b701bcc1242f67e6541a6dafc))


### Enhancements

* **project-migration:** Add optional error message to failed data tasks ([#4108](https://github.com/dasch-swiss/dsp-api/issues/4108)) ([8360b63](https://github.com/dasch-swiss/dsp-api/commit/8360b63630cdb3659e9a16654fd81f26e8480e48))
* Reject built-in user references in attachedToUser on project migration import ([#4117](https://github.com/dasch-swiss/dsp-api/issues/4117)) ([aa2a4e0](https://github.com/dasch-swiss/dsp-api/commit/aa2a4e01011745b59be300d3ea48111ee2d3096c))


### Tests

* Migrate remaining ScalaTest specs to ZIO Test ([#4118](https://github.com/dasch-swiss/dsp-api/issues/4118)) ([2f707a7](https://github.com/dasch-swiss/dsp-api/commit/2f707a75b9b7653296bbda256bd8547f69f16ffd))

## [35.8.1](https://github.com/dasch-swiss/dsp-api/compare/v35.8.0...v35.8.1) (2026-05-04)


### Maintenances

* Clarify "single root resource" parser error message (DEV-6317) ([#4095](https://github.com/dasch-swiss/dsp-api/issues/4095)) ([a2e59ad](https://github.com/dasch-swiss/dsp-api/commit/a2e59adc5409ecec7f5aafddd0cc8b74caa8333f))


### Bug Fixes

* **export:** fix CSV export timeout for large resource classes (DEV-6288) ([#4097](https://github.com/dasch-swiss/dsp-api/issues/4097)) ([d0221c4](https://github.com/dasch-swiss/dsp-api/commit/d0221c4a559b6469c33d8a3f72ddee366a901a92))
* **project-migration:** Use the mounted storage for unzipping the bagit zip (DEV-6334) ([#4098](https://github.com/dasch-swiss/dsp-api/issues/4098)) ([5f1045d](https://github.com/dasch-swiss/dsp-api/commit/5f1045dcf5e9a8ced30383ee824bf69910cf63b1))

## [35.8.0](https://github.com/dasch-swiss/dsp-api/compare/v35.7.0...v35.8.0) (2026-04-27)


### Maintenances

* Verify API healthcheck in CI (DEV-6247) ([#4092](https://github.com/dasch-swiss/dsp-api/issues/4092)) ([fd83dfc](https://github.com/dasch-swiss/dsp-api/commit/fd83dfc938679bf7b83cc38d7cdb8753ea8f5358))


### Enhancements

* **tracing:** Use endpoint path template for low-cardinality span names and add trace&lt;-&gt;log correlation (DEV-6292) ([#4088](https://github.com/dasch-swiss/dsp-api/issues/4088)) ([ddfea9e](https://github.com/dasch-swiss/dsp-api/commit/ddfea9e7df5796bb77720ced442916a76377c6c0))


### Bug Fixes

* **ingest:** Use sttp/tracing client with 1h read timeout for project import ([#4094](https://github.com/dasch-swiss/dsp-api/issues/4094)) ([f933d70](https://github.com/dasch-swiss/dsp-api/commit/f933d70abc3bdf12feb9b9f2fee32d5a6b4c6064))


### Tests

* Pin TDB2 transactions to a single thread in TriplestoreServiceInMemory ([#4091](https://github.com/dasch-swiss/dsp-api/issues/4091)) ([68793e3](https://github.com/dasch-swiss/dsp-api/commit/68793e3222a95a62cb0cfc961f35bddd54d74f0e))

## [35.7.0](https://github.com/dasch-swiss/dsp-api/compare/v35.6.0...v35.7.0) (2026-04-27)


### Maintenances

* **deps:** bump sipi to v4.1.1 ([#4090](https://github.com/dasch-swiss/dsp-api/issues/4090)) ([028c13a](https://github.com/dasch-swiss/dsp-api/commit/028c13a346bd2d581d7ac55a2059676033d06272))
* Patch dependency updates ([#4051](https://github.com/dasch-swiss/dsp-api/issues/4051)) ([3eb0f87](https://github.com/dasch-swiss/dsp-api/commit/3eb0f87807b867046c882d3cf2fb8761930dc7db))
* Replace `String`|`IRI` with type `ResourceIri` and update docs ([#4082](https://github.com/dasch-swiss/dsp-api/issues/4082)) ([402d4be](https://github.com/dasch-swiss/dsp-api/commit/402d4bef6b96b3e8b1cd6ac9a423f2471d337840))


### Documentation

* add XSD regex patterns documentation to query-language.md ([#4089](https://github.com/dasch-swiss/dsp-api/issues/4089)) ([ab6382d](https://github.com/dasch-swiss/dsp-api/commit/ab6382d5e6e52cc23da5f62e3b4cae435b92da10))


### Enhancements

* Move Fuseki Docker image publishing to dsp-api (DEV-6277) ([#4087](https://github.com/dasch-swiss/dsp-api/issues/4087)) ([72cda16](https://github.com/dasch-swiss/dsp-api/commit/72cda164a62c1c9a2adea440c8cecdae078ae5d8))


### Bug Fixes

* **project-migration:** Include system admin project members as normal users in export (DEV-6281) ([#4086](https://github.com/dasch-swiss/dsp-api/issues/4086)) ([ce689c4](https://github.com/dasch-swiss/dsp-api/commit/ce689c45355f5a496833dd46b0e8bdd820ba9535))

## [35.6.0](https://github.com/dasch-swiss/dsp-api/compare/v35.5.0...v35.6.0) (2026-04-20)


### Maintenances

* Dependency updates ([#4080](https://github.com/dasch-swiss/dsp-api/issues/4080)) ([faed2e0](https://github.com/dasch-swiss/dsp-api/commit/faed2e06f41569d9920aa1be5ef3647065eea05f))
* **deps:** bump sipi to v4.1.0 ([#4083](https://github.com/dasch-swiss/dsp-api/issues/4083)) ([d26ac17](https://github.com/dasch-swiss/dsp-api/commit/d26ac175eac615f4ce25db1612a39e0a3ebbc381))
* Remove unused CLEAN_TMP_DIR env vars from Sipi config (DEV-5090) ([#4081](https://github.com/dasch-swiss/dsp-api/issues/4081)) ([22ffb3f](https://github.com/dasch-swiss/dsp-api/commit/22ffb3fa4b31feb0e0a495e480e3bdb2cd5f0170))
* Update to JDK 25 (DEV-6235) ([#4075](https://github.com/dasch-swiss/dsp-api/issues/4075)) ([6a87c56](https://github.com/dasch-swiss/dsp-api/commit/6a87c561295037aacb45432cdf50f355ebc92cf5))


### Documentation

* **project-migration:** Add project migration export/import documentation ([#4076](https://github.com/dasch-swiss/dsp-api/issues/4076)) ([2fa58ac](https://github.com/dasch-swiss/dsp-api/commit/2fa58acbc3efa52e8b5e2f8834922ec28b74e3dd))


### Enhancements

* **ingest:** Add OpenTelemetry tracing to ingest service (DEV-6248) ([#4079](https://github.com/dasch-swiss/dsp-api/issues/4079)) ([f491886](https://github.com/dasch-swiss/dsp-api/commit/f49188651c15db1636a9690f752ba44a7e59c844))


### Bug Fixes

* **docker:** fix dsp-api healthcheck curl missing ([#4078](https://github.com/dasch-swiss/dsp-api/issues/4078)) ([99cb83b](https://github.com/dasch-swiss/dsp-api/commit/99cb83b0d559aedbc4d883b08eb0a52855295dcd))
* **tracing:** Fix traceparent propagation from dsp-app through API to Fuseki (DEV-5672) ([#4074](https://github.com/dasch-swiss/dsp-api/issues/4074)) ([98c42fd](https://github.com/dasch-swiss/dsp-api/commit/98c42fd9527b53641fad3fe8348b06657deddf8d))

## [35.5.0](https://github.com/dasch-swiss/dsp-api/compare/v35.4.0...v35.5.0) (2026-04-13)


### Maintenances

* Dependency updates ([#4054](https://github.com/dasch-swiss/dsp-api/issues/4054)) ([a0d676e](https://github.com/dasch-swiss/dsp-api/commit/a0d676e7534e19bf76204c047b881cee20c6dfa4))
* Migrate ResourceIri and ValueIri to standalone types (DEV-6231) ([#4072](https://github.com/dasch-swiss/dsp-api/issues/4072)) ([e13f4dc](https://github.com/dasch-swiss/dsp-api/commit/e13f4dc4fb4065791864c59e83e0a30b1fa2bfc6))
* Migrate to rdf4j changeLinkMetadata (DEV-6219) ([#4064](https://github.com/dasch-swiss/dsp-api/issues/4064)) ([7614152](https://github.com/dasch-swiss/dsp-api/commit/7614152dc802159b7c7db930ec38d4a4493cc335))
* Migrate to rdf4j changeLinkTarget (DEV-6205) ([#4059](https://github.com/dasch-swiss/dsp-api/issues/4059)) ([7582ecb](https://github.com/dasch-swiss/dsp-api/commit/7582ecbb981645f77329472994c988a72698d512))
* Migrate to rdf4j changePropertyGuiElement (DEV-6201) ([#4050](https://github.com/dasch-swiss/dsp-api/issues/4050)) ([7558b2b](https://github.com/dasch-swiss/dsp-api/commit/7558b2b4532ad70b4af16e9de87c8758e49a9f84))
* Migrate to rdf4j createLink (DEV-6207) ([#4061](https://github.com/dasch-swiss/dsp-api/issues/4061)) ([f291175](https://github.com/dasch-swiss/dsp-api/commit/f29117584fdc74a6334f4d889bdbf0b5c2d24082))
* Migrate to rdf4j createOntology (DEV-6198) ([#4047](https://github.com/dasch-swiss/dsp-api/issues/4047)) ([c2869eb](https://github.com/dasch-swiss/dsp-api/commit/c2869eb1998df425c1b5d71a8442b9c7744385a9))
* Migrate to rdf4j deleteValue (DEV-6199) ([#4049](https://github.com/dasch-swiss/dsp-api/issues/4049)) ([3693f5f](https://github.com/dasch-swiss/dsp-api/commit/3693f5fd0dd4cfc03797f14f5356c494959fcd4d))
* Migrate to rdf4j gravsearch get incomingImageLinks (DEV-6229) ([#4067](https://github.com/dasch-swiss/dsp-api/issues/4067)) ([4b5c305](https://github.com/dasch-swiss/dsp-api/commit/4b5c305fe186a8622dee49497587b5a4eb5659eb))
* Migrate to rdf4j gravsearch getResourceWithSpecificProperties (DEV-6230) ([#4068](https://github.com/dasch-swiss/dsp-api/issues/4068)) ([e473646](https://github.com/dasch-swiss/dsp-api/commit/e4736469408acd404a38af95768a51316d2025a1))
* Migrate to rdf4j searchFullText (DEV-6222) ([#4066](https://github.com/dasch-swiss/dsp-api/issues/4066)) ([3361fa0](https://github.com/dasch-swiss/dsp-api/commit/3361fa0157b0225c4f40ef54e8f782cb3c2581b0))
* Remove Twirl and consolidate SPARQL query documentation (DEV-6231) ([#4069](https://github.com/dasch-swiss/dsp-api/issues/4069)) ([5aa3b58](https://github.com/dasch-swiss/dsp-api/commit/5aa3b58bc14c219f1849ead2ba33a1bfe1fa948f))
* Remove unused addValueVersion Twirl template (DEV-6220) ([#4065](https://github.com/dasch-swiss/dsp-api/issues/4065)) ([c3a8652](https://github.com/dasch-swiss/dsp-api/commit/c3a8652fa3c68dc4548ee2849da31616eb393e8b))
* Remove unused checkValueDeletion Twirl template (DEV-6207) ([#4062](https://github.com/dasch-swiss/dsp-api/issues/4062)) ([9bdd686](https://github.com/dasch-swiss/dsp-api/commit/9bdd686744e2d13737712cf3d6b32cbb60b5eaeb))
* Update E2E test runner to ubuntu-latest-large-runner ([#4056](https://github.com/dasch-swiss/dsp-api/issues/4056)) ([8b8a765](https://github.com/dasch-swiss/dsp-api/commit/8b8a765d1ced8b8000979e82f995706628cea1c8))
* update run-with-dev-db ([#4045](https://github.com/dasch-swiss/dsp-api/issues/4045)) ([764acd8](https://github.com/dasch-swiss/dsp-api/commit/764acd860212325533dd0c920069b04a0848d2f9))
* upgrade Sipi to v4.0.1 ([#4063](https://github.com/dasch-swiss/dsp-api/issues/4063)) ([e843210](https://github.com/dasch-swiss/dsp-api/commit/e8432106a466bda210483be5a91e16df45f099e2))


### Documentation

* Add development guides and introduce fix-markdownlint skill (DEV-6231) ([#4073](https://github.com/dasch-swiss/dsp-api/issues/4073)) ([578d564](https://github.com/dasch-swiss/dsp-api/commit/578d564fd2037801647c44c0803545ac55576c33))
* update test data placement heuristic ([#4057](https://github.com/dasch-swiss/dsp-api/issues/4057)) ([0f47d23](https://github.com/dasch-swiss/dsp-api/commit/0f47d23459e696dd9e6ca96b2c2a70a584001add))


### Enhancements

* Add OntologyMappingExternalIri value type with namespace and host validation ([#4048](https://github.com/dasch-swiss/dsp-api/issues/4048)) ([dfdbf0b](https://github.com/dasch-swiss/dsp-api/commit/dfdbf0b9577449db0a10f74f080def95d2e1d027))
* **project-migration:** idempotent user handling for export and import ([#4040](https://github.com/dasch-swiss/dsp-api/issues/4040)) ([0c816ba](https://github.com/dasch-swiss/dsp-api/commit/0c816bad221bf160aeb4c2c15281ac2535474f8a))


### Bug Fixes

* **export:** return plain string footnotes in CSV resource download ([#4044](https://github.com/dasch-swiss/dsp-api/issues/4044)) ([37a0aa5](https://github.com/dasch-swiss/dsp-api/commit/37a0aa57d49a730e689aaa0dcc68d749f1b7d3fd))
* **project-migration:** Relax import constraint and fix import admin data query ([#4046](https://github.com/dasch-swiss/dsp-api/issues/4046)) ([9726d34](https://github.com/dasch-swiss/dsp-api/commit/9726d341830741548bea66f8ddf314137c59511f))
* structured error details for mapping IRI validation in API v3 (DEV-6194) ([#4041](https://github.com/dasch-swiss/dsp-api/issues/4041)) ([90fdd36](https://github.com/dasch-swiss/dsp-api/commit/90fdd36127fa8f9adc1ad5a0f9c4f1b2fabde27c))

## [35.4.0](https://github.com/dasch-swiss/dsp-api/compare/v35.3.0...v35.4.0) (2026-03-30)


### Maintenances

* Migrate getResourceValueVersionHistory Twirl template to rdf4j (DEV-6137) ([#4026](https://github.com/dasch-swiss/dsp-api/issues/4026)) ([5c5a4bb](https://github.com/dasch-swiss/dsp-api/commit/5c5a4bbcd2ddf755a7b5ecb66c16b518e8820bbf))
* Migrate to rdf4j addCardinalitiesToClass (DEV-6177) ([#4033](https://github.com/dasch-swiss/dsp-api/issues/4033)) ([e96949a](https://github.com/dasch-swiss/dsp-api/commit/e96949a4c47648531a6f71f97d4df0fbfc8c6ba4))
* Migrate to rdf4j createNewMapping (DEV-6182) ([#4037](https://github.com/dasch-swiss/dsp-api/issues/4037)) ([d7c4f79](https://github.com/dasch-swiss/dsp-api/commit/d7c4f79f7f6e52b580733a09963956bb4f0583b6))
* Migrate to rdf4j deleteClass (DEV-6184) ([#4039](https://github.com/dasch-swiss/dsp-api/issues/4039)) ([afdfd95](https://github.com/dasch-swiss/dsp-api/commit/afdfd954af0b805d5b068b3058507e946137276d))
* Migrate to rdf4j deleteResource (DEV-6181) ([#4036](https://github.com/dasch-swiss/dsp-api/issues/4036)) ([a25ddf6](https://github.com/dasch-swiss/dsp-api/commit/a25ddf65f43d5bb1a037a6e7e50e0880745c2d53))
* Migrate to rdf4j eraseResource (DEV-6178) ([#4034](https://github.com/dasch-swiss/dsp-api/issues/4034)) ([7d976e1](https://github.com/dasch-swiss/dsp-api/commit/7d976e173f3573ebe40cf6cd20d7cad980e1426c))
* Migrate to rdf4j getResourcePropertiesAndValues (DEV-6171) ([#4032](https://github.com/dasch-swiss/dsp-api/issues/4032)) ([d7ea73f](https://github.com/dasch-swiss/dsp-api/commit/d7ea73f2f7d4fdf15ded4a5b8a9e74fcfd05f0d9))
* Migrate to rdf4j replaceClassCardinalities (DEV-6179) ([#4035](https://github.com/dasch-swiss/dsp-api/issues/4035)) ([d812983](https://github.com/dasch-swiss/dsp-api/commit/d812983c60ffef35671cf4dc3776a743afc9c9e1))


### Enhancements

* OAI record export (DEV-5946) ([#4030](https://github.com/dasch-swiss/dsp-api/issues/4030)) ([2679df9](https://github.com/dasch-swiss/dsp-api/commit/2679df9c02a626516231b73907c004db5f806800))
* **ontology:** Add external ontology mapping endpoints (DEV-6011) ([#3998](https://github.com/dasch-swiss/dsp-api/issues/3998)) ([77f5021](https://github.com/dasch-swiss/dsp-api/commit/77f5021256f79a42f9a21c4dfdbd49716cf062e9))
* revision of SHACL shapes (DEV-6158) ([#4029](https://github.com/dasch-swiss/dsp-api/issues/4029)) ([fd3d136](https://github.com/dasch-swiss/dsp-api/commit/fd3d136112b0c4662fdb0a7d0693f8cc6b7c69fb))


### Bug Fixes

* **export:** use ontology cache for subclass lookup in CSV export (DEV-5952) ([#4038](https://github.com/dasch-swiss/dsp-api/issues/4038)) ([4a7f638](https://github.com/dasch-swiss/dsp-api/commit/4a7f6384698a60a574b92c95a467d334b7437ccc))

## [35.3.0](https://github.com/dasch-swiss/dsp-api/compare/v35.2.0...v35.3.0) (2026-03-23)


### Maintenances

* **claude:** Move coding hints from dasch-claude-plugin into repo ([#3997](https://github.com/dasch-swiss/dsp-api/issues/3997)) ([0f85b6d](https://github.com/dasch-swiss/dsp-api/commit/0f85b6dcc3093f27c1036d17a83a9eccd011a636))
* **jwt:** Replace jwt-scala library (DEV-6058) ([#4010](https://github.com/dasch-swiss/dsp-api/issues/4010)) ([c3587bd](https://github.com/dasch-swiss/dsp-api/commit/c3587bda5889142cf5655ccabf599984582b47d7))
* Migrate getAllResourcesInProjectPrequery to rdf4j ([#4024](https://github.com/dasch-swiss/dsp-api/issues/4024)) ([d95ac30](https://github.com/dasch-swiss/dsp-api/commit/d95ac30d10661e71fc432ccde5e1c3cb909096fe))
* Migrate getGraphData Twirl SPARQL template to rdf4j query builder (DEV-6130) ([#4022](https://github.com/dasch-swiss/dsp-api/issues/4022)) ([3ccad47](https://github.com/dasch-swiss/dsp-api/commit/3ccad474926af2ec8358b367f12597dff080c187))
* Migrate getMapping Twirl template to rdf4j ([#4023](https://github.com/dasch-swiss/dsp-api/issues/4023)) ([4113c5b](https://github.com/dasch-swiss/dsp-api/commit/4113c5b18d35ab9bfd2480819378d478080e9e0e))
* Migrate getResourcesByClassInProjectPrequery to rdf4j (DEV-6153) ([#4028](https://github.com/dasch-swiss/dsp-api/issues/4028)) ([054ecef](https://github.com/dasch-swiss/dsp-api/commit/054ecef3f060deda777548d27e95b93bccaad75c))
* Migrate getStandoffTagByUUID to rdf4j (DEV-6135) ([#4025](https://github.com/dasch-swiss/dsp-api/issues/4025)) ([00b62eb](https://github.com/dasch-swiss/dsp-api/commit/00b62eb560105d96aaa880dba6f2eddb3bcd872d))
* Migrate isOntologyUsed Twirl template to rdf4j (DEV-6152) ([#4027](https://github.com/dasch-swiss/dsp-api/issues/4027)) ([fdcd883](https://github.com/dasch-swiss/dsp-api/commit/fdcd883b862370e3e3c85234b2c80d8ff20a9e5e))
* Patch dependency updates ([#4000](https://github.com/dasch-swiss/dsp-api/issues/4000)) ([e46ba15](https://github.com/dasch-swiss/dsp-api/commit/e46ba15b9245382c48da50b8e32740b96bc79d27))
* Replace quill dependency with plain JDBC (DEV-6053) ([#4006](https://github.com/dasch-swiss/dsp-api/issues/4006)) ([191cf7a](https://github.com/dasch-swiss/dsp-api/commit/191cf7a0377687d9c900b63ea6e5fde61f9bf203))
* upgrade Sipi to v4.0.0 ([#4021](https://github.com/dasch-swiss/dsp-api/issues/4021)) ([f45ae1c](https://github.com/dasch-swiss/dsp-api/commit/f45ae1c5d96fea30d46e130ef0ac1d0b0c94ad4f))


### Documentation

* **CLAUDE:** avoid "Knora" in human-readable text ([#4007](https://github.com/dasch-swiss/dsp-api/issues/4007)) ([638d020](https://github.com/dasch-swiss/dsp-api/commit/638d0209397098c57d0a2c3a26c64f26a68656ad))
* direct external contributors to info@dasch.swiss ([#4019](https://github.com/dasch-swiss/dsp-api/issues/4019)) ([dd65b4d](https://github.com/dasch-swiss/dsp-api/commit/dd65b4d55e3feece0a1b72cbbfe3b2e24f0c6e8b))
* rename dsp-das to dsp-app in learnings after repo rename ([#4013](https://github.com/dasch-swiss/dsp-api/issues/4013)) ([0b7e808](https://github.com/dasch-swiss/dsp-api/commit/0b7e80897b4d01788dab62d67bb64920971fc445))


### Enhancements

* Add SHACL validation to project import ([#4005](https://github.com/dasch-swiss/dsp-api/issues/4005)) ([512f91d](https://github.com/dasch-swiss/dsp-api/commit/512f91d82f3235928118a9652eac09c779cb1221))


### Bug Fixes

* **api:** add catch-all 500 error variant to tapir endpoint error outputs ([#4009](https://github.com/dasch-swiss/dsp-api/issues/4009)) ([c91c7bd](https://github.com/dasch-swiss/dsp-api/commit/c91c7bd30151ca8b333bb049cc9fbb5c0aa5a66c))
* **ci:** add checkout step to Claude Code workflow ([#4014](https://github.com/dasch-swiss/dsp-api/issues/4014)) ([3ba9989](https://github.com/dasch-swiss/dsp-api/commit/3ba9989aa7757bfbac32551789d771016ee44174))
* **export:** Add read timeout to streaming triplestore requests ([#4017](https://github.com/dasch-swiss/dsp-api/issues/4017)) ([618b25d](https://github.com/dasch-swiss/dsp-api/commit/618b25d0cbf4b11502be2fae34d95559ca728c99))
* **export:** include footnotes in CSV resource download ([#4018](https://github.com/dasch-swiss/dsp-api/issues/4018)) ([2c70df3](https://github.com/dasch-swiss/dsp-api/commit/2c70df3c8b6bf8ff8640a4dee0f886297d6898f5))
* **export:** include subclass instances in CSV export (DEV-5952) ([#4003](https://github.com/dasch-swiss/dsp-api/issues/4003)) ([f3e920d](https://github.com/dasch-swiss/dsp-api/commit/f3e920ddda9fafaf36212af9ecb698e42cc71f0d))
* **exporting resource:** make withChildren recurse through all list descendants ([#4008](https://github.com/dasch-swiss/dsp-api/issues/4008)) ([609e9a4](https://github.com/dasch-swiss/dsp-api/commit/609e9a4b5995f029672b86f88238860cc6ef1cbf))
* **migration-import:** Upload timeout and memory leaks ([#4020](https://github.com/dasch-swiss/dsp-api/issues/4020)) ([270dea4](https://github.com/dasch-swiss/dsp-api/commit/270dea4b1fd2b58eccafe6bbf9ef3dc95989c364))
* **test:** increase default read timeout in TestApiClient to fix flaky E2E test ([#4011](https://github.com/dasch-swiss/dsp-api/issues/4011)) ([07cc866](https://github.com/dasch-swiss/dsp-api/commit/07cc8662738ca06731f899ad32aadb1ab2eb95dc))


### Performance Improvements

* **export:** Stream Fuseki HTTP responses to avoid multi-GB memory spikes ([#4012](https://github.com/dasch-swiss/dsp-api/issues/4012)) ([e0820a6](https://github.com/dasch-swiss/dsp-api/commit/e0820a68c87d9270aff78d813c2930d0684acce8))


### Tests

* **e2e:** Mark flaky custom IRI suite in AdminUsersEndpointsE2ESpec ([#4016](https://github.com/dasch-swiss/dsp-api/issues/4016)) ([2da7e40](https://github.com/dasch-swiss/dsp-api/commit/2da7e40c38370b67e79fa0ddb2f603055fe9d080))

## [35.2.0](https://github.com/dasch-swiss/dsp-api/compare/v35.1.0...v35.2.0) (2026-03-16)


### Maintenances

* Major dependency updates ([#3983](https://github.com/dasch-swiss/dsp-api/issues/3983)) ([74d3b43](https://github.com/dasch-swiss/dsp-api/commit/74d3b439b45d7611ba2fff630afd06286853e8b0))
* Minor dependency updates ([#4001](https://github.com/dasch-swiss/dsp-api/issues/4001)) ([52071cf](https://github.com/dasch-swiss/dsp-api/commit/52071cf4eb29bdfd8e0699c1abb2ab88a9ba9401))
* Patch dependency updates ([#3981](https://github.com/dasch-swiss/dsp-api/issues/3981)) ([8b573d6](https://github.com/dasch-swiss/dsp-api/commit/8b573d6e2303dda19bca6309314c972febb32044))
* update docs ([#3999](https://github.com/dasch-swiss/dsp-api/issues/3999)) ([0aa5edd](https://github.com/dasch-swiss/dsp-api/commit/0aa5edd90f782707492cf2c619ca51d29c9673cc))


### Enhancements

* **dsp-api:** Integrate assets to project migration export/import (DEV-5889) ([#3985](https://github.com/dasch-swiss/dsp-api/issues/3985)) ([1e94a23](https://github.com/dasch-swiss/dsp-api/commit/1e94a23a8af098006b58caf97bb1874a441d25c1))
* Prevent system admin users from being exported or imported ([#3992](https://github.com/dasch-swiss/dsp-api/issues/3992)) ([93493c8](https://github.com/dasch-swiss/dsp-api/commit/93493c8ebf80a9a3e94c023c7ee2f1a8a7c69524))
* **webapi:** add StillImageVectorFileValue SVG support (DEV-5963) ([#3994](https://github.com/dasch-swiss/dsp-api/issues/3994)) ([9394b20](https://github.com/dasch-swiss/dsp-api/commit/9394b20d06f5b634161ac2c2583f173f49ae83cc))


### Bug Fixes

* **resources:** cross-type StillImage replace silently does nothing (DEV-6008) ([#3996](https://github.com/dasch-swiss/dsp-api/issues/3996)) ([a6bdf8d](https://github.com/dasch-swiss/dsp-api/commit/a6bdf8d7309a34411a14487ae497f2eadecddb48))

## [35.1.0](https://github.com/dasch-swiss/dsp-api/compare/v35.0.0...v35.1.0) (2026-03-09)


### Maintenances

* upgrade Sipi to v3.17.2 ([#3987](https://github.com/dasch-swiss/dsp-api/issues/3987)) ([03a35cf](https://github.com/dasch-swiss/dsp-api/commit/03a35cf21141591700f5c799f7fb93796a0b85d6))
* upgrade Sipi to v3.18.0 ([#3990](https://github.com/dasch-swiss/dsp-api/issues/3990)) ([aeb1689](https://github.com/dasch-swiss/dsp-api/commit/aeb1689f71d8e81aa3da0421b20f42f0d47a08c1))


### Documentation

* add project data models and external ontology linking documentation (DEV-5976) ([#3988](https://github.com/dasch-swiss/dsp-api/issues/3988)) ([20354e1](https://github.com/dasch-swiss/dsp-api/commit/20354e15b0db276d5a0c4de45d59edf0f42cf10d))
* **learnings:** Docker Compose dev stack startup ordering ([#3989](https://github.com/dasch-swiss/dsp-api/issues/3989)) ([47b0adb](https://github.com/dasch-swiss/dsp-api/commit/47b0adbb62668a844935a9f7b907bca90cf6058e))


### Enhancements

* **ingest:** Import and export as bagit (DEV-5888) ([#3980](https://github.com/dasch-swiss/dsp-api/issues/3980)) ([2cb3fff](https://github.com/dasch-swiss/dsp-api/commit/2cb3fff3cdadd9bc6ae5b2e688a6bbcd81f3527a))

## [35.0.0](https://github.com/dasch-swiss/dsp-api/compare/v34.4.1...v35.0.0) (2026-03-02)


### ⚠ BREAKING CHANGES

* Remove deprecated admin export/import endpoints and related dead code (DEV-5885) ([#3954](https://github.com/dasch-swiss/dsp-api/issues/3954))

### Maintenances

* add .claude/worktrees/ to .gitignore ([#3973](https://github.com/dasch-swiss/dsp-api/issues/3973)) ([4fadcc2](https://github.com/dasch-swiss/dsp-api/commit/4fadcc248bbb153be858012d70e6e6fc41f1e82e))
* add Claude Code GitHub Action for [@claude](https://github.com/claude) mentions ([#3979](https://github.com/dasch-swiss/dsp-api/issues/3979)) ([5b7ab1a](https://github.com/dasch-swiss/dsp-api/commit/5b7ab1a7b208befb7c50c649eda61f15a76b14e8))
* Dependency updates ([#3984](https://github.com/dasch-swiss/dsp-api/issues/3984)) ([993974d](https://github.com/dasch-swiss/dsp-api/commit/993974d9161a966fb405c5100c685b3880fc9456))
* Minor dependency updates ([#3982](https://github.com/dasch-swiss/dsp-api/issues/3982)) ([709aca6](https://github.com/dasch-swiss/dsp-api/commit/709aca641f96b74ec129e122a3fe9d20ca827270))
* replace BuildJet runners with GitHub-hosted ubuntu-latest ([#3975](https://github.com/dasch-swiss/dsp-api/issues/3975)) ([a5506e2](https://github.com/dasch-swiss/dsp-api/commit/a5506e288136ee81c55e6f794a98f6e14244f923))
* Replace ZLayer.makeSome macro with layer combinators ([#3971](https://github.com/dasch-swiss/dsp-api/issues/3971)) ([6c990e7](https://github.com/dasch-swiss/dsp-api/commit/6c990e76f0e11edbb7846027f3107f34ec271e72))
* upgrade Sipi to v3.17.1 and check CLI exit codes (DEV-5940) ([#3978](https://github.com/dasch-swiss/dsp-api/issues/3978)) ([2702fcd](https://github.com/dasch-swiss/dsp-api/commit/2702fcd76697e70a6c9436954adf18e72e0ceb9a))
* Use ZIO.config for features ([#3972](https://github.com/dasch-swiss/dsp-api/issues/3972)) ([26acb54](https://github.com/dasch-swiss/dsp-api/commit/26acb5460fe2546d9a84a664190f776825fb3fdf))


### Documentation

* add configuration learning — fuseki remote dev db recipe ([#3951](https://github.com/dasch-swiss/dsp-api/issues/3951)) ([05c25a7](https://github.com/dasch-swiss/dsp-api/commit/05c25a751f7f9f2cf9e0fe6c9a5770b1e50dcdd5))
* **learnings:** add structured learnings from recent work ([#3945](https://github.com/dasch-swiss/dsp-api/issues/3945)) ([d3e3e82](https://github.com/dasch-swiss/dsp-api/commit/d3e3e822765d869fbcd86db24f4d64564ffd7bfb))


### Enhancements

* Add feature flag which deactivates project migration imports (DEV-5887) ([#3974](https://github.com/dasch-swiss/dsp-api/issues/3974)) ([a737202](https://github.com/dasch-swiss/dsp-api/commit/a737202a571d9375279b70e95c90abbb18e856b5))
* Add project migration export as bagit zip (DEV-5886) ([#3960](https://github.com/dasch-swiss/dsp-api/issues/3960)) ([7a659e3](https://github.com/dasch-swiss/dsp-api/commit/7a659e3633bbff27ba8f9d25770ed2f0e720ed9f))
* **dsp-api:** Add rdf migration import (DEV-5887) ([#3976](https://github.com/dasch-swiss/dsp-api/issues/3976)) ([b7cecce](https://github.com/dasch-swiss/dsp-api/commit/b7ceccea99bd963e31c4cc339ded8baa084c78f7))
* Remove deprecated admin export/import endpoints and related dead code (DEV-5885) ([#3954](https://github.com/dasch-swiss/dsp-api/issues/3954)) ([9b45c84](https://github.com/dasch-swiss/dsp-api/commit/9b45c846b6b711b138d3c18861cb8368f8b6edb6))


### Bug Fixes

* Avoid unnecessary recompilation caused by BuildInfo timestamp ([#3963](https://github.com/dasch-swiss/dsp-api/issues/3963)) ([a9c9e95](https://github.com/dasch-swiss/dsp-api/commit/a9c9e95988a838c0f26f4f51ccd52c899498b61e))
* Fork JVM for sbt run so Ctrl+C shuts down cleanly ([#3962](https://github.com/dasch-swiss/dsp-api/issues/3962)) ([102530d](https://github.com/dasch-swiss/dsp-api/commit/102530d4f77601f266e02c3260bd0db2c5c6b01e))
* Mark flaky E2E test with timeout and flaky annotations ([#3965](https://github.com/dasch-swiss/dsp-api/issues/3965)) ([f0934c7](https://github.com/dasch-swiss/dsp-api/commit/f0934c72196b99632edcdfc0bbbb22af34d78ffd))
* Suppress noisy Jena debug logs ([#3964](https://github.com/dasch-swiss/dsp-api/issues/3964)) ([35188c9](https://github.com/dasch-swiss/dsp-api/commit/35188c979026e41c8225d0fb8790505b961117c9))


### Performance Improvements

* use FILTER NOT EXISTS for resource count query ([#3961](https://github.com/dasch-swiss/dsp-api/issues/3961)) ([9c1f67b](https://github.com/dasch-swiss/dsp-api/commit/9c1f67b3286b9c5bb31ba6c9ebe6557699641980))

## [34.4.1](https://github.com/dasch-swiss/dsp-api/compare/v34.4.0...v34.4.1) (2026-02-18)


### Bug Fixes

* Preserve value ordering across all types (DEV-5869) ([#3957](https://github.com/dasch-swiss/dsp-api/issues/3957)) ([cde49ee](https://github.com/dasch-swiss/dsp-api/commit/cde49ee0463841e640c31e94d5267199026a6600))

## [34.4.0](https://github.com/dasch-swiss/dsp-api/compare/v34.3.0...v34.4.0) (2026-02-17)


### Enhancements

* Add BagIt library (minimal implementation of https://www.rfc-editor.org/rfc/rfc8493) ([#3950](https://github.com/dasch-swiss/dsp-api/issues/3950)) ([112effd](https://github.com/dasch-swiss/dsp-api/commit/112effda9ed8e72a54b6e3ac0ff6f07e6b1a9540))


### Bug Fixes

* batch-create value ordering for all value types (DEV-5869) ([#3944](https://github.com/dasch-swiss/dsp-api/issues/3944)) ([c6c49b9](https://github.com/dasch-swiss/dsp-api/commit/c6c49b984cd7f5de440c1f425824d4eed20046eb))
* Eliminate flaky OntologyResponderV2Spec tests ([#3952](https://github.com/dasch-swiss/dsp-api/issues/3952)) ([d97f6be](https://github.com/dasch-swiss/dsp-api/commit/d97f6be8c5215cbc431f959a3072e5a1049c956f))

## [34.3.0](https://github.com/dasch-swiss/dsp-api/compare/v34.2.2...v34.3.0) (2026-02-16)


### Maintenances

* **admin-export:** Deprecate endpoints relating to admin export/import (DEV-5823) ([#3941](https://github.com/dasch-swiss/dsp-api/issues/3941)) ([674b8f3](https://github.com/dasch-swiss/dsp-api/commit/674b8f3f8a86d6e00574349674063aad9c92cbfd))
* Dependency updates ([#3949](https://github.com/dasch-swiss/dsp-api/issues/3949)) ([2411955](https://github.com/dasch-swiss/dsp-api/commit/24119551a9da7c3320b69e949b4b06b06c01b5f9))
* Minor dependency updates ([#3947](https://github.com/dasch-swiss/dsp-api/issues/3947)) ([48d9d03](https://github.com/dasch-swiss/dsp-api/commit/48d9d03e4b264f899af66e029b001622436dafbe))
* Patch dependency updates ([#3946](https://github.com/dasch-swiss/dsp-api/issues/3946)) ([4e46475](https://github.com/dasch-swiss/dsp-api/commit/4e464756520bf3b830bc9d731ec132d2b0401970))


### Enhancements

* Add PUT /v2/values/order endpoint to reorder values (DEV-5859) ([#3943](https://github.com/dasch-swiss/dsp-api/issues/3943)) ([134844b](https://github.com/dasch-swiss/dsp-api/commit/134844bfc0efc95a71120077de0a7af119ca2d3e))
* Add stub v3 api for project data export/import (DEV-5824) ([#3937](https://github.com/dasch-swiss/dsp-api/issues/3937)) ([42774d4](https://github.com/dasch-swiss/dsp-api/commit/42774d4c3e6154eb96bef3ce1eedf96e2ec53277))


### Bug Fixes

* Count resource instances of subclasses (DEV-5854) ([#3940](https://github.com/dasch-swiss/dsp-api/issues/3940)) ([e1c60a9](https://github.com/dasch-swiss/dsp-api/commit/e1c60a94becf88076bc9200fa61ffced22adf710))
* Do not count deleted Resources on count instances per Ontology (DEV-5847) ([#3938](https://github.com/dasch-swiss/dsp-api/issues/3938)) ([ee569eb](https://github.com/dasch-swiss/dsp-api/commit/ee569eb60a1a7cf619e2d03606aca0378e201d99))
* Preserve value ordering on edit and batch create (DEV-5859) ([#3942](https://github.com/dasch-swiss/dsp-api/issues/3942)) ([789f980](https://github.com/dasch-swiss/dsp-api/commit/789f980385f0f41397fbdb22edce2bd712c29236))

## [34.2.2](https://github.com/dasch-swiss/dsp-api/compare/v34.2.1...v34.2.2) (2026-02-10)


### Maintenances

* Migrate deleteLink query to rdf4j (DEV-5820) ([#3934](https://github.com/dasch-swiss/dsp-api/issues/3934)) ([42e1863](https://github.com/dasch-swiss/dsp-api/commit/42e1863ceb4defa4e387ccaec6320263223ae611))


### Bug Fixes

* Solve timeout problems with the FileValuePermissionsQuery (DEV-5844) ([#3936](https://github.com/dasch-swiss/dsp-api/issues/3936)) ([4f49494](https://github.com/dasch-swiss/dsp-api/commit/4f494943347f31bd3abdc6132521aa32417fcfd4))

## [34.2.1](https://github.com/dasch-swiss/dsp-api/compare/v34.2.0...v34.2.1) (2026-02-04)


### Maintenances

* Migrate countPropertyUsedWithClass.scala.txt to rdf4j (DEV-5813) ([#3932](https://github.com/dasch-swiss/dsp-api/issues/3932)) ([81d8e7f](https://github.com/dasch-swiss/dsp-api/commit/81d8e7f2cd2a9706372a6a8c73f3b5de9d0c6ae5))
* Migrate getFileValue twirl template SPARQL query to rdf4j (DEV-5809) ([#3930](https://github.com/dasch-swiss/dsp-api/issues/3930)) ([a88152b](https://github.com/dasch-swiss/dsp-api/commit/a88152bf9f4ba9c3ffbd6c784fe538b205c68222))
* Minor dependency updates ([#3928](https://github.com/dasch-swiss/dsp-api/issues/3928)) ([eb7f150](https://github.com/dasch-swiss/dsp-api/commit/eb7f1505bad52e3be9e4f68d6c6be05c7fbd75bf))
* Patch dependency updates ([#3927](https://github.com/dasch-swiss/dsp-api/issues/3927)) ([d144b0e](https://github.com/dasch-swiss/dsp-api/commit/d144b0efbad86f58d1a23eb3511a3fe55d8eda9c))
* Remove CODEOWNERS file ([#3933](https://github.com/dasch-swiss/dsp-api/issues/3933)) ([5a335bb](https://github.com/dasch-swiss/dsp-api/commit/5a335bbf861d5a6c6e8696f35f6c342df1d999f2))

## [34.2.0](https://github.com/dasch-swiss/dsp-api/compare/v34.1.1...v34.2.0) (2026-01-19)


### Maintenances

* Dependency updates ([#3922](https://github.com/dasch-swiss/dsp-api/issues/3922)) ([4bc2e57](https://github.com/dasch-swiss/dsp-api/commit/4bc2e57b8ac220195052a723ab3168678293c205))
* Migrate isNodeUsed, isClassUsedInData and isEntityUsed querie to rdf4j + cleanup (DEV-5781) ([#3924](https://github.com/dasch-swiss/dsp-api/issues/3924)) ([633cb79](https://github.com/dasch-swiss/dsp-api/commit/633cb79533dd481dd2edb7163ec02b92d854f06d))
* Minor dependency updates ([#3909](https://github.com/dasch-swiss/dsp-api/issues/3909)) ([f3d9ddc](https://github.com/dasch-swiss/dsp-api/commit/f3d9ddc27e9f94c9a1d5e7c06dd116d738f0374d))
* Patch dependency updates ([#3908](https://github.com/dasch-swiss/dsp-api/issues/3908)) ([7cf6098](https://github.com/dasch-swiss/dsp-api/commit/7cf6098db1c7a3e756524e002fe1e5b259d08e50))
* Remove unused AppConfig properties and update documentation ([#3926](https://github.com/dasch-swiss/dsp-api/issues/3926)) ([df84c19](https://github.com/dasch-swiss/dsp-api/commit/df84c1996b876c239d7bbed681102a4d3eccfab6))


### Enhancements

* Set the auth cookie with expiration and when the token is valid on GET /v2/authentication (DEV-5783) ([#3925](https://github.com/dasch-swiss/dsp-api/issues/3925)) ([74daa05](https://github.com/dasch-swiss/dsp-api/commit/74daa057d89d711fa79ad577ef3e2fc33d84aac5))

## [34.1.1](https://github.com/dasch-swiss/dsp-api/compare/v34.1.0...v34.1.1) (2026-01-08)


### Maintenances

* Partially re-revert over-reverted cookie removal ([#3920](https://github.com/dasch-swiss/dsp-api/issues/3920)) ([91df139](https://github.com/dasch-swiss/dsp-api/commit/91df139c26ddd1f14fbe9c6d51cac4a56610c186))

## [34.1.0](https://github.com/dasch-swiss/dsp-api/compare/v34.0.0...v34.1.0) (2026-01-05)


### Maintenances

* Migrate getListNodeQuery, getListNodeWithChildren and getParentNodeQuery to rdf4j (DEV-5744) ([#3914](https://github.com/dasch-swiss/dsp-api/issues/3914)) ([c2b7338](https://github.com/dasch-swiss/dsp-api/commit/c2b7338140f63738c85e4a3647ab338eeed66c1c))
* Migrate queries to rdf4j (DEV-5742) ([#3912](https://github.com/dasch-swiss/dsp-api/issues/3912)) ([f83738f](https://github.com/dasch-swiss/dsp-api/commit/f83738f5b7ac403a5f2ab767e59658fcf484f9e0))
* Remove queries and replace with using service ([#3916](https://github.com/dasch-swiss/dsp-api/issues/3916)) ([77e3876](https://github.com/dasch-swiss/dsp-api/commit/77e3876093ac58313659e16e9863a851bd02cc6b))
* Replace createAdministrativePermissions query with using service (DEV-5752) ([#3915](https://github.com/dasch-swiss/dsp-api/issues/3915)) ([f2567e6](https://github.com/dasch-swiss/dsp-api/commit/f2567e6d17d9e75b8e276ebe5574cba59528dfd3))
* Tracing (DEV-5672) ([#3907](https://github.com/dasch-swiss/dsp-api/issues/3907)) ([b686b38](https://github.com/dasch-swiss/dsp-api/commit/b686b38e44019114cf71320d9af68ae192936bda))
* Update license header to 2026 and update claude settings ([#3918](https://github.com/dasch-swiss/dsp-api/issues/3918)) ([ae2dcb0](https://github.com/dasch-swiss/dsp-api/commit/ae2dcb095225ef0cf4b507238aff5d2a89488fd6))


### Enhancements

* Restore cookie authentication support (partial revert of PR [#3869](https://github.com/dasch-swiss/dsp-api/issues/3869)) ([#3919](https://github.com/dasch-swiss/dsp-api/issues/3919)) ([dae6212](https://github.com/dasch-swiss/dsp-api/commit/dae6212e84f2419f3d512823b5cf82c401e1867f))

## [34.0.0](https://github.com/dasch-swiss/dsp-api/compare/v33.2.0...v34.0.0) (2025-12-15)


### ⚠ BREAKING CHANGES

* **dsp-api:** Remove /shacl endpoint ([#3904](https://github.com/dasch-swiss/dsp-api/issues/3904))

### Maintenances

* Dependency updates ([#3911](https://github.com/dasch-swiss/dsp-api/issues/3911)) ([6800921](https://github.com/dasch-swiss/dsp-api/commit/68009219e07e5500da85bdfa8bd78ced2cfa410d))
* Major dependency updates ([#3910](https://github.com/dasch-swiss/dsp-api/issues/3910)) ([5162c43](https://github.com/dasch-swiss/dsp-api/commit/5162c437c680e14e0bc298ff9b47a723fdeacc7e))
* Move more api components to correct api package ([#3905](https://github.com/dasch-swiss/dsp-api/issues/3905)) ([10beee3](https://github.com/dasch-swiss/dsp-api/commit/10beee3acd10856f095eee2a7c647699ed6f4364))
* Move more components into slice.api subpackages ([#3901](https://github.com/dasch-swiss/dsp-api/issues/3901)) ([9b7e653](https://github.com/dasch-swiss/dsp-api/commit/9b7e653a03030eaa11c8aafdd0fba6cc8af68a72))
* Move some api related components to slice.api packages ([#3900](https://github.com/dasch-swiss/dsp-api/issues/3900)) ([ec72c9e](https://github.com/dasch-swiss/dsp-api/commit/ec72c9e8fc59e0446b5afd2e15a4240f7cd9e580))


### Enhancements

* **dsp-api:** Remove /shacl endpoint ([#3904](https://github.com/dasch-swiss/dsp-api/issues/3904)) ([96cb6a3](https://github.com/dasch-swiss/dsp-api/commit/96cb6a368d7e5f9d0d069d29984158b82bc185ae))


### Bug Fixes

* ExportService: more precision in handling columns with links and multiple values ([#3906](https://github.com/dasch-swiss/dsp-api/issues/3906)) ([ee2e0f9](https://github.com/dasch-swiss/dsp-api/commit/ee2e0f994a17fe2fe9b905bd3c3dc8c096c6b33b))

## [33.2.0](https://github.com/dasch-swiss/dsp-api/compare/v33.1.1...v33.2.0) (2025-12-06)


### Maintenances

* Migrate canDeleteList query to rdf4j (DEV-5651) ([#3878](https://github.com/dasch-swiss/dsp-api/issues/3878)) ([0d55646](https://github.com/dasch-swiss/dsp-api/commit/0d55646e4bb2f9a12e4e45ea07cef634124a9f23))
* Migrate changeParentNode query to rdf4j (DEV-5661) ([#3887](https://github.com/dasch-swiss/dsp-api/issues/3887)) ([8cd69f0](https://github.com/dasch-swiss/dsp-api/commit/8cd69f0cb98e462e9472d94a51a71388b40b4564))
* Migrate check ListNode exists queries to rdf4j (DEV-5666) ([#3890](https://github.com/dasch-swiss/dsp-api/issues/3890)) ([5437868](https://github.com/dasch-swiss/dsp-api/commit/54378686540a364c63f26dc53a1a156a952e21ab))
* Migrate DeletePropertyComment & DeleteClassCommentsQuery queries to rdf4j ([#3898](https://github.com/dasch-swiss/dsp-api/issues/3898)) ([a7bf62e](https://github.com/dasch-swiss/dsp-api/commit/a7bf62e95030fdf49037a4b9c314b552185e9435))
* Migrate DeletePropertyQuery to rdf4j ([#3897](https://github.com/dasch-swiss/dsp-api/issues/3897)) ([b97edd8](https://github.com/dasch-swiss/dsp-api/commit/b97edd8cec215be7ffb8677575de005ba26725f1))
* Migrate getAllOntologyMetadata to rdf4j (DEV-5668) ([#3891](https://github.com/dasch-swiss/dsp-api/issues/3891)) ([aced342](https://github.com/dasch-swiss/dsp-api/commit/aced3421bb290c6a1f8f6058885045370caed19d))
* Migrate GetOntologyGraphQuery and DeleteOntologyQuery to rdf4j (DEV-5673) ([#3894](https://github.com/dasch-swiss/dsp-api/issues/3894)) ([bfb840c](https://github.com/dasch-swiss/dsp-api/commit/bfb840c5be624868fc2058e5d213da3dbf56309b))
* Migrate isPropertyUsed query to rdf4j (DEV-5658) ([#3886](https://github.com/dasch-swiss/dsp-api/issues/3886)) ([3039ed2](https://github.com/dasch-swiss/dsp-api/commit/3039ed2880b9dace2117196164fb5dc0bbeaf253))
* Migrate updateNodePosition query to rdf4j (DEV-5670) ([#3893](https://github.com/dasch-swiss/dsp-api/issues/3893)) ([04d9ddb](https://github.com/dasch-swiss/dsp-api/commit/04d9ddb4894d9669854c7857273968f16162bd24))
* Remove Sentry dependencies (DEV-5672) ([#3895](https://github.com/dasch-swiss/dsp-api/issues/3895)) ([2dd5357](https://github.com/dasch-swiss/dsp-api/commit/2dd5357c00465322a3b11580df7f3ee5350bfb53))
* Turn root spans into normal spans ([#3896](https://github.com/dasch-swiss/dsp-api/issues/3896)) ([4eeee75](https://github.com/dasch-swiss/dsp-api/commit/4eeee758aea7c58886160718a07924a012d833bf))


### Documentation

* Add permissions of endpoints to OpenAPI Swagger docs (DEV-5663) ([#3888](https://github.com/dasch-swiss/dsp-api/issues/3888)) ([3869cc9](https://github.com/dasch-swiss/dsp-api/commit/3869cc9fec3f798f309970cf4b4b42325e85dee6))


### Enhancements

* ExportService: fixes to enable exporting EKWS resource classes (DEV-5650) ([#3884](https://github.com/dasch-swiss/dsp-api/issues/3884)) ([d99289b](https://github.com/dasch-swiss/dsp-api/commit/d99289bab1bda136ad5a55d1a64d56131bb5c999))
* Propagate trace id from http request OpenTelemetry (DEV-5672) ([#3889](https://github.com/dasch-swiss/dsp-api/issues/3889)) ([a7753d2](https://github.com/dasch-swiss/dsp-api/commit/a7753d2696e10862295945015c05dc719986d076))


### Bug Fixes

* CSV export skipping columns fix (DEV-5671) ([#3899](https://github.com/dasch-swiss/dsp-api/issues/3899)) ([30fd3c8](https://github.com/dasch-swiss/dsp-api/commit/30fd3c86dd0711305ad389db07dcb765011134f7))

## [33.1.1](https://github.com/dasch-swiss/dsp-api/compare/v33.1.0...v33.1.1) (2025-12-01)


### Bug Fixes

* Prevent an exception when no comment is given when creating a child node ([#3882](https://github.com/dasch-swiss/dsp-api/issues/3882)) ([3c5df3b](https://github.com/dasch-swiss/dsp-api/commit/3c5df3b86b0515a28a38274eea7e401f2dc5ad11))

## [33.1.0](https://github.com/dasch-swiss/dsp-api/compare/v33.0.0...v33.1.0) (2025-12-01)


### Maintenances

* Dependency updates ([#3881](https://github.com/dasch-swiss/dsp-api/issues/3881)) ([7338aac](https://github.com/dasch-swiss/dsp-api/commit/7338aac04a52ecf0d83d190f76c8bd754c485a0e))
* Minor dependency updates ([#3880](https://github.com/dasch-swiss/dsp-api/issues/3880)) ([737faa1](https://github.com/dasch-swiss/dsp-api/commit/737faa1845e7cf0f098149370ca00c26570ff047))
* Patch dependency updates ([#3879](https://github.com/dasch-swiss/dsp-api/issues/3879)) ([b0f2104](https://github.com/dasch-swiss/dsp-api/commit/b0f2104e7fab64bbe958dfa602046320a3d0fdc8))
* Remove manual sparql encoding list properties (DEV-5645) ([#3871](https://github.com/dasch-swiss/dsp-api/issues/3871)) ([63ca5bc](https://github.com/dasch-swiss/dsp-api/commit/63ca5bc078fc5b44ecbc4ace4e1e578973849642))


### Enhancements

* CSV export backend improvements (DEV-5630) ([#3868](https://github.com/dasch-swiss/dsp-api/issues/3868)) ([c825f29](https://github.com/dasch-swiss/dsp-api/commit/c825f29ffd0d1d95e7cfd3c22053e5395633f274))
* ExportService: load vocabularies (DEV-3630) ([#3876](https://github.com/dasch-swiss/dsp-api/issues/3876)) ([126a181](https://github.com/dasch-swiss/dsp-api/commit/126a181ebe0baa09bec4b7814db1262ca46f15ea))
* Improve OpenAPI documentation and refine enum types v3 ([#3875](https://github.com/dasch-swiss/dsp-api/issues/3875)) ([762ae7f](https://github.com/dasch-swiss/dsp-api/commit/762ae7fc92ee632789c4bfd0e0efa4217cd75bb0))


### Bug Fixes

* Allow to limit to class and project searchbylabel (DEV-5580) ([#3877](https://github.com/dasch-swiss/dsp-api/issues/3877)) ([db3e78b](https://github.com/dasch-swiss/dsp-api/commit/db3e78b7f648f6dad96c486a837b387649a997a2))
* Do not die if ReadResourceV2 cannot be transformed to single Resource but fail with a RequestRejectedException ([#3872](https://github.com/dasch-swiss/dsp-api/issues/3872)) ([eb4eb18](https://github.com/dasch-swiss/dsp-api/commit/eb4eb18fd14d978fd05eedfaf6bade6b7c339614))
* Remove custom permission logic in Sipi (DEV-5484) ([#3874](https://github.com/dasch-swiss/dsp-api/issues/3874)) ([b173593](https://github.com/dasch-swiss/dsp-api/commit/b17359322f182c5c60f5217febce4b75e87d2e01))

## [33.0.0](https://github.com/dasch-swiss/dsp-api/compare/v32.7.0...v33.0.0) (2025-11-21)


### ⚠ BREAKING CHANGES

* **dsp-api:** Remove support for cookie authentication (DEV-5601) ([#3869](https://github.com/dasch-swiss/dsp-api/issues/3869))

### Maintenances

* Dependency updates ([#3863](https://github.com/dasch-swiss/dsp-api/issues/3863)) ([6d4f0a7](https://github.com/dasch-swiss/dsp-api/commit/6d4f0a72ca84f0a4fe66f186e8909d994c5a4e00))
* **dsp-api:** Migrate change resource metadata query to rdf4j ([#3860](https://github.com/dasch-swiss/dsp-api/issues/3860)) ([4a89cf6](https://github.com/dasch-swiss/dsp-api/commit/4a89cf6c22cc1faea165b0af630ae6114aa355fb))
* **dsp-api:** Migrate changeClassLabelsOrComments.scala.txt to rdf4j (DEV-5613) ([#3853](https://github.com/dasch-swiss/dsp-api/issues/3853)) ([4b2d00c](https://github.com/dasch-swiss/dsp-api/commit/4b2d00c24f4a38b48057e1df8d35242d43ef16d9))
* **dsp-api:** Migrate changeOntologyMetadata.scala.txt to rdf4j ([#3855](https://github.com/dasch-swiss/dsp-api/issues/3855)) ([d1099f9](https://github.com/dasch-swiss/dsp-api/commit/d1099f91362b70fde8b01a9d6fed8b3065d71566))
* **dsp-api:** Migrate changePropertyLabelsOrComments.scala.txt to rdf4j (DEV-5614) ([#3854](https://github.com/dasch-swiss/dsp-api/issues/3854)) ([1c2dd24](https://github.com/dasch-swiss/dsp-api/commit/1c2dd24b475c7e0f759becd5a005a1b741c82034))
* **dsp-api:** Migrate checkIriExists.scala.txt to rdf4j (DEV-5612) ([#3852](https://github.com/dasch-swiss/dsp-api/issues/3852)) ([0205539](https://github.com/dasch-swiss/dsp-api/commit/02055396046565c8205a16ffe423c1907205adda))
* **dsp-api:** Split StringLiteralV2 into sealed trait with/without language ([#3856](https://github.com/dasch-swiss/dsp-api/issues/3856)) ([2ac6efc](https://github.com/dasch-swiss/dsp-api/commit/2ac6efc3476b087656ad65cfc0d9256267448ef6))
* Extract ReadResources (DEV-5467) ([#3845](https://github.com/dasch-swiss/dsp-api/issues/3845)) ([d9d5e94](https://github.com/dasch-swiss/dsp-api/commit/d9d5e94b2c0705780dbb82847c4d74bb975596c1))
* Minor dependency updates ([#3862](https://github.com/dasch-swiss/dsp-api/issues/3862)) ([a027898](https://github.com/dasch-swiss/dsp-api/commit/a0278983b8c3e2e0e848dc28af2021e39c6536e0))


### Documentation

* make authorization descriptions more user-friendly ([#3859](https://github.com/dasch-swiss/dsp-api/issues/3859)) ([803d5b3](https://github.com/dasch-swiss/dsp-api/commit/803d5b3d2ee58f33675f94a8731bf0c4a70dae85))


### Enhancements

* **dsp-api:** Add GET /v3/:projectIri/resourcesPerOntology endpoint (DEV-5581) ([#3844](https://github.com/dasch-swiss/dsp-api/issues/3844)) ([2726f23](https://github.com/dasch-swiss/dsp-api/commit/2726f23ca3dcd9bf5a181f00bb3ad613788543d2))
* **dsp-api:** Remove support for cookie authentication (DEV-5601) ([#3869](https://github.com/dasch-swiss/dsp-api/issues/3869)) ([f8914fc](https://github.com/dasch-swiss/dsp-api/commit/f8914fcdb2330c70327ffd382f2d574b4cfb5adf))
* Replace representationClassIri with an enum and count only non deleted resources (DEV-5581) ([#3850](https://github.com/dasch-swiss/dsp-api/issues/3850)) ([e0abdce](https://github.com/dasch-swiss/dsp-api/commit/e0abdce390efd415fa3b28a300ebbfeb2c663a08))


### Bug Fixes

* ConstructResponseUtilV2: nestResources recursion limit + guarding detail (DEV-5619) ([#3864](https://github.com/dasch-swiss/dsp-api/issues/3864)) ([4593ada](https://github.com/dasch-swiss/dsp-api/commit/4593ada68d2c5c5dd058b251c22ad0947701cf11))
* Do correct escaping in SPARQL query when creating a class to allow for hyphens in string literals (DEV-5579) ([#3849](https://github.com/dasch-swiss/dsp-api/issues/3849)) ([1090597](https://github.com/dasch-swiss/dsp-api/commit/1090597320d2f621bf1d186b044189a4d70ad69a))
* Do correct escaping in SPARQL query when creating a property to allow for hyphens in string literals (DEV-5579) ([#3846](https://github.com/dasch-swiss/dsp-api/issues/3846)) ([feb0ccd](https://github.com/dasch-swiss/dsp-api/commit/feb0ccde76eee80da672c91fbfdf2ba668e17276))
* Ensure the StringLiteralV2 JsonCodec de- and encodes without discriminator (DEV-5620) ([#3866](https://github.com/dasch-swiss/dsp-api/issues/3866)) ([3d7a58a](https://github.com/dasch-swiss/dsp-api/commit/3d7a58a2982d15fdff555d64ad1d4caf3ef7526c))
* Export resources, many changes (DEV-5467) ([#3857](https://github.com/dasch-swiss/dsp-api/issues/3857)) ([3f74313](https://github.com/dasch-swiss/dsp-api/commit/3f7431370ed34c34ca564d6a1569d745ff4ce2f8))
* Remove more quoting for ValueAsString and TextValueHasLanguage ([#3809](https://github.com/dasch-swiss/dsp-api/issues/3809)) ([2136faa](https://github.com/dasch-swiss/dsp-api/commit/2136faa2baf86c31e64e577c818a8b67928b0922))
* Temporarily fix compilation in IntelliJ by duplicating GoldenTest ([#3847](https://github.com/dasch-swiss/dsp-api/issues/3847)) ([a54d23e](https://github.com/dasch-swiss/dsp-api/commit/a54d23e86b5e9df3e7d96de5a0ad9c974f45b62a))
* Updated CODEOWNERS ([#3865](https://github.com/dasch-swiss/dsp-api/issues/3865)) ([42f8caf](https://github.com/dasch-swiss/dsp-api/commit/42f8caf647b1cb45ce061c85fd735b76f2ba77e2))

## [32.7.0](https://github.com/dasch-swiss/dsp-api/compare/v32.6.0...v32.7.0) (2025-11-06)


### Maintenances

* Dependency updates ([#3837](https://github.com/dasch-swiss/dsp-api/issues/3837)) ([d89cf2a](https://github.com/dasch-swiss/dsp-api/commit/d89cf2abd4fc0bc9d2f48b09ca06f4349b522179))
* Minor dependency updates ([#3836](https://github.com/dasch-swiss/dsp-api/issues/3836)) ([647d956](https://github.com/dasch-swiss/dsp-api/commit/647d95696a8eb5a2028cbea89ecefc1cf7d0f66e))
* Move Pagination to org.knora.slice.api package ([#3842](https://github.com/dasch-swiss/dsp-api/issues/3842)) ([f0e713f](https://github.com/dasch-swiss/dsp-api/commit/f0e713f3b22c6bec13730f09243f4622d61f6176))
* Update sbt-scalafmt to 2.5.6 ([#3840](https://github.com/dasch-swiss/dsp-api/issues/3840)) ([ad0cf5c](https://github.com/dasch-swiss/dsp-api/commit/ad0cf5cd0350ba99c8588e70c2005d05ba2f9883))


### Documentation

* Align username specification with code  ([#3838](https://github.com/dasch-swiss/dsp-api/issues/3838)) ([8e0bac0](https://github.com/dasch-swiss/dsp-api/commit/8e0bac070432fbc530c231b6a6c422913d64b158))
* **dsp-api:** Add V3 basic ADR ([#3841](https://github.com/dasch-swiss/dsp-api/issues/3841)) ([c2d6e61](https://github.com/dasch-swiss/dsp-api/commit/c2d6e61c9bf37770b086d456ff55690782d09903))


### Enhancements

* /v3/export/resources with CSV output (DEV-5467) ([#3834](https://github.com/dasch-swiss/dsp-api/issues/3834)) ([c68cb83](https://github.com/dasch-swiss/dsp-api/commit/c68cb836a234e19d952782711efd76dcec0ce1a7))

## [32.6.0](https://github.com/dasch-swiss/dsp-api/compare/v32.5.0...v32.6.0) (2025-10-28)


### Enhancements

* Add additional license statement (DEV-5544) ([#3832](https://github.com/dasch-swiss/dsp-api/issues/3832)) ([c1cac07](https://github.com/dasch-swiss/dsp-api/commit/c1cac079b28a110269ecce31423b577c3881577b))

## [32.5.0](https://github.com/dasch-swiss/dsp-api/compare/v32.4.1...v32.5.0) (2025-10-27)


### Maintenances

* Add otel java agent and grafana pyroscope otel extension to the webapi docker image ([#3827](https://github.com/dasch-swiss/dsp-api/issues/3827)) ([e90a62d](https://github.com/dasch-swiss/dsp-api/commit/e90a62dac1ced3b74df6e87a0eb245299004b278))
* Improve error message when cardinality creation fails ([#3829](https://github.com/dasch-swiss/dsp-api/issues/3829)) ([6e4047d](https://github.com/dasch-swiss/dsp-api/commit/6e4047d0eabd6a64134d9b3047187a6f0aff5c80))


### Enhancements

* Middleware traceId annotation, dump gravsearch queries into a span ([#3831](https://github.com/dasch-swiss/dsp-api/issues/3831)) ([62b3445](https://github.com/dasch-swiss/dsp-api/commit/62b3445e1bc8ac0a519499adb011027a93fdd603))

## [32.4.1](https://github.com/dasch-swiss/dsp-api/compare/v32.4.0...v32.4.1) (2025-10-16)


### Maintenances

* Dependency updates ([#3822](https://github.com/dasch-swiss/dsp-api/issues/3822)) ([03ed8cf](https://github.com/dasch-swiss/dsp-api/commit/03ed8cf8021794cce324c73956aab3d8b2752629))
* Dump all gravsearch queries ([#3818](https://github.com/dasch-swiss/dsp-api/issues/3818)) ([e80eb58](https://github.com/dasch-swiss/dsp-api/commit/e80eb581a51e943c0b375f8883323326d5ac6689))
* Major dependency updates ([#3821](https://github.com/dasch-swiss/dsp-api/issues/3821)) ([8600723](https://github.com/dasch-swiss/dsp-api/commit/8600723b29e331087164c47297a3f434c5d285e2))
* Minor dependency updates ([#3820](https://github.com/dasch-swiss/dsp-api/issues/3820)) ([a04dc49](https://github.com/dasch-swiss/dsp-api/commit/a04dc49eb59e74286f2bdf9d43e158e3e472bfbc))
* Patch dependency updates ([#3819](https://github.com/dasch-swiss/dsp-api/issues/3819)) ([1eb663e](https://github.com/dasch-swiss/dsp-api/commit/1eb663e787709b099099f9ef16e9adf2c340adb3))
* Slightly improve Gravsearch query traversal logic ([#3815](https://github.com/dasch-swiss/dsp-api/issues/3815)) ([4886a5e](https://github.com/dasch-swiss/dsp-api/commit/4886a5e36c66caecbf84fb8b286b06ec2400547d))
* Use server endpoints for swagger UI and OpenAPI yaml ([#3812](https://github.com/dasch-swiss/dsp-api/issues/3812)) ([322c125](https://github.com/dasch-swiss/dsp-api/commit/322c125fbc79f5ccffcadb179785cd34db12bf85))


### Documentation

* Fix typo in OpenAPI specification ([#3826](https://github.com/dasch-swiss/dsp-api/issues/3826)) ([326431c](https://github.com/dasch-swiss/dsp-api/commit/326431c9c5a1db73256d4fe39440ac904bab2d32))


### Bug Fixes

* Use correct version for OpenAPI yaml and Swagger UI ([#3825](https://github.com/dasch-swiss/dsp-api/issues/3825)) ([0217ee4](https://github.com/dasch-swiss/dsp-api/commit/0217ee4f8a4a439d43b1cfc66b9dcdce3e28d8e2))


### Tests

* Possibly fix issues with hanging tests ([#3824](https://github.com/dasch-swiss/dsp-api/issues/3824)) ([c7f8c92](https://github.com/dasch-swiss/dsp-api/commit/c7f8c9209691ac20c7558e62e91d654dcf7a4a8a))

## [32.4.0](https://github.com/dasch-swiss/dsp-api/compare/v32.3.3...v32.4.0) (2025-10-14)


### Maintenances

* **dsp-api:** Replace Pekko HTTP server with zio-http (DEV-4870) ([#3798](https://github.com/dasch-swiss/dsp-api/issues/3798)) ([63bc41a](https://github.com/dasch-swiss/dsp-api/commit/63bc41af5a3891613343a20ddc3e5b502b44ffea))


### Enhancements

* Prepare v3 api base definitions in own package ([#3813](https://github.com/dasch-swiss/dsp-api/issues/3813)) ([57ba713](https://github.com/dasch-swiss/dsp-api/commit/57ba713fec993a08f62b7d9eb81634915bc6cb1b))

## [32.3.3](https://github.com/dasch-swiss/dsp-api/compare/v32.3.2...v32.3.3) (2025-10-13)


### Maintenances

* Remove docs generators for ingest and api ([#3807](https://github.com/dasch-swiss/dsp-api/issues/3807)) ([6fc5d05](https://github.com/dasch-swiss/dsp-api/commit/6fc5d051852ca0b2e79146830747ec50b23dcb52))


### Bug Fixes

* Gravsearch limiting to project wrongly excludes knora-api entities ([#3797](https://github.com/dasch-swiss/dsp-api/issues/3797)) ([92c565b](https://github.com/dasch-swiss/dsp-api/commit/92c565b3ce13c1e49699d669f23d93b9f34e0ddb))
* OpenAPI treat Email as string (DEV-5457) ([#3808](https://github.com/dasch-swiss/dsp-api/issues/3808)) ([f7a573d](https://github.com/dasch-swiss/dsp-api/commit/f7a573d917cf9d0693920ed6eba8f065d6b88b7a))

## [32.3.2](https://github.com/dasch-swiss/dsp-api/compare/v32.3.1...v32.3.2) (2025-10-06)


### Maintenances

* Dependency updates ([#3806](https://github.com/dasch-swiss/dsp-api/issues/3806)) ([dc69f65](https://github.com/dasch-swiss/dsp-api/commit/dc69f65334f838aabaf65eab7636e05a9be3ec7a))
* Major dependency updates ([#3805](https://github.com/dasch-swiss/dsp-api/issues/3805)) ([86b9b47](https://github.com/dasch-swiss/dsp-api/commit/86b9b4770ccafe326cd6fdf2c83cb2c670923d07))
* Minor dependency updates ([#3804](https://github.com/dasch-swiss/dsp-api/issues/3804)) ([a8d19d4](https://github.com/dasch-swiss/dsp-api/commit/a8d19d4483c3587f3bba7f08612a755a45f49d51))
* Patch dependency updates ([#3803](https://github.com/dasch-swiss/dsp-api/issues/3803)) ([8bfb042](https://github.com/dasch-swiss/dsp-api/commit/8bfb042439627b01e627a9fc6eff28fa9c7976b6))


### Bug Fixes

* Footnote contents get double encoded with SPARQL-safe encoding, but decoded only once (DEV-4880, DEV-4796, DEV-5274) ([#3737](https://github.com/dasch-swiss/dsp-api/issues/3737)) ([a5820eb](https://github.com/dasch-swiss/dsp-api/commit/a5820eb8be1de117f46c1c24cadb2bc8777cdccd))


### Tests

* **dsp-api:** Reuse test layers across all e2e and it tests ([#3800](https://github.com/dasch-swiss/dsp-api/issues/3800)) ([a083591](https://github.com/dasch-swiss/dsp-api/commit/a0835910d3778f3ef50e92b981fe17af199c2c62))

## [32.3.1](https://github.com/dasch-swiss/dsp-api/compare/v32.3.0...v32.3.1) (2025-09-23)


### Maintenances

* **dsp-api:** Align *RestService method signature and simplify *Handlers ([#3793](https://github.com/dasch-swiss/dsp-api/issues/3793)) ([e3adf23](https://github.com/dasch-swiss/dsp-api/commit/e3adf2346f8f6d42f9cc6b339af8b9f31087cf48))
* **dsp-api:** Align *RestService method signature and simplify *Handlers (pt.2) ([#3796](https://github.com/dasch-swiss/dsp-api/issues/3796)) ([94a299a](https://github.com/dasch-swiss/dsp-api/commit/94a299ac2a7c93e62b167671d614390ae1999ad7))
* Remove unnecessary requirements installation from gh action ([#3794](https://github.com/dasch-swiss/dsp-api/issues/3794)) ([0be3061](https://github.com/dasch-swiss/dsp-api/commit/0be3061876df6900704b0503f4d980d1a22f421b))


### Documentation

* Add ADR for RFC-018 ([#3792](https://github.com/dasch-swiss/dsp-api/issues/3792)) ([c8ef244](https://github.com/dasch-swiss/dsp-api/commit/c8ef2446333d0798e06637f8b19c65146a2171c8))

## [32.3.0](https://github.com/dasch-swiss/dsp-api/compare/v32.2.0...v32.3.0) (2025-09-22)


### Maintenances

* Align IriLocker.runWithIriLock method signatures ([#3784](https://github.com/dasch-swiss/dsp-api/issues/3784)) ([eb10c45](https://github.com/dasch-swiss/dsp-api/commit/eb10c45f0390a349528e434a091d6e9de5d83b13))
* **dsp-api:** Migrate CORSSupportE2ESpec to zio and cleanup (DEV-5309) ([#3786](https://github.com/dasch-swiss/dsp-api/issues/3786)) ([0b7b658](https://github.com/dasch-swiss/dsp-api/commit/0b7b65838a86acadffcb970d85aaaa4c2e4c1134))
* **dsp-api:** Migrate OntologiesEndpointsE2ESpec to zio (DEV-5314) ([#3782](https://github.com/dasch-swiss/dsp-api/issues/3782)) ([01ba167](https://github.com/dasch-swiss/dsp-api/commit/01ba16754145bfc218283017ffcfc812937f8c94))
* **dsp-api:** Remove duplication for LanguageCode ([#3780](https://github.com/dasch-swiss/dsp-api/issues/3780)) ([eda56ad](https://github.com/dasch-swiss/dsp-api/commit/eda56ad6888883d3f243944e3d9a24b14b56da5f))
* **dsp-api:** Remove scalaTest and unused pekko test kit Dependencies ([#3790](https://github.com/dasch-swiss/dsp-api/issues/3790)) ([4dadcc2](https://github.com/dasch-swiss/dsp-api/commit/4dadcc2d148cc944bff79a32d4a2dd1c2feea309))
* **dsp-api:** Replace spray json with zio-json (DEV-5426) ([#3787](https://github.com/dasch-swiss/dsp-api/issues/3787)) ([0c8512e](https://github.com/dasch-swiss/dsp-api/commit/0c8512eab376ed33b993bd241cd47a1780793314))
* Migrate OntologyResponderV2Spec to zio (DEV-5313) ([#3767](https://github.com/dasch-swiss/dsp-api/issues/3767)) ([da7d7fc](https://github.com/dasch-swiss/dsp-api/commit/da7d7fc974c504a0ab1579e3ddbbf5085793a1b6))
* Remove dedicated zio-http dependency from Test and use tapir's version ([#3788](https://github.com/dasch-swiss/dsp-api/issues/3788)) ([c84bfe6](https://github.com/dasch-swiss/dsp-api/commit/c84bfe6630d0baad5ff7dad30e57eeba36f0df78))
* Remove unused files (testkit main resources) ([#3779](https://github.com/dasch-swiss/dsp-api/issues/3779)) ([81b6492](https://github.com/dasch-swiss/dsp-api/commit/81b6492ffbdf2b272be854a0436dbab1d761a76c))
* Replace scala logging with zio logging ([#3789](https://github.com/dasch-swiss/dsp-api/issues/3789)) ([743edb0](https://github.com/dasch-swiss/dsp-api/commit/743edb05e5d04217b39a2c1d2fdcd09e5cba2218))


### Documentation

* **ingest:** Remove leftovers of the mkdocs-rendered openapi docs of ingest (DEV-5417) ([#3783](https://github.com/dasch-swiss/dsp-api/issues/3783)) ([845b3d6](https://github.com/dasch-swiss/dsp-api/commit/845b3d62a045e15702c3c1569715c8fe0387cafb))


### Enhancements

* **dsp-api:** Prevent cross project resource linking (DEV-5419) ([#3781](https://github.com/dasch-swiss/dsp-api/issues/3781)) ([03f78ed](https://github.com/dasch-swiss/dsp-api/commit/03f78ed3906dab85b0ad012c8e7d5fee54f6477a))


### Bug Fixes

* **dsp-api:** Properly escape special characters for search by label Lucene query (DEV-5421) ([#3785](https://github.com/dasch-swiss/dsp-api/issues/3785)) ([70364a7](https://github.com/dasch-swiss/dsp-api/commit/70364a730202c080f5d03fda2214c8465a835a3d))
* Repair and extend just recipes for testing ingest and api ([#3776](https://github.com/dasch-swiss/dsp-api/issues/3776)) ([952303e](https://github.com/dasch-swiss/dsp-api/commit/952303e75447a64572a083a2d5e90248e93db7e0))

## [32.2.0](https://github.com/dasch-swiss/dsp-api/compare/v32.1.0...v32.2.0) (2025-09-15)


### Maintenances

* Dependency updates ([#3773](https://github.com/dasch-swiss/dsp-api/issues/3773)) ([d5c46f6](https://github.com/dasch-swiss/dsp-api/commit/d5c46f6e1b5f59f7adc84c474b3f78105fa54cf7))
* **dsp-api:** Migrate ValuesResponderV2Spec (DEV-5377) ([#3762](https://github.com/dasch-swiss/dsp-api/issues/3762)) ([7ee4134](https://github.com/dasch-swiss/dsp-api/commit/7ee41348a5c4713d6d958fe50f40e4056e1459c3))
* Migrate ResourcesResponderV2Spec (DEV-5308) ([#3765](https://github.com/dasch-swiss/dsp-api/issues/3765)) ([3f5c5f0](https://github.com/dasch-swiss/dsp-api/commit/3f5c5f0fec6bf314cc2587b4c6d3acdb519c0a5f))
* Minor dependency updates ([#3772](https://github.com/dasch-swiss/dsp-api/issues/3772)) ([860c2eb](https://github.com/dasch-swiss/dsp-api/commit/860c2ebf9ab388caa902fc1d65b1d17914cb7e76))
* Patch dependency updates ([#3771](https://github.com/dasch-swiss/dsp-api/issues/3771)) ([56c608d](https://github.com/dasch-swiss/dsp-api/commit/56c608d9eafc2c84f29944083f3b3a6cff9d67db))
* Remove debugging printlns from tests ([bfa2f67](https://github.com/dasch-swiss/dsp-api/commit/bfa2f670e23ea61c77371fa88471a151a8ae4942))


### Documentation

* **ingest:** Fix openapi paths ([#3769](https://github.com/dasch-swiss/dsp-api/issues/3769)) ([57d3d48](https://github.com/dasch-swiss/dsp-api/commit/57d3d48f5f9e68410412526747d4941f241a2adc))
* **ingest:** Remove the mkdocs-rendered openapi docs of ingest (use swagger page instead) (DEV-5417) ([#3770](https://github.com/dasch-swiss/dsp-api/issues/3770)) ([8b6aaa4](https://github.com/dasch-swiss/dsp-api/commit/8b6aaa4a3e7e31fd9092d262a315a0d398c586f2))


### Enhancements

* Convert /v2/resources/candelete to GET ([#3766](https://github.com/dasch-swiss/dsp-api/issues/3766)) ([8a0d798](https://github.com/dasch-swiss/dsp-api/commit/8a0d7983b8144812d05a27752891936d9f9a58ea))
* Expose /v2/resources/candelete (DEV-5267) ([#3758](https://github.com/dasch-swiss/dsp-api/issues/3758)) ([187d1be](https://github.com/dasch-swiss/dsp-api/commit/187d1be5fed264cd2f8bba15344d3f69eae47c62))


### Bug Fixes

* Send queries to Fuseki as form data not as URL parameters ([#3768](https://github.com/dasch-swiss/dsp-api/issues/3768)) ([829d543](https://github.com/dasch-swiss/dsp-api/commit/829d5438943b4bf96c7a9e54f7cbb2ac3dfde351))

## [32.1.0](https://github.com/dasch-swiss/dsp-api/compare/v32.0.0...v32.1.0) (2025-09-02)


### Maintenances

* Merge with dsp ingest ([#3743](https://github.com/dasch-swiss/dsp-api/issues/3743)) ([d1dd094](https://github.com/dasch-swiss/dsp-api/commit/d1dd094ff7b0f66a841967828343e79618e0bd07))
* Migrate ValuesRouteV2E2ESpec to zio (DEV-5377) ([#3757](https://github.com/dasch-swiss/dsp-api/issues/3757)) ([4e1d3b7](https://github.com/dasch-swiss/dsp-api/commit/4e1d3b7f79b24ef2baf9df196e2a7a3cd9234dbf))
* Migrate ValuesRouteV2E2ESpec to zio pt. 2 (DEV-5312) ([#3759](https://github.com/dasch-swiss/dsp-api/issues/3759)) ([72892cf](https://github.com/dasch-swiss/dsp-api/commit/72892cf8cefcfe6b7289c2b5fdf0b14f09acec09))


### Enhancements

* **dsp-ingest:** Remove keyframe extraction from moving images during ingest (DEV-5296) ([#3761](https://github.com/dasch-swiss/dsp-api/issues/3761)) ([73f76e9](https://github.com/dasch-swiss/dsp-api/commit/73f76e9684a98cf1341fc7185a1ad578466d9018))

## [32.0.0](https://github.com/dasch-swiss/dsp-api/compare/v31.21.2...v32.0.0) (2025-09-01)


### ⚠ BREAKING CHANGES

* Update Fuseki to 5.5.0-1 // Removes automatically creating Fuseki dataset during dsp-api startup (DEV-5298) ([#3744](https://github.com/dasch-swiss/dsp-api/issues/3744))

### Maintenances

* Migrate GravsearchInspectorSpec to zio (DEV-5310) ([#3754](https://github.com/dasch-swiss/dsp-api/issues/3754)) ([27c74e6](https://github.com/dasch-swiss/dsp-api/commit/27c74e6c85bb90825f351fc0c49a11a32f7b606d))
* Migrate SearchResponderV2Spec from pekko/scalaTest to zio (DEV 5311) ([#3751](https://github.com/dasch-swiss/dsp-api/issues/3751)) ([55626cd](https://github.com/dasch-swiss/dsp-api/commit/55626cd23cdccc8e8b53e70dde694b44d12350c2))
* Minor dependency updates ([#3756](https://github.com/dasch-swiss/dsp-api/issues/3756)) ([87860ea](https://github.com/dasch-swiss/dsp-api/commit/87860eaabaf00487a36b27d76c4543d6559a5570))
* Patch dependency updates ([#3755](https://github.com/dasch-swiss/dsp-api/issues/3755)) ([e283e78](https://github.com/dasch-swiss/dsp-api/commit/e283e78d732cfcb729f8817140e320ee2f29af48))
* Split SearchEndpointE2ESpec further (DEV-5299) ([#3746](https://github.com/dasch-swiss/dsp-api/issues/3746)) ([0cc0a88](https://github.com/dasch-swiss/dsp-api/commit/0cc0a88fe87993e33f3c2e1f2f409ea6a15d008a))
* Split SearchEndpointsE2ESpec further (DEV-5299) ([#3749](https://github.com/dasch-swiss/dsp-api/issues/3749)) ([bc63887](https://github.com/dasch-swiss/dsp-api/commit/bc63887e0a760a112a76ab6e40b3a37b254af274))
* Update Fuseki to 5.5.0-1 // Removes automatically creating Fuseki dataset during dsp-api startup (DEV-5298) ([#3744](https://github.com/dasch-swiss/dsp-api/issues/3744)) ([c75ed24](https://github.com/dasch-swiss/dsp-api/commit/c75ed249d1a85ab429bc0b404bce10eda175dfd2))
* Update Sipi base image (DEV-5258) ([#3747](https://github.com/dasch-swiss/dsp-api/issues/3747)) ([145c1b0](https://github.com/dasch-swiss/dsp-api/commit/145c1b013d2b88084d75f2b2a92ab9639642246b))


### Bug Fixes

* Fix double encoding of comments when creating a resource (DEV-5356) ([#3753](https://github.com/dasch-swiss/dsp-api/issues/3753)) ([138c067](https://github.com/dasch-swiss/dsp-api/commit/138c0674a719fc1fa003bd3d5f82b77479f80473))

## [31.21.2](https://github.com/dasch-swiss/dsp-api/compare/v31.21.1...v31.21.2) (2025-08-25)


### Maintenances

* Migrate ResourcesRouteV2E2ESpec to zio test ([#3735](https://github.com/dasch-swiss/dsp-api/issues/3735)) ([a4e0772](https://github.com/dasch-swiss/dsp-api/commit/a4e07721e2ad98e1584b5d32ac6d392ed551d860))
* Split ResourcesEndpointsE2ESpec, extract GET /v2/resources tests ([#3739](https://github.com/dasch-swiss/dsp-api/issues/3739)) ([6550dc0](https://github.com/dasch-swiss/dsp-api/commit/6550dc0e21a722a8dce3a43e22798c2c9638c574))
* Split SearchEndpointE2ESpec ([#3740](https://github.com/dasch-swiss/dsp-api/issues/3740)) ([18042a1](https://github.com/dasch-swiss/dsp-api/commit/18042a17207b66fdd9d5a1bd2dbe26a4e0f0131d))
* Split SearchEndpointE2ESpec further ([#3742](https://github.com/dasch-swiss/dsp-api/issues/3742)) ([ce677f1](https://github.com/dasch-swiss/dsp-api/commit/ce677f18501aefd79dd9125db811e528a0e1faa5))
* Split SearchEndpointsE2ESpec pt 2 ([#3741](https://github.com/dasch-swiss/dsp-api/issues/3741)) ([df0db7f](https://github.com/dasch-swiss/dsp-api/commit/df0db7f6de1de1859a0e1cddadf7eb5931920456))


### Bug Fixes

* Erase value from deleted resource ([#3736](https://github.com/dasch-swiss/dsp-api/issues/3736)) ([6ea54ce](https://github.com/dasch-swiss/dsp-api/commit/6ea54ce98811a4188366eb593efc8ea00c613ff0))

## [31.21.1](https://github.com/dasch-swiss/dsp-api/compare/v31.21.0...v31.21.1) (2025-08-18)


### Maintenances

* Migrate CardinalitiesV2E2ESpec to zio-test ([#3722](https://github.com/dasch-swiss/dsp-api/issues/3722)) ([4c7f685](https://github.com/dasch-swiss/dsp-api/commit/4c7f685d2d02af6f762588363d6164febce1b4b5))
* Migrate instance checker spec to zio ([#3724](https://github.com/dasch-swiss/dsp-api/issues/3724)) ([82b3eff](https://github.com/dasch-swiss/dsp-api/commit/82b3eff940498dc00bdeb09f4d498c74310a4e91))
* Migrate KnoraSipiIntegrationV2ITSpec to zio test ([#3729](https://github.com/dasch-swiss/dsp-api/issues/3729)) ([c1309a2](https://github.com/dasch-swiss/dsp-api/commit/c1309a26aa3febe3efde91043215112c2674c3ef))
* Migrate OntologyFormatsE2ESpec to zio-test ([#3723](https://github.com/dasch-swiss/dsp-api/issues/3723)) ([d609f67](https://github.com/dasch-swiss/dsp-api/commit/d609f67cfe0d223ed52cb3c88cdcca293d43ae51))
* Migrate StandoffEndpointsE2ESpec to zio-test ([#3719](https://github.com/dasch-swiss/dsp-api/issues/3719)) ([ebce5ea](https://github.com/dasch-swiss/dsp-api/commit/ebce5ea8f7597159bca47ccb64c19601be28e0d2))
* Migrate StandoffResponderV2Spec to zio-test ([#3730](https://github.com/dasch-swiss/dsp-api/issues/3730)) ([a4e7cae](https://github.com/dasch-swiss/dsp-api/commit/a4e7cae5c105459a04223766c7fcd6019b5cfa53))
* Minor dependency updates ([#3728](https://github.com/dasch-swiss/dsp-api/issues/3728)) ([e1a7a55](https://github.com/dasch-swiss/dsp-api/commit/e1a7a5587a8042889e26959981f9dc57f5c6861a))
* Patch dependency updates ([#3727](https://github.com/dasch-swiss/dsp-api/issues/3727)) ([a066724](https://github.com/dasch-swiss/dsp-api/commit/a066724f8a334c430314b2a73fe2c1cc12da6274))
* Replace pekko http client with TestApiClient in ResourcesRouteV2E2ESpec ([#3731](https://github.com/dasch-swiss/dsp-api/issues/3731)) ([dd0ecbd](https://github.com/dasch-swiss/dsp-api/commit/dd0ecbdc31c0bb6ab321602b0a3f13a64ab79238))
* Replace spray json with zio-json in ResourcesRouteV2E2ESpec ([#3734](https://github.com/dasch-swiss/dsp-api/issues/3734)) ([8411587](https://github.com/dasch-swiss/dsp-api/commit/8411587ea4143f7c69c8aa51c7b6fb57d5d74fdb))


### Bug Fixes

* Let erase values, if minCardinality = 1 and it's only history (DEV-) ([#3733](https://github.com/dasch-swiss/dsp-api/issues/3733)) ([562d637](https://github.com/dasch-swiss/dsp-api/commit/562d637af7cad32289fc0955589adf8b5efc3e1a))


### Tests

* Remove spray json serialization test TriplestoreMessagesSpec ([#3725](https://github.com/dasch-swiss/dsp-api/issues/3725)) ([b5aae91](https://github.com/dasch-swiss/dsp-api/commit/b5aae912ede6ce1683c8146589dce983357d5155))

## [31.21.0](https://github.com/dasch-swiss/dsp-api/compare/v31.20.0...v31.21.0) (2025-08-11)


### Maintenances

* **CI:** Remove the 'on push' trigger ([#3718](https://github.com/dasch-swiss/dsp-api/issues/3718)) ([6c11cb6](https://github.com/dasch-swiss/dsp-api/commit/6c11cb69ca2d74bb3da279ba3b0debafa6d3ead9))
* **CI:** Simplify build-and-test github action ([#3716](https://github.com/dasch-swiss/dsp-api/issues/3716)) ([5bab5ad](https://github.com/dasch-swiss/dsp-api/commit/5bab5ad42096c9f36ce2bf95c3aae52b837d5020))
* Extract method for readability ([#3713](https://github.com/dasch-swiss/dsp-api/issues/3713)) ([c4f1cbb](https://github.com/dasch-swiss/dsp-api/commit/c4f1cbbd0026e8406d3538c32cba0e8116ba80dd))
* Git-ignore claud tmp files ([#3701](https://github.com/dasch-swiss/dsp-api/issues/3701)) ([231dc6c](https://github.com/dasch-swiss/dsp-api/commit/231dc6c61519f81017c82abe1e4a5d73c2d05b7f))
* Improve logging so that DEBUG log level gets viable ([#3705](https://github.com/dasch-swiss/dsp-api/issues/3705)) ([fa52f5f](https://github.com/dasch-swiss/dsp-api/commit/fa52f5f49ad48dd18984c02c9a154c8a0982e237))
* Improve ZIO layer creation ([#3702](https://github.com/dasch-swiss/dsp-api/issues/3702)) ([78fe523](https://github.com/dasch-swiss/dsp-api/commit/78fe523ec475fc01ee44f2237ceac53f95dcfb7d))
* Minor dependency updates ([#3704](https://github.com/dasch-swiss/dsp-api/issues/3704)) ([3b90959](https://github.com/dasch-swiss/dsp-api/commit/3b90959462ea23a5d04d62c67887d00d61aa2ff7))
* Patch dependency updates ([#3703](https://github.com/dasch-swiss/dsp-api/issues/3703)) ([7d87d0f](https://github.com/dasch-swiss/dsp-api/commit/7d87d0f74c1e7b4cee38583d22ee07f69b50d4d0))
* Remove unused code and dependency ([#3712](https://github.com/dasch-swiss/dsp-api/issues/3712)) ([80404b4](https://github.com/dasch-swiss/dsp-api/commit/80404b4abbc4294c395640601fb28b22f6da9896))
* Separate e2e and it tests ([#3715](https://github.com/dasch-swiss/dsp-api/issues/3715)) ([06205d2](https://github.com/dasch-swiss/dsp-api/commit/06205d219c145e8d48991a8c971e7ca3f0593d43))
* Use latest tag for app in local development ([#3698](https://github.com/dasch-swiss/dsp-api/issues/3698)) ([3b4c0f3](https://github.com/dasch-swiss/dsp-api/commit/3b4c0f36bf628e3d37f1f6d34749494505a0979a))
* Use more reasonable log level ([#3707](https://github.com/dasch-swiss/dsp-api/issues/3707)) ([fd53532](https://github.com/dasch-swiss/dsp-api/commit/fd53532204a7a9b3ebd290d554f2400c2a135948))


### Documentation

* Add AGENTS.md ([#3711](https://github.com/dasch-swiss/dsp-api/issues/3711)) ([36c2630](https://github.com/dasch-swiss/dsp-api/commit/36c2630a9151618e28359e6a64f68c188214a733))
* Document the new test modules structure ([#3717](https://github.com/dasch-swiss/dsp-api/issues/3717)) ([65e9d20](https://github.com/dasch-swiss/dsp-api/commit/65e9d206d9996c37599e4ba7e83cfa717bf8798d))
* Remove OpenAPI documentation from docs ([#3709](https://github.com/dasch-swiss/dsp-api/issues/3709)) ([7286d22](https://github.com/dasch-swiss/dsp-api/commit/7286d22c966a9790ff949d102b8c17ffb65e2fff))


### Enhancements

* Sort annotations by label (DEV-5220) ([#3708](https://github.com/dasch-swiss/dsp-api/issues/3708)) ([9b204d8](https://github.com/dasch-swiss/dsp-api/commit/9b204d88184b3111add8d178cba71b6b08794856))


### Bug Fixes

* Erase a deleted resource ([#3710](https://github.com/dasch-swiss/dsp-api/issues/3710)) ([8e3e888](https://github.com/dasch-swiss/dsp-api/commit/8e3e88800ea291fdf8ad0231ca466c255fb3d346))


### Tests

* Change test setup to not require building Sipi first ([#3706](https://github.com/dasch-swiss/dsp-api/issues/3706)) ([24b0713](https://github.com/dasch-swiss/dsp-api/commit/24b0713b12acddfe0b9b9bfcb68b961c4571bcb9))

## [31.20.0](https://github.com/dasch-swiss/dsp-api/compare/v31.19.2...v31.20.0) (2025-07-25)


### Maintenances

* Dependency updates ([#3692](https://github.com/dasch-swiss/dsp-api/issues/3692)) ([5ce86b1](https://github.com/dasch-swiss/dsp-api/commit/5ce86b164c4af91cf68b381b1b39790adff988d8))
* Minor dependency updates ([#3691](https://github.com/dasch-swiss/dsp-api/issues/3691)) ([a8e23d3](https://github.com/dasch-swiss/dsp-api/commit/a8e23d3e369202f033ad64d4e16fd3bdd70bc7fe))
* Patch dependency updates ([#3690](https://github.com/dasch-swiss/dsp-api/issues/3690)) ([a71ed63](https://github.com/dasch-swiss/dsp-api/commit/a71ed6307ca7cb976f2f9e38a7f5151b8647803d))
* Update sipi to 3.16.1 ([#3695](https://github.com/dasch-swiss/dsp-api/issues/3695)) ([66b2e05](https://github.com/dasch-swiss/dsp-api/commit/66b2e052f2c0c97844d49b228fe8263e367ea938))
* Update sipi to 3.16.2 ([#3697](https://github.com/dasch-swiss/dsp-api/issues/3697)) ([bd696a0](https://github.com/dasch-swiss/dsp-api/commit/bd696a0bc0b226ae4e568cfd080d11a0a86c4318))


### Enhancements

* Optimise permission updates to avoid value version creation ([#3694](https://github.com/dasch-swiss/dsp-api/issues/3694)) ([16b0fcb](https://github.com/dasch-swiss/dsp-api/commit/16b0fcb399ac8bbf488742a4342095b6fb6b73f2))

## [31.19.2](https://github.com/dasch-swiss/dsp-api/compare/v31.19.1...v31.19.2) (2025-07-11)


### Documentation

* Clarify legal information cardinalities per file value ([#3687](https://github.com/dasch-swiss/dsp-api/issues/3687)) ([d9faac9](https://github.com/dasch-swiss/dsp-api/commit/d9faac931d9856f01de4b83a61823952cc53b744))


### Bug Fixes

* Value creation fails if a link tag in standoff does not have a protocol (DEV-5142) ([#3689](https://github.com/dasch-swiss/dsp-api/issues/3689)) ([7ba1ea9](https://github.com/dasch-swiss/dsp-api/commit/7ba1ea97b8a78ff3b17c018f8c1d9ddd83246570))

## [31.19.1](https://github.com/dasch-swiss/dsp-api/compare/v31.19.0...v31.19.1) (2025-07-04)


### Maintenances

* Major dependency updates ([#3670](https://github.com/dasch-swiss/dsp-api/issues/3670)) ([3b5ca22](https://github.com/dasch-swiss/dsp-api/commit/3b5ca22fedbf372b4285a3008b2f19a10a44d59b))
* Minor dependency updates ([#3669](https://github.com/dasch-swiss/dsp-api/issues/3669)) ([4a33a35](https://github.com/dasch-swiss/dsp-api/commit/4a33a35950dfed89920015bd42f99be1a3004ef7))
* Patch dependency updates ([#3668](https://github.com/dasch-swiss/dsp-api/issues/3668)) ([131ff19](https://github.com/dasch-swiss/dsp-api/commit/131ff197ca2c0e8ab36adfccca6dd8e1e8e6c929))


### Tests

* Migrate AdminGroupsEndpointsE2ESpec from pekko/scalatest to TestApiClient/zio-test ([#3665](https://github.com/dasch-swiss/dsp-api/issues/3665)) ([02b1ac9](https://github.com/dasch-swiss/dsp-api/commit/02b1ac9779b5223c827b89c49739350c5d65bc95))
* Migrate AdminProjectsEndpointsE2ESpec from pekko/scalatest to TestApiClient/zio-test ([#3663](https://github.com/dasch-swiss/dsp-api/issues/3663)) ([7ca2ef7](https://github.com/dasch-swiss/dsp-api/commit/7ca2ef71908a66784731cfd8b9810c5f68aceb94))
* Migrate AdminUsersEndpointsE2ESpec to zio ([#3662](https://github.com/dasch-swiss/dsp-api/issues/3662)) ([9bc4287](https://github.com/dasch-swiss/dsp-api/commit/9bc42877d62a5e7dd97afeea25e5b91f2d2a2538))
* Migrate AssetPermissionsResponderSpec from scalaTest to zio-test ([#3666](https://github.com/dasch-swiss/dsp-api/issues/3666)) ([fba3245](https://github.com/dasch-swiss/dsp-api/commit/fba32450559160ee2165a19af00647c0c1b6a53f))
* Migrate ConstructResponseUtilV2Spec to zio-test ([#3685](https://github.com/dasch-swiss/dsp-api/issues/3685)) ([9f903dd](https://github.com/dasch-swiss/dsp-api/commit/9f903dd1166536d43fd340f819bed6efeb526f5c))
* Migrate CreateListsEndpointsE2ESpec to zio-test/TestApiClient ([#3676](https://github.com/dasch-swiss/dsp-api/issues/3676)) ([215445f](https://github.com/dasch-swiss/dsp-api/commit/215445fc5e85d3e10809a6baf321b91d8b720a14))
* Migrate DeleteListsEndpointsE2ESpec to zio-test/TestApiClient ([#3675](https://github.com/dasch-swiss/dsp-api/issues/3675)) ([f31e16d](https://github.com/dasch-swiss/dsp-api/commit/f31e16d7a0a7cd2476c39912f46217cdc70f8af4))
* Migrate Gravsearch*TransformerSpecs to zio-test ([#3684](https://github.com/dasch-swiss/dsp-api/issues/3684)) ([91537d4](https://github.com/dasch-swiss/dsp-api/commit/91537d461d2fe27892353c247fe5f4c0b1f8a449))
* Migrate GroupRestServiceSpec from scalaTest to zio-test ([#3671](https://github.com/dasch-swiss/dsp-api/issues/3671)) ([d772197](https://github.com/dasch-swiss/dsp-api/commit/d7721974845ef4a7350d350f1deb3b724ecb7249))
* Migrate ListResponderE2ESpec to zio-test ([#3678](https://github.com/dasch-swiss/dsp-api/issues/3678)) ([eeaede7](https://github.com/dasch-swiss/dsp-api/commit/eeaede76be560f8b88763df272fa613daa2415b1))
* Migrate ListsEndpointsE2ESpec to zio-test/TestApiClient ([#3674](https://github.com/dasch-swiss/dsp-api/issues/3674)) ([6b24aff](https://github.com/dasch-swiss/dsp-api/commit/6b24aff127155f0b2c42a96b7ae22c3b6d6060e5))
* Migrate OntologyHelpersSpec to zio-test ([#3680](https://github.com/dasch-swiss/dsp-api/issues/3680)) ([9ebcc95](https://github.com/dasch-swiss/dsp-api/commit/9ebcc958b9d60dee35acfd246b5dfd03487bc49f))
* Migrate PermissionRestServiceE2ESpec to zio-test ([#3667](https://github.com/dasch-swiss/dsp-api/issues/3667)) ([6f4e6b2](https://github.com/dasch-swiss/dsp-api/commit/6f4e6b224c9ecd4c48ca7582b7bf0961e8dbbcba))
* Migrate ProjectRestServiceSpec to zio test ([#3672](https://github.com/dasch-swiss/dsp-api/issues/3672)) ([2168d21](https://github.com/dasch-swiss/dsp-api/commit/2168d218162c50f7a88f7568afe00a8a2b1ba219))
* Migrate SparqlTransformerSpec to zio-test ([#3683](https://github.com/dasch-swiss/dsp-api/issues/3683)) ([bf9a9bf](https://github.com/dasch-swiss/dsp-api/commit/bf9a9bfa714c097d6c714ef4220545850c38eebd))
* Migrate StandoffTagUtilV2Spec to zio-test ([#3682](https://github.com/dasch-swiss/dsp-api/issues/3682)) ([04dc987](https://github.com/dasch-swiss/dsp-api/commit/04dc987bd9fda070b5b53e80cfed8f5df153f6f6))
* Migrate TriplestoreServiceLiveSpec to zio-test ([#3681](https://github.com/dasch-swiss/dsp-api/issues/3681)) ([7b3fa8a](https://github.com/dasch-swiss/dsp-api/commit/7b3fa8ae7cd8d06feb6739b04c8c3e4a6d608989))
* Migrate UpdateListEndpointsE2ESpec to zio-test/TestApiClient ([#3677](https://github.com/dasch-swiss/dsp-api/issues/3677)) ([114ea75](https://github.com/dasch-swiss/dsp-api/commit/114ea751fe6ffad521d4c05100813d2bc041b794))
* Migrate UserRestServiceSpec to zio-test ([#3673](https://github.com/dasch-swiss/dsp-api/issues/3673)) ([91cc8e6](https://github.com/dasch-swiss/dsp-api/commit/91cc8e64393e12d181d10bf030b6061f95a6e56c))
* Replace spray json with zio json and start using TestApiClient ([#3686](https://github.com/dasch-swiss/dsp-api/issues/3686)) ([2b3868f](https://github.com/dasch-swiss/dsp-api/commit/2b3868fad42848e8392f6cf8a81382fa7946420f))

## [31.19.0](https://github.com/dasch-swiss/dsp-api/compare/v31.18.0...v31.19.0) (2025-06-30)


### Maintenances

* Inline ResourceUtilV2 trait ([#3650](https://github.com/dasch-swiss/dsp-api/issues/3650)) ([0e58f0e](https://github.com/dasch-swiss/dsp-api/commit/0e58f0ea7f6ddef94bc4e6ebcf6db22e467b02d5))
* Merge resourceinfo package into resources package ([#3651](https://github.com/dasch-swiss/dsp-api/issues/3651)) ([b24d769](https://github.com/dasch-swiss/dsp-api/commit/b24d7698ab5b4d7c2e18f66254ac34986bcd4794))
* Move InternalIri from resourceinfo.domain to common.domain ([#3653](https://github.com/dasch-swiss/dsp-api/issues/3653)) ([45dafd4](https://github.com/dasch-swiss/dsp-api/commit/45dafd4c61455acb58c8ec26c0296e8e8218b887))
* Patch dependency updates ([#3634](https://github.com/dasch-swiss/dsp-api/issues/3634)) ([f1baa79](https://github.com/dasch-swiss/dsp-api/commit/f1baa79d603932e8a838fb54746f24c8e982d653))
* Remove unused clean_temp_dir Sipi endpoint (DEV-5090) ([#3659](https://github.com/dasch-swiss/dsp-api/issues/3659)) ([5f557d2](https://github.com/dasch-swiss/dsp-api/commit/5f557d247c1d13fe7d581a83bfdc60f55f6e7fbf))
* Update CLAUDE.md ([#3654](https://github.com/dasch-swiss/dsp-api/issues/3654)) ([0b421d8](https://github.com/dasch-swiss/dsp-api/commit/0b421d887d8dc7120b7278c971316c8598a8a475))


### Enhancements

* Add new mimetypes to configuration (DEV-5085) ([#3655](https://github.com/dasch-swiss/dsp-api/issues/3655)) ([d46d861](https://github.com/dasch-swiss/dsp-api/commit/d46d861f4c48314a247b54948b6d73801a111636))


### Bug Fixes

* Resolve intermittent logger initialization timeout on startup (DEV-5093) ([#3660](https://github.com/dasch-swiss/dsp-api/issues/3660)) ([ae807b1](https://github.com/dasch-swiss/dsp-api/commit/ae807b1daf6e058842fcb2cf6d7912e610e00d54))


### Tests

* Convert ScalaTest integration tests to ZIO Test ([#3645](https://github.com/dasch-swiss/dsp-api/issues/3645)) ([47ad3dd](https://github.com/dasch-swiss/dsp-api/commit/47ad3dd3c12673919b0b353b540ae8d0e6690815))
* Migrate LoadOntologiesSpec from ScalaTest to ZIO Test ([#3657](https://github.com/dasch-swiss/dsp-api/issues/3657)) ([c82036f](https://github.com/dasch-swiss/dsp-api/commit/c82036f37b99dfc4a97ad21e166f0a7d2b97c814))
* Migrate specs to zio-test ([#3661](https://github.com/dasch-swiss/dsp-api/issues/3661)) ([e1c1351](https://github.com/dasch-swiss/dsp-api/commit/e1c1351e98d6d51d8f0ea8fd359292ade79940fa))
* Remove redundant ValuesV2R2RSpec test ([#3656](https://github.com/dasch-swiss/dsp-api/issues/3656)) ([f835bcf](https://github.com/dasch-swiss/dsp-api/commit/f835bcfce875664d42e800f5966a8acf70844bc3))

## [31.18.0](https://github.com/dasch-swiss/dsp-api/compare/v31.17.0...v31.18.0) (2025-06-23)


### Maintenances

* Remove feature switch ENABLE_FULL_LICENSE_CHECK ([#3640](https://github.com/dasch-swiss/dsp-api/issues/3640)) ([68fd883](https://github.com/dasch-swiss/dsp-api/commit/68fd883046447672d3106c00a3945d65b79bac1a))


### Enhancements

* Add get project license by iri endpoint ([#3641](https://github.com/dasch-swiss/dsp-api/issues/3641)) ([3ef2767](https://github.com/dasch-swiss/dsp-api/commit/3ef27672793f4ae2b968301beb4856dc4452ecc3))
* Add HTML and epub to the documented list of supported file formats (DEV-5080) ([#3649](https://github.com/dasch-swiss/dsp-api/issues/3649)) ([27205ec](https://github.com/dasch-swiss/dsp-api/commit/27205ec5b7026186a58734887ee88dbcfc541235))
* Enable full license check on creating a FileValue (DEV-4956) ([#3639](https://github.com/dasch-swiss/dsp-api/issues/3639)) ([c076819](https://github.com/dasch-swiss/dsp-api/commit/c07681983817d5112b61c64fe7882a0f5f95f030))


### Bug Fixes

* Correctly return deleted values and resources (DEV-4848) ([#3643](https://github.com/dasch-swiss/dsp-api/issues/3643)) ([f3b57e5](https://github.com/dasch-swiss/dsp-api/commit/f3b57e551e27d0e45d2d76182f11b2cd55c2e918))


### Tests

* Add simple e2e test for MetadataEndpoint ([#3637](https://github.com/dasch-swiss/dsp-api/issues/3637)) ([c65ee52](https://github.com/dasch-swiss/dsp-api/commit/c65ee52281214872c0e81c371e11c90a0413bc22))
* Cleanup E2ESpec ([#3642](https://github.com/dasch-swiss/dsp-api/issues/3642)) ([b1647c0](https://github.com/dasch-swiss/dsp-api/commit/b1647c0520cde02c9f9ab8268f89c3ef89fa4272))
* Replace appActor calls with direct service calls in test specs ([#3648](https://github.com/dasch-swiss/dsp-api/issues/3648)) ([19f2eaf](https://github.com/dasch-swiss/dsp-api/commit/19f2eafe4636f81c1de953f47cf0d91e83444884))
* Replace appActor calls with direct service calls in ValuesResponderV2Spec ([#3647](https://github.com/dasch-swiss/dsp-api/issues/3647)) ([83bba69](https://github.com/dasch-swiss/dsp-api/commit/83bba69a8413bbd58f8410fafebe532c2456d73e))
* Turn E2E specs into simple scala test ([#3644](https://github.com/dasch-swiss/dsp-api/issues/3644)) ([ba1ca99](https://github.com/dasch-swiss/dsp-api/commit/ba1ca995ec0a594b8052c965187386bd74474605))

## [31.17.0](https://github.com/dasch-swiss/dsp-api/compare/v31.16.0...v31.17.0) (2025-06-16)


### Maintenances

* Dependency updates ([#3636](https://github.com/dasch-swiss/dsp-api/issues/3636)) ([1f6607d](https://github.com/dasch-swiss/dsp-api/commit/1f6607dc26cc7a43f2b7c80bf6e1b75a001ab0e6))
* Merge all base spec into E2ESpec ([#3624](https://github.com/dasch-swiss/dsp-api/issues/3624)) ([bf402a7](https://github.com/dasch-swiss/dsp-api/commit/bf402a7894c22052423e9e91b2702cb4f3b7256f))
* Minor dependency updates ([#3599](https://github.com/dasch-swiss/dsp-api/issues/3599)) ([443758f](https://github.com/dasch-swiss/dsp-api/commit/443758f574d2e9ad7d42cc201a34b12a71db4750))
* Minor dependency updates ([#3635](https://github.com/dasch-swiss/dsp-api/issues/3635)) ([6c2851c](https://github.com/dasch-swiss/dsp-api/commit/6c2851ce55b2cb90ad480a2d484a3b598d2158d6))
* Patch dependency updates ([#3617](https://github.com/dasch-swiss/dsp-api/issues/3617)) ([7cd7bcd](https://github.com/dasch-swiss/dsp-api/commit/7cd7bcdcbd8cea2ce8ac46d3325df90077fa3ab1))
* Remove SliceModule trait ([#3621](https://github.com/dasch-swiss/dsp-api/issues/3621)) ([031b094](https://github.com/dasch-swiss/dsp-api/commit/031b0940145ca4859b317e08eb9d223fb334679d))
* Replace AppServer with database init ZIO workflow ([#3623](https://github.com/dasch-swiss/dsp-api/issues/3623)) ([a7d7653](https://github.com/dasch-swiss/dsp-api/commit/a7d7653c5553f47a3890d15657cf9b82770fe8d2))
* Update sttp client to 4.0.8 ([#3630](https://github.com/dasch-swiss/dsp-api/issues/3630)) ([9801a60](https://github.com/dasch-swiss/dsp-api/commit/9801a60f224d8186f44a51d642150ef9161ae4f1))
* Update zio from 2.1.17 to 2.1.19 ([#3629](https://github.com/dasch-swiss/dsp-api/issues/3629)) ([110524e](https://github.com/dasch-swiss/dsp-api/commit/110524ed1d5e8c64bb574d82790229ed7004e60e))


### Enhancements

* Add environment to OpenTelemetry and improve setup (DEV-4994) ([#3615](https://github.com/dasch-swiss/dsp-api/issues/3615)) ([a2d685f](https://github.com/dasch-swiss/dsp-api/commit/a2d685f56caec69c43b68d851101de7c2e3fa7de))
* Allow hard-deleting soft-deleted values (DEV-4701) ([#3622](https://github.com/dasch-swiss/dsp-api/issues/3622)) ([97d4381](https://github.com/dasch-swiss/dsp-api/commit/97d43815cb574a5af7e5c3aa0b634c8ac5ec4bb5))


### Bug Fixes

* Remove deprecation warnings, add back -Xfatal-warnings ([#3619](https://github.com/dasch-swiss/dsp-api/issues/3619)) ([d40866f](https://github.com/dasch-swiss/dsp-api/commit/d40866f9142daf38ea102b1b23f27a6e7329e1a5))


### Tests

* Migrate AuthenticationEndpointsV2E2ESpec to zio test ([#3631](https://github.com/dasch-swiss/dsp-api/issues/3631)) ([65d180a](https://github.com/dasch-swiss/dsp-api/commit/65d180a537dce2b9f18b03ca597b1ec9b2cf1dab))
* Remove LayersTestMock ([#3625](https://github.com/dasch-swiss/dsp-api/issues/3625)) ([1e2efab](https://github.com/dasch-swiss/dsp-api/commit/1e2efab70dd818ff2427ea254fd3389aafcfd95a))
* Turn ListsMessagesADMSpec into simple scala test ([#3628](https://github.com/dasch-swiss/dsp-api/issues/3628)) ([9cce043](https://github.com/dasch-swiss/dsp-api/commit/9cce0437c84314bb7d3c81a9a29e12734c227bbd))
* Use api client in tests ([#3633](https://github.com/dasch-swiss/dsp-api/issues/3633)) ([d5efa33](https://github.com/dasch-swiss/dsp-api/commit/d5efa33d4b0309c170d38d7edd06a2425544186c))

## [31.16.0](https://github.com/dasch-swiss/dsp-api/compare/v31.15.0...v31.16.0) (2025-06-02)


### Maintenances

* Dependency updates ([#3618](https://github.com/dasch-swiss/dsp-api/issues/3618)) ([edba976](https://github.com/dasch-swiss/dsp-api/commit/edba976c336ac9930a431c486a31186b5be58e3c))
* Patch dependency updates ([#3579](https://github.com/dasch-swiss/dsp-api/issues/3579)) ([72d99b1](https://github.com/dasch-swiss/dsp-api/commit/72d99b1d819b1ecb363c746d55dca4e556ae58ee))
* Remove unused application.conf entries ([#3614](https://github.com/dasch-swiss/dsp-api/issues/3614)) ([f05806c](https://github.com/dasch-swiss/dsp-api/commit/f05806c3ebbd921c5c6b7aaced9ed5fdd235bc09))


### Documentation

* Add missing route for adding list child nodes to OpenAPI documentation (DEV-4975) ([#3616](https://github.com/dasch-swiss/dsp-api/issues/3616)) ([eb3a76c](https://github.com/dasch-swiss/dsp-api/commit/eb3a76c5c6396e923c260ee52cbaa83ec4a33904))
* Fix some dead links in documentation ([#3608](https://github.com/dasch-swiss/dsp-api/issues/3608)) ([af8015d](https://github.com/dasch-swiss/dsp-api/commit/af8015df8ba274e54eda1c2176d38a51a72b6043))


### Enhancements

* Add ark url with timestamp to resource metadata export (DEV-4950) ([#3611](https://github.com/dasch-swiss/dsp-api/issues/3611)) ([8811856](https://github.com/dasch-swiss/dsp-api/commit/881185624dbfc3743e70f956334379ef50bcccb3))
* Add default CopyrightHolder and Licenses to projects without (DEV-4957) ([#3612](https://github.com/dasch-swiss/dsp-api/issues/3612)) ([ac0faff](https://github.com/dasch-swiss/dsp-api/commit/ac0faff4a3056fad322332b260191898171f634d))
* Add default CopyrightHolders when creating a new project (DEV-4929) ([#3604](https://github.com/dasch-swiss/dsp-api/issues/3604)) ([4b880d9](https://github.com/dasch-swiss/dsp-api/commit/4b880d9921fe49cea3126b32286bbbf8bc1d202e))
* Add experimental resource metadata endpoint ([#3605](https://github.com/dasch-swiss/dsp-api/issues/3605)) ([44e0c17](https://github.com/dasch-swiss/dsp-api/commit/44e0c17d6708497cfd4ee50c458de3fa627a5c7f))
* Allow public read access to project licenses (DEV-4913) ([#3603](https://github.com/dasch-swiss/dsp-api/issues/3603)) ([5783409](https://github.com/dasch-swiss/dsp-api/commit/578340980ccbbe68b8905ee0e50ad75e69da1cce))
* Raise timeout for resource metadata query (DEV-4946) ([#3610](https://github.com/dasch-swiss/dsp-api/issues/3610)) ([582c574](https://github.com/dasch-swiss/dsp-api/commit/582c5740d337b353e8b37265531c9edea4145a1e))
* Support CSV, TSV and JSON and class filtering for metadata resources (DEV-4946) ([#3609](https://github.com/dasch-swiss/dsp-api/issues/3609)) ([ba02a1c](https://github.com/dasch-swiss/dsp-api/commit/ba02a1c677cfcc06a10e3214007517b930f5828a))


### Performance Improvements

* Add attributes to searchIncomingLinks span ([#3613](https://github.com/dasch-swiss/dsp-api/issues/3613)) ([60d608d](https://github.com/dasch-swiss/dsp-api/commit/60d608d04e8156ebabdeae763bc8e79e62f5008c))


### Tests

* Add e2e assertion for providing custom enabled licenses during project creation ([#3607](https://github.com/dasch-swiss/dsp-api/issues/3607)) ([7b2477b](https://github.com/dasch-swiss/dsp-api/commit/7b2477b474c43efed6127fe9cde66c2b5f236a3e))

## [31.15.0](https://github.com/dasch-swiss/dsp-api/compare/v31.14.0...v31.15.0) (2025-05-19)


### Maintenances

* Dependency updates ([#3600](https://github.com/dasch-swiss/dsp-api/issues/3600)) ([1d411c0](https://github.com/dasch-swiss/dsp-api/commit/1d411c06dc5ea1991578af93a724cffa461b93d6))
* Remove pekko dependenices pt. 2 (DEV-4870) ([#3591](https://github.com/dasch-swiss/dsp-api/issues/3591)) ([5f20ffb](https://github.com/dasch-swiss/dsp-api/commit/5f20ffbe1a99298afe559da5e54412edb4be97b7))
* Remove StringFormatter from TriplestoreServiceLive ([#3595](https://github.com/dasch-swiss/dsp-api/issues/3595)) ([fbf4c9a](https://github.com/dasch-swiss/dsp-api/commit/fbf4c9addbb8e238a426c7f577b63308c8bfe8ca))


### Enhancements

* Value Erasing, except standoff with links (DEV-4701) ([#3583](https://github.com/dasch-swiss/dsp-api/issues/3583)) ([92a0565](https://github.com/dasch-swiss/dsp-api/commit/92a0565fd21d481c9cd93e4443b796c9c786a963))


### Bug Fixes

* Allow empty strings as results from the database (DEV-4887) ([#3597](https://github.com/dasch-swiss/dsp-api/issues/3597)) ([8e0915f](https://github.com/dasch-swiss/dsp-api/commit/8e0915f57c7f671fa4bd24ba75778e9585ec4495))


### Tests

* Migrate Pekko R2R tests to E2E test and remove R2RSpec ([#3602](https://github.com/dasch-swiss/dsp-api/issues/3602)) ([341c2cb](https://github.com/dasch-swiss/dsp-api/commit/341c2cb6b9a45fd21a2391d0f2587b10c496c0df))

## [31.14.0](https://github.com/dasch-swiss/dsp-api/compare/v31.13.0...v31.14.0) (2025-05-13)


### Maintenances

* Clean up some Pekko usages ([#3587](https://github.com/dasch-swiss/dsp-api/issues/3587)) ([653aebc](https://github.com/dasch-swiss/dsp-api/commit/653aebcedcc7e74e9ce829e0aa5d0d8f398f0314))
* Combine PagedResponse schemas into a single given ([#3590](https://github.com/dasch-swiss/dsp-api/issues/3590)) ([a63f2c3](https://github.com/dasch-swiss/dsp-api/commit/a63f2c32fdfedad07a5be432bad5369750581e59))


### Enhancements

* Add dedicated endpoints for getting StillImageRepresentations (DEV-4836) ([#3573](https://github.com/dasch-swiss/dsp-api/issues/3573)) ([d01ed62](https://github.com/dasch-swiss/dsp-api/commit/d01ed62e9c9ebb05ca344818423fbc546c9b8efc))


### Bug Fixes

* Do not allow empty comment when creating an ontology (DEV-4881) ([#3593](https://github.com/dasch-swiss/dsp-api/issues/3593)) ([052b3f6](https://github.com/dasch-swiss/dsp-api/commit/052b3f610b09a4fce70b0fac2f5b25293a83d268))
* Do not allow empty comment when updating an ontology (DEV-4881) ([#3594](https://github.com/dasch-swiss/dsp-api/issues/3594)) ([c9bac49](https://github.com/dasch-swiss/dsp-api/commit/c9bac495f2c08a3647640b5203d59241884d7394))

## [31.13.0](https://github.com/dasch-swiss/dsp-api/compare/v31.12.0...v31.13.0) (2025-05-12)


### Maintenances

* Align dsp-app app version with prod ([#3571](https://github.com/dasch-swiss/dsp-api/issues/3571)) ([69e10c9](https://github.com/dasch-swiss/dsp-api/commit/69e10c9906f6431fd782ca1a283ee115f9c5ed49))
* Dependency updates ([#3581](https://github.com/dasch-swiss/dsp-api/issues/3581)) ([eaf7e69](https://github.com/dasch-swiss/dsp-api/commit/eaf7e69180e413aae471f77e933da0867fd65656))
* Minor dependency updates ([#3580](https://github.com/dasch-swiss/dsp-api/issues/3580)) ([a40d68f](https://github.com/dasch-swiss/dsp-api/commit/a40d68f19f3ce12e7c94ef1a47c27d8fadb6f6a7))


### Documentation

* Fix broken links in documentation ([#3575](https://github.com/dasch-swiss/dsp-api/issues/3575)) ([cd23ebe](https://github.com/dasch-swiss/dsp-api/commit/cd23ebe73983d307dd0267cd61beee91926e1371))
* Update documentation for allowing duplicate Values (DEV-4861) ([#3586](https://github.com/dasch-swiss/dsp-api/issues/3586)) ([8b234e2](https://github.com/dasch-swiss/dsp-api/commit/8b234e261d581a219f8f88d144f8935b0857f20a))
* Update documentations on licenses ([#3589](https://github.com/dasch-swiss/dsp-api/issues/3589)) ([fd43bdc](https://github.com/dasch-swiss/dsp-api/commit/fd43bdcba53d7ebee12cdc899d9c9d6dc0005d28))


### Enhancements

* Add allowing to enable licenses on projects (DEV-4851) ([#3574](https://github.com/dasch-swiss/dsp-api/issues/3574)) ([07d5252](https://github.com/dasch-swiss/dsp-api/commit/07d5252bc8cfce01bccdc38d0f1aa80d43b369c1))
* Add feature flag for full license check during asset creation ([#3588](https://github.com/dasch-swiss/dsp-api/issues/3588)) ([be689bb](https://github.com/dasch-swiss/dsp-api/commit/be689bbbb3e8decd0660e4132de9ee13706545b3))
* Allow duplicate Values (DEV-4861) ([#3585](https://github.com/dasch-swiss/dsp-api/issues/3585)) ([7edb0d2](https://github.com/dasch-swiss/dsp-api/commit/7edb0d29b0764d73d5f63d6fe65cd3c6bfc7292d))
* Migrate standoffmapping route to Tapir (DEV-4825) ([#3584](https://github.com/dasch-swiss/dsp-api/issues/3584)) ([1b63885](https://github.com/dasch-swiss/dsp-api/commit/1b638857453eda695aea5ccff1ae5100facd5918))


### Bug Fixes

* Align constraints for adding user to admin group for all service methods ([#3570](https://github.com/dasch-swiss/dsp-api/issues/3570)) ([8033b03](https://github.com/dasch-swiss/dsp-api/commit/8033b03532350043e9e36222a36b4834d35916f9))
* Allow to delete or erase a kb:Resource only if no other non-deleted kb:Resource in the same project points to it ([#3577](https://github.com/dasch-swiss/dsp-api/issues/3577)) ([5df7c10](https://github.com/dasch-swiss/dsp-api/commit/5df7c10066a4f9e4b110f3ff0b2dadd9b8bc9802))
* Do not eagerly evaluate the filename when it is not needed when creating a FileValue ([#3582](https://github.com/dasch-swiss/dsp-api/issues/3582)) ([c9a24ca](https://github.com/dasch-swiss/dsp-api/commit/c9a24ca5d38e2b6a234cd0320fd30de136cb5893))
* Do not remove values from other `kb:Resource`s when erasing another `kb:Resource` ([#3578](https://github.com/dasch-swiss/dsp-api/issues/3578)) ([cc4f378](https://github.com/dasch-swiss/dsp-api/commit/cc4f378c17b855510ac55ec3b24fe00839c326a1))
* When an EditConflictException is returned it is rendered as 400 ([#3576](https://github.com/dasch-swiss/dsp-api/issues/3576)) ([2db19df](https://github.com/dasch-swiss/dsp-api/commit/2db19df60a176efef17f95180c77f875689d32ea))

## [31.12.0](https://github.com/dasch-swiss/dsp-api/compare/v31.11.0...v31.12.0) (2025-04-28)


### Maintenances

* Enable telemetry on incoming links endpoint (DEV-4757) ([#3554](https://github.com/dasch-swiss/dsp-api/issues/3554)) ([a7e089a](https://github.com/dasch-swiss/dsp-api/commit/a7e089a392e25f0ff0517e0437fad98e168549c0))
* Minor dependency updates ([#3562](https://github.com/dasch-swiss/dsp-api/issues/3562)) ([77fa860](https://github.com/dasch-swiss/dsp-api/commit/77fa860d98346798597f498219534e3329954cd6))
* Patch dependency updates ([#3561](https://github.com/dasch-swiss/dsp-api/issues/3561)) ([c01e261](https://github.com/dasch-swiss/dsp-api/commit/c01e26167b6edf1ffb4da10f007edbcbb4bfd25c))
* Update app version in docker-compose.yml ([#3558](https://github.com/dasch-swiss/dsp-api/issues/3558)) ([633c952](https://github.com/dasch-swiss/dsp-api/commit/633c9523da87fa5270dc5c126fcfbf5697c56c32))
* Update app version to v11.29.2 in docker-compose.yml ([#3560](https://github.com/dasch-swiss/dsp-api/issues/3560)) ([6ec5d24](https://github.com/dasch-swiss/dsp-api/commit/6ec5d244b986b4465fc2192362ec1f94cad46fb6))


### Enhancements

* Add searchIncomingRegions endpoint (DEV-4824) ([#3567](https://github.com/dasch-swiss/dsp-api/issues/3567)) ([1526725](https://github.com/dasch-swiss/dsp-api/commit/1526725800d186976cb93b16db63c2c9eefc0374))
* Migrate GET v2/ontologies/canreplacecardinalities/:classIri to Tapir ([#3563](https://github.com/dasch-swiss/dsp-api/issues/3563)) ([fdbdd43](https://github.com/dasch-swiss/dsp-api/commit/fdbdd43b2c14938fa62cd14b5797e60b0729ccf8))
* Migrate more ontology api endpoinst to Tapir (DEV-4657) ([#3565](https://github.com/dasch-swiss/dsp-api/issues/3565)) ([5d22488](https://github.com/dasch-swiss/dsp-api/commit/5d22488387913d93e831de5d2a5cdda62c698738))
* Migrate ontology dereferencing to Tapir (DEV-4657) ([#3566](https://github.com/dasch-swiss/dsp-api/issues/3566)) ([be70de6](https://github.com/dasch-swiss/dsp-api/commit/be70de6d3147b936411175691edcb78bf081cf3a))
* Migrate some ontologies routes to Tapir, adds OpenAPI docs(DEV-4657) ([#3564](https://github.com/dasch-swiss/dsp-api/issues/3564)) ([7176dcd](https://github.com/dasch-swiss/dsp-api/commit/7176dcda7485a4956a61ac1d4b260eec3bf9bbab))


### Bug Fixes

* Remove password from user responses (DEV-4820) ([#3568](https://github.com/dasch-swiss/dsp-api/issues/3568)) ([72e70e6](https://github.com/dasch-swiss/dsp-api/commit/72e70e67fca2acd099df6329863cd4a6c81de984))

## [31.11.0](https://github.com/dasch-swiss/dsp-api/compare/v31.10.0...v31.11.0) (2025-04-09)


### Maintenances

* Patch dependency updates ([#3552](https://github.com/dasch-swiss/dsp-api/issues/3552)) ([5399015](https://github.com/dasch-swiss/dsp-api/commit/53990152ea574c647a7eacea4407fccd9f42824d))


### Enhancements

* Limit Gravsearch to a single project by query parameter ([#3557](https://github.com/dasch-swiss/dsp-api/issues/3557)) ([2140a0e](https://github.com/dasch-swiss/dsp-api/commit/2140a0eb8b587b05dfa42555a33c55e0d7a92a78))


### Bug Fixes

* Align erasing and deleting Resources, prevent deletion of a resource if it is in use (DEV-4767) ([#3556](https://github.com/dasch-swiss/dsp-api/issues/3556)) ([935a8c7](https://github.com/dasch-swiss/dsp-api/commit/935a8c7d42c6cfaf8bd01bc13cf951529dc2b04e))

## [31.10.0](https://github.com/dasch-swiss/dsp-api/compare/v31.9.1...v31.10.0) (2025-03-28)


### Maintenances

* Bump sipi to v3.16.0 ([#3548](https://github.com/dasch-swiss/dsp-api/issues/3548)) ([cea1faa](https://github.com/dasch-swiss/dsp-api/commit/cea1faac796e4a56fc4139c7aaf100f59b02cef4))
* Update DSP-APP to v11.27.0 ([#3551](https://github.com/dasch-swiss/dsp-api/issues/3551)) ([10cc2df](https://github.com/dasch-swiss/dsp-api/commit/10cc2df5485600408199daf2d2d2600c398846e6))


### Documentation

* Copyright comments break markdownlint -&gt; broken docs not detected (DEV-4727) ([#3550](https://github.com/dasch-swiss/dsp-api/issues/3550)) ([2c672d1](https://github.com/dasch-swiss/dsp-api/commit/2c672d1c87f95c39636e11bae282dc1d2ac08690))


### Enhancements

* Add new route for incoming links (DEV-4722) ([#3547](https://github.com/dasch-swiss/dsp-api/issues/3547)) ([a73d132](https://github.com/dasch-swiss/dsp-api/commit/a73d132dd28ca1791922088fe16e572322ab5db7))
* Unify resource annotations wording (DEV-4393) ([#3546](https://github.com/dasch-swiss/dsp-api/issues/3546)) ([71ad321](https://github.com/dasch-swiss/dsp-api/commit/71ad3218f4a3a5a5958f656c2705f9dc25085de7))

## [31.9.1](https://github.com/dasch-swiss/dsp-api/compare/v31.9.0...v31.9.1) (2025-03-21)


### Maintenances

* Bump sipi to v3.15.2 ([#3545](https://github.com/dasch-swiss/dsp-api/issues/3545)) ([199777a](https://github.com/dasch-swiss/dsp-api/commit/199777aef4626a0c2abc08933ecf81c02d1aa000))
* Dependency updates ([#3538](https://github.com/dasch-swiss/dsp-api/issues/3538)) ([db8ae37](https://github.com/dasch-swiss/dsp-api/commit/db8ae37676dbe2e40a048b8b1ac0cd56b03de6e5))
* Migrate ontology endpoints to tapir pt. 3 (DEV-4657) ([#3539](https://github.com/dasch-swiss/dsp-api/issues/3539)) ([fce26ea](https://github.com/dasch-swiss/dsp-api/commit/fce26ea7c84c68a57db85e567fd0485014e925cb))
* Minor dependency updates ([#3537](https://github.com/dasch-swiss/dsp-api/issues/3537)) ([d492ba3](https://github.com/dasch-swiss/dsp-api/commit/d492ba3d4d6caa4508ad4d86a59904457a8f07cb))
* Patch dependency updates ([#3536](https://github.com/dasch-swiss/dsp-api/issues/3536)) ([851d587](https://github.com/dasch-swiss/dsp-api/commit/851d5873da99d7f757a18fb9bfce0e59a30f58e8))


### Bug Fixes

* Make data of our PagedResponses required in OpenAPI yaml ([#3543](https://github.com/dasch-swiss/dsp-api/issues/3543)) ([e87c696](https://github.com/dasch-swiss/dsp-api/commit/e87c696fb9e48a6b8c25a10fff18ee07208fe385))

## [31.9.0](https://github.com/dasch-swiss/dsp-api/compare/v31.8.0...v31.9.0) (2025-03-17)


### Maintenances

* Add context to error failed to connect to Fuseki ([#3529](https://github.com/dasch-swiss/dsp-api/issues/3529)) ([ec1e96c](https://github.com/dasch-swiss/dsp-api/commit/ec1e96cf184e8f8798f0a40f3f325a450cac2f62))
* Introduce CoreModule (DEV-4686) ([#3527](https://github.com/dasch-swiss/dsp-api/issues/3527)) ([94b5974](https://github.com/dasch-swiss/dsp-api/commit/94b597454ca1b84cfbb93b3a581e396323a36782))
* Migrate resources routes to Tapir (DEV-4656) ([#3521](https://github.com/dasch-swiss/dsp-api/issues/3521)) ([e19ed17](https://github.com/dasch-swiss/dsp-api/commit/e19ed17e8b5c23a239cf53f893d4aee4f8737015))
* Migrate some v2/ontologies endpoints to Tapir pt. 2 (DEV-4657) ([#3532](https://github.com/dasch-swiss/dsp-api/issues/3532)) ([e6ae9bc](https://github.com/dasch-swiss/dsp-api/commit/e6ae9bc984a28d5b4412b25af4c32afed2fc5820))
* Migrate v2/ontologies routes to Tapir endpoints ([#3531](https://github.com/dasch-swiss/dsp-api/issues/3531)) ([7a56634](https://github.com/dasch-swiss/dsp-api/commit/7a5663466040b590741954cac79ca0b595a1fffa))
* Migrate v2/values to Tapir (DEV-4634) ([#3520](https://github.com/dasch-swiss/dsp-api/issues/3520)) ([9805e5d](https://github.com/dasch-swiss/dsp-api/commit/9805e5d939d618a9a0850b24b634ddecd769bd96))
* Replace SmartIri with ProjectIri in OntologyMetadataV2 ([#3530](https://github.com/dasch-swiss/dsp-api/issues/3530)) ([116ded5](https://github.com/dasch-swiss/dsp-api/commit/116ded5812dffb382c4aff2daefe251d5d9a6712))
* Simplify delete value pre-checks ([#3524](https://github.com/dasch-swiss/dsp-api/issues/3524)) ([0672f98](https://github.com/dasch-swiss/dsp-api/commit/0672f98187d674afa93f47a2104285ab64b4f61f))
* Update Sipi to 3.15.1 ([#3541](https://github.com/dasch-swiss/dsp-api/issues/3541)) ([bf60ee3](https://github.com/dasch-swiss/dsp-api/commit/bf60ee39e1a2393b4e82b746d028f72c6bd32901))


### Enhancements

* Rename LicenseDto label-en to labelEn ([#3535](https://github.com/dasch-swiss/dsp-api/issues/3535)) ([8ddcd2d](https://github.com/dasch-swiss/dsp-api/commit/8ddcd2df6554b82b77d69e6e7f23f91e56a5384b))
* Use camel case in Pagination responses for json keys ([#3540](https://github.com/dasch-swiss/dsp-api/issues/3540)) ([2af2c36](https://github.com/dasch-swiss/dsp-api/commit/2af2c363de8bceb7cd8a10a9c989838836910048))


### Bug Fixes

* Ensure that legal info String value objects are rendered as String in OpenApi yml (DEV-4695) ([#3533](https://github.com/dasch-swiss/dsp-api/issues/3533)) ([deb09b9](https://github.com/dasch-swiss/dsp-api/commit/deb09b91c032dc7637f8122890d353773dbe4df6))

## [31.8.0](https://github.com/dasch-swiss/dsp-api/compare/v31.7.0...v31.8.0) (2025-03-03)


### Maintenances

* Inline ConstructResponseUtilV2 trait with a single implementation ([#3517](https://github.com/dasch-swiss/dsp-api/issues/3517)) ([aa44b2a](https://github.com/dasch-swiss/dsp-api/commit/aa44b2ab0044841776d80fa59132093bf4efe4aa))
* Minor dependency updates ([#3523](https://github.com/dasch-swiss/dsp-api/issues/3523)) ([a73083b](https://github.com/dasch-swiss/dsp-api/commit/a73083bdea6d6958d8b32b2960d2a10d79b3253c))
* Patch dependency updates ([#3522](https://github.com/dasch-swiss/dsp-api/issues/3522)) ([277ee73](https://github.com/dasch-swiss/dsp-api/commit/277ee73f79186755c1e9e1c5324f0ec80596988c))
* Remove AppRouter and RoutingActor, replace with MessageRelayActorRef ([#3519](https://github.com/dasch-swiss/dsp-api/issues/3519)) ([edaf9fb](https://github.com/dasch-swiss/dsp-api/commit/edaf9fb0134af75e5be1647723b62acf89802044))


### Enhancements

* Support JSON-LD for standoff endpoints (DEV-4345) ([#3516](https://github.com/dasch-swiss/dsp-api/issues/3516)) ([03d76c6](https://github.com/dasch-swiss/dsp-api/commit/03d76c6afe1c795c51fe7958f3c470f685f00ff1))

## [31.7.0](https://github.com/dasch-swiss/dsp-api/compare/v31.6.0...v31.7.0) (2025-02-24)


### Enhancements

* Add admin api for legal info (DEV-4502) ([#3511](https://github.com/dasch-swiss/dsp-api/issues/3511)) ([4199c2a](https://github.com/dasch-swiss/dsp-api/commit/4199c2aedcc41fa6f623f2dcfd60fd021dd0e974))
* Add checking valid legal info when creating/updating resources and values with assets (DEV-4502) ([#3512](https://github.com/dasch-swiss/dsp-api/issues/3512)) ([4789287](https://github.com/dasch-swiss/dsp-api/commit/4789287c429fc1ca48f3a85178d4aef445bf04aa))
* Add legal info documentation (DEV-4502) ([#3513](https://github.com/dasch-swiss/dsp-api/issues/3513)) ([c41886b](https://github.com/dasch-swiss/dsp-api/commit/c41886bffae82b4b44e327b0b738c2453daffccd))
* Add LegalInfo (authorship, copyright holder, license) to FileValue ([#3459](https://github.com/dasch-swiss/dsp-api/issues/3459)) ([74b42b3](https://github.com/dasch-swiss/dsp-api/commit/74b42b3c38fa464b15203efad48f8b26ba54710c))


### Bug Fixes

* Erase the project before the import and refresh the ontology cache after import (DEV-4584) ([#3515](https://github.com/dasch-swiss/dsp-api/issues/3515)) ([647e33e](https://github.com/dasch-swiss/dsp-api/commit/647e33e6cc8697da2c708db731b1eab328182b6d))
* Return 401 when basic auth credentials are invalid instead of failing with Internal Server Error (DEV-4585) ([#3514](https://github.com/dasch-swiss/dsp-api/issues/3514)) ([eb22b2e](https://github.com/dasch-swiss/dsp-api/commit/eb22b2ef31a1016ea1c709dd1fbb1fb7e7e7ed18))

## [31.6.0](https://github.com/dasch-swiss/dsp-api/compare/v31.5.0...v31.6.0) (2025-02-17)


### Maintenances

* Cleanup unused code and move code to integration test source set (DEV-4344) ([#3506](https://github.com/dasch-swiss/dsp-api/issues/3506)) ([49c3c32](https://github.com/dasch-swiss/dsp-api/commit/49c3c3211fb3c88f7b6c1047d54d071afe7353ea))
* Dependency updates ([#3509](https://github.com/dasch-swiss/dsp-api/issues/3509)) ([be2768f](https://github.com/dasch-swiss/dsp-api/commit/be2768f5ac1e3d0a28e673441e439a684f4496ae))
* Make Project.id typed `ProjectIri` ([#3501](https://github.com/dasch-swiss/dsp-api/issues/3501)) ([2bcb875](https://github.com/dasch-swiss/dsp-api/commit/2bcb8752a92dbc7285b5852d7b443609df475b4e))
* Minor dependency updates ([#3508](https://github.com/dasch-swiss/dsp-api/issues/3508)) ([86edd21](https://github.com/dasch-swiss/dsp-api/commit/86edd21ac03dcb3db6bd1841f6b6eba6d23300a7))
* Patch dependency updates ([#3507](https://github.com/dasch-swiss/dsp-api/issues/3507)) ([ad79473](https://github.com/dasch-swiss/dsp-api/commit/ad79473e82860628c25db6ed8d9818810f2440b9))
* Remove unused code ([#3502](https://github.com/dasch-swiss/dsp-api/issues/3502)) ([7dbc946](https://github.com/dasch-swiss/dsp-api/commit/7dbc946cc940c189bc01902f5688518e7b9ca2ea))
* Update app version in docker-compose ([#3503](https://github.com/dasch-swiss/dsp-api/issues/3503)) ([71ec0e0](https://github.com/dasch-swiss/dsp-api/commit/71ec0e046aee5c6dd99632fd1eadf0aa26a8480f))


### Enhancements

* Add JSON-LD support for create property and changing gui element (DEV-4344) ([#3505](https://github.com/dasch-swiss/dsp-api/issues/3505)) ([3da4d29](https://github.com/dasch-swiss/dsp-api/commit/3da4d29bdf2b36db2a779a32b24ab035de8b686d))

## [31.5.0](https://github.com/dasch-swiss/dsp-api/compare/v31.4.0...v31.5.0) (2025-02-10)


### Maintenances

* Make Project.selfjoin typed ([#3497](https://github.com/dasch-swiss/dsp-api/issues/3497)) ([a159f32](https://github.com/dasch-swiss/dsp-api/commit/a159f321b207623d958adbb1a77da6dcf0ff5278))
* Make Project.status typed ([#3499](https://github.com/dasch-swiss/dsp-api/issues/3499)) ([ec29048](https://github.com/dasch-swiss/dsp-api/commit/ec29048abb9158d7a8998e51e5ed781c8f35e902))
* Minor dependency updates ([#3489](https://github.com/dasch-swiss/dsp-api/issues/3489)) ([06347d1](https://github.com/dasch-swiss/dsp-api/commit/06347d1ea961947e265bb1956d4604a6ee923da1))
* Remove unused code ([#3496](https://github.com/dasch-swiss/dsp-api/issues/3496)) ([2d22b98](https://github.com/dasch-swiss/dsp-api/commit/2d22b988f269fb133ea91b1349cd5ed9007d3551))
* Replace method with boolean flag with multiple methods ([#3485](https://github.com/dasch-swiss/dsp-api/issues/3485)) ([89600f4](https://github.com/dasch-swiss/dsp-api/commit/89600f4f3f531d4f26342a4b2edcd0432d0e9e40))
* Simplify PR template ([#3494](https://github.com/dasch-swiss/dsp-api/issues/3494)) ([6daced6](https://github.com/dasch-swiss/dsp-api/commit/6daced63d8d2c8adf74b92fc2445caca6179ab1d))
* Use OntologyIri in ontology requests ([#3481](https://github.com/dasch-swiss/dsp-api/issues/3481)) ([cebb1ae](https://github.com/dasch-swiss/dsp-api/commit/cebb1aecf485cd25a38f690cff89f98cbd630b7f))


### Documentation

* Update documentation on footnotes in richtext (DEV-4567) ([#3495](https://github.com/dasch-swiss/dsp-api/issues/3495)) ([3ed58b6](https://github.com/dasch-swiss/dsp-api/commit/3ed58b6c2709ee20fe638b9cf69b9832f855a53c))


### Enhancements

* Add json ld support to change label or comment for class (DEV-4344) ([#3493](https://github.com/dasch-swiss/dsp-api/issues/3493)) ([8ee061c](https://github.com/dasch-swiss/dsp-api/commit/8ee061c7998ce94e28e157650671e71eeaa56428))
* Add more support for JSON-LD on ontology endpoints ([#3498](https://github.com/dasch-swiss/dsp-api/issues/3498)) ([bb9f5d1](https://github.com/dasch-swiss/dsp-api/commit/bb9f5d189b86e394d0b3c3b9603ce702dbe745ac))


### Tests

* Allow external IRI for subClassOf when creating a new Class (DEV-4554) ([#3487](https://github.com/dasch-swiss/dsp-api/issues/3487)) ([f254573](https://github.com/dasch-swiss/dsp-api/commit/f254573eef8a77f6a4c97bafecc17172ce64cb9a))

## [31.4.0](https://github.com/dasch-swiss/dsp-api/compare/v31.3.0...v31.4.0) (2025-02-03)


### Maintenances

* Dependency updates ([#3491](https://github.com/dasch-swiss/dsp-api/issues/3491)) ([1ab1b96](https://github.com/dasch-swiss/dsp-api/commit/1ab1b9629ade484f4ccc89fed88c6f58a30b3e00))
* Major dependency updates ([#3490](https://github.com/dasch-swiss/dsp-api/issues/3490)) ([1553d0b](https://github.com/dasch-swiss/dsp-api/commit/1553d0b0aa437efd69b9441dafce76c86896ee2d))
* Make Project.logo typed ([#3477](https://github.com/dasch-swiss/dsp-api/issues/3477)) ([324319a](https://github.com/dasch-swiss/dsp-api/commit/324319a695cbd88847daa66c80e7839244912f61))
* Move creating OntologyIri code to OntologyIri ([#3479](https://github.com/dasch-swiss/dsp-api/issues/3479)) ([30052c2](https://github.com/dasch-swiss/dsp-api/commit/30052c243ad57f2da00f206880a6ec2c50f7e0a1))
* Patch dependency updates ([#3488](https://github.com/dasch-swiss/dsp-api/issues/3488)) ([d54cad2](https://github.com/dasch-swiss/dsp-api/commit/d54cad2beadc637d943fb8247cdeffce01a29881))


### Enhancements

* Clarify error message when creating an ontology with an invalid name ([#3476](https://github.com/dasch-swiss/dsp-api/issues/3476)) ([7c16110](https://github.com/dasch-swiss/dsp-api/commit/7c161103a0c62003deee546b9d0b181afdcdd7fb))


### Bug Fixes

* Allow external iri for subclasses (DEV-4553) ([#3484](https://github.com/dasch-swiss/dsp-api/issues/3484)) ([7fd7f46](https://github.com/dasch-swiss/dsp-api/commit/7fd7f4678fdd5744b2e81cc3a6b941cd95d8fa82))
* Allow non api complex V2 IRI as subclass IRI during creation of a class ([#3483](https://github.com/dasch-swiss/dsp-api/issues/3483)) ([12874d1](https://github.com/dasch-swiss/dsp-api/commit/12874d1134b9b2ce476e6b5083493a53eac37096))
* Allow StringLiterals with language tag for properties when creating a class (DEV-4555) ([#3486](https://github.com/dasch-swiss/dsp-api/issues/3486)) ([8df9737](https://github.com/dasch-swiss/dsp-api/commit/8df97378ca942c9c2721caea0e316b582b69f7dd))
* When changing the ontologies refresh the cache completely (DEV-4362) ([#3468](https://github.com/dasch-swiss/dsp-api/issues/3468)) ([6be8422](https://github.com/dasch-swiss/dsp-api/commit/6be8422e7c8f3d239f4a77587cda5cbc5b6d2d27))

## [31.3.0](https://github.com/dasch-swiss/dsp-api/compare/v31.2.1...v31.3.0) (2025-01-27)


### Maintenances

* Make Project.longname typed ([#3473](https://github.com/dasch-swiss/dsp-api/issues/3473)) ([a1ccc26](https://github.com/dasch-swiss/dsp-api/commit/a1ccc26288e3695da709acf928eb5b9fab480067))
* Make Project.shortcode typed ([#3471](https://github.com/dasch-swiss/dsp-api/issues/3471)) ([513848a](https://github.com/dasch-swiss/dsp-api/commit/513848af4dfd932877644db6222b3a6829af6b9e))
* Make Project.shortname typed ([#3469](https://github.com/dasch-swiss/dsp-api/issues/3469)) ([b58e89b](https://github.com/dasch-swiss/dsp-api/commit/b58e89be85f91fafebecc800711ba96f7e263c4c))
* Update sipi to 3.15.0 ([#3475](https://github.com/dasch-swiss/dsp-api/issues/3475)) ([b584531](https://github.com/dasch-swiss/dsp-api/commit/b584531c879669ded60aaf8e98ff5ee79eb02658))


### Enhancements

* Support json ld ontology api (Create class) (DEV-4344) ([#3467](https://github.com/dasch-swiss/dsp-api/issues/3467)) ([1d69a9b](https://github.com/dasch-swiss/dsp-api/commit/1d69a9b88a6bc7ba0f23f09ee3591c2e0ff4c4db))
* Support jsonld for create ontology requests (DEV-4344) ([#3472](https://github.com/dasch-swiss/dsp-api/issues/3472)) ([f3c03ed](https://github.com/dasch-swiss/dsp-api/commit/f3c03ed1b54e95150762b309e53cc8c98df884c7))


### Deprecated

* Move deprecation warnings to deprecation section in docs ([#3474](https://github.com/dasch-swiss/dsp-api/issues/3474)) ([48e4885](https://github.com/dasch-swiss/dsp-api/commit/48e488591454c8f9b4d0b937404733576468075e))

## [31.2.1](https://github.com/dasch-swiss/dsp-api/compare/v31.2.0...v31.2.1) (2025-01-20)


### Maintenances

* Add missing sbt setup (DEV-4494) ([#3463](https://github.com/dasch-swiss/dsp-api/issues/3463)) ([e73b358](https://github.com/dasch-swiss/dsp-api/commit/e73b358b735a7cafd011fe3861d82634e8ada192))
* Dependency updates ([#3458](https://github.com/dasch-swiss/dsp-api/issues/3458)) ([f96d579](https://github.com/dasch-swiss/dsp-api/commit/f96d5798929501ba06e16cdb1d7e49579fb492de))
* Extract TestDspIngestClient ([#3462](https://github.com/dasch-swiss/dsp-api/issues/3462)) ([05c58a7](https://github.com/dasch-swiss/dsp-api/commit/05c58a70cbec1ea79663ea9641ae42bed978f9c4))
* Minor dependency updates ([#3457](https://github.com/dasch-swiss/dsp-api/issues/3457)) ([cf84f2d](https://github.com/dasch-swiss/dsp-api/commit/cf84f2de7936f76b7697903780f50ebce4687146))
* Patch dependency updates ([#3456](https://github.com/dasch-swiss/dsp-api/issues/3456)) ([2340dc1](https://github.com/dasch-swiss/dsp-api/commit/2340dc1d456f60bd75ad7ccd569693fb0aeddbbe))
* Remove unused twirl templates ([#3465](https://github.com/dasch-swiss/dsp-api/issues/3465)) ([ba04c8b](https://github.com/dasch-swiss/dsp-api/commit/ba04c8b437c673c7876a75d728bd8a98c9782364))
* Replace query twirl template 'getProjectAdminData' with SparqlQueryBuilder ([#3466](https://github.com/dasch-swiss/dsp-api/issues/3466)) ([10ebd2f](https://github.com/dasch-swiss/dsp-api/commit/10ebd2f085c18b9366de1d655a59621b77de67dd))
* Update dsp-app to v11.22.5 ([#3453](https://github.com/dasch-swiss/dsp-api/issues/3453)) ([c984b8c](https://github.com/dasch-swiss/dsp-api/commit/c984b8c09be500ed5b63a440ac08b26c9e536864))
* Update scalafix to 0.14.0 and enable remove unused imports (DEFV-4296) ([#3464](https://github.com/dasch-swiss/dsp-api/issues/3464)) ([f7cf483](https://github.com/dasch-swiss/dsp-api/commit/f7cf483bc60f1ca7bb34d293e502dd81bc078d54))


### Bug Fixes

* Add rdfs:label to knora-base resources to ensure this is present for  isSegmentOfValue properties (DEV-4505) ([#3455](https://github.com/dasch-swiss/dsp-api/issues/3455)) ([bc06166](https://github.com/dasch-swiss/dsp-api/commit/bc06166d6fba1f07ec168246a5f8bbe1aa1f16af))
* Find the right doap when looking for by ForWhat ([#3460](https://github.com/dasch-swiss/dsp-api/issues/3460)) ([265cb99](https://github.com/dasch-swiss/dsp-api/commit/265cb998a93a6ea465200c12e1eb27440458156b))

## [31.2.0](https://github.com/dasch-swiss/dsp-api/compare/v31.1.0...v31.2.0) (2025-01-08)


### Maintenances

* Minor dependency updates ([#3438](https://github.com/dasch-swiss/dsp-api/issues/3438)) ([d31a55f](https://github.com/dasch-swiss/dsp-api/commit/d31a55fc9d67052119879ad9807e2f0a9528fc0e))
* Remove unused user argument from reloading ontology cache command ([#3447](https://github.com/dasch-swiss/dsp-api/issues/3447)) ([54033bd](https://github.com/dasch-swiss/dsp-api/commit/54033bdbfe62fd95a208052335e63c0dcddc3889))
* Update copyright ([#3450](https://github.com/dasch-swiss/dsp-api/issues/3450)) ([23c3c6e](https://github.com/dasch-swiss/dsp-api/commit/23c3c6e7cc0b868e6bffbc9e0ab800f7b13506b1))


### Documentation

* Remove outdated statement on TEI in Standoff support ([#3452](https://github.com/dasch-swiss/dsp-api/issues/3452)) ([76f9077](https://github.com/dasch-swiss/dsp-api/commit/76f90770f214d48389bf8ba0faf7cc70aefbc16a))


### Enhancements

* Add StandoffFootnoteTag (DEV-4306, DEV-4491) ([#3443](https://github.com/dasch-swiss/dsp-api/issues/3443)) ([ed78393](https://github.com/dasch-swiss/dsp-api/commit/ed783934720bcf6e8a333e73a469551cbcbd3837))
* Remove license and copyright from Project (DEV-4479) ([#3445](https://github.com/dasch-swiss/dsp-api/issues/3445)) ([c87233b](https://github.com/dasch-swiss/dsp-api/commit/c87233b382035a34704cc4bb9c16f59601dbe525))
* Support JSON-LD ontology v2 change requests ([#3451](https://github.com/dasch-swiss/dsp-api/issues/3451)) ([a8b4bab](https://github.com/dasch-swiss/dsp-api/commit/a8b4bab882ba36809169c76ff83060032b53aa1c))


### Tests

* Migrate InputOntologyV2Spec to become a simple unit zio-test in the test source set ([#3449](https://github.com/dasch-swiss/dsp-api/issues/3449)) ([63aed0f](https://github.com/dasch-swiss/dsp-api/commit/63aed0f3b324bf0d43c8d772358ec3e06e8f22bd))

## [31.1.0](https://github.com/dasch-swiss/dsp-api/compare/v31.0.0...v31.1.0) (2024-12-16)


### Maintenances

* Patch dependency updates ([#3444](https://github.com/dasch-swiss/dsp-api/issues/3444)) ([a29e9dd](https://github.com/dasch-swiss/dsp-api/commit/a29e9dddfe2bb2f826146a069edd0cf5bda64d14))


### Enhancements

* Split license into licenseText and licenseUri (DEV-4398) ([#3436](https://github.com/dasch-swiss/dsp-api/issues/3436)) ([76d2db2](https://github.com/dasch-swiss/dsp-api/commit/76d2db25a75ffd43294e2d1d25e98f53f5d0e275))


### Bug Fixes

* Dummy filenames may not contain a file extension, remove it only if it exists (DEV-4227) ([#3442](https://github.com/dasch-swiss/dsp-api/issues/3442)) ([a6c8f2b](https://github.com/dasch-swiss/dsp-api/commit/a6c8f2bc3b78c556106e879d037f2a001306aae5))


### Tests

* Add test data to anything project ([#3441](https://github.com/dasch-swiss/dsp-api/issues/3441)) ([3660ae6](https://github.com/dasch-swiss/dsp-api/commit/3660ae63dca8809174c432605e21912e5143fe55))

## [31.0.0](https://github.com/dasch-swiss/dsp-api/compare/v30.22.0...v31.0.0) (2024-12-02)


### ⚠ BREAKING CHANGES

* Remove legacy Sipi upload mechanism (DEV-4260) ([#3414](https://github.com/dasch-swiss/dsp-api/issues/3414))

### Maintenances

* Dependency updates ([#3439](https://github.com/dasch-swiss/dsp-api/issues/3439)) ([43fe16a](https://github.com/dasch-swiss/dsp-api/commit/43fe16a2efea49f917d7c1d62e78edfe4f050a06))
* Patch dependency updates ([#3437](https://github.com/dasch-swiss/dsp-api/issues/3437)) ([40f37ed](https://github.com/dasch-swiss/dsp-api/commit/40f37ed0c47215879a89390ddba101e3bd64f97b))


### Enhancements

* Add license and copyright attribution fallback (DEV-4352) ([#3433](https://github.com/dasch-swiss/dsp-api/issues/3433)) ([0a726e9](https://github.com/dasch-swiss/dsp-api/commit/0a726e9a20540840c3c4138ebb810044f71fbcab))
* Remove legacy Sipi upload mechanism (DEV-4260) ([#3414](https://github.com/dasch-swiss/dsp-api/issues/3414)) ([b74a33c](https://github.com/dasch-swiss/dsp-api/commit/b74a33c5d368711250b7e3df3c323ef48acd1459))

## [30.22.0](https://github.com/dasch-swiss/dsp-api/compare/v30.21.0...v30.22.0) (2024-11-20)


### Maintenances

* Dependency updates ([#3427](https://github.com/dasch-swiss/dsp-api/issues/3427)) ([3330dbf](https://github.com/dasch-swiss/dsp-api/commit/3330dbffe45fcab5ec034f7e2a02c54c686ae0dc))
* Introduce ValueResource and merge RootResource with RootUriResource ([#3424](https://github.com/dasch-swiss/dsp-api/issues/3424)) ([d2b74f6](https://github.com/dasch-swiss/dsp-api/commit/d2b74f6cfa33ea59bfa6f56102cbaebd12a5b9f9))
* Patch dependency updates ([#3426](https://github.com/dasch-swiss/dsp-api/issues/3426)) ([69e24fa](https://github.com/dasch-swiss/dsp-api/commit/69e24fab8e96c55cac08e44002641afe6de6c633))
* Update scala-graph dependency to 2.0.2 ([#3432](https://github.com/dasch-swiss/dsp-api/issues/3432)) ([e1ba77a](https://github.com/dasch-swiss/dsp-api/commit/e1ba77aa14e96cf410e8dc1733827f9e0d628b7c))


### Documentation

* DOAP routes operate with external IRIs ([#3419](https://github.com/dasch-swiss/dsp-api/issues/3419)) ([0e45091](https://github.com/dasch-swiss/dsp-api/commit/0e4509171c10de2de2b2bc21f0f9dcf749418ac6))


### Enhancements

* Add copyright attribution and license to FileValues and expose on v2 api (DEV-4351) ([#3431](https://github.com/dasch-swiss/dsp-api/issues/3431)) ([f9dcd98](https://github.com/dasch-swiss/dsp-api/commit/f9dcd9868265c80b9030996a8c14a7ad74b96d65))
* Add license and copyright attribution to ontologies (DEV-4347) ([#3428](https://github.com/dasch-swiss/dsp-api/issues/3428)) ([2d62dcb](https://github.com/dasch-swiss/dsp-api/commit/2d62dcb6900cb2613b58e3412ead4644adf77524))
* Add license and copyright attribution to project (DEV-4347) ([#3429](https://github.com/dasch-swiss/dsp-api/issues/3429)) ([e51af72](https://github.com/dasch-swiss/dsp-api/commit/e51af723bf8cbeba37c529cd3e434a25f708f9f2))
* Allow external iris for property and resource class when updating doap (DEV-4341) ([#3425](https://github.com/dasch-swiss/dsp-api/issues/3425)) ([6ecc9ee](https://github.com/dasch-swiss/dsp-api/commit/6ecc9ee351e6b29ad857b29e47bd5563015ed501))
* Fully support json-ld for delete value and update, delete or erase resource  ([#3422](https://github.com/dasch-swiss/dsp-api/issues/3422)) ([e79a2f9](https://github.com/dasch-swiss/dsp-api/commit/e79a2f9e97c194fb9a1cc0d277284e527b22679f))
* Support json ld for create resource ([#3420](https://github.com/dasch-swiss/dsp-api/issues/3420)) ([419c74d](https://github.com/dasch-swiss/dsp-api/commit/419c74d5c3f6e7512a441e99f09c1a945c9257af))
* Support propert json-ld for update value endpoint (DEV-4325) ([#3418](https://github.com/dasch-swiss/dsp-api/issues/3418)) ([039dcb6](https://github.com/dasch-swiss/dsp-api/commit/039dcb655f37811b76b58a6a4bc9b28d47047686))


### Bug Fixes

* Verify property is present and allow ApiV2Complex iris for creating a DOAP ([#3416](https://github.com/dasch-swiss/dsp-api/issues/3416)) ([87efadd](https://github.com/dasch-swiss/dsp-api/commit/87efadd1aea93dd8f82eb108b2203a4d3bcf1460))

## [30.21.0](https://github.com/dasch-swiss/dsp-api/compare/v30.20.0...v30.21.0) (2024-11-07)


### Maintenances

* Dependency updates ([#3412](https://github.com/dasch-swiss/dsp-api/issues/3412)) ([2d9ec5b](https://github.com/dasch-swiss/dsp-api/commit/2d9ec5bd6540bc949d067e24bd9cdd7f3b47a257))
* Introduce PredicateInfoV2Builder & ReadPropertyInfoV2Builder and simplify api transformation rule ([#3385](https://github.com/dasch-swiss/dsp-api/issues/3385)) ([9bc08fa](https://github.com/dasch-swiss/dsp-api/commit/9bc08fa2452cb186e6808171155f35a10f9cb82e))
* Make precedence of daop for creating new Value/Resources obvious  ([#3380](https://github.com/dasch-swiss/dsp-api/issues/3380)) ([0b879af](https://github.com/dasch-swiss/dsp-api/commit/0b879afbf18b4cbed71ea8d6e2fb8ae0b8cd788d))
* Minor dependency updates ([#3390](https://github.com/dasch-swiss/dsp-api/issues/3390)) ([791a1d7](https://github.com/dasch-swiss/dsp-api/commit/791a1d7010a0a045b1f35679068f9827d04399dd))
* Patch dependency updates ([#3389](https://github.com/dasch-swiss/dsp-api/issues/3389)) ([97f85b2](https://github.com/dasch-swiss/dsp-api/commit/97f85b24e925ed07fce49d116c737dc9c882eac2))
* Remove `KnoraApiCreateValueModel` and move code to service which is directly assembling the `CreateValueV2` (DEV-4305)  ([#3413](https://github.com/dasch-swiss/dsp-api/issues/3413)) ([34be717](https://github.com/dasch-swiss/dsp-api/commit/34be7170fdb52f6b8bdc959da1e2a78c9cc9bff2))
* Remove user auth from ontology endpoints ignoring the user anyway (DEV-4292) ([#3408](https://github.com/dasch-swiss/dsp-api/issues/3408)) ([2071909](https://github.com/dasch-swiss/dsp-api/commit/2071909f82a712138961927c2a95f9c774a5e6e2))
* Start replacing Json-LD parsing with using an RDF model ([#3401](https://github.com/dasch-swiss/dsp-api/issues/3401)) ([79e7194](https://github.com/dasch-swiss/dsp-api/commit/79e719421958d465887d5b92aab3184afc2e8100))
* Update fuseki and app in docker-compose ([#3395](https://github.com/dasch-swiss/dsp-api/issues/3395)) ([c5b0c45](https://github.com/dasch-swiss/dsp-api/commit/c5b0c45073f041cd621c7682515ce591e6616529))


### Documentation

* Apply corporate design to repo-specific standalone docs ([#3415](https://github.com/dasch-swiss/dsp-api/issues/3415)) ([f398bf8](https://github.com/dasch-swiss/dsp-api/commit/f398bf841d59fc68081aa7c0f28b11f3d4f40184))
* Fix docs publish CI failing on main ([#3411](https://github.com/dasch-swiss/dsp-api/issues/3411)) ([263e6a4](https://github.com/dasch-swiss/dsp-api/commit/263e6a479082edb7ddc7756fb5d01b86b185f850))
* Publish API docs to github pages ([#3407](https://github.com/dasch-swiss/dsp-api/issues/3407)) ([4dd46c7](https://github.com/dasch-swiss/dsp-api/commit/4dd46c7c86389a67ac730ac3110077dc0b447bb2))


### Enhancements

* Allow uploading JSON text files (DEV-4222) ([#3386](https://github.com/dasch-swiss/dsp-api/issues/3386)) ([3a3c305](https://github.com/dasch-swiss/dsp-api/commit/3a3c305e30446963d2290489ef318e5ee5e828b7))
* Convert watermark to RGB workspace (DEV-3299) ([#3387](https://github.com/dasch-swiss/dsp-api/issues/3387)) ([0459c60](https://github.com/dasch-swiss/dsp-api/commit/0459c6022fd1ba5376dc34489413a60327304105))
* Disable rdfs inferencing in shacl validator and deactivate validateShapes as default (DEV-4261) ([#3396](https://github.com/dasch-swiss/dsp-api/issues/3396)) ([a281fd8](https://github.com/dasch-swiss/dsp-api/commit/a281fd85d0abc2072bdd5c59be2e55ff1820b31a))
* Enable rdfs inferencing in shacl validator (DEV-4220) ([#3388](https://github.com/dasch-swiss/dsp-api/issues/3388)) ([a248973](https://github.com/dasch-swiss/dsp-api/commit/a2489733f8807969425776239ee68bb7d549e248))
* Make create value endpoint fully support JSON-LD (DEV-4305) ([#3410](https://github.com/dasch-swiss/dsp-api/issues/3410)) ([cc42d41](https://github.com/dasch-swiss/dsp-api/commit/cc42d4141536bcb208bdd5503b108d6482856cd4))
* Raise the max content-lenght to 512 MB (DEV-4218) ([#3399](https://github.com/dasch-swiss/dsp-api/issues/3399)) ([2a2b322](https://github.com/dasch-swiss/dsp-api/commit/2a2b32202e772e627c0a22002e40485c00c29202))
* Remove DOAP configuration on SystemProject and KnownUser group (DEV-4138) ([#3383](https://github.com/dasch-swiss/dsp-api/issues/3383)) ([a9b45ad](https://github.com/dasch-swiss/dsp-api/commit/a9b45ad670873cb6f62c28f0647fbf0777bb076c))
* Watermark with alpha with the new Sipi release (DEV-3299) ([#3382](https://github.com/dasch-swiss/dsp-api/issues/3382)) ([c8f5a71](https://github.com/dasch-swiss/dsp-api/commit/c8f5a713f308dbd98d42ec389120d76a78f960b3))


### Bug Fixes

* Allow creation of unformatted TextValues with language tags (DEV-4234) ([#3394](https://github.com/dasch-swiss/dsp-api/issues/3394)) ([3b9a42e](https://github.com/dasch-swiss/dsp-api/commit/3b9a42eae3b809857c3d46eedd702e83e7568325))
* Attempt to optimize OntologyInferencer (DEV-4063) ([#3402](https://github.com/dasch-swiss/dsp-api/issues/3402)) ([5e0f976](https://github.com/dasch-swiss/dsp-api/commit/5e0f97609035dd68eea5e00674c21b40d23a88c1))
* Clarify error message when create file resources and asset is not available ([#3392](https://github.com/dasch-swiss/dsp-api/issues/3392)) ([fc86f5b](https://github.com/dasch-swiss/dsp-api/commit/fc86f5b19472988f332cc1be72d44ad944ec1dc6))
* Fix precedence of endpoints so that /v2/resources/info is routed to the ResourceInfoEndpointHandler ([#3409](https://github.com/dasch-swiss/dsp-api/issues/3409)) ([af0388e](https://github.com/dasch-swiss/dsp-api/commit/af0388ef0dd00b6b9264cdcf4d727b1f402b9aa1))
* Fix reset triplestore content endpoint (DEV-2380) ([#3391](https://github.com/dasch-swiss/dsp-api/issues/3391)) ([65197cd](https://github.com/dasch-swiss/dsp-api/commit/65197cde7d66138d2ab3cbfd1c810025edb63ce7))
* Take language into account when checking for duplicate TextValues (DEV-4264) ([#3397](https://github.com/dasch-swiss/dsp-api/issues/3397)) ([7eeb9a2](https://github.com/dasch-swiss/dsp-api/commit/7eeb9a2853aaf29e5f3c363f11b83930a43349c2))


### Tests

* Migrate JsonLDUtilSpec to zio-test and move to webapi.test ([#3400](https://github.com/dasch-swiss/dsp-api/issues/3400)) ([13a101d](https://github.com/dasch-swiss/dsp-api/commit/13a101d3cd3775da02854a687a5163da20b45d05))
* Use Authorization header instead of url parms in TestClientService ([#3398](https://github.com/dasch-swiss/dsp-api/issues/3398)) ([22d433e](https://github.com/dasch-swiss/dsp-api/commit/22d433ec3cd11ce290a9f1a87648cc9b8cb81250))

## [30.20.0](https://github.com/dasch-swiss/dsp-api/compare/v30.19.0...v30.20.0) (2024-10-04)


### Maintenances

* Dependency updates ([#3362](https://github.com/dasch-swiss/dsp-api/issues/3362)) ([2544029](https://github.com/dasch-swiss/dsp-api/commit/2544029bc69502ec0775190704b0860c00bf9355))
* Minor dependency updates ([#3361](https://github.com/dasch-swiss/dsp-api/issues/3361)) ([dc42704](https://github.com/dasch-swiss/dsp-api/commit/dc4270499f599f95be265aafde787ed1397a6850))
* Patch dependency updates ([#3360](https://github.com/dasch-swiss/dsp-api/issues/3360)) ([19c7533](https://github.com/dasch-swiss/dsp-api/commit/19c7533ece2aeb51f67f1f1338fed65796d15939))
* Patch dependency updates ([#3373](https://github.com/dasch-swiss/dsp-api/issues/3373)) ([1d1c395](https://github.com/dasch-swiss/dsp-api/commit/1d1c39546610f87e753ea9b6fdd94a12d3bf3264))
* Remove unused PermissionsMessages and related unused code ([#3377](https://github.com/dasch-swiss/dsp-api/issues/3377)) ([49b8259](https://github.com/dasch-swiss/dsp-api/commit/49b8259322932240b3cd00a1bb6032b80ec86cb2))
* Replace deprecated Client.request with equivalent Client.batched ([#3370](https://github.com/dasch-swiss/dsp-api/issues/3370)) ([07ca968](https://github.com/dasch-swiss/dsp-api/commit/07ca9684134db73f401e82419e930b2969f86f27))
* Replace ZioHelper.sequence with ZIO.foreach ([#3375](https://github.com/dasch-swiss/dsp-api/issues/3375)) ([da7db7f](https://github.com/dasch-swiss/dsp-api/commit/da7db7f7ac7af1e884843add16b921104207dfec))
* Simplify Value create code and use ProjectIri instead of String ([#3378](https://github.com/dasch-swiss/dsp-api/issues/3378)) ([382826f](https://github.com/dasch-swiss/dsp-api/commit/382826ff576ca92870500d659ad0c766b0bffb0b))


### Enhancements

* Add /shacl/validate endpoint (DEV-4149) ([#3371](https://github.com/dasch-swiss/dsp-api/issues/3371)) ([e9f592e](https://github.com/dasch-swiss/dsp-api/commit/e9f592ebaac55b31f77b38eb350fbcd6070babeb))
* Add shortcode query param for `GET /admin/lists` ([#3369](https://github.com/dasch-swiss/dsp-api/issues/3369)) ([56733d2](https://github.com/dasch-swiss/dsp-api/commit/56733d2e2f483eb2c88825a039c2a8db4e937942))
* Allow anyURI for fileValueHasExternalUrl (DEV-4108) ([#3367](https://github.com/dasch-swiss/dsp-api/issues/3367)) ([87c4381](https://github.com/dasch-swiss/dsp-api/commit/87c43812c87f6cd012b60f26a71d0523622d3765))
* Enable compaction after project erasure, with feature flag (DEV-4162) ([#3379](https://github.com/dasch-swiss/dsp-api/issues/3379)) ([4718cc8](https://github.com/dasch-swiss/dsp-api/commit/4718cc8e783a2b7d457aca54b6ce9c5a58a0483e))
* Refuse to accept IIIF urls from dasch.swiss host (DEV-4106) ([#3363](https://github.com/dasch-swiss/dsp-api/issues/3363)) ([814b7ca](https://github.com/dasch-swiss/dsp-api/commit/814b7ca791fe06f4f75ff1d75e9799e4fc134e58))
* Support `stillImageFileValueHasExternalUrl` for create and update, deprecate `fileValueHasExternalUrl` (DEV-4073) ([#3366](https://github.com/dasch-swiss/dsp-api/issues/3366)) ([ebc3eb8](https://github.com/dasch-swiss/dsp-api/commit/ebc3eb8fbd50d84a8bca7afb7db384710273b8b9))


### Bug Fixes

* Fix deadlock when streaming out the shacl validation report ([#3372](https://github.com/dasch-swiss/dsp-api/issues/3372)) ([88b278e](https://github.com/dasch-swiss/dsp-api/commit/88b278ebf96a98ddeec5e084745cf31216244368))


### Tests

* Fix testcontainer startup ([#3368](https://github.com/dasch-swiss/dsp-api/issues/3368)) ([1925752](https://github.com/dasch-swiss/dsp-api/commit/1925752b4a142d9ad0b6a5e6ca977a8fb3933f29))

## [30.19.0](https://github.com/dasch-swiss/dsp-api/compare/v30.18.4...v30.19.0) (2024-09-12)


### Maintenances

* Dependency updates ([#3350](https://github.com/dasch-swiss/dsp-api/issues/3350)) ([dfe2ed0](https://github.com/dasch-swiss/dsp-api/commit/dfe2ed08bfcfe2caa4fe5cd48e5d8d7c4f4a4192))
* Improve Release Please prefixes and CHANGELOG sections ([#3353](https://github.com/dasch-swiss/dsp-api/issues/3353)) ([4db76aa](https://github.com/dasch-swiss/dsp-api/commit/4db76aa56ad0ebf62f2e24dabaadf255e4387893))
* Minor dependency updates ([#3349](https://github.com/dasch-swiss/dsp-api/issues/3349)) ([7b25174](https://github.com/dasch-swiss/dsp-api/commit/7b25174b090024b6f656fde1caa991017b4be104))
* Patch dependency updates ([#3348](https://github.com/dasch-swiss/dsp-api/issues/3348)) ([60c6959](https://github.com/dasch-swiss/dsp-api/commit/60c6959606831e8e8e97aa8dc83b1e969e404e61))
* Remove unused imports from TWIRL templates and silence false positives ([#3351](https://github.com/dasch-swiss/dsp-api/issues/3351)) ([34f6ce8](https://github.com/dasch-swiss/dsp-api/commit/34f6ce851dac97ca5ef1f942d79d14a3e3f8aa68))
* Replace `appActor ! CreateResourceRequestV2` with method call on responder ([#3356](https://github.com/dasch-swiss/dsp-api/issues/3356)) ([3ba1d84](https://github.com/dasch-swiss/dsp-api/commit/3ba1d8423b8a246c5e6c02fe2ab809907b6066db))
* Update apache-jena-fuseki to 5.1.0 ([#3343](https://github.com/dasch-swiss/dsp-api/issues/3343)) ([12d5250](https://github.com/dasch-swiss/dsp-api/commit/12d525065ff5eeeaadccbe9226979969952f159d))
* Update APP version in local dev setup ([#3352](https://github.com/dasch-swiss/dsp-api/issues/3352)) ([04427f5](https://github.com/dasch-swiss/dsp-api/commit/04427f56cc30c004bbb9b49956902b6381ec5fd1))


### Enhancements

* Add text value type when creating resources (DEV-3721) ([#3327](https://github.com/dasch-swiss/dsp-api/issues/3327)) ([008fa98](https://github.com/dasch-swiss/dsp-api/commit/008fa9822297eb1514c775afd7970cc2495e9497))
* Provide DSP_API_URL to ingest in docker-compose.yml (DEV-3832) ([#3359](https://github.com/dasch-swiss/dsp-api/issues/3359)) ([e1d7fee](https://github.com/dasch-swiss/dsp-api/commit/e1d7fee6469902c5f862c7c0a4271702e0bb4ff9))


### Bug Fixes

* Create link *Value property if it is not present on current class (DEV-4025) ([#3345](https://github.com/dasch-swiss/dsp-api/issues/3345)) ([61e65b8](https://github.com/dasch-swiss/dsp-api/commit/61e65b8328f8586d4b8c9e633824b5dc986b64dc))
* During resource creation verify required cardinalities based on the provided values (DEV-4017) ([#3347](https://github.com/dasch-swiss/dsp-api/issues/3347)) ([eacf14c](https://github.com/dasch-swiss/dsp-api/commit/eacf14cf7b35eed455dc21f8aa940f203468c2cd))
* During resource creation verify required cardinalities based on the provided values (DEV-4017) ([#3347](https://github.com/dasch-swiss/dsp-api/issues/3347))" ([#3355](https://github.com/dasch-swiss/dsp-api/issues/3355)) ([04a6203](https://github.com/dasch-swiss/dsp-api/commit/04a620371395a5f2ece8b21d2dd999a35c84b754))


### Tests

* Add test checking (link) properties for subclasses are created correctly (DEV-4025) ([#3358](https://github.com/dasch-swiss/dsp-api/issues/3358)) ([270b99e](https://github.com/dasch-swiss/dsp-api/commit/270b99e528876547f2505436ef92b898495825a3))
* Add test for providing an empty list as values for a required property (DEV-4017) ([#3357](https://github.com/dasch-swiss/dsp-api/issues/3357)) ([e95ffb2](https://github.com/dasch-swiss/dsp-api/commit/e95ffb22450a8e500f2db6a106582b3318e3f12c))
* Remove CreatePropertyRequestV2 from OntologyResponderSpecV2 ([#3354](https://github.com/dasch-swiss/dsp-api/issues/3354)) ([2743cce](https://github.com/dasch-swiss/dsp-api/commit/2743ccedbcf02de3c103917f49c603de5ee8eaaf))

## [30.18.4](https://github.com/dasch-swiss/dsp-api/compare/v30.18.3...v30.18.4) (2024-08-27)


### Maintenance

* Change default DOAPs according to the defined requirements (DEV-4042) ([#3341](https://github.com/dasch-swiss/dsp-api/issues/3341)) ([0adfeee](https://github.com/dasch-swiss/dsp-api/commit/0adfeee89f8b27bc341aa7b89235b4048870d93b))
* Dependency updates ([#3337](https://github.com/dasch-swiss/dsp-api/issues/3337)) ([fe6dae1](https://github.com/dasch-swiss/dsp-api/commit/fe6dae16ce7b7197f2b100edb7d2e91872c818a4))
* Minor dependency updates ([#3336](https://github.com/dasch-swiss/dsp-api/issues/3336)) ([396baa8](https://github.com/dasch-swiss/dsp-api/commit/396baa8066c40cbb4399e0c7d82a9c4eac7e82b6))
* Patch dependency updates ([#3335](https://github.com/dasch-swiss/dsp-api/issues/3335)) ([b40c44d](https://github.com/dasch-swiss/dsp-api/commit/b40c44dc20eab0692833c0032b78bdd1848e96c9))
* Update dsp-api docker base image to Ubuntu 24.04 LTS (DEV-3956) ([#3333](https://github.com/dasch-swiss/dsp-api/issues/3333)) ([8f7172d](https://github.com/dasch-swiss/dsp-api/commit/8f7172df73df16896a2df82ca13ad98f3b6a45f9))


### Bug Fixes

* Do not log on error level when invalid credentials are provided (DEV-3975) ([#3340](https://github.com/dasch-swiss/dsp-api/issues/3340)) ([c7e9451](https://github.com/dasch-swiss/dsp-api/commit/c7e9451e6d5c7b24ef0972e7f73c5bd6124f176a))
* Fix escaping issues in labels, add fuzz testing to make sure (DEV-3976) ([#3339](https://github.com/dasch-swiss/dsp-api/issues/3339)) ([ae8f44a](https://github.com/dasch-swiss/dsp-api/commit/ae8f44afc34081550110f6fe8867a295c2bbe3d2))
* Respond with internal error instead of bad credentials when triplestore is down during authentication (DEV-4019) ([#3342](https://github.com/dasch-swiss/dsp-api/issues/3342)) ([cb3f69a](https://github.com/dasch-swiss/dsp-api/commit/cb3f69adeb07ab26a352bec346cc4f8b7db291f5))

## [30.18.3](https://github.com/dasch-swiss/dsp-api/compare/v30.18.2...v30.18.3) (2024-08-08)


### Maintenance

* Bump Sipi to v3.13.0 ([#3334](https://github.com/dasch-swiss/dsp-api/issues/3334)) ([58a91ce](https://github.com/dasch-swiss/dsp-api/commit/58a91cecc32b0fba031530bb87cfd1a763bf21f3))
* Minor dependency updates ([#3331](https://github.com/dasch-swiss/dsp-api/issues/3331)) ([6d3a53f](https://github.com/dasch-swiss/dsp-api/commit/6d3a53fdd3eaf78abaf87d2952b576be0fabd977))
* Patch dependency updates ([#3330](https://github.com/dasch-swiss/dsp-api/issues/3330)) ([894af57](https://github.com/dasch-swiss/dsp-api/commit/894af57ae47c7da863b1bc9db20c72650895529c))

## [30.18.2](https://github.com/dasch-swiss/dsp-api/compare/v30.18.1...v30.18.2) (2024-07-29)


### Maintenance

* Add just target for starting stack without API ([#3325](https://github.com/dasch-swiss/dsp-api/issues/3325)) ([4708dcc](https://github.com/dasch-swiss/dsp-api/commit/4708dccc1cf50e26f6e7e5c0e2f21612bb364e36))
* Build queries with query builder ([#3276](https://github.com/dasch-swiss/dsp-api/issues/3276)) ([56846ff](https://github.com/dasch-swiss/dsp-api/commit/56846ff11803294ef8c488634b0a1d52e803ab0b))
* Make json ld comparison robust to json formatting changes ([#3320](https://github.com/dasch-swiss/dsp-api/issues/3320)) ([e1280d5](https://github.com/dasch-swiss/dsp-api/commit/e1280d5ddafd8c4d201ce2dc493b85d729062b06))
* Merge Vocabularies ([#3326](https://github.com/dasch-swiss/dsp-api/issues/3326)) ([7030ca1](https://github.com/dasch-swiss/dsp-api/commit/7030ca144492201bca65d9071a0c80a89272b077))
* Update Sipi (DEV-3474) ([#3328](https://github.com/dasch-swiss/dsp-api/issues/3328)) ([106c8ea](https://github.com/dasch-swiss/dsp-api/commit/106c8ea588db274b9b585026f3fcca06866a621e))


### Bug Fixes

* Decimals without decimal point lead to inconsistent data (DEV-3927) ([#3329](https://github.com/dasch-swiss/dsp-api/issues/3329)) ([3eb5973](https://github.com/dasch-swiss/dsp-api/commit/3eb59735c79166e18c5b84a439dd6c698c43ed3a))
* Prevent creating classes/properties without proper label/comment and language (DEV-3878) ([#3324](https://github.com/dasch-swiss/dsp-api/issues/3324)) ([e5fffb0](https://github.com/dasch-swiss/dsp-api/commit/e5fffb0cca6fdcef1d60fa144a7e25a8754b9805))

## [30.18.1](https://github.com/dasch-swiss/dsp-api/compare/v30.18.0...v30.18.1) (2024-07-15)


### Bug Fixes

* Do not fail when updating class with external ontologies (DEV-3879) ([#3321](https://github.com/dasch-swiss/dsp-api/issues/3321)) ([752a7fe](https://github.com/dasch-swiss/dsp-api/commit/752a7fef337dd612907109b854fb84eb483229d9))

## [30.18.0](https://github.com/dasch-swiss/dsp-api/compare/v30.17.1...v30.18.0) (2024-07-15)


### Maintenance

* Add e2e test for v2 lists endpoints ([#3315](https://github.com/dasch-swiss/dsp-api/issues/3315)) ([17d7441](https://github.com/dasch-swiss/dsp-api/commit/17d74416be7e58cfc488b18e57088a5dc7760243))
* Add sqlite to localdev setup ([#3304](https://github.com/dasch-swiss/dsp-api/issues/3304)) ([e5650a7](https://github.com/dasch-swiss/dsp-api/commit/e5650a7fc4429dd05160b9c4f4b71d787b0a96c6))
* Dependency updates ([#3319](https://github.com/dasch-swiss/dsp-api/issues/3319)) ([44eee9b](https://github.com/dasch-swiss/dsp-api/commit/44eee9b024f39e469fde08b2fedb177211a79bc4))
* Determine the year automatically for copyright headers ([#3316](https://github.com/dasch-swiss/dsp-api/issues/3316)) ([e25456c](https://github.com/dasch-swiss/dsp-api/commit/e25456c7129c603284e5899d94cfbd0f1994d4c8))
* Major dependency updates ([#3300](https://github.com/dasch-swiss/dsp-api/issues/3300)) ([63b202d](https://github.com/dasch-swiss/dsp-api/commit/63b202db319776e02caf16c7cd93372b632ea73f))
* Migrate ListRouteV2 to tapir (DEV-3852) ([#3307](https://github.com/dasch-swiss/dsp-api/issues/3307)) ([9b3d6c7](https://github.com/dasch-swiss/dsp-api/commit/9b3d6c738a34f0b6f2753591acc629ac15133fd2))
* Migrate to  `AuthenticationRouteV2` tapir ([#3310](https://github.com/dasch-swiss/dsp-api/issues/3310)) ([c62f460](https://github.com/dasch-swiss/dsp-api/commit/c62f46046eff01d90ed268d304bd7d5658a535d1))
* Minor dependency updates ([#3299](https://github.com/dasch-swiss/dsp-api/issues/3299)) ([34afc96](https://github.com/dasch-swiss/dsp-api/commit/34afc96633fcc5e19d9ef4cc14c0f6c7eb909b5e))
* Minor dependency updates ([#3318](https://github.com/dasch-swiss/dsp-api/issues/3318)) ([1d5fd19](https://github.com/dasch-swiss/dsp-api/commit/1d5fd1991ea675e8c36c190fc40054c94f25e4cc))
* Patch dependency updates ([#3298](https://github.com/dasch-swiss/dsp-api/issues/3298)) ([ae22613](https://github.com/dasch-swiss/dsp-api/commit/ae226132bbc0a0e61fe67e09b31cbcad8348e8ee))
* Patch dependency updates ([#3317](https://github.com/dasch-swiss/dsp-api/issues/3317)) ([26dba9a](https://github.com/dasch-swiss/dsp-api/commit/26dba9a3815696d5754b6e80846283651da11778))
* Small refactoring ([#3311](https://github.com/dasch-swiss/dsp-api/issues/3311)) ([6822d16](https://github.com/dasch-swiss/dsp-api/commit/6822d16090fd6456f6ab68e1f6f1ac519f8c7f3a))


### Documentation

* Update documentation ([#3308](https://github.com/dasch-swiss/dsp-api/issues/3308)) ([d2f2120](https://github.com/dasch-swiss/dsp-api/commit/d2f2120394249789ee5e8144ba2ed9d69353eed3))


### Enhancements

* Add feature flag to disable lastModificationDate check (DEV-3870) ([#3313](https://github.com/dasch-swiss/dsp-api/issues/3313)) ([9c1a2c5](https://github.com/dasch-swiss/dsp-api/commit/9c1a2c5ee3e551e0e09220ddc2f152e832124834))


### Bug Fixes

* Add missing /v2/[lists|node]/:listIri to ApiRoutes ([#3314](https://github.com/dasch-swiss/dsp-api/issues/3314)) ([da1d61d](https://github.com/dasch-swiss/dsp-api/commit/da1d61d78ed87936d491424bbd9af69860aaad0e))
* Do not ignore the cardinality check result when updating the cardinalties (DEV-3841) ([#3306](https://github.com/dasch-swiss/dsp-api/issues/3306)) ([1f0d221](https://github.com/dasch-swiss/dsp-api/commit/1f0d221d803597c634d2d9901ad0dd6aff37f413))
* Fix query tracking tags (== is faulty), set previous bucket sizes (DEV-3776) ([#3305](https://github.com/dasch-swiss/dsp-api/issues/3305)) ([04b2a05](https://github.com/dasch-swiss/dsp-api/commit/04b2a055a6016023622cadbab378658263331f35))

## [30.17.1](https://github.com/dasch-swiss/dsp-api/compare/v30.17.0...v30.17.1) (2024-07-01)


### Bug Fixes

* The GroupIri should allow "knora-admin:" prefixed iris and expand it ([#3301](https://github.com/dasch-swiss/dsp-api/issues/3301)) ([9a91759](https://github.com/dasch-swiss/dsp-api/commit/9a917592c7e1655d8cca642e1df26e5bc14c0fe2))

## [30.17.0](https://github.com/dasch-swiss/dsp-api/compare/v30.16.2...v30.17.0) (2024-06-28)


### Maintenance

* Add IRI to error message when a Group IRI is invalid. ([#3296](https://github.com/dasch-swiss/dsp-api/issues/3296)) ([923a7b0](https://github.com/dasch-swiss/dsp-api/commit/923a7b01e035b791d4f37baa5e348d3510ffc588))


### Enhancements

* Add 'keepAssets' query param to erase project endpoint ([#3294](https://github.com/dasch-swiss/dsp-api/issues/3294)) ([23292ff](https://github.com/dasch-swiss/dsp-api/commit/23292ffb9d41cf500396abb466552ea5dd57fdc8))


### Bug Fixes

* Smaller granularity for Grafana fuseki durations (DEV-3776) ([#3297](https://github.com/dasch-swiss/dsp-api/issues/3297)) ([a53fe34](https://github.com/dasch-swiss/dsp-api/commit/a53fe34c2cc605f34b9361cb8c95ca1d68906eff))

## [30.16.2](https://github.com/dasch-swiss/dsp-api/compare/v30.16.1...v30.16.2) (2024-06-24)


### Bug Fixes

* Allow shorter usernames (DEV-3797) ([#3292](https://github.com/dasch-swiss/dsp-api/issues/3292)) ([6f31133](https://github.com/dasch-swiss/dsp-api/commit/6f31133cde317687c1fbfced9a90623033decf45))

## [30.16.1](https://github.com/dasch-swiss/dsp-api/compare/v30.16.0...v30.16.1) (2024-06-24)


### Maintenance

* Add integration tests for erasing a project (DEV-3681) ([#3283](https://github.com/dasch-swiss/dsp-api/issues/3283)) ([44e592f](https://github.com/dasch-swiss/dsp-api/commit/44e592f3613b89bbf75ccc79070572df3e891631))
* Add integration tests for project erasure (DEV-3681) ([#3289](https://github.com/dasch-swiss/dsp-api/issues/3289)) ([bc07d66](https://github.com/dasch-swiss/dsp-api/commit/bc07d66649a9099e80810e49b6d2973bfa9742f7))
* Fix/Align error messages in KnoraUserService ([#3278](https://github.com/dasch-swiss/dsp-api/issues/3278)) ([645aabc](https://github.com/dasch-swiss/dsp-api/commit/645aabcd9e51ec05048763c8f74f2a3a93dd02df))
* Introduce model for SliceModules ([#3288](https://github.com/dasch-swiss/dsp-api/issues/3288)) ([2687412](https://github.com/dasch-swiss/dsp-api/commit/268741222f252abee4e094d3931bd7a0f4aed308))
* Major dependency updates ([#3286](https://github.com/dasch-swiss/dsp-api/issues/3286)) ([f15eb4e](https://github.com/dasch-swiss/dsp-api/commit/f15eb4e6a96752879682800de63d5e4d2b955be2))
* Minor dependency updates ([#3285](https://github.com/dasch-swiss/dsp-api/issues/3285)) ([844bfa0](https://github.com/dasch-swiss/dsp-api/commit/844bfa0bdb4adbbc70ffe0337202d4d8395d6155))
* Patch dependency updates ([#3284](https://github.com/dasch-swiss/dsp-api/issues/3284)) ([1ed1506](https://github.com/dasch-swiss/dsp-api/commit/1ed1506893b721f44c76f1fc316cb4e3767d9768))
* Replace reused datastructures with specific ones for createNewResource.scala.txt template ([#3277](https://github.com/dasch-swiss/dsp-api/issues/3277)) ([43b342e](https://github.com/dasch-swiss/dsp-api/commit/43b342e6642bc5985e5df87084fe5b27e8865ea2))
* Update apache-jena-fuseki to 5.0.0-3 ([#3282](https://github.com/dasch-swiss/dsp-api/issues/3282)) ([8b74e1a](https://github.com/dasch-swiss/dsp-api/commit/8b74e1a984352896f427e9117950abb958db87e0))
* Update dsp-app to v11.11.0 ([#3279](https://github.com/dasch-swiss/dsp-api/issues/3279)) ([d1fe63a](https://github.com/dasch-swiss/dsp-api/commit/d1fe63a7b92cc3912fe82b16dc72e4a66b8c04e6))


### Bug Fixes

* Add prefix handling to admin permission repo ([#3290](https://github.com/dasch-swiss/dsp-api/issues/3290)) ([88e6b72](https://github.com/dasch-swiss/dsp-api/commit/88e6b7295d9db579d5df5c55e20bd2565e500dd7))
* Allow for longer user IRIs (DEV-3759) ([#3291](https://github.com/dasch-swiss/dsp-api/issues/3291)) ([b2ef441](https://github.com/dasch-swiss/dsp-api/commit/b2ef44183f77aa05d9c854459a1248a90a3b2745))

## [30.16.0](https://github.com/dasch-swiss/dsp-api/compare/v30.15.0...v30.16.0) (2024-06-14)


### Maintenance

* Add missing labels and comment to relatesToValue ([#3273](https://github.com/dasch-swiss/dsp-api/issues/3273)) ([02debbc](https://github.com/dasch-swiss/dsp-api/commit/02debbced8cc92c48132eaec600b86bed5c7920a))
* Add ontology constants for text value types ([#3266](https://github.com/dasch-swiss/dsp-api/issues/3266)) ([854a6c8](https://github.com/dasch-swiss/dsp-api/commit/854a6c893c7e004ad601b1f3900105f7ba0681c5))
* Create resources repo ([#3269](https://github.com/dasch-swiss/dsp-api/issues/3269)) ([351b3e0](https://github.com/dasch-swiss/dsp-api/commit/351b3e00d1bac6636ff3a8cf9f5897562a1ea135))
* Dependency updates ([#3263](https://github.com/dasch-swiss/dsp-api/issues/3263)) ([1cdf380](https://github.com/dasch-swiss/dsp-api/commit/1cdf380688fa271bc242e128afa9f2f8742320ed))
* Introduce InfrastructureModule ([#3274](https://github.com/dasch-swiss/dsp-api/issues/3274)) ([2a35586](https://github.com/dasch-swiss/dsp-api/commit/2a355861802ce4b7c866566f18814777a84bd5fd))
* Minor dependency updates ([#3262](https://github.com/dasch-swiss/dsp-api/issues/3262)) ([6c39954](https://github.com/dasch-swiss/dsp-api/commit/6c39954f3ee1d1171720bc33bfdfae62d9ba158b))
* Move JwtService to infrastructure package and remove project service dependency from it ([#3275](https://github.com/dasch-swiss/dsp-api/issues/3275)) ([0484780](https://github.com/dasch-swiss/dsp-api/commit/048478037c7f7f67015780ffb47255720345c79a))
* Patch dependency updates ([#3261](https://github.com/dasch-swiss/dsp-api/issues/3261)) ([d7fe791](https://github.com/dasch-swiss/dsp-api/commit/d7fe791fd7451df8387652bf0475cbd60585dab7))
* Remove LOCAL_HOME from docker compose ([#3264](https://github.com/dasch-swiss/dsp-api/issues/3264)) ([b9b5760](https://github.com/dasch-swiss/dsp-api/commit/b9b5760af3aa82ca26b3f63b7ad3dde5193f445a))
* Remove MessageRelay from Value Responder ([#3268](https://github.com/dasch-swiss/dsp-api/issues/3268)) ([11e38a8](https://github.com/dasch-swiss/dsp-api/commit/11e38a8b8f962ebb993f53647f7c2d0196591945))
* Remove nested template calls ([#3271](https://github.com/dasch-swiss/dsp-api/issues/3271)) ([affee1f](https://github.com/dasch-swiss/dsp-api/commit/affee1fc660ca426f035f139b4060b6fcb6bfe84))
* Remove Spray Json from files refactored during DEV-1627 ([#3259](https://github.com/dasch-swiss/dsp-api/issues/3259)) ([08c4633](https://github.com/dasch-swiss/dsp-api/commit/08c4633e5d27f733f6fdb3f3072a43bd76111a05))
* Separate ontology helpers accessing cache and triplestore ([#3270](https://github.com/dasch-swiss/dsp-api/issues/3270)) ([f2edd6f](https://github.com/dasch-swiss/dsp-api/commit/f2edd6f829200beb29f2b2503bd0c137d93e9a7d))


### Enhancements

* Add endpoint to erase projects (DEV-3681) ([#3272](https://github.com/dasch-swiss/dsp-api/issues/3272)) ([488788a](https://github.com/dasch-swiss/dsp-api/commit/488788a57c6c572aa76388016b0c3ff13bf1ef6b))
* Compaction endpoint, guarded (DEV-3703) ([#3265](https://github.com/dasch-swiss/dsp-api/issues/3265)) ([d5576b5](https://github.com/dasch-swiss/dsp-api/commit/d5576b51868345554aa1f20da972f18848bbc626))

## [30.15.0](https://github.com/dasch-swiss/dsp-api/compare/v30.14.0...v30.15.0) (2024-05-29)


### Maintenance

* Introduce OntologyService and refactor resource creation ([#3255](https://github.com/dasch-swiss/dsp-api/issues/3255)) ([21b82bf](https://github.com/dasch-swiss/dsp-api/commit/21b82bf629f786565ab70f4325f0c5152a9da79e))
* Move actor message constructor exceptions, remove the message ([#3249](https://github.com/dasch-swiss/dsp-api/issues/3249)) ([5f840c0](https://github.com/dasch-swiss/dsp-api/commit/5f840c0006cbf7891b2931ba83dd7e3fc5b75125))
* Remove repo upgrade test and unused scripts and data ([#3253](https://github.com/dasch-swiss/dsp-api/issues/3253)) ([d7d7db7](https://github.com/dasch-swiss/dsp-api/commit/d7d7db77801c80556b7646be59aa5ba6a1cfcc5c))
* SipiServiceLive: Sttp instead of Apache HTTP (DEV-1627) ([#3257](https://github.com/dasch-swiss/dsp-api/issues/3257)) ([211caa2](https://github.com/dasch-swiss/dsp-api/commit/211caa27a9bd66fcd3c58091fea39859d9bf428e))
* TestClientService: STTP instead of Apache HTTP (DEV-1627) ([#3256](https://github.com/dasch-swiss/dsp-api/issues/3256)) ([ecb6f8e](https://github.com/dasch-swiss/dsp-api/commit/ecb6f8e582cf2743a6bfdc021e89dd9657bc6049))
* TriplestoreServiceLive: use Sttp with ZIO instead of Apache HTTP (DEV-1627) ([#3251](https://github.com/dasch-swiss/dsp-api/issues/3251)) ([0488add](https://github.com/dasch-swiss/dsp-api/commit/0488add9f2538322f055c0717b258af6620c2fe3))


### Documentation

* Render OpenAPI content into md document, remove generated ymls from git (DEV-3443) ([#3254](https://github.com/dasch-swiss/dsp-api/issues/3254)) ([7f7c0b6](https://github.com/dasch-swiss/dsp-api/commit/7f7c0b6fb051961f393a82f36dace19e8022d186))


### Enhancements

* Add model to knora-base to allow for explicitly stating text value types in ontology and data ([#3252](https://github.com/dasch-swiss/dsp-api/issues/3252)) ([95cda7a](https://github.com/dasch-swiss/dsp-api/commit/95cda7a1272ff3af65f0a26243ea73ceb780c55a))
* **sipi:** Allow read all images for users with write:project:XXXX scope (DEV-2628) ([#3250](https://github.com/dasch-swiss/dsp-api/issues/3250)) ([9489ecd](https://github.com/dasch-swiss/dsp-api/commit/9489ecd64b77563533e7279a4eccc5a8825d932d))


### Bug Fixes

* Fix comment on list values (DEV-3647) ([#3247](https://github.com/dasch-swiss/dsp-api/issues/3247)) ([cb933b7](https://github.com/dasch-swiss/dsp-api/commit/cb933b750cd393ff91e151371fb00bf3321b7c5b))

## [30.14.0](https://github.com/dasch-swiss/dsp-api/compare/v30.13.0...v30.14.0) (2024-05-15)


### Maintenance

* Dependency updates ([#3246](https://github.com/dasch-swiss/dsp-api/issues/3246)) ([070e653](https://github.com/dasch-swiss/dsp-api/commit/070e653acaf2b7102e565977eb41bac88b015d43))
* Fix apache-jena-fuseki update ([#3234](https://github.com/dasch-swiss/dsp-api/issues/3234)) ([c8b1628](https://github.com/dasch-swiss/dsp-api/commit/c8b16284d6764970b37bacc903d42871f3eb3d3d))
* Introduce accessors for SPARQL SELECT results ([#3238](https://github.com/dasch-swiss/dsp-api/issues/3238)) ([fafe48a](https://github.com/dasch-swiss/dsp-api/commit/fafe48a7769a4521644e194dd552e0a1ed36dced))
* Introduce SparqlTimeOut, preparation to allow different timeouts for maintenance queries ([#3239](https://github.com/dasch-swiss/dsp-api/issues/3239)) ([bee3b08](https://github.com/dasch-swiss/dsp-api/commit/bee3b08bc54f6a40138df18e4861c27f3d65205d))
* KnoraSipiIntegrationV2ITSpec simplifications (DEV-3504) ([#3235](https://github.com/dasch-swiss/dsp-api/issues/3235)) ([1d33541](https://github.com/dasch-swiss/dsp-api/commit/1d335419630260dcd1477fd7b0a1d283d9bd78da))
* Minor dependency updates ([#3245](https://github.com/dasch-swiss/dsp-api/issues/3245)) ([2bacf50](https://github.com/dasch-swiss/dsp-api/commit/2bacf50564694f63d83be76d8ff7aef7f32f8d72))
* Patch dependency updates ([#3244](https://github.com/dasch-swiss/dsp-api/issues/3244)) ([7424aa9](https://github.com/dasch-swiss/dsp-api/commit/7424aa971c15dd4c5ab6f3eb52b0169a8388d2dc))
* Port to Scala 3 (DEV-3543) ([#3231](https://github.com/dasch-swiss/dsp-api/issues/3231)) ([82dc1c8](https://github.com/dasch-swiss/dsp-api/commit/82dc1c8f7c569ac002088f332020ce79de963f10))
* Remove .env file requirement from setup ([#3240](https://github.com/dasch-swiss/dsp-api/issues/3240)) ([171719b](https://github.com/dasch-swiss/dsp-api/commit/171719b1cd9cbcf1254d27cfda934e28ec5de11c))
* Remove MessageRelay from ResourceUtilV2 ([#3243](https://github.com/dasch-swiss/dsp-api/issues/3243)) ([698b07a](https://github.com/dasch-swiss/dsp-api/commit/698b07ae772a6e5ab82c6ce2527ecc46d7139946))
* Set scalafix Scala 3 target dialect (DEV-3543) ([#3236](https://github.com/dasch-swiss/dsp-api/issues/3236)) ([1dcf47b](https://github.com/dasch-swiss/dsp-api/commit/1dcf47b73d2e88403907e1b47faf6fe20d7650f9))
* Simplify shift code ([#3230](https://github.com/dasch-swiss/dsp-api/issues/3230)) ([a9f0840](https://github.com/dasch-swiss/dsp-api/commit/a9f084080438f7f9cad8be7e1971de9589d3892e))
* Split list handlers and rest service ([#3242](https://github.com/dasch-swiss/dsp-api/issues/3242)) ([a190544](https://github.com/dasch-swiss/dsp-api/commit/a19054477b995dcf0114a5e5988d307ed1665644))
* Update dsp-app to v11.9.1 ([#3232](https://github.com/dasch-swiss/dsp-api/issues/3232)) ([ae2e7dd](https://github.com/dasch-swiss/dsp-api/commit/ae2e7dde25b6a2c91306830411eb28fc48eb6bd9))


### Documentation

* Improve documentation on segments ([#3241](https://github.com/dasch-swiss/dsp-api/issues/3241)) ([82534ab](https://github.com/dasch-swiss/dsp-api/commit/82534abc5a860bf6ba3a2b11e2d7480e84e66185))


### Enhancements

* X-Asset-Ingested: skip Sipi temp move for updates (DEV-3504) ([#3219](https://github.com/dasch-swiss/dsp-api/issues/3219)) ([8cf4e9d](https://github.com/dasch-swiss/dsp-api/commit/8cf4e9dc5c93261179c1e6fa927448e84899a67f))


### Bug Fixes

* Improve labels in ontology for display in App (DEV-3535) ([#3208](https://github.com/dasch-swiss/dsp-api/issues/3208)) ([dbb166b](https://github.com/dasch-swiss/dsp-api/commit/dbb166b8239d90430c70a4b60c30e0249d6b1def))

## [30.13.0](https://github.com/dasch-swiss/dsp-api/compare/v30.12.0...v30.13.0) (2024-05-02)


### Maintenance

* Add caching to KnoraGroupRepo (DEV-3311) ([#3204](https://github.com/dasch-swiss/dsp-api/issues/3204)) ([57a3a06](https://github.com/dasch-swiss/dsp-api/commit/57a3a06427cfa9f0b36b06af6fac04fa1fbce89c))
* Dependency updates ([#3225](https://github.com/dasch-swiss/dsp-api/issues/3225)) ([e3e0d75](https://github.com/dasch-swiss/dsp-api/commit/e3e0d75af9f0c16239a45856ee84aaee194e69fb))
* Minor dependency updates ([#3224](https://github.com/dasch-swiss/dsp-api/issues/3224)) ([03db054](https://github.com/dasch-swiss/dsp-api/commit/03db0545cd584809bb3f22d41fe3eee3a6fa99da))
* Move caching into KnoraUser and KnoraProjectRepo and update ehcache to v3 ([#3201](https://github.com/dasch-swiss/dsp-api/issues/3201)) ([91a8ff2](https://github.com/dasch-swiss/dsp-api/commit/91a8ff2d03cc8726d6b85be783de3e3a3609607d))
* Move components to AdminModule ([#3227](https://github.com/dasch-swiss/dsp-api/issues/3227)) ([507888a](https://github.com/dasch-swiss/dsp-api/commit/507888a85d6aa93586e33ae038780cc8ad4654c2))
* Move getting group members from responder to services (DEV-3297) ([#3205](https://github.com/dasch-swiss/dsp-api/issues/3205)) ([414100b](https://github.com/dasch-swiss/dsp-api/commit/414100b7f3e08f3a7c211ebb740495c2216a7d7e))
* Patch dependency updates ([#3223](https://github.com/dasch-swiss/dsp-api/issues/3223)) ([be9241c](https://github.com/dasch-swiss/dsp-api/commit/be9241cad0bd26418ddee1d124be7740805d9574))
* Refine scaffolding for maintenance actions (DEV-3532) ([#3206](https://github.com/dasch-swiss/dsp-api/issues/3206)) ([946de4e](https://github.com/dasch-swiss/dsp-api/commit/946de4e1fe4766a998182ba78a62f387ddcfae47))
* Remove client test data creation (DEV-3568) ([#3228](https://github.com/dasch-swiss/dsp-api/issues/3228)) ([7800cd3](https://github.com/dasch-swiss/dsp-api/commit/7800cd3c4945d2d13b418fc62825650b5edb346b))
* Remove deprecated version in docker compose file ([#3209](https://github.com/dasch-swiss/dsp-api/issues/3209)) ([81da180](https://github.com/dasch-swiss/dsp-api/commit/81da1803d8044c24f60eff68f4ff3a832b36a578))
* Remove GroupsResponderADM (DEV-3292) ([#3213](https://github.com/dasch-swiss/dsp-api/issues/3213)) ([8d2b5ba](https://github.com/dasch-swiss/dsp-api/commit/8d2b5ba5ae61655b3083686c15207e421c03b7bd))
* Remove ProjectIdentifier sealed trait ([#3221](https://github.com/dasch-swiss/dsp-api/issues/3221)) ([dfc8925](https://github.com/dasch-swiss/dsp-api/commit/dfc892574cd7a6770365b6aeaa1a37760c6449a5))
* Remove startup dependency on Sipi, remove checking iiif server available on startup ([#3218](https://github.com/dasch-swiss/dsp-api/issues/3218)) ([f1c99d2](https://github.com/dasch-swiss/dsp-api/commit/f1c99d251d79a6588486cf7b1c4137a628ea0963))
* Remove test data generation for system and admin (groups, project, users) (DEV-3523) ([#3203](https://github.com/dasch-swiss/dsp-api/issues/3203)) ([fc85b24](https://github.com/dasch-swiss/dsp-api/commit/fc85b24bda2fd2228e983fc87af07dfc9ffd00a7))
* Remove unused code from RouteUtilADM and inline remaining code to KnoraResponseRenderer ([#3222](https://github.com/dasch-swiss/dsp-api/issues/3222)) ([09ba912](https://github.com/dasch-swiss/dsp-api/commit/09ba91255c0e122107123bd616fb609ef262f08d))
* Remove unused non-unit return type compiler warnings (Scala3 preparation) ([#3211](https://github.com/dasch-swiss/dsp-api/issues/3211)) ([d75c9b5](https://github.com/dasch-swiss/dsp-api/commit/d75c9b5717cd3058d7d9a0e63661d7e9952be1c1))
* Remove unused trait IOValueV2 ([#3212](https://github.com/dasch-swiss/dsp-api/issues/3212)) ([6ddb6c7](https://github.com/dasch-swiss/dsp-api/commit/6ddb6c7e1b44583da9829e009623e687d8cbcbbc))
* Remove UserResponder (DEV-3291) ([#3217](https://github.com/dasch-swiss/dsp-api/issues/3217)) ([f2f08b3](https://github.com/dasch-swiss/dsp-api/commit/f2f08b34d7e1acb1176f018c58a1fe7ec10c06e6))
* Replace spray json with zio json for list endpoints ([#3226](https://github.com/dasch-swiss/dsp-api/issues/3226)) ([1ba3473](https://github.com/dasch-swiss/dsp-api/commit/1ba34732a07914c5f8e12d74aa8455f277ff77c5))
* Replace spray with zio-json in admin endpoints ([#3220](https://github.com/dasch-swiss/dsp-api/issues/3220)) ([e38e3a7](https://github.com/dasch-swiss/dsp-api/commit/e38e3a751ed60248f45a54c5bd4dbbca6363df86))
* Update Apache-Jena-Fuseki container to v5.0.0-2 ([#3214](https://github.com/dasch-swiss/dsp-api/issues/3214)) ([b1b4220](https://github.com/dasch-swiss/dsp-api/commit/b1b4220de68437223d2e75cc2c83fc327bd75564))
* Update dsp-app to v11.9.0 ([#3199](https://github.com/dasch-swiss/dsp-api/issues/3199)) ([f68e133](https://github.com/dasch-swiss/dsp-api/commit/f68e1330928a6873adbd133ac96fa1c2d54e390b))
* Update GitHub actions to support Node.js 20 instead of 16 ([#3207](https://github.com/dasch-swiss/dsp-api/issues/3207)) ([92a6fc3](https://github.com/dasch-swiss/dsp-api/commit/92a6fc3e52ebe3cf5de9c3854cc361ff05c8b1b2))


### Enhancements

* Add dsp-ingest as audience to user issued jwt ([#3180](https://github.com/dasch-swiss/dsp-api/issues/3180)) ([68fefca](https://github.com/dasch-swiss/dsp-api/commit/68fefca887ecaac965bce06cd8bbb6001d21ce4f))
* Support table headers in formatted text (DEV-3473) ([#3210](https://github.com/dasch-swiss/dsp-api/issues/3210)) ([c17e7f8](https://github.com/dasch-swiss/dsp-api/commit/c17e7f8a5d04988b438dbefa0c4d615e19d8f4b7))
* Upgrade built-in graphs automatically (DEV-3552) ([#3216](https://github.com/dasch-swiss/dsp-api/issues/3216)) ([f46d658](https://github.com/dasch-swiss/dsp-api/commit/f46d658c15edeb99734b586b3b360b05660583a8))


### Bug Fixes

* Add missing upgrade plugin after knora-base update ([#3215](https://github.com/dasch-swiss/dsp-api/issues/3215)) ([8e57ada](https://github.com/dasch-swiss/dsp-api/commit/8e57ada1f1d77597153104645c1c7b60d642f62b))
* Return 400 instead of 500 in /admin/lists endpoint (DEV-3556) ([#3229](https://github.com/dasch-swiss/dsp-api/issues/3229)) ([60029b7](https://github.com/dasch-swiss/dsp-api/commit/60029b7337a7106c2bee583030fbdeddb97edc4c))

## [30.12.0](https://github.com/dasch-swiss/dsp-api/compare/v30.11.0...v30.12.0) (2024-04-19)


### Maintenance

* Align rest services naming & make layers more readable ([#3179](https://github.com/dasch-swiss/dsp-api/issues/3179)) ([5a3374a](https://github.com/dasch-swiss/dsp-api/commit/5a3374a87838849783d2db577c7dede16cf7f270))
* Build docs in strict mode, so that mistakes are detected (DEV-3481) ([#3186](https://github.com/dasch-swiss/dsp-api/issues/3186)) ([a806f39](https://github.com/dasch-swiss/dsp-api/commit/a806f3914f0978d42dc9a4506d9fbcfdb061a66a))
* Bump jena to 5.0.0 (DEV-3426) ([#3170](https://github.com/dasch-swiss/dsp-api/issues/3170)) ([a622e4f](https://github.com/dasch-swiss/dsp-api/commit/a622e4f4da70506d0fccd7f6128dedbb2e0ed73a))
* Bump Sipi to v3.12.2 ([#3173](https://github.com/dasch-swiss/dsp-api/issues/3173)) ([266537f](https://github.com/dasch-swiss/dsp-api/commit/266537fe7733429e8bdd42cbfc06f64bd88f4a06))
* Dependency updates ([#3189](https://github.com/dasch-swiss/dsp-api/issues/3189)) ([3188b2b](https://github.com/dasch-swiss/dsp-api/commit/3188b2b1cdf3208e580094265b4904e2e0e67188))
* Fix checks order in Group update method (DEV-3292) ([#3198](https://github.com/dasch-swiss/dsp-api/issues/3198)) ([bc22ade](https://github.com/dasch-swiss/dsp-api/commit/bc22adee2803b907e3166f487f772bfbf9253f0f))
* Introduce administrative permission service ([#3172](https://github.com/dasch-swiss/dsp-api/issues/3172)) ([80ca581](https://github.com/dasch-swiss/dsp-api/commit/80ca581eee2249db521e485116245ffbbea183d7))
* Migrate repositories to use AbstractEntityRepo with builtIn entities and remove constants ([#3163](https://github.com/dasch-swiss/dsp-api/issues/3163)) ([1dd0314](https://github.com/dasch-swiss/dsp-api/commit/1dd03142b21491d9acd009f590119b643ddea7ee))
* Minor dependency updates ([#3188](https://github.com/dasch-swiss/dsp-api/issues/3188)) ([146f10c](https://github.com/dasch-swiss/dsp-api/commit/146f10c16fc44c680a8ab8d9e0211398ee0402f1))
* Move creation Group from responder to services ([#3185](https://github.com/dasch-swiss/dsp-api/issues/3185)) ([a21a34f](https://github.com/dasch-swiss/dsp-api/commit/a21a34fda9ba2e250a74c47ce11eaf739b7c57eb))
* Move Group update from responder to services (DEV-3292)  ([#3194](https://github.com/dasch-swiss/dsp-api/issues/3194)) ([682f5b6](https://github.com/dasch-swiss/dsp-api/commit/682f5b6d291dc7a7907e1e6f9bf6451e30f05905))
* Move GroupStatus update from responder to services (DEV-3292) ([#3195](https://github.com/dasch-swiss/dsp-api/issues/3195)) ([3e08df7](https://github.com/dasch-swiss/dsp-api/commit/3e08df729e60c35718684cdb5e8cd2afa025cb7b))
* Patch dependency updates ([#3187](https://github.com/dasch-swiss/dsp-api/issues/3187)) ([d4c8c02](https://github.com/dasch-swiss/dsp-api/commit/d4c8c02b68942ed4deabe802a044705c209bc63f))
* Remove [@accessible](https://github.com/accessible) (Scala3 preparation) ([#3183](https://github.com/dasch-swiss/dsp-api/issues/3183)) ([993538d](https://github.com/dasch-swiss/dsp-api/commit/993538d3bff2232281e3c1342a158cf172ab195f))
* Remove [@accessible](https://github.com/accessible) macro from some places ([#3181](https://github.com/dasch-swiss/dsp-api/issues/3181)) ([28a085b](https://github.com/dasch-swiss/dsp-api/commit/28a085b4f6666d3eeff196a81d1b40da7c413b0e))
* Remove unused dependency from KnoraGroupService ([#3192](https://github.com/dasch-swiss/dsp-api/issues/3192)) ([26e62f8](https://github.com/dasch-swiss/dsp-api/commit/26e62f83145c4de477df55e8b576c11d1a0cd79e))
* Scala3 preparation (introduce at least one parameter list without implicits) ([#3184](https://github.com/dasch-swiss/dsp-api/issues/3184)) ([a79812f](https://github.com/dasch-swiss/dsp-api/commit/a79812fc24dca44d95c4e0e2244b465093c70a27))
* Update apache-jena-fuseki to v5.0.0-1 ([#3176](https://github.com/dasch-swiss/dsp-api/issues/3176)) ([68de1c6](https://github.com/dasch-swiss/dsp-api/commit/68de1c65d06a2f711b65f93b952e723bc2a3808e))
* Update dsp-app to v11.8.0 ([#3175](https://github.com/dasch-swiss/dsp-api/issues/3175)) ([752e350](https://github.com/dasch-swiss/dsp-api/commit/752e350301f140753c445b8b69a89e192227bba2))
* Update sbt-buildinfo to v0.12.0 ([#3174](https://github.com/dasch-swiss/dsp-api/issues/3174)) ([5e97a25](https://github.com/dasch-swiss/dsp-api/commit/5e97a257e7fd1f3859fe5f36fe72b019598fab44))
* Use buildjet instead of actuated ([#3182](https://github.com/dasch-swiss/dsp-api/issues/3182)) ([93fd50f](https://github.com/dasch-swiss/dsp-api/commit/93fd50ff83ab0b2b66f589abab7767afb7e82d71))


### Documentation

* Add documentation for additional properties on Segment ([#3196](https://github.com/dasch-swiss/dsp-api/issues/3196)) ([d5f2294](https://github.com/dasch-swiss/dsp-api/commit/d5f22949b9fa9c42e2bf2e37b054adb0407a9361))
* Add markdownlint check to CI ([#3191](https://github.com/dasch-swiss/dsp-api/issues/3191)) ([7a1ae2c](https://github.com/dasch-swiss/dsp-api/commit/7a1ae2ca4f937ea3e53a358eca2f0d16cae7303c))


### Enhancements

* Add scopes to tokens issued by JwtService (DEV-3451) ([#3178](https://github.com/dasch-swiss/dsp-api/issues/3178)) ([73fc75f](https://github.com/dasch-swiss/dsp-api/commit/73fc75ff72284206bdc20024e77a6ce9b28fca01))
* Extend the model of `Segment` with additional properties (DEV-3505) ([#3193](https://github.com/dasch-swiss/dsp-api/issues/3193)) ([54a439c](https://github.com/dasch-swiss/dsp-api/commit/54a439cff86c4426a638c53e9a94e1c01bd62a53))


### Bug Fixes

* **translation:** Update some French translations (DEV-3431) ([#3190](https://github.com/dasch-swiss/dsp-api/issues/3190)) ([c82749f](https://github.com/dasch-swiss/dsp-api/commit/c82749fa00f234cda261a9e69b1167d0d2faac41))
* Use shortname for project export (DEV-3430) ([#3169](https://github.com/dasch-swiss/dsp-api/issues/3169)) ([f25cfa9](https://github.com/dasch-swiss/dsp-api/commit/f25cfa912da7063910147791210b1ed3dfa05b81))

## [30.11.0](https://github.com/dasch-swiss/dsp-api/compare/v30.10.1...v30.11.0) (2024-04-04)


### Maintenance

* Add `Deprecated` as a category in our release notes ([#3160](https://github.com/dasch-swiss/dsp-api/issues/3160)) ([937480c](https://github.com/dasch-swiss/dsp-api/commit/937480c62ec6aaeed989875207fbf65ca2a9dc1d))
* Dependency updates ([#3159](https://github.com/dasch-swiss/dsp-api/issues/3159)) ([680e764](https://github.com/dasch-swiss/dsp-api/commit/680e764d82fdfafe1c530b343c4303025f14a51a))
* Extract ObjectAccess and Administrative permissions into Permission model in admin slice ([#3152](https://github.com/dasch-swiss/dsp-api/issues/3152)) ([e8f6060](https://github.com/dasch-swiss/dsp-api/commit/e8f6060dbb30ce6ea36a618c7ecbe21fb11d9fa8))
* GroupsResponderADM cleanup (DEV-3292) ([#3139](https://github.com/dasch-swiss/dsp-api/issues/3139)) ([772b160](https://github.com/dasch-swiss/dsp-api/commit/772b160cae43c862edd66b3396f1d7cc9f139ac3))
* Improve E2EZSpec ([#3153](https://github.com/dasch-swiss/dsp-api/issues/3153)) ([eb72704](https://github.com/dasch-swiss/dsp-api/commit/eb72704183d50b7abed89b661e2c2df97ae92aa4))
* Introduce AdministrativePermissionRepo and AbstractEntityRepo ([#3167](https://github.com/dasch-swiss/dsp-api/issues/3167)) ([aaa8ffc](https://github.com/dasch-swiss/dsp-api/commit/aaa8ffc0e1769b90d4c126b9b3eba2997898e066))
* Minor dependency updates ([#3157](https://github.com/dasch-swiss/dsp-api/issues/3157)) ([79dc239](https://github.com/dasch-swiss/dsp-api/commit/79dc239ee259659b088ad68e0ab4466af0ce1440))
* Patch dependency updates ([#3156](https://github.com/dasch-swiss/dsp-api/issues/3156)) ([1f949a0](https://github.com/dasch-swiss/dsp-api/commit/1f949a0487af3cfa752320f69e1dd2ac44779247))
* Remove unused constants ([#3164](https://github.com/dasch-swiss/dsp-api/issues/3164)) ([0cf9e43](https://github.com/dasch-swiss/dsp-api/commit/0cf9e43934106c91d4a5be9b8e6fc3f5054e858a))
* Spring cleaning the code base ([#3155](https://github.com/dasch-swiss/dsp-api/issues/3155)) ([802ed0c](https://github.com/dasch-swiss/dsp-api/commit/802ed0c2f58477ad99bc087c78b7df4a42cdb321))
* Switch JWT library to use ZIO-JSON instead of Spray JSON ([#3154](https://github.com/dasch-swiss/dsp-api/issues/3154)) ([a209acf](https://github.com/dasch-swiss/dsp-api/commit/a209acf7e9ae140081244c3139c427e6f486cc27))
* Use env variable for root log level (DEV-3410) ([#3165](https://github.com/dasch-swiss/dsp-api/issues/3165)) ([d616d68](https://github.com/dasch-swiss/dsp-api/commit/d616d686d07b81a016dd4c3c0f91690fd35025a7))


### Enhancements

* Remove isSequenceOf and instead add Segment to DSP-API (DEV-3326) ([1beb192](https://github.com/dasch-swiss/dsp-api/commit/1beb19234241d09318f2a8400c63461ac422b5ca))
* Support external IIIF URLs in resource creation and update (DEV-3341) ([#3131](https://github.com/dasch-swiss/dsp-api/issues/3131)) ([45863c9](https://github.com/dasch-swiss/dsp-api/commit/45863c90c1affd0da24e6c25c7a0b7a02004e7a5))


### Bug Fixes

* Temporarily bring back support for `isSequenceOf` while it exists in data ([#3162](https://github.com/dasch-swiss/dsp-api/issues/3162)) ([d22adfd](https://github.com/dasch-swiss/dsp-api/commit/d22adfd2b0fcf699def349a2f63da4d5cdf02937))


### Deprecated

* Mark `isSequenceOf` as deprecated and document `Segment` as alternative (DEV-3455) ([#3161](https://github.com/dasch-swiss/dsp-api/issues/3161)) ([e45b41a](https://github.com/dasch-swiss/dsp-api/commit/e45b41aac386ca32e3278f9051555b1cc15bd034))

## [30.10.1](https://github.com/dasch-swiss/dsp-api/compare/v30.10.0...v30.10.1) (2024-03-27)


### Maintenance

* Bump Sipi to 3.10.0 ([#3141](https://github.com/dasch-swiss/dsp-api/issues/3141)) ([e9bf316](https://github.com/dasch-swiss/dsp-api/commit/e9bf31640ade75b69929949c0b89c4cd2818eb6b))
* Bump sipi to 3.10.1 ([#3150](https://github.com/dasch-swiss/dsp-api/issues/3150)) ([97b8b82](https://github.com/dasch-swiss/dsp-api/commit/97b8b8277d7695b8456a879188ed0423e3712171))
* Remove methods from ProjectResponderADM ([#3140](https://github.com/dasch-swiss/dsp-api/issues/3140)) ([26796b1](https://github.com/dasch-swiss/dsp-api/commit/26796b13b378b174526e636993b662e5d0ac918c))
* Remove ProjectsResponder ([#3143](https://github.com/dasch-swiss/dsp-api/issues/3143)) ([fcd2f13](https://github.com/dasch-swiss/dsp-api/commit/fcd2f13ac2f4705bfbb00b8142ae4a19e6ad2f2e))
* Set up plumbing for ZIO Test based E2E-Tests ([#3148](https://github.com/dasch-swiss/dsp-api/issues/3148)) ([a9a7993](https://github.com/dasch-swiss/dsp-api/commit/a9a7993f0226bd30ee168ff2210d6066aa36f767))
* Simplify OntologyFormatsE2ESpec ([#3146](https://github.com/dasch-swiss/dsp-api/issues/3146)) ([6770b25](https://github.com/dasch-swiss/dsp-api/commit/6770b25018e04b320b3f047c51e0084d7988a082))
* Try to skip checks for release branch ([#3149](https://github.com/dasch-swiss/dsp-api/issues/3149)) ([6e88812](https://github.com/dasch-swiss/dsp-api/commit/6e88812d070eb27436f0cb8946a458350dcd80e4))
* Update dsp-app to v11.7.4 ([#3145](https://github.com/dasch-swiss/dsp-api/issues/3145)) ([c6e231e](https://github.com/dasch-swiss/dsp-api/commit/c6e231ea158bb90af1ceab397f7a194479e052ba))
* Use explicit label for actuated ([#3147](https://github.com/dasch-swiss/dsp-api/issues/3147)) ([72476e3](https://github.com/dasch-swiss/dsp-api/commit/72476e30c4bcc5fc9d24829bca0b663adca1549c))


### Bug Fixes

* Error message does not interpolate invalid property IRI ([#3144](https://github.com/dasch-swiss/dsp-api/issues/3144)) ([b87f6c1](https://github.com/dasch-swiss/dsp-api/commit/b87f6c1c84e558eb0f67755fe17272ae880dff9c))

## [30.10.0](https://github.com/dasch-swiss/dsp-api/compare/v30.9.0...v30.10.0) (2024-03-22)


### Maintenance

* Dependency updates ([#3122](https://github.com/dasch-swiss/dsp-api/issues/3122)) ([e9cb379](https://github.com/dasch-swiss/dsp-api/commit/e9cb37958ca1cced36c433371635866643618d71))
* Fix never-ending jobs in release PRs ([#3114](https://github.com/dasch-swiss/dsp-api/issues/3114)) ([f2f1fc9](https://github.com/dasch-swiss/dsp-api/commit/f2f1fc909eb221b51766e51a6232092c5b59493b))
* Fix typo in Makefile ([#3108](https://github.com/dasch-swiss/dsp-api/issues/3108)) ([de31c94](https://github.com/dasch-swiss/dsp-api/commit/de31c94091bf939f9ef14e27ee1b6cc4324a1a5e))
* Improve test for serving ontologies in different formats ([#3115](https://github.com/dasch-swiss/dsp-api/issues/3115)) ([a010275](https://github.com/dasch-swiss/dsp-api/commit/a010275a3930f1aaddab4f33bcba024b4d1e814e))
* **knora-admin:** Remove unused Institution class and its properties (DEV-3365) ([#3109](https://github.com/dasch-swiss/dsp-api/issues/3109)) ([7e3664d](https://github.com/dasch-swiss/dsp-api/commit/7e3664d20cdcc2f5b67666095771e858df0a73ad))
* Major dependency updates ([#3121](https://github.com/dasch-swiss/dsp-api/issues/3121)) ([e2e57c1](https://github.com/dasch-swiss/dsp-api/commit/e2e57c1b26d86291c4228acaab51ea61f48b8142))
* Merge StringLiteralV2 classes ([#3133](https://github.com/dasch-swiss/dsp-api/issues/3133)) ([70cced2](https://github.com/dasch-swiss/dsp-api/commit/70cced277eccd5cf9eefa6d95591c957b5de88c8))
* Migrate GET /version and /health to tapir (DEV-3286, DEV-3287) ([#3110](https://github.com/dasch-swiss/dsp-api/issues/3110)) ([c7d69aa](https://github.com/dasch-swiss/dsp-api/commit/c7d69aab48a5b1b54592d2d4e0d06cb142840746))
* Minor dependency updates ([#3120](https://github.com/dasch-swiss/dsp-api/issues/3120)) ([564bdcf](https://github.com/dasch-swiss/dsp-api/commit/564bdcf1ce1addc9f2888b6a9618d96a6ec13616))
* Modularize layers  ([#3132](https://github.com/dasch-swiss/dsp-api/issues/3132)) ([9ef26c9](https://github.com/dasch-swiss/dsp-api/commit/9ef26c94d3ad9c4a71280b067382dd3d2212a605))
* Move test for serving ontologies in different formats to separate file ([#3127](https://github.com/dasch-swiss/dsp-api/issues/3127)) ([9a48e23](https://github.com/dasch-swiss/dsp-api/commit/9a48e239e478b15d15d15119047cb7fbccbe09a6))
* Patch dependency updates ([#3119](https://github.com/dasch-swiss/dsp-api/issues/3119)) ([3a5194f](https://github.com/dasch-swiss/dsp-api/commit/3a5194fa3ba0712c28e2e7160802621ec9de52bb))
* Remove accessible makro (Scala3 perparation) ([#3135](https://github.com/dasch-swiss/dsp-api/issues/3135)) ([30e4f06](https://github.com/dasch-swiss/dsp-api/commit/30e4f06c4588d04202d0c96c6bff353ef2895271))
* Remove methods from projects responder, clean up ProjectIri ([#3137](https://github.com/dasch-swiss/dsp-api/issues/3137)) ([b4eec85](https://github.com/dasch-swiss/dsp-api/commit/b4eec85a34eb39e74892b9c11bd39d806ca0fce3))
* Remove zio.accessible makro (Scala3 migration) ([#3126](https://github.com/dasch-swiss/dsp-api/issues/3126)) ([d753fcc](https://github.com/dasch-swiss/dsp-api/commit/d753fcc24270096befbe2a44399e496f2b012b2e))
* Rename ProjectADM and service to Project ([#3130](https://github.com/dasch-swiss/dsp-api/issues/3130)) ([fc1dc53](https://github.com/dasch-swiss/dsp-api/commit/fc1dc5383901429de6ac70d84165515327671fe0))
* Revert the import style to Scala 2 ([#3138](https://github.com/dasch-swiss/dsp-api/issues/3138)) ([96ee921](https://github.com/dasch-swiss/dsp-api/commit/96ee92133f1eace6aaf6bfb40d3008771217fb86))
* Simplify ActorSystem layer ([#3123](https://github.com/dasch-swiss/dsp-api/issues/3123)) ([292f7eb](https://github.com/dasch-swiss/dsp-api/commit/292f7eb34733e42098edc5406c73d4d9361d21d2))
* Split CreateResourcesV2Handler from ResourcesResponderV2 (D… ([#3118](https://github.com/dasch-swiss/dsp-api/issues/3118)) ([24b691a](https://github.com/dasch-swiss/dsp-api/commit/24b691ab9b029bab20056efa2d80e79acff060f0))
* Start release PRs as drafts ([#3111](https://github.com/dasch-swiss/dsp-api/issues/3111)) ([b76e538](https://github.com/dasch-swiss/dsp-api/commit/b76e53853351602c8d08123edb3db76504f2d54c))
* Successfully skip `check-formatting` job on release PRs ([#3113](https://github.com/dasch-swiss/dsp-api/issues/3113)) ([1d35cad](https://github.com/dasch-swiss/dsp-api/commit/1d35cad3ceebc7c0d7dbce3f0e022a510187bfd0))
* Update dsp-app to v11.7.1 ([#3105](https://github.com/dasch-swiss/dsp-api/issues/3105)) ([9851405](https://github.com/dasch-swiss/dsp-api/commit/9851405dfe0621a82a91596bf610949750cfa291))


### Documentation

* Add Examples to /admin/groups endpoints ([#3107](https://github.com/dasch-swiss/dsp-api/issues/3107)) ([bbb0e65](https://github.com/dasch-swiss/dsp-api/commit/bbb0e65c761af3c507e7fa3805b8e80df66f6fe0))
* Integrate OpenApi generated documentation for admin api (DEV-3381) ([#3104](https://github.com/dasch-swiss/dsp-api/issues/3104)) ([241ea9b](https://github.com/dasch-swiss/dsp-api/commit/241ea9b3dc2f436277ad968ff0d9a379713cf0fb))
* Lint with markdownlint ([#3128](https://github.com/dasch-swiss/dsp-api/issues/3128)) ([2b7d239](https://github.com/dasch-swiss/dsp-api/commit/2b7d2398a3849b14d368c87738b12dd6cd1d4f4f))


### Enhancements

* Add additional project export route that awaits the process ([#3136](https://github.com/dasch-swiss/dsp-api/issues/3136)) ([70e0172](https://github.com/dasch-swiss/dsp-api/commit/70e0172378926f4fd285a7718fcd1ee7f2de2fa3))


### Bug Fixes

* Disable broken upgrade plugins ([#3117](https://github.com/dasch-swiss/dsp-api/issues/3117)) ([6714898](https://github.com/dasch-swiss/dsp-api/commit/6714898bc9838312ac753ddbd570673705fc4e1e))
* Enable upgrade plugins with custom graphs ([#3124](https://github.com/dasch-swiss/dsp-api/issues/3124)) ([4186b5f](https://github.com/dasch-swiss/dsp-api/commit/4186b5ff5ade853ad4e8679de2400a548580184b))
* Ensure all project's restricted view settings are correctly persisted ([#3125](https://github.com/dasch-swiss/dsp-api/issues/3125)) ([51cde02](https://github.com/dasch-swiss/dsp-api/commit/51cde02c86fdea4dc4712b2cc6487049d05aaa0f))
* In Sipi use size fallback only when api failed to return a setting (DEV-3409) ([#3112](https://github.com/dasch-swiss/dsp-api/issues/3112)) ([172041a](https://github.com/dasch-swiss/dsp-api/commit/172041ae96b6a5a35d3842e47045573289d67ae8))
* Remove invalid watermark triples (DEV-3418) ([#3116](https://github.com/dasch-swiss/dsp-api/issues/3116)) ([e563ab9](https://github.com/dasch-swiss/dsp-api/commit/e563ab95b6d9c052e39b544e020d65c7ecb29476))

## [30.9.0](https://github.com/dasch-swiss/dsp-api/compare/v30.8.2...v30.9.0) (2024-03-07)


### Maintenance

* Add clear cache to KnoraProjectRepoLive ([#3091](https://github.com/dasch-swiss/dsp-api/issues/3091)) ([eb98c53](https://github.com/dasch-swiss/dsp-api/commit/eb98c53af5b499171920154405c773428461ab67))
* Add CODEOWNERS (DEV-3378) ([#3102](https://github.com/dasch-swiss/dsp-api/issues/3102)) ([914fe86](https://github.com/dasch-swiss/dsp-api/commit/914fe8661b7ef4876b8fbc8ded3e8286ee787e25))
* Add DSP-INGEST to docker network ([#3086](https://github.com/dasch-swiss/dsp-api/issues/3086)) ([b248cd0](https://github.com/dasch-swiss/dsp-api/commit/b248cd095ffc9da8a1d78f24c318dc8c6fc2f6f5))
* Add save to KnoraProjectRepo and use for setting the RestrictedView ([#3082](https://github.com/dasch-swiss/dsp-api/issues/3082)) ([fcd483f](https://github.com/dasch-swiss/dsp-api/commit/fcd483fb74169ab023324b4c26001337a6832989))
* Bump Sipi to 3.9.0 ([#3097](https://github.com/dasch-swiss/dsp-api/issues/3097)) ([4b6e638](https://github.com/dasch-swiss/dsp-api/commit/4b6e6382281a4e4f6b106624684bb388f9fd4948))
* Cleanup CacheService, and split KnoraUserService and UserService ([#3074](https://github.com/dasch-swiss/dsp-api/issues/3074)) ([3a21838](https://github.com/dasch-swiss/dsp-api/commit/3a21838423efebc0d315eb46b83ecc5bbddf0044))
* **formatting:** Add trailing commas ([#3084](https://github.com/dasch-swiss/dsp-api/issues/3084)) ([b0b5e25](https://github.com/dasch-swiss/dsp-api/commit/b0b5e251e2fdaf320cda17a98af7d7ed8f2ec21b))
* KnoraUserGroup and KnoraUserGroupRepo (DEV-3288) ([#3059](https://github.com/dasch-swiss/dsp-api/issues/3059)) ([8a79e93](https://github.com/dasch-swiss/dsp-api/commit/8a79e93766ba39b35b96c5457e5f9728f31fcf87))
* Migrate DELETE /admin/groups/&lt;groupIri&gt; to Tapir (DEV-1588) ([#3081](https://github.com/dasch-swiss/dsp-api/issues/3081)) ([2715aa1](https://github.com/dasch-swiss/dsp-api/commit/2715aa1e346af4faf045741011e6b7933d4993e5))
* Migrate POST /admin/group to Tapir (DEV-1588) ([#3057](https://github.com/dasch-swiss/dsp-api/issues/3057)) ([29b1ce6](https://github.com/dasch-swiss/dsp-api/commit/29b1ce6a80c2a30bea970968a825b007d60d4987))
* Migrate PUT /admin/group/&lt;groupIri&gt; to Tapir (DEV-1588) ([#3071](https://github.com/dasch-swiss/dsp-api/issues/3071)) ([8df7033](https://github.com/dasch-swiss/dsp-api/commit/8df70337c0b579f5751fb7a7d5e8c9d84e6e175f))
* Migrate PUT /admin/groups/&lt;groupIri&gt;/status to Tapir (DEV-1588) ([#3075](https://github.com/dasch-swiss/dsp-api/issues/3075)) ([2ca95ed](https://github.com/dasch-swiss/dsp-api/commit/2ca95eda375d4ac87fbcf73945d3de85b6fd5835))
* Minor dependency updates ([#3078](https://github.com/dasch-swiss/dsp-api/issues/3078)) ([f60d937](https://github.com/dasch-swiss/dsp-api/commit/f60d93790f82ec338e5ba2697614a546713d6356))
* Move caching from UserResponder to UserService ([#3064](https://github.com/dasch-swiss/dsp-api/issues/3064)) ([0484717](https://github.com/dasch-swiss/dsp-api/commit/0484717a4fbbfdec786c7ebe56d0830c7f38f2db))
* Move code from UsersResponder to UserService and UserRestService ([#3067](https://github.com/dasch-swiss/dsp-api/issues/3067)) ([5345350](https://github.com/dasch-swiss/dsp-api/commit/5345350a0b79f48694edf90bd808e15899ec6806))
* Move code from UsersResponder to UserService and UserRestService ([#3069](https://github.com/dasch-swiss/dsp-api/issues/3069)) ([e78a106](https://github.com/dasch-swiss/dsp-api/commit/e78a10618e2489a52e61d3a955637e5e6fd5b7ce))
* Move remaining methods from UsersResponder to UserService and UserRestService ([#3072](https://github.com/dasch-swiss/dsp-api/issues/3072)) ([320a4a8](https://github.com/dasch-swiss/dsp-api/commit/320a4a803f2675b1631d3f3d04428d9288667557))
* Patch dependency updates ([#3077](https://github.com/dasch-swiss/dsp-api/issues/3077)) ([3decf23](https://github.com/dasch-swiss/dsp-api/commit/3decf23ff369ad6c5416578343fb0dbc31a17a95))
* Prevent illegal updates with `KnoraUserService` ([#3098](https://github.com/dasch-swiss/dsp-api/issues/3098)) ([4111312](https://github.com/dasch-swiss/dsp-api/commit/4111312c8a57d6c3344cdac6772c8f4b7e4e8047))
* Refactor Group value objects ([#3058](https://github.com/dasch-swiss/dsp-api/issues/3058)) ([f7ab488](https://github.com/dasch-swiss/dsp-api/commit/f7ab488663c2de54d630e9d1e23e31527c8d3902))
* Remove Codecov annotations ([#3070](https://github.com/dasch-swiss/dsp-api/issues/3070)) ([e9e3d5c](https://github.com/dasch-swiss/dsp-api/commit/e9e3d5cebeb243bb7ba792755f341fa967fd54bb))
* Remove invalid test data ([#3088](https://github.com/dasch-swiss/dsp-api/issues/3088)) ([22a7333](https://github.com/dasch-swiss/dsp-api/commit/22a733356ec06cd6a978be7ae58a002b6199afc4))
* Remove ontology from KnoraProject entity ([#3063](https://github.com/dasch-swiss/dsp-api/issues/3063)) ([376f536](https://github.com/dasch-swiss/dsp-api/commit/376f536d0089c1f4e6a960d9fd219ea724f323e4))
* Remove unused `RejectingRoute` (DEV-3289) ([#3079](https://github.com/dasch-swiss/dsp-api/issues/3079)) ([fc8e7d0](https://github.com/dasch-swiss/dsp-api/commit/fc8e7d0e97921b28d0a65d0877ec1f0a602e7cac))
* Remove unused code from standoff responder (DEV-3264) ([#3085](https://github.com/dasch-swiss/dsp-api/issues/3085)) ([56815a3](https://github.com/dasch-swiss/dsp-api/commit/56815a38febac3d3acd990b3b10b1045463644b3))
* Rename GroupADM and move to domain model package (DEV-3292) ([#3094](https://github.com/dasch-swiss/dsp-api/issues/3094)) ([2202bd9](https://github.com/dasch-swiss/dsp-api/commit/2202bd95884b0c2350173e4d00fb64c9a9f25285))
* Rename test data folder to align with PermissionsResponderADMSpec ([#3092](https://github.com/dasch-swiss/dsp-api/issues/3092)) ([b56580d](https://github.com/dasch-swiss/dsp-api/commit/b56580de70b785e5bdeaa04db2714879ac0ee7cd))
* Replace default watermark for Sipi with new version ([#3066](https://github.com/dasch-swiss/dsp-api/issues/3066)) ([19caebd](https://github.com/dasch-swiss/dsp-api/commit/19caebd108d5adb57963af70476a58251f68708d))
* Replace Spray JSON with ZIO-JSON in some projects endpoints (DEV-3375) ([#3095](https://github.com/dasch-swiss/dsp-api/issues/3095)) ([70ea9ba](https://github.com/dasch-swiss/dsp-api/commit/70ea9ba5ab41d7a1c275ce8dac36b3b2b143be7c))
* Update dsp-app to v11.6.4 ([#3061](https://github.com/dasch-swiss/dsp-api/issues/3061)) ([97db659](https://github.com/dasch-swiss/dsp-api/commit/97db659486aec842de9410a51969273e62742c74))
* Use RDF model in all methods of project repo ([#3032](https://github.com/dasch-swiss/dsp-api/issues/3032)) ([689bbbf](https://github.com/dasch-swiss/dsp-api/commit/689bbbf313cb4995c1612899186e18931d091445))


### Documentation

* Fix dead links in docs ([#3076](https://github.com/dasch-swiss/dsp-api/issues/3076)) ([068ec84](https://github.com/dasch-swiss/dsp-api/commit/068ec841633ba0df1c32be3a4fbdea3f4700980a))
* Update documentation on restricted view settings ([#3101](https://github.com/dasch-swiss/dsp-api/issues/3101)) ([12db892](https://github.com/dasch-swiss/dsp-api/commit/12db892a5b4b04b42c2de6cce14e141527a46a7a))


### Enhancements

* Allow project admins to create users which are not a system admin (DEV-3266) ([#3099](https://github.com/dasch-swiss/dsp-api/issues/3099)) ([79e1963](https://github.com/dasch-swiss/dsp-api/commit/79e1963c442dc86004bc12ace4d5c6cdc095e37a))
* Make GET /admin/users faster by caching projects (DEV-3311) ([#3062](https://github.com/dasch-swiss/dsp-api/issues/3062)) ([793f118](https://github.com/dasch-swiss/dsp-api/commit/793f11833c9cf9884d7c0681bf3c21ab7c2dfb08))
* The restricted view must be either restricted with a watermark or by a particular size (DEV-3356) ([#3080](https://github.com/dasch-swiss/dsp-api/issues/3080)) ([75f5363](https://github.com/dasch-swiss/dsp-api/commit/75f53637ae71f3dba123a6fdecbe2fceaaed7cee))


### Bug Fixes

* **docs:** DSP-API docs root route gives a 404 error (DEV-3345) ([#3073](https://github.com/dasch-swiss/dsp-api/issues/3073)) ([0370e13](https://github.com/dasch-swiss/dsp-api/commit/0370e13d777e0f2b69c7560b6efbd7d26057537d))

## [30.8.2](https://github.com/dasch-swiss/dsp-api/compare/v30.8.1...v30.8.2) (2024-02-22)


### Maintenance

* Add -Xfatal-warnings ([#3042](https://github.com/dasch-swiss/dsp-api/issues/3042)) ([8e51a94](https://github.com/dasch-swiss/dsp-api/commit/8e51a94404d0ee34b9182d564e338e79dc2a6545))
* Add option to make warnings non-fatal locally. ([#3044](https://github.com/dasch-swiss/dsp-api/issues/3044)) ([0d2367e](https://github.com/dasch-swiss/dsp-api/commit/0d2367e67a3d7c94e43313d9779ffaa7b311d1d6))
* Bump Sipi to 3.8.12 ([#3051](https://github.com/dasch-swiss/dsp-api/issues/3051)) ([cbddd97](https://github.com/dasch-swiss/dsp-api/commit/cbddd9778be9fb07db900ed3680d204626a7cd4b))
* Dependency updates ([#3049](https://github.com/dasch-swiss/dsp-api/issues/3049)) ([bf60688](https://github.com/dasch-swiss/dsp-api/commit/bf6068865db7b3ca7e075c2e7a2ecd88e94d8c06))
* Enable Default Union Graph in TriplestoreServiceInMemory (DEV-3295) ([#3052](https://github.com/dasch-swiss/dsp-api/issues/3052)) ([8b59d54](https://github.com/dasch-swiss/dsp-api/commit/8b59d543383581bf4ddb18d2fb70a6877a87b378))
* Introduce repository and service for user and write queries with rdf4j's `SparqlBuilder` (DEV-3273) ([#3038](https://github.com/dasch-swiss/dsp-api/issues/3038)) ([f3df298](https://github.com/dasch-swiss/dsp-api/commit/f3df298e9c9a4b2574ed351c5871644203e40f36))
* Migrate user group endpoints to Tapir and remove UserRouteADM ([#3046](https://github.com/dasch-swiss/dsp-api/issues/3046)) ([52c798d](https://github.com/dasch-swiss/dsp-api/commit/52c798d4a2760e079d0a4380baae9d6e27fa2689))
* Migrate users endpoints to tapir (BasicInformation, Status, Password)  ([#3043](https://github.com/dasch-swiss/dsp-api/issues/3043)) ([6e16782](https://github.com/dasch-swiss/dsp-api/commit/6e16782f26385455a764fba6d00fdc4b457f4a18))
* Minor dependency updates ([#3048](https://github.com/dasch-swiss/dsp-api/issues/3048)) ([aa9b718](https://github.com/dasch-swiss/dsp-api/commit/aa9b718085b36ef27f7c3cff91c98cfa76615fc3))
* Patch dependency updates ([#3047](https://github.com/dasch-swiss/dsp-api/issues/3047)) ([5949e85](https://github.com/dasch-swiss/dsp-api/commit/5949e85aefa4448d0a9450368245a86709065bc8))
* Remove `knora-ontologies` symlink (DEV-3236) ([#3035](https://github.com/dasch-swiss/dsp-api/issues/3035)) ([df28afc](https://github.com/dasch-swiss/dsp-api/commit/df28afc23f90ec067ef3e9e20ff1603e8bb4d501))
* Remove token property from user which is always None ([#3041](https://github.com/dasch-swiss/dsp-api/issues/3041)) ([1b7f88b](https://github.com/dasch-swiss/dsp-api/commit/1b7f88b58eb8263481c819d7f81fd25d59db5ee0))
* Remove TriplestoreService dependency from UsersResponder ([#3054](https://github.com/dasch-swiss/dsp-api/issues/3054)) ([61f04e0](https://github.com/dasch-swiss/dsp-api/commit/61f04e00ca73c80042fc3e307f9f7fb17803e5fd))
* Replace watermark (DEV-3297) ([#3056](https://github.com/dasch-swiss/dsp-api/issues/3056)) ([60c804f](https://github.com/dasch-swiss/dsp-api/commit/60c804f5afcde0c24056f585f0d2499f51e0559f))
* Update APP to v11.5.1 ([#3039](https://github.com/dasch-swiss/dsp-api/issues/3039)) ([8290921](https://github.com/dasch-swiss/dsp-api/commit/82909218503e1371a807e34441277139bb6ed425))
* Use UserService to update a user ([#3053](https://github.com/dasch-swiss/dsp-api/issues/3053)) ([25ef280](https://github.com/dasch-swiss/dsp-api/commit/25ef2809653fb5150034f834d764cdb472ce6db6))


### Bug Fixes

* Allow hyphens in usernames (DEV-3306) ([#3055](https://github.com/dasch-swiss/dsp-api/issues/3055)) ([9398d21](https://github.com/dasch-swiss/dsp-api/commit/9398d21bfcb144df369ffee170f54eb55e7a94ee))
* OWL property type of knora-api:valueAsString ([#3036](https://github.com/dasch-swiss/dsp-api/issues/3036)) ([686c8fb](https://github.com/dasch-swiss/dsp-api/commit/686c8fb8862124381c308e2d49eec340e65b39cf))
* Remove UUID version check from IRI value objects (DEV-3310) ([#3033](https://github.com/dasch-swiss/dsp-api/issues/3033)) ([6de0374](https://github.com/dasch-swiss/dsp-api/commit/6de0374ab973661a17213a6cde656c88645a577e))

## [30.8.1](https://github.com/dasch-swiss/dsp-api/compare/v30.8.0...v30.8.1) (2024-02-08)


### Maintenance

* Change RDF handling for querying Projects from DB (DEV-3175) ([#2989](https://github.com/dasch-swiss/dsp-api/issues/2989)) ([884e3a8](https://github.com/dasch-swiss/dsp-api/commit/884e3a894adde26c7b83531694049763c90e8c07))
* **CI:** Run integration tests on actuated again ([#3027](https://github.com/dasch-swiss/dsp-api/issues/3027)) ([ca8319c](https://github.com/dasch-swiss/dsp-api/commit/ca8319c695f20ff55cc0bdd289085eae42a442dc))
* Migrate `GET /admin/users/&lt;iri|email|name&gt;` to Tapir ([#3020](https://github.com/dasch-swiss/dsp-api/issues/3020)) ([4b25387](https://github.com/dasch-swiss/dsp-api/commit/4b253875189c4f6b4b3247b007e0631614238cab))
* Migrate `GET /admin/users/iri/&lt;userIri&gt;/*memberships` and `POST /admin/users` to tapir ([#3021](https://github.com/dasch-swiss/dsp-api/issues/3021)) ([cafbc16](https://github.com/dasch-swiss/dsp-api/commit/cafbc1623829e967ff81732396af0ee7a2a1a3df))
* Remove chill, scallop dependency (DEV-3263) (DEV-3262) ([#3029](https://github.com/dasch-swiss/dsp-api/issues/3029)) ([a1e5db1](https://github.com/dasch-swiss/dsp-api/commit/a1e5db182db8a38eadb690cf1f2cd6a4f1fd7dc7))
* Remove jodd dependency (DEV-3069) ([#3024](https://github.com/dasch-swiss/dsp-api/issues/3024)) ([35ff4ed](https://github.com/dasch-swiss/dsp-api/commit/35ff4ed3148439be719a0c7bc2812e0a95e78a20))
* Remove jodd dependency leftovers ([#3028](https://github.com/dasch-swiss/dsp-api/issues/3028)) ([21a4c83](https://github.com/dasch-swiss/dsp-api/commit/21a4c83373ca64a3f6aed27d6352462d7c5c6ed5))
* Remove kamon (DEV-3261) ([#3030](https://github.com/dasch-swiss/dsp-api/issues/3030)) ([f27f118](https://github.com/dasch-swiss/dsp-api/commit/f27f1185670549c54d3f65c8c8a23a8c7cb1397c))
* Update dsp-app image in docker-compose.yml to v11.4.1 ([#3034](https://github.com/dasch-swiss/dsp-api/issues/3034)) ([71677a2](https://github.com/dasch-swiss/dsp-api/commit/71677a2d92a85c34ce5bd03e1677b8c5a6781c9a))
* Update fuseki to latest release 2.1.5 ([#3023](https://github.com/dasch-swiss/dsp-api/issues/3023)) ([6acbe4b](https://github.com/dasch-swiss/dsp-api/commit/6acbe4bfd0b691a5fc5378e9dd6edfae92ea2006))
* Update scala-graph to 2.0.1 (DEV-3072) ([#3031](https://github.com/dasch-swiss/dsp-api/issues/3031)) ([9b04b8f](https://github.com/dasch-swiss/dsp-api/commit/9b04b8f7d9588eab7c17081e9a66b0f5d46fd7bf))


### Bug Fixes

* Remove cardinality restriction for comments on regions (DEV-3179) ([#3026](https://github.com/dasch-swiss/dsp-api/issues/3026)) ([9ea8d6e](https://github.com/dasch-swiss/dsp-api/commit/9ea8d6e03b6c4606377dee2aced38a426248c6ec))

## [30.8.0](https://github.com/dasch-swiss/dsp-api/compare/v30.7.0...v30.8.0) (2024-02-05)


### Maintenance

* Admin groups cleanup ([#3011](https://github.com/dasch-swiss/dsp-api/issues/3011)) ([34fd51a](https://github.com/dasch-swiss/dsp-api/commit/34fd51a6417d5f593edb681e5ae9b714bcd30b96))
* Bump sipi to 3.8.10 ([#3007](https://github.com/dasch-swiss/dsp-api/issues/3007)) ([be8ce70](https://github.com/dasch-swiss/dsp-api/commit/be8ce705f3407dec2b59f16bdcb2eeb70349baec))
* Bump Sipi to 3.8.11 ([#3014](https://github.com/dasch-swiss/dsp-api/issues/3014)) ([67e6762](https://github.com/dasch-swiss/dsp-api/commit/67e676220537a7dd9312518cdce7a7d03fb37a56))
* Dependency updates ([#3017](https://github.com/dasch-swiss/dsp-api/issues/3017)) ([4918f5c](https://github.com/dasch-swiss/dsp-api/commit/4918f5c0b7310b12752c181b6f8852fdf8509f20))
* Migrate `GET /admin/lists?projectIri` route to tapir ([#3006](https://github.com/dasch-swiss/dsp-api/issues/3006)) ([a931357](https://github.com/dasch-swiss/dsp-api/commit/a931357160bc00ae54f285badb716f6ecb7d8a05))
* Migrate `POST /admin/lists` and `POST /admin/lists/&lt;parentListIri&gt;` to Tapir (DEV-1589) ([#3018](https://github.com/dasch-swiss/dsp-api/issues/3018)) ([63fe560](https://github.com/dasch-swiss/dsp-api/commit/63fe5600aec489a68c9868e56315feb1b14278f6))
* Migrate GET /admin/users/iri/&lt;userIri&gt; to tapir ([#3010](https://github.com/dasch-swiss/dsp-api/issues/3010)) ([34d2d7a](https://github.com/dasch-swiss/dsp-api/commit/34d2d7a226ead4e8dd4b1dd966e89376d58914f5))
* Migrate some `GET /admin/lists/*` endpoints to Tapir ([#3012](https://github.com/dasch-swiss/dsp-api/issues/3012)) ([785b573](https://github.com/dasch-swiss/dsp-api/commit/785b57332f8b96969db020184ec8acfdbd2abceb))
* Migrate update and delete of lists to Tapir ([#3013](https://github.com/dasch-swiss/dsp-api/issues/3013)) ([dafaffb](https://github.com/dasch-swiss/dsp-api/commit/dafaffba8dde87d9867ecf1dd82bf62e7f19b6c4))
* Minor dependency updates ([#3016](https://github.com/dasch-swiss/dsp-api/issues/3016)) ([d59246f](https://github.com/dasch-swiss/dsp-api/commit/d59246fc479d5462d56b6972bd21cdfea3b75c69))
* Patch dependency updates ([#3015](https://github.com/dasch-swiss/dsp-api/issues/3015)) ([b46f8f7](https://github.com/dasch-swiss/dsp-api/commit/b46f8f7fc39adc1aaad84a1af7cf31be56f4a600))
* **readme:** Update installation instruction ([#2999](https://github.com/dasch-swiss/dsp-api/issues/2999)) ([296815c](https://github.com/dasch-swiss/dsp-api/commit/296815cb1a296d356524f6708db76b39b50e9a46))
* **readme:** Use just targets instead of make targets ([#3000](https://github.com/dasch-swiss/dsp-api/issues/3000)) ([71e6119](https://github.com/dasch-swiss/dsp-api/commit/71e61198636df9a1a2a6271786db4ec41a91e677))
* Remove needless `ProjectsResponderRequestADM` classes ([#3008](https://github.com/dasch-swiss/dsp-api/issues/3008)) ([1468d2c](https://github.com/dasch-swiss/dsp-api/commit/1468d2cfa58df3fb2abdce9e1acaeb75726939fa))


### Enhancements

* Enable `UpgradePlugin`s to restrict to a specific graph and update the knora base version to 26 ([#3005](https://github.com/dasch-swiss/dsp-api/issues/3005)) ([e54aa0b](https://github.com/dasch-swiss/dsp-api/commit/e54aa0bbc49b581215f9a655666823951be406ae))


### Bug Fixes

* Less information in auth error messages (DEV-3260) ([#3019](https://github.com/dasch-swiss/dsp-api/issues/3019)) ([569a6c1](https://github.com/dasch-swiss/dsp-api/commit/569a6c19512a3eb6273259cba8debff34630ed5a))
* Only allow System Administrators to create users ([#3022](https://github.com/dasch-swiss/dsp-api/issues/3022)) ([5ab6e35](https://github.com/dasch-swiss/dsp-api/commit/5ab6e35187a4c334e85aea15e902fe3fb56edc6f))

## [30.7.0](https://github.com/dasch-swiss/dsp-api/compare/v30.6.0...v30.7.0) (2024-01-25)


### Maintenance

* Add just targets for simple stack handling ([#2985](https://github.com/dasch-swiss/dsp-api/issues/2985)) ([f5f135e](https://github.com/dasch-swiss/dsp-api/commit/f5f135ee85133035701c1854200b6c36c7aad57b))
* **admin/projects:** Add missing internal to external response formatting ([#2993](https://github.com/dasch-swiss/dsp-api/issues/2993)) ([f0312dc](https://github.com/dasch-swiss/dsp-api/commit/f0312dc1112365bb53c44c61edfb6f5861f0e974))
* Bump Sipi to 3.8.8 ([#2972](https://github.com/dasch-swiss/dsp-api/issues/2972)) ([9a00c3f](https://github.com/dasch-swiss/dsp-api/commit/9a00c3f61d205e1245e3e1c4fa3c6ce3e2ab9f10))
* Dependency updates ([#2967](https://github.com/dasch-swiss/dsp-api/issues/2967)) ([95ad2f9](https://github.com/dasch-swiss/dsp-api/commit/95ad2f9c24996513aeea1767b679b8e6ee03a953))
* Introduce `Value[A]` and extract tapir and zio-json codecs ([#2996](https://github.com/dasch-swiss/dsp-api/issues/2996)) ([9744f7b](https://github.com/dasch-swiss/dsp-api/commit/9744f7b2dc525bcae75c6562cec56acaf75a195c))
* Major dependency updates ([#2977](https://github.com/dasch-swiss/dsp-api/issues/2977)) ([6ee0111](https://github.com/dasch-swiss/dsp-api/commit/6ee01112869506c69b925230d4e03cc627c8f654))
* Migrate /admin/files to tapir (DEV-3189) ([#2995](https://github.com/dasch-swiss/dsp-api/issues/2995)) ([78ff954](https://github.com/dasch-swiss/dsp-api/commit/78ff9543c0e631512307fcb611f750de4e48ff47))
* Migrate `admin/permissions` endpoints to tapir (DEV-1590) ([#2975](https://github.com/dasch-swiss/dsp-api/issues/2975)) ([cf2c6fb](https://github.com/dasch-swiss/dsp-api/commit/cf2c6fba86e1f9adbfcd3a3ee4bf936b147958f0))
* Migrate get all users route to tapir (DEV-3142) ([#2971](https://github.com/dasch-swiss/dsp-api/issues/2971)) ([3684b91](https://github.com/dasch-swiss/dsp-api/commit/3684b9194d170d3085a0d920ca02e0362b437880))
* Migrate getAllGroups route to tapir (DEV-1588) ([#2984](https://github.com/dasch-swiss/dsp-api/issues/2984)) ([e5285ea](https://github.com/dasch-swiss/dsp-api/commit/e5285eacabb00ec5b079d0e546cf3629199a0641))
* Migrate getGroup and getGroupMembers to tapir (DEV-1588) ([#2987](https://github.com/dasch-swiss/dsp-api/issues/2987)) ([98820b0](https://github.com/dasch-swiss/dsp-api/commit/98820b05075d12f6c05af44cc07fe1d671394791))
* Migrate to Java 21 and remove usage of Java 17 (DEV-3146) ([#2974](https://github.com/dasch-swiss/dsp-api/issues/2974)) ([779fddb](https://github.com/dasch-swiss/dsp-api/commit/779fddb1978949676e3d1a8cd7944afef109db54))
* Minor dependency updates ([#2966](https://github.com/dasch-swiss/dsp-api/issues/2966)) ([0cc64d1](https://github.com/dasch-swiss/dsp-api/commit/0cc64d101b19057131ddd44645912819359d1fa1))
* Move and rename UserADM ([#2978](https://github.com/dasch-swiss/dsp-api/issues/2978)) ([56c1feb](https://github.com/dasch-swiss/dsp-api/commit/56c1febfe6c50cdb97a91a0499f973abf2839688))
* Patch dependency updates ([#2965](https://github.com/dasch-swiss/dsp-api/issues/2965)) ([d0d252d](https://github.com/dasch-swiss/dsp-api/commit/d0d252de45d987f1fb167718de832aaaef4091e2))
* Patch dependency updates ([#2976](https://github.com/dasch-swiss/dsp-api/issues/2976)) ([b150911](https://github.com/dasch-swiss/dsp-api/commit/b1509113433fc6d70daab56a823aade9d100642d))
* Patch dependency updates ([#2992](https://github.com/dasch-swiss/dsp-api/issues/2992)) ([9b57f16](https://github.com/dasch-swiss/dsp-api/commit/9b57f16cc5aefd241f13c4f66cc68e984b7c85fc))
* Rename staging servers to stage in Makefile ([#2961](https://github.com/dasch-swiss/dsp-api/issues/2961)) ([bad8bbe](https://github.com/dasch-swiss/dsp-api/commit/bad8bbefcb49dbce0a8bddfc870f43be2a8c7af3))
* Set Sipi max_post_size = '2G' in all configuration ([#2962](https://github.com/dasch-swiss/dsp-api/issues/2962)) ([9fc109c](https://github.com/dasch-swiss/dsp-api/commit/9fc109cc9ec91e7e8245ec4a438cdf775b32f48d))
* Streamline user identifier objects (DEV-3155) ([#2991](https://github.com/dasch-swiss/dsp-api/issues/2991)) ([0d07b6f](https://github.com/dasch-swiss/dsp-api/commit/0d07b6f039a919472119029d06ce1602b141c8f2))
* Unify user value objects and validation (DEV-3155) ([#2980](https://github.com/dasch-swiss/dsp-api/issues/2980)) ([83f777d](https://github.com/dasch-swiss/dsp-api/commit/83f777d5aa76f5693ea77b9f531e46cf03f34b6e))
* Update license header to 2024 ([#2981](https://github.com/dasch-swiss/dsp-api/issues/2981)) ([560dec4](https://github.com/dasch-swiss/dsp-api/commit/560dec4bd10572f72777412660d0f92cf1439738))
* Update years in the copyright header ([#2982](https://github.com/dasch-swiss/dsp-api/issues/2982)) ([700f3c5](https://github.com/dasch-swiss/dsp-api/commit/700f3c54cc729dc7e4e89afb8017bb2fe2b420a2))
* Use RestrictedViewSize in ProjectSetRestrictedViewSizeRequest ([#3001](https://github.com/dasch-swiss/dsp-api/issues/3001)) ([239c4fc](https://github.com/dasch-swiss/dsp-api/commit/239c4fce0c95bab77afea02d1d9256b28355d055))
* Use sttpbackend and reuse access token if not expired ([#2968](https://github.com/dasch-swiss/dsp-api/issues/2968)) ([eac470a](https://github.com/dasch-swiss/dsp-api/commit/eac470a4a95787002041c38b7f3f4418ff4b8525))
* Use the same custom scalac option for webapi and integration ([#2990](https://github.com/dasch-swiss/dsp-api/issues/2990)) ([b8a45ad](https://github.com/dasch-swiss/dsp-api/commit/b8a45adc61eeaa152c1a73656813f8e6427f706c))


### Documentation

* Add documentation on creating FileValue resources together with ingest (DEV -3134) ([#2969](https://github.com/dasch-swiss/dsp-api/issues/2969)) ([eac5751](https://github.com/dasch-swiss/dsp-api/commit/eac5751a2c50e402f99aeb2b57e6526eb8f410fb))
* Remove remaining API V1 documentation (DEV-3073) ([#2970](https://github.com/dasch-swiss/dsp-api/issues/2970)) ([2d3d4c4](https://github.com/dasch-swiss/dsp-api/commit/2d3d4c4272af636b43c8cd1a21cc5db8077fe358))


### Enhancements

* Add dsp ingest asset info resolution (DEV-3147) ([#2973](https://github.com/dasch-swiss/dsp-api/issues/2973)) ([c081ba8](https://github.com/dasch-swiss/dsp-api/commit/c081ba8442365903d1eb69b32a645f8b6c14c065))
* Add generating OpenApi yamls for the admin api ([#2983](https://github.com/dasch-swiss/dsp-api/issues/2983)) ([503b742](https://github.com/dasch-swiss/dsp-api/commit/503b7422248ca2638df0eface3aa569f409612d4))
* Add support to load knora-ontologies in the docker-compose stack ([#3002](https://github.com/dasch-swiss/dsp-api/issues/3002)) ([32bf7cc](https://github.com/dasch-swiss/dsp-api/commit/32bf7cc991880aa113385376c8385689f30183c5))
* Add watermark support (DEV-2993) (DEV-2991) ([#3003](https://github.com/dasch-swiss/dsp-api/issues/3003)) ([7637cb3](https://github.com/dasch-swiss/dsp-api/commit/7637cb31aa61df4d1ccb3d58632430a983a47fec))
* Make Sipi handling optional during FileValue creation (Dev-2945) ([#2960](https://github.com/dasch-swiss/dsp-api/issues/2960)) ([82ebce4](https://github.com/dasch-swiss/dsp-api/commit/82ebce45bd0679b799dece735b13588447e8d54c))


### Bug Fixes

* Allow all mime types in API that are returned by Ingest (DEV-3163) ([#2994](https://github.com/dasch-swiss/dsp-api/issues/2994)) ([1ea69a4](https://github.com/dasch-swiss/dsp-api/commit/1ea69a472db1a78c318a517f4c410c313e285632))
* Fix UserIri and allow existing values (DEV-3194) ([#2997](https://github.com/dasch-swiss/dsp-api/issues/2997)) ([ecf9c0a](https://github.com/dasch-swiss/dsp-api/commit/ecf9c0af91cb06c72df1da0a93212eae8fe9f47b))
* Let DspIngestClientLive get a fresh jwt for each request ([#2988](https://github.com/dasch-swiss/dsp-api/issues/2988)) ([31df947](https://github.com/dasch-swiss/dsp-api/commit/31df9473b385a0c2ed702ef28bfba348938d45fb))

## [30.6.0](https://github.com/dasch-swiss/dsp-api/compare/v30.5.2...v30.6.0) (2023-12-06)


### Maintenance

* Bump Sipi version to 3.8.7 ([#2951](https://github.com/dasch-swiss/dsp-api/issues/2951)) ([5b3436b](https://github.com/dasch-swiss/dsp-api/commit/5b3436bb3ba0531b97a11d98eba865fb5f51ec55))
* Dependency updates ([#2956](https://github.com/dasch-swiss/dsp-api/issues/2956)) ([1e14a88](https://github.com/dasch-swiss/dsp-api/commit/1e14a880b882ed696ec77c9ecf5e56fbf90cb21c))
* Minor dependency updates ([#2955](https://github.com/dasch-swiss/dsp-api/issues/2955)) ([8c2afcd](https://github.com/dasch-swiss/dsp-api/commit/8c2afcdbb20ca6250528844190577d57c809ef0c))
* Patch dependency updates ([#2954](https://github.com/dasch-swiss/dsp-api/issues/2954)) ([1c37768](https://github.com/dasch-swiss/dsp-api/commit/1c37768ec020d927bad328958c6cbb586e969e23))
* Simplify RDF handling ([#2952](https://github.com/dasch-swiss/dsp-api/issues/2952)) ([25099ef](https://github.com/dasch-swiss/dsp-api/commit/25099ef5aeaf412fd9b9f3baa7d3f9cbae1e9f8f))
* Update apache-jena-fuseki to v2.1.4 ([#2959](https://github.com/dasch-swiss/dsp-api/issues/2959)) ([a8a7c61](https://github.com/dasch-swiss/dsp-api/commit/a8a7c61fb685817504798898205de83ef5eecc3c))


### Documentation

* Clarify setting of restricted view of images (DEV-2961) ([#2950](https://github.com/dasch-swiss/dsp-api/issues/2950)) ([e4ca484](https://github.com/dasch-swiss/dsp-api/commit/e4ca484194a98a2b540ab0490c81fe4630456974))


### Enhancements

* Add http metrics for gravsearch endpoints (DEV-2936) ([#2946](https://github.com/dasch-swiss/dsp-api/issues/2946)) ([7ca5946](https://github.com/dasch-swiss/dsp-api/commit/7ca5946cac968123bd11df328997b210d1ace0c7))
* Add http metrics to all search endpoints by migrating to tapir DEV-2936 ([#2958](https://github.com/dasch-swiss/dsp-api/issues/2958)) ([20f8d5c](https://github.com/dasch-swiss/dsp-api/commit/20f8d5ce77b80e1d9303f730cd545b17fa471089))

## [30.5.2](https://github.com/dasch-swiss/dsp-api/compare/v30.5.1...v30.5.2) (2023-11-22)


### Maintenance

* Bump Sipi version to 3.8.5 ([#2942](https://github.com/dasch-swiss/dsp-api/issues/2942)) ([8f35d81](https://github.com/dasch-swiss/dsp-api/commit/8f35d8133715ccf2d2f53ec26df3cc2b44ff4371))
* Bump Sipi version to 3.8.6 ([#2947](https://github.com/dasch-swiss/dsp-api/issues/2947)) ([34b74bf](https://github.com/dasch-swiss/dsp-api/commit/34b74bfb682e9ad6961da913f108d24e0c70eacb))
* **docker-compose:** Bump app version to 11.1.0 ([#2926](https://github.com/dasch-swiss/dsp-api/issues/2926)) ([b39e9f3](https://github.com/dasch-swiss/dsp-api/commit/b39e9f3a230ecbcce8a72a3dcd6f04c6d3034025))
* Inline some UuidUtil functions and reduce deprecation warnings ([#2934](https://github.com/dasch-swiss/dsp-api/issues/2934)) ([52d1efa](https://github.com/dasch-swiss/dsp-api/commit/52d1efa3a4540cdb113875279205e36ccb9c9d46))
* **knora-sipi:** Remove cron and custom entrypoint ([#2940](https://github.com/dasch-swiss/dsp-api/issues/2940)) ([ef714c1](https://github.com/dasch-swiss/dsp-api/commit/ef714c1918d290189a0f96453d9622ff34e5148b))
* Major dependency updates ([#2932](https://github.com/dasch-swiss/dsp-api/issues/2932)) ([0624380](https://github.com/dasch-swiss/dsp-api/commit/06243800c8059917a6f22de3e1559c4c06daf251))
* Minor dependency updates ([#2931](https://github.com/dasch-swiss/dsp-api/issues/2931)) ([86c926a](https://github.com/dasch-swiss/dsp-api/commit/86c926a95ab3c1342fda65e445fb82462d3c8b93))
* Move project related value objects to admin.domain.model package and cleanup code ([#2923](https://github.com/dasch-swiss/dsp-api/issues/2923)) ([57c6ac2](https://github.com/dasch-swiss/dsp-api/commit/57c6ac2d719f65efcc8f716b40c18dd18e763db5))
* Move ProjectIri to KnoraProject ([#2944](https://github.com/dasch-swiss/dsp-api/issues/2944)) ([af95516](https://github.com/dasch-swiss/dsp-api/commit/af95516d5183979df623d688ccf322a6129b8325))
* Patch dependency updates ([#2930](https://github.com/dasch-swiss/dsp-api/issues/2930)) ([d8e13b7](https://github.com/dasch-swiss/dsp-api/commit/d8e13b74ef5bcfa81e46e39fb17df0bb9e0ffdb3))
* Prepare Scala 3 compatibility by adding -Xsource:3 compiler flag ([#2924](https://github.com/dasch-swiss/dsp-api/issues/2924)) ([ff9df5f](https://github.com/dasch-swiss/dsp-api/commit/ff9df5faae805928ff156b9b20ddb4e4ac5c42a3))
* Remove [@deprecation](https://github.com/deprecation) annotations ([#2937](https://github.com/dasch-swiss/dsp-api/issues/2937)) ([224eb3d](https://github.com/dasch-swiss/dsp-api/commit/224eb3dda3d0604d3075ec231eb25ae426fb5c16))
* Remove duplicate 'gravsearch' metrics ([#2936](https://github.com/dasch-swiss/dsp-api/issues/2936)) ([f11dfef](https://github.com/dasch-swiss/dsp-api/commit/f11dfef39bd7134a799f5895fd8eed9350d4ddb6))
* Remove MessageHandler from SearchResponder and call responder directly ([#2943](https://github.com/dasch-swiss/dsp-api/issues/2943)) ([ee8d09d](https://github.com/dasch-swiss/dsp-api/commit/ee8d09d8ff88fe3728565cce8d530f23b64dfc06))
* Remove redundancies in search by label queries ([#2933](https://github.com/dasch-swiss/dsp-api/issues/2933)) ([a333e34](https://github.com/dasch-swiss/dsp-api/commit/a333e346411feef176d5f2c3637ae2b7ab71947e))
* Replace spray json with zio-json for FileMetadataSipiResponse ([#2941](https://github.com/dasch-swiss/dsp-api/issues/2941)) ([20090dc](https://github.com/dasch-swiss/dsp-api/commit/20090dc460e766fef0b80002ebf6500e631a7925))
* Replace StringFormatter.validateProjectShortcode methods wi… ([#2935](https://github.com/dasch-swiss/dsp-api/issues/2935)) ([80561af](https://github.com/dasch-swiss/dsp-api/commit/80561af0521908af37b18ca08e4d243a9dea998e))
* Simplify and rename SipiService ([#2929](https://github.com/dasch-swiss/dsp-api/issues/2929)) ([0835301](https://github.com/dasch-swiss/dsp-api/commit/08353017d68590b0d1a871fdd8d96655ab449b98))
* Use KnoraRepo instead of MessageRelay in ResourcesResponderV2 ([#2927](https://github.com/dasch-swiss/dsp-api/issues/2927)) ([2358f23](https://github.com/dasch-swiss/dsp-api/commit/2358f23e5b9e51c9fac31a7a9fd488b32fa5c0da))


### Documentation

* Adjust Gravsearch documentation according to current state of code (DEV-2153) ([#2938](https://github.com/dasch-swiss/dsp-api/issues/2938)) ([6aa1990](https://github.com/dasch-swiss/dsp-api/commit/6aa1990d8e56bc0d8bdc008a04a6c6ed2f409133))


### Bug Fixes

* BEOL timeouts ([#2945](https://github.com/dasch-swiss/dsp-api/issues/2945)) ([f4a781b](https://github.com/dasch-swiss/dsp-api/commit/f4a781b14c6bb08c393585b67591f3ef02d7b7d4))
* Invalidate cached project information when adding an ontology to the project (DEV-2926) ([#2949](https://github.com/dasch-swiss/dsp-api/issues/2949)) ([d0700a2](https://github.com/dasch-swiss/dsp-api/commit/d0700a24706c97a883385570bfc8e8c326528c5c))

## [30.5.1](https://github.com/dasch-swiss/dsp-api/compare/v30.5.0...v30.5.1) (2023-11-09)


### Maintenance

* Bump sipi version ([#2913](https://github.com/dasch-swiss/dsp-api/issues/2913)) ([303ca0f](https://github.com/dasch-swiss/dsp-api/commit/303ca0f78dfdc1158e5980fc4ba09346f6e9e349))
* Bump Sipi version to 3.8.3 ([#2917](https://github.com/dasch-swiss/dsp-api/issues/2917)) ([e4c587a](https://github.com/dasch-swiss/dsp-api/commit/e4c587a6ba453a8973b09fc9c208d2f16e538bab))
* Group dependency updates ([#2906](https://github.com/dasch-swiss/dsp-api/issues/2906)) ([8b08c74](https://github.com/dasch-swiss/dsp-api/commit/8b08c741ee6503a21aaf88f12760ee01a6515c78))
* Load ontologies when querying for KnoraProjects ([#2916](https://github.com/dasch-swiss/dsp-api/issues/2916)) ([21550ce](https://github.com/dasch-swiss/dsp-api/commit/21550ce88302ebbe7e718bf2fd79d23482d7a9ce))
* Patch updates ([#2910](https://github.com/dasch-swiss/dsp-api/issues/2910)) ([3e95d71](https://github.com/dasch-swiss/dsp-api/commit/3e95d71c29467ebd3bc981ffaab9dcafb6875970))
* **PRs:** Add 'perf' as allowed prefix for PR titles ([#2915](https://github.com/dasch-swiss/dsp-api/issues/2915)) ([8d08e35](https://github.com/dasch-swiss/dsp-api/commit/8d08e35edeb647ae8aea55900c602fe93cb19d4f))
* **release-please:** Add missing PR title prefixes to the workflow ([#2918](https://github.com/dasch-swiss/dsp-api/issues/2918)) ([142fee0](https://github.com/dasch-swiss/dsp-api/commit/142fee02777bf8990a0ed92cfe2a681b23b231f6))
* Remove GravsearchQueryOptimisationFeature and simplify ([#2909](https://github.com/dasch-swiss/dsp-api/issues/2909)) ([a91f6f6](https://github.com/dasch-swiss/dsp-api/commit/a91f6f669d2517cc2667f0c59aa88e01de00116c))
* Replace MessageRelay with KnoraProjectRepo in OntologyResponderV2 ([#2920](https://github.com/dasch-swiss/dsp-api/issues/2920)) ([b093357](https://github.com/dasch-swiss/dsp-api/commit/b09335766c8d0d7da0e1524614d1755308cb574a))
* **scala-steward:** Improve dependency grouping ([#2919](https://github.com/dasch-swiss/dsp-api/issues/2919)) ([dbda1cc](https://github.com/dasch-swiss/dsp-api/commit/dbda1ccc6839d5da4fb3b6978c4a125c11c26a88))
* Update icu4j to v74.1 ([#2912](https://github.com/dasch-swiss/dsp-api/issues/2912)) ([77e144b](https://github.com/dasch-swiss/dsp-api/commit/77e144bda4150ac4c2e990255b054028f01036bb))
* Update sbt-javaagent to v0.1.8 ([#2911](https://github.com/dasch-swiss/dsp-api/issues/2911)) ([e17cda2](https://github.com/dasch-swiss/dsp-api/commit/e17cda29d60acb536cc62429375f786379b530f9))
* Update tapir to v1.8.4 ([#2922](https://github.com/dasch-swiss/dsp-api/issues/2922)) ([354662c](https://github.com/dasch-swiss/dsp-api/commit/354662c7fce0aea944412c0967b217bda4ddfb98))


### Bug Fixes

* Fix project name, description and keywords value objects (2892) ([#2908](https://github.com/dasch-swiss/dsp-api/issues/2908)) ([d1388bc](https://github.com/dasch-swiss/dsp-api/commit/d1388bce55523e6c4395d4c7f7d5f714ed256214))
* **performance:** Reverse order of topological sorting in Gravsearch queries ([#2914](https://github.com/dasch-swiss/dsp-api/issues/2914)) ([d81a88e](https://github.com/dasch-swiss/dsp-api/commit/d81a88e5045437445365d9faefd9c65408ccc21b))

## [30.5.0](https://github.com/dasch-swiss/dsp-api/compare/v30.4.2...v30.5.0) (2023-10-27)


### Enhancements

* **Gravsearch:** Enable ORDER BY external link (DEV-2704) ([#2902](https://github.com/dasch-swiss/dsp-api/issues/2902)) ([1b7e02a](https://github.com/dasch-swiss/dsp-api/commit/1b7e02a9ba30b917da596466dca42a45640b52d5))


### Bug Fixes

* Startup and keep instrumentation server running ([#2901](https://github.com/dasch-swiss/dsp-api/issues/2901)) ([a11af40](https://github.com/dasch-swiss/dsp-api/commit/a11af40805d8e90ae4ab1e13c6fcacdc6b305ce9))


### Maintenance

* Remove GitHub action which tests zio-http routes  ([#2903](https://github.com/dasch-swiss/dsp-api/issues/2903)) ([1999b22](https://github.com/dasch-swiss/dsp-api/commit/1999b221632a8094a74e55155831183987754eca))
* Remove/Fix some compiler warnings ([#2899](https://github.com/dasch-swiss/dsp-api/issues/2899)) ([cb5dec6](https://github.com/dasch-swiss/dsp-api/commit/cb5dec6b19049d239b2ab989bd19ac8151be64ec))
* Update dependencies ([#2905](https://github.com/dasch-swiss/dsp-api/issues/2905)) ([855eb02](https://github.com/dasch-swiss/dsp-api/commit/855eb02d13e9fd37af948780ffb9b0a4521bdc1e))

## [30.4.2](https://github.com/dasch-swiss/dsp-api/compare/v30.4.1...v30.4.2) (2023-10-23)


### Maintenance

* Add missing component to release please GitHub action ([#2896](https://github.com/dasch-swiss/dsp-api/issues/2896)) ([8751d52](https://github.com/dasch-swiss/dsp-api/commit/8751d5212329efa1a008e97ef6d55aa7f2982926))
* Update PR title template ([#2897](https://github.com/dasch-swiss/dsp-api/issues/2897)) ([3c3c45f](https://github.com/dasch-swiss/dsp-api/commit/3c3c45f63c54d565ac022231cba18b08a4527fe8))
* Update tapir-refined from 1.2.10 to 1.2.13 ([#2886](https://github.com/dasch-swiss/dsp-api/issues/2886)) ([05d519a](https://github.com/dasch-swiss/dsp-api/commit/05d519a15752364c46d8592534783d3bfd535bb5))
* Use correct syntax in release please configuration ([#2895](https://github.com/dasch-swiss/dsp-api/issues/2895)) ([e8eced4](https://github.com/dasch-swiss/dsp-api/commit/e8eced45f022059056afa1a1761f4bd2ac191014))

## [30.4.1](https://github.com/dasch-swiss/dsp-api/compare/v30.4.0...v30.4.1) (2023-10-17)


### Maintenance

* **docker:** Set container memory limits in local stack (DEV-2718) ([#2874](https://github.com/dasch-swiss/dsp-api/issues/2874)) ([783d4fd](https://github.com/dasch-swiss/dsp-api/commit/783d4fdd33110a3885d0ae2ebff5754c5412d3c8))
* Improve PR title check ([#2882](https://github.com/dasch-swiss/dsp-api/issues/2882)) ([6f4b962](https://github.com/dasch-swiss/dsp-api/commit/6f4b96248dd9876906c54b419f75c9178ba2e387))


### Documentation

* Remove invalid ProjectAdminOntologyAllPermission (DEV-2814) ([#2881](https://github.com/dasch-swiss/dsp-api/issues/2881)) ([1796d52](https://github.com/dasch-swiss/dsp-api/commit/1796d52a68085d47f351f405db680905f5ff8360))

## [30.4.0](https://github.com/dasch-swiss/dsp-api/compare/v30.3.0...v30.4.0) (2023-10-12)


### Enhancements

* add default value of projectRestrictedViewSize (DEV-2626) ([#2873](https://github.com/dasch-swiss/dsp-api/issues/2873)) ([ff4d3a1](https://github.com/dasch-swiss/dsp-api/commit/ff4d3a14f9c803e56b7b4d294e9f314e512ecf6f))
* Add maintenance service for fixing top-left dimension values DEV-2803 ([#2876](https://github.com/dasch-swiss/dsp-api/issues/2876)) ([82b715a](https://github.com/dasch-swiss/dsp-api/commit/82b715a3791ec295de49be168347c59557e04a5b))
* Add route that sets projectRestrictedViewSetting size (DEV-2304) ([#2794](https://github.com/dasch-swiss/dsp-api/issues/2794)) ([738ab1c](https://github.com/dasch-swiss/dsp-api/commit/738ab1ccd524d6cc52e6674676ecb74e4e875723))
* Introduce /admin/maintenance and expose fix top left maintenance action DEV-2805 ([#2877](https://github.com/dasch-swiss/dsp-api/issues/2877)) ([a6b8c2f](https://github.com/dasch-swiss/dsp-api/commit/a6b8c2f8210ea106e1cdfdb1804a46145b7ba1a2))


### Bug Fixes

* Improve performance for Gravsearch queries ([#2857](https://github.com/dasch-swiss/dsp-api/issues/2857)) ([86cc4f2](https://github.com/dasch-swiss/dsp-api/commit/86cc4f26f0ce93f7a0b51121e26a15890b7f815c))


### Maintenance

* Configure Scala Steward to produce PR with compatible title ([#2867](https://github.com/dasch-swiss/dsp-api/issues/2867)) ([fbbe5ec](https://github.com/dasch-swiss/dsp-api/commit/fbbe5ec792d0cfeb4581ad93d6fbcc85174d44c5))
* Do not log warn message for 405 and 404 status code responses ([#2854](https://github.com/dasch-swiss/dsp-api/issues/2854)) ([d9fd81c](https://github.com/dasch-swiss/dsp-api/commit/d9fd81ce523a80c15129392eb7b535ec1d4b6c01))
* Introduce tapir on Pekko ([#2870](https://github.com/dasch-swiss/dsp-api/issues/2870)) ([08accab](https://github.com/dasch-swiss/dsp-api/commit/08accabf8b0c5d02fe7147ffe44023878c39d047))
* Migrate secure admin/projects endpoints to Tapir ([#2872](https://github.com/dasch-swiss/dsp-api/issues/2872)) ([9f98f7e](https://github.com/dasch-swiss/dsp-api/commit/9f98f7e1d3872b2ff273f783b4374adbfeae2b79))
* Update dependencies DEV-2742 ([#2868](https://github.com/dasch-swiss/dsp-api/issues/2868)) ([8ba3bb5](https://github.com/dasch-swiss/dsp-api/commit/8ba3bb5c089a97249cf92b06101e2cf042c0b3ab))
* Update dependencies fuseki and app ([#2856](https://github.com/dasch-swiss/dsp-api/issues/2856)) ([8123dbd](https://github.com/dasch-swiss/dsp-api/commit/8123dbd4667abd6191a87efcf0b5f595cdeaa69e))
* Update Fuseki DEV-2743 ([#2869](https://github.com/dasch-swiss/dsp-api/issues/2869)) ([14f1911](https://github.com/dasch-swiss/dsp-api/commit/14f1911287ccbb819d5799b94f82d6b1242f07f9))
* update PR template ([#2878](https://github.com/dasch-swiss/dsp-api/issues/2878)) ([6c04101](https://github.com/dasch-swiss/dsp-api/commit/6c04101c3c4e9a9b39460c9e0748eadb04ef0468))
* Update spring-security-core to 6.1.4 ([#2865](https://github.com/dasch-swiss/dsp-api/issues/2865)) ([b75edaf](https://github.com/dasch-swiss/dsp-api/commit/b75edaf724c880ef1a4333523300468dcfa26308))


### Documentation

* remove inexisting pages from navigation bar ([#2871](https://github.com/dasch-swiss/dsp-api/issues/2871)) ([dd2dfe6](https://github.com/dasch-swiss/dsp-api/commit/dd2dfe61810bd3b1ad38731893e244ad15e30441))

## [30.3.0](https://github.com/dasch-swiss/dsp-api/compare/v30.2.1...v30.3.0) (2023-09-28)


### Enhancements

* update Shortname value object ([#2851](https://github.com/dasch-swiss/dsp-api/issues/2851)) ([35187ca](https://github.com/dasch-swiss/dsp-api/commit/35187ca32cb4c0314683009457fe32f3a1a091a3))


### Maintenance

* add GH action that checks PR title ([#2849](https://github.com/dasch-swiss/dsp-api/issues/2849)) ([e6c4b90](https://github.com/dasch-swiss/dsp-api/commit/e6c4b907c9ba5cd966a5940a4cc704f55aa2871c))
* Replace Akka with Pekko ([#2848](https://github.com/dasch-swiss/dsp-api/issues/2848)) ([d343d8e](https://github.com/dasch-swiss/dsp-api/commit/d343d8e87a3db8092e402f446429bedc6d21fdb6))
* Update and rename check-pr-title workflow ([#2852](https://github.com/dasch-swiss/dsp-api/issues/2852)) ([fde1faf](https://github.com/dasch-swiss/dsp-api/commit/fde1faf5b4722275d6910e0f06174fcbbaaaa2ae))

## [30.2.1](https://github.com/dasch-swiss/dsp-api/compare/v30.2.0...v30.2.1) (2023-09-15)


### Maintenance

* update dependencies ([#2836](https://github.com/dasch-swiss/dsp-api/issues/2836)) ([6642192](https://github.com/dasch-swiss/dsp-api/commit/6642192c616799bcca782b662993ee03fe246ca4))

## [30.2.0](https://github.com/dasch-swiss/dsp-api/compare/v30.1.2...v30.2.0) (2023-09-14)


### Enhancements

* SystemAdmins receive a token which is valid on the dps-ingest api ([#2835](https://github.com/dasch-swiss/dsp-api/issues/2835)) ([469f228](https://github.com/dasch-swiss/dsp-api/commit/469f228d85ee1f02246e09de32bddfc1f44854c2))


### Maintenance

* Remove deprecated methods on JsonLDObject ([#2832](https://github.com/dasch-swiss/dsp-api/issues/2832)) ([c8cf990](https://github.com/dasch-swiss/dsp-api/commit/c8cf990837ce51245fd616b9f677108dbf161152))
* Update db image in docker-compose and Dependencies ([#2833](https://github.com/dasch-swiss/dsp-api/issues/2833)) ([b0d48d0](https://github.com/dasch-swiss/dsp-api/commit/b0d48d010b194282c6cfb8dae47d32eb3de5192f))

## [30.1.2](https://github.com/dasch-swiss/dsp-api/compare/v30.1.1...v30.1.2) (2023-09-08)


### Maintenance

* Remove compiler warning stemming from -Wvalue-discard ([#2831](https://github.com/dasch-swiss/dsp-api/issues/2831)) ([9071204](https://github.com/dasch-swiss/dsp-api/commit/90712044d3bc1c1e32df73baf00f9ce898d36510))
* Remove type annotations which produce compiler warnings ([#2829](https://github.com/dasch-swiss/dsp-api/issues/2829)) ([c754042](https://github.com/dasch-swiss/dsp-api/commit/c75404288b4b048554fd4d8ccc374723930d92e3))
* Remove unused or dead code ([#2827](https://github.com/dasch-swiss/dsp-api/issues/2827)) ([36b835e](https://github.com/dasch-swiss/dsp-api/commit/36b835e82a76ecf01687b54bbdae410197ca4731))
* Update 'fuseki_request_duration' histogram bucket boundaries ([#2830](https://github.com/dasch-swiss/dsp-api/issues/2830)) ([b7bef4e](https://github.com/dasch-swiss/dsp-api/commit/b7bef4ef1cdd768693ab544db0a2874ede9e95aa))

## [30.1.1](https://github.com/dasch-swiss/dsp-api/compare/v30.1.0...v30.1.1) (2023-09-06)


### Maintenance

* Remove -HEAD from published docker tag when building a git tag ([#2825](https://github.com/dasch-swiss/dsp-api/issues/2825)) ([108c480](https://github.com/dasch-swiss/dsp-api/commit/108c48048624508c493a8acec0322bb1f484a883))

## [30.1.0](https://github.com/dasch-swiss/dsp-api/compare/v30.0.0...v30.1.0) (2023-09-06)


### Enhancements

* Add metrics to TriplestoreService SparqlQuery execution DEV-2627 ([#2823](https://github.com/dasch-swiss/dsp-api/issues/2823)) ([8ce554b](https://github.com/dasch-swiss/dsp-api/commit/8ce554bc3051799134ac86d23ae25f2ee241ef1c))


### Maintenance

* Filter "HEAD" as branch name when building a release on a chec… ([#2817](https://github.com/dasch-swiss/dsp-api/issues/2817)) ([818fb41](https://github.com/dasch-swiss/dsp-api/commit/818fb41ea81bda03669fff86353cbdcd3a521de2))
* Introduce typed queries Ask, Select, Construct, Update and remove TriplestoreMessageHandler ([#2816](https://github.com/dasch-swiss/dsp-api/issues/2816)) ([96c330d](https://github.com/dasch-swiss/dsp-api/commit/96c330d21d5e5bd74d7e8f50ba3515b039afa773))
* Speedup /projects endpoint ([#2824](https://github.com/dasch-swiss/dsp-api/issues/2824)) ([22d5146](https://github.com/dasch-swiss/dsp-api/commit/22d514677e8b073e3e6f13c0cb4c4516ed9c7e99))
* Update app in docker-compose ([#2821](https://github.com/dasch-swiss/dsp-api/issues/2821)) ([f124f85](https://github.com/dasch-swiss/dsp-api/commit/f124f855043443d355a6d07b6fb384361c7b4e24))
* Update Dependencies ([#2822](https://github.com/dasch-swiss/dsp-api/issues/2822)) ([198d570](https://github.com/dasch-swiss/dsp-api/commit/198d57058468be1037750c493eba1c2c00a43bb2))

## [30.0.0](https://github.com/dasch-swiss/dsp-api/compare/v29.1.3...v30.0.0) (2023-08-31)


### ⚠ BREAKING CHANGES

* remove experimental standoff route (DEV-2549) ([#2795](https://github.com/dasch-swiss/dsp-api/issues/2795))

### Bug Fixes

* allow ordering by label in Gravsearch (DEV-2546) ([#2798](https://github.com/dasch-swiss/dsp-api/issues/2798)) ([ca4553e](https://github.com/dasch-swiss/dsp-api/commit/ca4553e097e30cabdd250021ee14aa789d44ae47))


### Maintenance

* Cleanup TriplestoreService code ([#2804](https://github.com/dasch-swiss/dsp-api/issues/2804)) ([6278fba](https://github.com/dasch-swiss/dsp-api/commit/6278fba558fd03d4c44df374777230159ffa4a8b))
* Derive version from git tag DEV-2575 ([#2800](https://github.com/dasch-swiss/dsp-api/issues/2800)) ([5f612a8](https://github.com/dasch-swiss/dsp-api/commit/5f612a89cea59edec74e68bc7c9992c28ad4a5ee))
* remove experimental standoff route (DEV-2549) ([#2795](https://github.com/dasch-swiss/dsp-api/issues/2795)) ([246f1da](https://github.com/dasch-swiss/dsp-api/commit/246f1da04f372a2a1d7798ad3bc67c651ca270fd))
* Remove throws from OntologyResponderV2 DEV-2579  ([#2801](https://github.com/dasch-swiss/dsp-api/issues/2801)) ([b0694ad](https://github.com/dasch-swiss/dsp-api/commit/b0694ad082fd82bcd6e05c236f07cb999186891e))
* Remove throws from ResourceResponderV2 DEV-2580 ([#2802](https://github.com/dasch-swiss/dsp-api/issues/2802)) ([55d362d](https://github.com/dasch-swiss/dsp-api/commit/55d362d9f2900fb8dd9c16eaf1d678592e47df85))
* remove throws from values responder DEV-2568 ([#2799](https://github.com/dasch-swiss/dsp-api/issues/2799)) ([42ee838](https://github.com/dasch-swiss/dsp-api/commit/42ee83816eaae731bc8adfcbd444e4edb61f6206))

## [29.1.3](https://github.com/dasch-swiss/dsp-api/compare/v29.1.2...v29.1.3) (2023-08-16)


### Bug Fixes

* query-patterns-should-not-be-separated DEV-2473 ([#2786](https://github.com/dasch-swiss/dsp-api/issues/2786)) ([0aae817](https://github.com/dasch-swiss/dsp-api/commit/0aae8173ae6c2cf4a9cfa24728bab11e8c687ec4))


### Maintenance

* improve compiler warnings (DEV-1611) ([#2784](https://github.com/dasch-swiss/dsp-api/issues/2784)) ([00379ce](https://github.com/dasch-swiss/dsp-api/commit/00379ce69372dd9a482870ac96d6f242b4e22bc8))
* improve file path resolving logic for generated test data files ([#2783](https://github.com/dasch-swiss/dsp-api/issues/2783)) ([c2d6451](https://github.com/dasch-swiss/dsp-api/commit/c2d6451d9731cf55a6c81d49d56058b91798cfae))
* move integration tests to separate SBT project ([#2772](https://github.com/dasch-swiss/dsp-api/issues/2772)) ([321e2dc](https://github.com/dasch-swiss/dsp-api/commit/321e2dc3fe86bde7aebf5d35c53a1bdd84615534))
* **ProjectImportService:** improve logging ([#2781](https://github.com/dasch-swiss/dsp-api/issues/2781)) ([35ce421](https://github.com/dasch-swiss/dsp-api/commit/35ce42101eb44cffddc410adb87ae06c257a6b1a))
* Remove ValueUpdateRequestV2 and DeleteValueRequestV2 NO-TICKET ([#2779](https://github.com/dasch-swiss/dsp-api/issues/2779)) ([577e4ec](https://github.com/dasch-swiss/dsp-api/commit/577e4eccc66a9fb1e11d738b4126ba2e3a515e99))
* Speed up value creation and update DEV-2473 ([#2778](https://github.com/dasch-swiss/dsp-api/issues/2778)) ([5e5a3ea](https://github.com/dasch-swiss/dsp-api/commit/5e5a3ea4739d29a5cd5a30b36dad98d13dd95d57))
* update dependencies ([#2793](https://github.com/dasch-swiss/dsp-api/issues/2793)) ([eb85ba5](https://github.com/dasch-swiss/dsp-api/commit/eb85ba5ab02fd04398a455897dd52a31cd95d4ed))
* Use sttp client for dsp-ingest download ([#2777](https://github.com/dasch-swiss/dsp-api/issues/2777)) ([c431ccf](https://github.com/dasch-swiss/dsp-api/commit/c431ccf122b5dc4e740c7dc3721730ceebad8b71))


### Documentation

* minor Gravsearch docs fixes ([#2782](https://github.com/dasch-swiss/dsp-api/issues/2782)) ([35c87f4](https://github.com/dasch-swiss/dsp-api/commit/35c87f45d5c4638466606e97abf4b86ed8790e3d))

## [29.1.2](https://github.com/dasch-swiss/dsp-api/compare/v29.1.1...v29.1.2) (2023-08-02)


### Maintenance

* update dependencies ([#2770](https://github.com/dasch-swiss/dsp-api/issues/2770)) ([6e3857e](https://github.com/dasch-swiss/dsp-api/commit/6e3857e93f9f01e729b108603449f75c26382c0f))

## [29.1.1](https://github.com/dasch-swiss/dsp-api/compare/v29.1.0...v29.1.1) (2023-07-24)


### Maintenance

* add some OCI docker image labels to DSP-API for DataDog source code linking (INFRA-328) ([#2750](https://github.com/dasch-swiss/dsp-api/issues/2750)) ([b3296dc](https://github.com/dasch-swiss/dsp-api/commit/b3296dcf4fb2f6c6fa6920086f83c1a2ed9cee1b))
* bump Jena Fuseki version to 4.9.0 ([#2761](https://github.com/dasch-swiss/dsp-api/issues/2761)) ([92b3ca3](https://github.com/dasch-swiss/dsp-api/commit/92b3ca3fc5ffd9ba65399660f80751ea5d445ae5))
* fix expired token in SIPI test ([#2755](https://github.com/dasch-swiss/dsp-api/issues/2755)) ([fd1ce2b](https://github.com/dasch-swiss/dsp-api/commit/fd1ce2b650c2c2c67998bfb20989f1facd4d233f))
* reorganize test data ([#2757](https://github.com/dasch-swiss/dsp-api/issues/2757)) ([9b68d1c](https://github.com/dasch-swiss/dsp-api/commit/9b68d1cca4646c4ab6fe522ad73a5b87316665d1))
* Simplify GroupStatus model ([#2741](https://github.com/dasch-swiss/dsp-api/issues/2741)) ([0b6d102](https://github.com/dasch-swiss/dsp-api/commit/0b6d10222cb43d8ddec41fe0e55818871f3f9b1d))
* simplify test data in repository ([#2753](https://github.com/dasch-swiss/dsp-api/issues/2753)) ([a2a7fb7](https://github.com/dasch-swiss/dsp-api/commit/a2a7fb7ee671d9e93b3bfeb140db200739dbbe2a))
* tidy up scripts ([#2754](https://github.com/dasch-swiss/dsp-api/issues/2754)) ([8bb261f](https://github.com/dasch-swiss/dsp-api/commit/8bb261fc5bf2351fb6dbd96e8d3e1c20450155a9))
* Use JwtService to generate a jwt in SipiIT ([#2756](https://github.com/dasch-swiss/dsp-api/issues/2756)) ([70037b0](https://github.com/dasch-swiss/dsp-api/commit/70037b0801582f1c2ee4977736f9e4d8440362a2))

## [29.1.0](https://github.com/dasch-swiss/dsp-api/compare/v29.0.1...v29.1.0) (2023-07-06)


### Bug Fixes

* Align path variable for export and import routes to use Shortcode ([#2734](https://github.com/dasch-swiss/dsp-api/issues/2734)) ([8cc2c62](https://github.com/dasch-swiss/dsp-api/commit/8cc2c6220d63cf82fbebc805cf068fa266a406e5))
* Remove file path from temporaryUrl in upload response of Sipi ([#2737](https://github.com/dasch-swiss/dsp-api/issues/2737)) ([00e3b39](https://github.com/dasch-swiss/dsp-api/commit/00e3b39c67d36b0a1be8959a242006fd19b69f0f))
* Update dsp-ingest endpoint that moved to `projects` in DspIngestClient ([#2735](https://github.com/dasch-swiss/dsp-api/issues/2735)) ([592bfc8](https://github.com/dasch-swiss/dsp-api/commit/592bfc82ab1e6e45c5ca11fc287b74cb932a1784))


### Enhancements

* Dsp-ingest integration for import/export of projects DEV-2297 ([#2722](https://github.com/dasch-swiss/dsp-api/issues/2722)) ([12402f3](https://github.com/dasch-swiss/dsp-api/commit/12402f3ec2e3ceee845110d5c588568e28066afd))


### Maintenance

* Add docker compose configuration for api accessing ingest ([#2736](https://github.com/dasch-swiss/dsp-api/issues/2736)) ([6ef3d17](https://github.com/dasch-swiss/dsp-api/commit/6ef3d17cd172e6f71bc15da249da24bb4be4becc))
* Introduce JwtConfig and expose as layer ([#2719](https://github.com/dasch-swiss/dsp-api/issues/2719)) ([5737e18](https://github.com/dasch-swiss/dsp-api/commit/5737e18487e498daa25e50961e5c0a56d5aa5c26))
* optimize isEntityInUse queries, use ASK ([#2739](https://github.com/dasch-swiss/dsp-api/issues/2739)) ([0cfa3d4](https://github.com/dasch-swiss/dsp-api/commit/0cfa3d4cb20cb17b5e3456a7457d3cc090d6cdd0))
* Remove ontology responsibility from AppRouter ([#2740](https://github.com/dasch-swiss/dsp-api/issues/2740)) ([69f0d67](https://github.com/dasch-swiss/dsp-api/commit/69f0d67dc2b48314bbdafd5079be2e9edc6950a8))
* Rename Shortcode everywhere and use its type in KnoraProject property (NO-TICKET) ([#2724](https://github.com/dasch-swiss/dsp-api/issues/2724)) ([f01c319](https://github.com/dasch-swiss/dsp-api/commit/f01c319ec9d77af3d333a405f1b7b10b72657818))
* standarise shortname naming (NO-TICKET) ([#2733](https://github.com/dasch-swiss/dsp-api/issues/2733)) ([990030d](https://github.com/dasch-swiss/dsp-api/commit/990030d13343de8920990430e1fa7a0fa49c5392))
* **TriplestoreServiceLive:** minor improvements ([#2721](https://github.com/dasch-swiss/dsp-api/issues/2721)) ([d31ba01](https://github.com/dasch-swiss/dsp-api/commit/d31ba01931a3592a71992aaf817bcc658d805b27))
* update dependencies ([#2717](https://github.com/dasch-swiss/dsp-api/issues/2717)) ([ff712bf](https://github.com/dasch-swiss/dsp-api/commit/ff712bf0b5da47ede1920230a79140458dc559f0))
* Use Duration type for AppConfig properties (NO-TICKET) ([#2720](https://github.com/dasch-swiss/dsp-api/issues/2720)) ([2b2b551](https://github.com/dasch-swiss/dsp-api/commit/2b2b551c728961d7cebee185e82e68e94844c778))

## [29.0.1](https://github.com/dasch-swiss/dsp-api/compare/v29.0.0...v29.0.1) (2023-06-22)


### Bug Fixes

* Make Sipi handle multiple `KnoraAuthentication*` cookies correctly (DEV-2271) ([#2713](https://github.com/dasch-swiss/dsp-api/issues/2713)) ([1330d2b](https://github.com/dasch-swiss/dsp-api/commit/1330d2ba96b654e08314b42b5a9dbc668aba3d45))
* Multiple cookies are separated by `; ` not by `,` ([#2715](https://github.com/dasch-swiss/dsp-api/issues/2715)) ([c317efc](https://github.com/dasch-swiss/dsp-api/commit/c317efce23f97df384ab7999037c517cc270592c))


### Maintenance

* Add dsp-ingest to docker-compose.yml  ([#2712](https://github.com/dasch-swiss/dsp-api/issues/2712)) ([64e72be](https://github.com/dasch-swiss/dsp-api/commit/64e72be3a11d13500b86e39afb559f8b6150122b))
* Add sipi auth tests for knora.json (NO-Ticket) ([#2711](https://github.com/dasch-swiss/dsp-api/issues/2711)) ([85a30a5](https://github.com/dasch-swiss/dsp-api/commit/85a30a55a1d442fe64a9063bbf8171ebd4f8d98c))
* fix invalid links in CHANGELOG (DEV-2251) ([#2699](https://github.com/dasch-swiss/dsp-api/issues/2699)) ([2419f58](https://github.com/dasch-swiss/dsp-api/commit/2419f58458e3edef32424597e9aa1b4a92f06d96))

## [29.0.0](https://github.com/dasch-swiss/dsp-api/compare/v28.3.0...v29.0.0) (2023-06-08)


### ⚠ BREAKING CHANGES

* deactivate API V1 routes (DEV-2223) ([#2685](https://github.com/dasch-swiss/dsp-api/issues/2685))

### Bug Fixes

* gravsearch and count queries include deleted resources for some queries with negation patterns (DEV-2189) ([#2682](https://github.com/dasch-swiss/dsp-api/issues/2682)) ([668a734](https://github.com/dasch-swiss/dsp-api/commit/668a734cd563f1bbe34fe2fa9dd4b4acabcf2332))


### Maintenance

* bump fuseki version to 4.8.0 ([#2696](https://github.com/dasch-swiss/dsp-api/issues/2696)) ([135da99](https://github.com/dasch-swiss/dsp-api/commit/135da99291161724142c1aedabee1887382ca238))
* merge or move UUID related methods (DEV-2192) ([#2697](https://github.com/dasch-swiss/dsp-api/issues/2697)) ([93f7088](https://github.com/dasch-swiss/dsp-api/commit/93f7088f29a9831c51e7d310601cc2b9ca895981))
* remove remove SIPI file migration route (DEV-2180) ([#2683](https://github.com/dasch-swiss/dsp-api/issues/2683)) ([b2f0dff](https://github.com/dasch-swiss/dsp-api/commit/b2f0dff82d1aa5befe5e60193dd43b77b95825a5))


### Enhancements

* add export of assets (DEV-2106) ([#2668](https://github.com/dasch-swiss/dsp-api/issues/2668)) ([0be6991](https://github.com/dasch-swiss/dsp-api/commit/0be6991648699e2513aa8e107382b786ba632472))
* add import of trig file of export (DEV-2249) ([#2680](https://github.com/dasch-swiss/dsp-api/issues/2680)) ([6fb0e8c](https://github.com/dasch-swiss/dsp-api/commit/6fb0e8c9584dde9a914a19b6c6f2284b15fd64d8))
* deactivate API V1 routes (DEV-2223) ([#2685](https://github.com/dasch-swiss/dsp-api/issues/2685)) ([ee3cddc](https://github.com/dasch-swiss/dsp-api/commit/ee3cddc394eaaecf7dfe7c928b22dc22a7371d65))

## [28.3.0](https://github.com/dasch-swiss/dsp-api/compare/v28.2.0...v28.3.0) (2023-05-25)


### Bug Fixes

* add integration Test for Sipi and fix broken responses (NO-TICKET) ([#2675](https://github.com/dasch-swiss/dsp-api/issues/2675)) ([f8c3aa0](https://github.com/dasch-swiss/dsp-api/commit/f8c3aa0ddd8bf258196e053a9f34f59f882cb01f))
* Fix Sipi get file response if dsp-api responds with Not Found during permission check (NO-TICKET) ([#2677](https://github.com/dasch-swiss/dsp-api/issues/2677)) ([4e1c6c2](https://github.com/dasch-swiss/dsp-api/commit/4e1c6c2dbf9064cd20f1ac8ded43a7d8048b99d8))


### Enhancements

* Align authorization for all endpoints of knora-sipi (DEV-2175) ([#2669](https://github.com/dasch-swiss/dsp-api/issues/2669)) ([ff59664](https://github.com/dasch-swiss/dsp-api/commit/ff596644e42b1b28fc78ba57acabae26f2e2d4e2))
* **sipi:** add clean temp dir cronjob (DEV-2090) ([#2656](https://github.com/dasch-swiss/dsp-api/issues/2656)) ([7af1c27](https://github.com/dasch-swiss/dsp-api/commit/7af1c2734b1a5d5c28ce0bfd45dddcedb4e3661c))


### Maintenance

* add more gravsearch metrics ([#2666](https://github.com/dasch-swiss/dsp-api/issues/2666)) ([873eb46](https://github.com/dasch-swiss/dsp-api/commit/873eb46a5cea66b626618495efd8aea15ad99efb))
* add more tests for Sipi responses (NO-TICKET) ([#2679](https://github.com/dasch-swiss/dsp-api/issues/2679)) ([74f49ca](https://github.com/dasch-swiss/dsp-api/commit/74f49caa1d6da23e9ab83283c648c1822e5a03cd))
* Create license headers for all it files (NO-TICKET) ([#2676](https://github.com/dasch-swiss/dsp-api/issues/2676)) ([a97ec6b](https://github.com/dasch-swiss/dsp-api/commit/a97ec6b07636850c57923cd710b4c8ba20e8cd27))
* improve lucene handling in gravsearch (DEV-2148) ([#2667](https://github.com/dasch-swiss/dsp-api/issues/2667)) ([bf5d4be](https://github.com/dasch-swiss/dsp-api/commit/bf5d4be4578eb156ad44abd2d2d2962c98f9b1ba))
* merge duplicated StringFormatter and value objects methods part 1 (DEV-2046) ([#2672](https://github.com/dasch-swiss/dsp-api/issues/2672)) ([655590a](https://github.com/dasch-swiss/dsp-api/commit/655590ad2483633f69524311e5eb1b548bcc152b))
* remove deprecated StringFormatter methods ([#2658](https://github.com/dasch-swiss/dsp-api/issues/2658)) ([62eb63c](https://github.com/dasch-swiss/dsp-api/commit/62eb63cb48013aafece982a815aeaaa678ac8668))
* Remove GroupShortADM (NO-TICKET) ([#2674](https://github.com/dasch-swiss/dsp-api/issues/2674)) ([3676fbf](https://github.com/dasch-swiss/dsp-api/commit/3676fbf89614800191d9ad60107fc5f13d4416ca))
* Resolve compiler warning toObjsWithLang (NO-TICKET) ([#2671](https://github.com/dasch-swiss/dsp-api/issues/2671)) ([dc7e2c2](https://github.com/dasch-swiss/dsp-api/commit/dc7e2c21464d7157c7f239f2b8ec3edef5b0782f))
* **sipi:** increase healthcheck timeout and retries ([#2670](https://github.com/dasch-swiss/dsp-api/issues/2670)) ([5dd994d](https://github.com/dasch-swiss/dsp-api/commit/5dd994dcc4dd50468d0f2d045d0ce2d909bafacc))

## [28.2.0](https://github.com/dasch-swiss/dsp-api/compare/v28.1.2...v28.2.0) (2023-05-15)


### Bug Fixes

* Fix bad substitution in export-moving-image-frames.sh ([#2659](https://github.com/dasch-swiss/dsp-api/issues/2659)) ([9ee412c](https://github.com/dasch-swiss/dsp-api/commit/9ee412c1ec5a9ef7bfd5a013d0670d25621530b2))
* Use copy instead of move for Sipi file migration ([#2655](https://github.com/dasch-swiss/dsp-api/issues/2655)) ([1b8ffff](https://github.com/dasch-swiss/dsp-api/commit/1b8ffffbff0c55d54788a8b836d2cf0b710f6264))
* Use move for Sipi's file migration ([#2657](https://github.com/dasch-swiss/dsp-api/issues/2657)) ([da0a9b8](https://github.com/dasch-swiss/dsp-api/commit/da0a9b80b579611d4c3d77c66f94c46b0eef0e5d))


### Enhancements

* add dedicated export route and zip trig file DEV-2129 ([#2650](https://github.com/dasch-swiss/dsp-api/issues/2650)) ([12379aa](https://github.com/dasch-swiss/dsp-api/commit/12379aadcc161abfcd4e9ff862005b7a6214d5ce))
* Add new route to migrate files (DEV-1721) ([#2647](https://github.com/dasch-swiss/dsp-api/issues/2647)) ([971136f](https://github.com/dasch-swiss/dsp-api/commit/971136fdf1a9ee23315909dae22533e412baf420))
* Add support for new file structure within Sipi folders and move Sipi tmp directory cleanup to separate route (DEV-1715) ([#2621](https://github.com/dasch-swiss/dsp-api/issues/2621)) ([13e2a6f](https://github.com/dasch-swiss/dsp-api/commit/13e2a6f8581aa01ca2a50b452abd11767ad1202d))


### Maintenance

* add basic metrics to gravsearch routes (DEV-2150) ([#2661](https://github.com/dasch-swiss/dsp-api/issues/2661)) ([0a3cc8b](https://github.com/dasch-swiss/dsp-api/commit/0a3cc8bd78239506e89ed739201358c723977c6c))
* Add integration test for upload_without_processing route ([#2651](https://github.com/dasch-swiss/dsp-api/issues/2651)) ([24910a4](https://github.com/dasch-swiss/dsp-api/commit/24910a4b417f4a22f81cda70044370d44d3b900f))
* **ci:** add actuated ([#2652](https://github.com/dasch-swiss/dsp-api/issues/2652)) ([ab023bb](https://github.com/dasch-swiss/dsp-api/commit/ab023bb57be3ea939df1a9228b6c2c948d3569e2))
* decouple ConstructToConstructTransformer from WhereTransformer ([#2632](https://github.com/dasch-swiss/dsp-api/issues/2632)) ([e351592](https://github.com/dasch-swiss/dsp-api/commit/e3515925da45e2c10cf357ce25d1bcdd03fb39b7))
* extract rest and permission code from ProjectsResponderADM DEV-2106 ([#2644](https://github.com/dasch-swiss/dsp-api/issues/2644)) ([1ba0007](https://github.com/dasch-swiss/dsp-api/commit/1ba00070e088ca3c4e222e65ddea427942ae1b0a))
* Improve KnoraProject model  NO-TICKET ([#2648](https://github.com/dasch-swiss/dsp-api/issues/2648)) ([8d08abd](https://github.com/dasch-swiss/dsp-api/commit/8d08abd7a084a81e84f09a69141d9043a650411f))
* Increase max post size (DEV-2125) ([#2649](https://github.com/dasch-swiss/dsp-api/issues/2649)) ([bc6ffea](https://github.com/dasch-swiss/dsp-api/commit/bc6ffea79fa379fa526b8f30b947fa9bb04967d5))
* make construct transformer a service and move transformers to right package ([#2645](https://github.com/dasch-swiss/dsp-api/issues/2645)) ([4129856](https://github.com/dasch-swiss/dsp-api/commit/41298560ec20ba2fc7d4e7b2a7a37d9e39d71160))
* organize packages, cleanup and minor code improvements  DEV-2124 ([#2646](https://github.com/dasch-swiss/dsp-api/issues/2646)) ([a5b030f](https://github.com/dasch-swiss/dsp-api/commit/a5b030fec4c5c46cfe24a3f8f3895f8d21fef017))
* remove throws from ADM routes (DEV-2137) ([#2654](https://github.com/dasch-swiss/dsp-api/issues/2654)) ([7e24663](https://github.com/dasch-swiss/dsp-api/commit/7e2466358b28429690a2fa1a6c6164aec516f85f))
* remove throws from ListsResponderV1 & OntologyResponderV1 & ProjectsResponderV1 (DEV-1908) ([#2627](https://github.com/dasch-swiss/dsp-api/issues/2627)) ([5eaf212](https://github.com/dasch-swiss/dsp-api/commit/5eaf212095c51029646e4de1efbc3d8807a3f021))
* remove throws from ResourcesResponderV1 (DEV-2101) ([#2635](https://github.com/dasch-swiss/dsp-api/issues/2635)) ([5e72661](https://github.com/dasch-swiss/dsp-api/commit/5e726619d975a333591cbf9b30f857a333d17619))
* streamline db initialization make commands ([#2660](https://github.com/dasch-swiss/dsp-api/issues/2660)) ([82e53ee](https://github.com/dasch-swiss/dsp-api/commit/82e53ee532effc995835ae61aa6249c782f38e44))
* update dependencies ([#2642](https://github.com/dasch-swiss/dsp-api/issues/2642)) ([f4a1809](https://github.com/dasch-swiss/dsp-api/commit/f4a18095826224ae4682ed4d1229b37d2d262b74))
* ziofy UsersRouteADM DEV-2105 ([#2633](https://github.com/dasch-swiss/dsp-api/issues/2633)) ([4bb1770](https://github.com/dasch-swiss/dsp-api/commit/4bb1770e674916d0a8161f96f2deb6bfc5c2ee98))

## [28.1.2](https://github.com/dasch-swiss/dsp-api/compare/v28.1.1...v28.1.2) (2023-04-28)


### Bug Fixes

* querying all projects don't return system projects ([#2607](https://github.com/dasch-swiss/dsp-api/issues/2607)) ([68e88d9](https://github.com/dasch-swiss/dsp-api/commit/68e88d9775a0441d91102e03f687906d30b69fb9))
* search by label produces timeouts if too many resources match (DEV-2043) ([#2591](https://github.com/dasch-swiss/dsp-api/issues/2591)) ([78479d3](https://github.com/dasch-swiss/dsp-api/commit/78479d3dffd233e0e0478c1bfcae9e8006c85171))


### Documentation

* Add subproperty documentation to the cardinalities check (DEV-2039) ([#2603](https://github.com/dasch-swiss/dsp-api/issues/2603)) ([e39cc85](https://github.com/dasch-swiss/dsp-api/commit/e39cc85b237c703286cc4f074d5f645ca9c74fd0))


### Maintenance

* Add make command to init db from dev server (DEV-1989) ([#2574](https://github.com/dasch-swiss/dsp-api/issues/2574)) ([ab6dcce](https://github.com/dasch-swiss/dsp-api/commit/ab6dcce7d7de182d11ee8c4293e381d0d3b82846))
* Extract methods from UpdateResourceMetadataRequestV2#fromJsonLD (NO-TICKET) ([#2626](https://github.com/dasch-swiss/dsp-api/issues/2626)) ([11fc9db](https://github.com/dasch-swiss/dsp-api/commit/11fc9db3f595a5c53ca7cf7212e420995654966c))
* Extract standoff related functions from StringFormatter (NO-TICKET) ([#2609](https://github.com/dasch-swiss/dsp-api/issues/2609)) ([dbfb86e](https://github.com/dasch-swiss/dsp-api/commit/dbfb86e4e90a9245d56a256a69035c5dfaae7259))
* improve export-moving-images-frames ([#2615](https://github.com/dasch-swiss/dsp-api/issues/2615)) ([680f286](https://github.com/dasch-swiss/dsp-api/commit/680f286c7de9df2cc95277ec40d0f0a9e7fd7a43))
* move Gravsearch SPARQL transformers to separate package ([#2614](https://github.com/dasch-swiss/dsp-api/issues/2614)) ([3846c38](https://github.com/dasch-swiss/dsp-api/commit/3846c38174ad1af674de2976314e8aa2a89a157b))
* remove dsp-shared project (DEV-2045) ([#2619](https://github.com/dasch-swiss/dsp-api/issues/2619)) ([772e77c](https://github.com/dasch-swiss/dsp-api/commit/772e77c6ea3a3794269050108bc8b37ce3dbe067))
* remove errorFun from IRI related methods (DEV-1996) ([#2585](https://github.com/dasch-swiss/dsp-api/issues/2585)) ([12670fb](https://github.com/dasch-swiss/dsp-api/commit/12670fb9c4849bd74a200c8c2c42fa522957f3dd))
* remove intermediate interfaces from query transformers (DEV-2077) ([#2610](https://github.com/dasch-swiss/dsp-api/issues/2610)) ([954677b](https://github.com/dasch-swiss/dsp-api/commit/954677b0855f2b96a48d04c8781854b004b17620))
* remove knora explicit graph ([#2623](https://github.com/dasch-swiss/dsp-api/issues/2623)) ([95c55e7](https://github.com/dasch-swiss/dsp-api/commit/95c55e75de52c844b9437a3913b282b8eee2ed28))
* remove more intermediate interfaces (DEV-2078) ([#2612](https://github.com/dasch-swiss/dsp-api/issues/2612)) ([2f33878](https://github.com/dasch-swiss/dsp-api/commit/2f338780085119065fc9595f1aeac743199a8811))
* remove throws from health route and route utils ([#2584](https://github.com/dasch-swiss/dsp-api/issues/2584)) ([fba1b2f](https://github.com/dasch-swiss/dsp-api/commit/fba1b2f530faae482e9d8cba1b4ced57fe110380))
* remove throws from UsersResponderV1 (DEV-2102) ([#2629](https://github.com/dasch-swiss/dsp-api/issues/2629)) ([e31f846](https://github.com/dasch-swiss/dsp-api/commit/e31f8467ac43b40d3b7933b3eccffba03eb24c60))
* remove upload_for_processing route ([#2616](https://github.com/dasch-swiss/dsp-api/issues/2616)) ([4562a4a](https://github.com/dasch-swiss/dsp-api/commit/4562a4a054b99149c4fca3f0722c36f1fe3b8178))
* Remove warnings by using non deprecated zio.logging functions ([#2606](https://github.com/dasch-swiss/dsp-api/issues/2606)) ([04ad6bb](https://github.com/dasch-swiss/dsp-api/commit/04ad6bbd906d2ad2003c9f9eec41b07add4ca29b))
* rename gravsearch related variables ([#2618](https://github.com/dasch-swiss/dsp-api/issues/2618)) ([b975d01](https://github.com/dasch-swiss/dsp-api/commit/b975d01d79e3f17f3e46515f44175edac5af791f))
* rename gravsearch utils (DEV-2074) ([#2608](https://github.com/dasch-swiss/dsp-api/issues/2608)) ([99acc8c](https://github.com/dasch-swiss/dsp-api/commit/99acc8c8ba375ca429997ca0b5bda89e21992ed9))
* rework removing of type annotations (DEV-2079) ([#2611](https://github.com/dasch-swiss/dsp-api/issues/2611)) ([461b0b6](https://github.com/dasch-swiss/dsp-api/commit/461b0b6b89737e2565e70581878de932755c0137))
* streamline gravsearch type inspection ([#2605](https://github.com/dasch-swiss/dsp-api/issues/2605)) ([f6e9eda](https://github.com/dasch-swiss/dsp-api/commit/f6e9eda83a2da86a93f39ce761d629e4dd579aa3))
* streamline SPARQL transformation ([#2624](https://github.com/dasch-swiss/dsp-api/issues/2624)) ([c616581](https://github.com/dasch-swiss/dsp-api/commit/c616581ee0ad51c4a8bd4e1c84b667676deebb9d))
* update dependencies ([#2602](https://github.com/dasch-swiss/dsp-api/issues/2602)) ([474b23c](https://github.com/dasch-swiss/dsp-api/commit/474b23c5faa37e9aaeea6eda679e537d0866ef1f))
* ziofy AuthenticationRouteV2 * ListsRouteV2 * StandoffRouteV2 (DEV-2050) ([#2589](https://github.com/dasch-swiss/dsp-api/issues/2589)) ([cc4b7ba](https://github.com/dasch-swiss/dsp-api/commit/cc4b7ba4100bff70d0b21f40f407af369c494cb2))
* ziofy JsonLDObject accessor methods (DEV-2084) ([#2613](https://github.com/dasch-swiss/dsp-api/issues/2613)) ([666ddcf](https://github.com/dasch-swiss/dsp-api/commit/666ddcf112fb4c6c56afbe9ee46f44dc7f9698b0))
* ziofy OntologiesRouteV2 (DEV-2052) ([#2593](https://github.com/dasch-swiss/dsp-api/issues/2593)) ([c472ff7](https://github.com/dasch-swiss/dsp-api/commit/c472ff73bcdaf77bb2b575474f967c72bdfcd813))
* ziofy ProjectRouteADM (DEV-2104) ([#2630](https://github.com/dasch-swiss/dsp-api/issues/2630)) ([edfb127](https://github.com/dasch-swiss/dsp-api/commit/edfb127ab214552b4e2ffcddf9ce26e60793158c))
* ziofy ResourcesRouteV1 (DEV-2035) ([#2587](https://github.com/dasch-swiss/dsp-api/issues/2587)) ([e36605d](https://github.com/dasch-swiss/dsp-api/commit/e36605d217f3be0e8bdc22d0ab996f92c8cc72ad))
* ziofy ResourcesRouteV2 (DEV-2091) ([#2625](https://github.com/dasch-swiss/dsp-api/issues/2625)) ([7285b3c](https://github.com/dasch-swiss/dsp-api/commit/7285b3c24823707b3f3df3adab9d8c89fe545971))
* ziofy RouteUtilV1 and change deprecated code (DEV-2079) ([#2628](https://github.com/dasch-swiss/dsp-api/issues/2628)) ([3dacbf4](https://github.com/dasch-swiss/dsp-api/commit/3dacbf44052921b1cf5b523716cc2b88ce511900))
* ziofy SearchRouteV2 DEV-2088 ([#2622](https://github.com/dasch-swiss/dsp-api/issues/2622)) ([3105996](https://github.com/dasch-swiss/dsp-api/commit/3105996961c833177d3b385478d66505a2210fe0))
* ziofy ValuesRouteV2 (DEV-2051) ([#2604](https://github.com/dasch-swiss/dsp-api/issues/2604)) ([b3f15db](https://github.com/dasch-swiss/dsp-api/commit/b3f15db66518395b01f5877e510f6d86e9a23547))

## [28.1.1](https://github.com/dasch-swiss/dsp-api/compare/v28.1.0...v28.1.1) (2023-04-13)


### Bug Fixes

* cardinality issues on subclasses after adding cardinalities to superclass (DEV-2026) ([#2572](https://github.com/dasch-swiss/dsp-api/issues/2572)) ([20a243b](https://github.com/dasch-swiss/dsp-api/commit/20a243b699ca99a8815689bf27a10f391297b21f))
* Gravsearch wrongly finds no results, if a query can be optimized down to only negations (DEV-1980) ([#2576](https://github.com/dasch-swiss/dsp-api/issues/2576)) ([0612b9a](https://github.com/dasch-swiss/dsp-api/commit/0612b9a6b76e7959407436eaad50f3761d9d1bec))
* use 400 instead of 500 for invalid input in fulltext search (DEV-1829) ([#2557](https://github.com/dasch-swiss/dsp-api/issues/2557)) ([51acceb](https://github.com/dasch-swiss/dsp-api/commit/51accebd256935fb8fa7df419dc3159155b6dbda))


### Maintenance

* add webhook trigger for DEV deployment to workflow (INFRA-240) ([#2577](https://github.com/dasch-swiss/dsp-api/issues/2577)) ([58304f6](https://github.com/dasch-swiss/dsp-api/commit/58304f68258a3ca2fea29cc2ea1997d163bceb07))
* distribute V2 value functions to proper objects ([#2582](https://github.com/dasch-swiss/dsp-api/issues/2582)) ([fb6cbbc](https://github.com/dasch-swiss/dsp-api/commit/fb6cbbc3930d8e080e49961e1d90e82e2ba801b3))
* fix docker-publish workflow output step failing ([#2590](https://github.com/dasch-swiss/dsp-api/issues/2590)) ([7e29290](https://github.com/dasch-swiss/dsp-api/commit/7e292905e3d676c9e3f816fabb4e15b6c085cc04))
* fix string returned by docker-image-tag containing special control characters ([#2592](https://github.com/dasch-swiss/dsp-api/issues/2592)) ([ebee7d6](https://github.com/dasch-swiss/dsp-api/commit/ebee7d6e04bb38a8c597a4e5be64b00b7045595b))
* pulish sipi images on each commit on main (DEV-1997) ([#2588](https://github.com/dasch-swiss/dsp-api/issues/2588)) ([727911d](https://github.com/dasch-swiss/dsp-api/commit/727911d5b145fb040db6844102b9eddaa7f123b5))
* remove CORS restriction from ZIO-HTTP routes (DEV-2015) ([#2570](https://github.com/dasch-swiss/dsp-api/issues/2570)) ([f94bb82](https://github.com/dasch-swiss/dsp-api/commit/f94bb82ee1446eaccb579b89ef2d3ba22db8b72d))
* remove errorFun from value conversion and extract to ValuesValidator (DEV-1993) ([#2558](https://github.com/dasch-swiss/dsp-api/issues/2558)) ([6cd58e4](https://github.com/dasch-swiss/dsp-api/commit/6cd58e4ff8dbf3fd0d9dd5512aca4e6b1e816e9c))
* remove throwing from V1 Routes Assets, Authentication, Ckan ([#2580](https://github.com/dasch-swiss/dsp-api/issues/2580)) ([7cb0d33](https://github.com/dasch-swiss/dsp-api/commit/7cb0d3312cda771b5f1907840d05904156f090b9))
* remove throwing in V1 Lists Route (DEV-2033) ([#2579](https://github.com/dasch-swiss/dsp-api/issues/2579)) ([c64a41f](https://github.com/dasch-swiss/dsp-api/commit/c64a41fac8e06ebd3776c1b2a63eb945fb9f3150))
* remove throwing in V1 Projects Route (DEV-2037) ([#2581](https://github.com/dasch-swiss/dsp-api/issues/2581)) ([6b8bfc0](https://github.com/dasch-swiss/dsp-api/commit/6b8bfc06f86547f88f499484691d49e0ce4915b1))
* remove throws from V1 Search Responder(DEV-2038) ([#2583](https://github.com/dasch-swiss/dsp-api/issues/2583)) ([2e6361f](https://github.com/dasch-swiss/dsp-api/commit/2e6361f48a135f5b87e573dda5365407e61a2364))
* Return BadRequest in v1 values API if an expected parameter… ([#2561](https://github.com/dasch-swiss/dsp-api/issues/2561)) ([4a5a838](https://github.com/dasch-swiss/dsp-api/commit/4a5a838a94dcc51ddac458322bab93df70f60e38))
* update dependencies ([#2569](https://github.com/dasch-swiss/dsp-api/issues/2569)) ([644e085](https://github.com/dasch-swiss/dsp-api/commit/644e0856ffdd7a63cef1e5ad755b1cc00db418ab))
* upgrade Sipi base image to 2.8.1 DEV-2019 ([#2586](https://github.com/dasch-swiss/dsp-api/issues/2586)) ([8d88659](https://github.com/dasch-swiss/dsp-api/commit/8d886599d8179aedfa2b19ab6b14a765d114e8a4))
* ziofy ResourceTypesRouteV1 (DEV-2034) ([#2578](https://github.com/dasch-swiss/dsp-api/issues/2578)) ([31a8206](https://github.com/dasch-swiss/dsp-api/commit/31a8206a63217542707a23e673418b88ab882d36))
* ziofy StandoffRouteV1 (DEV-2031) ([#2575](https://github.com/dasch-swiss/dsp-api/issues/2575)) ([d739dfe](https://github.com/dasch-swiss/dsp-api/commit/d739dfedc8f4cae31daf36823c5740d2d0698bf3))
* ziofy UserRouteV1 (DEV-2028) ([#2573](https://github.com/dasch-swiss/dsp-api/issues/2573)) ([222f757](https://github.com/dasch-swiss/dsp-api/commit/222f757782af7dd8d00cb04486af305d30e0bd28))
* ziofy ValuesRouteV1 (DEV-2012) ([#2559](https://github.com/dasch-swiss/dsp-api/issues/2559)) ([0798fef](https://github.com/dasch-swiss/dsp-api/commit/0798fef04618781540140785bb58eabb52e5e624))

## [28.1.0](https://github.com/dasch-swiss/dsp-api/compare/v28.0.0...v28.1.0) (2023-03-29)


### Bug Fixes

* Allow setting a cardinality in a three tier class hierarchy (DEV-1927) ([#2542](https://github.com/dasch-swiss/dsp-api/issues/2542)) ([0dc76f0](https://github.com/dasch-swiss/dsp-api/commit/0dc76f00c0fd0003f387004114d1e8cc75a2d840))
* Apply correct DAOP after changeing them (remove its caching) DEV-1965 ([#2551](https://github.com/dasch-swiss/dsp-api/issues/2551)) ([72e5f92](https://github.com/dasch-swiss/dsp-api/commit/72e5f92ef007675158262d4a949f89f6be7111f7))


### Enhancements

* add separate route for local processing of files through sipi ([#2519](https://github.com/dasch-swiss/dsp-api/issues/2519)) ([042f806](https://github.com/dasch-swiss/dsp-api/commit/042f8063b7f7ad5b0b04c5052bf70ea91dc8b689))


### Documentation

* update Project IRI documentation (DEV-1786) ([#2539](https://github.com/dasch-swiss/dsp-api/issues/2539)) ([230fca5](https://github.com/dasch-swiss/dsp-api/commit/230fca50736668e5324c7e671e1d57ff4ca750ce))


### Maintenance

* add a make target for parametrised database dump and upload ([#2541](https://github.com/dasch-swiss/dsp-api/issues/2541)) ([94c38f2](https://github.com/dasch-swiss/dsp-api/commit/94c38f211122532320d3e0d9a5d7b723d9fa36e3))
* add docker container healthcheck for dsp-api (INFRA-93) ([#2549](https://github.com/dasch-swiss/dsp-api/issues/2549)) ([8bdc160](https://github.com/dasch-swiss/dsp-api/commit/8bdc160d268df38ead2c6c9c174839551ebed6ff))
* **CI:** pull all tags when checking out ([#2532](https://github.com/dasch-swiss/dsp-api/issues/2532)) ([fc3a891](https://github.com/dasch-swiss/dsp-api/commit/fc3a89161fcd8be4dd6ace823a42af8b13212caa))
* Publish a docker container for webapi and sipi on each commit t… ([#2553](https://github.com/dasch-swiss/dsp-api/issues/2553)) ([b6f2590](https://github.com/dasch-swiss/dsp-api/commit/b6f259055249705194cc50fda871786ed257b41e))
* Remove dead ZIOs from ProjectResponderADM and introduce project services (DEV-1998) ([#2534](https://github.com/dasch-swiss/dsp-api/issues/2534)) ([b5619c2](https://github.com/dasch-swiss/dsp-api/commit/b5619c2a17a3bf43115360c656b76fc8f81e7fc0))
* remove deprecated fuseki config ([#2552](https://github.com/dasch-swiss/dsp-api/issues/2552)) ([f6826fb](https://github.com/dasch-swiss/dsp-api/commit/f6826fb7c0832af8ad5a36eb6f4796e7448177da))
* Remove publishing sipi docker image because this build is broken (DEV-1848) ([#2556](https://github.com/dasch-swiss/dsp-api/issues/2556)) ([71f75fa](https://github.com/dasch-swiss/dsp-api/commit/71f75fa4ab669bad79f7125e974beb1cba3a4313))
* Remove unused code related to ziofied Responders (DEV-1958) ([#2543](https://github.com/dasch-swiss/dsp-api/issues/2543)) ([f40d6cb](https://github.com/dasch-swiss/dsp-api/commit/f40d6cbebc9c8d9f15be5db623df93349c64b173))
* run integration tests against akka and zio routes (DEV-1585) ([#2545](https://github.com/dasch-swiss/dsp-api/issues/2545)) ([e730ba4](https://github.com/dasch-swiss/dsp-api/commit/e730ba464e0530674c0b11dd5b11679d43fd0797))
* **StringFormatter:** move values related methods to separate file removing errorFun (DEV-1905) ([#2550](https://github.com/dasch-swiss/dsp-api/issues/2550)) ([ddcf912](https://github.com/dasch-swiss/dsp-api/commit/ddcf912ac03670b66ce236d94d768421dfe32b2b))
* ziofy Authenticator (DEV-1926) ([#2540](https://github.com/dasch-swiss/dsp-api/issues/2540)) ([9878529](https://github.com/dasch-swiss/dsp-api/commit/9878529653ad9f235e70264d149c10e9d4361c8f))
* ziofy ResourceUtilV1 (DEV-1967) ([#2546](https://github.com/dasch-swiss/dsp-api/issues/2546)) ([c6e0805](https://github.com/dasch-swiss/dsp-api/commit/c6e080538782fb7aa0b7c36fb18757bf7082acd8))
* ziofy ResourceUtilV2 (DEV-1963) ([#2544](https://github.com/dasch-swiss/dsp-api/issues/2544)) ([89eb033](https://github.com/dasch-swiss/dsp-api/commit/89eb0334f0f651dccadd700fb86d99bdfaa73fd0))
* ziofy RouteUtilADM (DEV-1968) ([#2547](https://github.com/dasch-swiss/dsp-api/issues/2547)) ([00b7070](https://github.com/dasch-swiss/dsp-api/commit/00b7070d5be417764e0db611a9bd509971de83ad))
* ziofy SearchResponderV2 and Gravsearch (DEV-1755) ([#2538](https://github.com/dasch-swiss/dsp-api/issues/2538)) ([e708fc3](https://github.com/dasch-swiss/dsp-api/commit/e708fc3179c2dd071a64c3d423ecf88ccdbadf69))
* ziofy ValuesResponderV2 (DEV-1757) ([#2536](https://github.com/dasch-swiss/dsp-api/issues/2536)) ([ca6f97a](https://github.com/dasch-swiss/dsp-api/commit/ca6f97af7feded2b50c23ddef0a000b5dc6936b7))

## [28.0.0](https://github.com/dasch-swiss/dsp-api/compare/v27.1.0...v28.0.0) (2023-03-17)


### ⚠ BREAKING CHANGES

* Allow special characters in full-text search (DEV-1712) ([#2441](https://github.com/dasch-swiss/dsp-api/issues/2441))

### Bug Fixes

* Allow special characters in full-text search (DEV-1712) ([#2441](https://github.com/dasch-swiss/dsp-api/issues/2441)) ([b3148a0](https://github.com/dasch-swiss/dsp-api/commit/b3148a0d47e467d244e51ead35a160721035687d))
* deleted properties in cardinalities should be included in the count query (DEV-1878) ([#2530](https://github.com/dasch-swiss/dsp-api/issues/2530)) ([9ae80fd](https://github.com/dasch-swiss/dsp-api/commit/9ae80fd83f9833256a43f1ecb84c78d1632b68c3))
* doSipiPostUpdate to evaluate provided task only once (NO-TICKET) ([#2521](https://github.com/dasch-swiss/dsp-api/issues/2521)) ([a3639c1](https://github.com/dasch-swiss/dsp-api/commit/a3639c129b1ca08701776b5a6ee4ff9b6082c31d))
* Invalidate the cache when changing the password (DEV-1814) ([#2511](https://github.com/dasch-swiss/dsp-api/issues/2511)) ([1cf4727](https://github.com/dasch-swiss/dsp-api/commit/1cf4727495fb6088addf6ae32c2d9eae1e602cf1))
* Replace invalid character in usernames ([#2510](https://github.com/dasch-swiss/dsp-api/issues/2510)) ([031c744](https://github.com/dasch-swiss/dsp-api/commit/031c7449220f0c7374167927af042d1c454066b7))
* Slow Gravsearch Queries are not being logged (DEV-1838) ([#2522](https://github.com/dasch-swiss/dsp-api/issues/2522)) ([fb254ad](https://github.com/dasch-swiss/dsp-api/commit/fb254ad400ceaa9513b05f1b556dd403ff8104d7))


### Documentation

* minor improvements to permissions documentation ([#2520](https://github.com/dasch-swiss/dsp-api/issues/2520)) ([e434f2c](https://github.com/dasch-swiss/dsp-api/commit/e434f2cdd95505d1eb2c4e51c8bfe89c71e13d90))


### Enhancements

* Add all instances which violate the new cardinality to response (DEV-1861) ([#2523](https://github.com/dasch-swiss/dsp-api/issues/2523)) ([5f22100](https://github.com/dasch-swiss/dsp-api/commit/5f22100eeaca5a9d7042533ddcd296af043e938a))
* Add new upload route to Sipi without processing (DEV-1700) ([#2457](https://github.com/dasch-swiss/dsp-api/issues/2457)) ([3cacc76](https://github.com/dasch-swiss/dsp-api/commit/3cacc76b84d199bc6f54e4b8e726fa5d0c4be2b5))
* **sipi:** add support for ODD and RNG file formats (DEV-1271) ([#2197](https://github.com/dasch-swiss/dsp-api/issues/2197)) ([4441035](https://github.com/dasch-swiss/dsp-api/commit/44410357838f0ab6248f286829313c88ebbdf397))


### Maintenance

* add JSON logging (DEV-931) ([#2506](https://github.com/dasch-swiss/dsp-api/issues/2506)) ([f3bbce3](https://github.com/dasch-swiss/dsp-api/commit/f3bbce3661d8cb9fbbef1729129743e6b9656ea9))
* add logger name to text logging (DEV-1826) ([#2514](https://github.com/dasch-swiss/dsp-api/issues/2514)) ([bcf83d2](https://github.com/dasch-swiss/dsp-api/commit/bcf83d2dfc714a794a15935abc9c675bb68bfe34))
* bump SIPI version (DEV-1797) ([#2507](https://github.com/dasch-swiss/dsp-api/issues/2507)) ([7e2dcd3](https://github.com/dasch-swiss/dsp-api/commit/7e2dcd3e29bd26375770284b78f8e463080aea0d))
* cleanup StringFormatter (NO-TICKET) ([#2517](https://github.com/dasch-swiss/dsp-api/issues/2517)) ([ca418aa](https://github.com/dasch-swiss/dsp-api/commit/ca418aa152c1f32bd2db9feded1ea07fa512050e))
* CORS fails if allowed origins contain upper case letter ([#2505](https://github.com/dasch-swiss/dsp-api/issues/2505)) ([de7337a](https://github.com/dasch-swiss/dsp-api/commit/de7337a71db353612dfe334261f2437bc98b6f95))
* remove dsp-main (NO-TICKET) ([#2513](https://github.com/dasch-swiss/dsp-api/issues/2513)) ([d7f2f19](https://github.com/dasch-swiss/dsp-api/commit/d7f2f196d5ed27227c6e955e3fa7a994a1dc7c27))
* Remove needless logging of all requests to /admin/projects (NO-TICKET) ([#2529](https://github.com/dasch-swiss/dsp-api/issues/2529)) ([3a01d87](https://github.com/dasch-swiss/dsp-api/commit/3a01d87c47158623fe007c5f18515713fc3acf9c))
* remove unused subprojects (NO-TICKET) ([#2531](https://github.com/dasch-swiss/dsp-api/issues/2531)) ([45b7632](https://github.com/dasch-swiss/dsp-api/commit/45b7632dea3b8c7ccc37b64ab9762c4a22f3d163))
* remove zio die from triplestore (NO-TICKET) ([#2509](https://github.com/dasch-swiss/dsp-api/issues/2509)) ([d5e0076](https://github.com/dasch-swiss/dsp-api/commit/d5e007699e833a1e1594e4673aa26bd4d3cd61b7))
* Replace CacheServiceManager (DEV-1798) ([#2503](https://github.com/dasch-swiss/dsp-api/issues/2503)) ([843d31d](https://github.com/dasch-swiss/dsp-api/commit/843d31d088b39731ac2fa32c8d03153cbc9480a7))
* Replace IIIFServiceManager (DEV-1799) ([#2502](https://github.com/dasch-swiss/dsp-api/issues/2502)) ([22e456b](https://github.com/dasch-swiss/dsp-api/commit/22e456b715e5bdb1f01c6427eff011196c12d93e))
* Replace TriplestoreServiceManager (DEV-1800) ([#2501](https://github.com/dasch-swiss/dsp-api/issues/2501)) ([211b601](https://github.com/dasch-swiss/dsp-api/commit/211b6019a6caf58448608d354b6232fba727eccc))
* ziofy Cache (DEV-1824) ([#2512](https://github.com/dasch-swiss/dsp-api/issues/2512)) ([1daeb55](https://github.com/dasch-swiss/dsp-api/commit/1daeb555a7eec8e30a7b5b06df11e1b98f3eaca9))
* ziofy CardinalityHandler and OntologyHelpers (NO-TICKET) ([#2500](https://github.com/dasch-swiss/dsp-api/issues/2500)) ([d6fa2c0](https://github.com/dasch-swiss/dsp-api/commit/d6fa2c03f98f0c38dfeea1c9f279581a43012e82))
* ziofy ontology responder v2 (DEV-1753) ([#2515](https://github.com/dasch-swiss/dsp-api/issues/2515)) ([3ac2379](https://github.com/dasch-swiss/dsp-api/commit/3ac2379951ac48a1508cae00854f8f39bdec255c))
* ziofy ResourcesResponderV1 (DEV-1747) ([#2486](https://github.com/dasch-swiss/dsp-api/issues/2486)) ([00ddc62](https://github.com/dasch-swiss/dsp-api/commit/00ddc624df0cc3c60cdf3d265a444bafc72b038a))
* ziofy ResourcesResponderV2 (DEV-1754) ([#2518](https://github.com/dasch-swiss/dsp-api/issues/2518)) ([e25284d](https://github.com/dasch-swiss/dsp-api/commit/e25284d48ff33135bc2fb1846c70eddbeba262c9))
* ziofy StandoffResponderV2 (DEV-1756) ([#2498](https://github.com/dasch-swiss/dsp-api/issues/2498)) ([402ea3f](https://github.com/dasch-swiss/dsp-api/commit/402ea3f984c3287f3b3281de5d65adbe4e87b278))

## [27.1.0](https://github.com/dasch-swiss/dsp-api/compare/v27.0.0...v27.1.0) (2023-03-03)


### Bug Fixes

* Filter out deleted subjects and objects when counting for cardinalities (DEV-1795) ([#2499](https://github.com/dasch-swiss/dsp-api/issues/2499)) ([60e1833](https://github.com/dasch-swiss/dsp-api/commit/60e183323762cf02e556d6257b05315e2682e90f))


### Documentation

* add high level overview of the current domain entities to the documentation (DEV-1416) ([#2431](https://github.com/dasch-swiss/dsp-api/issues/2431)) ([02db5ce](https://github.com/dasch-swiss/dsp-api/commit/02db5ce908b4ea516b302b1a9bd69062d94197b2))
* add missing documentation (DEV-1422) ([#2482](https://github.com/dasch-swiss/dsp-api/issues/2482)) ([9667f7a](https://github.com/dasch-swiss/dsp-api/commit/9667f7a9d59234ec9bdedc96d91df220dfa8f93f))


### Enhancements

* Add context for can set cardinalities failed responses (DEV-1768) ([#2471](https://github.com/dasch-swiss/dsp-api/issues/2471)) ([16c137e](https://github.com/dasch-swiss/dsp-api/commit/16c137e7065e5958620f4a1bf47152829701aad7))


### Maintenance

* Add MessageRelay as a preparation for enabling us to migrate responders to ZIO DEV-1728 ([#2453](https://github.com/dasch-swiss/dsp-api/issues/2453)) ([c61368a](https://github.com/dasch-swiss/dsp-api/commit/c61368a311992e05b9addc9040f4ebaf89db231f))
* add missing github-actions workflow ([#2463](https://github.com/dasch-swiss/dsp-api/issues/2463)) ([8983c95](https://github.com/dasch-swiss/dsp-api/commit/8983c954f73994a94231c6e9709633f47a011b26))
* improve finding all graphs ([#2470](https://github.com/dasch-swiss/dsp-api/issues/2470)) ([6de3c5d](https://github.com/dasch-swiss/dsp-api/commit/6de3c5d10312ae5b8e0de45f3bf392f078dfcbdd))
* Integrate zio-fied project responder in zio route DEV-1728 ([#2460](https://github.com/dasch-swiss/dsp-api/issues/2460)) ([1ed0175](https://github.com/dasch-swiss/dsp-api/commit/1ed0175a74319cb482271cc81903def854aca292))
* log request and user ID as log annotations (DEV-1233) ([#2466](https://github.com/dasch-swiss/dsp-api/issues/2466)) ([bec6fe6](https://github.com/dasch-swiss/dsp-api/commit/bec6fe68d4490d9110b0f68807ce065fe4ea1ef6))
* Move key frames extraction from store.lua to upload.lua (DEV-1716) ([#2454](https://github.com/dasch-swiss/dsp-api/issues/2454)) ([34924e2](https://github.com/dasch-swiss/dsp-api/commit/34924e213e83dac99d7ab023d5f5c0f8b591a8fc))
* update dependencies ([#2497](https://github.com/dasch-swiss/dsp-api/issues/2497)) ([d20b9ff](https://github.com/dasch-swiss/dsp-api/commit/d20b9ff7c1e5a1c95a1cffbfd1bb1c02d14d98c7))
* update SIPI version and adjust Lua scripts (DEV-1727) ([#2462](https://github.com/dasch-swiss/dsp-api/issues/2462)) ([9884539](https://github.com/dasch-swiss/dsp-api/commit/98845390c0bebb6727d83ed5fef228cc813ba3e7))
* ziofy CkanResponderV1  DEV-1743 ([#2473](https://github.com/dasch-swiss/dsp-api/issues/2473)) ([5a2d16c](https://github.com/dasch-swiss/dsp-api/commit/5a2d16c5dc3fab045f6332aae0d6c60adf974449))
* ziofy CkanResponderV1 & ListsResponderV1 (DEV-1743 DEV-1744) ([#2474](https://github.com/dasch-swiss/dsp-api/issues/2474)) ([34c2d95](https://github.com/dasch-swiss/dsp-api/commit/34c2d95a795edd8e164dc4a8120a2d630698959a))
* ziofy GroupsResponderADM DEV-1737 ([#2461](https://github.com/dasch-swiss/dsp-api/issues/2461)) ([44c5d46](https://github.com/dasch-swiss/dsp-api/commit/44c5d46792c72ffe539c7bf41189fbd3be209c48))
* ziofy ListsResponderADM (DEV-1738) ([#2467](https://github.com/dasch-swiss/dsp-api/issues/2467)) ([b5bd82b](https://github.com/dasch-swiss/dsp-api/commit/b5bd82bece212737db7c1e2c022ac50e0e32e710))
* ziofy ListsResponderV2 (DEV-1752) ([#2479](https://github.com/dasch-swiss/dsp-api/issues/2479)) ([28d5b48](https://github.com/dasch-swiss/dsp-api/commit/28d5b48a795380045397e045e5ebc498febbb4da))
* ziofy OntologyResponderV1 (DEV-1745) ([#2475](https://github.com/dasch-swiss/dsp-api/issues/2475)) ([f8344ff](https://github.com/dasch-swiss/dsp-api/commit/f8344fff6fbe4f602a9f3250a22c8ba4572a6673))
* ziofy PermissionsResponderADM  DEV-1739 ([#2468](https://github.com/dasch-swiss/dsp-api/issues/2468)) ([ba85b94](https://github.com/dasch-swiss/dsp-api/commit/ba85b94f787e529598bd929d043ec45bff0d3c73))
* Ziofy ProjectsResponderADM DEV-1728 ([#2459](https://github.com/dasch-swiss/dsp-api/issues/2459)) ([69c0640](https://github.com/dasch-swiss/dsp-api/commit/69c06403de863528822267bfadfbf4a5b29196cf))
* ziofy ProjectsResponderV1 (DEV-1746) ([#2476](https://github.com/dasch-swiss/dsp-api/issues/2476)) ([715c117](https://github.com/dasch-swiss/dsp-api/commit/715c117258668165a8e67b62576b4310d5c322ca))
* ziofy ResourceUtilV2 & PermissionUtilADM (NO-TICKET) ([#2485](https://github.com/dasch-swiss/dsp-api/issues/2485)) ([e2dcd43](https://github.com/dasch-swiss/dsp-api/commit/e2dcd43742d8e233394214608a5fee50c71a526e))
* ziofy SearchResponderV1 (DEV-1748) ([#2480](https://github.com/dasch-swiss/dsp-api/issues/2480)) ([7711a47](https://github.com/dasch-swiss/dsp-api/commit/7711a473d9c12aec58e6868445f1edbf44b35145))
* ziofy SipiResponderADM DEV-1740 ([#2469](https://github.com/dasch-swiss/dsp-api/issues/2469)) ([fcfdc39](https://github.com/dasch-swiss/dsp-api/commit/fcfdc39751928063804c1621160e17c9f0789141))
* ziofy StandoffResponderV1 (DEV-1749) ([#2495](https://github.com/dasch-swiss/dsp-api/issues/2495)) ([6a13eb0](https://github.com/dasch-swiss/dsp-api/commit/6a13eb0f27f19755964d16fe02711c7f7890cb5f))
* ziofy StandoffTagUtilV2 (NO-TICKET) ([#2481](https://github.com/dasch-swiss/dsp-api/issues/2481)) ([1daf98b](https://github.com/dasch-swiss/dsp-api/commit/1daf98bbc7840e992ac67b2dd5666bd815067553))
* ziofy StoresResponderADM DEV-1741 ([#2472](https://github.com/dasch-swiss/dsp-api/issues/2472)) ([991d5b9](https://github.com/dasch-swiss/dsp-api/commit/991d5b92e2d685b0a0432bcea5ea265f75728521))
* ziofy UsersResponderADM DEV-1742 ([#2465](https://github.com/dasch-swiss/dsp-api/issues/2465)) ([208087e](https://github.com/dasch-swiss/dsp-api/commit/208087ed48d427d6a9d04e31ef05e67b4decc9c3))
* ziofy UsersResponderV1 (DEV-1750) ([#2478](https://github.com/dasch-swiss/dsp-api/issues/2478)) ([e8112f8](https://github.com/dasch-swiss/dsp-api/commit/e8112f860c8d564bff939e932d92abc3658d4733))
* ziofy ValuesResponderV1 (DEV-1751) ([#2496](https://github.com/dasch-swiss/dsp-api/issues/2496)) ([9b68e89](https://github.com/dasch-swiss/dsp-api/commit/9b68e891bc62395eefbe5fef84bd7b69a51fbdb5))
* ziofy ValueUtilV1 (NO-TICKET) ([#2484](https://github.com/dasch-swiss/dsp-api/issues/2484)) ([4f38ac2](https://github.com/dasch-swiss/dsp-api/commit/4f38ac269fa3259cf0c4266aba662db4071067c8))

## [27.0.0](https://github.com/dasch-swiss/dsp-api/compare/v26.2.0...v27.0.0) (2023-02-16)


### ⚠ BREAKING CHANGES

* return empty list instead of an error on GET /admin/groups route (DEV-1599) ([#2439](https://github.com/dasch-swiss/dsp-api/issues/2439))

### Bug Fixes

* **CORS:** explicitly assign allowed CORS methods ([#2443](https://github.com/dasch-swiss/dsp-api/issues/2443)) ([99fe6fa](https://github.com/dasch-swiss/dsp-api/commit/99fe6facd7bfa3146b719a62c53aaadc80794e90))
* fix JVM metrics and logging DEV-1639 ([#2426](https://github.com/dasch-swiss/dsp-api/issues/2426)) ([97eb0fc](https://github.com/dasch-swiss/dsp-api/commit/97eb0fcf142be7b3c8427bfe2dfd8e7c580391b1))
* return empty list instead of an error on GET /admin/groups route (DEV-1599) ([#2439](https://github.com/dasch-swiss/dsp-api/issues/2439)) ([f966f7c](https://github.com/dasch-swiss/dsp-api/commit/f966f7c9b98ad4d04ad127dea84a8650ac2a4d6c))


### Enhancements

* expose GET /admin/projects/[ iri | shortname | shortcode ]/{iri | shortname | shortcode }/admin-members as ZIO HTTP route (DEV-1587) ([#2423](https://github.com/dasch-swiss/dsp-api/issues/2423)) ([d7c2cd6](https://github.com/dasch-swiss/dsp-api/commit/d7c2cd66615d7f657dcfea2145646fe0b61dd7c5))
* expose GET /admin/projects/[ iri | shortname | shortcode ]/{iri | shortname | shortcode }/members as ZIO HTTP route (DEV-1587)  ([#2422](https://github.com/dasch-swiss/dsp-api/issues/2422)) ([b5300b5](https://github.com/dasch-swiss/dsp-api/commit/b5300b5cf25eea28f873a13de49228ee177383e0))
* expose GET /admin/projects/[iri | shortname | shortcode]/{projectIri | shortname | shortcode}/RestrictedViewSettings as ZIO HTTP route (DEV-1587)  ([#2428](https://github.com/dasch-swiss/dsp-api/issues/2428)) ([8080951](https://github.com/dasch-swiss/dsp-api/commit/8080951d7f5a38cdea780d68b009ef0e96cca462))
* expose GET /admin/projects/iri/{projectIri}/Keywords as ZIO HTTP route (DEV-1587)  ([#2425](https://github.com/dasch-swiss/dsp-api/issues/2425)) ([3b86834](https://github.com/dasch-swiss/dsp-api/commit/3b86834471af5d1e73cc75446962dc2f02bf9f28))
* expose GET /admin/projects/Keywords as ZIO HTTP route (DEV-1587)  ([#2424](https://github.com/dasch-swiss/dsp-api/issues/2424)) ([39607a2](https://github.com/dasch-swiss/dsp-api/commit/39607a2bc52ed2de38706d3f2cbd6a0a5292a83f))


### Documentation

* fix broken links in docs and remove unused files ([#2433](https://github.com/dasch-swiss/dsp-api/issues/2433)) ([34df59d](https://github.com/dasch-swiss/dsp-api/commit/34df59dc290921fa570534e3d0ecc9e58566fec9))
* replace/canset cardinality documentation (DEV-1564 & DEV-1563) ([#2420](https://github.com/dasch-swiss/dsp-api/issues/2420)) ([adf1a34](https://github.com/dasch-swiss/dsp-api/commit/adf1a34b99f5b6abf9a85fb840e65343fb49b79d))


### Maintenance

* add 0.0.0.0 to allowed origins in config ([#2430](https://github.com/dasch-swiss/dsp-api/issues/2430)) ([9afd7a0](https://github.com/dasch-swiss/dsp-api/commit/9afd7a0d55360feea368bbf64048231ca6ac8ac9))
* add complete in-memory triple store implementation (DEV-628) ([#2432](https://github.com/dasch-swiss/dsp-api/issues/2432)) ([708c217](https://github.com/dasch-swiss/dsp-api/commit/708c21796a76cafab7ffe3f328af8c860fddf70b))
* Add more tests for the ZIO HTTP routes (DEV-1695) ([#2419](https://github.com/dasch-swiss/dsp-api/issues/2419)) ([84e2ead](https://github.com/dasch-swiss/dsp-api/commit/84e2ead596e57844e0647e0a1e0d881d7fe324a2))
* Clean-up ZIO HTTP routes and related code ([#2429](https://github.com/dasch-swiss/dsp-api/issues/2429)) ([1684718](https://github.com/dasch-swiss/dsp-api/commit/1684718149b48b889ee2e0498feb8990a664c5fd))
* cleanup remove unused shacl and redundant StringFormatter setup ([#2438](https://github.com/dasch-swiss/dsp-api/issues/2438)) ([293f6a3](https://github.com/dasch-swiss/dsp-api/commit/293f6a368c8993a8e7ebd51141eb5af16ded9485))
* **instrumentation:** expose ZIO-HTTP metrics (DEV-1714) ([#2452](https://github.com/dasch-swiss/dsp-api/issues/2452)) ([a76b6f9](https://github.com/dasch-swiss/dsp-api/commit/a76b6f9cd53be1b26019f35b66c1529ed54106e2))
* Rename ITTestDataFactory ([#2440](https://github.com/dasch-swiss/dsp-api/issues/2440)) ([dc8b4b5](https://github.com/dasch-swiss/dsp-api/commit/dc8b4b5aa15177795c73870b430f99c82b4677c3))
* update PR template and GH release action ([#2427](https://github.com/dasch-swiss/dsp-api/issues/2427)) ([65180ef](https://github.com/dasch-swiss/dsp-api/commit/65180eff2794af7101a21684fb2b67e4d168c158))

## [26.2.0](https://github.com/dasch-swiss/dsp-api/compare/v26.1.0...v26.2.0) (2023-02-02)


### Bug Fixes

* Search by label returns an Error when searching with a slash (DEV-1656) ([#2406](https://github.com/dasch-swiss/dsp-api/issues/2406)) ([bb02464](https://github.com/dasch-swiss/dsp-api/commit/bb0246468b43e2d42d33a95cd3d7405610aa9b33))
* Test file issue ([#2418](https://github.com/dasch-swiss/dsp-api/issues/2418)) ([78612e0](https://github.com/dasch-swiss/dsp-api/commit/78612e05fa2f43d007eb23f50a08bfb8a2502a3c))


### Maintenance

* cleanup Cache class, ie. scaladoc, renaming, code improvements ([#2411](https://github.com/dasch-swiss/dsp-api/issues/2411)) ([5efa7ac](https://github.com/dasch-swiss/dsp-api/commit/5efa7ac23747385ffbe159e34e3d127bec16be96))
* **deps:** change schedule of dependency updates check ([#2414](https://github.com/dasch-swiss/dsp-api/issues/2414)) ([a5c7a38](https://github.com/dasch-swiss/dsp-api/commit/a5c7a38449e3814a93281c93dd754bcddc87a2f2))
* **deps:** update scalafmt-core, kamon-core, kamon-scala-future ([#2412](https://github.com/dasch-swiss/dsp-api/issues/2412)) ([a02408a](https://github.com/dasch-swiss/dsp-api/commit/a02408a5a6eb45ae5dd353c7d6b9be48e176f331))
* enable publishing docker image in both arm64 and amd64 architectures (DEV-1684) ([#2410](https://github.com/dasch-swiss/dsp-api/issues/2410)) ([f224b24](https://github.com/dasch-swiss/dsp-api/commit/f224b24c768fb82cd050457085ffc798e513e276))
* rename ReplaceCardinalitiesRequestV2, remove old code, simplify and extract methods in OntologyResponder ([#2389](https://github.com/dasch-swiss/dsp-api/issues/2389)) ([5a4f4b6](https://github.com/dasch-swiss/dsp-api/commit/5a4f4b66e73d7655af52a269b341ea394cb6cfca))
* Replace Cardinality isStricterThan with isIncludedIn ([#2405](https://github.com/dasch-swiss/dsp-api/issues/2405)) ([229b362](https://github.com/dasch-swiss/dsp-api/commit/229b362f021c477a66cd6c7e63074195e4853ac0))
* update Scala to 2.13.10 ([#2415](https://github.com/dasch-swiss/dsp-api/issues/2415)) ([d501f59](https://github.com/dasch-swiss/dsp-api/commit/d501f59b59c62bee5016f0da7e1136e76b163959))
* upgrade dependencies ([#2404](https://github.com/dasch-swiss/dsp-api/issues/2404)) ([0d78030](https://github.com/dasch-swiss/dsp-api/commit/0d780304904e00cb4eeaf711f5872daf464a8eef))


### Enhancements

* add CORS to ZIO-HTTP routes (DEV-1619) ([#2390](https://github.com/dasch-swiss/dsp-api/issues/2390)) ([8dad4b2](https://github.com/dasch-swiss/dsp-api/commit/8dad4b2dd1dac41dd8a2c14e1ba609ac707f6e4e))
* allow setting a cardinality given the count in the persisted data is compatible  DEV-1563 ([#2416](https://github.com/dasch-swiss/dsp-api/issues/2416)) ([789bdd1](https://github.com/dasch-swiss/dsp-api/commit/789bdd1ffe0996feb0a3f6023173e9bb29c689ac))
* Allow setting new Cardinalities if they are more restrictive than the respective Cardinalities of a possibly existing super class ([#2397](https://github.com/dasch-swiss/dsp-api/issues/2397)) ([dbde740](https://github.com/dasch-swiss/dsp-api/commit/dbde740314dfedfc4fa7e6d52d02d31a80ecdc35))
* expose GET /admin/projects/iri/{project_iri}/allData as ZIO HTTP route (DEV-1587)  ([#2413](https://github.com/dasch-swiss/dsp-api/issues/2413)) ([eefaf62](https://github.com/dasch-swiss/dsp-api/commit/eefaf62eeb32aff4632bb7395f0a4b25f8fbf2b2))
* expose PUT /admin/projects/iri/{project_iri} as ZIO HTTP route (DEV-1587) ([#2394](https://github.com/dasch-swiss/dsp-api/issues/2394)) ([a832868](https://github.com/dasch-swiss/dsp-api/commit/a832868ef6d142878baa9f3848594235fed399c4))

## [26.1.0](https://github.com/dasch-swiss/dsp-api/compare/v26.0.0...v26.1.0) (2023-01-19)


### Bug Fixes

* API starts up and reports healthy despite failing to load ontologies ([#2363](https://github.com/dasch-swiss/dsp-api/issues/2363)) ([1696f7d](https://github.com/dasch-swiss/dsp-api/commit/1696f7dd51c0cb5f904cb37f0d68cd234fc60374))


### Enhancements

* Add check for can a cardinality be set for specific class and property ([#2382](https://github.com/dasch-swiss/dsp-api/issues/2382)) ([17e7064](https://github.com/dasch-swiss/dsp-api/commit/17e7064987194dd3232a389b05c785ec77eec423))
* Add mimetype image/jpx as accepted ([#2378](https://github.com/dasch-swiss/dsp-api/issues/2378)) ([d590e38](https://github.com/dasch-swiss/dsp-api/commit/d590e38e80bfa88c1c0c5493b2bc93d2d19ee071))
* expose DELETE /admin/projects as ZIO HTTP route (DEV-1587)  ([#2386](https://github.com/dasch-swiss/dsp-api/issues/2386)) ([6059012](https://github.com/dasch-swiss/dsp-api/commit/60590129cb21a9e7aef72cc22913b5ed51136f65))
* expose POST /admin/projects as ZIO HTTP route (DEV-1587) ([#2376](https://github.com/dasch-swiss/dsp-api/issues/2376)) ([983bec7](https://github.com/dasch-swiss/dsp-api/commit/983bec7e9c3624799ad4c69d3db003bf07a98121))


### Documentation

* clean up ADRs and add new one for ZIO HTTP ([#2380](https://github.com/dasch-swiss/dsp-api/issues/2380)) ([3a03733](https://github.com/dasch-swiss/dsp-api/commit/3a0373364c2136e75f9b15c7b0b8046b2f760661))
* Fix broken links in docs ([#2392](https://github.com/dasch-swiss/dsp-api/issues/2392)) ([85d25e3](https://github.com/dasch-swiss/dsp-api/commit/85d25e3e71c86f312319db261549b37e465d4604))


### Maintenance

* add authentication middleware ([#2370](https://github.com/dasch-swiss/dsp-api/issues/2370)) ([73a18ff](https://github.com/dasch-swiss/dsp-api/commit/73a18ff9c2a3d32ad55f3764b28b92575bc29799))
* Add tests for ZIO HTTP project routes ([#2377](https://github.com/dasch-swiss/dsp-api/issues/2377)) ([88e067b](https://github.com/dasch-swiss/dsp-api/commit/88e067bbff6d0f43f586d6f26ffc1de513bc493f))
* Cleanup and remove unused code ([#2383](https://github.com/dasch-swiss/dsp-api/issues/2383)) ([6aaf1bf](https://github.com/dasch-swiss/dsp-api/commit/6aaf1bffe6da6b7b52ded59d0f859601e9f20616))
* Expose the zio-http port in docker-compose.yml for the frontend (DEV-1482) ([#2381](https://github.com/dasch-swiss/dsp-api/issues/2381)) ([b11d493](https://github.com/dasch-swiss/dsp-api/commit/b11d49312c7960a756ca87b73aa61cef10458232))
* fix manual release form branch (DEV-1519) ([#2393](https://github.com/dasch-swiss/dsp-api/issues/2393)) ([97d7399](https://github.com/dasch-swiss/dsp-api/commit/97d73994bf97ca257e3f04aa785efac5b5371264))
* Remove deprecated Cardinality model ([#2387](https://github.com/dasch-swiss/dsp-api/issues/2387)) ([3c13e3a](https://github.com/dasch-swiss/dsp-api/commit/3c13e3a0d3e0134434ca0b806bcef3070268ee58))
* Suppress compiler warnings ([#2368](https://github.com/dasch-swiss/dsp-api/issues/2368)) ([62e1193](https://github.com/dasch-swiss/dsp-api/commit/62e11938afe4f8ee77b8730d40c1214e54d5ea10))
* switch zio http implementation from d11 to dev.zio ([#2395](https://github.com/dasch-swiss/dsp-api/issues/2395)) ([0ef6d2f](https://github.com/dasch-swiss/dsp-api/commit/0ef6d2f2c0cb173ed4c2f6fad449924c3e9c0498))
* update create-release.yml ([#2371](https://github.com/dasch-swiss/dsp-api/issues/2371)) ([f97f1bd](https://github.com/dasch-swiss/dsp-api/commit/f97f1bdcd007b135d31f7287afb599dc1efa9cb9))
* update year in the copyright header ([#2391](https://github.com/dasch-swiss/dsp-api/issues/2391)) ([d3740f8](https://github.com/dasch-swiss/dsp-api/commit/d3740f8ea1e3424ace3f7f3bb0eaaddddc7a518c))

## [26.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v25.0.0...v26.0.0) (2023-01-05)


### ⚠ BREAKING CHANGES

* return external representation of ontology IRIs in admin routes (#2330)

### Bug Fixes

* return external representation of ontology IRIs in admin routes ([#2330](https://www.github.com/dasch-swiss/dsp-api/issues/2330)) ([b58828a](https://www.github.com/dasch-swiss/dsp-api/commit/b58828a7557c24aac3cfa88101f4b12ed8d474ff))


### Documentation

* update admin documentation ([#2328](https://www.github.com/dasch-swiss/dsp-api/issues/2328)) ([cedb603](https://www.github.com/dasch-swiss/dsp-api/commit/cedb603f57ceb31acf4ca88052b12c9641e7c954))


### Maintenance

* Add BEOL exception to UUID validation (DEV-1570) ([#2349](https://www.github.com/dasch-swiss/dsp-api/issues/2349)) ([ed34df1](https://www.github.com/dasch-swiss/dsp-api/commit/ed34df105f29d7c64e468d17f7c6066e7650c631))
* add docker healthcheck to SIPI image (INFRA-130) ([#2359](https://www.github.com/dasch-swiss/dsp-api/issues/2359)) ([8554e3b](https://www.github.com/dasch-swiss/dsp-api/commit/8554e3b06c5a87267a8d61b9f732477484e119c0))
* Add dorny/test-reporter for webapi test results DEV-1544 ([#2322](https://www.github.com/dasch-swiss/dsp-api/issues/2322)) ([5c76338](https://www.github.com/dasch-swiss/dsp-api/commit/5c76338f8b3799c6c3c9dc10807fabd10d4f8c6e))
* add metrics endpoint (DEV-1555) ([#2331](https://www.github.com/dasch-swiss/dsp-api/issues/2331)) ([b06f5b4](https://www.github.com/dasch-swiss/dsp-api/commit/b06f5b4631c5c748d87adb94655dd4cc3db11e22))
* Add sbt-header plugin to webapi project and add missing headers ([#2317](https://www.github.com/dasch-swiss/dsp-api/issues/2317)) ([afec4a7](https://www.github.com/dasch-swiss/dsp-api/commit/afec4a74f14355599f00058c01fcd4a86a53258d))
* add stack-without-app target ([#2324](https://www.github.com/dasch-swiss/dsp-api/issues/2324)) ([5ec3223](https://www.github.com/dasch-swiss/dsp-api/commit/5ec32236505daab1ed22941854ae00ee6f8c0065))
* Add test report generation for integration tests (DEV-1544) ([#2325](https://www.github.com/dasch-swiss/dsp-api/issues/2325)) ([a61f227](https://www.github.com/dasch-swiss/dsp-api/commit/a61f227ad86a38db3122430edfe8377864ae5eef))
* Extract common code from responders into EntityAndClassIriS… ([#2348](https://www.github.com/dasch-swiss/dsp-api/issues/2348)) ([238ed71](https://www.github.com/dasch-swiss/dsp-api/commit/238ed712567be4c86ad0f0885a5d1e5d53c8e3bf))
* make it possible to debug integration tests with sbt or IDE ([#2327](https://www.github.com/dasch-swiss/dsp-api/issues/2327)) ([3a222bb](https://www.github.com/dasch-swiss/dsp-api/commit/3a222bb265e2fc064bef1b6404c2bff4a9097c8b))
* refactor project route for ZIO HTTP ([#2338](https://www.github.com/dasch-swiss/dsp-api/issues/2338)) ([e5be1db](https://www.github.com/dasch-swiss/dsp-api/commit/e5be1db9ad85647872b6d93b47a298ee85997a1f))
* remove methods that gets project and members by UUID ([#2346](https://www.github.com/dasch-swiss/dsp-api/issues/2346)) ([2c8da6c](https://www.github.com/dasch-swiss/dsp-api/commit/2c8da6c6ce1c16dda209a248912cc15de36adffb))
* remove PR2255 plugin and revert project IRIs (DEV-1571) ([#2350](https://www.github.com/dasch-swiss/dsp-api/issues/2350)) ([86a19ab](https://www.github.com/dasch-swiss/dsp-api/commit/86a19ab19c625289a757a2a0555c67e8582532c6))
* remove Redis cache implementation leftovers (DEV-1503) ([#2290](https://www.github.com/dasch-swiss/dsp-api/issues/2290)) ([a678dc5](https://www.github.com/dasch-swiss/dsp-api/commit/a678dc5ceaf84a4a60e8a2eb4d3ba299d20cdcc7))
* Remove unused dependency to gatling ([#2361](https://www.github.com/dasch-swiss/dsp-api/issues/2361)) ([baca8a8](https://www.github.com/dasch-swiss/dsp-api/commit/baca8a8d009d500a59c633608960d3e6a11ae4c9))
* remove unused route GET /admin/stores ([#2329](https://www.github.com/dasch-swiss/dsp-api/issues/2329)) ([1e11655](https://www.github.com/dasch-swiss/dsp-api/commit/1e116559df4013dec346f681e7d6acf1ccd63dc2))
* replace Spray-JSON with ZIO-JSON in health route ([#2360](https://www.github.com/dasch-swiss/dsp-api/issues/2360)) ([1b8e74b](https://www.github.com/dasch-swiss/dsp-api/commit/1b8e74b3d81105ca726f315d059c3b424c65ae0c))
* simplify health route setup ([#2337](https://www.github.com/dasch-swiss/dsp-api/issues/2337)) ([26e9596](https://www.github.com/dasch-swiss/dsp-api/commit/26e95960e37bd34c1c56152d5c1fc08672c11dcf))
* Simplify layer setup for integration-tests and reduce to two layers ([#2339](https://www.github.com/dasch-swiss/dsp-api/issues/2339)) ([94836e8](https://www.github.com/dasch-swiss/dsp-api/commit/94836e88b90193a0cdde8fc96a174ead3398be12))
* Split long running integration tests and fast unit tests (DEV-1537) ([#2315](https://www.github.com/dasch-swiss/dsp-api/issues/2315)) ([5b4d601](https://www.github.com/dasch-swiss/dsp-api/commit/5b4d60146a98008132f28da1ea63c40023b239d2))
* update dependencies ([#2347](https://www.github.com/dasch-swiss/dsp-api/issues/2347)) ([560b84f](https://www.github.com/dasch-swiss/dsp-api/commit/560b84f8c65d98dccfc2545c6b8d5fcfc5c4efe9))
* update dependencies ([#2358](https://www.github.com/dasch-swiss/dsp-api/issues/2358)) ([6007266](https://www.github.com/dasch-swiss/dsp-api/commit/6007266dc35423cd257825568b8bb1cb00774fce))
* upgrade Apache Jena Fuseki docker image to v2.0.11 (DEV-1299) ([#2362](https://www.github.com/dasch-swiss/dsp-api/issues/2362)) ([c91d284](https://www.github.com/dasch-swiss/dsp-api/commit/c91d28403e879c183505bd1490a60cbdab79cb43))


### Enhancements

* Add resources/info endpoint (DEV-792) ([#2309](https://www.github.com/dasch-swiss/dsp-api/issues/2309)) ([c3f96a9](https://www.github.com/dasch-swiss/dsp-api/commit/c3f96a92651d5b32dee4fdebc11e871c212a88e9))
* expose GET /admin/projects as ZIO HTTP route ([#2366](https://www.github.com/dasch-swiss/dsp-api/issues/2366)) ([b19f81c](https://www.github.com/dasch-swiss/dsp-api/commit/b19f81c2ac896b26f18e53ec236881877ba721ea))
* expose GET /admin/projects/[shortname | shortcode]/{shortname | shortcode} as ZIO HTTP routes ([#2365](https://www.github.com/dasch-swiss/dsp-api/issues/2365)) ([9907cdf](https://www.github.com/dasch-swiss/dsp-api/commit/9907cdf6d2ec18bfffb206ae93200c4e781c9885))
* Expose GET /admin/projects/iri/{iriUrlEncoded} as zio-http route ([#2355](https://www.github.com/dasch-swiss/dsp-api/issues/2355)) ([2f42906](https://www.github.com/dasch-swiss/dsp-api/commit/2f42906387f3f0775b3c4e797e8a3959d34dcc84))

## [25.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.8...v25.0.0) (2022-12-02)


### ⚠ BREAKING CHANGES

* partOf and sequenceOf properties are not marked as isEditable (#2268)
* change all project IRIs to contain UUID instead of shortcode (DEV-1400) (#2255)

### Bug Fixes

* Allow warn logging for requests/responses which are failures ([#2273](https://www.github.com/dasch-swiss/dsp-api/issues/2273)) ([92531ce](https://www.github.com/dasch-swiss/dsp-api/commit/92531ceb0c38f0c6117bc08633bb66a89dbcabc7))
* Ask timeouts with GetUserADM (DEV-1443) ([#2267](https://www.github.com/dasch-swiss/dsp-api/issues/2267)) ([3f77b6e](https://www.github.com/dasch-swiss/dsp-api/commit/3f77b6e5708e94f7531c5df09164cbfce20b9fc1))
* Deprecation warnings for SCryptPasswordEncoder ([#2308](https://www.github.com/dasch-swiss/dsp-api/issues/2308)) ([86dc389](https://www.github.com/dasch-swiss/dsp-api/commit/86dc389fb2a45d99e82c601f27bcd813dcf8be12))
* Don't log hashes (DEV-1442) ([#2265](https://www.github.com/dasch-swiss/dsp-api/issues/2265)) ([adaf4b0](https://www.github.com/dasch-swiss/dsp-api/commit/adaf4b0ca982464e38672b2cc3aaac04c802b49f))
* Exclude characters with special meaning in Lucene Query Parser syntax from searchbylabel search (DEV-1446) ([#2269](https://www.github.com/dasch-swiss/dsp-api/issues/2269)) ([b359916](https://www.github.com/dasch-swiss/dsp-api/commit/b3599163f3e74375da657e14e47387d598f8485e))
* fix RepositoryUpdater that is not timing out during repository upgrade (DEV-1534) ([#2313](https://www.github.com/dasch-swiss/dsp-api/issues/2313)) ([213a5f0](https://www.github.com/dasch-swiss/dsp-api/commit/213a5f0fd6cd48ffba8128e33b6a964059ed3309))
* Increase timeout when emptying repository (DEV-1506) ([#2289](https://www.github.com/dasch-swiss/dsp-api/issues/2289)) ([39771ed](https://www.github.com/dasch-swiss/dsp-api/commit/39771ed743cd485679a05e5679a25352a8891aea))
* key frame extraction (DEV-1513) ([#2300](https://www.github.com/dasch-swiss/dsp-api/issues/2300)) ([729f071](https://www.github.com/dasch-swiss/dsp-api/commit/729f0718ff6ac831e91279b77046e4f6b9438b65))
* partOf and sequenceOf properties are not marked as isEditable ([#2268](https://www.github.com/dasch-swiss/dsp-api/issues/2268)) ([68f19c3](https://www.github.com/dasch-swiss/dsp-api/commit/68f19c3e570c470563d831ab7f8483e1f392de6f))


### Enhancements

* **projectsADM:** add possibility to get project and members by UUID (DEV-1408) ([#2272](https://www.github.com/dasch-swiss/dsp-api/issues/2272)) ([4b66682](https://www.github.com/dasch-swiss/dsp-api/commit/4b666829ff81a447cd1c1fae304bb5ca518fbab9))


### Documentation

* improve permissions documentation ([#2314](https://www.github.com/dasch-swiss/dsp-api/issues/2314)) ([f4004b2](https://www.github.com/dasch-swiss/dsp-api/commit/f4004b2525821285ac798b251a0a11ba42cc5daf))
* publish architectural decision records ([#2301](https://www.github.com/dasch-swiss/dsp-api/issues/2301)) ([be6bcd0](https://www.github.com/dasch-swiss/dsp-api/commit/be6bcd0b1b6b8d321e2105f25431a43d5814d5c6))
* Remove warning which considers v2 as not production ready ([#2282](https://www.github.com/dasch-swiss/dsp-api/issues/2282)) ([0246522](https://www.github.com/dasch-swiss/dsp-api/commit/024652259ada84f49c4615f91aa3f585da14d254))


### Maintenance

* add GH workflow to publish manually from branches ([#2316](https://www.github.com/dasch-swiss/dsp-api/issues/2316)) ([6f5020e](https://www.github.com/dasch-swiss/dsp-api/commit/6f5020ea54cd0df9a96d132043992f612ffb09cd))
* change all project IRIs to contain UUID instead of shortcode (DEV-1400) ([#2255](https://www.github.com/dasch-swiss/dsp-api/issues/2255)) ([f2b2584](https://www.github.com/dasch-swiss/dsp-api/commit/f2b2584489748bf8a9d56044744c7821582bdce8))
* Decrease timeout for emptying repository (DEV-1518) ([#2310](https://www.github.com/dasch-swiss/dsp-api/issues/2310)) ([a83000b](https://www.github.com/dasch-swiss/dsp-api/commit/a83000ba0b234b294c80931c5930fe15b26c9fdc))
* Introduce ZIO HTTP (DEV-1425) ([#2256](https://www.github.com/dasch-swiss/dsp-api/issues/2256)) ([7ae6d24](https://www.github.com/dasch-swiss/dsp-api/commit/7ae6d24604cda006b85aceda689ed45089025f5a))
* make possible to run Publish GH Action manually (DEV-1519) ([#2297](https://www.github.com/dasch-swiss/dsp-api/issues/2297)) ([bfe578a](https://www.github.com/dasch-swiss/dsp-api/commit/bfe578a37f7609cfac0b2c38e318c98641eebb49))
* **SIPI:** add timestamp to some SIPI Lua logs ([#2311](https://www.github.com/dasch-swiss/dsp-api/issues/2311)) ([8f3f19f](https://www.github.com/dasch-swiss/dsp-api/commit/8f3f19f235a3787afa43b010afedac86bd320958))
* slight improvements to PR template ([#2312](https://www.github.com/dasch-swiss/dsp-api/issues/2312)) ([ca3a8d0](https://www.github.com/dasch-swiss/dsp-api/commit/ca3a8d0def066e8b3b949080bd8d4e163948c73f))
* update dependencies ([#2264](https://www.github.com/dasch-swiss/dsp-api/issues/2264)) ([41d5315](https://www.github.com/dasch-swiss/dsp-api/commit/41d53150e3fee7d91d6c67fda3511e02644e38e3))
* update dependencies ([#2281](https://www.github.com/dasch-swiss/dsp-api/issues/2281)) ([725bc0f](https://www.github.com/dasch-swiss/dsp-api/commit/725bc0f750ec9503ea7902d54a549d848983c358))

### [24.0.8](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.7...v24.0.8) (2022-10-18)


### Bug Fixes

* User can be project admin without being project member (DEV-1383) ([#2248](https://www.github.com/dasch-swiss/dsp-api/issues/2248)) ([c1aa8f0](https://www.github.com/dasch-swiss/dsp-api/commit/c1aa8f0bd4e8f7141d25c0134aec65a8ff0e0546))


### Maintenance

* automatically clean sipi image files (DEV-1395) ([#2237](https://www.github.com/dasch-swiss/dsp-api/issues/2237)) ([eddb34d](https://www.github.com/dasch-swiss/dsp-api/commit/eddb34d80b8fc41a1b219051159ed2eea4f2fd3e))
* fix project name ([#2239](https://www.github.com/dasch-swiss/dsp-api/issues/2239)) ([5af65eb](https://www.github.com/dasch-swiss/dsp-api/commit/5af65eba2edecdf13bbda837cd5a529791dcefe0))
* update dependencies ([#2247](https://www.github.com/dasch-swiss/dsp-api/issues/2247)) ([2eefcbc](https://www.github.com/dasch-swiss/dsp-api/commit/2eefcbcee1734fb46b8086e22dc63f36e5146d3c))

### [24.0.7](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.6...v24.0.7) (2022-10-07)


### Bug Fixes

* DSP-API project IRI validation fails for BEOL project IRI ([#2240](https://www.github.com/dasch-swiss/dsp-api/issues/2240)) ([4b63a72](https://www.github.com/dasch-swiss/dsp-api/commit/4b63a729ab260b123979f5c2ba4a3aaff27197f8))

### [24.0.6](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.5...v24.0.6) (2022-10-06)


### Bug Fixes

* Ask timeouts when requesting projects (DEV-1386) ([#2235](https://www.github.com/dasch-swiss/dsp-api/issues/2235)) ([1820367](https://www.github.com/dasch-swiss/dsp-api/commit/1820367f4e7b9d844f4abd7d98ae75e41133161b))
* User can't be edited by project admin (DEV-1373) ([#2232](https://www.github.com/dasch-swiss/dsp-api/issues/2232)) ([e0b1433](https://www.github.com/dasch-swiss/dsp-api/commit/e0b143382fbf1c55146f775a720562d6ea7444d0))

### [24.0.5](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.4...v24.0.5) (2022-10-05)


### Bug Fixes

* Timeout for multiple Gravsearch queries (DEV-1379) ([#2234](https://www.github.com/dasch-swiss/dsp-api/issues/2234)) ([c63567b](https://www.github.com/dasch-swiss/dsp-api/commit/c63567b5ea4b96c8b6b88600f351c3016d5aec23))


### Maintenance

* app actor cleanup ([#2230](https://www.github.com/dasch-swiss/dsp-api/issues/2230)) ([a67c98f](https://www.github.com/dasch-swiss/dsp-api/commit/a67c98f67793066ab46fe607f24f046b0abcfc44))

### [24.0.4](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.3...v24.0.4) (2022-09-29)


### Bug Fixes

* API returns invalid file URLs, due to including the port ([#2223](https://www.github.com/dasch-swiss/dsp-api/issues/2223)) ([1a0b09c](https://www.github.com/dasch-swiss/dsp-api/commit/1a0b09c4244e65a55d45072ab69bd699c6cc5aa8))
* Value update or deletion doesn't work for properties of other ontology (DEV-1367) ([#2222](https://www.github.com/dasch-swiss/dsp-api/issues/2222)) ([472b375](https://www.github.com/dasch-swiss/dsp-api/commit/472b375e2950264ddd12b09f0497d3b720e80267))

### [24.0.3](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.2...v24.0.3) (2022-09-21)


### Maintenance

* application actor (DEV-956) ([#2166](https://www.github.com/dasch-swiss/dsp-api/issues/2166)) ([4852425](https://www.github.com/dasch-swiss/dsp-api/commit/48524250c73d5adc6965f5b8a2e2c587a82efdc3))
* remove swagger route and docs annotations (DEV-1335) ([#2203](https://www.github.com/dasch-swiss/dsp-api/issues/2203)) ([bec5b8a](https://www.github.com/dasch-swiss/dsp-api/commit/bec5b8aafb3e32cbbb1fe9613f33e1d2b85a3bc1))
* Replace Settings with AppConfig (DEV-1312) ([#2202](https://www.github.com/dasch-swiss/dsp-api/issues/2202)) ([9b76417](https://www.github.com/dasch-swiss/dsp-api/commit/9b7641750214df4a6164adb6d34889e15b16dff3))
* update dependencies ([#2214](https://www.github.com/dasch-swiss/dsp-api/issues/2214)) ([3706acd](https://www.github.com/dasch-swiss/dsp-api/commit/3706acd4585fb1f90e53de7821baf49572147237))

### [24.0.2](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.1...v24.0.2) (2022-09-08)


### Bug Fixes

* **sipi:** remove support for audio/mp4 file format (DEV-1300) ([#2195](https://www.github.com/dasch-swiss/dsp-api/issues/2195)) ([122bf52](https://www.github.com/dasch-swiss/dsp-api/commit/122bf52f97142961f147f3a5b13142c660b555da))


### Maintenance

* Adjust GitHub template (DEV-1313) ([#2183](https://www.github.com/dasch-swiss/dsp-api/issues/2183)) ([5782494](https://www.github.com/dasch-swiss/dsp-api/commit/57824944ae580d10ff7267121d5b77333b452126))
* bump dependencies ([#2196](https://www.github.com/dasch-swiss/dsp-api/issues/2196)) ([2fbf664](https://www.github.com/dasch-swiss/dsp-api/commit/2fbf664c65b647038154580f777a344cc5be992f))
* Ignore push on certain branches from tests (DEV-1112) ([#2187](https://www.github.com/dasch-swiss/dsp-api/issues/2187)) ([e0a0fbb](https://www.github.com/dasch-swiss/dsp-api/commit/e0a0fbb19d5df7fa7978291401bbae6bba6f556f))
* Improve GitHub actions (DEV-1112) ([#2182](https://www.github.com/dasch-swiss/dsp-api/issues/2182)) ([71c772f](https://www.github.com/dasch-swiss/dsp-api/commit/71c772f64f3108250abe37d756ecc93453396c3f))
* Skip tests with success (DEV-1112) ([#2188](https://www.github.com/dasch-swiss/dsp-api/issues/2188)) ([82703d7](https://www.github.com/dasch-swiss/dsp-api/commit/82703d7687b8f4947fba384d2b6d26f75b62c1ec))
* **v3:** add project slice (DEV-1009) ([#2076](https://www.github.com/dasch-swiss/dsp-api/issues/2076)) ([bd2d31e](https://www.github.com/dasch-swiss/dsp-api/commit/bd2d31e3dbcd4898a699a220bd70f88660a4ed02))

### [24.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v24.0.0...v24.0.1) (2022-08-26)


### Bug Fixes

* **cardinality:** Check cardinality with multiple inherited classes (DEV-1189) ([#2164](https://www.github.com/dasch-swiss/dsp-api/issues/2164)) ([f183d7d](https://www.github.com/dasch-swiss/dsp-api/commit/f183d7d5d7c8bc5387a671dc9c589b55f42a44fb))
* Fuseki doesn't stop after client's timeout (DEV-1190) ([#2175](https://www.github.com/dasch-swiss/dsp-api/issues/2175)) ([90f86b5](https://www.github.com/dasch-swiss/dsp-api/commit/90f86b58f1af10025f98a45b1631cd18a13c0493))
* **v2 test:** fix test data collection ([#2174](https://www.github.com/dasch-swiss/dsp-api/issues/2174)) ([468df8f](https://www.github.com/dasch-swiss/dsp-api/commit/468df8ff5502d7054f9641dd7a88cb9801a228d6))


### Documentation

* update file formats (DEV-1185) ([#2158](https://www.github.com/dasch-swiss/dsp-api/issues/2158)) ([4fab193](https://www.github.com/dasch-swiss/dsp-api/commit/4fab193cf5db6c24a07428f19b396596d39053fe))


### Maintenance

* add codacy coverage reporter ([#2177](https://www.github.com/dasch-swiss/dsp-api/issues/2177)) ([c30390f](https://www.github.com/dasch-swiss/dsp-api/commit/c30390f5baa269aa3541b5ea58f7668a58aa2d1c))
* add code coverage ([#2135](https://www.github.com/dasch-swiss/dsp-api/issues/2135)) ([1a02f49](https://www.github.com/dasch-swiss/dsp-api/commit/1a02f49dba83e7a1eb8c5feed19b464e007a4b87))
* add code coverage ([#2163](https://www.github.com/dasch-swiss/dsp-api/issues/2163)) ([b026442](https://www.github.com/dasch-swiss/dsp-api/commit/b026442de716ba3399147e071b941f2b331823a6))
* add coverage upload to codecov ([#2179](https://www.github.com/dasch-swiss/dsp-api/issues/2179)) ([5d4e57e](https://www.github.com/dasch-swiss/dsp-api/commit/5d4e57ebed8a97aee396705766668b59024ae728))
* **feature-toggles:** remove remnants of feature toggles (DEV-217) ([#2176](https://www.github.com/dasch-swiss/dsp-api/issues/2176)) ([ed1cbd0](https://www.github.com/dasch-swiss/dsp-api/commit/ed1cbd05cbc2753655a16b21d57bc64cfde74f03))
* remove github action for deploying docs (DEV-824) ([#2155](https://www.github.com/dasch-swiss/dsp-api/issues/2155)) ([a55eef4](https://www.github.com/dasch-swiss/dsp-api/commit/a55eef417c167fdace1545c5e9f10c5de4e15c94))
* update dependencies ([#2173](https://www.github.com/dasch-swiss/dsp-api/issues/2173)) ([79b88d2](https://www.github.com/dasch-swiss/dsp-api/commit/79b88d2696cc94ee52111f27722a92d896fac26e))

## [24.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v23.0.3...v24.0.0) (2022-08-08)


### ⚠ BREAKING CHANGES

* add isSequenceOf to knora-base ontology (DEV-745) (#2061)

### Bug Fixes

* **sipi:** SIPI returns 404 instead of images if cookie is invalid (DEV-1135) ([#2142](https://www.github.com/dasch-swiss/dsp-api/issues/2142)) ([eb797f0](https://www.github.com/dasch-swiss/dsp-api/commit/eb797f06809bc8e4da386ca2498de3e5676cbbbf))


### Enhancements

* add isSequenceOf to knora-base ontology (DEV-745) ([#2061](https://www.github.com/dasch-swiss/dsp-api/issues/2061)) ([74366d4](https://www.github.com/dasch-swiss/dsp-api/commit/74366d42c88fd05e129abba1ec77d438c7a5b189))


### Maintenance

* **dependencies:** bulk upgrade dependencies ([#2144](https://www.github.com/dasch-swiss/dsp-api/issues/2144)) ([4602150](https://www.github.com/dasch-swiss/dsp-api/commit/4602150013d8a0ad018a85cad7ee337cecf9023e))
* update dependencies ([4cd9812](https://www.github.com/dasch-swiss/dsp-api/commit/4cd98123dd02adcc2fa6ffa7617d33b7440a5ea7))

### [23.0.3](https://www.github.com/dasch-swiss/dsp-api/compare/v23.0.2...v23.0.3) (2022-08-02)


### Bug Fixes

* **triplestore-connector:** stack crashes on invalid search (DEV-1154) ([#2140](https://www.github.com/dasch-swiss/dsp-api/issues/2140)) ([e5426dc](https://www.github.com/dasch-swiss/dsp-api/commit/e5426dca0888ca7ab064cbe292904217dbe8b17f))


### Maintenance

* **dependencies:** update akka-http-cors to 1.1.3 ([#2103](https://www.github.com/dasch-swiss/dsp-api/issues/2103)) ([5d0d522](https://www.github.com/dasch-swiss/dsp-api/commit/5d0d52267ce9e702215c7b2a6527df7e0eb822ef))
* **dependencies:** update jwt-spray-json to 9.0.2 ([#2111](https://www.github.com/dasch-swiss/dsp-api/issues/2111)) ([6e54443](https://www.github.com/dasch-swiss/dsp-api/commit/6e54443e4c2234e432d54ca25b7ecbd3a8656a2f))
* **dependencies:** update Saxon-HE to 11.4 ([#2137](https://www.github.com/dasch-swiss/dsp-api/issues/2137)) ([08c9f68](https://www.github.com/dasch-swiss/dsp-api/commit/08c9f68d427b230327aea149192c907cc3387092))
* **dependencies:** update scalatest to 3.2.13 ([#2138](https://www.github.com/dasch-swiss/dsp-api/issues/2138)) ([a345079](https://www.github.com/dasch-swiss/dsp-api/commit/a345079999de24cabed8235f055bab46cdf6094b))
* **dependencies:** update spring-security-core to 5.6.6 ([#2130](https://www.github.com/dasch-swiss/dsp-api/issues/2130)) ([c83645d](https://www.github.com/dasch-swiss/dsp-api/commit/c83645d6c4a4d949d40c0ec1507106c6071434c2))
* **dependencies:** update spring-security-core to 5.7.2 ([#2139](https://www.github.com/dasch-swiss/dsp-api/issues/2139)) ([3a12562](https://www.github.com/dasch-swiss/dsp-api/commit/3a1256216022770eca0515b21c8ea663ba6b3425))
* **dependencies:** update titanium-json-ld to 1.3.1 ([#2104](https://www.github.com/dasch-swiss/dsp-api/issues/2104)) ([4850525](https://www.github.com/dasch-swiss/dsp-api/commit/4850525494aa2f949b7dfaa2fb1be6f7ff14b684))

### [23.0.2](https://www.github.com/dasch-swiss/dsp-api/compare/v23.0.1...v23.0.2) (2022-07-29)


### Bug Fixes

* **ontology:** link value property is still not editable after updating the property metadata (DEV-1116) ([#2133](https://www.github.com/dasch-swiss/dsp-api/issues/2133)) ([d5b48db](https://www.github.com/dasch-swiss/dsp-api/commit/d5b48db1528d3a8f0c0d3f08bc97564d01e383ce))
* **sipi:** cookie parsing can cause an error which leads to 404 for images (DEV-1135) ([#2134](https://www.github.com/dasch-swiss/dsp-api/issues/2134)) ([bd023a5](https://www.github.com/dasch-swiss/dsp-api/commit/bd023a5836c1c741f094f9b6c974adc54a8d798d))


### Maintenance

* add dependency checking ([#2100](https://www.github.com/dasch-swiss/dsp-api/issues/2100)) ([8017b1f](https://www.github.com/dasch-swiss/dsp-api/commit/8017b1fe96e0728d8d3b112c25b121aa7af073c2))
* add dependency checking ([#2102](https://www.github.com/dasch-swiss/dsp-api/issues/2102)) ([856277b](https://www.github.com/dasch-swiss/dsp-api/commit/856277b0c7d843f4ff563bf8350e99c579073d14))
* Improve validation of GUI elements and GUI attributes (DEV-1082) ([#2098](https://www.github.com/dasch-swiss/dsp-api/issues/2098)) ([5cec8ba](https://www.github.com/dasch-swiss/dsp-api/commit/5cec8bac0b73237c85a72a33d2e3cd20a7cebee1))
* **v3:** add role slice (DEV-1010) ([#2099](https://www.github.com/dasch-swiss/dsp-api/issues/2099)) ([6920716](https://www.github.com/dasch-swiss/dsp-api/commit/6920716e72b9acb32f5444bc6848bfda2986fb93))

### [23.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v23.0.0...v23.0.1) (2022-07-19)


### Bug Fixes

* **ontology:** Don't accept list values without gui attribute (DEV-775) ([#2089](https://www.github.com/dasch-swiss/dsp-api/issues/2089)) ([74a14e1](https://www.github.com/dasch-swiss/dsp-api/commit/74a14e1eb5c475b307ee573042b5384f6c1f562a))

## [23.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v22.0.1...v23.0.0) (2022-07-14)


### ⚠ BREAKING CHANGES

* transform valueHasUri values from node to string type (DEV-1047) (#2094)

### Bug Fixes

* **authentication:** make cookie name unique between environments ([#2095](https://www.github.com/dasch-swiss/dsp-api/issues/2095)) ([7d420a4](https://www.github.com/dasch-swiss/dsp-api/commit/7d420a4e88f355b1465aa1403508c433deb0ae8d))
* **ontology:** existing cardinalities get duplicated in the triplestore when adding a new cardinality to a class (DEV-937) ([#2092](https://www.github.com/dasch-swiss/dsp-api/issues/2092)) ([9fa26db](https://www.github.com/dasch-swiss/dsp-api/commit/9fa26db3ceaa9678b2244863e2fdbc2797a2b57b))
* transform valueHasUri values from node to string type (DEV-1047) ([#2094](https://www.github.com/dasch-swiss/dsp-api/issues/2094)) ([e1d8d95](https://www.github.com/dasch-swiss/dsp-api/commit/e1d8d95504f5b6b0c35dd136f2a51e05576f2eac))

### [22.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v22.0.0...v22.0.1) (2022-07-08)


### Bug Fixes

* **authentication:** make cookie name unique between environments ([#2091](https://www.github.com/dasch-swiss/dsp-api/issues/2091)) ([680021e](https://www.github.com/dasch-swiss/dsp-api/commit/680021e8ffd477b162e36a05eeeb4a1c6389d127))
* **value:** make impossible to set list root node as a value (DEV-973) ([#2088](https://www.github.com/dasch-swiss/dsp-api/issues/2088)) ([94d2b46](https://www.github.com/dasch-swiss/dsp-api/commit/94d2b46387376c78531a45465827e52f5aaaf490))


### Maintenance

* **triplestore:** ZIO-fying triplestore service (DSP-904) ([#2059](https://www.github.com/dasch-swiss/dsp-api/issues/2059)) ([9e038ec](https://www.github.com/dasch-swiss/dsp-api/commit/9e038ec8ef21179f4c2f31ccb00fcf02b21311b7))
* **v3:** finish user slice (DEV-671) ([#2078](https://www.github.com/dasch-swiss/dsp-api/issues/2078)) ([48592ad](https://www.github.com/dasch-swiss/dsp-api/commit/48592ade1694bb26db8e7876e7f4b880e854dc67))

## [22.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v21.0.1...v22.0.0) (2022-06-30)


### ⚠ BREAKING CHANGES

* add upgrade plugin that fixes invalid date serialisations (#2081)

### Bug Fixes

* add upgrade plugin that fixes invalid date serialisations ([#2081](https://www.github.com/dasch-swiss/dsp-api/issues/2081)) ([3a0902e](https://www.github.com/dasch-swiss/dsp-api/commit/3a0902ea9b44860bcb73e4ef25888f5ac8a5dc21))
* **ontology:** link value property is not editable after editing the property metadata (DEV-1037) ([#2084](https://www.github.com/dasch-swiss/dsp-api/issues/2084)) ([09688f5](https://www.github.com/dasch-swiss/dsp-api/commit/09688f5d4bd85e9544807328ee51b222d8b4732b))


### Maintenance

* temporarily ignore KnoraSipiIntegrationV2ITSpec ([#2085](https://www.github.com/dasch-swiss/dsp-api/issues/2085)) ([59f93b3](https://www.github.com/dasch-swiss/dsp-api/commit/59f93b318115c204ec3a20da23c97251575084bd))

### [21.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v21.0.0...v21.0.1) (2022-06-23)


### Bug Fixes

* fix RepositoryUpdater by removing old way of adding plugins ([#2082](https://www.github.com/dasch-swiss/dsp-api/issues/2082)) ([6599b68](https://www.github.com/dasch-swiss/dsp-api/commit/6599b684da0e6d6506a311441a0214f50e5fb3d6))

## [21.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v20.4.1...v21.0.0) (2022-06-23)


### ⚠ BREAKING CHANGES

* fix valueHasUri bad values and missing types (DEV-1036) (#2079)

### Bug Fixes

* fix valueHasUri bad values and missing types (DEV-1036) ([#2079](https://www.github.com/dasch-swiss/dsp-api/issues/2079)) ([de1e5a4](https://www.github.com/dasch-swiss/dsp-api/commit/de1e5a4e2ce83ad395a76b33b6e2044db6d3003d))

### [20.4.1](https://www.github.com/dasch-swiss/dsp-api/compare/v20.4.0...v20.4.1) (2022-06-16)


### Bug Fixes

* **admin:** return list labels and comments sorted by language ([#2074](https://www.github.com/dasch-swiss/dsp-api/issues/2074)) ([f3a66cb](https://www.github.com/dasch-swiss/dsp-api/commit/f3a66cb2ada71177ce5c256b36001b4b33072e2d))


### Maintenance

* add missing client test data (DEV-979) ([#2072](https://www.github.com/dasch-swiss/dsp-api/issues/2072)) ([54446bc](https://www.github.com/dasch-swiss/dsp-api/commit/54446bcae2e920581d3d4a6848bdcfa8706d6b22))
* **audio:** remove not required properties ([#2070](https://www.github.com/dasch-swiss/dsp-api/issues/2070)) ([96362f4](https://www.github.com/dasch-swiss/dsp-api/commit/96362f448d0b2ef93cc840685028a79e59026881))
* **exceptions:** Create sbt project "shared" and move exceptions (DEV-990) ([#2075](https://www.github.com/dasch-swiss/dsp-api/issues/2075)) ([c09392d](https://www.github.com/dasch-swiss/dsp-api/commit/c09392d7741caecfb21c8fe63e9922ccc912e7de))
* move value objects to separate project (DEV-615) ([#2069](https://www.github.com/dasch-swiss/dsp-api/issues/2069)) ([b55eb12](https://www.github.com/dasch-swiss/dsp-api/commit/b55eb1228414729dc5b53c6cfc952a5305c7dbcd))
* responder manager as plain case class ([#2073](https://www.github.com/dasch-swiss/dsp-api/issues/2073)) ([7f55697](https://www.github.com/dasch-swiss/dsp-api/commit/7f55697923cfdb6dbcfc6aa35673e3936648572c))
* **user:** add user project (DEV-586) ([#2063](https://www.github.com/dasch-swiss/dsp-api/issues/2063)) ([0c5ec03](https://www.github.com/dasch-swiss/dsp-api/commit/0c5ec03239b28ed2075622825695c7475d248e6b))

## [20.4.0](https://www.github.com/dasch-swiss/dsp-api/compare/v20.3.1...v20.4.0) (2022-05-25)


### Bug Fixes

* **cache:** cache does not update correctly when an ontology is modified (DEV-939) ([#2068](https://www.github.com/dasch-swiss/dsp-api/issues/2068)) ([8541519](https://www.github.com/dasch-swiss/dsp-api/commit/8541519c9a4120b4cfa96b3fea4e071956a2e0c4))


### Enhancements

* **admin:** add list child node deletion route (DEV-729) ([#2064](https://www.github.com/dasch-swiss/dsp-api/issues/2064)) ([179ad19](https://www.github.com/dasch-swiss/dsp-api/commit/179ad19bc25637e73d3e850299877600638fd57f))

### [20.3.1](https://www.github.com/dasch-swiss/dsp-api/compare/v20.3.0...v20.3.1) (2022-05-12)


### Bug Fixes

* **authentication:** Add bouncyCastle dependency (DEV-922) ([#2065](https://www.github.com/dasch-swiss/dsp-api/issues/2065)) ([4ac799d](https://www.github.com/dasch-swiss/dsp-api/commit/4ac799dd62ae93eb43ffce319070d238d47b0fee))

## [20.3.0](https://www.github.com/dasch-swiss/dsp-api/compare/v20.2.1...v20.3.0) (2022-05-12)


### Bug Fixes

* Problem with updating cache after deleting comments (DEV-508) ([#2060](https://www.github.com/dasch-swiss/dsp-api/issues/2060)) ([a9fda7e](https://www.github.com/dasch-swiss/dsp-api/commit/a9fda7e4449f52e61350863e6302cce79202fa92))


### Maintenance

* check that the expected Fuseki version is present (DEV-331) ([#2057](https://www.github.com/dasch-swiss/dsp-api/issues/2057)) ([2a695ec](https://www.github.com/dasch-swiss/dsp-api/commit/2a695ec5d917d02e70ec3d3ddcf1ee6ebe265f05))
* **deps:** bump ZIO version (DEV-893) ([#2056](https://www.github.com/dasch-swiss/dsp-api/issues/2056)) ([933f91e](https://www.github.com/dasch-swiss/dsp-api/commit/933f91e049f4a6392015e11ccce0b9b3caa26657))


### Enhancements

* add Romansh as supported language (DEV-557) ([#2053](https://www.github.com/dasch-swiss/dsp-api/issues/2053)) ([58971c8](https://www.github.com/dasch-swiss/dsp-api/commit/58971c8e5dcdc83d0dcf0456887b42b7dedff0e9))
* **gravsearch:** improve gravsearch performance by using unions in prequery (DEV-492) ([#2045](https://www.github.com/dasch-swiss/dsp-api/issues/2045)) ([40354a7](https://www.github.com/dasch-swiss/dsp-api/commit/40354a7d0ee7bc4954adb87e8b16ba4d9fc45784))

### [20.2.1](https://www.github.com/dasch-swiss/dsp-api/compare/v20.2.0...v20.2.1) (2022-05-05)


### Bug Fixes

* **projectsADM:** fix cache issue in getSingleProjectADM ([#2054](https://www.github.com/dasch-swiss/dsp-api/issues/2054)) ([77bfadc](https://www.github.com/dasch-swiss/dsp-api/commit/77bfadc8b3cc9e92bc5bde10155104043cd979e2))


### Maintenance

* **IIIFService:** zio-fying iiif service (DEV-801) ([#2044](https://www.github.com/dasch-swiss/dsp-api/issues/2044)) ([224b664](https://www.github.com/dasch-swiss/dsp-api/commit/224b6649aa68379bca7531679f5d1b824500b02c))

## [20.2.0](https://www.github.com/dasch-swiss/dsp-api/compare/v20.1.1...v20.2.0) (2022-04-28)


### Bug Fixes

* Cleaning sipi tmp folder results in an error when there are lots of files (DEV-316) ([#2052](https://www.github.com/dasch-swiss/dsp-api/issues/2052)) ([33e6896](https://www.github.com/dasch-swiss/dsp-api/commit/33e689645a899e39b7f9d6e3a0c56fd1d99cc1f2))


### Enhancements

* **error-handling:** return status 504 instead of 500 for triplestore timeout exception (DEV-749) ([#2046](https://www.github.com/dasch-swiss/dsp-api/issues/2046)) ([a47096e](https://www.github.com/dasch-swiss/dsp-api/commit/a47096ebebcc458e01063fac6a01827eeb5312c1))
* **ontology:** allow deleting comments of classes (DEV-804) ([#2048](https://www.github.com/dasch-swiss/dsp-api/issues/2048)) ([eca9206](https://www.github.com/dasch-swiss/dsp-api/commit/eca92066bdb6d48033f9f4590f45dba774bc4be2))
* **ontology:** allow deleting comments of properties (DEV-696) ([#2042](https://www.github.com/dasch-swiss/dsp-api/issues/2042)) ([985c5fd](https://www.github.com/dasch-swiss/dsp-api/commit/985c5fd45dcf2b1c9d4a6d47040165a56b7dfe33))


### Maintenance

* **formatting-logging:** reformat scala code and change logging policy (DEV-839) ([#2051](https://www.github.com/dasch-swiss/dsp-api/issues/2051)) ([5e4e914](https://www.github.com/dasch-swiss/dsp-api/commit/5e4e91499347f4b118b84fa06cb7b0499e4cfecf))
* **formatting:** reformat turtle files (DEV-430) ([#2050](https://www.github.com/dasch-swiss/dsp-api/issues/2050)) ([0389e52](https://www.github.com/dasch-swiss/dsp-api/commit/0389e52fa120d1ee46e40509e5e29c91d0fb17f5))
* **triplestore:** remove embedded-jena-tdb related code ([#2043](https://www.github.com/dasch-swiss/dsp-api/issues/2043)) ([a5ea62e](https://www.github.com/dasch-swiss/dsp-api/commit/a5ea62eeaaadb97caa456e7dc9e6946c44abcf5b))

### [20.1.1](https://www.github.com/dasch-swiss/dsp-api/compare/v20.1.0...v20.1.1) (2022-04-14)


### Bug Fixes

* **sipi:** extract frames from video even without aspect ratio (DEV-802) ([#2041](https://www.github.com/dasch-swiss/dsp-api/issues/2041)) ([57d40f7](https://www.github.com/dasch-swiss/dsp-api/commit/57d40f79beed8035ee461562b54abc347746237b))


### Documentation

* **ingest:** Add accepted file formats to documentation (DEV-677) ([#2038](https://www.github.com/dasch-swiss/dsp-api/issues/2038)) ([f72e7a0](https://www.github.com/dasch-swiss/dsp-api/commit/f72e7a01e9396430e88c75c1ab3ec2743e6cf053))


### Maintenance

* **cacheservice:** use ZIO (DEV-546) ([#2022](https://www.github.com/dasch-swiss/dsp-api/issues/2022)) ([521150f](https://www.github.com/dasch-swiss/dsp-api/commit/521150fbf3dac5ce4c075e6b3ef3c537004a750d))
* **triplestore:** remove graphDB support ([#2037](https://www.github.com/dasch-swiss/dsp-api/issues/2037)) ([bf17bca](https://www.github.com/dasch-swiss/dsp-api/commit/bf17bcad5fd87313b797cdb6187ef7e42d6e2911))

## [20.1.0](https://www.github.com/dasch-swiss/dsp-api/compare/v20.0.0...v20.1.0) (2022-04-07)


### Bug Fixes

* docs/requirements.txt to reduce vulnerabilities ([#2034](https://www.github.com/dasch-swiss/dsp-api/issues/2034)) ([b07600d](https://www.github.com/dasch-swiss/dsp-api/commit/b07600dbb45195549248f493401178c2ff1da763))


### Maintenance

* distinguish between compile, runtime and test dependencies ([#2028](https://www.github.com/dasch-swiss/dsp-api/issues/2028)) ([7cb326f](https://www.github.com/dasch-swiss/dsp-api/commit/7cb326ff5804b46995d25ce301a17c153af93036))
* inventory and upgrade of dependencies (DEV-478) ([#2033](https://www.github.com/dasch-swiss/dsp-api/issues/2033)) ([470b77f](https://www.github.com/dasch-swiss/dsp-api/commit/470b77fb8b6e7b0c37392414fe96f4864231e3d0))


### Documentation

* replace Bazel and Intellij documentation with SBT and VSCode (DEV-607) ([#2035](https://www.github.com/dasch-swiss/dsp-api/issues/2035)) ([603efef](https://www.github.com/dasch-swiss/dsp-api/commit/603efeffa35204dcbe59554f4ba33cc58c1e66ae))


### Enhancements

* **ontology:** Add support for additional ontologies (DEV-512) ([#2029](https://www.github.com/dasch-swiss/dsp-api/issues/2029)) ([50e3186](https://www.github.com/dasch-swiss/dsp-api/commit/50e318628bf7b6e30e4dfd2472e69c3b8ccd65e2))
* **sipi:** upload video support (DEV-771 / DEV-207) ([#1952](https://www.github.com/dasch-swiss/dsp-api/issues/1952)) ([47f2e28](https://www.github.com/dasch-swiss/dsp-api/commit/47f2e28817fc98af9998a19d56248b638d8ceace))

## [20.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v19.0.0...v20.0.0) (2022-03-31)


### ⚠ BREAKING CHANGES

* **ontology:** make knora-base:lastModificationDate required property (#2018)

### Maintenance

* fix docker containers timezone ([#2027](https://www.github.com/dasch-swiss/dsp-api/issues/2027)) ([6bbb3fe](https://www.github.com/dasch-swiss/dsp-api/commit/6bbb3fe474fe6a558b0b99f0a833c1a0ed1e1454))


### Enhancements

* **ontology:** make knora-base:lastModificationDate required property ([#2018](https://www.github.com/dasch-swiss/dsp-api/issues/2018)) ([64cdce9](https://www.github.com/dasch-swiss/dsp-api/commit/64cdce9dfa305f1e514ada184777e4c0942ef0e2))

## [19.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v18.0.0...v19.0.0) (2022-03-24)


### ⚠ BREAKING CHANGES

* **authentication:** add server specific issuer to JWT token (DEV-555) (#2024)

### Bug Fixes

* **authentication:** add server specific issuer to JWT token (DEV-555) ([#2024](https://www.github.com/dasch-swiss/dsp-api/issues/2024)) ([4bd5b2f](https://www.github.com/dasch-swiss/dsp-api/commit/4bd5b2fccd8ef34c5ff8240269e3c290ab106850))
* **version:** fix displayed versions ([#2026](https://www.github.com/dasch-swiss/dsp-api/issues/2026)) ([566285c](https://www.github.com/dasch-swiss/dsp-api/commit/566285c227a59f2a6efc93ded171ab548efde3a2))


### Maintenance

* improve logging (DEV-634) ([#2021](https://www.github.com/dasch-swiss/dsp-api/issues/2021)) ([85d1057](https://www.github.com/dasch-swiss/dsp-api/commit/85d1057062cb3d76d083b684d21ece8dcb46a1a4))
* remove warnings (DEV-621) ([#2015](https://www.github.com/dasch-swiss/dsp-api/issues/2015)) ([70630f1](https://www.github.com/dasch-swiss/dsp-api/commit/70630f17de1d684b15726a9e28cf8e58193104cf))
* **test:** get tests to run in vs code (DEV-601) ([#2020](https://www.github.com/dasch-swiss/dsp-api/issues/2020)) ([747d13d](https://www.github.com/dasch-swiss/dsp-api/commit/747d13de9a0eee479decd48b7d3a186b49f81a2b))

## [18.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.5.3...v18.0.0) (2022-03-08)


### ⚠ BREAKING CHANGES

* **standoff:** return XML alongside HTML for textValue with custom standoff mapping and default XSL transformation (DEV-201) (#1991)

### Bug Fixes

* Use correct docker image tag after publishing (DEV-614) ([#2016](https://www.github.com/dasch-swiss/dsp-api/issues/2016)) ([7649515](https://www.github.com/dasch-swiss/dsp-api/commit/7649515230fa0048b12a1e6cb113e8cce7e73c54))


### Maintenance

* improve code structure (DEV-612) ([#2012](https://www.github.com/dasch-swiss/dsp-api/issues/2012)) ([eac0049](https://www.github.com/dasch-swiss/dsp-api/commit/eac0049773c288d0b2f05c626662585a913cbaef))


### Enhancements

* **standoff:** return XML alongside HTML for textValue with custom standoff mapping and default XSL transformation (DEV-201) ([#1991](https://www.github.com/dasch-swiss/dsp-api/issues/1991)) ([2548b8f](https://www.github.com/dasch-swiss/dsp-api/commit/2548b8f2cc75e8350091aefd70f62d66d8605428))

### [17.5.3](https://www.github.com/dasch-swiss/dsp-api/compare/v17.5.2...v17.5.3) (2022-03-04)


### Bug Fixes

* **RepositoryUpdater:** make sure temp directories are deleted ([#2010](https://www.github.com/dasch-swiss/dsp-api/issues/2010)) ([9c9a1bd](https://www.github.com/dasch-swiss/dsp-api/commit/9c9a1bddf32c80ffd1eea30806a311bd3b71831b))


### Documentation

* fix permissions design documentation (DEV-495) ([#1997](https://www.github.com/dasch-swiss/dsp-api/issues/1997)) ([5154adc](https://www.github.com/dasch-swiss/dsp-api/commit/5154adc8620f5b966419bea187030dbd92b236fb))


### Maintenance

* fix docker image name (DEV-574) ([#2007](https://www.github.com/dasch-swiss/dsp-api/issues/2007)) ([7a186ba](https://www.github.com/dasch-swiss/dsp-api/commit/7a186bafa579b57d838db2bfcb31098aac115a02))
* remove fuseki image creation and change sipi image creation to sbt (DEV-544) ([#2011](https://www.github.com/dasch-swiss/dsp-api/issues/2011)) ([eed2767](https://www.github.com/dasch-swiss/dsp-api/commit/eed2767103b552a0f895aeb18252deecb7cc4497))
* start on a functional domain design implementation for ontologies (DEV-227) ([#2009](https://www.github.com/dasch-swiss/dsp-api/issues/2009)) ([54cee7a](https://www.github.com/dasch-swiss/dsp-api/commit/54cee7a6711d38d7d11a2c95d95c16e71e200d64))

### [17.5.2](https://www.github.com/dasch-swiss/dsp-api/compare/v17.5.1...v17.5.2) (2022-02-23)


### Bug Fixes

* **permissions:** Update default object access permissions (DEV-514) ([#2004](https://www.github.com/dasch-swiss/dsp-api/issues/2004)) ([04a8d3d](https://www.github.com/dasch-swiss/dsp-api/commit/04a8d3d544fab8e4bc883831d20eaa638f8ac9aa))
* **timeout:** Increase timeouts (DEV-536) ([#2005](https://www.github.com/dasch-swiss/dsp-api/issues/2005)) ([f1f8005](https://www.github.com/dasch-swiss/dsp-api/commit/f1f8005244a346f64761cad8d7cb5a5144d407f4))


### Maintenance

* BAZEL to SBT migration (DEV-508) ([#2002](https://www.github.com/dasch-swiss/dsp-api/issues/2002)) ([38faa9e](https://www.github.com/dasch-swiss/dsp-api/commit/38faa9eb38b77d082d2f17a7cf220408ca409b3b))

### [17.5.1](https://www.github.com/dasch-swiss/dsp-api/compare/v17.5.0...v17.5.1) (2022-02-16)


### Maintenance

* **deps:** upgrade Jena Fuseki docker image to v2.0.8 ([#2001](https://www.github.com/dasch-swiss/dsp-api/issues/2001)) ([3e2eccc](https://www.github.com/dasch-swiss/dsp-api/commit/3e2eccc6a7a38b0e03796a2db987cb97b886c662))
* **deps:** upgrate Jena API to v4.4.0 ([#1999](https://www.github.com/dasch-swiss/dsp-api/issues/1999)) ([3eecc69](https://www.github.com/dasch-swiss/dsp-api/commit/3eecc69f0394afde32eb0698005c4d9840ab9a3d))


### Documentation

* fix markdown issues in documentation (DEV-504) ([#2003](https://www.github.com/dasch-swiss/dsp-api/issues/2003)) ([ff6b4cf](https://www.github.com/dasch-swiss/dsp-api/commit/ff6b4cf4ae610399bc01c04304f8f9fa94e3e0b7))

## [17.5.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.4.1...v17.5.0) (2022-02-11)


### Enhancements

* **ontologies:** make comments optional for property and class creation (DEV-342) ([#1996](https://www.github.com/dasch-swiss/dsp-api/issues/1996)) ([a3c286c](https://www.github.com/dasch-swiss/dsp-api/commit/a3c286c3ab90e713c5a7929d69517d1dbb848d40))

### [17.4.1](https://www.github.com/dasch-swiss/dsp-api/compare/v17.4.0...v17.4.1) (2022-02-07)


### Maintenance

* **deps:** upgrade Jena to v4.3.2 (DEV-473) ([#1995](https://www.github.com/dasch-swiss/dsp-api/issues/1995)) ([216dcb4](https://www.github.com/dasch-swiss/dsp-api/commit/216dcb432b79812551d50f4a05375cee8f379852))
* **deps:** upgrade titanium-json-ld to v1.2.0 & jakarta-json to v2.0.1 (DEV-335) ([#1993](https://www.github.com/dasch-swiss/dsp-api/issues/1993)) ([ad01bf9](https://www.github.com/dasch-swiss/dsp-api/commit/ad01bf996de77d72934671de2479a206ca80e365))

## [17.4.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.3.1...v17.4.0) (2022-02-04)


### Bug Fixes

* **version-upgrade:** add upgrade plugin for ArchiveRepresentation and DeletedResource (DEV-467) ([#1992](https://www.github.com/dasch-swiss/dsp-api/issues/1992)) ([e1566e9](https://www.github.com/dasch-swiss/dsp-api/commit/e1566e999d67fab57218e9ec2a5f209b44d82af9))


### Maintenance

* add support for building native API and Fuseki Docker images on Apple M1 (DEV-435) ([#1987](https://www.github.com/dasch-swiss/dsp-api/issues/1987)) ([ab80e72](https://www.github.com/dasch-swiss/dsp-api/commit/ab80e72047dd0ce7fc18e874a2712074908c2d7b))
* refactor test models (DEV-264) ([#1975](https://www.github.com/dasch-swiss/dsp-api/issues/1975)) ([65952f9](https://www.github.com/dasch-swiss/dsp-api/commit/65952f963417d0a7f546d04b172ff768382feae9))


### Enhancements

* **resource:** add ArchiveRepresentation to API V1 (DEV-393) (DEV-394) ([#1984](https://www.github.com/dasch-swiss/dsp-api/issues/1984)) ([65b88a2](https://www.github.com/dasch-swiss/dsp-api/commit/65b88a207dd5a68413f4fd365a3ee7bd566cb1a2))
* **UUID:** add IRI validation that allows only to create IRIs using UUID version 4 and 5 (DEV-402) ([#1990](https://www.github.com/dasch-swiss/dsp-api/issues/1990)) ([74d4344](https://www.github.com/dasch-swiss/dsp-api/commit/74d43441e6960acd6e86ea2a67ebdf3f6fdf4125))

### [17.3.1](https://www.github.com/dasch-swiss/dsp-api/compare/v17.3.0...v17.3.1) (2022-01-28)


### Bug Fixes

* **ontology:** Sub-properties of link values aren't created correctly (DEV-426) ([#1985](https://www.github.com/dasch-swiss/dsp-api/issues/1985)) ([70a8b08](https://www.github.com/dasch-swiss/dsp-api/commit/70a8b08e0bd18a8affc89c6136f166ca21a5f27f))


### Maintenance

* **deps:** bump fuseki image to 2.0.7 (DEV-389) ([#1983](https://www.github.com/dasch-swiss/dsp-api/issues/1983)) ([fcbfb1d](https://www.github.com/dasch-swiss/dsp-api/commit/fcbfb1dcdf3c8273618bc3288ecb7bf236104c65))
* **license:** update the license (DEV-374) ([#1981](https://www.github.com/dasch-swiss/dsp-api/issues/1981)) ([044fdc5](https://www.github.com/dasch-swiss/dsp-api/commit/044fdc56cec038ed3fea1c00cb39563976005b9b))

## [17.3.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.2.0...v17.3.0) (2022-01-17)


### Bug Fixes

* **ontology:** DSP-API creates wrong partOfValue property (DEV-216) ([#1978](https://www.github.com/dasch-swiss/dsp-api/issues/1978)) ([27b5c86](https://www.github.com/dasch-swiss/dsp-api/commit/27b5c866f29795f49dbf584ca20245e90d210d13))
* **resource:** return sensible CreationDate for DeletedResource ([#1979](https://www.github.com/dasch-swiss/dsp-api/issues/1979)) ([1658103](https://www.github.com/dasch-swiss/dsp-api/commit/1658103d27051b5920b68b01f6b863be7c55e5ab))


### Enhancements

* **resource:** add support for 7z files in ArchiveRepresentation (DEV-322) ([#1977](https://www.github.com/dasch-swiss/dsp-api/issues/1977)) ([729689c](https://www.github.com/dasch-swiss/dsp-api/commit/729689c7111bc907f1b108242475ae2fe342b2a7))


### Maintenance

* **admin:** refactor projects & users value objects (DEV-240) ([#1976](https://www.github.com/dasch-swiss/dsp-api/issues/1976)) ([563d252](https://www.github.com/dasch-swiss/dsp-api/commit/563d25255d3621f8b2d803e5133a9974eb000c0a))
* **CI:** add disk cache and other cleanup (DEV-388) ([#1982](https://www.github.com/dasch-swiss/dsp-api/issues/1982)) ([e590d12](https://www.github.com/dasch-swiss/dsp-api/commit/e590d12c58fafffe3428f99f17a952c6700fb4fd))

## [17.2.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.1.0...v17.2.0) (2022-01-10)


### Bug Fixes

* **search:** Return matching sub-nodes when searching for list label (DEV-158) ([#1973](https://www.github.com/dasch-swiss/dsp-api/issues/1973)) ([7e8c759](https://www.github.com/dasch-swiss/dsp-api/commit/7e8c759e8d1f132832cb8acf140be8017e48fd27))


### Enhancements

* return a DeletedResource or DeletedValue instead of 404 if a deleted resource or value is requested (DEV-226) ([#1960](https://www.github.com/dasch-swiss/dsp-api/issues/1960)) ([c78e252](https://www.github.com/dasch-swiss/dsp-api/commit/c78e2522a96daf3fc52dc73d7daddf8f2a7d8c6a))

## [17.1.0](https://www.github.com/dasch-swiss/dsp-api/compare/v17.0.4...v17.1.0) (2021-12-20)


### Enhancements

* **listsADM:** add canDeleteList route ([#1968](https://www.github.com/dasch-swiss/dsp-api/issues/1968)) ([c276625](https://www.github.com/dasch-swiss/dsp-api/commit/c27662540f4ae637c66f394c552cc7721a04cf23))


### Maintenance

* **deps:** bump log4j to 2.17.0 and Fuseki to 4.3.2 (DEV-334) ([#1972](https://www.github.com/dasch-swiss/dsp-api/issues/1972)) ([afb6587](https://www.github.com/dasch-swiss/dsp-api/commit/afb6587a772de20ebebacf9f8d628387e3b43455))

### [17.0.4](https://www.github.com/dasch-swiss/dsp-api/compare/v17.0.3...v17.0.4) (2021-12-17)


### Bug Fixes

* **authentication:** delete cookie (in chrome) on logout (DEV-325) ([#1970](https://www.github.com/dasch-swiss/dsp-api/issues/1970)) ([b2c9204](https://www.github.com/dasch-swiss/dsp-api/commit/b2c9204af61d56ac8cf486e4f30a8f5e8b6cb742))
* **candeletecardinalities:** return canDoResponse of false instead of throwing an exception for inherited cardinalities (DEV-314) ([#1966](https://www.github.com/dasch-swiss/dsp-api/issues/1966)) ([55b5d4b](https://www.github.com/dasch-swiss/dsp-api/commit/55b5d4b1e6494129553a2b70a43af506f09a8d79))
* **ontology:** cardinality of one can be added to classes as long as not used in data ([#1958](https://www.github.com/dasch-swiss/dsp-api/issues/1958)) ([2cebac7](https://www.github.com/dasch-swiss/dsp-api/commit/2cebac7d6ed8d717c09b062427154504baf4fee6))


### Maintenance

* bump logging libraries (DEV-333) ([#1969](https://www.github.com/dasch-swiss/dsp-api/issues/1969)) ([f680c4f](https://www.github.com/dasch-swiss/dsp-api/commit/f680c4ff3da0af844b96c7a6cde42e2deba0c87a))

### [17.0.3](https://www.github.com/dasch-swiss/dsp-api/compare/v17.0.2...v17.0.3) (2021-12-14)


### Maintenance

* bump Fuseki (log4shell fix) (IT-4) ([#1965](https://www.github.com/dasch-swiss/dsp-api/issues/1965)) ([86fa251](https://www.github.com/dasch-swiss/dsp-api/commit/86fa251e931e8d23308fcd2fe54b2ee574c822bb))
* **projectMetadataV2:** remove projectMetadataV2 implementation ([#1962](https://www.github.com/dasch-swiss/dsp-api/issues/1962)) ([7b95d66](https://www.github.com/dasch-swiss/dsp-api/commit/7b95d66e1adf6a3003700758494a4725fabf956d))

### [17.0.2](https://www.github.com/dasch-swiss/dsp-api/compare/v17.0.1...v17.0.2) (2021-12-10)


### Maintenance

* bump db version (add shiro.ini)(DEV-302)([#1961](https://www.github.com/dasch-swiss/dsp-api/issues/1961)) ([d147bf6](https://www.github.com/dasch-swiss/dsp-api/commit/d147bf6b662032ca83165ceaa36a3be6ebde48c6))

### [17.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v17.0.0...v17.0.1) (2021-12-06)


### Maintenance

* fix issues with fuseki (DEV-277) ([#1953](https://www.github.com/dasch-swiss/dsp-api/issues/1953)) ([4c1a5f1](https://www.github.com/dasch-swiss/dsp-api/commit/4c1a5f17ee343f9fd3f42780d8a85e399efae51b))


### Documentation

* Updated readme ([#1956](https://www.github.com/dasch-swiss/dsp-api/issues/1956)) ([774b68d](https://www.github.com/dasch-swiss/dsp-api/commit/774b68dacadb14ad337026cf3a02481bd9dc95c9))

## [17.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v16.0.1...v17.0.0) (2021-11-25)


### ⚠ BREAKING CHANGES

* add archive representation to DSP-API (DEV-17) (#1926)

### Maintenance

* bump fuseki base container version ([#1946](https://www.github.com/dasch-swiss/dsp-api/issues/1946)) ([cf8bdec](https://www.github.com/dasch-swiss/dsp-api/commit/cf8bdec91c15b07a303e6661ad8e1cc861499cfc))
* bump java and sipi version (only security updates) (DEV-263) ([#1950](https://www.github.com/dasch-swiss/dsp-api/issues/1950)) ([fe6106f](https://www.github.com/dasch-swiss/dsp-api/commit/fe6106f551cfc48822058d2ea54a3a2b1145a4e1))


### Enhancements

* add archive representation to DSP-API (DEV-17) ([#1926](https://www.github.com/dasch-swiss/dsp-api/issues/1926)) ([0123a8f](https://www.github.com/dasch-swiss/dsp-api/commit/0123a8f62b08c31e053c337d22c9d8dffaf321c5))

### [16.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v16.0.0...v16.0.1) (2021-11-22)


### Bug Fixes

* **canDeleteCardinalities:** canDeleteCardinalities checks too eagerly (DEV-187) ([#1941](https://www.github.com/dasch-swiss/dsp-api/issues/1941)) ([298ba47](https://www.github.com/dasch-swiss/dsp-api/commit/298ba470537104d4526d4d32a7b19f4821d06ac1))

## [16.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v15.1.3...v16.0.0) (2021-11-19)

### ⚠ BREAKING CHANGES

* **listsADM:** remove new lists implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))

### Bug Fixes

* **projectsADM:** clear cache after changing project (DEV-239) ([#1943](https://www.github.com/dasch-swiss/dsp-api/issues/1943)) ([17c5c09](https://www.github.com/dasch-swiss/dsp-api/commit/17c5c093381a351beccac3a18df5136f02a970c7))

### Maintenance

* **groupsADM:** improve value objects implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))
* **listsADM:** remove new lists implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))
* release v16.0.0 ([8e5f494](https://www.github.com/dasch-swiss/dsp-api/commit/8e5f494ca5bb2f96922f817bfbea21bdf1da73d7))
* release v16.0.0 ([ba6923d](https://www.github.com/dasch-swiss/dsp-api/commit/ba6923da875271b1b8797343238ba4f8b01dbafa))

### [15.1.3](https://www.github.com/dasch-swiss/dsp-api/compare/v15.1.2...v16.0.0) (2021-11-19)

### ⚠ BREAKING CHANGES

* **listsADM:** remove new lists implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))

### Bug Fixes

* **projectsADM:** clear cache after changing project (DEV-239) ([#1943](https://www.github.com/dasch-swiss/dsp-api/issues/1943)) ([17c5c09](https://www.github.com/dasch-swiss/dsp-api/commit/17c5c093381a351beccac3a18df5136f02a970c7))

### Maintenance

* **groupsADM:** improve value objects implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))
* **listsADM:** remove new lists implementation (DEV-160) ([#1932](https://www.github.com/dasch-swiss/dsp-api/issues/1932)) ([24e34dd](https://www.github.com/dasch-swiss/dsp-api/commit/24e34ddc20a4f3978b57b539db711afae34d0e7c))



### [15.1.2](https://www.github.com/dasch-swiss/dsp-api/compare/v15.1.1...v15.1.2) (2021-11-12)


### Maintenance

* bump bazel ([#1938](https://www.github.com/dasch-swiss/dsp-api/issues/1938)) ([39417e6](https://www.github.com/dasch-swiss/dsp-api/commit/39417e61bd41f1f4eaf0e4ad25b5944faa330dae))
* improve validation handling (DEV-228) ([#1937](https://www.github.com/dasch-swiss/dsp-api/issues/1937)) ([94d7d3f](https://www.github.com/dasch-swiss/dsp-api/commit/94d7d3fe882134c0a9b31124050a71ab7fe2deb6))

### [15.1.1](https://www.github.com/dasch-swiss/dsp-api/compare/v15.1.0...v15.1.1) (2021-11-09)


### Bug Fixes

* **list:** add support for special characters in list update (DEV-200) ([#1934](https://www.github.com/dasch-swiss/dsp-api/issues/1934)) ([3c2865c](https://www.github.com/dasch-swiss/dsp-api/commit/3c2865cf411c57891aa7b44118a6c71878338070))


### Maintenance

* **init-db:** init db test data from test server (DEV-198) ([#1936](https://www.github.com/dasch-swiss/dsp-api/issues/1936)) ([1c24bea](https://www.github.com/dasch-swiss/dsp-api/commit/1c24beaf2ce01162569c0e619bf268f4684ac753))

## [15.1.0](https://www.github.com/dasch-swiss/dsp-api/compare/v15.0.3...v15.1.0) (2021-11-03)


### Bug Fixes

* **users:** fix bug adding user to group or project (DEV-184) ([#1925](https://www.github.com/dasch-swiss/dsp-api/issues/1925)) ([a24a320](https://www.github.com/dasch-swiss/dsp-api/commit/a24a320331e47fb12474bd3345d4e909544019e5))


### Enhancements

* add value objects to list routes - old and new (DEV-65) ([#1917](https://www.github.com/dasch-swiss/dsp-api/issues/1917)) ([7752a36](https://www.github.com/dasch-swiss/dsp-api/commit/7752a364e2e361f354c060b428f9e565edd15741))


### Maintenance

* bump sipi version (DEV-188) ([#1931](https://www.github.com/dasch-swiss/dsp-api/issues/1931)) ([d302b5e](https://www.github.com/dasch-swiss/dsp-api/commit/d302b5e953e2fa3eac5e5a5bdf041dce3582e07e))
* change license to Apache 2.0 (DEV-82) ([#1924](https://www.github.com/dasch-swiss/dsp-api/issues/1924)) ([2d39a1f](https://www.github.com/dasch-swiss/dsp-api/commit/2d39a1fb4c1103fa791966a54ec6fc772d355718))
* **deps:** bump mkdocs from 1.1.2 to 1.2.3 in /docs ([#1927](https://www.github.com/dasch-swiss/dsp-api/issues/1927)) ([cbbf1b6](https://www.github.com/dasch-swiss/dsp-api/commit/cbbf1b65d4200e21c63786a2cda5fd0c15c3bfd5))
* fix warnings (DEV-80) ([#1929](https://www.github.com/dasch-swiss/dsp-api/issues/1929)) ([1368769](https://www.github.com/dasch-swiss/dsp-api/commit/136876910d1991ff0e0749c92e702f3bf438247f))

### [15.0.3](https://www.github.com/dasch-swiss/dsp-api/compare/v15.0.2...v15.0.3) (2021-10-21)


### Bug Fixes

* **list:** find list labels in full-text search ([#1922](https://www.github.com/dasch-swiss/dsp-api/issues/1922)) ([cc3b06c](https://www.github.com/dasch-swiss/dsp-api/commit/cc3b06c8638838ead6ea5753d8898a31e4fb1c40))

### [15.0.2](https://www.github.com/dasch-swiss/dsp-api/compare/v15.0.1...v15.0.2) (2021-10-14)


### Bug Fixes

* **authenticator:** improve performance ([#1914](https://www.github.com/dasch-swiss/dsp-api/issues/1914)) ([d6a0d27](https://www.github.com/dasch-swiss/dsp-api/commit/d6a0d2747eb7e39ad26b34648505ada15b7fc32b))
* **groups:** update test data and documentation to use language specific group descriptions (DEV-123) ([#1921](https://www.github.com/dasch-swiss/dsp-api/issues/1921)) ([0f45b51](https://www.github.com/dasch-swiss/dsp-api/commit/0f45b519bd0ce7842bc07633eccd5236f60086f8))
* removing cardinality of a link property (DEV-90) ([#1919](https://www.github.com/dasch-swiss/dsp-api/issues/1919)) ([c79c194](https://www.github.com/dasch-swiss/dsp-api/commit/c79c194b0f1a1c6c8f31bdb20a04ad9266008572))


### Maintenance

* **groups:** refactor groups route using value objects (DEV-66) ([#1913](https://www.github.com/dasch-swiss/dsp-api/issues/1913)) ([1cd98e6](https://www.github.com/dasch-swiss/dsp-api/commit/1cd98e638ca788b2ce93c3fa5b15be6f528ed19a))
* **knora-base:** fix typo ([#1918](https://www.github.com/dasch-swiss/dsp-api/issues/1918)) ([720aa65](https://www.github.com/dasch-swiss/dsp-api/commit/720aa65986a10536d2f33c56a548b058f91be2bb))
* **projects:** cleaner value objects usage in addProject route (DEV-119) ([#1920](https://www.github.com/dasch-swiss/dsp-api/issues/1920)) ([32b9e49](https://www.github.com/dasch-swiss/dsp-api/commit/32b9e4990bae1b17a23d08aea4f27438e4e2e9e2))

### [15.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v15.0.0...v15.0.1) (2021-09-29)


### Bug Fixes

* **candeletecardinalities:** return correct response on route negative case (DEV-36) ([#1910](https://www.github.com/dasch-swiss/dsp-api/issues/1910)) ([652c747](https://www.github.com/dasch-swiss/dsp-api/commit/652c747399aac347a935f2a6dcfb061835eb4cf1))
* **escape-special-characters:** escape special characters in user routes (DSP-1557) ([#1902](https://www.github.com/dasch-swiss/dsp-api/issues/1902)) ([689d92a](https://www.github.com/dasch-swiss/dsp-api/commit/689d92ad076b84a544719c135e1b36bc78260309))


### Maintenance

* **contributors:** remove contributors file (DEV-77) ([#1911](https://www.github.com/dasch-swiss/dsp-api/issues/1911)) ([7d925b6](https://www.github.com/dasch-swiss/dsp-api/commit/7d925b6a1a4d63a5d01cebbc18858c31e60e0f62))
* **projects:** refactor projects route with value objects (DEV-64) ([#1909](https://www.github.com/dasch-swiss/dsp-api/issues/1909)) ([172cf77](https://www.github.com/dasch-swiss/dsp-api/commit/172cf77c06844edc9924b06739bcba8916039c62))
* reformatting Scala files (DSP-1897) ([#1908](https://www.github.com/dasch-swiss/dsp-api/issues/1908)) ([8df70a2](https://www.github.com/dasch-swiss/dsp-api/commit/8df70a27c85a25237425f9a7a181d84fb121870a))

## [15.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v14.1.0...v15.0.0) (2021-09-14)


### ⚠ BREAKING CHANGES

* **ontology:** use patch instead of delete for deleting cardinalities (DSP-1700) (#1903)

### Documentation

* add username to changeable attributes (DSP-1895) ([#1904](https://www.github.com/dasch-swiss/dsp-api/issues/1904)) ([719cd0d](https://www.github.com/dasch-swiss/dsp-api/commit/719cd0dbfc60aae1c80d3b0e4e4ae09febe37791))


### Maintenance

* **ontology:** use patch instead of delete for deleting cardinalities (DSP-1700) ([#1903](https://www.github.com/dasch-swiss/dsp-api/issues/1903)) ([91ef4ec](https://www.github.com/dasch-swiss/dsp-api/commit/91ef4ec0a810ed347702bbe49b470505eb3c3067))

## [14.1.0](https://www.github.com/dasch-swiss/dsp-api/compare/v14.0.1...v14.1.0) (2021-08-19)


### Bug Fixes

* **ontology V2:** use internal iri when updating a property (DSP-1868) ([#1898](https://www.github.com/dasch-swiss/dsp-api/issues/1898)) ([a746f65](https://www.github.com/dasch-swiss/dsp-api/commit/a746f65c3f5980a45d99a8c6d4a70205e24368cb))


### Enhancements

* **v2-ontologies:** add remove cardinalities from class if property not used in resources (DSP-1700) ([#1869](https://www.github.com/dasch-swiss/dsp-api/issues/1869)) ([a30668b](https://www.github.com/dasch-swiss/dsp-api/commit/a30668b04201c29ed522ab3c48dcc0acea630f89))

### [14.0.1](https://www.github.com/dasch-swiss/dsp-api/compare/v14.0.0...v14.0.1) (2021-08-04)


### Bug Fixes

* **add-test-file:** add response file for test case (DSP-1841) ([#1894](https://www.github.com/dasch-swiss/dsp-api/issues/1894)) ([028e685](https://www.github.com/dasch-swiss/dsp-api/commit/028e685f31d95604df78ecf09aad908728fab82c))

## [14.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.12.0...v14.0.0) (2021-08-02)


### ⚠ BREAKING CHANGES

* **projects:** Change shortname to xsd:NCName forma, Escape special character in payloads of projects endpoints (DSP-1555 ) (#1886)

### Bug Fixes

* **api-v2, api-admin:** ontology name and project name should be URL safe (DSP-1749) ([#1889](https://www.github.com/dasch-swiss/dsp-api/issues/1889)) ([17601a7](https://www.github.com/dasch-swiss/dsp-api/commit/17601a78b47ed7957b4e98dd77ce354e74c2f612))
* **permissions:** reject malformed doap and ap create/update request (DSP-1328) ([#1890](https://www.github.com/dasch-swiss/dsp-api/issues/1890)) ([3e3a3ce](https://www.github.com/dasch-swiss/dsp-api/commit/3e3a3ce98a5a85aa4714388681dad55eba75c688))


### Enhancements

* **customIRIs:** custom IRIs must contain a UUID (DSP-1763) ([#1884](https://www.github.com/dasch-swiss/dsp-api/issues/1884)) ([593d9cb](https://www.github.com/dasch-swiss/dsp-api/commit/593d9cb30a7fb332f8062898bcfa07abf1e7951d))
* **projects:** Change shortname to xsd:NCName forma, Escape special character in payloads of projects endpoints (DSP-1555 ) ([#1886](https://www.github.com/dasch-swiss/dsp-api/issues/1886)) ([b3c2d5f](https://www.github.com/dasch-swiss/dsp-api/commit/b3c2d5f82072d507d8cc5c2ab5df76c40d3de22d))
* **resource-metadata:** return resource metadata after metadata update request (DSP-1828) ([#1893](https://www.github.com/dasch-swiss/dsp-api/issues/1893)) ([a4e878a](https://www.github.com/dasch-swiss/dsp-api/commit/a4e878a7354a8cc5f8d3c949a89a5bbe1d693953))
* **video:** add support for video/mp4 to both v1 and v2 (DSP-1204) ([#1891](https://www.github.com/dasch-swiss/dsp-api/issues/1891)) ([83fb4b8](https://www.github.com/dasch-swiss/dsp-api/commit/83fb4b89444de54b129aaa5f0ffc51d958210940))

## [13.12.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.11.0...v13.12.0) (2021-06-24)


### Enhancements

* **resourceHistoryEvents:** route for resource history events (DSP-1749) ([#1882](https://www.github.com/dasch-swiss/dsp-api/issues/1882)) ([f86de53](https://www.github.com/dasch-swiss/dsp-api/commit/f86de53ddcee6e4de6dfbe46fb33c6c9775ef872))

## [13.11.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.10.0...v13.11.0) (2021-06-17)


### Enhancements

* **events:** update resource last modification date event ([#1877](https://www.github.com/dasch-swiss/dsp-api/issues/1877)) ([d5e70ba](https://www.github.com/dasch-swiss/dsp-api/commit/d5e70ba25986a2a3fef344112cd46f5b13855929))


### Maintenance

* **build:** cleanup ([#1880](https://www.github.com/dasch-swiss/dsp-api/issues/1880)) ([749e8ea](https://www.github.com/dasch-swiss/dsp-api/commit/749e8eae664a12e753d73fd497b1d6236fbc711d))
* **cache-service:** add in-memory implementation ([#1870](https://www.github.com/dasch-swiss/dsp-api/issues/1870)) ([61531ab](https://www.github.com/dasch-swiss/dsp-api/commit/61531ab3a9f227049ba9fbaf4339aabadf9e576d))
* **gh-ci:** update docs deployment (DSP-1741) ([#1878](https://www.github.com/dasch-swiss/dsp-api/issues/1878)) ([ff65323](https://www.github.com/dasch-swiss/dsp-api/commit/ff6532310818e181a946634f7518108b679bee03))

## [13.10.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.9.2...v13.10.0) (2021-06-09)


### Enhancements

* **gravsearch:** use layer info for topological order permutations (DSP-1389) ([#1872](https://www.github.com/dasch-swiss/dsp-api/issues/1872)) ([b49d5ba](https://www.github.com/dasch-swiss/dsp-api/commit/b49d5bad33c3ff057b221eb2e4067618ab2afd1f))


### Documentation

* prepare documentation for docs.dasch.swiss (DSP-1721) ([#1873](https://www.github.com/dasch-swiss/dsp-api/issues/1873)) ([66751a0](https://www.github.com/dasch-swiss/dsp-api/commit/66751a08a300a2b7e7b5725f0edc0d4bd97a7cac))

### [13.9.2](https://www.github.com/dasch-swiss/dsp-api/compare/v13.9.1...v13.9.2) (2021-06-02)


### Maintenance

* **sipi:** add comments ([#1864](https://www.github.com/dasch-swiss/dsp-api/issues/1864)) ([06e8b0c](https://www.github.com/dasch-swiss/dsp-api/commit/06e8b0cac5d849a50d85124e2fa262223b9cd603))


### Documentation

* **ontology:** update term ([#1865](https://www.github.com/dasch-swiss/dsp-api/issues/1865)) ([cd37580](https://www.github.com/dasch-swiss/dsp-api/commit/cd375806a6bd313806a759276bb3009756f9b276))

### [13.9.1](https://www.github.com/dasch-swiss/dsp-api/compare/v13.9.0...v13.9.1) (2021-05-28)


### Maintenance

* **bazel:** bump bazel version ([#1866](https://www.github.com/dasch-swiss/dsp-api/issues/1866)) ([c754cbf](https://www.github.com/dasch-swiss/dsp-api/commit/c754cbf534b1c44116cbded35bf19719dc4ace12))

## [13.9.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.8.0...v13.9.0) (2021-05-25)


### Enhancements

* **api-v2:** Add routes for checking whether ontology entities can be changed (DSP-1621) ([#1861](https://www.github.com/dasch-swiss/dsp-api/issues/1861)) ([fdd098f](https://www.github.com/dasch-swiss/dsp-api/commit/fdd098f38acd2538a8a06bae79cc934703219437))

## [13.8.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.7.0...v13.8.0) (2021-05-19)


### Bug Fixes

* **api-v2:** Update subclasses in ontology cache when base class changes (DSP-1643) ([#1860](https://www.github.com/dasch-swiss/dsp-api/issues/1860)) ([beb951d](https://www.github.com/dasch-swiss/dsp-api/commit/beb951db46e9d73631667c40168a67dc07a9605c))
* **gravsearch:** don't move the patterns with resource IRI after topological sorting (DSP-1620) ([#1856](https://www.github.com/dasch-swiss/dsp-api/issues/1856)) ([6022c91](https://www.github.com/dasch-swiss/dsp-api/commit/6022c91e442058cc48c58f93da6071f5b00661fc))


### Maintenance

* **documentation:** bug fix in documentation deployment (DSP-1605) ([bb852c9](https://www.github.com/dasch-swiss/dsp-api/commit/bb852c9d1443cf49a57b25a3a085f93ba561daca))
* **documentation:** bug fix in documentation deployment (DSP-1605) ([#1854](https://www.github.com/dasch-swiss/dsp-api/issues/1854)) ([999a2bb](https://www.github.com/dasch-swiss/dsp-api/commit/999a2bba6e9b712de26f681ce628308164a6583c))


### Enhancements

* **api-v2:** Change GUI element and attribute of a property (DSP-1600) ([#1855](https://www.github.com/dasch-swiss/dsp-api/issues/1855)) ([ce9ba3a](https://www.github.com/dasch-swiss/dsp-api/commit/ce9ba3a12ba4a4847284b710117b1316429040fd))
* **api-v2:** Generate IIIF manifest (DSP-50) ([#1784](https://www.github.com/dasch-swiss/dsp-api/issues/1784)) ([74feb2c](https://www.github.com/dasch-swiss/dsp-api/commit/74feb2c0bace8bd59de657f1f4af64934ece2309))
* **conf:** Rule to dump prod data and load locally (DSP-1485) ([#1857](https://www.github.com/dasch-swiss/dsp-api/issues/1857)) ([161ea31](https://www.github.com/dasch-swiss/dsp-api/commit/161ea314b9fa547cbbedf4599e94775f79a7f4a6))
* **ontology:** Allow adding new property to a resource class in use (DSP-1629) ([#1859](https://www.github.com/dasch-swiss/dsp-api/issues/1859)) ([061875e](https://www.github.com/dasch-swiss/dsp-api/commit/061875ed21a2d574d1ab4df678bd6dbdaa305247))

## [13.7.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.6.0...v13.7.0) (2021-05-06)


### Bug Fixes

* **doc:** correct remaining incorrect copyright dates ([#1847](https://www.github.com/dasch-swiss/dsp-api/issues/1847)) ([d1473ed](https://www.github.com/dasch-swiss/dsp-api/commit/d1473ed48bba66659dacca64d71c88a15d78babc))
* **gravsearch:** Keep rdf:type knora-api:Resource when needed. ([#1835](https://www.github.com/dasch-swiss/dsp-api/issues/1835)) ([e561d94](https://www.github.com/dasch-swiss/dsp-api/commit/e561d945bc0e50388a6ff09d0421141e339050be))
* **lists:** Escape special characters in comment, label, and name of a list node (DSP-1529) ([#1846](https://www.github.com/dasch-swiss/dsp-api/issues/1846)) ([f96c069](https://www.github.com/dasch-swiss/dsp-api/commit/f96c069a360f277c580dfd17bd0c0db0f587b018))
* **test-data:** change webern shortcode in test data (DSP-1520) ([#1843](https://www.github.com/dasch-swiss/dsp-api/issues/1843)) ([5f06a10](https://www.github.com/dasch-swiss/dsp-api/commit/5f06a10b58b01bff33267dfdb15b2985dd821a92))
* **values v1 route:** fix geoname case (DSP-1487) ([#1839](https://www.github.com/dasch-swiss/dsp-api/issues/1839)) ([9d0e93e](https://www.github.com/dasch-swiss/dsp-api/commit/9d0e93e96891660e4484f9b23683aa9aefb18938))


### Documentation

* replace knora by dsp or dsp-api in documentation (DSP-1469) ([#1836](https://www.github.com/dasch-swiss/dsp-api/issues/1836)) ([923abe8](https://www.github.com/dasch-swiss/dsp-api/commit/923abe8180e0bd6e3fdd2508b6e3b8a472301317))
* **v1:** improve search docs ([#1848](https://www.github.com/dasch-swiss/dsp-api/issues/1848)) ([5a81f73](https://www.github.com/dasch-swiss/dsp-api/commit/5a81f7306adc7a70b07d4570eb0079b1ff14c2e9))


### Enhancements

* **api-v2:** Add route for changing GUI order of cardinalities ([#1850](https://www.github.com/dasch-swiss/dsp-api/issues/1850)) ([d8dbb4f](https://www.github.com/dasch-swiss/dsp-api/commit/d8dbb4f4aa788d0b4cc8c1b059205d6b57455629))
* **api-v2:** Return events describing version history of resources and values of a project ordered by data (DSP-1528) ([#1844](https://www.github.com/dasch-swiss/dsp-api/issues/1844)) ([84f7c14](https://www.github.com/dasch-swiss/dsp-api/commit/84f7c148216fc63a1df7b1994668e335aab12c51))
* **ext search v1:** add support for URI values (DSP-1522) ([#1842](https://www.github.com/dasch-swiss/dsp-api/issues/1842)) ([b119757](https://www.github.com/dasch-swiss/dsp-api/commit/b1197576e9fa07a0ceaaaedfcff22a1e2d22829e))


### Maintenance

* bumb Bazel to version with apple silicon support ([#1852](https://www.github.com/dasch-swiss/dsp-api/issues/1852)) ([286d289](https://www.github.com/dasch-swiss/dsp-api/commit/286d289913c46b726c4a37e0519e5610304daffc))
* bump scala to 2.13 ([#1851](https://www.github.com/dasch-swiss/dsp-api/issues/1851)) ([5feb915](https://www.github.com/dasch-swiss/dsp-api/commit/5feb9155647f02d8a7b7f57ba7d8d06352093cd9))
* **deps:** bump versions (DSP-1569) ([#1849](https://www.github.com/dasch-swiss/dsp-api/issues/1849)) ([f69f008](https://www.github.com/dasch-swiss/dsp-api/commit/f69f008bfe06bbf9d3701dab6ce0866cd0f6d567))

## [13.6.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.5.1...v13.6.0) (2021-03-16)

### Enhancements

* **api-v2:** Improve error message when an XSLT transformation file is not found (DSP-1404) ([#1831](https://www.github.com/dasch-swiss/dsp-api/issues/1831)) ([153a674](https://www.github.com/dasch-swiss/dsp-api/commit/153a674fda6085a338a390788e74985e071f1d4d))

### [13.5.1](https://www.github.com/dasch-swiss/dsp-api/compare/v13.5.0...v13.5.1) (2021-03-11)

### Bug Fixes

* **OntologiesRouteV2:** Reject internal ontology names in external schema (DSP-1394) ([#1827](https://www.github.com/dasch-swiss/dsp-api/issues/1827)) ([e392bf1](https://www.github.com/dasch-swiss/dsp-api/commit/e392bf16645e8472d3760e84177f5880c22304cd))
* **OntologyResponderV2:** Fix check when updating ontology label and comment (DSP-1390) ([#1826](https://www.github.com/dasch-swiss/dsp-api/issues/1826)) ([26cce48](https://www.github.com/dasch-swiss/dsp-api/commit/26cce4826253635ccf2050d61de557ce6331204b))

## [13.5.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.4.0...v13.5.0) (2021-03-08)

### Bug Fixes

* **replaceCardinalities.scala.txt:** Fix blank node insertion. ([#1829](https://www.github.com/dasch-swiss/dsp-api/issues/1829)) ([d24c5d2](https://www.github.com/dasch-swiss/dsp-api/commit/d24c5d2ccdd476fe4a58cf37ad15c74cc273e46e))

### Maintenance

* **gh-ci:** update release please configuration (DSP-1382) ([#1825](https://www.github.com/dasch-swiss/dsp-api/issues/1825)) ([7ce4b65](https://www.github.com/dasch-swiss/dsp-api/commit/7ce4b650f1213a275b3af70a379d72d8c91303b7))

### Enhancements

* Add support for audio files (DSP-1343) ([#1818](https://www.github.com/dasch-swiss/dsp-api/issues/1818)) ([7497023](https://www.github.com/dasch-swiss/dsp-api/commit/7497023c3cc117d08c3d5eaae807ac53451dae64))
* **gravsearch:** Optimise Gravsearch queries using topological sort (DSP-1327) ([#1813](https://www.github.com/dasch-swiss/dsp-api/issues/1813)) ([efbecee](https://www.github.com/dasch-swiss/dsp-api/commit/efbecee1773b2ac131a1aac46a9a37e56361248f))
* **store:** Return 404 if the triplestore returns 404. ([#1828](https://www.github.com/dasch-swiss/dsp-api/issues/1828)) ([5250f6d](https://www.github.com/dasch-swiss/dsp-api/commit/5250f6d2c566669c2a848022456929356af6558c))

## [13.4.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.3.1...v13.4.0) (2021-02-17)

### Bug Fixes

* **Lists:** fix bug in shifting the second of two children after deletion of the first one. ([#1820](https://www.github.com/dasch-swiss/dsp-api/issues/1820)) ([d92bb01](https://www.github.com/dasch-swiss/dsp-api/commit/d92bb0194d3245cef86dc91b1cbd83a8dfc0eb05))

### Enhancements

* **projects:** add default set of permissions when creating new project (DSP-1347) ([#1822](https://www.github.com/dasch-swiss/dsp-api/issues/1822)) ([b7c71ca](https://www.github.com/dasch-swiss/dsp-api/commit/b7c71ca0ac3360bf1e9434f7525fe0a9a122edbc))

### [13.3.1](https://www.github.com/dasch-swiss/dsp-api/compare/v13.3.0...v13.3.1) (2021-02-09)

### Bug Fixes

* **Lists:** fix bug in deleting the single child of a node (DSP-1355) ([#1816](https://www.github.com/dasch-swiss/dsp-api/issues/1816)) ([1d06572](https://www.github.com/dasch-swiss/dsp-api/commit/1d0657205cdc96704551902b6cac4ef8fec46ccc))

## [13.3.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.2.0...v13.3.0) (2021-02-05)

### Enhancements

* **sipi:** add storing of original and sidecar (DSP-1318) ([#1808](https://www.github.com/dasch-swiss/dsp-api/issues/1808)) ([022ed7e](https://www.github.com/dasch-swiss/dsp-api/commit/022ed7e977601543eca47b48ab65ea830c04e2f4))

## [13.2.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.1.1...v13.2.0) (2021-02-04)

### Bug Fixes

* **api-v1:** Optimise SPARQL queries. ([#1814](https://www.github.com/dasch-swiss/dsp-api/issues/1814)) ([4edc27c](https://www.github.com/dasch-swiss/dsp-api/commit/4edc27cc64000e599b4b89db8ace1eee7e088908))
* **Lists:** Repositioning the node when new position equals length of new parent's children (DSP-1322) ([#1811](https://www.github.com/dasch-swiss/dsp-api/issues/1811)) ([3fead13](https://www.github.com/dasch-swiss/dsp-api/commit/3fead1379ff1c7c7ccb977db983e1a22ee24100a))

### Enhancements

* **api-v1:** Add support for PDF files (DSP-1267) ([#1797](https://www.github.com/dasch-swiss/dsp-api/issues/1797)) ([c3b2e84](https://www.github.com/dasch-swiss/dsp-api/commit/c3b2e842c6b6524e11227d564300f4a074cec228))
* **api-v2:** Allow resubmitting existing class/property lablels/comments. ([#1812](https://www.github.com/dasch-swiss/dsp-api/issues/1812)) ([6a13852](https://www.github.com/dasch-swiss/dsp-api/commit/6a1385201876e17fc07a50666b1d504cff1b64cc))

### Maintenance

* make targets for adding metadata (DSP-1289) ([#1810](https://www.github.com/dasch-swiss/dsp-api/issues/1810)) ([9c1a70a](https://www.github.com/dasch-swiss/dsp-api/commit/9c1a70a5423d07684716c7b2823bb11777c24859))
* **salsah1:** delete from repository ([#1805](https://www.github.com/dasch-swiss/dsp-api/issues/1805))(DSP-1294) ([3251a74](https://www.github.com/dasch-swiss/dsp-api/commit/3251a742664a74e3a214861f24f9bdd416813291))

### [13.1.1](https://www.github.com/dasch-swiss/dsp-api/compare/v13.1.0...v13.1.1) (2021-01-30)

### Maintenance

* **gh-ci:** Bring back the client-test-data command to github actions ([#1804](https://www.github.com/dasch-swiss/dsp-api/issues/1804)) ([e6b0fbf](https://www.github.com/dasch-swiss/dsp-api/commit/e6b0fbf14d20c3d3bd9c74da523a18160338d4b0))
* revert release 13.1.0 ([#1800](https://www.github.com/dasch-swiss/dsp-api/issues/1800)) ([565e5ac](https://www.github.com/dasch-swiss/dsp-api/commit/565e5ac9d2c73ac0bcd91a13c358c02d27b0f93e))

## [13.1.0](https://www.github.com/dasch-swiss/dsp-api/compare/v13.0.0...v13.1.0) (2021-01-29)

### Bug Fixes

* **api-v1:** Optimise link value queries for Fuseki (DSP-1243) ([#1791](https://www.github.com/dasch-swiss/dsp-api/issues/1791)) ([b1e1b9e](https://www.github.com/dasch-swiss/dsp-api/commit/b1e1b9eeb73d7aaa0a46fc3060fd64e4d550c09f))
* **api-v2:** Don't allow an invalid cardinality on a boolean property (DSP-1236) ([#1788](https://www.github.com/dasch-swiss/dsp-api/issues/1788)) ([3d5f802](https://www.github.com/dasch-swiss/dsp-api/commit/3d5f802b54228fe6ce1f8dc8cebea1993b3f8203))
* **gravsearch:** Handle UNION scopes with FILTER correctly (DSP-1240) ([#1790](https://www.github.com/dasch-swiss/dsp-api/issues/1790)) ([61d2e86](https://www.github.com/dasch-swiss/dsp-api/commit/48d77cde965ce861c9b611f0a246509c70ea9ad0))
* **HttpTriplestoreConnector:** Always parse triplestore responses as UTF-8. ([#1789](https://www.github.com/dasch-swiss/dsp-api/issues/1789)) ([61d2e86](https://www.github.com/dasch-swiss/dsp-api/commit/61d2e868d71cf167241ab8bdbb8ddd817c06d7a6))
* **permissions**: fix getting builtin groups while creating a permission (DSP-1296 ) ([#1799](https://www.github.com/dasch-swiss/dsp-api/issues/1799)) ([d390014](https://github.com/dasch-swiss/dsp-api/commit/d390014052fe7e3327eccf97abe5fe52f500b6dc))

### Maintenance

* **gh-ci:** fix issue in the release process ([#1782](https://www.github.com/dasch-swiss/dsp-api/issues/1782)) ([afe61b7](https://www.github.com/dasch-swiss/dsp-api/commit/afe61b767248fda03a6f879075a4d19ecf72f1f6))
* **ghi-ci:** google chat release notification ([#1785](https://www.github.com/dasch-swiss/dsp-api/issues/1785)) ([4718cdc](https://www.github.com/dasch-swiss/dsp-api/commit/4718cdcbaee6f9e366c4ec8671b52c498deb5005))

### Enhancements

* **permissions:** add delete permissions: (DSP-1169) ([#1787](https://www.github.com/dasch-swiss/dsp-api/issues/1787)) ([3fe8c14](https://www.github.com/dasch-swiss/dsp-api/commit/3fe8c14f482b1ff003ee34935ab61ecca1b4f286))
* **store:** Return a clearer exception when a triplestore read timeout occurs. ([#1795](https://www.github.com/dasch-swiss/dsp-api/issues/1795)) ([0eeb3b3](https://www.github.com/dasch-swiss/dsp-api/commit/0eeb3b3b29fb5a3351e944c28ba0bc20fe7598ac))

## [13.0.0](https://www.github.com/dasch-swiss/dsp-api/compare/v12.0.0...v13.0.0) (2021-01-11)

### ⚠ BREAKING CHANGES

* New features and refactoring (#1779)

### Bug Fixes

* (dependencies) add the missing dependency ([#1755](https://www.github.com/dasch-swiss/dsp-api/issues/1755)) ([0e37d21](https://www.github.com/dasch-swiss/dsp-api/commit/0e37d21133a473a3627b5b106cd8f9229b4d3f62))
* **api-v2:** Change link value comment ([#1582](https://www.github.com/dasch-swiss/dsp-api/issues/1582)) ([faa2e55](https://www.github.com/dasch-swiss/dsp-api/commit/faa2e552c2c93d71874518caa6763bf02dbbb6c0))
* **api-v2:** Don't check file extensions of XSL files and Gravsearch templates (DSP-1005) ([#1749](https://www.github.com/dasch-swiss/dsp-api/issues/1749)) ([905766f](https://www.github.com/dasch-swiss/dsp-api/commit/905766fe054ba25db6296d57915bf0cf330b521c))
* **api-v2:** Fix custom datatypes in knora-api simple ontology ([#1601](https://www.github.com/dasch-swiss/dsp-api/issues/1601)) ([e0cfd4e](https://www.github.com/dasch-swiss/dsp-api/commit/e0cfd4eefaa2e5fc2d99bbd7491fce7dee534da5))
* **api-v2:** Fix generated SPARQL for updating property comment ([#1693](https://www.github.com/dasch-swiss/dsp-api/issues/1693)) ([7b70339](https://www.github.com/dasch-swiss/dsp-api/commit/7b70339029a4ecf0610b67d9032e49c31a91ed14))
* **api-v2:** Fix ontology deletion ([#1584](https://www.github.com/dasch-swiss/dsp-api/issues/1584)) ([70b0841](https://www.github.com/dasch-swiss/dsp-api/commit/70b0841f2edcc232a63cafb5348f0deb3e100e19))
* **api-v2:** Fix post-update check for resource with standoff link (DSP-841) ([#1728](https://www.github.com/dasch-swiss/dsp-api/issues/1728)) ([35d449f](https://www.github.com/dasch-swiss/dsp-api/commit/35d449f37a13f3a2a64206bbe722ec911635fee0))
* failing repository upgrade at startup (DSP-654) ([#1712](https://www.github.com/dasch-swiss/dsp-api/issues/1712)) ([0d6b4ee](https://www.github.com/dasch-swiss/dsp-api/commit/0d6b4eee29a7439b16e71d1c527e3efb410197a9))
* **gravsearch:** Prevent duplicate results ([#1626](https://www.github.com/dasch-swiss/dsp-api/issues/1626)) ([9313b88](https://www.github.com/dasch-swiss/dsp-api/commit/9313b88082e3d235bb5a9235fdee243c987c736b))
* **gravsearch:** When link property compared in filter, don't compare link value property, too ([#1699](https://www.github.com/dasch-swiss/dsp-api/issues/1699)) ([a3b1665](https://www.github.com/dasch-swiss/dsp-api/commit/a3b1665fb30f8edc684b22289ff22959d5a79125))
* init db scripts (DSP-511) ([#1681](https://www.github.com/dasch-swiss/dsp-api/issues/1681)) ([d4505ce](https://www.github.com/dasch-swiss/dsp-api/commit/d4505ce3729e7e1607661b9c7e07d4c3e54121f8))
* loading of data (DSP-445) ([#1669](https://www.github.com/dasch-swiss/dsp-api/issues/1669)) ([3f8d406](https://www.github.com/dasch-swiss/dsp-api/commit/3f8d406b0f44afc2d6928a44e103d613031c3f48))
* **OntologyResponderV2:** Add a global ontology cache lock ([#1637](https://www.github.com/dasch-swiss/dsp-api/issues/1637)) ([1853865](https://www.github.com/dasch-swiss/dsp-api/commit/18538650043940618e17f2f9213cebe52b9bb3fd))
* **OntologyResponderV2:** Fix ontology cache update when ontology metadata changed ([#1709](https://www.github.com/dasch-swiss/dsp-api/issues/1709)) ([4f57977](https://www.github.com/dasch-swiss/dsp-api/commit/4f57977e39f004c26595d8e3b82a68067f5ac675))
* server header (DSP-537) ([#1691](https://www.github.com/dasch-swiss/dsp-api/issues/1691)) ([8d7bee8](https://www.github.com/dasch-swiss/dsp-api/commit/8d7bee8ad02e838a81a8fd7b9cdc8d38c7b9fe8d))
* sipi makefile ([#1616](https://www.github.com/dasch-swiss/dsp-api/issues/1616)) ([73a0afe](https://www.github.com/dasch-swiss/dsp-api/commit/73a0afec47a297e704a0f59d4dbcd8181c8ec49e))
* **sipi:** Don't expect API v1 status code (DSP-1114) ([#1763](https://www.github.com/dasch-swiss/dsp-api/issues/1763)) ([3236d25](https://www.github.com/dasch-swiss/dsp-api/commit/3236d2571b98db26444aa3b448a42a88345e9075))
* **sipi:** Improve performance of file value query ([#1697](https://www.github.com/dasch-swiss/dsp-api/issues/1697)) ([8214877](https://www.github.com/dasch-swiss/dsp-api/commit/82148776b626cfba66d7274c9ea0295435f9a367))
* **test:** Fix typos in IRIs in anything-data.ttl. ([#1625](https://www.github.com/dasch-swiss/dsp-api/issues/1625)) ([23d51ce](https://www.github.com/dasch-swiss/dsp-api/commit/23d51ce5aaf789336e942c01df902943e7e70fca))
* **upgrade:** Fix log output. ([#1774](https://www.github.com/dasch-swiss/dsp-api/issues/1774)) ([b43fab0](https://www.github.com/dasch-swiss/dsp-api/commit/b43fab029995467af2f56a380f02d5532ffeabf3))
* **webapi:** unique username/email check on change user ([#1561](https://www.github.com/dasch-swiss/dsp-api/issues/1561)) ([4f26e22](https://www.github.com/dasch-swiss/dsp-api/commit/4f26e224fd062e1627f1e1350594e41764ff7614))
* **rdf-api**: Use the Jena RDF API implementation by default (DSP-1153) ([1772](https://github.com/dasch-swiss/dsp-api/pull/1772)) ([389feb4](https://github.com/dasch-swiss/dsp-api/commit/389feb49b504f619b2164befd9c54e5595e06cb6))

### Documentation

* **api-v2:** Document what happens when a resource has a link to a deleted resource ([#1685](https://www.github.com/dasch-swiss/dsp-api/issues/1685)) ([1c88651](https://www.github.com/dasch-swiss/dsp-api/commit/1c886511e3863ae24d51447144d2bcd30e29a592))
* fix broken links ([#1688](https://www.github.com/dasch-swiss/dsp-api/issues/1688)) ([9c0292c](https://www.github.com/dasch-swiss/dsp-api/commit/9c0292c4d142da93b8b7efd2e3ffc2383ec42810))
* fix make targets docker-build and docker-publish ([#1694](https://www.github.com/dasch-swiss/dsp-api/issues/1694)) ([d06b6a6](https://www.github.com/dasch-swiss/dsp-api/commit/d06b6a682a877e8363607184a25ca763f9954084))
* Update README (DSP-1142) ([#1771](https://www.github.com/dasch-swiss/dsp-api/issues/1771)) ([7ba7fc6](https://www.github.com/dasch-swiss/dsp-api/commit/7ba7fc6a85879ca336fe1b4dcf03bed3189699fd))
* Update required mkdocs package ([#1725](https://www.github.com/dasch-swiss/dsp-api/issues/1725)) ([27de65e](https://www.github.com/dasch-swiss/dsp-api/commit/27de65e4f5e35db0b8249c93a603b93dbb06e331))

### Maintenance

* **api-v2:** Delete obsolete files. ([#1634](https://www.github.com/dasch-swiss/dsp-api/issues/1634)) ([e80bf52](https://www.github.com/dasch-swiss/dsp-api/commit/e80bf527ee6d8494a4ed54669d1936a189cff00e))
* **api-v2:** Switch from JSONLD-Java to Titanium ([#1715](https://www.github.com/dasch-swiss/dsp-api/issues/1715)) ([9e28e5b](https://www.github.com/dasch-swiss/dsp-api/commit/9e28e5bdbacc3422af088028b0b2ad635a10627d))
* **build:** Bump testcontainers version. ([#1723](https://www.github.com/dasch-swiss/dsp-api/issues/1723)) ([24ae1d3](https://www.github.com/dasch-swiss/dsp-api/commit/24ae1d3de73d4a356ddd03b818bdf2a5f1c504d2))
* **build:** Update ScalaTest (DSP-919) ([#1745](https://www.github.com/dasch-swiss/dsp-api/issues/1745)) ([bbaeadd](https://www.github.com/dasch-swiss/dsp-api/commit/bbaeaddafc3cc59b259f2a321aa8d29cee923fa5))
* **build:** Upgrade Sipi to 3.0.0-rc.8 (DSP-916) ([#1743](https://www.github.com/dasch-swiss/dsp-api/issues/1743)) ([23395fc](https://www.github.com/dasch-swiss/dsp-api/commit/23395fcbdb2fa6e1a22ceea678c4aee5e125ed0c))
* bump sipi to rc.7 (DSP-733) ([#1721](https://www.github.com/dasch-swiss/dsp-api/issues/1721)) ([b635495](https://www.github.com/dasch-swiss/dsp-api/commit/b635495cbc0124b4dc7219f21bcdfad957b965ed))
* **gh-ci:** Fix gren issue ([#1666](https://www.github.com/dasch-swiss/dsp-api/issues/1666)) ([2dc5361](https://www.github.com/dasch-swiss/dsp-api/commit/2dc5361d21c9412070c1e83fe6d28859ba1daa2b))
* **gh-ci:** Publish on release only ([#1662](https://www.github.com/dasch-swiss/dsp-api/issues/1662)) ([787dca8](https://www.github.com/dasch-swiss/dsp-api/commit/787dca823c80bdeb485b134623b1f033020d3e6d))
* **rdf-api:** Use the Jena RDF API implementation by default (DSP-1153) ([#1772](https://www.github.com/dasch-swiss/dsp-api/issues/1772)) ([389feb4](https://www.github.com/dasch-swiss/dsp-api/commit/389feb49b504f619b2164befd9c54e5595e06cb6))
* Remove obsolete functions from StringFormatter. ([#1640](https://www.github.com/dasch-swiss/dsp-api/issues/1640)) ([5fa6de4](https://www.github.com/dasch-swiss/dsp-api/commit/5fa6de4e6c6b22842c771b8e5d4ffd49d29728f9))
* Update ci workflow release notes ([#1707](https://www.github.com/dasch-swiss/dsp-api/issues/1707)) ([d8e0b39](https://www.github.com/dasch-swiss/dsp-api/commit/d8e0b39a7da5d4c1e78212fb193097bfe96712f7))
* **gh-ci** CI is failing to test upgrade correctly (DSP-667) ([#1073](https://github.com/dasch-swiss/dsp-api/pull/1773)) ([13cbdab](https://github.com/dasch-swiss/dsp-api/commit/13cbdab92c87d1d5cb50c9f8a85dad246db3b1bd))
* **bazel** Update Bazel maven rules to see if it fixes problems with macOS Big Sur (DSP-1099) ([#1761](https://github.com/dasch-swiss/dsp-api/pull/1761)) ([a2c9941](https://github.com/dasch-swiss/dsp-api/commit/a2c994107508f86692e19fcd86d272cd3cc88db7))

### Enhancements

* Add an RDF processing façade (2nd iteration) (DSP-1083) ([#1759](https://www.github.com/dasch-swiss/dsp-api/issues/1759)) ([346873d](https://www.github.com/dasch-swiss/dsp-api/commit/346873d17b994a04b40704f0ea595f55d81db459))
* Add feature toggles (DSP-910) ([#1742](https://www.github.com/dasch-swiss/dsp-api/issues/1742)) ([2e6db2e](https://www.github.com/dasch-swiss/dsp-api/commit/2e6db2e3f32fc2d6fffac25b982ae85fe354f834))
* Add time value type ([#1403](https://www.github.com/dasch-swiss/dsp-api/issues/1403)) ([d925c85](https://www.github.com/dasch-swiss/dsp-api/commit/d925c851f0dfb0337ae427ef5a408161083c0ce4))
* **api-v1:** Change API v1 file uploads to work like API v2 (DSP-41, PR 3) ([#1722](https://www.github.com/dasch-swiss/dsp-api/issues/1722)) ([a824bcc](https://www.github.com/dasch-swiss/dsp-api/commit/a824bcc13f426beac9c7cc9effc26e38c9753f58))
* **api-v2:** Accept custom new value IRI when updating value ([#1698](https://www.github.com/dasch-swiss/dsp-api/issues/1698)) ([4d8f867](https://www.github.com/dasch-swiss/dsp-api/commit/4d8f8670f30c81581a0d1edd0758a15f50010df7))
* **api-v2:** Accept custom timestamps in update/delete requests ([#1686](https://www.github.com/dasch-swiss/dsp-api/issues/1686)) ([0fbe5a8](https://www.github.com/dasch-swiss/dsp-api/commit/0fbe5a80bdff9080d0cae1ce9acee2d3dffdf5cc))
* **api-v2:** Add an RDF processing façade (DSP-1020) ([#1754](https://www.github.com/dasch-swiss/dsp-api/issues/1754)) ([9170419](https://www.github.com/dasch-swiss/dsp-api/commit/9170419f052746346c4ee5ff2138ab69125a5e1e))
* **api-v2:** Add metadata routes (DSP-662) ([#1734](https://www.github.com/dasch-swiss/dsp-api/issues/1734)) ([bf48968](https://www.github.com/dasch-swiss/dsp-api/commit/bf489685f012bd28bf189a2f3908eef6717ab513))
* **api-v2:** Add support for text file upload (DSP-44) ([#1664](https://www.github.com/dasch-swiss/dsp-api/issues/1664)) ([a88d20d](https://www.github.com/dasch-swiss/dsp-api/commit/a88d20d7fee41969f6dbbbf71281102eaefe862a))
* **api-v2:** Add test data. ([#1704](https://www.github.com/dasch-swiss/dsp-api/issues/1704)) ([de14ab1](https://www.github.com/dasch-swiss/dsp-api/commit/de14ab1cf87b82f23b1d115164be51a9fad7811c))
* **api-v2:** Allow querying for rdfs:label in Gravsearch ([#1649](https://www.github.com/dasch-swiss/dsp-api/issues/1649)) ([d56004b](https://www.github.com/dasch-swiss/dsp-api/commit/d56004bb271a5012cee9a0e8f349efaa82b31bcc))
* **api-v2:** Control JSON-LD nesting via an HTTP header (DSP-1084) ([#1758](https://www.github.com/dasch-swiss/dsp-api/issues/1758)) ([b13eecf](https://www.github.com/dasch-swiss/dsp-api/commit/b13eecfcbdb3b535cac2cdfaa59fd0a3929736cb))
* **api-v2:** Make inference optional in Gravsearch ([#1696](https://www.github.com/dasch-swiss/dsp-api/issues/1696)) ([166a260](https://www.github.com/dasch-swiss/dsp-api/commit/166a26061dd434ca1d95fedf6dec75728760c78c))
* **api-v2:** Optionally return file values in full-text search results (DSP-1191) ([#1776](https://www.github.com/dasch-swiss/dsp-api/issues/1776)) ([01f59bd](https://www.github.com/dasch-swiss/dsp-api/commit/01f59bde8ccffffb737c962770783b0218b9b919))
* **api-v2:** Remove client code generation ([#1610](https://www.github.com/dasch-swiss/dsp-api/issues/1610)) ([6977ab3](https://www.github.com/dasch-swiss/dsp-api/commit/6977ab3fa7a1e4cd5ea9cc157062c65045f36559))
* **api-v2:** Remove ForbiddenResource ([#1615](https://www.github.com/dasch-swiss/dsp-api/issues/1615)) ([992596e](https://www.github.com/dasch-swiss/dsp-api/commit/992596e3e031105675ae66e8440b979b64cd08ad))
* **api-v2:** Return value UUID on value creation and update ([#1602](https://www.github.com/dasch-swiss/dsp-api/issues/1602)) ([cbed601](https://www.github.com/dasch-swiss/dsp-api/commit/cbed60134d8a2864b6ce55ba244002893b7a3d8e))
* **api-v2:** Specify custom IRIs when creating resources/values ([#1646](https://www.github.com/dasch-swiss/dsp-api/issues/1646)) ([135b039](https://www.github.com/dasch-swiss/dsp-api/commit/135b03955eed26cdcb5d869c22980259b1d328a3))
* **clientapi:** Change method signature. ([#1583](https://www.github.com/dasch-swiss/dsp-api/issues/1583)) ([c2a2559](https://www.github.com/dasch-swiss/dsp-api/commit/c2a255905d6f39638f197007b5da043533b4cd5d))
* **gh-ci:** Release please and update gh actions (DSP-1168) ([#1777](https://www.github.com/dasch-swiss/dsp-api/issues/1777)) ([593ffab](https://www.github.com/dasch-swiss/dsp-api/commit/593ffab19427794b06e1ddd39e2611deb22e7726))
* **gravsearch:** Allow comparing variables representing resource IRIs ([#1713](https://www.github.com/dasch-swiss/dsp-api/issues/1713)) ([f359c8e](https://www.github.com/dasch-swiss/dsp-api/commit/f359c8e4f3899d6e49dab395055b3bf1297c5766))
* **gravsearch:** Remove deprecated functions ([#1660](https://www.github.com/dasch-swiss/dsp-api/issues/1660)) ([5d3af46](https://www.github.com/dasch-swiss/dsp-api/commit/5d3af46d83fc54b4b5f55d317c53446cc738f908))
* New features and refactoring ([#1779](https://www.github.com/dasch-swiss/dsp-api/issues/1779)) ([9a5fb77](https://www.github.com/dasch-swiss/dsp-api/commit/9a5fb77556eabbddd58767f3c3f43a5497c461cb))
* **rdf-api:** Add a general-purpose SHACL validation utility (DSP-930) ([#1762](https://www.github.com/dasch-swiss/dsp-api/issues/1762)) ([bfd3192](https://www.github.com/dasch-swiss/dsp-api/commit/bfd3192ea04d5f42d79836cf3b8fbf17007bab71))
* **sipi:** Improve error message if XSL file not found ([#1590](https://www.github.com/dasch-swiss/dsp-api/issues/1590)) ([bbb42f6](https://www.github.com/dasch-swiss/dsp-api/commit/bbb42f6fa5351dd5ec76eb79dc251b6f4f4b3d8c))
* **triplestores:** Support Apache Jena Fuseki ([#1375](https://www.github.com/dasch-swiss/dsp-api/issues/1375)) ([82f8a55](https://www.github.com/dasch-swiss/dsp-api/commit/82f8a55986932f215f106d19d321f14b88149052))
* **upgrade:** Update repository on startup ([#1643](https://www.github.com/dasch-swiss/dsp-api/issues/1643)) ([0127dca](https://www.github.com/dasch-swiss/dsp-api/commit/0127dcae27e46bc3a4c9947282c30038c0a25d20))

## v13.0.0-rc.25 (08/12/2020)

## Enhancements

* [#1768](https://github.com/dasch-swiss/knora-api/pull/1768) | DSP-1106 Update Permission
* [#1767](https://github.com/dasch-swiss/knora-api/pull/1767) | enhancement(triplestore): Use N-Quads instead of TriG for repository upgrade (DSP-1129)
* [#1764](https://github.com/dasch-swiss/knora-api/pull/1764) | DSP-1033 Reposition List Nodes
* [#1762](https://github.com/dasch-swiss/knora-api/pull/1762) | feat(rdf-api): Add a general-purpose SHACL validation utility (DSP-930)
* [#1759](https://github.com/dasch-swiss/knora-api/pull/1759) | feat: Add an RDF processing façade (2nd iteration) (DSP-1083)
* [#1760](https://github.com/dasch-swiss/knora-api/pull/1760) | (DSP-1031) Delete list items
* [#1753](https://github.com/dasch-swiss/knora-api/pull/1753) | Edit lists routes (DSP-597 )
* [#1758](https://github.com/dasch-swiss/knora-api/pull/1758) | feat(api-v2): Control JSON-LD nesting via an HTTP header (DSP-1084)

## Bug fixes

* [#1763](https://github.com/dasch-swiss/knora-api/pull/1763) | fix(sipi): Don't expect API v1 status code (DSP-1114)

## Documentation

* [#1771](https://github.com/dasch-swiss/knora-api/pull/1771) | docs: Update README (DSP-1142)

## Maintenance

* [#1770](https://github.com/dasch-swiss/knora-api/pull/1770) | refactor: Use java.nio.file.Path instead of java.io.File (DSP-1124)
* [#1765](https://github.com/dasch-swiss/knora-api/pull/1765) | DSP-1094 Upgrade Swagger version
* [#1766](https://github.com/dasch-swiss/knora-api/pull/1766) | style: Add Scalafmt config file
* [#1769](https://github.com/dasch-swiss/knora-api/pull/1769) | style: Reformat code with Scalafmt (DSP-1137)
* [#1754](https://github.com/dasch-swiss/knora-api/pull/1754) | feat(api-v2): Add an RDF processing façade (DSP-1020)
* [#1757](https://github.com/dasch-swiss/knora-api/pull/1757) | build: bazel workspace cleanup

---

## v13.0.0-rc.24 (13/11/2020)

* [#1756](https://github.com/dasch-swiss/knora-api/pull/1756) | DSP-1052 : Migration task to replace empty strings with dummy "FIXME"

---

## v13.0.0-rc.23 (09/11/2020)

## Bug fixes

* [#1755](https://github.com/dasch-swiss/knora-api/pull/1755) | DSP-1029: Add the missing dependency

---

## v13.0.0-rc.22 (09/11/2020)

#### Breaking changes

* [#1724](https://github.com/dasch-swiss/knora-api/pull/1724) | test: Collect client test data from E2E tests (DSP-724)
* [#1727](https://github.com/dasch-swiss/knora-api/pull/1727) | DSP-740 Update List Name
* [#1722](https://github.com/dasch-swiss/knora-api/pull/1722) | feat(api-v1): Change API v1 file uploads to work like API v2 (DSP-41, PR 3)
* [#1233](https://github.com/dasch-swiss/knora-api/pull/1233) | feat(api-v1): Change API v1 file uploads to work like API v2
* [#1708](https://github.com/dasch-swiss/knora-api/pull/1708) | Get Project Permissions

#### Enhancements

* [#1403](https://github.com/dasch-swiss/knora-api/pull/1403) | feat: Add time value type
* [#1537](https://github.com/dasch-swiss/knora-api/pull/1537) | build: Add env var to set triplestore actor pool
* [#1649](https://github.com/dasch-swiss/knora-api/pull/1649) | feat(api-v2): Allow querying for rdfs:label in Gravsearch
* [#1742](https://github.com/dasch-swiss/knora-api/pull/1742) | feat: Add feature toggles (DSP-910)
* [#1741](https://github.com/dasch-swiss/knora-api/pull/1741) | DSP-804: create a child node with a custom IRI
* [#1734](https://github.com/dasch-swiss/knora-api/pull/1734) | feat(api-v2): Add metadata routes (DSP-662)
* [#1739](https://github.com/dasch-swiss/knora-api/pull/1739) | enhancement(api-v2): Optimise checking isDeleted (DSP-848)
* [#1664](https://github.com/dasch-swiss/knora-api/pull/1664) | feat(api-v2): Add support for text file upload (DSP-44)
* [#1652](https://github.com/dasch-swiss/knora-api/pull/1652) | DSP-377 Support Islamic calendar
* [#1717](https://github.com/dasch-swiss/knora-api/pull/1717) | enhancement(gravsearch): Optimise queries by moving up statements with resource IRIs
* [#1713](https://github.com/dasch-swiss/knora-api/pull/1713) | feat(gravsearch): Allow comparing variables representing resource IRIs
* [#1710](https://github.com/dasch-swiss/knora-api/pull/1710) | update ontology metadata with a comment
* [#1704](https://github.com/dasch-swiss/knora-api/pull/1704) | feat(api-v2): Add test data
* [#1703](https://github.com/dasch-swiss/knora-api/pull/1703) | Add comments to ontology metadata
* [#1686](https://github.com/dasch-swiss/knora-api/pull/1686) | feat(api-v2): Accept custom timestamps in update/delete requests
* [#1692](https://github.com/dasch-swiss/knora-api/pull/1692) | Create Permissions
* [#1696](https://github.com/dasch-swiss/knora-api/pull/1696) | feat(api-v2): Make inference optional in Gravsearch
* [#1697](https://github.com/dasch-swiss/knora-api/pull/1697) | fix(sipi): Improve performance of file value query
* [#1698](https://github.com/dasch-swiss/knora-api/pull/1698) | feat(api-v2): Accept custom new value IRI when updating value
* [#1700](https://github.com/dasch-swiss/knora-api/pull/1700) | hierarchically ordered Sequence of base classes
* [#1689](https://github.com/dasch-swiss/knora-api/pull/1689) | build: bump SIPI to v3.0.0-rc.5 (DSP-547)
* [#1679](https://github.com/dasch-swiss/knora-api/pull/1679) | Gravsearch optimisations
* [#1663](https://github.com/dasch-swiss/knora-api/pull/1663) | build: add support for SIPI v3.0.0-rc.3 (DSP-433)
* [#1660](https://github.com/dasch-swiss/knora-api/pull/1660) | feat(gravsearch): Remove deprecated functions
* [#1653](https://github.com/dasch-swiss/knora-api/pull/1653) | build:  dockerize fuseki (dsp-30)

#### Bug Fixes

* [#1626](https://github.com/dasch-swiss/knora-api/pull/1626) | fix(gravsearch): Prevent duplicate results
* [#1587](https://github.com/dasch-swiss/knora-api/pull/1587) | fix (webapi): Add enforcing of restrictions for username and email
* [#1576](https://github.com/dasch-swiss/knora-api/pull/1576) | Add missing env var
* [#1571](https://github.com/dasch-swiss/knora-api/pull/1571) | fixed date string format
* [#1564](https://github.com/dasch-swiss/knora-api/pull/1564) | enable click on save button in case of recoverable error
* [#1751](https://github.com/dasch-swiss/knora-api/pull/1751) | DSP-1022 SIPI_EXTERNAL_HOSTNAME doesn't contain the external hostname
* [#1749](https://github.com/dasch-swiss/knora-api/pull/1749) | fix(api-v2): Don't check file extensions of XSL files and Gravsearch templates (DSP-1005)
* [#1748](https://github.com/dasch-swiss/knora-api/pull/1748) | DSP-756 Tests failing because Knora version header and route are incorrect
* [#1746](https://github.com/dasch-swiss/knora-api/pull/1746) | DSP-932: Don't allow missing StringLiteralV2 value if language tag given
* [#1744](https://github.com/dasch-swiss/knora-api/pull/1744) | DSP-917 Releases pushed to Dockerhub from DSP-API are "dirty"
* [#1733](https://github.com/dasch-swiss/knora-api/pull/1733) | DSP-470 Intermittent bind errors
* [#1728](https://github.com/dasch-swiss/knora-api/pull/1728) | fix(api-v2): Fix post-update check for resource with standoff link (DSP-841)
* [#1723](https://github.com/dasch-swiss/knora-api/pull/1723) | chore(build): Bump testcontainers version (DSP-755)
* [#1706](https://github.com/dasch-swiss/knora-api/pull/1706) | Fix of update of list node info and update of project info
* [#1712](https://github.com/dasch-swiss/knora-api/pull/1712) | fix: failing repository upgrade at startup (DSP-654)
* [#1709](https://github.com/dasch-swiss/knora-api/pull/1709) | fix(OntologyResponderV2): Fix ontology cache update when ontology metadata changed
* [#1701](https://github.com/dasch-swiss/knora-api/pull/1701) | reverse change of Permission JSONs
* [#1693](https://github.com/dasch-swiss/knora-api/pull/1693) | fix(api-v2): Fix generated SPARQL for updating property comment
* [#1699](https://github.com/dasch-swiss/knora-api/pull/1699) | fix(gravsearch): When link property compared in filter, don't compare link value property, too
* [#1691](https://github.com/dasch-swiss/knora-api/pull/1691) | fix: server header (DSP-537)
* [#1681](https://github.com/dasch-swiss/knora-api/pull/1681) | fix: init db scripts (DSP-511)
* [#1669](https://github.com/dasch-swiss/knora-api/pull/1669) | fix: loading of data (DSP-445)

#### Documentation

* [#1598](https://github.com/dasch-swiss/knora-api/pull/1598) | doc: fix sipi docs link
* [#1609](https://github.com/dasch-swiss/knora-api/pull/1609) | fix complex schema url
* [#1568](https://github.com/dasch-swiss/knora-api/pull/1568) | fixed the URI for the query
* [#1726](https://github.com/dasch-swiss/knora-api/pull/1726) | PersmissionsDocs: remove the attribute
* [#1725](https://github.com/dasch-swiss/knora-api/pull/1725) | docs: Update required mkdocs package
* [#1711](https://github.com/dasch-swiss/knora-api/pull/1711) | update developer and create resource docs
* [#1684](https://github.com/dasch-swiss/knora-api/pull/1684) | developer guideline
* [#1685](https://github.com/dasch-swiss/knora-api/pull/1685) | docs(api-v2): Document what happens when a resource has a link to a deleted resource
* [#1688](https://github.com/dasch-swiss/knora-api/pull/1688) | docs: fix broken links
* [#1694](https://github.com/dasch-swiss/knora-api/pull/1694) | docs: fix publishing
* [#1621](https://github.com/dasch-swiss/knora-api/pull/1621) | fixing typos for list rendering

#### Other

* [#1750](https://github.com/dasch-swiss/knora-api/pull/1750) | Update README.md
* [#1747](https://github.com/dasch-swiss/knora-api/pull/1747) | DSP-920 Renaming default github branch to "main" ;  Move to the same base branch
* [#1740](https://github.com/dasch-swiss/knora-api/pull/1740) | DSP-877 Upload api-client-test-data to GitHub release
* [#1738](https://github.com/dasch-swiss/knora-api/pull/1738) | DSP-877 Upload api-client-test-data to GitHub release
* [#1736](https://github.com/dasch-swiss/knora-api/pull/1736) | DSP-877 Upload api-client-test-data to GitHub release
* [#1730](https://github.com/dasch-swiss/knora-api/pull/1730) | DSP-816: Generate client test data for health route
* [#1719](https://github.com/dasch-swiss/knora-api/pull/1719) | change possibly conflictual env var USERNAME (DSP-706)
* [#1720](https://github.com/dasch-swiss/knora-api/pull/1720) | DSP-620 Update release process
* [#1714](https://github.com/dasch-swiss/knora-api/pull/1714) | test: fix generation of test data (DSP-665)
* [#1716](https://github.com/dasch-swiss/knora-api/pull/1716) | bulid: fix sipi image version (DSP-677)
* [#1718](https://github.com/dasch-swiss/knora-api/pull/1718) | DSP-702 Add template for PRs
* [#1715](https://github.com/dasch-swiss/knora-api/pull/1715) | chore(api-v2): Switch from JSONLD-Java to Titanium
* [#1707](https://github.com/dasch-swiss/knora-api/pull/1707) | chore: Update ci workflow
* [#1702](https://github.com/dasch-swiss/knora-api/pull/1702) | Add PR labels (DSP-607)
* [#1695](https://github.com/dasch-swiss/knora-api/pull/1695) | refactor(gravsearch): Clarify optimisations
* [#1678](https://github.com/dasch-swiss/knora-api/pull/1678) | refactor: first steps towards more independent packages (DSP-513)
* [#1680](https://github.com/dasch-swiss/knora-api/pull/1680) | build: bump rules_docker and instructions for installing bazelisk
* [#1674](https://github.com/dasch-swiss/knora-api/pull/1674) | build: add mkdocs for documentation generation (DSP-460)
* [#1480](https://github.com/dasch-swiss/knora-api/pull/1480) | build: add bazel (DSP-437)
* [#1666](https://github.com/dasch-swiss/knora-api/pull/1666) | Fix gren issue in github actions workflow
* [#1662](https://github.com/dasch-swiss/knora-api/pull/1662) | Publish on release only
* [#1661](https://github.com/dasch-swiss/knora-api/pull/1661) | Automated release notes

#### Dependencies

* [#1721](https://github.com/dasch-swiss/knora-api/pull/1721) | chore: bump sipi to rc.7 (DSP-733)
* [#1735](https://github.com/dasch-swiss/knora-api/pull/1735) | DSP-496 Bump Apache Jena Fuseki and Apache Jena Libraries to 3.16
* [#1737](https://github.com/dasch-swiss/knora-api/pull/1737) | DSP-842 Bump used Bazel version to newly released 3.7.0
* [#1743](https://github.com/dasch-swiss/knora-api/pull/1743) | chore(build): Upgrade Sipi to 3.0.0-rc.8 (DSP-916)
* [#1745](https://github.com/dasch-swiss/knora-api/pull/1745) | chore(build): Update ScalaTest (DSP-919)
* [#1752](https://github.com/dasch-swiss/knora-api/pull/1752) | DSP-1017 Upgrade to Sipi v3.0.0-rc.9

---

## v13.0.0-rc.21 (09/11/2020)

#### Breaking changes

* [#1724](https://github.com/dasch-swiss/knora-api/pull/1724) | test: Collect client test data from E2E tests (DSP-724)
* [#1727](https://github.com/dasch-swiss/knora-api/pull/1727) | DSP-740 Update List Name
* [#1722](https://github.com/dasch-swiss/knora-api/pull/1722) | feat(api-v1): Change API v1 file uploads to work like API v2 (DSP-41, PR 3)
* [#1233](https://github.com/dasch-swiss/knora-api/pull/1233) | feat(api-v1): Change API v1 file uploads to work like API v2
* [#1708](https://github.com/dasch-swiss/knora-api/pull/1708) | Get Project Permissions

#### Enhancements

* [#1403](https://github.com/dasch-swiss/knora-api/pull/1403) | feat: Add time value type
* [#1649](https://github.com/dasch-swiss/knora-api/pull/1649) | feat(api-v2): Allow querying for rdfs:label in Gravsearch
* [#1742](https://github.com/dasch-swiss/knora-api/pull/1742) | feat: Add feature toggles (DSP-910)
* [#1741](https://github.com/dasch-swiss/knora-api/pull/1741) | DSP-804: create a child node with a custom IRI
* [#1734](https://github.com/dasch-swiss/knora-api/pull/1734) | feat(api-v2): Add metadata routes (DSP-662)
* [#1739](https://github.com/dasch-swiss/knora-api/pull/1739) | enhancement(api-v2): Optimise checking isDeleted (DSP-848)
* [#1664](https://github.com/dasch-swiss/knora-api/pull/1664) | feat(api-v2): Add support for text file upload (DSP-44)
* [#1652](https://github.com/dasch-swiss/knora-api/pull/1652) | DSP-377 Support Islamic calendar
* [#1717](https://github.com/dasch-swiss/knora-api/pull/1717) | enhancement(gravsearch): Optimise queries by moving up statements with resource IRIs
* [#1713](https://github.com/dasch-swiss/knora-api/pull/1713) | feat(gravsearch): Allow comparing variables representing resource IRIs
* [#1710](https://github.com/dasch-swiss/knora-api/pull/1710) | update ontology metadata with a comment
* [#1704](https://github.com/dasch-swiss/knora-api/pull/1704) | feat(api-v2): Add test data
* [#1703](https://github.com/dasch-swiss/knora-api/pull/1703) | Add comments to ontology metadata
* [#1686](https://github.com/dasch-swiss/knora-api/pull/1686) | feat(api-v2): Accept custom timestamps in update/delete requests
* [#1692](https://github.com/dasch-swiss/knora-api/pull/1692) | Create Permissions
* [#1696](https://github.com/dasch-swiss/knora-api/pull/1696) | feat(api-v2): Make inference optional in Gravsearch
* [#1697](https://github.com/dasch-swiss/knora-api/pull/1697) | fix(sipi): Improve performance of file value query
* [#1698](https://github.com/dasch-swiss/knora-api/pull/1698) | feat(api-v2): Accept custom new value IRI when updating value
* [#1700](https://github.com/dasch-swiss/knora-api/pull/1700) | hierarchically ordered Sequence of base classes
* [#1689](https://github.com/dasch-swiss/knora-api/pull/1689) | build: bump SIPI to v3.0.0-rc.5 (DSP-547)
* [#1679](https://github.com/dasch-swiss/knora-api/pull/1679) | Gravsearch optimisations
* [#1663](https://github.com/dasch-swiss/knora-api/pull/1663) | build: add support for SIPI v3.0.0-rc.3 (DSP-433)
* [#1660](https://github.com/dasch-swiss/knora-api/pull/1660) | feat(gravsearch): Remove deprecated functions
* [#1653](https://github.com/dasch-swiss/knora-api/pull/1653) | build:  dockerize fuseki (dsp-30)

#### Bug Fixes

* [#1626](https://github.com/dasch-swiss/knora-api/pull/1626) | fix(gravsearch): Prevent duplicate results
* [#1587](https://github.com/dasch-swiss/knora-api/pull/1587) | fix (webapi): Add enforcing of restrictions for username and email
* [#1751](https://github.com/dasch-swiss/knora-api/pull/1751) | DSP-1022 SIPI_EXTERNAL_HOSTNAME doesn't contain the external hostname
* [#1749](https://github.com/dasch-swiss/knora-api/pull/1749) | fix(api-v2): Don't check file extensions of XSL files and Gravsearch templates (DSP-1005)
* [#1748](https://github.com/dasch-swiss/knora-api/pull/1748) | DSP-756 Tests failing because Knora version header and route are incorrect
* [#1746](https://github.com/dasch-swiss/knora-api/pull/1746) | DSP-932: Don't allow missing StringLiteralV2 value if language tag given
* [#1744](https://github.com/dasch-swiss/knora-api/pull/1744) | DSP-917 Releases pushed to Dockerhub from DSP-API are "dirty"
* [#1733](https://github.com/dasch-swiss/knora-api/pull/1733) | DSP-470 Intermittent bind errors
* [#1728](https://github.com/dasch-swiss/knora-api/pull/1728) | fix(api-v2): Fix post-update check for resource with standoff link (DSP-841)
* [#1723](https://github.com/dasch-swiss/knora-api/pull/1723) | chore(build): Bump testcontainers version (DSP-755)
* [#1706](https://github.com/dasch-swiss/knora-api/pull/1706) | Fix of update of list node info and update of project info
* [#1712](https://github.com/dasch-swiss/knora-api/pull/1712) | fix: failing repository upgrade at startup (DSP-654)
* [#1709](https://github.com/dasch-swiss/knora-api/pull/1709) | fix(OntologyResponderV2): Fix ontology cache update when ontology metadata changed
* [#1701](https://github.com/dasch-swiss/knora-api/pull/1701) | reverse change of Permission JSONs
* [#1693](https://github.com/dasch-swiss/knora-api/pull/1693) | fix(api-v2): Fix generated SPARQL for updating property comment
* [#1699](https://github.com/dasch-swiss/knora-api/pull/1699) | fix(gravsearch): When link property compared in filter, don't compare link value property, too
* [#1691](https://github.com/dasch-swiss/knora-api/pull/1691) | fix: server header (DSP-537)
* [#1681](https://github.com/dasch-swiss/knora-api/pull/1681) | fix: init db scripts (DSP-511)
* [#1669](https://github.com/dasch-swiss/knora-api/pull/1669) | fix: loading of data (DSP-445)

#### Documentation

* [#1598](https://github.com/dasch-swiss/knora-api/pull/1598) | doc: fix sipi docs link
* [#1609](https://github.com/dasch-swiss/knora-api/pull/1609) | fix complex schema url
* [#1568](https://github.com/dasch-swiss/knora-api/pull/1568) | fixed the URI for the query
* [#1726](https://github.com/dasch-swiss/knora-api/pull/1726) | PersmissionsDocs: remove the attribute
* [#1725](https://github.com/dasch-swiss/knora-api/pull/1725) | docs: Update required mkdocs package
* [#1711](https://github.com/dasch-swiss/knora-api/pull/1711) | update developer and create resource docs
* [#1684](https://github.com/dasch-swiss/knora-api/pull/1684) | developer guideline
* [#1685](https://github.com/dasch-swiss/knora-api/pull/1685) | docs(api-v2): Document what happens when a resource has a link to a deleted resource
* [#1688](https://github.com/dasch-swiss/knora-api/pull/1688) | docs: fix broken links
* [#1694](https://github.com/dasch-swiss/knora-api/pull/1694) | docs: fix publishing
* [#1621](https://github.com/dasch-swiss/knora-api/pull/1621) | fixing typos for list rendering

#### Other

* [#1750](https://github.com/dasch-swiss/knora-api/pull/1750) | Update README.md
* [#1747](https://github.com/dasch-swiss/knora-api/pull/1747) | DSP-920 Renaming default github branch to "main" ;  Move to the same base branch
* [#1740](https://github.com/dasch-swiss/knora-api/pull/1740) | DSP-877 Upload api-client-test-data to GitHub release
* [#1738](https://github.com/dasch-swiss/knora-api/pull/1738) | DSP-877 Upload api-client-test-data to GitHub release
* [#1736](https://github.com/dasch-swiss/knora-api/pull/1736) | DSP-877 Upload api-client-test-data to GitHub release
* [#1730](https://github.com/dasch-swiss/knora-api/pull/1730) | DSP-816: Generate client test data for health route
* [#1719](https://github.com/dasch-swiss/knora-api/pull/1719) | change possibly conflictual env var USERNAME (DSP-706)
* [#1720](https://github.com/dasch-swiss/knora-api/pull/1720) | DSP-620 Update release process
* [#1714](https://github.com/dasch-swiss/knora-api/pull/1714) | test: fix generation of test data (DSP-665)
* [#1716](https://github.com/dasch-swiss/knora-api/pull/1716) | bulid: fix sipi image version (DSP-677)
* [#1718](https://github.com/dasch-swiss/knora-api/pull/1718) | DSP-702 Add template for PRs
* [#1715](https://github.com/dasch-swiss/knora-api/pull/1715) | chore(api-v2): Switch from JSONLD-Java to Titanium
* [#1707](https://github.com/dasch-swiss/knora-api/pull/1707) | chore: Update ci workflow
* [#1702](https://github.com/dasch-swiss/knora-api/pull/1702) | Add PR labels (DSP-607)
* [#1695](https://github.com/dasch-swiss/knora-api/pull/1695) | refactor(gravsearch): Clarify optimisations
* [#1678](https://github.com/dasch-swiss/knora-api/pull/1678) | refactor: first steps towards more independent packages (DSP-513)
* [#1680](https://github.com/dasch-swiss/knora-api/pull/1680) | build: bump rules_docker and instructions for installing bazelisk
* [#1674](https://github.com/dasch-swiss/knora-api/pull/1674) | build: add mkdocs for documentation generation (DSP-460)
* [#1480](https://github.com/dasch-swiss/knora-api/pull/1480) | build: add bazel (DSP-437)
* [#1666](https://github.com/dasch-swiss/knora-api/pull/1666) | Fix gren issue in github actions workflow
* [#1662](https://github.com/dasch-swiss/knora-api/pull/1662) | Publish on release only
* [#1661](https://github.com/dasch-swiss/knora-api/pull/1661) | Automated release notes

---

## v12.0.0 (27/01/2020)

#### Breaking API Changes

* [#1439](https://github.com/dasch-swiss/knora-api/issues/1439) JSON-LD Serialization of an xsd:dateTimeStamp

#### New Features and Enhancements

* [#1509](https://github.com/dasch-swiss/knora-api/pull/1509) Support lists admin endpoint
* [#1466](https://github.com/dasch-swiss/knora-api/pull/1466) Optimise generated SPARQL

#### Bug Fixes

* [#1569](https://github.com/dasch-swiss/knora-api/issues/1569) broken ark
* [#1559](https://github.com/dasch-swiss/knora-api/issues/1559) Admin lists: createChildNode should send a httpPost request, not httpPut

---

## v11.0.0 (16/12/2019)

#### Breaking Changes

* [#1344](https://github.com/dasch-swiss/knora-api/issues/1344) Gravsearch ForbiddenResource result and permissions of linked resources
* [#1202](https://github.com/dasch-swiss/knora-api/issues/1202) Implement upload of PDF and text files in API v2. Users with files in Sipi under `/server` must move them to `/images` when upgrading.

#### Bug Fixes

* [#1531](https://github.com/dasch-swiss/knora-api/issues/1531) Sipi's mimetype_consistency fails with .bin file
* [#1430](https://github.com/dasch-swiss/knora-api/issues/1430) Creating the first resource with an image inside a project fails with Sipi not finding the project folder
* [#924](https://github.com/dasch-swiss/knora-api/issues/924) Get dependent resources Iris

---

## v10.1.1 (27/11/2019)

---

## v10.1.0 (27/11/2019)

---

## v10.0.0 (22/10/2019)

#### Breaking Changes

* [#1346](https://github.com/dasch-swiss/knora-api/issues/1346) Richtext/HTML in page anchor link

#### Enhancements

* [#1457](https://github.com/dasch-swiss/knora-api/issues/1457) Upgrade sipi to 2.0.1

#### Bug Fixes

* [#1460](https://github.com/dasch-swiss/knora-api/issues/1460) Build banner in README is broken

#### Documentation

* [#1481](https://github.com/dasch-swiss/knora-api/issues/1481) build badge in README has broken link

#### Other

* [#1449](https://github.com/dasch-swiss/knora-api/issues/1449) Add Makefile-based task execution
* [#1401](https://github.com/dasch-swiss/knora-api/issues/1401) Enable testing docs generation in Travis

---

## v9.1.0 (26/09/2019)

#### Enhancements

* [#1421](https://github.com/dhlab-basel/Knora/issues/1421) Physically deleting a resource

#### Documentation

* [#1407](https://github.com/dhlab-basel/Knora/issues/1407) Document ARK URLs for projects

---

## v9.0.0 (29/08/2019)

#### Breaking Changes

* [#1411](https://github.com/dhlab-basel/Knora/issues/1411) Moved `/admin/groups/members/GROUP_IRI` to `/admin/groups/GROUP_IRI/members`
* [#1231](https://github.com/dhlab-basel/Knora/issues/1231) Change value permissions
* [#763](https://github.com/dhlab-basel/Knora/issues/763) refactor splitMainResourcesAndValueRdfData so it uses SparqlExtendedConstructResponse

#### Enhancements

* [#1373](https://github.com/dhlab-basel/Knora/issues/1373) The startup ends in a thrown exception if the triplestore is not up-to-date
* [#1364](https://github.com/dhlab-basel/Knora/issues/1364) Add support for Redis cache
* [#1360](https://github.com/dhlab-basel/Knora/issues/1360) Build and publish Knora version specific docker images for GraphDB Free and SE
* [#1358](https://github.com/dhlab-basel/Knora/issues/1358) Add admin route to dump project data

#### Bug Fixes

* [#1394](https://github.com/dhlab-basel/Knora/issues/1394) Using dockerComposeUp to start the stack, fails to find Redis at startup

#### Documentation

* [#1386](https://github.com/dhlab-basel/Knora/issues/1386) Add lists admin API documentation

#### Other

* [#1412](https://github.com/dhlab-basel/Knora/issues/1412) Change release notes to be based on issues

---

## v8.0.0 (14/06/2019)
* [feature(webapi): Add GraphDB-Free startup support (#1351)](https://github.com/dhlab-basel/Knora/commit/5ecb54c563dc2ec38dbbcdf544c5f86f0ce90d0d) - @subotic
* [feature(webapi): Add returning of fixed public user information (#1348)](https://github.com/dhlab-basel/Knora/commit/ff6b140bf7e6b8b481bb1773a5accc3ba5d5d9fe) - @subotic
* [feat(api-v2): No custom permissions higher than defaults (#1337)](https://github.com/dhlab-basel/Knora/commit/7b61b49d7686a13a79f5f25c5f0e20cab0b6c12f) - @benjamingeer
* [feat(upgrade): Improve upgrade framework (#1345)](https://github.com/dhlab-basel/Knora/commit/06487b1e6b227cc7794e53f19e30551774015686) - @benjamingeer
* [test(webapi): Add new user authentication (#1201)](https://github.com/dhlab-basel/Knora/commit/1845eb1a0caa0441483d28176b84a2a59cfebe3a) - @subotic
* [chore(webapi): Add request duration logging (#1347)](https://github.com/dhlab-basel/Knora/commit/9b701f9adcb3e710e8e39bc35c3cb7964bde531a) - @subotic
* [feat(api-v2): Make values citable (#1322)](https://github.com/dhlab-basel/Knora/commit/9f99af11ca466da8943f2d6b44342fed2beca9ba) - @benjamingeer
* [Leibniz ontology  (#1326)](https://github.com/dhlab-basel/Knora/commit/56e311d03dfed2b42f490abab01a0d612be11d15) - @SepidehAlassi
* [feature(webapi): add CORS allow header (#1340)](https://github.com/dhlab-basel/Knora/commit/64177807a070a36c6c852b8f7d79645f45d0ce7b) - @subotic
* [fix(sipi): Return permissions for a previous version of a file value. (#1339)](https://github.com/dhlab-basel/Knora/commit/9a3cee3b665fa1fdd82615932f43b1bd8551f402) - @benjamingeer
* [fix(scripts): add admin ontology data to correct graph (#1333)](https://github.com/dhlab-basel/Knora/commit/002eca45187e4c7ec30129c57ccaa095547a420e) - @subotic
* [fix(sipi): Don't try to read a file value in a deleted resource. (#1329)](https://github.com/dhlab-basel/Knora/commit/3adb22e88615e7edcdf2c2d2c8ab905dbe7f40db) - @benjamingeer
* [docs(api-v2): Fix sample responses. (#1327)](https://github.com/dhlab-basel/Knora/commit/904c638b537350e2cfe881ccf3e9b51d955150c1) - @benjamingeer
* [fix(api-v2): Fix typo. (#1325)](https://github.com/dhlab-basel/Knora/commit/72d89dc4a870fa8bd6f1ac60b0743a022adbb99c) - @benjamingeer
* [Handle List Nodes in Response (#1321)](https://github.com/dhlab-basel/Knora/commit/611f42880902065d28fcb84742f90757840d9ed5) - @tobiasschweizer
* [feat(api-v2): Return standoff markup separately from text values (#1307)](https://github.com/dhlab-basel/Knora/commit/ffbb5965223dfaea6cec77201fea5c9fd11bbc67) - @benjamingeer
* [BEOL: Import comments for Meditationes (#1281)](https://github.com/dhlab-basel/Knora/commit/9480f42faa64873a82fb2528a0bc8011669c7c49) - @tobiasschweizer
* [feat(triplestore): Log SPARQL query if triplestore doesn't respond. (#1292)](https://github.com/dhlab-basel/Knora/commit/522b3a9f6effad2d9fa1332c85e4a406a846d223) - @benjamingeer
* [Support list nodes in Gravsearch (#1314)](https://github.com/dhlab-basel/Knora/commit/0a1845c54a26d4fe00d2084daa7bff73ae571280) - @tobiasschweizer

---

## v7.0.0 (03/05/2019)
* [fix(api-v2): Cache base class IRIs correctly when creating/updating class (#1311)](https://github.com/dhlab-basel/Knora/commit/db8b938f605aad966de4f77d269be404f56f2a14) - @benjamingeer
* [chore(standoff): Use Base64-encoded UUIDs in standoff tags. (#1301)](https://github.com/dhlab-basel/Knora/commit/20736f737e84ba540fe022e3929cda645ef3137d) - @benjamingeer
* [feat(api-v2): Allow a resource to be created as a specified user (#1306)](https://github.com/dhlab-basel/Knora/commit/2b2961e6279dcf811cfdfed3c27e3b0923001d98) - @benjamingeer
* [feat(admin): Give the admin ontology an external schema (#1291)](https://github.com/dhlab-basel/Knora/commit/31ab1ca9196c365628108380cbedb69cd3249df5) - @benjamingeer
* [fix(api-v2): Remove INFORMATION SEPARATOR TWO from text in the simple schema. (#1299)](https://github.com/dhlab-basel/Knora/commit/f888cc68649cde6314bf186454f7682e25597d5d) - @benjamingeer
* [test: Compare Knora response with its class definition (#1297)](https://github.com/dhlab-basel/Knora/commit/df8af5ddfe1c173f23446b38adf3fb13b13d83be) - @benjamingeer
* [docs(api-admin): fix description of the change password payload (#1285)](https://github.com/dhlab-basel/Knora/commit/5c0db97e0e26bf8e5b23d393a1bf6ae896e16b15) - @loicjaouen
* [fix(api-v1): Fix double escaping of newline. (#1296)](https://github.com/dhlab-basel/Knora/commit/855a51d838617a3733d6c67d8f657c47c8781032) - @benjamingeer
* [fix (tei beol): fix problems in XSLT (#1260)](https://github.com/dhlab-basel/Knora/commit/a568257c6897ffb75285a36c86f8176bfd7d1958) - @tobiasschweizer
* [refactor(ontology): Make knora-admin a separate ontology (#1263)](https://github.com/dhlab-basel/Knora/commit/11c20080e433bb20e39f90ac036c6387c161ff99) - @benjamingeer
* [a handfull of changes in documentation and error messages (#1278)](https://github.com/dhlab-basel/Knora/commit/9bf02d41fd7429bf10b9a64c8a52ae6137b55b2a) - @loicjaouen
* [docs: fix missing username (#1269)](https://github.com/dhlab-basel/Knora/commit/897a6ec95ddfb6d60abb7941b1f92a63485a2aab) - @loicjaouen
* [feat(api-v2): Get resources in a particular class from a project (#1251)](https://github.com/dhlab-basel/Knora/commit/480ef721548b3552875a614cc408ab7b72527b9d) - @benjamingeer
* [fix(sipi): Improve error checking of Sipi's knora.json response. (#1279)](https://github.com/dhlab-basel/Knora/commit/d3e8bb94bbd5db460c55f508f7d5cfe5d80d1c05) - @benjamingeer
* [feat(api-v2): Return user's permission on resources and values (#1257)](https://github.com/dhlab-basel/Knora/commit/30321b806e24cdafcb91210f26881f5dab46ed91) - @benjamingeer
* [fix(api-v1): Escape rdfs:label in bulk import. (#1276)](https://github.com/dhlab-basel/Knora/commit/4781384a8bc1f0e8698659929d7a0b6693179d7e) - @benjamingeer
* [chore(webapi): Remove persistent map code (#1254)](https://github.com/dhlab-basel/Knora/commit/26496703eff89a52d591f81f9e021731d452df7a) - @benjamingeer
* [docs (api-v2): Update outdated ARK documentation. (#1252)](https://github.com/dhlab-basel/Knora/commit/b3ecebec2bf6fb3c49ea34a4b103bcbcdc7fd51a) - @benjamingeer
* [Update build.properties (#1265)](https://github.com/dhlab-basel/Knora/commit/5401943b7c81e0efb21c2b231c98a7afed60ede6) - @subotic

---

## v6.0.1 (22/03/2019)
* [chore: releasing-v6.0.1 (#1270)](https://github.com/dhlab-basel/Knora/commit/f65a02a82050ebde72cbdbe89faba217646d1ce5) - @subotic
* [chore(webapi): Add script for loading of a minimal set of data (#1267)](https://github.com/dhlab-basel/Knora/commit/7ed1425d84a42a7115af4885a44e4adc467e6eae) - @subotic
* [fix (beolPersonLabel) typo in label of hasBirthPlace (#1248)](https://github.com/dhlab-basel/Knora/commit/a08117737e2d6b159a2a569801938b67d76a95ce) - @SepidehAlassi
* [fix (webapi): message typo (#1244)](https://github.com/dhlab-basel/Knora/commit/9cea41a3a5ad6630f1fbc75e2656533ae6bf6da2) - @subotic
* [Unescape standoff string attributes when verifying text value update (#1242)](https://github.com/dhlab-basel/Knora/commit/af35c9520ccf0dceab0eb3bba83aa7c7aba8491b) - @benjamingeer
* [docs: fix user admin api (#1237)](https://github.com/dhlab-basel/Knora/commit/4fcda61f6dc667f5950b15bb7a6536bd503a9565) - @subotic

---

## v6.0.0 (28/02/2019)

# Release Notes

* MAJOR: Use HTTP POST to mark resources and values as deleted (#1203)

* MAJOR: Reorganize user and project routes (#1209)

* FEATURE: Secure routes returning user information (#961)

* MAJOR: Change all `xsd:dateTimeStamp` to `xsd:dateTime` in the triplestore (#1211).
  Existing data must be updated; see `upgrade/1211-datetime` for instructions.

* FIX: Ignore order of attributes when comparing standoff (#1224).

* FEATURE: Query version history (#1214)

* FIX: Don't allow conflicting cardinalities (#1229)

* MAJOR: Remove preview file values (#1230). Existing data must be updated;
  see `upgrade/1230-delete-previews` for instructions.

---

## v5.0.0 (05/02/2019)

# Release Notes

* MAJOR: Fix property names for incoming links (#1144))
* MAJOR: Generate and resolve ARK URLs for resources (#1161). Projects
  that have resource IRIs that do not conform to the format specified in
  <https://docs.knora.org/paradox/03-endpoints/api-v2/knora-iris.html#iris-for-data>
  must update them.
* MAJOR: Use project shortcode in IIIF URLs (#1191). If you have file value IRIs containing the substring `/reps/`, you must replace `/reps/` with `/values/`.

* FEATURE: Update resource metadata in API v2 (#1131)
* FEATURE: Allow setting resource creation date in bulk import #1151)
* FEATURE: The `v2/authentication` route now also initiates cookie creation (the same as `v1/authentication`) (#1159)
* FEATURE: Allow to specify restricted view settings for a project which Sipi will adhere to (#690).

* FIX: Triplestore connection error when using dockerComposeUp (#1122)
* FIX: Reject link value properties in Gravsearch queries in the simple schema (#1145)
* FIX: Fix error-checking when updating cardinalities in ontology API (#1142)
* FIX: Allow hasRepresentation in an ontology used in a bulk import (#1171)
* FIX: Set cookie domain to the value specified in `application.conf` with the setting `cookie-domain` (#1169)
* FIX: Fix processing of shared property in bulk import (#1182)

---

## v4.0.0 (12/12/2018)

# v4.0.0 Release Notes

* MAJOR CHANGE: mapping creation request and response formats have changed (#1094)
* MINOR CHANGE: Update technical user docs (#1085)
* BUGFIX CHANGE: Fix permission checking in API v2 resource creation (#1104)

---

## v3.0.0 (30/11/2018)

# v3.0.0 Release Notes

* [BREAKING ONTOLOGY CHANGE] The property `knora-base:username` was added and is required for `knora-base:User`. (#1047)
* [BREAKING API CHANGE] The `/admin/user` API has changed due to adding the `username` property. (#1047)
* [FIX] Incorrect standoff to XML conversion if empty tag has empty child tag (#1054)
* [FEATURE] Add default permission caching (#1062)
* [FIX] Fix unescaping in update check and reading standoff URL (#1074)
* [FIX] Incorrect standoff to XML conversion if empty tag has empty child tag (#1054)
* [FEATURE] Create image file values in API v2 (#1011). Requires Sipi with tagged commit `v1.4.1-SNAPSHOT` or later.

---

## v2.1.0 (02/11/2018)

### New features

* Implement graph query in API v2 (#1009)
* Expose additional `webapi` settings as environment variables. Please see the [Configuration](https://docs.knora.org/paradox/04-deployment/configuration.html) section in the documentation for more information (#1025)

### Bugfixes

* sipi container config / sipi not able to talk to knora (#994)

---

## v2.1.0-snapshot (22/10/2018)

---

## v2.0.0 (13/09/2018)

This is the first release with the new version numbering convention. From now on, if any changes
to the existing data are necessary for a release, then this release will have its major number increased.
Please see the [Release Versioning Convention](https://github.com/dhlab-basel/Knora#release-versioning-convention) description.

### Required changes to existing data

* a `knora-base:ListNode` must have at least one `rdfs:label`. ([#991](https://github.com/dasch-swiss/dsp-api/issues/990))

### New features

* add developer-centric docker-compose.yml for starting the Knora / GraphDB / Sipi / Salsah1 ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* configure `webapi` and `salsah1` thorough environment variables ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* update for Java 10 ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* comment out the generation of fat jars from `KnoraBuild.sbt` (for now) ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* update ehcache ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* update sbt to 1.2.1 ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* remove Kamon monitoring (for now) since we don't see anything meaningful there. We probably will have to instrument Knora by hand and then use Kamon for access. ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* update Dockerfiles for `webapi` and `salsah1` ([#979](https://github.com/dasch-swiss/dsp-api/issues/979))
* follow subClassOf when including ontologies in XML import schemas ([#991](https://github.com/dasch-swiss/dsp-api/issues/991))
* add support for adding list child nodes ([#991](https://github.com/dasch-swiss/dsp-api/issues/990))
* add support for shared ontologies ([#987](https://github.com/dasch-swiss/dsp-api/issues/987))

### Bugfixes

* trouble with xml-checker and/or consistency-checker during bulk import ([#978](https://github.com/dasch-swiss/dsp-api/issues/978))
* ontology API error with link values ([#988](https://github.com/dasch-swiss/dsp-api/issues/988))

---

## v1.7.1 (29/08/2018)

Knora-Stack compatible versions
---

Knora v1.7.1 - Salsah v2.1.2 - Sipi v1.4.0 - GraphDB v8.5.0

* doc (webapi): add yourkit acknowledgment (#983)
* Don't allow class with cardinalities on P and on a subproperty of P (#982)
* doc (webapi): add LHTT project shortcode (#981)
* feature (webapi): not return or allow changing of built-in users (#975)
* fix (webapi): startup check does not detect running triplestore (#969)
* Fix bulk import parsing bug and limit concurrent client connections (#973)

---

## v1.7.0 (16/08/2018)

See the closed tickets on the [v1.7.0 milestone](https://github.com/dhlab-basel/Knora/milestone/11).

Knora-Stack compatible versions
---

Knora v1.7.0 - Salsah v2.1.0 - Sipi v1.4.0 - GraphDB v8.5.0

Required changes to existing data
----------------------------------

* To use the inferred Gravsearch predicate `knora-api:standoffTagHasStartAncestor`,
  you must recreate your repository with the updated `KnoraRules.pie`.

New features
-------------

* Gravsearch queries can now match standoff markup (#910).
* Add Graphdb-Free initialization scripts for local and docker installation (#955).
* Create temp dirs at startup (#951)
* Update versions of monitoring tools (#951)

Bugfixes
---------

* timeout or java.lang.OutOfMemoryError when using /v1/resources/xmlimportschemas/ for some ontologies (#944)
* Timeout cleanup (#951)
* Add separate dispatchers (#945)

---

## v1.6.0 (29/06/2018)

v1.6.0 Release Notes
====================

See the
[release](https://github.com/dhlab-basel/Knora/releases/tag/v1.6.0) and closed tickets on the
[v1.6.0 milestone](https://github.com/dhlab-basel/Knora/milestone/10) on Github.

Required changes to existing data
----------------------------------

* A project is now required to have at least one description, so potentially a description will need
  to be added to those projects that don't have one.

New features
-------------

General:

* Added a `/health` endpoint
* KnoraService waits on startup for a triplestore before trying to load the ontologies

Gravsearch enhancements:

* Accept queries in POST requests ([#650](https://github.com/dasch-swiss/dsp-api/issues/650)).
* Allow a Gravsearch query to specify the IRI of the main resource ([#871](https://github.com/dasch-swiss/dsp-api/issues/871)) (by allowing `BIND`).
* Allow `lang` to be used with `!=`.
* A `UNION` or `OPTIONAL` can now be nested in an `OPTIONAL` ([#882](https://github.com/dasch-swiss/dsp-api/issues/882)).
* Gravsearch now does type inference ([#884](https://github.com/dasch-swiss/dsp-api/issues/884)).
* The Knora API v2 complex schema can now be used in Gravsearch, making it possible to search
  for list nodes ([#899](https://github.com/dasch-swiss/dsp-api/issues/899)).

Admin API:

* Make project description required ([#875](https://github.com/dasch-swiss/dsp-api/issues/875)).

Conversion to TEI:

* Conversion of standard standoff entities to TEI
* Custom conversion of project specific standoff entities and metadata to TEI

Sipi integration:

* The Knora specific Sipi configuration and scripts can now be found under the `sipi/` directory ([#404](https://github.com/dasch-swiss/dsp-api/issues/404)).
* Documentation on how Sipi can be started changed ([#404](https://github.com/dasch-swiss/dsp-api/issues/404)).

Bugfixes
---------

* Allow a class or property definition to have more than one object for `rdf:type` ([#885](https://github.com/dasch-swiss/dsp-api/issues/885)).
* Exclude list values from v2 fulltext search ([#906](https://github.com/dasch-swiss/dsp-api/issues/906)).

Gravsearch fixes:

* Allow the `lang` function to be used in a comparison inside AND/OR ([#846](https://github.com/dasch-swiss/dsp-api/issues/846)).
* Fix the processing of resources with multiple incoming links that use the same property ([#878](https://github.com/dasch-swiss/dsp-api/issues/878)).
* Fix the parsing of a FILTER inside an OPTIONAL ([#879](https://github.com/dasch-swiss/dsp-api/issues/879)).
* Require the `match` function to be the top-level expression in a `FILTER`.

---

## v1.5.0 (31/05/2018)

See [v1.5.0 milestone](https://github.com/dhlab-basel/Knora/milestone/9) for a full list of closed tickets.

New features
-------------

* Resources can be returned in the simple ontology schema (#833).
* Text values can specify the language of the text (#819).
* Responses can be returned in Turtle and RDF/XML (#851).

Bugfixes
---------

* Incorrect representation of IRI object values in JSON-LD (#835)
* GenerateContributorsFile broken (#797)

---

## v1.4.0 (30/04/2018)

Required changes to existing data
----------------------------------

* Every ontology must now have the property `knora-base:attachedToProject`, which points to the IRI of the project that is responsible for the ontology. This must be added to each project-specific ontology in existing repositories. All built-in ontologies have been updated to have this property, and must, therefore, be reloaded into existing repositories.  
The property `knora-base:projectOntology` has been removed, and must be removed from project definitions in existing repositories.

* Every project now needs to have the property `knora-base:projectShortcode` set.

New features
-------------

* Added OpenAPI / Swagger API documentation route
* The Knora API server now checks the validity of ontologies on startup.
* The property ``knora-base:projectShortcode`` is now a required property (was optional).

Bugfixes
---------

* API v1 extended search was not properly handling multiple conditions
    on list values (issue \#800)
* Fix image orientation in SALSAH 1 (issue \#726)

---

## v1.3.1 (06/04/2018)

---

## v1.3.0 (28/03/2018)

### Required changes to existing data

#### 1. Replace salsah-gui ontology

You must replace the ``salsah-gui`` ontology that you have in the triplestore with the one
in ``salsah-gui.ttl``.

### New features

* More support for salsah-gui elements and attributes in ontologies
  * Serve the ``salsah-gui`` ontology in API v2 in the default schema.
  * Show ``salsah-gui:guiElement`` and ``salsah-gui:guiAttribute`` when serving ontologies in API v2 in the default schema.
  * Allow ``salsah-gui:guiElement`` and ``salsah-gui:guiAttribute`` to be included in new property definitions created via API v2.
  * Change ``salsah-gui`` so that GraphDB's consistency checker can check the use of ``guiElement`` and ``guiAttribute``.
* Changes to ``application.conf``. The ``sipi`` and ``web-api`` sections have received a big update, adding separate settings  for internal and external host settings:

```

    app {
        knora-api {
            // relevant for direct communication inside the knora stack
            internal-host = "0.0.0.0"
            internal-port = 3333

            // relevant for the client, i.e. browser
            external-protocol = "http" // optional ssl termination needs to be done by the proxy
            external-host = "0.0.0.0"
            external-port = 3333
        }

        sipi {
            // relevant for direct communication inside the knora stack
            internal-protocol = "http"
            internal-host = "localhost"
            internal-port = 1024

            // relevant for the client, i.e. browser
            external-protocol = "http"
            external-host = "localhost"
            external-port = 1024

            prefix = "knora"
            file-server-path = "server"
            path-conversion-route = "convert_from_binaries"
            file-conversion-route = "convert_from_file"
            image-mime-types = ["image/tiff", "image/jpeg", "image/png", "image/jp2"]
            movie-mime-types = []
            sound-mime-types = []
        }

        salsah1 {
            base-url = "http://localhost:3335/"
            project-icons-basepath = "project-icons/"
        }
    }
```

### Bugfixes

* When API v2 served ``knora-api`` (default schema), ``salsah-gui:guiElement`` and ``salsah-gui:guiAttribute`` were not shown in properties in that ontology.
* The predicate ``salsah-gui:guiOrder`` was not accepted when creating a property via API v2.
