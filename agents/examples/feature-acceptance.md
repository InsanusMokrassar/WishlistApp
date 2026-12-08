# Proposed generic acceptance example

This hypothetical entity editor is proposed, BLOCKED and unexecuted. It defines no existing template CRUD or accepted product navigation. [The contract](../FEATURE_ACCEPTANCE.md) governs records. Store a real task's plan, checks and results in its configured progress workspace. For accepted navigation changes, update the affected [client diagrams](../../NAVIGATION.md) and the owning records under `docs/acceptance/features/`.

## Requirements and scenarios

EX-R01 requires authorized create/save/reload to preserve exact identity/content. EX-R02 forbids denied mutation. EX-R03 requires draft retention after a known pre-commit rejection and explicit retry after fault removal. EX-R04 forbids assuming duplicate-safe retry after an ambiguous post-commit response loss without reconciliation/idempotency proof. EX-SC01 covers authorized draft/save/reload; EX-SC02 covers denied save with unchanged persistence; EX-SC03 covers known pre-commit error/retry; EX-SC04 covers ambiguous post-commit failure/reconciliation. Scope includes entry/exit and these adjacent regressions; unrelated entities/platforms need independent applicability decisions.

## State and transition records

Every state is owned by the proposed entity editor. EX-ST01 is editable draft with no persisted entity; EX-ST02 is saving with repeat submission disabled; EX-ST03 is committed identity/content; EX-ST04 is denial without mutation; EX-ST05 is known pre-commit error with retained draft; EX-ST06 is ambiguous commit requiring reconciliation.

| Transition | Endpoints | Guard and observable result | Criterion/check |
| --- | --- | --- | --- |
| EX-T01 | EX-ST01 → EX-ST02 | Authorized explicit save; disabled repeat submission | EX-C01 / EX-CK01 |
| EX-T02 | EX-ST02 → EX-ST03 | Confirmed commit; exact identity/content | EX-C02 / EX-CK02 |
| EX-T03 | EX-ST03 → EX-ST03 | Reload retrieves same committed content | EX-C03 / EX-CK03 |
| EX-T04 | EX-ST01 → EX-ST04 | Denied save; no persisted side effect | EX-C04 / EX-CK04 |
| EX-T05 | EX-ST02 → EX-ST05 | Known pre-commit rejection; retained input/error feedback | EX-C05 / EX-CK05 |
| EX-T06 | EX-ST05 → EX-ST02 | Fault removed; explicit retry only | EX-C06 / EX-CK06 |
| EX-T07 | EX-ST02 → EX-ST06 | Ambiguous response loss; reconciliation without unsafe duplicate | EX-C07 / EX-CK07 |

All implementation_status values are TBD; all conformance is UNVERIFIED. Planned realization locations are a future editor View/ViewModel, capability service, authorization route guard and persistence repository. Descriptions are deliberate TBD locations, not links to invented existing symbols. EX-E01–EX-E07 reserve planned evidence identities; no artifacts exist.

## Check and decision specifications

EX-CK01–EX-CK03 plan served-browser and repository-backed integration assertions for visible saving feedback, commit and reload of exact identity/content. EX-CK04 plans exact origin/method/path/status/count denial plus persistence before/after comparison. EX-CK05/06 plan deterministic pre-commit rejection, input retention and successful explicit retry after recovery. EX-CK07 plans post-commit response loss/reconciliation; duplicate-safety needs independent proof. All checks require disposable data, fresh contexts and independent cleanup; future locations/commands remain descriptive TBD. Generic smoke/build or denial-only evidence cannot prove successful save/reload.

The future platform matrix must choose browser/version/viewports and Android/Desktop applicability with reasons. Initial/loading/empty/success/error/disabled, focus/keyboard/accessibility/responsive and visual criteria need explicit measurable intent or approved references. No visual baseline or manual handling is approved here. Mandatory decisions and executions are pending, hence BLOCKED. Evidence must record revision/delta, exact commands/exits, environment, fresh assertion names/counts and safe artifact paths. Exact operator exceptions preserve original outcomes/IDs and yield ACCEPTED_WITH_APPROVED_LIMITATIONS; planned checks never become PASSED through an exception.
