# Navigation model guide

Consult the [client navigation diagrams](../../NAVIGATION.md) before every
change. Keep detailed expectations, stable state and transition IDs, links to
responsible symbols or descriptive `TBD`, and conformance status in the owning
feature records under `features/<feature-id>.md`. Link shared states to their
owning records. Keep registers, change-impact entries and executed checks with
[task progress](../../agents/PROTOCOL.md#task-progress-location). The
[feature acceptance contract](../../agents/FEATURE_ACCEPTANCE.md) defines the
record format and evidence requirements.

## Client navigation diagrams

Keep `NAVIGATION.md` limited to fenced Mermaid `flowchart TB` diagrams. Use
one diagram per UI client, named with Mermaid's `title` front matter.
Review each affected UI module and the client wiring. Trace the launcher,
registered views, mounted slots, action handlers, stack operations and
supported route restoration. Include screens and transitions reachable from
the stock client. A registered sample or a platform renderer with no entry
path does not create an edge.

For Web, check the restored stack in
[the URL navigation repository](../../client/src/jsMain/kotlin/UrlNavigationConfigsRepo.kt).
Check stack actions such as returning to the previous entry in
[the shared client bindings](../../client/src/commonMain/kotlin/ClientPlugin.kt).

Declare every node before the first edge. Immediately above each node, add a
Mermaid comment containing the fully qualified Kotlin symbol and its complete
repository-relative source file path, including the extension. For a dynamic
destination such as the previous stack entry, reference the applicable config
type or handler and label the destination by its role. Group edges by source
with a blank line between groups. Label each edge with the action or event and
any condition that determines the destination.

Use `A -- "Click Open" --> B` for a push and
`B -. "Click Back" .-> A` for a pop. Use
`B -- "Click an ancestor breadcrumb" --x A` for drops, including a reset
or replacement that discards a stack entry. Use a thick arrow such as `A == "Click Sign in" ==> B` for an in-place UI
change, such as showing or dismissing an auth dialog.
Check source references, declared endpoints and Mermaid parsing before delivery.

The [wishlist creation example](../../agents/examples/wishlist-acceptance.md)
shows a proposed acceptance record. The
[browser gate guide](../../README.md#served-web-browser-verification)
describes the existing smoke checks.
