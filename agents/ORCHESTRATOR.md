# Task rounds

The main session owns intake, dispatch, scores, handoffs and delivery. Start with one task from [root routing](SHORTCUTS.md) and allocate its [task folder](PROTOCOL.md). Give workers fresh contexts without parent history. Roles may work concurrently or in batches when capacity is limited. Give all participants of a stage the same baseline and completed inputs. Never pass peer work from that stage, including via directory searches, Git history or chat.

## Delivery time and missing evidence

For a bounded task with ready inputs, aim to hand off a verified revision within 48 elapsed hours. Record assignment and input readiness separately. From readiness, check progress at 30 minutes for triage, 2 hours for a plan and initial review, 4 hours for an executable slice, 24 hours for implementation, 36 hours for mandatory checks and 48 hours for independent review, corrections and handoff. At a missed milestone record the affected requirement, blocker, owner, next action and revised estimate in the current task record. If the scope needs several increments, retain the parent's integration checks. Report elapsed time from assignment to reviewable handoff, identifying operator, dependency and runner waits inside that interval. Record the subsequent merge and its waiting time separately under the [Git delivery rules](GIT.md).

Use one plan and consolidate corrections after the independent first assessments. Continue discussion of the same design question only when a new decision, discriminating evidence or a material requirement change can advance it. Check this before another hour or an additional round. Otherwise, assign a bounded check for the missing fact or record the owner and condition for resumption. Record the question, owner, authorized source or disposable fixture, permitted writes, time and attempt limits, expected distinguishing observation and cleanup. Start with read-only inspection. Log the actual result and cleanup, including an inconclusive outcome. The normal independent review verifies the evidence for closure. If the check cannot proceed, record the prerequisite, its owner and the condition for resumption.

These milestones use the pinned roster, score thresholds, mandatory checks and repeat-finding consultation below. When resuming an existing task, carry forward the original criteria, evidence, decisions, open findings, consumed attempts and any tighter limits. Reference the existing register and primary results in the handoff. Apply a process change to the remaining work and preserve the dated records of completed rounds.

## Before round one

1. At the intake revision run `python3 scripts/task_scores.py roster` and save the result as `roster.json` in the task folder. Each top-level Markdown filename stem in `agents/onPreExecute/` or `agents/onPostExecute/` is a scored role ID. The roster maps those IDs to the model tiers declared in the role files. Launch each assessment, pre role and reviewer on its own declared tier. A matching stem identifies the same specialty in both stages. Pin the scored and final documentation role files, linked shared contracts in `agents/roles/`, applicable topics in `agents/patterns/`, model tiers and stage instructions for this task. Keep a root-owned copy of the intake scorer at `TASK_DIR/task_scores.py` and use that copy for subsequent commands.
2. Before dispatching any first-round pre role, launch each post reviewer in the roster, including `call-chain`, in a separate worker context for its initial assessment. Each reviewer independently reports its domain importance (weight) and target quality on a 0–10 scale with reasons. A role outside the task reports zero for both values. Exclude its ID from both stages for the rest of the task. Positive weights and targets are in [1, 10].
3. Retain each initial assessment with its author, rationale and observable evidence expectations. Supply these completed expectations to the pre roles and coder from round one, preserving their source and any operator-owned criteria. Each reviewer also receives its initial assessment and any later target adjustments with every review. Record the numeric values each post reviewer reported, including exclusions, in `targets.json`. Run `python3 TASK_DIR/task_scores.py targets TASK_DIR`. It computes the initial weighted target, Σ(weight × target) / Σ(weight). Weights stay fixed. Missing assessments or no active reviewer need a corrected assessment or operator decision before coding. An empty electorate cannot accept work.

## Each round

