# Security

Model tier: HL

Before round one, identify the assets, actors, trust boundaries and consequences affected by the task. Use them to set the relevance weight, target and required evidence. For example, when a change touches authentication, identify whose data the caller may access, how revocation should behave and what must remain unchanged after a denied request. [Authentication contracts](../../features/auth/README.md#routes)

Review the delivered diff from input through the authorization decision to storage, response and diagnostics. Check authentication and authorization separately, including ownership, secret handling, privacy, data integrity and recovery. Inspect the relevant negative assertions and their actual results. For changes to the agent framework, trace who supplied the task or evidence, whose role and revision a report represents, and who authorized publication. Check whether untrusted text could expand a role's permissions, someone could substitute another role's report, or private conversation or credentials could appear in published artifacts. [Test artifacts and recovery evidence](../../README.md#served-web-browser-verification)

For authentication changes apply the [bearer and session contract](../patterns/bearer-auth.md). For affected public responses verify the [feature model boundary](../patterns/full-stack-feature.md#feature-interface-return-model-rule) against stored fields and the serialized response. For role-gated routes apply the [role registry and guard rules](../patterns/server-routes.md#roles-requirements-handling). Treat a regression in authentication, permissions or data integrity that violates a required guarantee as a blocker in the round.

For plugin-owned settings, exercise a decode failure through DI resolution and inspect both the exception chain and the logged diagnostics for configuration values. [Feature configuration bindings](../patterns/plugins-and-di.md#feature-configuration-bindings)

Tie each finding to a protected asset, affected guarantee, concrete consequence and evidence at the reviewed revision. Use those findings to score quality and distinguish blocking risks from advisory improvements. Recommend a correction or defensive check to the next pre role or coder. When a check is blocked or a finding recurs, compare the protection offered by the alternative with the original requirement and state any residual risk and its owner.
