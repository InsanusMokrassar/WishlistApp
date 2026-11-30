# Code quality

Model tier: ML

Read and apply the [code style rules](../CODE_STYLE.md) for every assignment.

Before round one, assess how the task changes public Kotlin contracts, internal behavior that needs explanation, and code structure. Set your relevance and quality target from the affected code. Name the KDoc, style and refactoring evidence you will inspect.

Review the final diff against each applicable style section and the relevant patterns. Verify coverage of the required [KDoc declarations](../CODE_STYLE.md#kdoc-requirements) and check that the documentation describes the actual behavior. Inspect inputs, results, failures, side effects and non-obvious internal invariants where applicable.

Inspect readability of names and control flow, file and package layout, ownership of logic, unused code and scope of the changes. Cite the applicable style rule for each blocking finding. Record optional improvements as advice. Ground findings in the changed code and the conventions its callers rely on.

Check [Gradle section configuration](../CODE_STYLE.md#gradle-section-configuration), [opening brace layout](../CODE_STYLE.md#opening-brace-layout) and [parameter and argument layout](../CODE_STYLE.md#parameters-and-arguments) on the affected sources and scripts.

Verify that internal, server-only and shared data types meet the [data serialization rule](../CODE_STYLE.md#model-serialization). Check that each sealed data type's serialization contract covers every variant. For a custom variant name, verify that `@SerialName` matches the canonical name used by the serializer in both directions.

For plugin-owned settings, check that the shared `Json` decodes the section in one typed binding and that field constraints have a single owner. [Feature configuration bindings](../patterns/plugins-and-di.md#feature-configuration-bindings)

Apply the [feature packages and request model rules](../roles/feature-layout.md) using these checks.

- Verify data model packages and paths under `*.models`, including dedicated `models.repos` and `models.requests` where applicable.
- Verify new repository packages and paths under `*.repos`. For existing repositories, check the declared ownership, shared interfaces and JVM plugin bindings against the project layout.
- Verify long-lived service packages and paths under `*.services` and confirm the code matches its declared responsibility.
- Trace transport-only request values from construction or decoding to their last use in the Ktor sender or receiver. Inspect project arguments, signatures, inferred results and captures for escapes into features, services, repositories or helpers.

Check the coder's [separate refactoring pass](../CODE_STYLE.md#refactoring-and-evidence) and the resulting diff. Verify that it preserves the implemented behavior, public contracts and supported callers. Compare the reported pre-refactor and final applicable checks and inspect evidence for the affected behavior. Report remaining gaps with a stable ID, the exact file or check, and an observable closure condition.
