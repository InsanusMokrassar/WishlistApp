# Changelog

## 0.3.0

- Manage your email address in the profile editor and request verification when email delivery is enabled. When you verify a replacement, it takes over from the previous verified address. The editor shows verification status and when you can change the address again.
- Request a one-time password-change link from the profile editor using your verified email address. The password-change screen gives feedback on completion and expired or invalid approvals.
- Browse registered users directly from the Admin Panel dashboard. The user list shows loading, empty, and retry states.
- Web visitors can browse a selected user's public wishlists without signing in. The Web client clears account-specific wishlist data on sign-out and recovers from failed list loads.
- Wishlist item prices retain their sign and decimal precision after saving.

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
