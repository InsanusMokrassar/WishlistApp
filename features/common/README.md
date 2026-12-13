# Feature: Common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Cross-cutting infrastructure loaded by every consumer. Provides: shared domain models (`Amount`), the echo/ping endpoint, the `HttpClient` with all configurators, server infrastructure setup (Ktor, Exposed with PostgreSQL or SQLite, Json, ContentNegotiation, GZip, WebSockets, Auth, Sessions, StatusPages), and client navigation infrastructure (`ViewConfig`, `NavigationChain`). `features/common` modules MUST NOT depend on any other internal feature.

## Routes

> The echo path below is served under the global `/api` prefix (e.g. `/api/echo/echo`). The prefix is applied centrally by `features/common/server` (`APIApplicationRoutingConfigurator`) and added on the client by `DefaultUrlHttpClientConfigurator`, which appends `/api` to the configured server base URL.

| Method | Path | Auth | Body / Response | Description |
|--------|------|------|-----------------|-------------|
| GET | `/echo/echo` | None | `→ String` | Server health/status ping; returns a static echo string |
| GET | `/favicon.ico` | None | ICO bytes (`image/vnd.microsoft.icon`) | Browser icon at the site root |

## Models

| Type | Module | Description |
|------|--------|-------------|
| `Amount` | `common/common` | Fixed-point numeric amount. See [module ownership and verification](common/README.md) |
| `SQLException.isUniqueViolation` | `common/common` JVM package `dev.inmo.wishlist.features.common.common.utils` | Public unique-violation classifier for PostgreSQL and Xerial SQLite exception graphs |
| `ViewConfig` | `common/client` | Navigation screen identifier interface; every screen config implements this |
| `EmptyConfig` | `common/client` | Empty `@Serializable` startup config placeholder |
| `findConfig<T, R>` | `common/client` | Extension on `ConfigHolder<T>`: DFS traversal (Chain→Node→subnode→subchains) returning first match of type `R`; defined in `utils/ConfigHolderFind.kt` |
| `actionOrBackUntil` / `pushOrBackUntil` / `replaceLastOrBackUntil` | `common/client` | Navigation helpers in `utils/NavigationPushOrBackUpTo.kt`: back up the chain to an existing node matching `config` (default predicate `node.config == config`) when present, otherwise perform an action — push, replace the last node, or a custom action. Used for contextual Back navigation. |

## Architecture Notes

- The [common client guide](client/README.md) describes the scoped Web admin wishlist list styling and its verification.

