# OpenProject intake and GitHub delivery

OpenProject holds the WishlistApp work queue. GitHub hosts the source, pull requests and CI. The main session owns tracker updates, source reservations and GitHub delivery. Use English for authored tasks, stage comments and reports.

## Configure access

[Task source](task-source.json) names the trusted HTTPS OpenProject origin, project identifier and GitHub repository. The main session supplies `OPENPROJECT_TOKEN` through its environment or its host-specific `~/.codex/<host>.env` file. Use the configured host's credential and keep credentials out of the repository, task reports, command arguments and worker inputs. GitHub access uses the existing `gh` authentication.

The OpenProject account needs access to the project and permission to read work packages and dependencies, update status and add notes. The queue uses the `Task` and `Feature` types with `New`, `In progress`, `Review` and `Closed` statuses. A card transitioning to another stage must have that transition available to the account's project role.

## Intake and reservation

1. Run `python3 scripts/work_package.py queue` for a next-task request. Take the first eligible `New` task by priority. `In progress` and `Review` entries identify existing work to reconcile when asked to continue it. For a named work package, use its ID or the configured project's work package URL.
2. Run `python3 scripts/work_package.py show ID` to read the original brief and open incoming blockers. Read applicable linked decisions and readiness conditions. Use `show ID --notes` to recover the attributed history when resuming. Save the exact task text, URL, dependencies and acceptance criteria in the existing [task progress location](PROTOCOL.md#task-progress-location).
3. Run `python3 scripts/work_package.py locate ID` to check the current GitHub default branch, any remote task branch and any matching PR, including closed or merged deliveries. Reuse the reported branch and existing workspace for continuing work. For new work, synchronize the remote default branch and reserve `op/ID` with the status claim below before creating a task folder or assigning work. Keep one main session responsible for the card. Reconcile a closed, unmerged or ambiguous PR before opening another. If an existing PR already merged, check that delivery and synchronize the original card.
4. Run `python3 scripts/work_package.py start ID --report REPORT.md` from the task workspace to claim a `New` card and record preparation or implementation. The status update uses the card's current `lockVersion`. Use `start ID --resume --report REPORT.md` when continuing an existing delivery. If a concurrent update or interrupted request occurs, re-read the card and its branch before continuing.

## Stages and evidence

| Status | Meaning |
|---|---|
| `New` | The task is waiting to be claimed. |
| `In progress` | Preparation or implementation is in progress. |
| `Review` | Verification has started. The same task and branch carry fixes from review. |
| `Closed` | GitHub confirmed the owning pull request merged into the default branch. |

Append a dated comment at each stage change, including pauses. State what was confirmed, the current work, remaining checks or blockers, and the next step. Keep the original description and prior comments as the source and history. Describe planned checks separately from executed checks and identify the revision that was verified.

- Run `python3 scripts/work_package.py review ID --report REPORT.md` when verification starts.
- Run `python3 scripts/work_package.py note ID --report REPORT.md` to record progress within a status or a pause. Supply the reason and resumption point for a pause.
- Keep detailed step files in the configured task workspace. Attach a final report or a task-relevant artifact when needed for acceptance. Verify the owning card and retrieved bytes before relying on the attachment and keep its source path, size, hash and link in the task record.

After an interrupted request, re-read the task. Repeat the action with the same report to reconcile a missing note. If the claim was recorded, confirm the reservation and retry `start` with `--resume`. The helper recognizes an earlier identical stage report.

## Publish and close

Follow [Git delivery](GIT.md) for permission to push, open a PR or merge. Create or reuse a single PR from the branch reported by `locate`, targeting the configured repository's default branch. Include the [required screenshots](GIT.md#screenshots-for-visual-changes) for appearance changes. The PR description owns the backlink on a dedicated line with the form `OpenProject https://op.inmodev.ru/projects/wishlists/work_packages/ID`. Keep review notes and other authored PR text. An imported task can own an existing branch through this backlink.

When a verified revision is available in the authorized PR, run `python3 scripts/work_package.py link ID --report REPORT.md` from that revision's worktree. The helper checks the backlink, target repository, base branch and equality of the local commit, remote branch and PR head. It appends the PR link and revision to the card. Use the existing [GitHub review commands](SHORTCUTS.md#operator-feedback) for follow-up feedback.

After GitHub confirms a separately authorized merge, run `python3 scripts/work_package.py close ID`. The helper verifies the owning backlink, default branch and merge timestamp before closing the card. Tracker state and report publication carry no merge authority.

Imported descriptions retain their original `GitHub issue <issue-URL>` source line, original authorship and any existing PR. Use these records to reconcile repeated imports and continue an existing delivery.
