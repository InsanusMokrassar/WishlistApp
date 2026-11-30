# MVVM client scenarios

The [sample scenario](../../features/ui/sample/) shows how a screen consumes a full-stack feature. The [wishlist scenario](../../features/ui/wishlist/) shows an integrated list and edit flow.

## UI Scenario Adding Rules

1. **Scaffold a UI scenario** by running `./generate_scenario.sh` from the repository root. A standalone presentation or navigation flow stays in one `features/ui/` module, as does a scenario consuming an existing feature. If work adds a domain capability, scaffold its owning domain modules with `./generate_feature.sh`.
It will prompt for two inputs:
   - **Module name** — starts with a lowercase letter (e.g. `myScreen`); becomes the directory name under `features/ui/`
   - **MVVM title** — starts with a capital letter (e.g. `MyScreen`); used as the class name prefix for `ViewModel`, `ViewConfig`, `View`, etc.

   This creates `features/ui/MODULE_NAME/` with `build.gradle` and stub Kotlin sources for `commonMain`, `jvmMain`, `jsMain`, and `androidMain`.

2. **Register the module in `settings.gradle`** — add to the `includes` array:
   ```groovy
   ":features:ui:MODULE_NAME",
   ```

3. **Add dependency in `client/build.gradle`** (commonMain only — Android gets it transitively through `client`):
   ```groovy
   api project(":wishlist.features.ui.MODULE_NAME")
   ```

4. **Register client plugins** — add the platform-specific plugin object to each supported client entry point:
   - `client/src/jsMain/kotlin/Main.kt` → `dev.inmo.wishlist.features.ui.MODULE_NAME.JSPlugin`
   - `client/src/jvmMain/kotlin/Main.kt` → `dev.inmo.wishlist.features.ui.MODULE_NAME.JVMPlugin`
   - `client/android/src/main/kotlin/MainActivity.kt` → `dev.inmo.wishlist.features.ui.MODULE_NAME.AndroidPlugin`

## Navigation / MVVM (Client)

The client uses the existing MVVM navigation stack. Views render observable ViewModel state and forward user actions. The ViewModel owns presentation decisions and calls its Model. Register each screen through its view configuration on the existing platform host. On Android, the Activity hosts navigation and lifecycle. Keep fixture entry points separate from product navigation.

| Type | Role |
|---|---|
| `ViewConfig` | Interface — serializable screen identifier. Lives in `features/common/client/src/commonMain/kotlin/models/ViewConfig.kt`. Every screen defines a `@Serializable class` implementing this. |
| `NavigationChain<ViewConfig>` | Navigation stack managed by the library |
| `NavigationNode<C, ViewConfig>` | One screen instance in the chain |
| `ViewModel<C>` | Business logic layer; extends `dev.inmo.navigation.mvvm.ViewModel<ViewConfig>`, exposes `StateFlow`s |
| `ComposeView<C, ViewConfig, VM>` | Compose UI per platform; extends `dev.inmo.navigation.mvvm.compose.ComposeView`, observes ViewModel |
| `SampleModel` | Interface for data access / business rules; injected into ViewModel |

Implement each screen as a View, ViewModel and Model within the existing navigation host. Keep screen state and actions in the owning scenario. Verify normal startup and recreation through the registered entry point.

## Model

- Declared as an **interface** in `commonMain`.
- Its purpose is to **talk to the outside world**: HTTP client requests, database queries, WebSocket streams, device APIs, or any other external I/O. It must not hold UI state or contain presentation logic.
- Its concrete implementation is a public class in a separate `Default<InterfaceName>.kt` file, named by prefixing the interface with `Default` (for example, `DefaultMyModel`). Anonymous Model implementations are forbidden.
- Every outside-world dependency used by the implementation is accepted through the primary constructor as a `private val`. The class must not resolve dependencies from Koin or another service locator:
  ```kotlin
  class DefaultMyModel(
      private val feature: MyFeature,
      private val storage: MyStorage,
  ) : MyModel {
      // Calls of feature and storage
  }
  ```
- `Plugin.kt` remains the composition root and binds the Default class to its interface as a Koin `single`, using named constructor arguments:
  ```kotlin
  single<MyModel> {
      DefaultMyModel(
          feature = get(),
          storage = get(),
      )
  }
  ```
- The interface must expose:
  - **Global outside-world state** as `val ...: StateFlow<T>`. The implementation backs it with a `MutableRedeliverStateFlow`:
    ```kotlin
    interface MyModel {
        val items: StateFlow<List<Item>>
    }
    class DefaultMyModel : MyModel {
        private val _items = MutableRedeliverStateFlow<List<Item>>(emptyList())
        override val items: StateFlow<List<Item>> = _items
    }
    ```
  - **Parameterized outside-world state** (state that depends on an argument) as a plain `fun` returning `Flow<T>`:
    ```kotlin
    fun itemById(id: Long): Flow<Item?> // nullability is optional and depend on each case separately
    ```
  - **Mutations** (any action that changes outside-world state) as `suspend fun`:
    ```kotlin
    suspend fun addItem(item: Item)
    suspend fun deleteItem(id: Long)
    ```

