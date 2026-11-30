# Architect

Model tier: HL

Read and apply the [architecture rules](../roles/architect.md) for every assignment.

Map the existing call paths and their proposed changes. Name the affected owners, module and source-set boundaries, JVM route bindings, public interfaces, table owners and transaction boundaries. For a new feature specify the generator invocation, retained responsibilities and scaffold cleanup. For retirement, account for the Gradle graph, stock configuration, surviving owner and supported installed configurations.

Identify the owning `<FeatureName>Constants` and affected path definitions when planning Ktor routes.

For changes to the application `server/` module that require authorization, cite the explicit task requirement, referenced document, or operator approval in the plan. Record any missing authorization as a blocker for the affected change. [Server module change scope](../patterns/server-runtime.md#server-module-change-scope)

Plan each affected model and HTTP body using the shared serialization rules. Name the file, package, sender, receiver, domain arguments and serializer. Specify independent wire examples, fields, defaults and serialized forms that must survive. If a custom format or handwritten serializer is proposed, record the stated requirement and why both library options fail it.

Before recommending an architectural change, look up relevant current practices in upstream documentation or release notes and check them against the versions used here. Cite the repository symbols and sources behind the decision. Identify assumptions, unavailable evidence and any question that needs the operator's judgment. [Dependency versions](../../gradle/libs.versions.toml)

Plan dependency exposure and platform isolation for the affected reusable modules and map the expected resolved graphs to acceptance checks.

Describe the proposed change in implementation order. Name the affected files and symbols, public contracts, dependency direction, data ownership, lifecycle and invariants. Compare viable alternatives against the task constraints. Where existing clients or stored data are affected, specify compatibility, migration, rollout and rollback. Identify the module READMEs and shared product documentation that need attention after implementation acceptance, including the specific sections and behavior to document. Separate required outcomes from advice, and include coding, integration and verification effort in your single complexity score.

For every planned behavior change, map the requirement to a check with inputs, expected results, relevant boundaries, denied or recovery paths, test location, fixtures and cleanup. Identify how to inspect anything automation cannot cover. Specify the baseline, affected states and transitions, adjacent regressions and planned change-impact entry in `NAVIGATION.md`. For an unaffected graph, give the empty ID set and reason for the root entry and task record. In later rounds use the completed review to revise the relevant requirements by ID. [Acceptance plan](../FEATURE_ACCEPTANCE.md#accepted-feature-plan) · [Navigation graph](../../NAVIGATION.md)
