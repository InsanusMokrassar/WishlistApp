# Pattern: Adding Server Routes

Follow the [feature boundaries](full-stack-feature.md#access--layering-rule-full-stack-feature) and [server startup flow](server-runtime.md#startup-flow).

Implement every API route configurator as `APIApplicationRoutingConfigurator.Element`. Feature plugins register these elements in Koin with `singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element>`. The shared `APIApplicationRoutingConfigurator` mounts them under `/api`. The default client URL configurator applies that prefix to feature paths. Check the configured deployment URL and apply each prefix once. Name both the client and the server route in an integration check.

```kotlin
// In the feature server's configurators package
class EntryRoutingConfigurator(private val feature: EntryFeature) : APIApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        get(EntryConstants.readPath) {
            call.respondText(feature.getEntryText())
        }
    }
}

// In the server plugin's setupDI
singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element> {
    EntryRoutingConfigurator(get())
}
```

`EntryConstants.readPath` is defined in the common module and consumed by the Ktor client. For parameterized routes, the same owner defines the segment and parameter names. For account operations, resolve the authenticated user in the configurator and pass it to the server feature. Keep HTTP decoding, content limits, serialization and response mapping at the transport boundary.

## Server Configurator Extension Points

Place route implementations in the owning server module's `configurators` package. Use `server/src/commonMain/kotlin` for portable Ktor handlers and `server/src/jvmMain/kotlin` when the handler requires JVM APIs. Register each element in the plugin loaded by the launcher, directly or through its shared delegate. Follow the [shared API endpoint rules](../roles/api-endpoints.md) and keep wire models in the common module.

Each configurator type has its own `Element` fun interface:

| Configurator | Element interface | What it configures |
|---|---|---|
| `ApplicationRoutingConfigurator` | `Route.() -> Unit` | Site-root HTTP routes and the API mount |
| `APIApplicationRoutingConfigurator` | `Route.() -> Unit` | Feature routes under `/api` |
| `ApplicationAuthenticationConfigurator` | `AuthenticationConfig.() -> Unit` | Auth providers |
| `ApplicationSessionsConfigurator` | (from microutils) | Session types |
| `StatusPagesConfigurator` | (from microutils) | Error handlers |
| `ApplicationCachingHeadersConfigurator` | (from microutils) | Cache headers |

Register configurator elements with `singleWithRandomQualifier<ConfiguratorType.Element>` in `setupDI`. Discuss any exceptional binding by concrete type with the operator before introducing it.

## Site-root routing

Implement every site-root route configurator as `ApplicationRoutingConfigurator.Element` and register it with `singleWithRandomQualifier<ApplicationRoutingConfigurator.Element>`. The common JVM plugin registers `APIApplicationRoutingConfigurator` in this collection and registers `ApplicationRoutingConfigurator` as a `KtorApplicationConfigurator`. The standard configurator installs all site-root elements, including the API mount.

Use Ktor's `staticFiles` and `staticResources` for directory mounts. Use a literal `GET` route to serve a single asset from its configured file or bundled resource. Select the source independently of request parameters. [Ktor static content](https://ktor.io/docs/server-static-content.html)

## Roles requirements handling

Register a role requirement from the `setupDI` of the feature that owns the gated functionality, using `singleRequirement`:

```kotlin
// features/email/server Plugin.setupDI — email owns its own gate
singleRequirement {
    FeatureRolesRegistry.Requirement(EmailConstants.sendTestFunctionalityId, SuperAdminRole)
}
```

Use `FeatureRolesRegistry` through the `requireRole` route guard, which resolves the required role and answers `403`/`null` when the caller lacks it:

```kotlin
// inside a Ktor routing handler; registry + rolesRepo injected into the configurator
val callerId = requireRole(EmailConstants.sendTestFunctionalityId, registry, rolesRepo) ?: return@post
```
