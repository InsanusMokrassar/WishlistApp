# Project Architecture

## Overview

This is a **Kotlin Multiplatform (KMP)** full-stack wishlist application. The server runs on the JVM, and the client compiles to JavaScript (web), JVM (desktop), and Android. All three share common code via KMP source sets. The system is structured around a **plugin-based startup architecture** using the `dev.inmo:micro_utils.startup` library.

The Kotlin root package is `dev.inmo.wishlist`. Gradle project paths use the `wishlist` prefix.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin (Multiplatform) |
| Build system | Gradle (Groovy DSL) + TOML version catalog |
| Server framework | Ktor (Netty engine) |
| Database ORM | Exposed (JDBC) |
| Database | PostgreSQL |
| Web UI | Jetbrains Compose for Web (`compose.web.core`) |
| Desktop UI | Jetbrains Compose for Desktop |
| Android UI | Jetbrains Compose + Material 3 |
| Navigation | `dev.inmo:navigation.mvvm` |
| DI | Koin |
| Serialization | Kotlinx Serialization JSON |
| Logging | KSLog (multiplatform) + Logback (JVM) |
| Code generation | KSP (microutils generators: koin, sealed, classcasts) |
| JVM target | 17 |
| Docker base | Amazon Corretto 21 |

## Modules Structure

The `features/` tree contains domain modules and client scenarios under `features/ui/`. Each new feature retains its common module and any platform implementations the feature needs. The JVM `server/` application owns launcher configuration and packaging. The `client/` module supplies the Web, desktop and Android clients. The Android launcher is in `client/android/`. [Source sets and Gradle names](patterns/gradle-modules.md)

## Dependency Graph Between Modules

The shared `features/common` modules may depend on one another and on external libraries. Other features declare dependencies on the features they use. Each application depends on the appropriate feature implementation.

| Application | Feature implementation |
|---|---|
| `client` | `features/<feature>/client` |
| `client/android` | `:wishlist.client`, which exposes the shared client feature dependencies |
| `server` | `features/<feature>/server` |

## Feature adding rules

Use the [feature scaffolding and registration steps](patterns/full-stack-feature.md#feature-adding-rules). Follow the [package layout](roles/feature-layout.md), [API constants](roles/api-endpoints.md) and [scenario scaffolding](patterns/mvvm.md#ui-scenario-adding-rules) as applicable.

## Plugin System

The MicroUtils launcher runs `Module.setupDI` to register dependencies and then `startPlugin` with the resulting Koin container. The [startup and DI pattern](patterns/plugins-and-di.md) covers delegation, platform registration order and typed qualifier helpers.

## Server Architecture

### Entry Point

The JVM application launches `dev.inmo.micro_utils.startup.launcher.MainKt` with its application JSON path. The [server runtime pattern](patterns/server-runtime.md#entry-point) covers reflective plugin loading, the startup flow, configuration and PostgreSQL setup. [Route registration](patterns/server-routes.md)

## Client Architecture (Web / Desktop / Android)

The `client/` KMP module shares navigation initialization. Each supported platform has its own entry point and plugin list. [Client entry points and registration order](patterns/plugins-and-di.md#three-client-targets)

### Client Startup Flow (JS example)

The Web entry point starts the launcher in a coroutine on the browser load event. [Web startup trace](patterns/plugins-and-di.md#client-startup-flow-js-example)

## Navigation / MVVM (Client)

A registered view configuration identifies each screen. Views render ViewModel state and forward actions. The scenario Model provides access to domain operations. The Android Activity hosts navigation and lifecycle. [Scenario structure and platform hosts](patterns/mvvm.md#navigation--mvvm-client)

## Access & Layering Rule (Full-Stack Feature)

A screen action follows View → ViewModel → Model → client Feature. The feature can finish with local logic, store a pending operation for synchronization, or call its Ktor implementation. A transport-only feature may delegate directly to Ktor.

For a remote call, follow Ktor client → registered JVM server configurator → server Feature. The server feature may finish locally or call one or more Repo interfaces. A repository can serve a cached result, perform local work or access persistent storage through its Exposed implementation. A deferred operation rejoins this chain when it is sent. The feature plugins bind interfaces to the implementations used by each entry point.

See the [complete feature boundaries and storage rules](patterns/full-stack-feature.md#access--layering-rule-full-stack-feature).

### Kotlin model layout and feature retirement

Use the [shared model rules](roles/feature-layout.md) for types and transport boundaries. Follow the [retirement steps](patterns/full-stack-feature.md#kotlin-model-layout-and-feature-retirement) when moving the last responsibility out of a module.

## Database

The server uses Exposed with PostgreSQL in production and SQLite for local development and served-browser verification. It tracks table schema versions through `VersionsRepo`. [Database infrastructure](patterns/server-runtime.md#database-infrastructure) · [Table ownership and initialization](patterns/crud-repo.md#exposed-ownership-and-initialization)
