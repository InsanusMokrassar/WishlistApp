# How the agent framework works

The main session manages the work. It selects one task, assigns work in independent contexts, collects reports and hands the result to the operator. The executable component, `scripts/task_scores.py`, reads the role roster and numeric task records. The script selects the coder's model tier and determines the round outcome. The main session launches agents, checks evidence and handles Git operations. [Round protocol](ORCHESTRATOR.md) · [Scoring script](../scripts/task_scores.py)

## Intake and task materials

WishlistApp already uses the Kotlin namespace `dev.inmo.wishlist`, Gradle prefix `wishlist`, its own GitHub repository and configured task source and progress settings. Bind the model tiers to the available models when running the framework on a host.

Run `codex exec - < agents/ROOT_PROMPT.md` from the repository root to start the main session. The main session handles framework changes on its own unless the operator explicitly requests the round workflow. When such a task comes from a queue, retain its reservation. [Intake rules](../AGENTS.md) · [Entry point](ROOT_PROMPT.md)

An operator's reply to a delivered result belongs to the same task. For new work, the main session takes the brief from the message or the named source. Only a request to take the next task uses the default set in `agents/task-source.json`. WishlistApp uses OpenProject for next-task requests and GitHub for pull requests. The routing also supports GitHub Issues, an operator-supplied prompt and a file queue. For a file queue, the ID of the backlog item or brief snapshot supports atomic branch reservation and prevents duplicate claims. [Task routing](SHORTCUTS.md) · [OpenProject delivery](OPENPROJECT_DELIVERY.md)

Task progress defaults to `agents/local.tasks/dd.MM.yyyy_HH.mm.ss-<uuid4>/` using UTC. The progress configuration also supports repository `tasks` storage and an external destination. The main session keeps the acceptance register, mockups, change-impact records and verification evidence with the task's progress. It records the original task text, source, constraints and revision in `PROMPT.md` and saves `roster.json`, a copy of the scoring script and the numeric records for each round. Each worker starts in a fresh context without parent history and receives the shared baseline revision, their role, completed inputs and allowed write paths. The worker owns a numbered report, `NNN-<role-name>.md`, with `Model` and `Changed files` fields, as well as the allocated artifacts. A retry gets a new number. Completed reports are immutable. The main session retains private conversation and passes completed reports to the next stage according to its assignment. [Progress location](PROTOCOL.md#task-progress-location) · [Worker rules](ALL.md)

## Roles and model tiers