- The Web Calm Studio segmented control exposes the active option through
  `aria-pressed` on its buttons. The consuming screen owns the selection and
  controls where the switch appears. [Shared control](client/src/jsMain/kotlin/ui/components/CalmPage.kt) · [Wishlist overview](../ui/wishlist/README.md#architecture-notes)

- The Web stylesheet owns the shared `compactMaxWidth` breakpoint (760 CSS
  pixels inclusive) used by the shell, profile editor and Web auth dialog. It supplies compact
  navigation, breadcrumb disclosure and scrolling geometry. The compact breadcrumb styles
  provide a single-line ellipsized current title and a scrollable panel of wrapping
  parent actions. The top bar owns the labels, disclosure state and callbacks.
  The scaffold owns slot placement and the sidebar owns navigation actions and the
  More disclosure. The stylesheet also provides the credentials dialog's centered and bottom-sheet geometry, scrolling, backdrop and compact action layout; the auth view owns modal state and interactions. [Auth UI](../ui/auth/README.md#architecture-notes) · [Top bar](../ui/topBar/README.md#architecture-notes) · [Scaffold](../ui/scaffold/README.md#architecture-notes) · [Sidebar](../ui/sidebar/README.md#architecture-notes)

- Calm Studio applies the same breakpoint to action placement and label wrapping on [Web admin user detail](../ui/adminPanel/README.md#architecture-notes).

- `common/server/JVMPlugin` is the **root server plugin**: opens the configured JDBC database, creates `VersionsRepo`, registers all Ktor configurators, builds `EmbeddedServer<Netty>`.
- `common/server` exports the Xerial SQLite JDBC driver as an API dependency, making the driver available on downstream JVM consumers’ compile and runtime classpaths. `DatabaseConfig` selects Xerial for a `jdbc:sqlite:` URL when the driver is omitted. Xerial connections enable foreign-key enforcement and full mutex mode. Exposed uses serializable isolation and SQLite starts exclusive transactions by default. Other drivers use the configured URL and credentials directly. The served Web suite verifies startup with this configuration. [Verification commands](../../README.md#verification-commands-and-evidence)
- Server `Config.publicHttpOrigin` is the complete externally reachable HTTP(S) origin used for absolute links such as registration verification. Omission preserves compatibility by deriving `http://{publicHost}:{port}`; reverse-proxy deployments should set an explicit value such as `https://wishlist.example` or `https://wishlist.example:9443`, without a path, query, or fragment.
- `HttpClient` is built once in `common/client/Plugin.kt` by collecting all `HttpClientConfigurator` instances registered via `singleWithRandomQualifier`. Features add configurators (bearer auth, default URL) without touching the client construction.
- `fillAbsentPartsWith` (`utils/MergeUrlBuilders.kt`) merges a stored base URL into per-request URLs — only fills absent components, never overrides already-set ones.
- [`Amount`](common/src/commonMain/kotlin/models/Amount.kt) stores `integerPart: ULong`, `decimalPart: ULong`, `negative: Boolean`, and `decimalPlaces: Int`. The scale preserves leading fractional zeros. Addition and multiplication assemble fixed-width unsigned magnitudes, which can wrap. Subtraction delegates to addition. Reconstruction removes trailing fractional zeros and canonicalizes zero. A wrapped zero power-of-ten divisor causes reconstruction to fail. Numeric constructors, division, and remainder use `Double`. Multiplication formats and parses its numeric operand, which can fail for extreme inputs. The compiler-generated serializer encodes the fields. Selecting the companion serializer explicitly encodes a decimal string. Wishlist storage owns its price representation.
- `SQLException.isUniqueViolation` in `common/common/src/jvmMain/kotlin/utils/SQLExceptionExtensions.kt` (package `dev.inmo.wishlist.features.common.common.utils`) owns exact PostgreSQL/Xerial SQLite unique-violation classification. It traverses `cause` and JDBC `nextException` edges iteratively with object-identity cycle protection; generic JDBC code 19, exception messages, base SQLite constraints, and unrelated SQLite constraint result codes are deliberately ignored.
- `EchoFeature` and its routing configurator live under `common/server` (not a separate feature module) because it is a tiny cross-cutting helper.
- **Web client root mount (`/`)** — the web client (JS single page application) is served from the
  site root. `defaultWebClientSubPath = ""` (in `common/server` `models/Config.kt`) is the default
  static-folder key when only a single `staticFolder` is configured. The static routing configurator
  mounts configured static folders with `staticFiles(path, dir) { default("index.html") }` so unmatched
  root paths still serve the SPA shell; `client/src/jsMain/resources/index.html` declares
  `<base href="/">`. No `/ui` redirect or `/ui` mount is present.
- **Password-change browser navigation:** the client-owned adapter adds an explicit replacement-only
  supplement for Navigation 0.7.7, whose generic saver does not persist replaced-only diffs. The
  supplement shares the root-composition lifetime, observes the exact replacement, and saves the
  current hierarchy; `/password-changed` remains the active URL after a confirmed replacement and
  reload restores `Completed`. The adapter preserves `/password-change/{positiveUserId}/{canonical-v4-id}`
  through scaffold restoration, stores `null` in `history.state`, and restores from pathname/search;
  older browser history entries remain intact. Malformed blank/extra segments are not normalized into
  an approval route; older user and wishlist parsing stays intact. Pending destruction cancels no
  root-owned save, while root disposal, process termination, adapter failure, and repository failure
  are outside the persistence guarantee. Common itself gains no Auth/UI dependency for these states.
- **Secret-safe shell and server logging:** the web shell places `<meta name="referrer"
  content="no-referrer">` before external resources. The global StatusPages exception boundary keeps
  Ktor's typed 400/404/413/415 mappings and maps non-cancellation timeout failures to 504, while
  sanitizing unexpected failures to 500 and rethrowing cancellation. Server `CallLogging` uses the
  shared `safeCallLogLine` formatter, which emits only HTTP method and final status; boundary logs
  contain method/status only and attach no throwable, while request URLs, query, headers, bodies,
  exceptions, and redirect locations remain absent.
- **Shared UI components** live in `common/client/src/<jsMain|jvmMain|androidMain>/kotlin/ui/components/ListComponents.kt` (package `dev.inmo.wishlist.features.common.client.ui.components`): `ScreenTitle`, `BackButton`, and `ListRow`. Each is a platform-specific Composable with an identical public signature per target (JS = Calm Studio Compose-HTML, JVM/Android = Material3); no `expect/actual` is used because callers are themselves per-platform `View`s. `ListRow` has two overloads: `ListRow(text, onSelect, trailing)` for a plain-text row and `ListRow(onSelect, trailing) { content }` for a custom primary slot (badges, prices, secondary text). All list/detail/edit views across `ui/wishlist`, `ui/users`, and `ui/adminPanel` consume these instead of hand-rolling titles, back buttons, and list rows.
- **Logout-exit helper (`utils/SubscribeOnLoggedOut.kt`, issue #53):** `fun StateFlow<Boolean>.subscribeOnLoggedOut(scope, action)` runs `action` exactly once per genuine logged-in→logged-out transition of a login-state flow. Chain: `distinctUntilChanged().drop(1).filter { !it }.subscribeLoggingDropExceptions(scope) { action() }`. `drop(1)` discards the StateFlow's replayed current value so neither a cold start that begins logged-out nor the initial replay fires `action` — only a `true→false` change after subscription does. The helper stays generic over `StateFlow<Boolean>` (common/client has no dependency on `auth.client`); callers pass `AuthCredentialsStorage.userAuthorised`. Consumed by all six edit ViewModels (`ui/wishlist`, `ui/users`, `ui/adminPanel`) to exit an open editor to its read view on logout.
- **Web toaster (`ui/components/Toaster.kt`):** `Toaster.show(String)` preserves the shared string publisher, while `Toaster.show(ToastNotification(message, timeout))` accepts composable text with a millisecond timeout (default `2600L`; negative values are rejected). A private `MutableSharedFlow` uses one replay/pending slot and `DROP_OLDEST`: before host mounting only the newest notification is retained, while active-host overflow drops the oldest pending notification. The single scaffold `ToastHost` consumes values sequentially, clears replay immediately after dequeue and before suspension, then displays and hides each notification; an acknowledged displayed notification is not replayed after host remount.
- **Web design system (Calm Studio)** — the JS client's design is delivered as Kotlin, not CSS. `common/client/src/jsMain/kotlin/ui/CalmStudioStyleSheet.kt` (`object CalmStudioStyleSheet : StyleSheet(usePrefix = false)`) is the single web stylesheet. Each Calm Studio class is a root-level `val name by style { }` delegate; with `usePrefix = false` the property name is the emitted class name verbatim (`val btn` → `.btn`, `` val `content-inner` `` → `.content-inner`). A class styled only in context (e.g. `.count` via `.navitem .count`) still gets an empty **token** delegate (`val count by style {}`, declared before its users). Compound/state/descendant rules nest inside the base delegate via `self` / `self + className(primary)` / `self + hover` / `className(count) style {}` (the Style DSL "inheritance"). **No raw class strings anywhere:** every call site (`classes(CalmStudioStyleSheet.btn)`) and every nested rule references the typed `val` (hyphenated/keyword via backticks, e.g. `` CalmStudioStyleSheet.`reserved-flag` ``, `` CalmStudioStyleSheet.`val` ``). The only raw exceptions are `empty` and `right` (clash with `SelectorsScope` members) plus dead Bootstrap utility classes on the avatar views (`rounded`, `rounded-circle`, `flex-shrink-0`). Non-class selectors (`:root` `--cs-*` tokens, element reset, `::selection`, the grouped input rule, the `.empty` family) stay raw in `init`. The sheet provides the `t0` through `t7` tints and shares `compactMaxWidth` across its responsive rules. It self-registers via `StyleSheetsAggregator.addStyleSheet(this)` in its `init`, and is force-loaded once by `CalmStudioStyleSheet.ensureRegistered()` in `client/.../ClientJSPlugin.startPlugin`. The former `client/src/jsMain/resources/css/calm-studio.css` and its `<link>` in `index.html` were removed (only the Manrope web font link remains). Alongside it, `ui/components/` holds a `@Composable` per Calm Studio design component — actions (`CalmButton`, `IconButton`), data display (`ItemCard`, `ItemRow`, `ListCard`, `NewListCard`, `PersonCard`, `CalmPill`/`PriorityPill`, `CardBadge`, `ReservedFlag`, and the `ItemGrid`/`RowsList`/`ListCardsGrid`/`PeopleGrid` containers), layout/nav (`ContentColumn`, `PageHead`, `Subline`, `Breadcrumb`, `Toolbar`, `SegmentedControl`), forms (`CalmForm`, `FieldSet`, `CalmTextField`, `CalmTextArea`, `FormRow`, `FormHint`, `PriorityOptions`), detail (`DetailLayout`, `DetailMedia`, `DetailField`, `PriceTag`, `LinkRow`, `ActionBar`), feedback (`EmptyState`, `CalmModal` + `ModalHeader`/`ModalBody`/`ModalFooter`/`ModalTabs`, `ConfirmModal`), toast (`ToastHost`/`Toaster`), and icons (`CalmIcon`/`CalmIcons`). See the "Design System Rule (web — Calm Studio)" in `agents/CODING.md`.

## Favicon

The common server owns the anonymous `/favicon.ico` route and the bundled ICO.
The Web shell requests the icon at that route, which takes precedence over the
static mount's SPA fallback. The DI-bound `FaviconConfigurator` serves a ready
ICO file from `faviconPath` or the bundled resource. Relative paths resolve
against the process working directory. At startup, the server uses the bundled
icon if `faviconPath` is omitted, `null`, or points to a missing or unreadable
file. Restart the server after changing the setting. See the [container mount example](../../README.md#production-deployment).

Run `./gradlew :wishlist.features.common.server:jvmTest browserTest --offline
--console=plain` to check favicon delivery and the served Web application. The
common server tests verify response bytes and media type for both icon sources
and confirm that deep links still use the SPA fallback.
