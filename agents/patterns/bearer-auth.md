# Bearer authentication

The [auth feature](../../features/auth/README.md) owns authentication, account
provisioning, shared wire models and route constants. Other features own their
protected operations. Use the [role guard](server-routes.md#roles-requirements-handling)
for operations gated by role.

## Server identity and provisioning

The [auth route configurator](../../features/auth/server/src/commonMain/kotlin/configurators/AuthRoutingsConfigurator.kt)
decodes the request inside the Ktor handler and delegates through the typed
server feature. Keep client and server on the shared auth paths and models.
The bearer provider resolves the caller from token state. A protected route
passes that identity to the feature and enforces the relevant authorization and
ownership checks.

`AuthFeatureService` owns password verification and token lifecycle. Keep
password hashing behind the service and the `PasswordsRepo` dependency. The
[server plugin](../../features/auth/server/src/jvmMain/kotlin/JVMPlugin.kt)
binds `ExposedPasswordsRepo` and bootstraps the root account only when the users
repository is empty. Review the users, roles and auth bindings together when
changing startup or provisioning. Protect bootstrap credentials and raw auth
diagnostics in any shared evidence.

## Client session and refresh

The [client plugin](../../features/auth/client/src/commonMain/kotlin/Plugin.kt)
binds `ClientAuthFeature` and `AuthFeature` to `AuthFeatureService`. The service
wraps the HTTP-only `KtorAuthFeature`, saves credentials on login and authorized
registration, and clears them on successful logout. Pending email verification
does not install credentials. Each platform provides its own
`AuthCredentialsStorage`, whose `userAuthorised` flow drives the auth widget and
refreshes the current-account state exposed by the plugin.

The [bearer client configurator](../../features/auth/client/src/commonMain/kotlin/configurators/BearerAuthHttpClientConfigurator.kt)
reads the stored tokens with provider caching disabled. The provider skips
preemptive bearer attachment for `/auth/login`, `/auth/register`, `/auth/refresh`
and `/auth/is_registration_available`. The current `/auth/config` endpoint uses
the regular bearer provider behavior.
Mark the refresh request with `markAsRefreshTokenRequest()` so renewal cannot
recursively invoke the bearer refresh. If refresh succeeds, persist the new
credentials for the retried request. On transport failure or a non-success
response, clear the credentials and let the original unauthorized outcome surface.

Verify sign-in, refresh, denial, logout and restoration against the actual
client and server bindings. Changes to a signed-in or signed-out screen also
follow the [auth UI pattern](auth-ui.md) and [served Web gate](../VERIFICATION.md#served-web-browser-gate).
