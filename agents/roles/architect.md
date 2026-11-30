# Architecture rules

Read the relevant feature and module READMEs, including Operator Notes. Use the actual code, build files, configuration and [project architecture](../ARCHITECTURE.md) to establish ownership, dependencies, registration, compatibility and lifecycle. Trace a real call through the affected layers and identify the files and symbols that enforce each contract.

## Feature boundaries

Group operations by the owning domain `*Feature` and identify its consumers. Keep direct database access in `*Repo` implementations. For Exposed, map each table to its owning JVM implementation, shared interface and actual plugin binding, including private tables accessed by a repository. Keep multi-repository workflows in feature implementations and joint writes in the owning transaction. Limit Kotlin interface bodies and accessors to simple delegation or defaults within ten lines.

Start a new domain feature with `./generate_feature.sh`. Use the [UI scenario scaffold](../patterns/mvvm.md#ui-scenario-adding-rules) for a presentation-only module. Retain the generated `common` module for platform-independent contracts, models and logic. Prune unused generated files and modules. Identify owners for models, repositories and configurators. Apply the [route placement and registration rules](../patterns/server-routes.md#server-configurator-extension-points) and [dependency visibility rules](../patterns/gradle-modules.md#dependency-visibility). [Feature boundaries](../patterns/full-stack-feature.md#access--layering-rule-full-stack-feature)

Apply the [feature packages and request model rules](feature-layout.md) and the [feature constants and API endpoint rules](api-endpoints.md).

When an auth task affects module boundaries, trace ownership through the [UI contract](../patterns/auth-ui.md), [session service](../patterns/bearer-auth.md) and [role guard](../patterns/server-routes.md#roles-requirements-handling) as applicable.

Apply the [server module change scope](../patterns/server-runtime.md#server-module-change-scope) to changes in the application `server/` module.

Trace affected local and remote operations through their actual DI bindings, client View, ViewModel, Model and feature, Ktor, server configurator and feature, and storage where applicable. Locate the caller identity check and decide whether the client and server feature contracts can be shared. Include deferred and offline operations where supported. Use the existing Android Activity as the MVVM host and account for recreation. Preserve supported clients, stored formats and historical launch configurations across module moves. [Navigation and MVVM](../patterns/mvvm.md#navigation--mvvm-client)

## Models and serialization

Check each model's file, package and consumers, including inferred uses and platform-specific code. Apply the [class layout, closed-set and naming rules](../CODE_STYLE.md#kotlin-declarations) and the [data serialization rule](../CODE_STYLE.md#model-serialization). Preserve existing representations when moving a model or changing its encoding. [Model ownership](feature-layout.md#package-layout)

Use `kotlinx.serialization` for serialization. Start with its generated or built-in serializers and supported formats. If those cannot meet a concrete requirement, use a `KSerializer` within `kotlinx.serialization`. Handwritten serialization outside the library or a custom format is permissible only when both those paths are impossible or fail the stated requirement. Record the requirement, why each library option fails, and the evidence that the exception preserves compatibility.

For plugin-owned settings, specify and verify the section key, typed singleton, decoding and failure timing, and compatibility of existing configuration. Trace the configuration binding to its consumers. [Feature configuration bindings](../patterns/plugins-and-di.md#feature-configuration-bindings)

Trace automatic and retried calls and test fixtures as well as direct client calls through the [request model lifetime](feature-layout.md#request-model-lifetime). Use independent wire examples to verify fields, defaults, serialized forms and compatibility.
