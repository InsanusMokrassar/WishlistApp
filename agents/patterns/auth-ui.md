# Authentication UI

The top bar embeds `AuthViewConfig` in a child navigation chain. The authentication widget opens login or registration in a modal. The public browse flow remains available while the user is signed out. [Authentication scenario](../../features/ui/auth/README.md)

## Model and ViewModel

Bind `DefaultAuthModel` as `AuthModel` in the UI plugin. The model receives `ClientAuthFeature` and `AuthCredentialsStorage` through its constructor. It exposes authentication state and delegates login, logout, registration and configuration reads to the auth feature. Follow the [MVVM pattern](mvvm.md).

The view forwards form actions to `AuthViewModel`. Derive login and registration availability from the credential inputs, request state and server registration policy. A pending email verification result closes the registration form and displays the check-email confirmation. An authorized result updates the logged-in UI. Keep the authorization state connected to the credential storage flow.

## Platform ownership

On Web, apply the [Calm Studio rules](../CODE_STYLE.md#design-system-rule-web--calm-studio). Desktop and Android use the existing Compose dialogs. The [server URL scenario](../../features/ui/serverUrl/README.md) owns platform address editing and uses the auth client's [persistent URL storage](local-storage.md).
