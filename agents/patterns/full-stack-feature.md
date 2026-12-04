# Implement a feature

A full-stack feature retains common, server and client modules. A server-only or client-only feature retains common and the implementations it needs. For an existing feature, inspect its registered implementations before adding new ones. Follow the [scenario scaffold](mvvm.md#ui-scenario-adding-rules) when adding a UI scenario to an existing feature.

## Feature adding rules

1. **Scaffold every new domain feature** by running `./generate_feature.sh` from the repository root and entering the feature name when prompted. This is the first implementation action regardless of which platforms consume the feature. Inspect all three generated modules. Keep `common` for platform-independent contracts, models, validation and logic. Remove unused generated files and any unused client or server module. For a mail feature, `common` owns the `Email` address abstraction and validation, and `server` owns SMTP configuration and delivery. A server-only feature can omit the generated client and the HTTP transport files. Apply the [shared feature constants and API endpoint rules](../roles/api-endpoints.md) to the generated `Constants.kt`.

2. **Register retained modules in `settings.gradle`**. Add `common` and every retained platform module to the `includes` array. A full-stack feature retains all three:
   ```groovy
   ":features:FEATURE_NAME:common",
   ":features:FEATURE_NAME:server",
   ":features:FEATURE_NAME:client",
   ```

3. **Add dependencies** to each actual consumer module:
   - `server/build.gradle` → `api project(":wishlist.features.FEATURE_NAME.server")`
   - `client/build.gradle` (commonMain) → `api project(":wishlist.features.FEATURE_NAME.client")`
   - The Android launcher consumes `:wishlist.client` and receives the shared client dependencies transitively. Add a launcher dependency only when the launcher itself owns the dependency.

4. **Register the server plugin if the feature has one**. Add its fully qualified object name to the `plugins` array in `server/sample.config.json`. [Server configuration rule](server-runtime.md#server-configuration-model)
   ```json
   "dev.inmo.wishlist.features.FEATURE_NAME.server.JVMPlugin"
   ```

5. **Register any retained client plugins** with their actual client entry points:
   - `client/src/jsMain/kotlin/Main.kt` → `dev.inmo.wishlist.features.FEATURE_NAME.client.JSPlugin`
   - `client/src/jvmMain/kotlin/Main.kt` → `dev.inmo.wishlist.features.FEATURE_NAME.client.JVMPlugin`
   - `client/android/src/main/kotlin/MainActivity.kt` → `dev.inmo.wishlist.features.FEATURE_NAME.client.AndroidPlugin`

## Access & Layering Rule (Full-Stack Feature)

A screen action follows View → ViewModel → Model → client Feature. The feature can finish with local logic, store a pending operation for synchronization, or call its Ktor implementation. A transport-only feature may delegate directly to Ktor.

For a remote call, follow Ktor client → registered JVM server configurator → server Feature. The server feature may finish locally or call one or more Repo interfaces. A repository can serve a cached result, perform local work or access persistent storage through its Exposed implementation. A deferred operation rejoins this chain when it is sent. The feature plugins bind interfaces to the implementations used by each entry point.

Choose the owning feature before splitting source sets. Shared types belong in that feature's `common/src/commonMain/kotlin`. Follow the [model, repository and service package layout](../roles/feature-layout.md#package-layout). Place Ktor and application configurators under `configurators`. Bind platform storage in its implementation module. Bind Exposed repositories and server-only caches on the server.

Use the [feature constants and endpoint rules](../roles/api-endpoints.md) for route paths and parameter names. Construct dynamic values with Ktor's URL and route APIs. Keep the shared API root with its existing owner so deployment prefixes apply once. [Server routing](server-routes.md)

### Kotlin model layout and feature retirement

Determine ownership from the responsibility and actual consumers of the type. A general scheduling, domain or presentation result stays with its owner when a repository calls the operation. Follow the [package layout](../roles/feature-layout.md#package-layout) for repository-only records.

Apply the [class file layout](../CODE_STYLE.md#class-file-layout), [model serialization rules](../CODE_STYLE.md#model-serialization) and [value-class property naming rule](../CODE_STYLE.md#value-class-property-naming) to domain, persistence, presentation and transport models.

Follow the [request model lifetime](../roles/feature-layout.md#request-model-lifetime) in Ktor senders and receivers. Feature contracts, helpers, callbacks, queues, storage and test fixtures exchange domain values or encoded data.

Follow the [closed-set rules](../CODE_STYLE.md#closed-sets). Preserve accepted names, unknown-input handling, observable ordering, JSON tokens, serializer identities and stored values when converting an existing model. Use explicit serialization or lookup where required to preserve those contracts.

After moving the last responsibility out of a feature, remove its Gradle modules, dependencies and startup registrations. Update DI bindings, launcher configuration and fixture commands. Point tests, navigation and operator documentation at the new owner. Record the surviving owner and affected architecture references for final documentation. If installed configurations refer to a historical class name, keep the compatible entry in the owning module and exercise both configuration versions.

### Exceptions & clarifications

Group operations that belong to one business domain in a cohesive `*Feature`. Separate contracts when responsibilities or caller context differ. A service that coordinates several repositories for a business operation implements that feature. Give a direct database gateway the `Repo` suffix. The repo owns its queries, row locks and atomic writes, including writes to several tables in a single transaction.

Declare operations as abstract when their implementation owns transactions, storage, or multi-step business decisions. Each concrete function body or property accessor declared directly inside a Kotlin interface is limited to ten lines, including repository, model and UI interfaces. Use it for a short convenience that delegates to an abstract member, or for a simple default. Put substantive behavior in the implementing class and preserve existing cancellation, failure and atomicity guarantees.

- A purely presentational view needs only the UI layers it uses. A screen's domain operations use its Model. Trace each remote operation through the client feature to the server configurator. An installed client's offline workflow can read or queue locally in the client feature and synchronize through the Ktor transport.
- Put an identical client and server `*Feature` contract in the feature's common module. When the contracts differ, declare the client and server interfaces in their respective modules. For an account-scoped call, the configurator obtains the authenticated `UserId` and passes it to the server feature. The server feature owns domain decisions and the repository call. The client sends the operation's documented input.
- Ktor Client Feature is HTTP-only — no storage, no caching, no business rules. Any client-side caching/logic lives in the layer that wraps it: the Client Feature service bound as the feature interface.
- The fully cached repository is the preferred default for CRUD repos — cache over Exposed, per [the repository pattern](crud-repo.md). A non-CRUD / key-value repository may bind its Exposed repo directly, with no cache layer.

## Common contract

Apply the [feature packages and request model rules](../roles/feature-layout.md) and [feature constants and API endpoint rules](../roles/api-endpoints.md). A feature can expose a relative path and one interface shared by both sides.

```kotlin
object EntryConstants {
    const val prefixPathPart = "entries"
    const val readPathPart = "getEntryText"
    const val readPath = "$prefixPathPart/$readPathPart"
}

interface EntryFeature {
    suspend fun getEntryText(): String
}
```

An account-scoped operation can have different client and server signatures. Client and server features take domain arguments. Inside the sending Ktor function, pack the arguments into the request model at the point of serialization. A negotiated encoding callback captures the domain arguments and uses the encoder supplied by Ktor. Inside the receiving handler, decode the model and extract the arguments for the feature, including any authenticated caller identity. Keep request instances local to these two functions. Put differing contracts in their respective modules and share wire declarations in the owning common module. Cross-domain primitives belong in shared common, while domain-specific identifiers stay with their owner.

## Server

Keep each routing element in the server module's `configurators` package and bind it to the feature. Follow the [source-set and registration rules](server-routes.md#server-configurator-extension-points). Use `*Repo` for the database gateway and let the feature implementation coordinate multiple repositories when the operation requires it.

A class under `configurators` installs routes using the shared path. It decodes the request, resolves any caller identity, invokes the typed server feature and translates its result into the existing HTTP response. A service implementing that feature handles the domain operation and requests a repository where storage is involved. The repository keeps its transaction boundaries, cache policy and Exposed queries. Follow the [repository layout](../roles/feature-layout.md#package-layout) for database implementations.

```kotlin
class EntryRoutingConfigurator(private val feature: EntryFeature) : APIApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        get(EntryConstants.readPath) {
            call.respondText(feature.getEntryText())
        }
    }
}
```

In the server plugin, bind the service to its feature interface and register the configurator with `singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element>`. `APIApplicationRoutingConfigurator` installs feature routes below `/api`. [Server routing](server-routes.md) · [Repository pattern](crud-repo.md)

## Client

A Ktor implementation handles HTTP for the same path and types. Bind it to its interface in the client plugin. If the feature owns an offline queue, credential lifecycle or cache, bind the client service to the interface and inject its Ktor transport and appropriate local repositories.

```kotlin
class KtorEntryFeature(private val http: HttpClient) : EntryFeature {
    override suspend fun getEntryText(): String =
        http.get(EntryConstants.readPath).bodyAsText()
}
```

A screen calls its ViewModel, which calls its Model. Inject the typed feature into the Model. Follow a registered user action on each affected client, including its local-first path where applicable. [MVVM pattern](mvvm.md) · [Ktor transport](#ktor-client-realization-rule)

## Ktor Client Realization Rule

`KtorXxxFeature` classes must **only** call HTTP endpoints and return the result. They must not implement any additional logic — no storage writes, no caching, no business rules. If client-side storage, caching, or business logic is required, wrap the Ktor transport realization in `CatalogFeatureService`, implement `CatalogFeature`, retain storage and logic in `CatalogFeatureService`, and delegate HTTP calls to the Ktor realization. Bind `CatalogFeatureService` as `CatalogFeature` in Koin, not the Ktor class directly.

## Feature Interface Return Model Rule

Any data returned from a `*Feature` interface method (client, server, or common variant) MUST be
covered by a model that belongs to that feature's own model set and is designed for that feature's
API surface — a "feature model". This also covers concrete `*Feature`-named service/capability
classes that play the same role as a formal interface (e.g. `CatalogFeatureService` implementing
`CatalogFeature`) — the rule is about the capability surface, not about `interface` vs `class`.

- **Exempt from the rule** (may be returned as-is, alone or inside collections/nullable wrappers):
  identifiers (inline value-class ids such as `UserId`, `FileId`), primitive types (`String`,
  `Boolean`, numbers, `Unit`), and non-project library types (streams, flows, etc.). Collections
  (`List`, `Map`) and `Flow`/`StateFlow` of allowed types are allowed.
- **Repo/persistence-layer models — the `New*`/`Registered*` CRUD entities from the CRUD Repository
  Pattern — MUST NOT be returned by `*Feature` methods, not even the feature's own.** A persistence
  model's field set evolves with storage needs; reusing it as an API return type silently widens the
  wire surface whenever a storage field is added, accidentally exposing persistence details through
  the public API.
- A feature model exposes exactly the fields the feature intends to expose, is `@Serializable`, and
  lives in the feature's `common` module so client and server share one wire format. Naming: either
  `<FeatureInterfaceName><Entity>` (e.g. `CatalogFeatureItem`), a purpose-named wire DTO (e.g.
  `CatalogState`, `AuthCredentials`), or a namespace-prefixed entity name when one
  feature module umbrellas several sibling `*Feature` interfaces around the same domain
  (e.g. `ManagementUser`/`ManagementItem`).
- Fields of a feature model may reference other features' identifiers and small value types
  (e.g. `UserId`, `Priority`, `Amount`), but must not embed another feature's persistence entity
  wholesale.
- A feature model deliberately keeping a sensitive field (e.g. an authenticated caller's own
  `email` on a "me"/self-record surface) MUST document why in its class KDoc, so a future auditor
  does not mistake deliberate exposure for accidental persistence leakage.
- A feature accepts domain parameters. An independently used domain command can have its own model and serialization for durable storage. Wire-only request models belong to the Ktor codecs. [Request model lifetime](../roles/feature-layout.md#request-model-lifetime)
- Conversions between the base (persistence) model and the feature model MUST be covered in
  **both directions**. Alongside the base→feature projection (`RegisteredItem.asCatalogFeatureItem()`),
  each feature model MUST provide the reverse converting function (`CatalogFeatureItem.asRegisteredItem(internalMetadata: Metadata)`);
  every base-model field that the feature model does not carry is passed as an explicit argument of
  the converting function, without default values,
  so reconstruction never silently invents or erases data.

WishlistApp's public `UsersFeatureUser` projection omits private email fields.
`asRegisteredUser(email, emailApproved)` requires the caller to supply the
authoritative values explicitly. Preserve both the public JSON shape and the
conversion when touching this boundary. [UsersFeatureUserTest](../../features/users/common/src/commonTest/kotlin/models/UsersFeatureUserTest.kt)

## Cross-cutting behavior in shared modules

For small cross-cutting behavior with existing shared owners, extend the
appropriate `features/common` modules and the existing plugins. The echo service
shows the split between [shared constants](../../features/common/common/src/commonMain/kotlin/echo/Constants.kt),
[client bindings](../../features/common/client/src/commonMain/kotlin/Plugin.kt)
and [server bindings](../../features/common/server/src/commonMain/kotlin/Plugin.kt).
These plugins already participate in startup. Use a separate feature module
when the operation has its own domain contract and consumers.
