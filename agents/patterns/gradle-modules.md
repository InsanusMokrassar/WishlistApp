# Gradle modules and source sets

## Modules Structure

### Root

In the root there are three folders:

* `features` - multiplatform feature modules
* `server` - JVM-only server module. Launches whole app, contains files related to the entrypoint - sample config, `Dockerfile` for building server app image, etc.
* `client` - different clients

#### `features`

Each business domain owns its identifiers, models, operations and storage contracts in its full-stack feature. Place primitives shared across domains in the cross-feature common module and presentation-only features under the UI modules. The Gradle settings give the current module inventory.

##### `features/ui`

Contains UI-only feature modules. Each module under `features/ui/` implements a complete user scenario — a self-contained
screen or flow that users interact with directly. The screen implements the MVVM pattern (`ViewConfig`, `ViewModel`, `View`, and a `Model` for domain operations). A screen that uses an existing server capability consumes its typed client feature through its Model. Each module targets all three client platforms (`commonMain`, `jsMain`, `jvmMain`, `androidMain`)
in a single Gradle module.

Use `features/ui/` when a feature does not require new server routes and its purpose is entirely presentational or navigational.

Each full-stack feature is split into three submodules; UI-only features remain single client-side modules:

* `common` - common things related to feature. Most part of logic must be placed here as soon as it is possible
* `server` - server realizations and bindings for feature to bring it up on the server
* `client` - clients-related things. For example, ktor client bindings

`common` and `client` modules contains next targets sources:

* `commonMain` must be used to contain as much logic as possible.
* `jvmMain` contains JVM-specific implementations. Server-side Exposed storage belongs in the owning server module's JVM source set.
* `androidMain` must contains android-specific realizations of actual functions and android-only logic. For example, calls of some intents or permissions
* `jsMain` must contains js-specific realizations of actual functions and js-only logic. For example, bindings to browser or document

`server` module contains `commonMain` and `jvmMain` targets.

Define each server Ktor route configurator in its owning `server/src/jvmMain/kotlin` source set under `configurators`, and register its routing element from the JVM plugin. The common module owns the shared request types. Follow the [shared API endpoint rules](../roles/api-endpoints.md) for all path definitions. Client `HttpClient` configuration can be shared across the supported client targets.

## Gradle Module Names

The root project is named `wishlist` in `settings.gradle`. Submodules use dotted paths. For example,
`features/common/common/` have name in gradle `:wishlist.features.common.common`

In `settings.gradle`, includes use the colon-path form (e.g. `:features:common:common`), which gets transformed to the dotted name automatically.

## Gradle Templates System

The `gradle/templates/` directory contains reusable `.gradle` scripts. The `extensions.gradle` file at the root loads every template file path onto `project.ext` (key = filename without `.gradle` extension). Submodules reference them as `apply from: "$templateName"`.

### Key Templates

| Template | What it does |
|---|---|
| `defaultProject` | Base: stdlib, test deps, Java 17, `-Xcontext-parameters` compiler flag |
| `defaultProjectWithSerialization` | Applies `defaultProject` + adds `kotlinx-serialization-json` |
| `enableMPPJvm` | Adds JVM target (Java 17) |
| `enableMPPJs` | Adds JS/IR target (browser + Node) |
| `enableMPPAndroid` | Adds Android target + `defaultAndroidSettings` |
| `addCompose` | Adds `compose.runtime` to commonMain |
| `addComposeForJs` | Adds `compose.web.core` to jsMain |
| `addComposeForDesktop` | Adds `compose.desktop.currentOs` to jvmMain |
| `addComposeForAndroid` | Adds `compose.uiTest` to androidUnitTest |
| `mppJvmJs` | `defaultProjectWithSerialization` + JVM + JS |
| `mppJvmJsAndroid` | `defaultProjectWithSerialization` + JVM + JS + Android |
| `mppJvmJsAndroidWithCompose` | All 3 targets + Compose for all platforms |
| `mppJvmJsWithCompose` | JVM + JS + Compose for desktop and web |
| `mppJavaProject` | `defaultProject` + JVM only (server modules use this) |

### Choosing the Right Template

- **Feature `common/` module** (shared models, no UI): `mppJvmJsAndroid` (add `com.android.library` plugin)
- **Feature `server/` module** (JVM only, Ktor routes, Exposed tables): `mppJavaProject`
- **Feature `client/` module** (shared UI, Compose): `mppJvmJsAndroidWithCompose` (add `com.android.library` + compose plugins)
- **UI-only feature** (views, viewmodels, Compose): `mppJvmJsAndroidWithCompose` (add `com.android.library` + compose plugins)

See the [dependency direction](../ARCHITECTURE.md#dependency-graph-between-modules) and [feature registration steps](full-stack-feature.md#feature-adding-rules). Check the actual [template scripts](../../gradle/templates/) and [scaffolds](../../.templates/) when selecting a module template.
