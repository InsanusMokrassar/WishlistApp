# Graph of navigation

This is the common graph of navigation. Consult it before every change under the
[feature acceptance contract](agents/FEATURE_ACCEPTANCE.md). Every delivered change
adds or updates a change-impact entry below. For accepted navigation changes,
final documentation synchronizes the shared Mermaid graph, transition index and
owning feature records using stable IDs. Keep detailed navigation impact and
conformance evidence with [task progress](agents/PROTOCOL.md#task-progress-location).

The initial relationships below summarize the [application journeys](README.md#functionality).
They remain **UNMODELED**: an overview relationship is not an accepted transition,
an implementation claim or evidence of coverage. Add detailed navigation when
behavior changes; no full application backfill is required.

```mermaid
flowchart LR
    Public["Public browsing / anonymous or authenticated<br/>UNMODELED"]
    Account["Registration and login<br/>UNMODELED"]
    Owned["Authenticated owner's wishlists<br/>UNMODELED"]
    Items["Wishlist items / owner and reader contexts<br/>UNMODELED"]
    Admin["Root administration<br/>UNMODELED"]
    Public -->|"Account journey / UNMODELED"| Account
    Account -->|"Authenticated journey / UNMODELED"| Owned
    Public -->|"Public reading / UNMODELED"| Items
    Owned -->|"Owner editing / UNMODELED"| Items
    Account -->|"Root permission required / UNMODELED"| Admin
```

## Navigation records and feature models

The graph currently contains unmodeled overview relationships. Add accepted
feature records at `docs/acceptance/features/<feature-id>.md` and link them here.
Include every modeled state and transition in the common graph above, using the
same IDs and shared-state ownership as the detailed records. The records define
the full expectations; the graph displays their navigation and realization status.

For every accepted transition, maintain an entry here with its ID, source/target
IDs, owning record link, implementation status, responsible file/symbol/revision
links or descriptive `TBD` naming missing behavior and planned location. Edge
labels include the transition ID, action/result and realization status. In the
index and owning record, include separate conformance status and stable check and
evidence IDs. Keep detailed artifacts with task progress. Compare the index,
shared diagram and owning records before delivery when navigation changes.
Retired IDs retain their supersession references.

The [wishlist creation example](agents/examples/wishlist-acceptance.md) is a proposed
plan, not an accepted model to import. Reservations, email/deeplinks and native
journeys remain unmodeled; omissions are not coverage assertions. The existing
served Chromium smoke checks provide limited regression coverage, as described
in the [browser gate guide](README.md#served-web-browser-verification).

## Change impact records

Include the change ID, baseline, affected IDs or explicit empty set, rationale and
plan/check/evidence references. Link to stable shared documents or delivery records
and use evidence IDs for material stored with [task progress](agents/PROTOCOL.md#task-progress-location).

| Change/chapter | Baseline and navigation impact | Plan/model references | Checks/evidence |
|---|---|---|---|
| FW-89 | Follow-up to `0139bb8f79502bd8572e2cba75d678720949cebf`; affected product state/transition IDs: none. Framework documentation now requires this common root graph for every change; application behavior and the unmodeled journey relationships are unchanged. | [Acceptance and maintenance policy at the migration baseline](https://github.com/InsanusMokrassar/WishlistApp/blob/12d982087e6f15d7265a8dffb7923b379169a470/agents/FEATURE_ACCEPTANCE.md#model-maintenance-and-chapter-lifecycle); no new accepted product model | [Navigation and link verification report](agents/task/06.10.2026_11.18.46-d35d6394-197a-420c-8802-386c64079081/002-root.md) |
| FW-93 | Baseline `12d9820`. Affected product state and transition IDs: empty set. This change updates the agent framework and its project guidance. | [Framework overview](agents/FRAMEWORK.md) and [acceptance contract](agents/FEATURE_ACCEPTANCE.md#model-maintenance-and-change-records) | [Migration PR and checks](https://github.com/InsanusMokrassar/WishlistApp/pull/93) |
| COMMON98 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected state IDs and transition IDs are both empty sets. The shared model now owns a single magnitude calculation for existing `Amount` values. | [Common model and ownership](features/common/README.md#architecture-notes) and [Amount implementation](features/common/common/src/commonMain/kotlin/models/Amount.kt) | COMMON98-CK05 / COMMON98-E05 cover documentation, baseline graph and index, and link review. |
| AUTH-94 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected product state IDs ∅. Affected transition IDs ∅. Shared route definitions preserve the existing route and page behavior in the account journey. | [Issue #94](https://github.com/InsanusMokrassar/WishlistApp/issues/94) · [Auth guide](features/auth/README.md#route-ownership-and-client-destinations) | AUTH-E01, AUTH-E02, AUTH-E03, AUTH-E04, AUTH-E05, AUTH-E06. [Verification scope](features/auth/README.md#route-ownership-and-client-destinations) |
| USERS-95 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. The affected state and transition ID sets are empty because the refactor consolidates private user repository transactions. | [Users architecture](features/users/README.md#architecture-notes) | ARCH-95-V01–V03 cover SQLite and PostgreSQL repository checks, publication and cache checks, and the full build. Execution evidence IDs are `execute-test-counts`, `execute-final-focused`, and `execute-build`. [Repository source](features/users/common/src/jvmMain/kotlin/repo/ExposedUsersRepo.kt) · [SQLite regression](features/users/common/src/jvmTest/kotlin/repo/ExposedUsersRepoSqliteTest.kt) |
| ADM-96 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. The affected product state IDs and transition IDs are both `[]`. The three route groups share HTTP handling while each application journey keeps its established entry conditions, actions and outcomes. | [Admin route and ownership contract](features/admin/README.md#routes) and [acceptance contract](agents/FEATURE_ACCEPTANCE.md) | ADM-CK01–ADM-CK09 and ADM-E08. [Admin route tests](features/admin/server/src/commonTest/kotlin/configurators/AdminRoutingsConfiguratorTest.kt) and [verification guidance](README.md#verification-commands-and-evidence) |
| BOOK-97 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected product state and transition IDs are both empty sets. The shared booking decoder preserves the existing route outcomes. | [Booking endpoint contract](features/booking/README.md#routes) · [Acceptance and model maintenance contract](agents/FEATURE_ACCEPTANCE.md#model-maintenance-and-change-records) | BOOK-E01 records the baseline JVM run, BOOK-E02 records the final JVM run, and BOOK-E03 records the served browser and classifier checks. Detailed evidence is kept with task progress. [Booking verification](features/booking/server/README.md#verification) · [Browser gate](README.md#served-web-browser-verification) |
| CUR-99 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected state IDs `[]` and transition IDs `[]`. The private currency cache refactor preserves product actions, routes, guards, durable effects and the existing navigation relationships. | [Issue 99](https://github.com/InsanusMokrassar/WishlistApp/issues/99) and [currency feature guide](features/currency/README.md) | CUR-99-CK01–CK05. [Refresh implementation](features/currency/server/src/commonMain/kotlin/services/OpenExchangeRatesService.kt) and [server regression tests](features/currency/server/src/commonTest/kotlin/services/OpenExchangeRatesServiceTest.kt) |
| EMAIL-101 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. The affected state and transition ID sets are both empty. Email and Deeplinks are unmodeled. The existing owner verification flow uses one address decision before and after delivery. | [Email feature and verification flow](features/email/README.md#architecture-notes) and [server module](features/email/server/README.md) | Task evidence is recorded under `EV-101-KDOC`, `EV-101-EMAIL-JVM`, `EV-101-WEB`, `EV-101-BUILD` and `EV-101-POSTGRES`. [Verification setup](README.md#verification-commands-and-evidence) and [browser gate](README.md#served-web-browser-verification) describe the checks. |
| FILES-102 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected modeled state IDs `{}` and transition IDs `{}`. Upload, file reading and avatar journeys retain their entry points, guards and outcomes. | [Files feature and module guides](features/files/README.md) and [navigation model guide](docs/acceptance/README.md) | FILES-CK01–05 and FILES-E01–04 record build, runtime, platform and source verification. Served Chromium covers startup, public browsing and registration, while a separate HTTP probe covers Files operations. Native checks cover compilation, assembly and automated tests. Complete browser image and live native picker journeys were not observed. |
| DL100 | Baseline `a1e44a64fa5d6b7a5076779d70053be759491779`. Affected state IDs `[]` and transition IDs `[]`. Private scan helper extraction preserves existing states, transitions, guards, redirects and persisted effects; Email and Deeplinks journeys remain unmodeled. | [Issue #100](https://github.com/InsanusMokrassar/WishlistApp/issues/100) · [Deeplinks storage contract](features/deeplinks/README.md#architecture-notes) | DL100-CK01, DL100-CK02 and DL100-CK06 cover implementation, paired PostgreSQL paging and documentation/navigation review. The supplied checks also cover baseline and candidate build, focused JVM suites and served Chromium smoke; these do not model the unmodeled journeys. [Repository tests](features/deeplinks/common/src/jvmTest/kotlin/repo/ExposedDeepLinksRepoTest.kt) · [Verification setup](README.md#verification-commands-and-evidence) |
| ROL-103 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. The affected modeled state and transition ID sets are both empty. The internal startup extraction preserves the role outcomes, routes, guards and side effects used by the unmodeled registration, login, wishlist and administration journeys. | [Roles feature and startup contract](features/roles/README.md#architecture-notes) and [navigation model guide](docs/acceptance/README.md) | ROL-ARC-01–ROL-ARC-04 and ROL-DOC-103-01–ROL-DOC-103-02. Focused JVM, full build, PostgreSQL lifecycle, graph and link results are recorded with task progress. |
| SAMPLE-104 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected modeled state IDs: empty set. Affected modeled transition IDs: empty set. The shared Sample contract and route constants were refactored without changing UI, navigation, startup or the authenticated endpoint. Sample remains a registered reference view. Stock clients start the main scaffold. | [Issue #104](https://github.com/InsanusMokrassar/WishlistApp/issues/104) and [Sample feature](features/sample/README.md). No new accepted navigation model. | SAMPLE-104-ABI, SAMPLE-104-HTTP, SAMPLE-104-UI, SAMPLE-104-BUILD, SAMPLE-104-WEB |
| ISSUE-105 | Baseline `86a4a3e2c59332f19489b0e844d4cdedd9ddb70d`. Affected state IDs are `[]` and affected transition IDs are `[]`. The private loader handles user directory refresh inside the ViewModel. The sidebar opens the dashboard, and the interactor handles row and section navigation. | [Admin Panel UI ownership](features/ui/adminPanel/README.md#architecture-notes). Plan criteria `ARCH-105-01`, `ARCH-105-03`, and `ARCH-105-04`. | `E-105-STATIC` and `E-105-R2-PLATFORMS` cover source comparison and focused lifecycle and callback checks. |
| AUTH-106 | Baseline `731aa34fca759c7e364494cdffd55740173c9d9d`. Affected modeled state IDs `[]` and transition IDs `[]`: the account journey remains unmodeled, and shared private request handling preserves guards, outcomes, callbacks, persistence and navigation. Neighboring scope: login, authorized and pending registration, failure, restoration, logout and public browsing. | [Issue #106](https://github.com/InsanusMokrassar/WishlistApp/issues/106) · [UI Auth ownership and lifecycle](features/ui/auth/README.md#architecture-notes); plan IDs ARCH-106-01–05, DES-106-01–05 and DUP-106-01–05. | Task evidence: `round-002/paired-assertion-evidence.json`, `round-002/paired-auth-evidence.json`, `round-003/sidebar-parity-evidence.json`, `round-002-candidate-verification.json` and `round-002/navigation-impact.json`. Paired ViewModel and Chromium probes, PostgreSQL integration cases, build and platform source inspection cover the bounded scope; interactive native focus and IME remain unobserved. [Verification setup](README.md#verification-commands-and-evidence). |
| BOOK-107 | Baseline `1ab53c37bed6b4213a9342c17d8c19527899c37f`. Affected modeled state IDs `[]` and transition IDs `[]`. The private booking action extraction preserves the inline host, guards, callbacks, navigation outcomes and persisted effects. Reservations remain outside the modeled graph. | [Issue #107](https://github.com/InsanusMokrassar/WishlistApp/issues/107) · [Booking UI action behavior](features/ui/booking/README.md#action-behavior-and-verification) | B107-CK01–B107-CK05 cover controlled action and lifecycle checks, caller parity, build and browser gates, and documentation/navigation review. Task evidence includes `round-001/booking-action-assertions.json`, `round-003/booking-style-equivalence.json` and `round-003-candidate-verification.json`. Chromium smoke covers startup and authentication. The Android fixture remounts the item control after recreating the test activity in Robolectric. |
| WL-114 | Baseline `14594f2d3b1e97ab2242d9bef7750899398a21b7`. Affected modeled state IDs `[]` and transition IDs `[]`. The wishlist journey remains unmodeled; private publication extraction preserves destinations, guards, callbacks, ordering and visible state. | [Issue #114](https://github.com/InsanusMokrassar/WishlistApp/issues/114) · [Wishlist UI ownership](features/ui/wishlist/README.md#architecture-notes). Plan IDs `ARCH-114-01`, `ARCH-114-02`, `ARCH-114-03`, `DES-114-05`, `designer/DES-114-02`. | Paired focused tests cover the original eight cases on JVM and JS; a separate paired multi-row ViewModel probe covers public-owner order. A served Chromium probe covers anonymous public-owner HTTP 200, two headings and zero protected own-list requests. Evidence IDs `paired_wishlists_order_probe`, `paired_served_web_probe`, `security/served-public-positive-control`; detailed results are with task progress. Native rendering and pixel parity were not observed. [Focused tests](features/ui/wishlist/src/commonTest/kotlin/ui/WishlistsListViewModelTest.kt) · [Verification setup](README.md#verification-commands-and-evidence). |