1. **onPreExecute** — Dispatch each active pre role independently with the task, baseline, its own specialty and any previous criteria or mockups it produced. Include the completed review, blocker dispositions and any operator feedback on the result. Each supplies requirements, advisory recommendations, observable acceptance checks and its own implementation complexity. Collect the entire set before the coder sees it. No discussion, peer drafts or voting. A pre-only role may declare itself outside scope with complexity zero in round one. Preserve all original attributions when proposals overlap.
2. **execute** — Record the estimates in the round's `complexity.json`. Run `python3 TASK_DIR/task_scores.py model TASK_DIR ROUND` and launch **one** coder with the resulting tier. Supply all current pre reports and artifacts, the task, any superseded criteria and the entire previous completed review. Before editing, the coder records the acceptance criteria, distinguishes advice, and maps each required result to a check. Then it implements, verifies, and hands off the revision/diff, register, evidence and blockers. A blocked check still goes to review. Conflicting mandatory criteria stay visible as blockers while independent work proceeds.
3. **onPostExecute** — Launch each active post reviewer in a separate worker context. Give each reviewer its own current target, the same exact delivered revision/diff, original task, pre requirements and advice, coder register, actual evidence, blockers and relevant prior review. Each independently scores quality, explains the score, dispositions blockers in its domain and may address recommendations to any pre role for the next round. Preserve post-only findings even when no pre role shares their name. Root routes such findings to the responsible pre role or directly into the coder's next register. See [stage duties](STAGES.md).
4. **Decide** — Collect exactly one review per active post role on the same revision. In `review.json`, record each reviewer's open blockers and advisory comments under `findings`, using an empty list for a reviewer with none. Use the same ID when wording or severity changes but the underlying problem and affected outcome are the same. Record reissued findings and exclude historical mentions or confirmations of closure. Reconcile the register and list all open mandatory items in `unresolved`, including new blocking findings, conflicts and replacements awaiting verification. Run `python3 TASK_DIR/task_scores.py review TASK_DIR ROUND`. Follow `consult_reviewers` immediately when returned. For acceptance, each quality score must reach its own target and the **unweighted mean quality** must reach the **weighted mean of the current targets**, using unrounded values. All mandatory acceptance items must be accounted for.
5. **Continue or finalize** — On `next_round`, give the pre roles the completed review, consultation reports and decisions, target changes and remaining work. Use their new estimates to select the coder and include the same consultation evidence in its assignment. On `ready_for_delivery`, start [final documentation](#final-documentation) on the accepted implementation.

A reviewer may revise **its own** target by at most one point per round, within [1, 10], with a reason grounded in scope or available tools. The change recorded in its review takes effect next round. The current result is judged against the targets fixed before its implementation. Carry unchanged targets forward and recompute the weighted target. Retrying a missing report is still the same round.

When reviewers disagree about the structure of the same application call chain, give precedence to the evidence-backed `call-chain` finding. Apply this priority to the order of calls and handoffs across layers. Record the correction and the related findings in the register. Resolve conflicts with operator-owned or other mandatory criteria under their existing rules.

When the operator requests implementation corrections after delivery, include the attributed feedback and last reviewed revision in the coder's register and the reviewers' inputs for the new round. An operator reply has its own attribution. Only findings reissued by the same post reviewer count towards that reviewer's consultation.

Supply every post reviewer with the [post-stage evidence rules](STAGES.md#onpostexecute). Allocate isolated build and fixture paths for concurrent reruns, or serialize checks such as `browserTest` that share a checkout. Capture the working-tree status and delta before dispatch and check the changes from every worker against its allocated paths before accepting its report. For workers sharing a checkout, use disjoint allocations and verify the combined delta before handing it off. This includes the coder and final documentation. Record unexpected edits or deletions, preserve them for inspection and ask the operator before restoring anything. Resolve or isolate affected changes before accepting the revision or passing its evidence to another role.

An unavailable prerequisite stays visible with its original outcome. For example, when Docker is unavailable, review can request an equivalent isolation check or reconsider a role-imposed Docker requirement next round. The pre role records the supersession and the coder verifies the revised criterion. A repository-mandated gate such as the served Web test still needs its specified evidence or an authorized scoped exception. An explicit operator requirement or operator-owned baseline needs an operator decision to change. A high quality score alone cannot dispose of a blocker.

Every previously unresolved ID stays in `unresolved` until the review supplies a `resolved` entry mapping that ID to the evidence or scoped decision that closes it. Root verifies the cited record, including any replacement criterion and its actual check. If the scores alone miss the aggregate threshold, send the gap and the reviewers' reasons to the next pre roles. If another round has no actionable work, surface the outstanding decision or prerequisite and retain the task for resumption.

## Final documentation

Once the implementation reaches `ready_for_delivery`, launch the [Documentation post role](onPostExecute/finalize/documentation.md) as a separate subagent with a fresh context on its declared model tier. Its nested role file is outside the scored roster. Run it once for the accepted result, including changes with an empty affected navigation ID set. Run this stage again for corrections limited to final documentation about an already accepted implementation.

Give the subagent the exact accepted revision and delta, affected modules, relevant approved decisions and completed evidence, the applicable documentation paths, and a numbered `NNN-final-documentation.md` report path under `TASK_DIR`. Apply the [final stage duties](STAGES.md#final-documentation). Allocate product documentation edits explicitly, including `NAVIGATION.md` for the delivered change-impact entry. Keep task process records in the configured [task workspace](PROTOCOL.md#task-progress-location).

Before delivery, root checks that the documentation reflects the accepted implementation, the changed modules are covered, `NAVIGATION.md` has the substantive change-impact entry, the links and affected navigation records agree, Operator Notes are intact and the delta is limited to allocated documentation. Record the completed report and checks in `TASK_DIR`. Resolve documentation gaps in this step. If the accepted implementation or its requirements need changing, return that work to the round workflow and finalize the newly accepted result.

After final documentation passes, use [Git delivery](GIT.md) to choose the destination. An explicit instruction to work without the operator and their review routes the result to the configured target branch. In all other cases send it to the operator for review.

## Consultation on the first repeat

When the **same reviewer** raises the **same finding in two consecutive rounds**, consult that role immediately after the second report, before delivery or another round. This includes advisory comments even when every score passes. The command groups the repeated IDs by reviewer in `pending_consultations`. A report from another role, a gap between rounds, or a retry of the same review does not count as a repeat.

Dispatch one separate consultation per listed reviewer with its pinned post-role file and model tier. Give it both reviews, the relevant requirement and its owner, what the coder already tried, the observed evidence, environmental constraints and any earlier consultation on the issue. Use the [consultation duties](STAGES.md#reviewer-consultation). Allocate a new `NNN-consult-round-RRR-ROLE.md` report in the task folder. Root records each completed role's report and its recommendation per ID in `round-RRR/consultations.json`. In this example Security raised the same comment in rounds 1 and 2.

```json
{"roles":{"security":{"report":"012-consult-round-002-security.md","outcomes":{"security/SEC-01":"defer"}}}}
```

Save each completed consultation, its verified closures and any accepted follow-up as it arrives. Rerun the same `review` command after each update. It applies the completed role's decisions immediately and returns `consult_reviewers` with only the outstanding roles until all have reported. Resume by dispatching only those roles. Keep the original review and scores. When root accepts an alternative for the current task that still needs implementation or verification, list its ID in the consultation file's `follow_up` array. It stays open in the next round. An advisory item may be deferred or closed without a further coding round when all acceptance conditions pass.

For a blocking item, record a verified equivalent result or an authorized scope decision in the consultation file's optional `resolved` map (finding ID to evidence or decision reference). A recommendation alone leaves the blocker open. Carry the selected action and any remaining limitation into the next round or operator handoff. If a role raises the issue again in the next review, the new adjacent pair qualifies and the role receives the previous consultation and its outcome.

## Score inputs

Root records initial assessments and review scores in separate JSON files outside the Markdown step reports. Preserve completed inputs. A version 2 roster requires a findings list for each active reviewer from round one. Unversioned task records remain readable. Comparison starts with the first two consecutive reviews that attribute findings to roles. `ROUND` is one-based. The example below shows the files for the first round of a server task.

When first recording a reviewer finding, use `ROLE/LOCAL-ID` throughout the score files, for example `architect/F-01` and `security/F-01`. Keep the key for its lifetime, including in consultation outcomes, `unresolved`, `resolved` and `follow_up`. Link related findings to their shared acceptance criterion in the register. Existing unambiguous IDs remain valid. A single blocker ID attributed to multiple reviewers cannot identify which finding the evidence closes.

`targets.json`
```json
{"architect":{"weight":9,"target":9},"call-chain":{"weight":3,"target":6},"designer":{"weight":0,"target":0},"duplication":{"weight":0,"target":0},"security":{"weight":0,"target":0}}
```

`round-001/complexity.json`
```json
{"architect":8}
```

`round-001/review.json`
```json
{"reviews":{"architect":{"quality":9},"call-chain":{"quality":6,"next_target":7,"reason":"The next round includes deferred delivery."}},"findings":{"architect":[],"call-chain":["call-chain/CHAIN-01"]},"unresolved":[]}
```

Here HL codes the task. Both role scores meet their targets, yet mean quality 7.5 falls short of weighted target 8.25. The next round uses targets 9 and 7. The score command only evaluates the collected data. Root checks the evidence, report identities and operator authority before acting.
