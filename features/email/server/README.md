# Module: Email server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The Email server implements owner email operations, verification delivery, SMTP transport and deeplink handling. The [Email feature guide](../README.md) describes the shared API, configuration, Users-owned profile and verification lifecycle.

## Routes and models

The server installs the Email routes. Authenticated routes resolve the bearer identity before invoking the service. See the feature guide for the [route contracts](../README.md#routes) and [shared models](../README.md#models).

## Architecture Notes

The server owns the account coordinator, private verification decision, invite sender and request-local link compensation. It consumes Users common for profile state, Roles for authorization and Deeplinks for link storage. See the [feature architecture](../README.md#architecture-notes) for their boundaries and SMTP configuration.

A present non-null `email` section registers `EmailConfig` lazily. On first resolution, malformed `email.smtp` produces the fixed diagnostic described in the [feature guide](../README.md#architecture-notes), without decoder details. A missing injected `Json` remains a separate dependency error. Absent or null `email` disables the SMTP graph.

## Verification

Run the following command from the repository root after preparing the disposable PostgreSQL fixture described in the [project verification guide](../../../README.md#verification-commands-and-evidence).

```bash
./gradlew --no-parallel :wishlist.features.email.server:jvmTest :wishlist.features.email.client:jvmTest --console=plain
```

The [browser verification guide](../../../README.md#served-web-browser-verification) describes the served application smoke gate.
