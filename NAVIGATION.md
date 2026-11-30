# Graph of navigation

This is the common graph of navigation. Consult it before every change under the
[feature acceptance contract](agents/FEATURE_ACCEPTANCE.md). For accepted navigation
changes, final documentation synchronizes the shared Mermaid graph, the transition
index and the owning feature records using stable IDs. Record per-task navigation
impact and conformance evidence with [task progress](agents/PROTOCOL.md#task-progress-location).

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
labels include the transition ID, action/result and realization status. Keep the
associated check references and observed conformance with task progress. Compare
the index, shared diagram and owning records before delivery when navigation
changes. Retired IDs retain their supersession references.

The [wishlist creation example](agents/examples/wishlist-acceptance.md) is a proposed
plan, not an accepted model to import. Reservations, email/deeplinks and native
journeys remain unmodeled; omissions are not coverage assertions. The existing
served Chromium smoke checks provide limited regression coverage, as described
in the [browser gate guide](README.md#served-web-browser-verification).

## Change impact records

The table preserves impact records from the previous workflow. For new work,
record the change ID, baseline, affected IDs or explicit empty set, rationale and
plan/check/evidence links with [task progress](agents/PROTOCOL.md#task-progress-location).

| Change/chapter | Baseline and navigation impact | Plan/model references | Checks/evidence |
|---|---|---|---|
| FW-89 | Follow-up to `0139bb8f79502bd8572e2cba75d678720949cebf`; affected product state/transition IDs: none. Framework documentation now requires this common root graph for every change; application behavior and the unmodeled journey relationships are unchanged. | [Acceptance and maintenance policy at the migration baseline](https://github.com/InsanusMokrassar/WishlistApp/blob/12d982087e6f15d7265a8dffb7923b379169a470/agents/FEATURE_ACCEPTANCE.md#model-maintenance-and-chapter-lifecycle); no new accepted product model | [Navigation and link verification report](agents/task/06.10.2026_11.18.46-d35d6394-197a-420c-8802-386c64079081/002-root.md) |
