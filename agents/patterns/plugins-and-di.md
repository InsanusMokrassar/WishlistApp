# Startup plugins and dependency injection

## Plugin System

The entire application (both client and server) is initialized via `StartLauncherPlugin` from `dev.inmo:micro_utils.startup.launcher`. Each plugin implements `StartPlugin` with two lifecycle phases:

1. **`Module.setupDI(config: JsonObject)`** — registers dependencies into the Koin DI module.
2. **`suspend startPlugin(koin: Koin)`** — async startup using the built DI container.

## Feature configuration bindings

Give each configurable feature an owned section of the application configuration and a serializable model for that section. Select the section by its key in plugin registration and apply its documented behavior when absent. An optional section can leave the configuration and dependent service bindings absent and emit a safe status message.

Register a typed configuration singleton. Decode the selected section when the binding is first resolved, using the application's DI-provided `Json` and the model's serializer. Use eager validation when the startup contract requires it. Resolve the typed binding from consumers. Let the serializer own field decoding and default values. Keep constraints and relationships in the typed model or its validator. Document compatibility when changing section keys, wire forms or decoder policies.

Include a valid example for new settings supplied through the server configuration file. If the feature has a server `JVMPlugin`, include its fully qualified object name in the sample's `plugins` array. [Server configuration sample rules](server-runtime.md#server-configuration-model)

Handle invalid input at the configuration binding boundary. Throw a fresh exception with a safe configuration diagnostic that identifies the section and gives corrective guidance. Keep raw input and the decoder's cause chain out of diagnostics and preserve separate errors for missing DI dependencies.

Exercise valid, absent and malformed sections through the actual registration and resolution path. Verify singleton reuse, the application decoder's behavior, the failure point and the resulting logs or exceptions.

## Client Architecture (Web / Desktop / Android)

### Three Client Targets

The `client/` module is a KMP library targeting JS, JVM, and Android. Each target has its own entry point and platform plugin, but they all share `ClientPlugin` which initializes navigation.

| Target | Entry point | Platform plugin | Renders into |
|---|---|---|---|
| JS (Web) | `client/src/jsMain/kotlin/Main.kt` | `ClientJSPlugin` | `<div id="content">` via `renderComposable` |
| JVM (Desktop) | `client/src/jvmMain/kotlin/Main.kt` | `ClientJVMPlugin` | `Window` via Compose Desktop `application` |
| Android | `client/android/.../MainActivity.kt` | `ClientAndroidPlugin` | `setContent {}` via Jetpack Compose |

### Client Startup Flow (JS example)

```
Main.kt (JS)
  └─ window.addEventListener("load") → coroutine
       └─ StartLauncherPlugin.start(Config(listOf(
            ClientJSPlugin,                          // platform-specific client
            features.common.common.JSPlugin,         // Json, CoroutineScope
            features.common.client.JSPlugin,         // base navigation factories
            features.ui.scaffold.JSPlugin,           // Scaffold view factory
          )))
            └─ setupDI for each → builds Koin container
            └─ startPlugin for each:
                 └─ ClientPlugin.startPlugin(koin)
                      └─ initNavigation<ViewConfig>(EmptyConfig(), ...)
                      └─ InjectNavigationChain → InjectNavigationNode(mainScaffoldConfig)
                 └─ ClientJSPlugin.startPlugin(koin)
                      └─ renderComposable("content") { currentDrawingBlock }
```

### Plugin Chain Order (all platforms)

Register the client plugin in every entry point that supports the feature. For example, the [server URL editor](../../features/ui/serverUrl/README.md) contributes Desktop and Android plugins. The following lists illustrate the three platform hosts.

**JS** — `client/src/jsMain/kotlin/Main.kt`:
```kotlin
Config(listOf(
    ClientJSPlugin,
    dev.inmo.wishlist.features.common.common.JSPlugin,
    dev.inmo.wishlist.features.common.client.JSPlugin,
    dev.inmo.wishlist.features.sample.client.JSPlugin,
    dev.inmo.wishlist.features.auth.client.JSPlugin,

    dev.inmo.wishlist.features.ui.sample.JSPlugin,
    dev.inmo.wishlist.features.ui.auth.JSPlugin,
    // ADD NEW UI FEATURE JS PLUGINS HERE
))
```

**JVM** — `client/src/jvmMain/kotlin/Main.kt`:
```kotlin
Config(listOf(
    ClientJVMPlugin(appJob),
    dev.inmo.wishlist.features.common.common.JVMPlugin,
    dev.inmo.wishlist.features.common.client.JVMPlugin,
    dev.inmo.wishlist.features.sample.client.JVMPlugin,
    dev.inmo.wishlist.features.auth.client.JVMPlugin,

    dev.inmo.wishlist.features.ui.sample.JVMPlugin,
    dev.inmo.wishlist.features.ui.auth.JVMPlugin,
    // ADD NEW UI FEATURE JVM PLUGINS HERE
))
```

