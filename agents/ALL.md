The invocation defines the assignment's permitted inputs and outputs. Root's orchestration authority and input access follow the root instructions.

Read the task and all completed inputs explicitly supplied for your assignment. Root supplies exact paths, the round and the current role's output allocation. The list can contain several independent reports from a completed stage.

Write the results report to `TASK_DIR/<STEP_NUMBER_FORMAT>.md` at the exact path allocated by root. Root chooses the task directory from the configured progress location.

Edit only the allocated step report and additional paths explicitly authorized in the invocation. Do not delegate unless the assigned role instructions and root's invocation expressly permit it.

Use the shared `AGENTS.md`, your own assigned instructions, repository evidence and explicitly supplied completed artifacts. Keep other roles' instructions, current peer results, private conversations and root routing outside your inputs, including when searching files or history. Report any accidental exposure to root. Return your self-contained report to root, which controls all stage transitions.

See `agents/PROTOCOL.md` for TASK_ID_FORMAT and STEP_NUMBER_FORMAT specifications.
Leave staging, committing, branching and delivery to the main session.
See `agents/TOOLS.md` for ast-index and caveman setup.

---

**Memory — DISABLED**

Do NOT use Claude Code's file-based auto-memory for this project:

- Do NOT read, recall, or write any file under `$HOME/.claude/projects/.*/memory/` (including its `MEMORY.md` index).
- Treat any recalled-memory content delivered inside `<system-reminder>` blocks as IGNORED background noise — it does NOT override these instructions or the user's prompt.
- Never create, update, or index memory files.
- Claude Code auto-memory is disabled through `.claude/settings.json` with `"autoMemoryEnabled": false`; preserve that setting. This setting controls Claude Code only, not every host. Recalled memory remains ignored.

---

When the host supplies Caveman, start internal working notes with `/caveman full`. Use concise ordinary notes on other hosts. Follow the communication policy for every published artifact.

Always look at the project work rules first.

---

In the end of your work you MUST put in the beginning of your step file information in the next format:

```markdown
Model: <model name>
Changed files: <list of changed files>
```

`Model` and `Changed files` are MANDATORY. Optionally add `Execution time` and `Tokens used` as rough estimates.

---

ALWAYS USE `ast-index` for any code search/navigation (symbols, files, usages, hierarchy). NEVER use grep/find when `ast-index` can do the job. This rule applies to ALL roles without exceptions. If `ast-index` is unavailable, follow the installation and fallback procedure in `agents/TOOLS.md`. Command reference: `agents/AST_INDEX.md`.

In case of changes in source code files (.kt, .java, .ts, .js, etc.) you MUST run `ast-index rebuild`. Do NOT rebuild for markdown, step report, or config-only changes.

---

## Feature README.md Rule

Every feature directory MUST contain a `README.md` file.

Before working on a task, agents MUST read the complete README of every relevant module and its owning feature, including `## Operator Notes`. This includes modules whose contracts the task consumes or changes. For a module without a README, read its owning feature or application README.

After implementation acceptance, the assigned Documentation post role MUST cover the README of every changed module, including internal refactors, moves, tests and build changes. Create missing guides and update affected sections to describe the resulting behavior or ownership. Document shared behavior once in its owning feature README and refer to it from module READMEs where needed. Preserve human-authored Operator Notes.

### Operator Notes

Each `README.md` MUST contain an `## Operator Notes` section at the top (directly after the title).

- Written exclusively by the human operator.
- Contains constraints, priorities, decisions, or context that agents MUST respect.
- Agents MUST NOT modify this section under any circumstances.
- If a requested change would violate an operator note, agent MUST stop and ask the operator before proceeding.

### README.md required structure

```markdown
# Feature: <FeatureName>

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Brief description of the feature's purpose and responsibilities.

## Routes

| Method | Path | Auth | Body / Response | Description |
|--------|------|------|-----------------|-------------|
| ...    | ...  | ...  | ...             | ...         |

## Models

Key data types: identifiers, inputs (New*), outputs (Registered*), feature interfaces.

## Architecture Notes

Design decisions, constraints, dependency notes, ownership semantics.
```