## Interactor

- Declared as an **interface** in the feature's `commonMain`, named `<FeatureName>ViewInteractor`, placed next to the `ViewModel` (e.g. `features/ui/myScreen/src/commonMain/kotlin/ui/MyScreenViewInteractor.kt`).
- Its purpose is to expose a **side-effecting capability** that the ViewModel needs but cannot own itself: things that depend on the surrounding application or platform (navigation between features, opening other screens, triggering app-level dialogs, switching themes, etc.). Unlike `Model`, it does not represent outside-world data — it represents outside-world *behavior* that the ViewModel delegates to.
- The ViewModel takes the interactor as a constructor parameter named `interactor` and resolves it from Koin in the factory with a plain `get()`:
  ```kotlin
  class MyViewModel(
      private val node: NavigationNode<MyViewConfig, ViewConfig>,
      private val model: MyModel,
      private val interactor: MyViewInteractor
  ) : ViewModel<ViewConfig>(node)

  // in the feature's common Plugin.kt:
  factory { MyViewModel(it.get(), get(), get()) }
  ```
- The feature's `Plugin.kt` does **not** register an implementation. The interface is published from the feature and bound somewhere the feature itself cannot see (it would create a cyclic dependency).
- **Implementations live in the top-level `client/` module by default**, registered as `single<MyViewInteractor> { ... }` inside `ClientPlugin` (`client/src/commonMain/kotlin/ClientPlugin.kt`). Prefer `commonMain` so all three platforms share one implementation. Drop into a platform-specific source set (`client/src/jsMain`, `client/src/jvmMain`, `client/src/androidMain`) only when the interactor's body genuinely requires it (e.g. it needs `Context`, `window`, or a JVM-only API).

### Intra-feature navigation interactors (multi-screen feature)

When all navigation is within a single feature's own chain (push a sibling screen, pop back), the interactor implementation needs no injected dependencies — only the `node` parameter passed at call time. Register a stateless anonymous object in `ClientPlugin`.

The example below is a generic two-screen feature: a list screen (`ItemsListView`) that opens a detail (`ItemView`) or pushes a create/edit form (`ItemEditView`), and the edit screen that pops back. Replace `Item`/`ItemId` and the `Xxx*ViewConfig` names with your feature's own types.

```kotlin
// client/src/commonMain/kotlin/ClientPlugin.kt — setupDI:
single<ItemsListViewInteractor> {
    object : ItemsListViewInteractor {
        override suspend fun onItemSelected(
            node: NavigationNode<ItemsListViewConfig, ViewConfig>,
            itemId: ItemId
        ) {
            node.chain.push(ItemViewConfig(itemId))
        }
        override suspend fun onCreateItem(
            node: NavigationNode<ItemsListViewConfig, ViewConfig>
        ) {
            node.chain.push(ItemEditViewConfig(null))
        }
    }
}

single<ItemEditViewInteractor> {
    object : ItemEditViewInteractor {
        override suspend fun onNavigateBack(node: NavigationNode<ItemEditViewConfig, ViewConfig>) {
            node.chain.pop()
        }
        override suspend fun onSaved(node: NavigationNode<ItemEditViewConfig, ViewConfig>) {
            node.chain.pop()
        }
    }
}
```

Key rules:

- Each screen in a multi-screen feature gets its own `XxxViewInteractor` interface — one interactor per ViewModel, not one per feature.
- Method names describe the **user intent** (`onItemSelected`, `onCreateItem`, `onNavigateBack`, `onSaved`), not the widget action.
- The `node` parameter is always the **current screen's node** (`NavigationNode<ThisViewConfig, ViewConfig>`). Push new screens onto `node.chain`; pop via `node.chain.pop()`.
- For simple push/pop navigation, no Koin `get()` calls are needed inside the `single { }` block — the anonymous object body is stateless.
- Use stateful interactors for application-level coordination that owns navigation or lifecycle state. The [auth widget](auth-ui.md) uses its top-bar child chain, credential-backed state and app-level session callbacks.

## ViewModel

- Extends `ViewModel<ViewConfig>` from `dev.inmo.navigation.mvvm`.
- Constructor receives `NavigationNode<MyViewConfig, ViewConfig>` (passed as a Koin factory parameter), the `Model` singleton, and the `Interactor` singleton.
- Must contain **all UI state** — every state is declared as a private/public pair:
  ```kotlin
  private val _itemsState = MutableRedeliverStateFlow<List<Item>>(emptyList())
  val itemsState = _itemsState.asStateFlow()

  private val _loadingState = MutableRedeliverStateFlow(false)
  val loadingState = _loadingState.asStateFlow()
  ```
