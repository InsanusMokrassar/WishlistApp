# Changelog

## 0.4.0

- At the site root or on an unrecognized URL, the Web app opens Discover for signed-out visitors and My Lists for visitors with a stored session.
- On narrow Web screens, Home, Browse, and Saved are available in the bottom navigation bar. More opens the remaining actions, including Settings and pinned lists. The breadcrumb shows the current page title and offers a Parent pages menu when ancestors are available.
- On mobile Web, Log in opens a bottom sheet with a Register tab when the server allows registration.
- Discover displays compact user rows on mobile and uses a matching layout for its loading and empty states. Mobile profiles center the avatar and username below the page actions.
- The Web profile editor separates profile, email, and password settings into sections that stack as cards on narrow screens. Password-change links open a responsive form with inline validation and messages for completion and errors.

### Server and API

- Serve a bundled browser icon at `/favicon.ico`. Set `faviconPath` in the server configuration to use a custom ICO file. The server uses the bundled icon when the configured file is unavailable.
- A `jdbc:sqlite:` URL automatically selects the Xerial JDBC driver when `driver` is omitted. SQLite connections enable foreign-key enforcement and use exclusive transactions with serializable isolation.
- `GET /api/files/avatar/{userId}` returns `204 No Content` when no avatar is assigned. Clients can omit the `optional=true` query parameter.

### Development

- Use OpenProject for task intake, reservations, and status updates, with GitHub for pull requests and CI. Link pull requests to their work packages and include screenshots for visual changes.
- Apply a 5% tolerance to the aggregate review score while enforcing each review role's target.
- Split `/api` and site-root route registration. Document dependency visibility for reusable Gradle modules and add separate navigation diagrams for Web, Android, and Desktop.
- Extend Playwright coverage for responsive navigation, authentication, the user directory, profiles, and password changes. Expand server regression coverage for favicon delivery and avatar lookup responses.

## 0.3.0

- Manage your email address in the profile editor and request verification when email delivery is enabled. When you verify a replacement, it takes over from the previous verified address. The editor shows verification status and when you can change the address again.
- Request a one-time password-change link from the profile editor using your verified email address. The password-change screen gives feedback on completion and expired or invalid approvals.
- Browse registered users directly from the Admin Panel dashboard. The user list shows loading, empty, and retry states.
- Web visitors can browse a selected user's public wishlists without signing in. The Web client clears account-specific wishlist data on sign-out and recovers from failed list loads.
- Wishlist item prices retain their sign and decimal precision after saving.

### Migration from 0.2.0

1. Prepare the 0.3.0 configuration from your current one and keep the existing database and upload storage. To require a wait after email verification, set the top-level `emailChangeCooldown` to an ISO 8601 duration such as `P1D`. Leaving it unset or setting it to `PT0S` disables new cooldowns. For email verification and password changes by email, check `email.smtp` and set `publicHttpOrigin` to the externally reachable origin.
2. Rehearse the upgrade and restore process on a copy of your data. If an intermediate build has already stored email change timestamps, run the timestamp preflight on the rehearsal database after schema initialization and verify that all three counts are zero before deploying. [Email rollout and recovery](https://github.com/InsanusMokrassar/WishlistApp/blob/bd5e62a1d8a3d7d17ee08af678b846010485641c/features/email/README.md#rollout-and-recovery)
3. Stop all existing server instances, take a consistent backup of the database, uploads, and active configuration, and retain the exact build or image digest for rollback. For Docker deployments, use `insanusmokrassar/wishlists:0.3.0` once the image is available. Start the 0.3.0 server with database permissions to apply the additive schema changes for email state and item prices. Deploy the matching clients and invalidate cached Web assets.
4. Check that existing accounts can sign in and that wishlists, prices, and uploads load. Review old prices with negative values or leading fractional zeroes and correct any values that 0.2.0 stored incorrectly. Addresses stored by 0.2.0 remain on the account and start as unverified. With SMTP enabled, verify a test account's address from the profile editor, then request a password-change email and complete the change using its link.
5. To roll back, stop 0.3.0, restore the pre-upgrade database, uploads, and configuration together, and redeploy the previous server and clients. Restoring the backup discards changes made after it was taken.

### Development

#### Repository and agent workflow

- Adopt the agent framework from KMPFullstackAppTemplate and carry over project-specific guidance for feature ownership, UI patterns, and verification.
- Separate role instructions from framework entry points. Record issue reservations, review findings, round scores, and delivery status in the task workflow.
- Add a shared Mermaid navigation graph with stable state and transition IDs. Record acceptance evidence and navigation impact for feature changes.
- Document local setup, including database fixtures, Web verification, and failure diagnostics.

#### Application internals

- Extract named default MVVM models and update the client module template.
- Use `DateTime` for email lifecycle timestamps and keep pending email and cooldown data in the owner's private Users profile. Strengthen email approval, administrative updates, and password-change commit handling.
- Consolidate Auth endpoint paths, Admin route handling, Booking item ID decoding, Files transport, and the Sample contract.
- Consolidate Users repository transactions, Email verification checks, Deeplinks cursor ordering, Currency cache refresh, and KRoles startup. Share amount magnitude assembly and the Wishlist owner read. Add price metadata columns with support for existing records.
- Extract shared loading, action, permission, and rendering code across the Admin Panel, Auth, Booking, Sample, Scaffold, Server URL, Sidebar, Top Bar, Users, and Wishlist interfaces.

#### Verification

- Add Playwright Chromium checks against a served application with disposable SQLite storage, plus PostgreSQL coverage for email, user lifecycle, and deeplink persistence.
- Add targeted Web, Desktop, and Android regression tests, including Compose rendering and navigation coverage. Run agent scoring checks and the served browser suite in GitHub Actions and keep browser failure artifacts.

#### Build and release

- Align application versions, the Android version code, and versioned Docker image tags. Generate GitHub release notes from the pushed version tag and include its nested sections.
- Use Liberica OpenJDK 21 for the server image. Apply shared Gradle and Kotlin heap limits in Docker CI and limit Gradle to two workers to reduce memory pressure during Kotlin/JS compilation.

## 0.2.0

- Added a root-only Admin Panel entry to the web sidebar.
- Public user data no longer exposes email addresses, and feature APIs now use feature-owned models.
- Added role-based authorization with `SuperAdmin`, `User`, and `NewUser` roles plus feature-specific access checks.
- Registration can now require email verification, with SMTP verification links, pending-account access restrictions, and approval feedback.
- Hardened email approval with atomic updates, unique-address conflict handling, and cancellation-safe compensation.
- Added public-origin, SMTP, Mailpit, registration-policy, and roles configuration for local and production environments.
- Docker deployment now runs only on `master` and preserves the version declared by Gradle.

## 0.1.0

- Web top bar search field disabled with a "coming soon" tooltip, styled per Calm Studio.
- Web client now falls back to the current page origin for the server URL when none is configured.
- Added server-side deeplinks support.
- Edit screens now return to their read view on logout.
- Top bar breadcrumbs are now clickable for navigation.
- API is now served under the /api prefix with static content from root; fixes deep-link asset resolution and double-prefixed uploads.
- Updated URL navigation configs repository handling.
