# Feature acceptance contract

An accepted plan must contain the substantive records defined here in full.
Include a check for each observable expectation. Before editing, register the
combined criteria, their origins and mandatory or advisory status. Distinguish
the round's agreed items from those blocked by unresolved decisions. Independent
agreed work can proceed.

Keep the accepted plan, register, change-impact records and executed evidence with the progress records in [the task workspace](PROTOCOL.md#task-progress-location). Use the common [graph of navigation](../NAVIGATION.md) and its owning records to describe the current product. The final documentation step applies accepted navigation changes after implementation review.

## Accepted feature plan

Supply stable feature-prefixed IDs for requirements (`EX-R01`), scenarios
(`EX-SC01`), states (`EX-ST01`), transitions (`EX-T01`), criteria (`EX-C01`), checks
(`EX-CK01`) and evidence (`EX-E01`). IDs survive revisions; never reuse a retired ID
for different behavior. Every section below is required, with concrete reasons for
non-applicable items and explicit unresolved decisions.

1. **Requirements:** observable outcomes, scope/exclusions, invariants, affected
   existing behavior, dependencies, confirmed operator decisions and remaining
   questions. An outstanding mandatory decision blocks the affected item and
   final acceptance. Record the affected IDs so independent work can proceed.
2. **Scenarios:** actor, authentication/permissions, initial application/data state,
   context, action/event sequence, guards, expected navigation/UI, persisted data
   and side effects, forbidden outcomes, and requirement/transition IDs. Include
   normal, boundary, denied, failure, recovery and adjacent regression scenarios
   where applicable; justify exclusions individually.
3. **UI criteria:** initial, loading, empty, success, error and disabled states;
   feedback, layout/spacing/colors, responsive constraints, keyboard/focus and
   accessibility expectations, and consistency with the existing design. Record
   measurable criteria or an approved design reference rather than “looks right.”
4. **Platform matrix:** named Web browsers/versions/viewports and Android/Desktop
   targets, each criterion's applicability and rationale. Web evidence does not
   prove native or other-browser behavior. A non-UI change can exclude visual and
   platform checks with specific reasons.
5. **Check specifications:** criterion/transition IDs, method (unit, integration,
   served-browser end-to-end, visual comparison or approved manual inspection),
   test location/name, assertions, commands, prerequisites, fixtures/data, runtime
   and isolation/cleanup. Specify fresh execution when required and identify
   checks that need manual inspection. Register the responsible reviewer, criteria
   and reference before implementation. Replacing operator-required automation
   with manual coverage needs the operator's recorded decision.
6. **Evidence requirements:** expected reports/assertions, relevant screenshots and
   traces, tested source revision plus any working-tree delta, environment identity,
   actual command/exit status/counts, artifact locations and limitations. Distinguish
   fresh/cached execution, automated/manual evidence, and local/hosted CI evidence.
   An absent test report is not zero failures; `UP-TO-DATE` is not fresh execution.
7. **Traceability:** each requirement → scenario/state transition → expected result
   and criterion → specified check/approved inspection → recorded evidence. Record
   gaps explicitly; generic startup coverage does not cover a new business journey.

## Graph representation and authority

The common [graph of navigation](../NAVIGATION.md) is the required shared model
entry point for every change. Its Mermaid `flowchart` contains the accepted
modeled states and transitions, organized into feature subgraphs, alongside
explicitly unmodeled overview relationships. Its navigation index links detailed
product navigation models at `docs/acceptance/features/<feature-id>.md`. Each model contains
its scope and complete state/transition records using the same IDs. The records
are authoritative for expectations; the common diagram is their navigation
projection. Optional detailed diagrams cannot replace the common graph or define
independent IDs or conflicting shared-state expectations.

Each modeled edge label includes its transition ID and short action/result plus
`implemented`, `partial` or `TBD` realization status. Its matching root index entry
links the owning record and includes responsible implementation hyperlinks or
descriptive `TBD`. The realization fields must agree with the detailed record.
Detailed guard/side-effect text may stay in the referenced record. Conflicting
state, action, guard or realization annotations are model drift. Record the
separate conformance status and stable check/evidence IDs in the common index and
owning record. Keep executed check artifacts in the task workspace. Link to
shared evidence only when its destination is accessible to the intended readers.

The common graph also describes major journeys, shared states and cross-feature
relationships. Mark every unmodeled area explicitly. An overview relationship is
not an accepted transition or evidence of coverage. Add detailed models when
behavior changes, rather than modeling every existing journey now. Link shared
states to their owning model; do not copy contradictory definitions into features.

Each **state record** identifies its stable ID, user-visible state, relevant
authentication/authorization, data/loading context and invariant IDs. Describe only
context that changes the affected behavior, avoiding a Cartesian product of all
application variables. Make asynchronous waiting, success and failure explicit
where needed. Loops, retry and back navigation are directed transitions, not
duplicated tree branches.

Each **transition record** contains:

- Stable ID, source/target state IDs and owning feature/model reference.
- Triggering user action or asynchronous event, actor/context, preconditions and
  guards, expected observable result, persisted changes/side effects and forbidden
  effects. Denied and recovery paths have separate IDs when outcomes differ.
- `implementation_status=implemented|partial|TBD|not_applicable` and realization
  references. Link the files and named symbols responsible for UI/navigation,
  business rules, authorization and persistence as applicable; identify the reviewed
  revision (permalinks are preferred). A link proves a location, not correct behavior.
  For `TBD` or `partial`, describe the exact missing behavior and planned location;
  bare `TBD`, a nonexistent symbol or a speculative link cannot stand in for work.
  Use `not_applicable` only for a concrete reason, such as an environmental event
  requiring no application code; the expected outcome still requires evidence.
- Observed conformance status and stable check/evidence IDs matching the common
  index. Mark missing evidence as unverified.

In the task register, map each affected transition to requirement, scenario,
criterion and check IDs. Record coverage and its rationale, check/evidence
references and conformance status separately from realization. A transition can
be implemented and still await verification.

The accepted plan identifies the common graph's baseline revision, complete
affected records, required coverage set and any intended edits to `NAVIGATION.md`
and supporting models. Plan the root change-impact entry for each delivered change.
With no navigation impact, record an explicit empty affected ID set, reason and
applicable documentation checks. Inside
step files, encode structured records using the full AML-HIP block structure and
self-check from shared `AGENTS.md`; do not put
Markdown tables, JSON/YAML records or Mermaid data blocks there. Keep Mermaid in
the repository model or an explicitly allocated supporting artifact outside step
files. The report's complete AML-HIP records preserve self-contained expectations
even when a diagram is unavailable. Outside step files, readable Markdown records
and Mermaid are permitted; no custom parser is required.

## Model maintenance and change records

Before each implementation increment, identify the accepted model revision and
its affected transition/criterion IDs. The accepted scope includes changed transitions
and invariants plus relevant incoming/outgoing transitions and neighboring
regression paths, with a reason for inclusion/exclusion. Enumerate the bounded set;
never claim every possible application path has been covered.

Before every change, consult the common navigation graph. Record the stable change
ID, baseline, affected IDs, concrete reason and plan/check/evidence references in
the task workspace, using an explicit empty ID set for an unaffected graph. Review
any proposed graph and model delta against the implemented navigation and run the
registered behavior checks during the implementation round. Record which checks
actually ran against the IDs and keep other conformance evidence unverified.

For every delivered change, final documentation updates `NAVIGATION.md` with a
substantive change-impact entry. Include the stable change ID, baseline, affected
IDs or explicit empty set, concrete reason and plan/check/evidence references.
Use stable repository or approved delivery links for shared references and cite
task-local evidence by ID. Keep detailed evidence in the task workspace.

For accepted navigation changes, also update the shared states, edges, index
entries, overview relationships and owning records together. Replace completed
realization `TBD` entries with actual revision/symbol links. With an explicit
empty affected set, use the change-impact entry and retain the modeled graph.

For final documentation, compare the affected graph, index and detailed records
for missing or duplicate IDs, differing endpoints, conflicting guard/action
annotations and stale realization or conformance status. Verify that `NAVIGATION.md` changed against the
supplied baseline and that its change-impact entry matches the accepted scope.
A timestamp alone supplies no impact evidence. Record the observed checks and link validation in the task
workspace. Tests or evidence explicitly name the IDs they cover. Use mechanical
checks for ID uniqueness, endpoints and reference completeness where available.
Review the records and diagram directly when no structural checker is available.
Verify semantic scope, guards, visual intent and conformance with the specified
test or inspection evidence.

Keep expectations fixed when adding code links or execution evidence. For a proposed
replacement of an infeasible role-defined requirement, record the original ID,
owner, rationale, replacement check and preserved intent in the next pre stage.
Verify the replacement in the new round. Changing an operator-owned requirement
requires an explicit operator decision. Preserve all earlier
expectations and actual outcomes. Maintain the common graph's overview when
feature boundaries or cross-feature relationships change.
Retired IDs retain a supersession reference. Historical task reports and accepted
snapshots remain untouched; repository models record the current accepted scope.

## Visual references and baseline approval

Identify the approved reference or explicit visual criteria for every applicable
state/viewport. Unaffected existing screens can supply regression references;
existing output cannot silently define intent for a new feature. For comparisons,
specify browser/viewport/device scale, fonts, fixture data, animation/time/network
conditions, dynamic-content treatment, comparison method and justified tolerances.
Include reference/candidate/diff artifacts when the method requires them.

Use versioned mockups supplied before implementation to propose visual criteria.
Record the author, scope, acceptance IDs and reference revision. Initial baselines
and intentional updates require recorded operator approval or review under an
explicitly operator-approved design process. Record who approved the reference,
its version and scope, the rationale and the decision evidence. Honor existing
operator-owned designs and obtain the design owner's approval for intentional
changes. A screenshot captured from the new implementation starts as an
unapproved candidate, including after a failing comparison. Generating it or accepting it as an agent cannot approve it. Missing
references, insufficient automation or an unavailable reviewer require an explicit
handling decision; screenshot capture, DOM visibility and failure traces alone do
not establish visual correctness. Manual inspection records reviewer, date,
revision/environment, exact criteria and observations, and its approval reference.

## Execution and conformance records

For every required criterion/transition, retain the planned check, actual method,
execution identity, evidence links, assertion result and limitations. Use explicit
check outcomes `PASSED`, `FAILED`, `SKIPPED`, `UNAVAILABLE`, `UNVERIFIED` or
`NOT_APPLICABLE`; planned checks start `UNVERIFIED`. Explain each skipped,
unavailable or not-applicable item. A screenshot without the required comparison or
approved inspection remains `UNVERIFIED`.

Report required, checked, failed, skipped, unavailable and unverified sets by ID,
including relevant invariants, UI criteria and platforms. A transition with several
required criteria is satisfied only when all applicable checks have sufficient
evidence. Preserve original outcomes when an operator grants a scoped exception;
attach the exact decision, affected IDs, rationale and residual limitation instead
of relabeling an unexecuted check as passed. Other criteria, role score gates and
input isolation still apply.

Unconditional implementation acceptance requires all mandatory decisions
resolved, all required transitions realized, all mandatory checks passed with
the required evidence at the delivered revision, approved visual baselines or
inspections where applicable, and
conformance to the unchanged accepted expectations. `partial`/`TBD` on a required
transition or an unjustified exclusion blocks completion. A build or green CI
badge proves only the checks actually executed. Stale evidence requires a recorded
compatibility justification and is insufficient when fresh execution is mandatory.
Before delivery, complete final documentation and check the root change-impact
entry. Update the common graph and owning records when accepted navigation changes.

Any failed, unavailable, skipped or unverified item that remains mandatory for
this revision yields `BLOCKED` unless the operator grants a scoped exception.
Return blockers with the implementation evidence for review and reconsideration next round.
An accepted result with an operator exception
is `ACCEPTED_WITH_APPROVED_LIMITATIONS`, never unconditional `ACCEPTED`; enumerate
the scoped limitations in the final result. Evidence proves the bounded scope and
tested platforms only, not bug-free software, exhaustive paths or aesthetic quality
from a green mechanical run.

## Focused contract checks

These review scenarios describe the acceptance contract. Apply the rules to actual supplied records and cite the
observed evidence; keep hypothetical walkthroughs distinct from executed tests.

| Input condition | Required disposition |
|---|---|
| Every required transition is realized and checked; visual approvals and necessary decisions are present | `ACCEPTED` for the explicitly bounded implementation scope; finalize documentation for delivery |
| Build and startup smoke pass; changed save/reload transition has no scenario-specific evidence | `BLOCKED`; missing feature coverage remains visible |
| Required transition has implementation links but its behavior failed or was not tested | `BLOCKED`; realization links cannot substitute for conformance |
| Required transition is `TBD` or partial with a description of remaining work | Valid planning record; `BLOCKED` at completion |
| Required check was skipped without a concrete applicability reason or operator exception | `BLOCKED`; an agent-created waiver is invalid |
| Required browser/platform check cannot run on the host | `UNAVAILABLE`; `BLOCKED` without a scoped operator exception |
| New implementation screenshot is installed as a baseline by an agent without recorded approval | `UNVERIFIED`; `BLOCKED` even if the comparison then passes |
| Screenshot is captured but no specified comparison or approved inspection occurs | `UNVERIFIED`; capture is diagnostic evidence only |
| A failed transition's expected result is changed without a newly accepted decision | `BLOCKED`; retain the failure and original expectation |
| Report has old XML or cached output when the plan requires fresh execution | `UNVERIFIED`; `BLOCKED` until fresh proof exists |
| Documentation-only change excludes UI/browser/native checks because no application behavior or rendering changes | `NOT_APPLICABLE` with that rationale; record impact in the task workspace and run applicable documentation checks |
| Operator explicitly excepts one unavailable viewport check; all remaining requirements pass | `ACCEPTED_WITH_APPROVED_LIMITATIONS`; retain the unavailable outcome and decision; other viewport checks remain required |
| Mermaid and transition records disagree or omit a required ID | `BLOCKED`; resolve drift without silently changing accepted intent |
| Implementation and checks are accepted, and the common graph omits affected navigation | Final documentation updates the common graph and owning records before delivery |
| Documentation or test-only change has no navigation impact | Add the root change-impact entry with the empty affected ID set and rationale, and keep detailed checks with task progress |

See the [generic proposed example](examples/feature-acceptance.md) for the record
format, planned fixtures, realization links/`TBD`, UI checks and coverage limits.
