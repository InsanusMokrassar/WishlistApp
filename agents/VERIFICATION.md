# Checks during execute

Run the applicable checks from the acceptance register during execute. Supply the register, exact implementation revision and diff, and observed evidence for independent verification of each material claim.

Compare changed model, repository and service packages and directories with the [feature layout](roles/feature-layout.md#package-layout). For a request boundary, list every usage of the request type across source sets and follow the values produced by its constructors and decoders. Trace project arguments, captures and results, including inferred types. Exercise the real Ktor sender and route with expected wire data defined independently of the production request serializer. Where a command is also stored, check its persisted representation separately. [Request model lifetime](roles/feature-layout.md#request-model-lifetime)

- For application changes, run the full `./gradlew build` and the registered unit, integration and platform checks. If the build executes no KMP test tasks, run `./gradlew allTests` and record any targets that still need their own checks. Record actual assertions, fresh or cached execution, exit codes and evidence paths. Enable `set -o pipefail` when piping through `tee`. [Verification commands and evidence](../README.md#verification-commands-and-evidence)
## Served Web browser gate

For Web UI, Web resources or routing, or server API behavior consumed by the Web client, run `./gradlew browserTest --console=plain` using the [served browser setup](../README.md#served-web-browser-verification). The gate uses isolated SQLite and uploads, and the pinned Chromium revision. Preserve the checks for zero console errors, page exceptions and HTTP 401 responses. Anonymous startup must send zero same-origin `GET /api/wishlist/getMy` requests, including attempts without a response. Browsing an explicitly selected owner's public wishlists remains available anonymously. The registration smoke check verifies entry into the authenticated UI.

Record the command and exit status, browser or Playwright version, cache probe or repair, test counts and failure artifacts under `browserTests/build/artifacts/`. `jsBrowserTest` supplies Kotlin/JS unit coverage. The served gate requires execution against the built Web application with its fixtures. Keep disposable JDBC credentials, generated root credentials and unfiltered server logs out of shared reports. Justify exclusions for changes outside this scope.

## Merge conflict verification

Scope follow-up verification to the manual changes made to resolve the conflict. Use Git to identify the conflicted paths and inspect the resolution. When the conflicts and manual edits are confined to the affected Markdown documentation, record the resolution diff and `git diff --check` for those paths. For that follow-up, reuse the existing verification and screenshots and skip Gradle builds, application tests and new screenshot capture. Run the applicable checks for any application changes made during resolution and any check the operator expressly requests.

## Acceptance evidence

- Map the registered expectations and mockups to evidence using the [feature acceptance contract](FEATURE_ACCEPTANCE.md). Check the baseline graph, proposed root impact entry, navigation records, stable IDs and links against the implementation. Record impact and evidence in `TASK_DIR` and compare the baseline and candidate where a visual check is required.
- For each failed, skipped, unavailable or unverified mandatory check, return its ID, original expected outcome, observed result, cause and feasible alternatives. Preserve the failure evidence for review and subsequent rounds. Include existing scoped operator decisions and remaining limitations in the report.
