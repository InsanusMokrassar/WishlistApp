# Feature: UI / Sidebar

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The sidebar provides primary navigation and caller context in the Web scaffold's left slot. The module targets JVM, JS and Android for common code and tests. Only the JS plugin registers a sidebar view. Android and Desktop use their own navigation chrome. [Module configuration](build.gradle) · [Web registration](src/jsMain/kotlin/JSPlugin.kt)

The primary items appear in order as My Lists, Discover, Reserved and Settings, followed by Admin for a root caller. Discover remains available to guests. The other regular items are disabled until sign-in. Reserved shows a badge only for a positive count. Signed-in callers with at least one wishlist see their lists in order and a New list action. The footer shows the profile for a signed-in caller and inline authentication for a guest. [Sidebar view](src/jsMain/kotlin/ui/SidebarView.kt)

## Routes

The module defines no HTTP routes. Sidebar actions delegate to the application's main navigation chain.

## Models

| Type | Responsibility |
|------|----------------|
| `SidebarViewConfig` | Serializable configuration for the scaffold's left slot. |
| `SidebarSection` | Primary destination or `None` for the active highlight. |
| `SidebarModel` | Supplies caller identity, root capability, own wishlists, reserved count and display name. |
| `SidebarViewModel` | Loads sidebar state, resolves the active section and delegates actions. |
| `SidebarViewInteractor` | Defines the actions implemented by the application client. |

## Architecture Notes

The common plugin registers the config serializer, the `SidebarModel` singleton and the node-parameterized ViewModel factory. The model composes the existing wishlist, booking and users UI models. The JS plugin registers the view factory. The Web client mounts `SidebarViewConfig` in the scaffold's left slot. [Common plugin](src/commonMain/kotlin/Plugin.kt) · [Model](src/commonMain/kotlin/ui/DefaultSidebarModel.kt) · [JS plugin](src/jsMain/kotlin/JSPlugin.kt) · [Web host](../../../client/src/jsMain/kotlin/ClientJSPlugin.kt)

The application client owns the interactor because it can access the destination configs. Primary actions select My Lists, Discover, Reserved, Settings and Admin. Pinned lists open the selected wishlist, New list opens an empty wishlist editor and the profile opens the caller's user view. The interactor resets the main chain to the selected destination and preserves an already matching sole node. The active-section resolver scans from the topmost recognized main-chain entry. An explicit-owner wishlist listing does not count as My Lists. [Client interactor](../../../client/src/commonMain/kotlin/ClientPlugin.kt) · [ViewModel and resolver](src/commonMain/kotlin/ui/SidebarViewModel.kt)

The ViewModel reloads caller data and resolves the active section on startup, caller changes and navigation changes. Anonymous reload clears caller-specific lists, name and reserved count. The Admin row and its action use the root capability supplied by `UsersModel`. Server authorization remains a separate boundary enforced by the admin routes. [ViewModel](src/commonMain/kotlin/ui/SidebarViewModel.kt) · [Users model](../users/src/commonMain/kotlin/ui/DefaultUsersModel.kt) · [Admin routes](../../admin/server/src/commonMain/kotlin/configurators/AdminRoutingsConfigurator.kt)

The Web view uses the shared `tintClass` helper for wishlist swatches and the signed-in avatar. The helper maps each ID to one of the eight Calm Studio tint tokens. The common client owns the helper and stylesheet. The Web host registers the stylesheet at startup. [Shared helper](../../common/client/src/jsMain/kotlin/ui/components/CalmIcons.kt) · [Common feature guide](../../common/README.md#architecture-notes)

## Verification

The common sidebar tests cover model delegation and dependency injection, plus active-section resolution including topmost precedence and explicit-owner listings. The served Web smoke gate covers application startup and registration. Consult the project verification guide for commands and fixtures. [Sidebar tests](src/commonTest/kotlin/ui) · [Verification guide](../../../README.md#verification-commands-and-evidence) · [Served Web gate](../../../README.md#served-web-browser-verification)