- Must contain **all MVVM logic**: reacting to user events, calling `Model` methods, updating state flows, and triggering navigation.
- **Refresh-on-resume rule:** any data that can become stale while the user is away on another screen (pushed a child screen, opened an edit/create form, etc.) MUST be (re)loaded from a `node.onResumeFlow` subscription, NOT only in `init`. Combine `flowOf(Unit)` with `node.onResumeFlow` so the load runs on first show and on every resume:
  ```kotlin
  init {
      merge(flowOf(Unit), node.onResumeFlow).subscribeLoggingDropExceptions(scope) {
          _loadingState.value = true
          try {
              _itemsState.value = model.getItems()
          } finally {
              _loadingState.value = false
          }
      }
  }
  ```
  Data that never changes behind the screen's back (one-time configuration or static reference data) may stay in a plain `init { scope.launchLoggingDropExceptions { ... } }`.
- The `View` must be as dumb as possible — it only observes state and forwards user actions to the ViewModel.
- **User interaction handlers** are named by their meaning (what the user intends), not by the UI action that triggered them:
  ```kotlin
  fun onSubmitForm(data: FormData)   // good — describes intent
  fun onButtonClick()                // bad  — describes widget action
  ```
- Each interaction handler launches work via `scope.launchLoggingDropExceptions`:
  ```kotlin
  fun onSubmitForm(data: FormData) {
      scope.launchLoggingDropExceptions {
          // all logic for this interaction
      }
  }
  ```
- For long-running interactions (server requests, heavy computations) the ViewModel **must** use a `loadingState` and the View must reflect it:
  ```kotlin
  fun onSubmitForm(data: FormData) {
      scope.launchLoggingDropExceptions {
          _loadingState.value = true
          try {
              model.submitForm(data)
          } finally {
              _loadingState.value = false
          }
      }
  }
  ```
- Registered in `Plugin.kt` as a Koin `factory` (not `single`) so each navigation node gets its own instance.

## ViewConfig

- A `@Serializable class` implementing `ViewConfig` (interface lives in `features/common/client/src/commonMain/kotlin/models/ViewConfig.kt`).
- Carries only the data needed to identify and initialize the screen (navigation parameters).

## View (platform-specific)

- One `class` per platform (`jsMain`, `jvmMain`, `androidMain`), each extending `ComposeView<MyViewConfig, ViewConfig, MyViewModel>`.
- The ViewModel is always injected lazily:
  ```kotlin
  override val viewModel: MyViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
      parametersOf(this@MyView)
  }
  ```
- `onDraw()` is a `@Composable` override. Use platform-specific Compose APIs:

  | Platform | Text API | String translation |
  |---|---|---|
  | JS | `org.jetbrains.compose.web.dom.Text` | `str.translation()` |
  | JVM | `androidx.compose.material.Text` | `str.translation()` |
  | Android | `androidx.compose.material3.Text` | `str.translation(LocalResources.current)` |

## Koin Registration Checklist (per UI feature)

**1. Polymorphic serializer** — in common `Plugin.kt`:

```kotlin
singleWithRandomQualifier {
    SerializersModule {
        polymorphic(Any::class, MyViewConfig::class, MyViewConfig.serializer())
        polymorphic(ViewConfig::class, MyViewConfig::class, MyViewConfig.serializer())
    }
}
```

**2. ViewModel factory** — in common `Plugin.kt`:

```kotlin
factory { MyViewModel(it.get(), get(), get()) }
```

`it.get()` resolves the `NavigationNode` passed as a parameter; the first `get()` resolves the Model; the second `get()` resolves the Interactor.

**3. Model singleton** — in common `Plugin.kt`:

```kotlin
single<MyModel> {
    DefaultMyModel(feature = get())
}
```

**4. Interactor singleton** — NOT in the feature's `Plugin.kt`; bound in the top-level `client/` module's `ClientPlugin` (commonMain by default; platform-specific source set only when the implementation requires platform APIs) — see the Interactor section above.

**5. NavigationNodeFactory** — in each platform plugin (`JSPlugin.kt`, `JVMPlugin.kt`, `AndroidPlugin.kt`), which also delegates to the common `Plugin`:

```kotlin
singleWithRandomQualifier<NavigationNodeFactory<ViewConfig>> {
    NavigationNodeFactory.Typed<MyViewConfig, ViewConfig> { chain, config ->
        MyView(chain, config)
    }
}
```

**6. ComposeView** — no DI registration needed. Instantiated by the factory; injects the ViewModel lazily (see View section above).

## Localized Strings

