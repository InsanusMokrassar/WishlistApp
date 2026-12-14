# Feature: UI / Auth

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Compact login/register widget rendered within the top navigation bar and opened from the anonymous Web sidebar. When logged in, displays a "Log out" button. When logged out, Web displays a single "Log in" trigger through 760 CSS pixels; wider screens also display "Register" when the server enables registration. The Web credentials form opens in a browser modal layer as a bottom sheet on compact screens and a centered dialog on wider screens. JVM/Android use an `androidx.compose.ui.window.Dialog` wrapping a Surface-based form with Cancel/Submit buttons. Registration adds an email field and validates it according to `requireEmailForRegistration`; login ignores the field. The native URL editor lives in `features/ui/serverUrl`. The auth client owns persistent address and credential storage.

## Routes

None. Client-only feature; no server component.

## Models

| Type | Description |
|------|-------------|
| `AuthViewConfig` | Empty `@Serializable class` — embedded in top navigation bar via `InjectNavigationChain` |
| `AuthModel` | Interface: `isAlreadyLoggedIn()`, `login(username, password): Boolean`, `logout()`, `userAuthorisedState: StateFlow<Boolean>`, `getConfig(): AuthConfig`, `isRegistrationEnabled(): Boolean`, `register(username, password, email?): RegistrationResult?` |
| `AuthViewInteractor` | Interface: `onUserLoggedIn(node)`, `onUserLoggedOut()` — implemented in `client/ClientPlugin` |
| `AuthViewModel` | Holds `usernameState`, `passwordState`, `emailState`, `loadingState`, `errorState`, `formExpandedState`, `registerModeState`, `pendingEmailVerificationState`, `registrationEnabledState`, `requireEmailForRegistrationState`, `loggedInState`, `loginEnabledState`; methods include `onDismissPendingEmailVerification()` alongside form, login, registration, and logout actions. |

## Architecture Notes

- **Model implementation:** `DefaultAuthModel` implements `AuthModel` in the common UI package and is registered as an interface `single` in `Plugin.kt`. Its constructor receives `ClientAuthFeature` and `AuthCredentialsStorage` as private dependencies.
- **View embedding:** `features/ui/topBar` embeds `AuthViewConfig` via `InjectNavigationChain<ViewConfig> { InjectNavigationNode(AuthViewConfig()) }`, replacing the old "auth overlay on root chain" pattern.
- **Web dialog ownership:** `AuthView` owns form content and request-state dismissal guards. The internal [AuthCredentialsDialog](src/jsMain/kotlin/ui/AuthCredentialsDialog.kt) owns the browser modal layer, focus and dismissal events.
- **Modal dialog behavior:** Web uses the shared 760 CSS pixel inclusive breakpoint for its single compact Log in trigger and bottom sheet; wider screens retain separate Log in and policy-enabled Register triggers and a centered dialog. The Register tab is available when registration is enabled. Compact actions stack full width with the primary action first, and the sheet scrolls on short screens. The browser modal layer focuses the username on opening, restores focus to the opener on close, and supports backdrop, Cancel and Escape dismissal when no request is loading. JVM/Android retain their Compose `Dialog` and Surface form. All platforms dismiss through `onCancelForm`.
- **Model interface:** `AuthModel.userAuthorisedState: StateFlow<Boolean>` mirrors login state; `logout()` method clears credentials. `getServerAddress()`/`saveServerAddress()` removed — delegated to `features/ui/serverUrl`.
- [AuthViewModel](src/commonMain/kotlin/ui/AuthViewModel.kt) uses one atomic loading flag for login, registration and logout. The first valid request reserves it through result handling and releases it on completion, cancellation or failure. Login and registration trim usernames and preserve passwords as entered.
- [Android AuthView](src/androidMain/kotlin/ui/AuthView.kt) places a polite logout error below the current heading. Retry with the same Log out action. The internal [LogoutAttempt](src/commonMain/kotlin/models/LogoutAttempt.kt) moves from Pending to Rejected on failure while signed in. Retry replaces rejection. An observed sign-out clears the attempt and prevents a delayed failure from appearing in the next session. The Boolean flow cannot distinguish a session replacement without an observed sign-out. See the [transport policy](../../auth/client/README.md#android-session-and-address-changes).
- **ViewModel:** `loggedInState` derived from `model.userAuthorisedState`; `formExpandedState` tracks collapse/expand toggle; `onToggleForm()` toggles collapse state; `onLogout()` calls `model.logout()`.
- `loginEnabledState` is a derived `StateFlow<Boolean>` from username, password, email, loading, register mode, and required-email policy. Login requires only username/password; registration permits a blank optional email, rejects malformed nonblank email, and requires a valid nonblank email when policy is enabled.
- `registrationEnabledState` and `requireEmailForRegistrationState` are loaded asynchronously from `model.getConfig()` (both default to `false` until resolved).
- `registerModeState` distinguishes expanded-login from expanded-register; `onToggleRegisterForm()` sets it to `true`; `onToggleForm()` sets it to `false`; `onCancelForm()` collapses and resets both.
- An `authorized` registration clears and closes the form before transitioning to logged-in state. A `pendingEmailVerification` registration also clears and closes the form, but stays logged out and shows a separate localized check-email confirmation. JS renders it with Calm Studio modal components; JVM and Android use their existing Compose `Dialog`/`Surface` conventions. Dismissal only hides the confirmation, and opening either form clears stale confirmation state.
- **Enter-to-submit (classic form behavior):** no dedicated VM method — each platform view dispatches Enter to the existing `onRegister()`/`onAuthorize()` per `registerModeState`. JS wraps the credentials inputs in a `Form` whose `onSubmit` (triggered by the `type=submit` primary button or Enter) calls `preventDefault()` then the mode-appropriate method; the cancel button is `type=button`. Android uses scrolling dialogs, Next on username and registration email, and guarded Done on the masked password. JVM wires `KeyboardOptions(imeAction = ImeAction.Done)` + `KeyboardActions(onDone = { if (registerMode) onRegister() else onAuthorize() })` on both fields. On JS the `Form.onSubmit` handler early-returns when `loginEnabledState` is `false`, so Enter mirrors the disabled submit button (ignored while a request is in flight or any field is blank); JVM `onDone` still rely on `onAuthorize()`/`onRegister()` self-guarding blank credentials.
- `client/ClientPlugin` supplies `AuthViewInteractor` for app-level session callbacks. The widget reads the credential-backed authorization flow from its model.
- `errorState` resets to `false` on any input change so stale error banners clear as the user types.
- **Registration config:** `DefaultAuthModel.getConfig()` reads the server policy and uses default `AuthConfig()` on failure. See the [auth UI pattern](../../../agents/patterns/auth-ui.md) for routing, session and verification rules.

## Verification

Run `./gradlew :wishlist.features.ui.auth:jvmTest` for the common auth model and validation tests. The served browser tests exercise desktop authentication and compact authentication at 320 and 375 CSS pixels, including focus, dismissal, registration validation, short-height scrolling, Enter submission and logout. The [auth UI pattern](../../../agents/patterns/auth-ui.md#server-address-and-verification) describes the broader platform and session checks; the [served Web gate](../../../README.md#served-web-browser-verification) describes its fixture. The [auth feature guide](../../auth/README.md) owns transport, credentials and session persistence; this module owns presentation state and delegates those operations through `AuthModel`.