**Android** — `client/android/src/main/kotlin/MainActivity.kt`:
```kotlin
Config(listOf(
    clientAndroidPlugin,
    dev.inmo.wishlist.features.common.common.AndroidPlugin,
    dev.inmo.wishlist.features.common.client.AndroidPlugin,
    dev.inmo.wishlist.features.sample.client.AndroidPlugin,
    dev.inmo.wishlist.features.auth.client.AndroidPlugin,

    dev.inmo.wishlist.features.ui.sample.AndroidPlugin,
    dev.inmo.wishlist.features.ui.auth.AndroidPlugin,
    // ADD NEW UI FEATURE ANDROID PLUGINS HERE
))
```

## Plugin Composition Pattern

A platform plugin delegates to the more shared plugin in the same feature.

```kotlin
// Pattern used in every platform plugin (JVM, JS, Android)
object JVMPlugin : StartPlugin {
    override fun Module.setupDI(config: JsonObject) {
        with(Plugin) {
            setupDI(config)
        }
        // ... platform-specific registrations
    }
    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
        Plugin.startPlugin(koin)
    }
}
```

### Plugin Registration

- **Server**: plugin FQCNs listed in `config.json` `"plugins"` array, loaded by reflection.
- Web and Desktop register plugins in their platform `Main.kt`. On Android, follow the application’s existing Activity and plugin registrations when adding an MVVM screen. [Client startup](#client-startup-flow-js-example)

## Plugins (`StartPlugin` inheritors) note

Keep new `setupDI` and `startPlugin` delegation within the same feature. Delegate only to a more shared plugin in that feature, such as `JVMPlugin` to the common `Plugin`. Register other features through the applicable launcher configuration or entry point.

## Koin Named Qualifiers

When a Koin `named("...")` qualifier is used more than once within a plugin (e.g. registering a dependency under a qualifier and resolving it elsewhere with `get(qualifier = ...)`), extract the qualifier into a single `private val` on the plugin object instead of repeating the inline `named("...")` literal. This keeps the qualifier string defined once and prevents drift between registration and resolution sites.

```kotlin
object Plugin : StartPlugin {
    private val myDependencyQualifier = named("myDependency")

    override fun Module.setupDI(config: JsonObject) {
        single(qualifier = myDependencyQualifier) {
            /* ... */
        }
        single {
            Consumer(dep = get(qualifier = myDependencyQualifier))
        }
    }
}
```

### Typed definition & accessor helpers

When a qualified dependency is registered in one plugin and resolved at other call sites, do not repeat raw `single<T>(qualifier = ...)` / `get<T>(qualifier = ...)` calls. Instead, define typed helpers in a dedicated file (one per logical dependency) so the qualifier, the type, and the resolution rule are declared exactly once:

- one `Module.singleXxx(...)` registration extension wrapping `single(qualifier, createdAtStart, definition)`;
- typed read accessors `Koin.xxx` and `Scope.xxx` wrapping `get(qualifier = ...)` — `Scope` accessor lets other `single { }`/`factory { }` blocks resolve the dependency without naming the qualifier.

Visibility mirrors the dependency's public surface: expose the read-only/public type with public helpers; keep any mutable backing dependency `private`/`internal` (private qualifier + `internal` helpers and accessors).

```kotlin
// MyThing.kt — declares qualifier, registration helper, and accessors once
val myThingQualifier: StringQualifier = named("myThing")

internal fun Module.singleMyThing(
    createdAtStart: Boolean = false,
    definition: Definition<MyThing>,
): KoinDefinition<MyThing> = single(
    myThingQualifier,
    createdAtStart,
    definition,
)

val Koin.myThing: MyThing
    get() = get(qualifier = myThingQualifier)

val Scope.myThing: MyThing
    get() = get(qualifier = myThingQualifier)
```

```kotlin
// Plugin.kt — registration and resolution stay free of raw qualifier/type literals
override fun Module.setupDI(config: JsonObject) {
    singleMyThing {
        MyThing(/* ... */)
    }
    single {
        Consumer(dep = myThing) // Scope.myThing accessor
    }
}
```

For a dependency with a public read-only view backed by a private mutable instance, declare two pairs of helpers in the same file: public `singleXxx` + `Koin.xxx`/`Scope.xxx` for the read-only type, and `internal` `singleSecretXxxMutable` + `internal` `Koin.secretXxxMutable`/`Scope.secretXxxMutable` (with a `private` qualifier) for the mutable backing instance.
