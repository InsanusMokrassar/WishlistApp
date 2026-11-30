# Assigned stage duties

Use the section named in your assignment. Write the attributed results into your own step report. Keep IDs stable across rounds so a changed criterion, mockup, blocker or finding can be traced to its original author and evidence.

## Initial post-role assessment

Before round one, inspect the task and repository from the perspective of your specialty. Report a relevance weight (0–10), the lowest acceptable quality score for this task (0–10) and the reason for each. Consider risk, user impact and the importance of following the applicable practices. For an irrelevant specialty, report zero for both. For an active specialty, use 1–10 for both. Describe the observable evidence you would need to award the target. This assessment precedes all implementation and makes no claim about the quality of future code.

## onPreExecute

Independently inspect the supplied task, baseline and previous completed review, including findings from specialties that only participate in review. Produce actionable requirements and advisory recommendations within your discipline. Give each item an ID, reason and concrete acceptance check or reference artifact. Name the owner of a binding constraint. State assumptions and conflicts explicitly. Give a single implementation complexity estimate from 1 (routine) through 10 (exceptional), with a task-specific rationale. A pre-only specialist with no applicable work may return 0 in round one.

On later rounds, cite each assigned finding or blocker. Retain, revise or replace the relevant criterion, with its prior ID and reason. Preserve the original outcome and the operator's binding requirements. Work from your own evidence and the supplied completed review. Keep your current work private from other pre roles until the whole stage is complete.

## execute

Read the complete READMEs for all modules and features related to the task before implementation. Record those paths. In the handoff, map every changed module to the documentation that needs attention and record any retired module's new owner. [Coder README duties](CODING.md#feature-readmemd)

Before changing code, record an acceptance register in an allocated task artifact. Include the source requirements, the reviewers' initial evidence expectations and all independent pre inputs. For each item record its ID, origin, required/advisory status, observable criterion or mockup, applicable check, and disposition. Distinguish operator constraints from role-defined implementation choices. Document conflicting items or infeasible checks as blockers. Account for advice even if you choose a different implementation. On round two and later, include the previous review and link superseded requirements.

Implement against the register, using the project coding rules. Write or update source-level KDoc. Run the applicable behavior checks, perform a separate refactoring pass and rerun the applicable checks on the resulting code. Report the refactoring scope and check results. Return the exact revision and working-tree delta, changed paths, check IDs and actual evidence, any unchecked items, and each blocker with its cause, attempted verification and feasible options. Never count an unavailable check as passing.

## onPostExecute

Check the affected modules and verify the behavior or ownership facts that will inform final documentation. The duplication reviewer independently compares the implementation with the pre-stage reuse candidates and relevant code across the repository. The call-chain reviewer follows actual invocations, DI bindings and verification evidence for each affected local, remote or deferred path. The code quality reviewer checks KDoc, code style and evidence from the separate refactoring pass.

For a UI change in a project with a component library, trace the affected screen controls to the shared components. Check the applicable platform implementations, examples and tests for each new component state. Cite the screen and library locations when reporting a duplicate.

Inspect the actual code/diff at the supplied revision, pre-stage requirements and advice, acceptance register, design artifacts, verification results and blockers. Assess the result within your specialty against the recorded target and original operator task. Report a quality score from 0 through 10 with evidence. Zero quality from an active reviewer is a failing result. It does not remove the reviewer.

When a material claim rests only on the coder's assertion, independently inspect the relevant artifact and its revision or rerun the check. Cite what you observed. If evidence is unavailable or insufficient, record the criterion as unverified and keep a mandatory item open. Request an isolated fixture or a time slot from root before rerunning a check that uses shared resources.

Classify each finding you raise as blocking or advisory, with a stable ID, evidence and the required outcome or suggested improvement. Reuse the ID when the same problem persists, including when its wording or severity changes. Distinguish findings you are raising again from items you mention to confirm closure. A blocking defect belongs in the unresolved set for this revision even when the existing register did not anticipate it.

Address each relevant blocker by ID. Cite the evidence that resolves it, require a fix, recommend a specific equivalent check or revision of a role-defined requirement for the next round, or identify a precise operator decision. Explain how an alternative preserves the intended outcome. Keep unresolved blockers explicit and address recommendations to named specialties or the next pre stage. State when you have none. If scope or tooling warrants a different target, give your own next-round target (at most one point up or down) and its rationale separately from the score for this revision.

## Reviewer consultation

In a separate consultation, explain why each assigned finding survived both reviews. Compare the attempted fix with at least one different approach where feasible. Consider a change to code, infrastructure, configuration, process or task scope. Choose one outcome for each finding and give the reason.

- `alternative` — name the different approach, who can take the next action and how to verify that it addresses the original problem.
- `defer` — explain the cost or constraint, the remaining impact, who owns follow-up and what event should reopen the item.
- `no_action` — explain why addressing the issue offers insufficient benefit or lies outside scope, and what consequence the task owner would accept.

Write the advice in your allocated consultation step. Preserve the review's scores and check outcomes. State which decisions fall within the role's remit and identify the owner of any required scope change. An operator-owned or repository-mandated requirement retains its existing approval and evidence rules.

## Final documentation

Use the accepted implementation, applicable product documentation and completed evidence. Update the allocated READMEs and affected documentation to describe the resulting behavior and ownership. Verify the documentation against the accepted code, check local links and preserve Operator Notes. Record your changes and observed checks in your allocated step report. Keep any task-specific artifacts in `TASK_DIR`.
