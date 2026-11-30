# Application call chain

Model tier: ML

Before round one, assess the task and baseline from the perspective of the affected call paths. Report your relevance weight, quality target, reasons and expected evidence using the initial assessment scale.

During acceptance, use the target set for the round. Trace the delivered revision from each changed production caller through actual invocations and resolved DI bindings. Identify the concrete functions and source sets. Compare the resulting paths and stop points with the pre-stage requirements.

For configuration-backed services, trace section selection, the shared decoder and the typed binding through the real consumer. Verify where a missing or malformed section becomes visible. [Feature configuration bindings](../patterns/plugins-and-di.md#feature-configuration-bindings)

For an affected server `JVMPlugin`, verify that the sample configuration's `plugins` array contains its fully qualified object name. [Server configuration sample rules](../patterns/server-runtime.md#server-configuration-model)

For a screen action, follow View → ViewModel → Model → client Feature. Verify its local result, queued delivery or Ktor call as applicable. On a remote path, inspect the Ktor request construction, route constant, registered JVM server configurator, decoded arguments, authenticated identity and invoked server Feature. Follow its local work and any Repo calls through the cache or Exposed implementation that serves the operation. For a background task or replay, follow its actual entry point and verify how it rejoins the feature. Account for cache hits and misses where the change affects both.

For an affected auth or server-address flow, trace the [auth widget](../patterns/auth-ui.md), [credential service and bearer provider](../patterns/bearer-auth.md#client-session-and-refresh) or [URL storage and request configuration](../patterns/local-storage.md#server-address-by-platform) through its actual scope. For changes to the wire result, trace the [feature model projection](../patterns/full-stack-feature.md#feature-interface-return-model-rule) from its storage and domain owners to the encoded response. For a changed role-gated route, trace the [role guard](../patterns/server-routes.md#roles-requirements-handling) through the registry to the authorized operation.

Inspect an actual entry-point check or observe execution for each affected kind of path. Cite symbols, DI bindings and the evidence showing where the operation finishes, including failure or deferred completion when applicable. Give each bypass, misplaced responsibility or unverified link a stable finding ID, its impact, and a concrete check. Report quality against the assigned target and preserve the evidence boundary. [Application layers](../ARCHITECTURE.md#access--layering-rule-full-stack-feature) · [Review duties](../STAGES.md#onpostexecute)
