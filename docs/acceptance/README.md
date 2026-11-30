# Navigation model guide

The common [graph of navigation](../../NAVIGATION.md) lives at the project root.
Consult it before every change. This directory holds the feature records behind
the shared Mermaid graph and transition index. Final documentation adds an impact
entry to the common graph for each delivered change and updates both graph and
owning records for accepted navigation changes.

The [feature acceptance contract](../../agents/FEATURE_ACCEPTANCE.md) defines the
authoritative record format, evidence and maintenance policy. Add accepted feature
records at `features/<feature-id>.md`, link them from the root graph and include
their states/transitions in that graph with matching stable IDs. Link shared states
to their owning records. Include links to responsible implementation symbols or
descriptive `TBD`. Match any detailed diagram to the common graph. Keep registers,
change-impact details and executed check artifacts with the configured
[task progress](../../agents/PROTOCOL.md#task-progress-location). Record
conformance status and stable check/evidence IDs in the owning record and common
index so they remain available in a fresh checkout.

The [wishlist creation example](../../agents/examples/wishlist-acceptance.md) is a
proposed plan, not accepted product navigation or proof of execution. The root
graph identifies unmodeled journeys and coverage limits. See the
[browser gate guide](../../README.md#served-web-browser-verification) for existing
smoke-check setup and evidence.
