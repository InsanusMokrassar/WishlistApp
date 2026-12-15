# Feature: ScaffoldView

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Pure layout container view with three optional navigation slots:
- **top** — full-width row pinned to the top of the screen
- **left** — navigation column or bottom bar, depending on the host
- **main** — flexible area filling all remaining width and height

Each non-null slot is rendered as its own navigation sub-chain with a stable id
(`TopNavigationChainId` / `LeftNavigationChainId` / `MainNavigationChainId`).
No ViewModel logic, no Model, no Interactor — scaffold is presentation-only.

## Routes

None — client-only UI feature, no server routes.

## Models

| Type | Description |
|------|-------------|
| `ScaffoldViewConfig` | Carries three nullable `@Polymorphic ViewConfig` fields: `topConfig`, `leftConfig`, `mainConfig` |
| `ScaffoldViewModel` | Minimal ViewModel; exposes `config: ScaffoldViewConfig`; no mutable state |

## Architecture Notes

- `ScaffoldViewConfig` uses `@Polymorphic` on its `ViewConfig?` fields so kotlinx.serialization
  dispatches to the correct concrete serializer via the runtime `SerializersModule`.
- The feature has no `ViewInteractor` — navigation inside each slot is fully owned by
  whatever feature config is passed as `topConfig` / `leftConfig` / `mainConfig`.
- The Web shell wraps the left slot in `.navigationSlot`. At widths up to and including
  760 CSS pixels, the navigation slot sits below the main column as a bottom bar. Above
  that width it sits to the left and can scroll when its controls exceed the available height.
  The shell fits the dynamic viewport. The main column stacks the top bar and breadcrumbs
  over the scrolling `.content` pane. The shell also mounts the shared `ToastHost`.
  [Shared stylesheet and components](../../common/README.md#architecture-notes) · [Responsive navigation](../sidebar/README.md#architecture-notes)
- Downstream Web views can use `CalmStudioStyleSheet.compactMaxWidth` for view-local
  reflow and let `.content` handle page scrolling. JVM and Android use `Column`,
  `Row`, and `Box` with weighted remaining space in
  [their shared view](src/androidJvmMain/kotlin/ui/ScaffoldView.kt).
- **Stable slot chain ids (all platforms):** every slot's chain is created with a stable
  `NavigationChainId` — `TopNavigationChainId` / `LeftNavigationChainId` / `MainNavigationChainId` —
  so chains are addressable by slot (the top bar finds the main chain by id; a restored hierarchy can
  be matched to its slot).
- **JS slot restoration:** the JS `ScaffoldView` renders each slot via a private `ScaffoldSlot(id, slotConfig)`
  helper. When a sub-chain with the matching id is **already attached** (a hierarchy restored from the URL
  by `WishlistsAppUrlNavigationConfigsRepo`), it draws that chain via the protected `SubchainsHost`; otherwise
  it falls back to a plain `InjectNavigationChain(id) { InjectNavigationNode(slotConfig) }`. This is what lets
  shared/reloaded deep links re-populate the scaffold's main chain instead of being discarded.
  When the Web URL has no recognized route, `ClientJSPlugin` supplies Discover (Users) as the
  main slot for signed-out visitors and My Lists for visitors with a stored session.
  Desktop injects each slot directly. Android enables `navigationBelowContent`
  in [AndroidPlugin](src/androidMain/kotlin/AndroidPlugin.kt). `ScaffoldView.Slot`
  creates a chain on the scaffold or reuses the matching live chain after
  recreation. Top and [bottom navigation](../sidebar/README.md#android-navigation)
  leave the remaining height to the main pane. See the [host checks](../../../client/android/README.md#verification).
  [Web landing transitions](../../web-landing.md#transitions)
- The three slot chain ids live in `features/common/client` (`models/NavigationChainIds.kt`).
- Register `JSPlugin` / `JVMPlugin` / `AndroidPlugin` in each platform's plugin list
  alongside other UI feature plugins.

## Registration and verification

The common plugin owns the polymorphic serializer registrations for `Any` and
`ViewConfig` and the node-parameterized `ScaffoldViewModel` factory. Its internal
`registerScaffoldFactory` helper registers a lazy, random-qualified typed navigation
factory. Each platform plugin runs common setup first and supplies its own
`ScaffoldView` constructor. The factory forwards the original chain and config
objects to that constructor. Platform startup calls the superclass before the
common plugin. The module depends on `features/common/client` for navigation
contracts, slot IDs, and shared Web UI. [Common registration](src/commonMain/kotlin/Plugin.kt)

The registered application hosts select the JS, JVM, or Android plugin for their
platform. For repository verification, run the build and served browser gate using
the documented fixtures. The browser smoke gate covers startup and registration.
The paired served probe opens and reloads a public wishlist and follows its
parent breadcrumb. The Android API 35 fixture checks the three slot chain IDs
before and after recreating the test activity.
The responsive served fixture checks the breakpoint, shell geometry, reload,
Settings and Back at compact and desktop widths. See `SCAF-144-WEB` and
`SCAF-144-SLOTS` in task progress for the execution scope and status.
[Verification instructions](../../../README.md#verification-commands-and-evidence)
