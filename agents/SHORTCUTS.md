# Root routing

Start the main session with `codex "$(cat agents/ROOT_PROMPT.md)"` or `codex exec - < agents/ROOT_PROMPT.md` from the repository root. Apply the framework-maintenance rule in `AGENTS.md` before using this catalog.

## Task intake

Handle feedback on an existing result first, including after delivery. For a new task, use the brief supplied by the operator or the named file, entry, issue or work package. For a request to take the next task, read the default from [task-source.json](task-source.json). A one-task override leaves the default available for later requests. On identifying framework maintenance, complete any applicable queue reservation and handle the change directly under `AGENTS.md`. For work using the framework, resolve the [progress location](PROTOCOL.md#task-progress-location) from [task-progress.json](task-progress.json). Record the actual source, exact task text, constraints and reference in the resulting `TASK_DIR/PROMPT.md`.

| Configured kind | How root obtains one task |
|---|---|
| `prompt` | Use the task supplied by the operator. If the request only asks for the next task, ask for its text. |
| `openproject` | Use [OpenProject intake](OPENPROJECT_DELIVERY.md) for the configured queue or an explicit work package URL in that project. |
| `github-issues` | Use the saved `repository` and [issue intake](ISSUES_EXECUTION.md). Preserve the issue number, URL, body and applicable operator clarifications. |
| `file` | Resolve the selected path inside the checkout. Read the specified entry, standalone brief, or first eligible open backlog item in file order. Use the file selection and reservation rules below. |

### File selection and reservation

Take one snapshot of the source for selection and the task record. A standalone brief uses the repository-relative source path and the Git blob ID of its exact contents. Replacing a completed `task.md` with different text makes a new task eligible at the same path. A backlog entry uses its stable item ID or distinct heading within the path, so editing another entry or the item's wording preserves its identity. Ask for disambiguation if two open entries share an ID or heading.

The following commands run from the repository root. Set `source_path` to the resolved repository-relative path. For a standalone brief set `entry_kind=brief` and `brief_snapshot` to the path to the captured file. For a backlog set `entry_kind=item` and `entry_id` to the selected ID or heading. Use the values as quoted data.

```sh
if [ "$entry_kind" = brief ]; then
    entry_id=$(git hash-object --no-filters -- "$brief_snapshot") || exit 1
fi
source_key=$(printf '%s\0' "$source_path" "$entry_kind" "$entry_id" | git hash-object --stdin) || exit 1
claim_branch="task/file-$source_key"
```

Check the key in task records, task branches and available delivery history. For older records compare the recorded source path and saved brief text, or the recorded path and backlog item ID or heading. A matching version already in progress, awaiting review or delivered keeps its existing task. For an eligible version or backlog item, reserve its delivery branch atomically before creating a UUID folder or dispatching workers.

Use the full ref of the configured target branch as `base_ref`. In a local-only repository, use the full ref of the designated integration branch. If the repository uses a remote and has no explicit target, set `target_remote` to the configured remote name. Use the following lookup when remote access is authorized.

```sh
git remote get-url -- "$target_remote" >/dev/null || exit 1
remote_head=$(git ls-remote --symref --exit-code -- "$target_remote" HEAD) || exit 1
base_branch=$(printf '%s\n' "$remote_head" | awk '
    $1 == "ref:" && $3 == "HEAD" && sub(/^refs\/heads\//, "", $2) {
        print $2
        exit
    }
')
if [ -z "$base_branch" ]; then
    printf '%s\n' 'The remote did not name a default branch. Specify the full target ref.' >&2
    exit 1
fi
base_ref="refs/remotes/$target_remote/$base_branch"
```

Before creating a reservation, refresh the remote-tracking ref with `git fetch -- "$target_remote" "refs/heads/$base_branch:$base_ref"` when authorized, including when a cached ref exists. For offline intake, use `git symbolic-ref --quiet "refs/remotes/$target_remote/HEAD"` if the cached default is known to be current and resolves to a commit. If the target is still unknown, obtain the configured ref before creating the reservation.

```sh
base_commit=$(git rev-parse --verify --end-of-options "${base_ref}^{commit}") &&
git update-ref "refs/heads/$claim_branch" "$base_commit" ""
```

Only the session that successfully creates the branch starts the task. Linked worktrees share this reservation. If the branch already exists, look up its task or worktree and skip it on a next-task request. For explicit continuation or recovery, reuse the reservation and any existing folder. Surface other Git errors. Independent clones using one read-only queue need one intake owner or an explicitly shared reservation. Record the source path, entry kind, entry ID, source key and claim branch with the exact selected text. The record retains the key after delivery or branch cleanup.

For standalone framework work, retain the claim through handoff and store the source key in the authorized delivery record. An authorized commit can carry the trailer `Task-source-key: <source_key>`. Keep the reservation while it is the only record. Include such trailers when checking delivery history. This gives a queued framework change the same duplicate protection without a round or step report.

An empty queue has no task to run. Surface a missing, inaccessible or malformed source to the operator. A task source supplies work and acceptance criteria. Permission to merge without operator review must come from an explicit, attributable operator instruction for the task.

## Operator feedback

An operator's reply about the delivered result counts as review feedback for that task, including a reply in the same Codex conversation after completion. This applies to prompt, file, issue and OpenProject intake with or without a pull request. Answer questions directly. When the operator requests a correction, reuse the task folder and delivery context and record the feedback and reviewed revision in a new attributed step. For implementation corrections, start the next round with the feedback and last completed review. Pass actionable feedback to the pre roles and coder and track it in the acceptance register. For corrections limited to final documentation about the accepted implementation, use [final documentation](ORCHESTRATOR.md#final-documentation). Show the new result to the operator. Preserve the original source, prior scores and delivery constraints.

Read PR review discussions only when the operator explicitly requests work on them. In that case collect the relevant review summaries and inline threads for the named PR, including file, line or revision and author. For GitHub, use `gh pr view NUMBER --repo OWNER/REPO --json url,headRefOid,reviews,comments` and `gh api --paginate repos/OWNER/REPO/pulls/NUMBER/comments` for line comments. Attach them to the same task when applicable. A request to omit a PR uses the conversation or another operator-specified handoff.

## Assignments

Root alone runs the [round protocol](ORCHESTRATOR.md), selects the [coding model](MODELS.md) and handles [Git delivery](GIT.md). Give each worker [shared worker rules](ALL.md), its assigned section of [stage duties](STAGES.md), its own role file and any applicable [acceptance contract](FEATURE_ACCEPTANCE.md). The coder receives [coding rules](CODING.md) and [verification checks](VERIFICATION.md). Include the applicable verification contract and linked evidence guide for reviewers who inspect a check, including the served browser gate for affected Web paths. Supply the [code style rules](CODE_STYLE.md) to the coder and the code quality reviewer. Provide the task, common repository baseline, allowed completed inputs, explicit output paths and write scope. Keep operator-private material, root routing, other role instructions and unfinished work outside all packets.

For each assignment, including the initial assessment, list the permitted paths to the applicable shared contracts, topic pages, code style sections and owning module or feature READMEs. Select topics using the [pattern library](CODING.md#pattern-library-required-by-topic) and the assigned role's links. Include the linked shared dependencies that the worker needs to apply the rules. For example, an authentication form change gives the coder, designer and applicable call-chain reviewer the auth UI pattern and owning UI README, and a session or authorization change gives the applicable reviewers the bearer and route contracts. Keep this selection within each worker's scope. The stage file supplies the model tier and stage duties.

Use applicable `agents/local.<NAME>.md` overrides when present. Local overrides must respect the assigned input boundary, stage and operator delivery decision.
