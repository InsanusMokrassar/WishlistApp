# Checks during execute

Run the applicable checks from the acceptance register during execute. Supply the register, exact implementation revision and diff, and observed evidence for independent verification of each material claim.

Compare changed model, repository and service packages and directories with the [feature layout](roles/feature-layout.md#package-layout). For a request boundary, list every usage of the request type across source sets and follow the values produced by its constructors and decoders. Trace project arguments, captures and results, including inferred types. Exercise the real Ktor sender and route with expected wire data defined independently of the production request serializer. Where a command is also stored, check its persisted representation separately. [Request model lifetime](roles/feature-layout.md#request-model-lifetime)

- For application changes, build the affected code and run the registered unit, integration and platform checks. Use `./gradlew build` for a full build and discover relevant target tasks when aggregate tasks omit them. Record actual assertions, fresh or cached execution, exit codes and evidence paths. If the build produces no KMP test executions and broader KMP verification is required, use the applicable `allTests` fallback. Enable `set -o pipefail` when piping through `tee`. [Verification commands and evidence](../README.md#verification-commands-and-evidence)
## Served Web browser gate

For Web UI, Web resources or routing, or server API behavior consumed by the Web client, run `./gradlew browserTest --console=plain` using the [served browser setup](../README.md#served-web-browser-verification). The gate uses isolated SQLite and uploads, and the pinned Chromium revision. Preserve the checks for zero console errors, page exceptions and HTTP 401 responses. Anonymous startup must send zero same-origin `GET /api/wishlist/getMy` requests, including attempts without a response. Browsing an explicitly selected owner's public wishlists remains available anonymously. The registration smoke check verifies entry into the authenticated UI.

Record the command and exit status, browser or Playwright version, cache probe or repair, test counts and failure artifacts under `browserTests/build/artifacts/`. `jsBrowserTest` supplies Kotlin/JS unit coverage. The served gate requires execution against the built Web application with its fixtures. Keep disposable JDBC credentials, generated root credentials and unfiltered server logs out of shared reports. Justify exclusions for changes outside this scope.

## Acceptance evidence

- Map the registered expectations and mockups to evidence using the [feature acceptance contract](FEATURE_ACCEPTANCE.md). Check the baseline graph, proposed root impact entry, navigation records, stable IDs and links against the implementation. Record impact and evidence in `TASK_DIR` and compare the baseline and candidate where a visual check is required.
- For each failed, skipped, unavailable or unverified mandatory check, return its ID, original expected outcome, observed result, cause and feasible alternatives. Preserve the failure evidence for review and subsequent rounds. Include existing scoped operator decisions and remaining limitations in the report.