Define user-facing text in the feature's Strings object using
`dev.inmo.micro_utils.strings.buildStringResource`. Supply an English default
and keep supported translations in the same resource declaration. Follow the
[WishlistStrings examples](../../features/ui/wishlist/src/commonMain/kotlin/WishlistStrings.kt).

Access in Compose: `MyStrings.title.translation()` (JS/JVM) or `MyStrings.title.translation(LocalResources.current)` (Android).

## Connecting a UI Scenario to a Full-Stack Feature

A UI scenario consumes a full-stack feature through its `Model` interface. The ViewModel never imports the feature client interface directly — the Model wraps it. This is exactly what `features/ui/sample/` does with `features/sample/client`.

**Step 1 — Add the client module as a dependency** in the UI feature's `build.gradle`:

```groovy
api project(":wishlist.features.FEATURE_NAME.client")
```

**Step 2 — Declare the Model interface** to expose only what the scenario needs (not the full feature surface):

```kotlin
// SampleModel.kt
interface SampleModel {
    suspend fun getSampleText(): String
    fun serverStatusFlow(): Flow<String?>
}
```

**Step 3 — Create `DefaultSampleModel.kt`** with constructor-injected dependencies and bind the class in `Plugin.kt`:

```kotlin
// DefaultSampleModel.kt
class DefaultSampleModel(
    private val feature: SampleFeature,
    private val echoFeature: EchoFeature,
) : SampleModel {
    override suspend fun getSampleText(): String = feature.getSampleText()
    override fun serverStatusFlow(): Flow<String?> = flow {
        while (true) {
            val result = runCatchingLogging { echoFeature.getEcho() }
            emit(result.getOrNull())
            delay(1.seconds)
        }
    }
}

// Plugin.kt
single<SampleModel> {
    DefaultSampleModel(
        feature = get(),
        echoFeature = get(),
    )
}
```

> **Note** in case of need you may create some `utils` `expect`ed kotlin functions in module. For
> example, if you need to add function like `getSampleText` which will work differently on different platforms, you must:
>
> * Check or create `utils` package in scenario commonMain
> * Create common file (for `getSampleText` it will be `GetSampleText.kt`, take care about correct package in there)
> * Put there `expect` function - like `expect fun getSampleText(): String`
> * In each platform check or create `utils` package
> * Create there file with infix `PLATFORM_NAME`. For example, in jvm - `GetSampleText.jvm.kt`
> * Put there `actual` function - like `actual fun getSampleText(): String = "Sample text for JVM"`

**Step 4 — Use the Model in the ViewModel** — never inject the feature interface directly into the ViewModel:

```kotlin
class SampleViewModel(
    private val node: NavigationNode<SampleViewConfig, ViewConfig>,
    private val model: SampleModel
) : ViewModel<ViewConfig>(node) {
    private val _textState = MutableRedeliverStateFlow("Loading...")
    val textState = _textState.asStateFlow()

    init {
        scope.launchLoggingDropExceptions {
            val basePart = model.getSampleText()
            model.serverStatusFlow().collect { status ->
                _textState.value = "$basePart\n\n - Server status answer: $status"
            }
        }
    }
}
```

## Resilient wishlist reloads

[WishlistsListViewModel](../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistsListViewModel.kt)
guards the own-list request with session state and keeps public requests scoped
to an explicit owner. It logs an ordinary load failure inside the auth/resume
collector, so the next trigger can retry. Preserve cancellation and the load
generation checks that prevent stale private results from being published.
When changing this path, verify retry after a failed load, sign-out during a
load and the anonymous request guard. [Served Web gate](../VERIFICATION.md#served-web-browser-gate)

## Android edge-to-edge layout

Keep edge-to-edge backgrounds where the design calls for them. Place readable text and controls inside the safe area reported by Android. Check which parent already handles each edge. For standalone Compose content, `Modifier.safeDrawingPadding()` handles changing system bars and display cutouts. Inside a Material 3 `Scaffold`, apply its `innerPadding` to the content and consume it when passing insets to descendants. Account for each inset once. A fixed bar height or a change to `fillMaxSize()` cannot track the usable area across rotation or keyboard changes. [Compose window insets](https://developer.android.com/develop/ui/compose/system/insets-ui) · [Material 3 inset handling](https://developer.android.com/develop/ui/compose/system/material-insets)

## Compose Component and Style Reuse

Reuse Compose components that actually exist in the repository when their capabilities fit the task. Follow the [JS stylesheet rule](../CODE_STYLE.md#js-stylesheet-rule) and prefer typed stylesheet members over raw class-name strings when available. Shared UI components should accept presentation values or slots and remain independent of feature domain models. Apply the [Calm Studio rules](../CODE_STYLE.md#design-system-rule-web--calm-studio) to Web changes. Trace the screen to the shared component and its documented states during review.
