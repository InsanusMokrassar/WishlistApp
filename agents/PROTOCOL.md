# Step File Protocol

## Task progress location

Root reads [task-progress.json](task-progress.json) independently of the task source. The default `local.tasks` storage kind writes under `agents/local.tasks`, including when the configuration file is absent.

| Kind | Where root records progress |
| --- | --- |
| `local.tasks` | `agents/local.tasks/<TASK_ID>`. The existing Git ignore rule for `local.*` keeps the working records private. |
| `tasks` | `tasks/<TASK_ID>` at the repository root. Root can version entries that are approved for the delivery. |
| `external` | The configured `destination` receives authorized progress through the applicable integration. Keep the runnable task workspace and delivery receipts in `agents/local.tasks/<TASK_ID>`. If the integration is unavailable, keep unsent progress there and record the pending delivery. |

Use a task workspace inside the checkout. Pin its path as `TASK_DIR` at intake and supply each worker only its allocated paths. Continue an existing task in its recorded directory, including legacy records in `agents/task/` or `local.tasks/` at the checkout root. Root consults those locations for continuation and duplicate detection. Changing the configured location affects new tasks. When the operator requests relocation of an existing task, preserve its ID, reports and decisions, and update the remaining assignments to the resolved workspace.

Keep every task process document in that workspace with the progress records. This includes plans, acceptance registers, mockup and review artifacts, verification evidence and task-specific change-impact records. Store durable instructions about current module behavior in product documentation. Use product source or documentation locations for links a reader needs in a fresh checkout. Apply the configured progress location and its sharing rules to all process documents.

## TASK_ID_FORMAT

Format: `dd.MM.yyyy_HH.mm.ss-<uuid4>`

- `dd` = day (2 digits, zero-padded)
- `MM` = month (2 digits, zero-padded)
- `yyyy` = year (4 digits)
- `HH` = hour in 24h (2 digits, zero-padded)
- `mm` = minutes (2 digits, zero-padded)
- `ss` = seconds (2 digits, zero-padded)
- `<uuid4>` = random UUID v4

Example: `07.07.2026_14.30.12-f47ac10b-58cc-4372-a567-0e02b2c3d479`

**No slashes, no spaces.** Dots and underscores only.

## STEP_NUMBER_FORMAT

Format: `<NNN>-<role-name>`

- `NNN` = 3-digit zero-padded integer (001, 002, ... 999)
- `<role-name>` = the role name supplied in the invocation; do not inspect a workflow catalog to determine it.

Example: `001-target-architect`. Include the stage in allocations for specialties that appear more than once, such as `004-pre-architect` and `007-post-architect`.

**Numbering is monotonic and never resets.** Root allocates a distinct step number to each worker before dispatch, including retries. Completed reports are immutable. Root alone writes the separate score inputs. A round directory also holds its attributed mockups, acceptance register and evidence at the paths root allocates.

## Task Folder Bootstrap

Root alone bootstraps a new task. For file intake, first reserve the selected source key as described in [file selection and reservation](SHORTCUTS.md#file-selection-and-reservation).

1. Generate TASK_ID using current UTC time + uuid4.
2. Allocate `TASK_DIR` according to the configured progress location and create it with `mkdir -p "$TASK_DIR"`.
3. Write the source kind, reference and exact task text into `TASK_DIR/PROMPT.md`, along with the repository revision, operator constraints and any explicit operator-free delivery instruction. Keep private source material local to the main session when sharing the branch or its evidence.
4. Save the source identity and any reservation branch in the prompt. Record operator handoff, pause and completed delivery against the same key. Preserve the original prompt when recording feedback. A correction uses a new numbered operator-feedback step in the same task folder.

## Completed inputs

Use all the completed inputs assigned to your stage. A filename's sort order does not identify a complete parallel stage. Root verifies all expected role IDs and the task, round and revision before handing off their reports.

## Legacy Task Folders

Task folders created before this protocol (dashed dates like `06-07-2026_07-28-28-…`, bare UUID names, non-padded step names like `1-Planning.md`) are legacy: they are exempt from format validation. Never rename or restructure them, and never use them as format examples.

When resuming unfinished work from the former four-stage workflow, retain its task reference, branch, reports and delivered code. Start the first scored round with a fresh roster and initial post assessments. Supply completed legacy work as evidence and recheck its applicability to the current revision. Historical votes do not supply numeric targets or quality scores.
