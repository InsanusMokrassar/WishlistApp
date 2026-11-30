# Pattern: Per-Client Local Storage + Stored-URL HttpClient Plumbing

The [auth client](../../features/auth/client/) contains the reference `ServerUrlStorage` and `DefaultUrlHttpClientConfigurator`.

## Single-platform local storage interface (e.g. `ServerUrlStorage`)

For UI features that need very small, per-client persistent state (like a saved server URL), use this pattern:

- Declare a `suspend`-based interface in `commonMain`:
  ```kotlin
  interface ServerUrlStorage {
      suspend fun getServerUrl(): String?
      suspend fun saveServerUrl(url: String?)
  }
  ```
  All accessor methods are `suspend` — the caller is always inside a coroutine (ViewModel scope, request pipeline, etc.) so there's no reason to expose blocking IO.
- Provide one implementation per platform under `jsMain` / `jvmMain` / `androidMain`:
  - JS: `kotlinx.browser.localStorage`.
  - JVM (Desktop): `java.util.prefs.Preferences.userRoot().node(...)`.
  - Android: `Context.getSharedPreferences(...)` — pull `Context` from Koin (already registered by `ClientAndroidPlugin`).
- Each implementation MUST guard its mutable backing store with a `dev.inmo.micro_utils.coroutines.SmartRWLocker`, using `withReadAcquire { }` for reads and `withWriteLock { }` for writes. This keeps concurrent suspending readers from stepping on a writer (e.g. a HTTP request reading the saved URL while the user clicks "Save").
  ```kotlin
  private val locker = SmartRWLocker()
  override suspend fun getServerUrl(): String? = locker.withReadAcquire { /* read */ }
  override suspend fun saveServerUrl(url: String?) {
      locker.withWriteLock { /* write */ }
  }
  ```
- Register the platform impl as `single<ServerUrlStorage>` inside `features/auth/client`'s platform-specific `JSPlugin` / `JVMPlugin` / `AndroidPlugin`.
- The common `Model` consumes the interface; the common `Plugin` does NOT register it (no expect/actual indirection needed).
- The `ViewModel` cannot read the initial value synchronously in its constructor — `init { scope.launchLoggingDropExceptions { ...read storage... } }` is the canonical pattern; the input field starts empty for ~one frame, then populates.

## Server address by platform

The auth client owns `ServerUrlStorage` across platforms. Web uses local storage
with `window.location.origin` as the default. Desktop uses Preferences and Android
uses SharedPreferences. Their [server URL editor](../../features/ui/serverUrl/README.md)
prefills the saved address asynchronously and delegates navigation back to the
app when saving. The native top bar can open the editor again. The
[auth widget](auth-ui.md) uses the current address through the shared client.

## `DefaultUrlHttpClientConfigurator` driven by stored URL

`features/common/client` builds the shared `HttpClient` using the registered `HttpClientConfigurator` instances. The auth client registers [DefaultUrlHttpClientConfigurator](../../features/auth/client/src/commonMain/kotlin/configurators/DefaultUrlHttpClientConfigurator.kt). Its suspend `onRequest` callback reads the current address through `ServerUrlStorage` and supplies a scheme when it is absent. The callback applies the shared `apiPathPart` as the leading path segment when prefixing is enabled and the stored URL does not already have it. It then combines the base and request paths and queries. Use the existing explicit opt-out for requests that must keep their own full URL.

Verify stored-address changes on the next request, paths below the configured server base, and requests that opt out through `skipDefaultServerUrl`. See [route registration](server-routes.md) for the corresponding server mount.
