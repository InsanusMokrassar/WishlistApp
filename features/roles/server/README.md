# Roles server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The server module owns Roles startup orchestration, role transitions, the Auth lifecycle and
authorization adapters, and the bearer-authenticated functionality check. The owning feature guide
defines the shared role, storage, route and authorization contracts. [Roles feature guide](../README.md)

## Routes

The module installs `GET /api/roles/isFunctionalityAvailable/{functionalityId}` through
`RolesRoutingsConfigurator`. The route resolves the bearer caller and returns a Boolean.
[Feature route contract](../README.md#routes)

## Models

`RolesFeature` checks a user's access to a functionality. `RolesFeatureService` applies the shared
registry and repository decision. The module also provides Auth's `RegistrationRoleLifecycle`
and `UserRoleAuthorization` ports. [Shared role contracts](../README.md#models)

## Architecture Notes

The configured `dev.inmo.wishlist.features.roles.server.JVMPlugin` registers the common and server
bindings, runs their startup lifecycles and resolves `UsersRepo`, `RolesRepo`, the application
`CoroutineScope` and `VersionsRepo<Database>`. It delegates to internal `startRoles`, which launches
the creation and deletion collectors on the shared scope in that order and awaits the versioned
backfill. The application owns the shared scope. Its dispatcher controls when each collector
becomes active. [Feature startup contract](../README.md#architecture-notes)

The module depends on Roles common, Common server, Users common and Auth server. The sample
configuration registers the JVM plugin. [Sample server configuration](../../../server/sample.config.json)

## Verification

Run `./gradlew --no-parallel --console=plain :wishlist.features.roles.common:jvmTest :wishlist.features.roles.server:jvmTest`
for focused Roles coverage. `RolesStartupTest` exercises the production startup operation with
controlled scheduling and version state. `RolesBootstrapTest` covers role transitions.
[Repository verification guide](../../../README.md#verification-commands-and-evidence)
