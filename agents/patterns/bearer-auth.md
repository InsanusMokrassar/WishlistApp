# Bearer authentication

The [auth feature](../../features/auth/README.md) owns authentication, account provisioning, shared wire models and named route constants. Other features own their protected domain operations. Use the [role guard](server-routes.md#roles-requirements-handling) for operations gated by role.

## Server

A server route configurator decodes each request and delegates to its typed feature. The bearer provider resolves the caller from the server’s token state. A protected route supplies that trusted identity to the domain feature. Bind the concrete features, repositories and configurators at application startup.

The identity feature owns credential management, password verification and account provisioning. Use its repository interfaces and bind the corresponding Exposed implementations on the server. Preserve existing provisioning and startup contracts when those dependencies move.

## Client

The Model receives the client feature. Its Ktor implementation calls the shared paths. The session service owns credential persistence and refresh. Platform plugins supply credential storage and server address settings. Verify sign-in, refresh, sign-out and current identity. If the product supports reopening an installed session, verify restoration for the same account.
