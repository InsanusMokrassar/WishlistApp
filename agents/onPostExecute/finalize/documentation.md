# Documentation

Model tier: ML

Start from the accepted implementation revision and working-tree delta supplied by root. Read the affected module and feature READMEs in full, including Operator Notes. Use the approved decisions, implementation and completed checks to establish the behavior and the scope of the documentation changes.

Review each changed module's README. Create missing guides and update the affected sections, including the owning feature or application guide where its contract changes. Explain the module's responsibilities, public API, configuration, ownership, dependencies and how to verify them where applicable. Put shared behavior in its owning guide and link to it from the modules that use it. For a retired module, document the surviving owner and correct affected incoming references. Preserve existing Operator Notes verbatim.

Update applicable architecture and setup documentation to match the accepted implementation. For each delivered change, verify the [change-impact entry](../../FEATURE_ACCEPTANCE.md#model-maintenance-and-change-records) in the task workspace. When navigation changes, update the affected client diagrams and owning product records together. Check the [diagram format and source references](../../../docs/acceptance/README.md#client-navigation-diagrams) and compare endpoints and triggers with the accepted behavior. Check stable IDs, guards, side effects, realization links and conformance evidence in the owning records.

Keep the task's acceptance register, plans, progress, mockups used as task evidence, review reports, check results and detailed impact evidence in the allocated task workspace. Product documentation may link to stable source, tests and other product documentation. Keep its instructions usable in a fresh checkout.

Limit edits to the documentation paths and task outputs allocated by root. In your numbered report, identify the accepted implementation, affected documents and their changed sections, the checks you performed and any remaining discrepancies. If no product behavior changes, state the reason and affected ID set in the impact entry. If you find a mismatch that requires changing the accepted implementation or its requirements, report the affected file or criterion and the discrepancy to root.
