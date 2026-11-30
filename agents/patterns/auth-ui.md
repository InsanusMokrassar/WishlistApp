# Authentication UI

## Entry point and ownership

The top bar embeds a serializable `AuthViewConfig` in its own child navigation
chain on Web, Desktop and Android. The widget opens login or registration in a
modal. Keep public browsing available while signed out. [Authentication scenario](../../features/ui/auth/README.md) · [Top bar](../../features/ui/topBar/README.md)

The common UI [plugin](../../features/ui/auth/src/commonMain/kotlin/Plugin.kt)
registers the `ViewConfig` serializer and ViewModel factory, and binds
`DefaultAuthModel` as the `AuthModel` singleton. Keep the session feature and
credential storage as private constructor dependencies of the named model.
The app-level `ClientPlugin` supplies `AuthViewInteractor`. The widget observes
`AuthModel.userAuthorisedState` from credential storage for its logged-in state.
On startup, `isAlreadyLoggedIn()` checks stored authorization and calls
`ClientAuthFeature.getMe()`; a confirmed session invokes the interactor callback.
Keep the callbacks and the shared flow wired through the [MVVM pattern](mvvm.md)
and the [auth client](bearer-auth.md#client-session-and-refresh).

## Form and session behavior

Follow the shared [AuthViewModel](../../features/ui/auth/src/commonMain/kotlin/ui/AuthViewModel.kt)
when implementing or reviewing any platform view.

- Load `enableRegistration` and `requireEmailForRegistration` from `getConfig()`.
  Until resolution, both flags default to false. Login requires a nonblank username
  and password. Registration accepts a blank optional email, rejects a malformed
  nonblank email and requires a valid email when server policy enables it.
- Bind submit availability to `loginEnabledState`. The ViewModel revalidates the
  inputs in `onAuthorize()` and `onRegister()`, clears stale errors on edits and
  restores loading state in `finally`. A rejected login or null registration
  result sets the form error. Successful login clears the username and password,
  closes the form and calls `onUserLoggedIn`.
- `Authorized` and `PendingEmailVerification` both clear and close registration.
  `Authorized` saves credentials through the auth service and enters a session.
  `PendingEmailVerification` leaves the visitor signed out and shows a separate
  localized confirmation. Dismissing it only hides the confirmation. Opening
  either credentials form clears the previous confirmation.
- On Web, use shared Calm Studio modal and form controls and a password input
  of type `Password`. Click and Enter go through `Form.onSubmit`, which prevents
  browser navigation and checks `loginEnabledState` before dispatching the
  corresponding ViewModel action. Cancel is a non-submit button.
  [Calm Studio rules](../CODE_STYLE.md#design-system-rule-web--calm-studio)
- Desktop and Android use Compose dialogs and `PasswordVisualTransformation`.
  The buttons share the ViewModel's enabled state. IME Done dispatches the
  matching ViewModel action, where the input guards also apply.

## Server address and verification

The [native server URL scenario](../../features/ui/serverUrl/README.md) owns
address editing. Keep the credential form independent of address selection.
For platform defaults and the next-request behavior, see
[server address by platform](local-storage.md#server-address-by-platform).

For affected flows, cover anonymous browsing, session restoration and sign-out,
valid and invalid submit paths, and the two registration outcomes. Check click
and Enter or IME Done on the applicable platforms. Use
[AuthModelTest](../../features/ui/auth/src/commonTest/kotlin/ui/AuthModelTest.kt),
[AuthRegistrationValidationTest](../../features/ui/auth/src/commonTest/kotlin/ui/AuthRegistrationValidationTest.kt)
and the [served Web checks](../VERIFICATION.md#served-web-browser-gate) to locate
existing coverage and identify the feature-specific assertions still needed.
