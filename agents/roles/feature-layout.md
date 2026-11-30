# Feature packages and request models

## Package layout

- Place data models in the owning module's `*.models` package. Data models represent data. Keep business operations in the feature or service. Use `*.models.repos` for types owned and consumed exclusively by repositories, including storage and projection records.
- Place repositories in `*.repos`. Keep shared repository interfaces in the owning common source set. Put new server-only Exposed implementations in the owning server's `jvmMain` source set under `repos`. Existing repositories can live in a feature's `common/jvmMain` under `repo`. Preserve their ownership and plugin delegation when a change leaves that boundary intact. [Repository wiring](../patterns/crud-repo.md#existing-common-module-wiring)
- Place long-lived services in `*.services`. A service owns internal operations that use or coordinate repositories. Repositories own direct data access and their transaction boundaries.
- Place short, stateless declarations that serve a single purpose in the owning module's `utils` package under `src/<sourceSet>/kotlin/utils/`.
- Match directory paths to package declarations. Keep common declarations in the owning feature's common module when their behavior is platform-independent.

## Request model lifetime

Place a transport-only HTTP request model in the owning common module's `*.models.requests` package. In either direction of the exchange, construct the model from domain arguments inside the sending Ktor implementation and consume it there through the configured serializer. A deferred encoding callback captures only domain values and constructs the model at encoding time.

Decode the received model inside the receiving Ktor handler, such as a server route. Unpack it there. Pass only domain arguments and any verified caller identity to project constructors and methods. This includes feature, service and repository contracts and project helpers. Keep request instances local to encoding or decoding. Check inferred returns, properties, collection elements, callbacks and captured variables for escapes.

Keep commands with an independent business or storage purpose in `*.models`. Preserve their durable representations, along with existing HTTP field names, defaults and version checks. Use independent encoded wire data for HTTP fixtures and assertions.