The command `python3 scripts/task_scores.py roster` reads top-level `*.md` files in both stage directories. The filename identifies the role and the `Model tier` field specifies its tier. Load linked common rules from `agents/roles/` and the required topics from `agents/patterns/` for the assigned work. The task pins the roster, tiers, shared contracts, applicable topics and stage instructions at intake. [Model tiers](MODELS.md) · [Assignments](SHORTCUTS.md#assignments)

| Role | Tier and stages | Responsibilities |
| --- | --- | --- |
| Architect | HL, pre and post | Module boundaries, contracts, compatibility and evidence that behavior is preserved. [Planning](onPreExecute/architect.md) · [Review](onPostExecute/architect.md) |
| Call-chain reviewer | ML, post only | Traces an action from its entry point through actual implementations to a local result, a network call, a queue or storage. [Review](onPostExecute/call-chain.md) |
| Code quality reviewer | ML, post only | Checks source KDoc, code style and verification after the separate refactoring pass. [Review](onPostExecute/code-quality.md) · [Shared code style](CODE_STYLE.md) |
| Designer | ML, pre and post | Describes the user or operator journey, prepares applicable mockups and compares the result with them. [Planning](onPreExecute/designer.md) · [Review](onPostExecute/designer.md) |
| Duplication reviewer | ML, pre and post | Finds existing implementations and checks that reuse preserves caller behavior. [Planning](onPreExecute/duplication.md) · [Review](onPostExecute/duplication.md) |
| Security reviewer | HL, post only | Identifies affected assets and checks permissions, data integrity and the handling of private material. [Responsibilities](onPostExecute/security.md) |
| Documentation | ML, final documentation | Updates module READMEs and affected product documentation after implementation acceptance. [Responsibilities](onPostExecute/finalize/documentation.md) |

Before the first `pre` stage, the main session launches each scored post reviewer in a separate worker context. Each reviewer independently sets a relevance weight and a quality target for their specialty, explains both values and describes the required evidence. The main session records the reported values in `targets.json`. A pair of `0, 0` excludes the role from both stages for the entire task. Both values range from 1 to 10 for an active role. The scorer requires at least one active reviewer. [Initial assessment](STAGES.md) · [Calibration rules](ORCHESTRATOR.md)

For a KMP task, the architect defines the `common`, `client` and `server` boundaries and identifies the owners of contracts and data. The call-chain reviewer checks the actual `View → ViewModel → Model → Feature` path against the DI bindings. For a remote operation, they follow the Ktor client and server routing to the server feature and repository. They check where a local operation completes and how a deferred operation is sent later. The duplication reviewer compares the candidates proposed before implementation with the code that callers actually use. [Architecture](ARCHITECTURE.md) · [Call chains](onPostExecute/call-chain.md)

## How a round works

1. **Planning.** Active `pre` roles independently return mandatory requirements and recommendations with IDs, checks and an implementation complexity estimate from 1 to 10. The coder receives the full set of results. For later rounds, the main session adds the previous review and decisions on findings. [Stage duties](STAGES.md)
2. **Implementation.** The `model` command computes the unrounded arithmetic mean from `round-NNN/complexity.json`. It selects ML for a mean of 7.5 or less, HL for a mean above 7.5 and below 9, and UHL for a mean of 9 or more. It selects ML when no estimates apply. **One coder** changes the implementation in each round. Before editing, the coder reads the complete READMEs of related modules and features, then records requirements, recommendations and expected evidence in the acceptance register. The coder uses the generator for a new domain feature or UI scenario. For an HTTP request model, the coder checks that the client Ktor function creates it at serialization, the server route decodes it and the feature receives domain arguments. The coder writes source KDoc, runs relevant checks, makes a separate refactoring pass and reruns applicable checks. The coder hands off the exact revision, working-tree changes, commands, observed results, open items and documentation needs for every affected module. [Model selection](MODELS.md) · [Coding rules](CODING.md)
3. **Independent review.** All active `post` roles receive the same revision, brief, requirements, acceptance register and check results. Each reviewer inspects the code or artifacts, repeats checks as needed and returns a quality score from 0 to 10. Each finding has an author, a stable ID and a classification as blocking or advisory. Skipped checks stay visible. [Review duties](STAGES.md) · [Implementation evidence](VERIFICATION.md)
4. **Decision.** The main session checks the acceptance register against the evidence and records scores, findings and open mandatory items in `review.json`. When reviewers disagree on the structure of a call chain, the main session gives precedence to the evidence-backed `call-chain` finding. The `review` command returns `ready_for_delivery` only when each reviewer reaches their target, the unweighted mean quality reaches the weighted mean of the targets, all mandatory items are closed and required consultations are complete. For example, with weights of 9 and 3 and targets of 9 and 6, scores of 9 and 6 give a mean quality of 7.5 against a threshold of 8.25. Closing a previous mandatory item requires a reference to evidence or a decision from its authorized owner. [Scoring script](../scripts/task_scores.py) · [Acceptance procedure](ORCHESTRATOR.md)

If the same reviewer raises the same finding in two consecutive rounds, the script first returns `consult_reviewers`. This includes advisory findings. The reviewer receives both reviews and proposes an alternative, deferral or closure without action in a separate report. The main session records the decision in `consultations.json` and runs the calculation again. A `next_round` result sends open items back to planning. The weight stays fixed. A reviewer may adjust their own target by at most one point, with a reason, starting in the next round. [Consultations and transitions](ORCHESTRATOR.md)

## Timing, delivery and transfer scope

On `ready_for_delivery`, the main session launches Documentation in a fresh subagent outside round scoring. The role updates module READMEs and affected architecture, setup or navigation docs using the accepted implementation. The main session checks the documentation delta, links, Operator Notes and agreement with the accepted code before delivery. The role's report stays with task progress. [Final documentation](ORCHESTRATOR.md#final-documentation)

For a bounded task, aim to deliver a verified revision to the operator within 48 hours of input readiness. Allow 30 minutes for triage, 2 hours for a plan and initial assessment, 4 hours for a runnable slice, 24 hours for implementation, 36 hours for mandatory checks and 48 hours for independent review, corrections and handoff. If a milestone slips, the main session records the cause, owner, next action and revised estimate. If another hour of discussion or another round cannot advance the decision, assign a check with limits on time and attempts or record the condition for resumption. The scoring script sets no overall numeric limit on tokens or rounds. [Timing and resumption conditions](ORCHESTRATOR.md)

The operator is the default recipient of an accepted revision and its final documentation. Merging into the target branch requires explicit authorization from the operator to merge without their review. The main session checks branch protection and required checks. Corrections to the implementation after delivery start the next round in the same task. Corrections to final documentation can use the accepted implementation directly. Conflict resolution that changes the implementation requires another review. [Git delivery](GIT.md) · [Operator feedback](SHORTCUTS.md)

Bind model tiers to models available in the host. Select Kotlin, Gradle, browser and native client checks for the affected platforms. [Verification checks](VERIFICATION.md)

## Transferring and checking the framework

WishlistApp uses the framework from KMPFullstackAppTemplate revision `bf52c7e`. When syncing a later revision, preserve the selected task source and progress configuration, existing task history and project conventions. Verify the relevant work patterns and their assignment paths against the WishlistApp code before enabling a new revision. New tasks use the current roster. Existing scored tasks use the roster and scorer saved at intake. [Continuing legacy tasks](PROTOCOL.md#legacy-task-folders)

From the repository root, inspect the roster and run the scoring tests.

```sh
python3 scripts/task_scores.py roster
python3 -B -m unittest discover -s agents/tests
```
