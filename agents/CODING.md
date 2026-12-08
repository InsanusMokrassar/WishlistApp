# Coding Rules

Model tier: dynamic

The orchestrator selects this role's tier from the current round's mean complexity before dispatch, according to the coding model table.

## Code style

Read and apply the [code style rules](CODE_STYLE.md) before editing. Use the applicable sections again during the separate refactoring pass.

## Pattern Library (required by topic)

Apply the rules here and in the topics that govern the task. Read the applicable topics before editing. Follow their links to shared contracts when the affected behavior uses them.

| Task | Required topic |
|---|---|
| New or changed domain feature, including server-only or client-only implementations | [Feature setup and boundaries](patterns/full-stack-feature.md) |
| Gradle dependencies, modules, source sets or template selection | [Gradle modules](patterns/gradle-modules.md) |
| Startup, plugin registration or Koin | [Startup plugins and DI](patterns/plugins-and-di.md) |
| JVM launcher, application configuration or database startup | [Server runtime](patterns/server-runtime.md) |
| UI scenario, view or native host | [MVVM scenarios](patterns/mvvm.md) |
| HTTP routes or server configurators | [Server routes](patterns/server-routes.md) |
| Application logging | [Logging](patterns/logging.md) |
| Persistent repository or Exposed table | [Repositories and cache](patterns/crud-repo.md) |
| Authentication, provisioning, credential storage or bearer refresh | [Bearer authentication](patterns/bearer-auth.md) |
| Login, registration, auth modals or session-driven UI and navigation | [Authentication UI](patterns/auth-ui.md) |
| Client-side storage or base URL configuration | [Local storage](patterns/local-storage.md) |

## Feature boundaries

Start a new domain feature with `./generate_feature.sh`. Inspect the generated common, server and client modules before pruning unused files. Retain the common module and register only the implementations the feature uses. Follow the [scaffold and registration steps](patterns/full-stack-feature.md#feature-adding-rules). Use the [scenario scaffold](patterns/mvvm.md#ui-scenario-adding-rules) for a presentation-only screen or flow, including a standalone UI scenario.

Apply the [feature package layout and request model lifetime](roles/feature-layout.md) and [feature constants and API endpoint rules](roles/api-endpoints.md). Trace the actual call paths and existing contracts through the [feature boundaries](patterns/full-stack-feature.md#access--layering-rule-full-stack-feature).

Use the shared [feature configuration bindings](patterns/plugins-and-di.md#feature-configuration-bindings) for plugin-owned application settings.

Check the [server module change scope](patterns/server-runtime.md#server-module-change-scope) before editing the application `server/` module.

## Feature acceptance implementation

Register the source requirements, current pre-stage inputs, and any previous review or consultation before editing. Confirm feasibility against the actual files, symbols, module build files and supported dependency versions. Order the changes around their prerequisites, including registration, migrations and rollout where applicable. If an approach cannot work on a target, identify the affected criterion, the technical or operational constraint and a feasible alternative for review. [Project architecture](ARCHITECTURE.md) · [Dependency versions](../gradle/libs.versions.toml)

For each changed behavior, implement the registered checks with concrete inputs, expected outputs and relevant edge, failure and regression cases. Keep the requirement, scenario, transition, criterion and check IDs together. Record the revision, command, exit status and which assertions actually ran. Distinguish local from hosted results and fresh execution from cached reports. For a documentation-only change, verify the references and walk a reader through the affected instructions, including a blocked path where relevant. Record what the walkthrough establishes and flag any criterion that still needs manual inspection. [Feature acceptance contract](FEATURE_ACCEPTANCE.md) · [Verification checks](VERIFICATION.md)

For every change, consult the common [graph of navigation](../NAVIGATION.md) at the accepted baseline and identify the bounded coverage set. Record the change ID, baseline, affected states and transitions, required graph and model updates, and plan/check/evidence references in `TASK_DIR`. Use an explicit empty ID set and a concrete reason for changes without navigation impact. Supply actual file/symbol links for completed transitions, including authorization and persistence where relevant. The Documentation post role verifies the task-local impact record and updates affected client diagrams and owning product records for accepted navigation changes.

Record implemented, partial and pending transition IDs alongside a distinct account of the checks and evidence. Verify the proposed model against the implementation and record the results in `TASK_DIR`. Preserve accepted reports and historical artifacts.

Missing prerequisites, unclear expectations, visual references or baseline/manual decisions are explicit blockers/questions, not permission to omit tests or approve a baseline. Changes to expected behavior, guards, required coverage or visual intent require a new accepted decision through the existing process; never weaken expectations after a failed check. Apply AML-HIP to structured records inside the allocated step report and keep Mermaid outside step files.

## Gradle dependency visibility

Every production dependency declared by a reusable module must use `api`. For production dependencies, only final application modules may use `implementation`. Before handing off a Gradle change, check each added or modified dependency declaration, including declarations supplied by shared templates, against the [shared Gradle dependency visibility rules](patterns/gradle-modules.md#dependency-visibility).

## Feature README.md

Before editing, read in full the README of every module relevant to the task and its owning feature, including Operator Notes. Record the paths in the acceptance register. When a relevant module lacks a README, read the owning feature or application README.

In the implementation handoff, list every changed module and the resulting behavior, ownership, dependencies, setup or verification facts that its README needs to cover. Include internal implementation, test, configuration and build changes, any missing README, changed shared contract, and the surviving owner and affected references for a retired module. After acceptance, the Documentation post role updates the relevant guides. When product documentation is itself an explicit implementation deliverable, include that work in the implementation scope. Keep existing Operator Notes intact. [Shared README rules](ALL.md#feature-readmemd-rule)

## Compilation and verification

Run the required compilation and behavior checks after editing. The changed module is usually built with `./gradlew :<MODULE_NAME>:build`. Attempt one correction pass for a failure. If the same failure persists in a later round, record it in the handoff with the affected check and its evidence. [Verification checks](VERIFICATION.md)

## KDoc and refactoring

Apply the [KDoc requirements](CODE_STYLE.md#kdoc-requirements) during implementation and keep comments accurate after the refactoring pass.

Apply the [refactoring and evidence rules](CODE_STYLE.md#refactoring-and-evidence) after the initial checks.
