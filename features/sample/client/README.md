# Sample client

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Responsibility and API

The client `SampleFeature` remains a distinct nominal interface extending the [common contract](../common/README.md). `KtorSampleFeature` sends a GET using the shared relative path and returns the response body as text. Request failures propagate to the caller.

The client plugin binds both `KtorSampleFeature` and the client interface to the same Koin singleton. Platform wrappers install the plugin. The module exposes Sample common and common client dependencies. The injected HTTP client supplies the configured API base URL and authentication. See the [feature guide](../README.md) for the bearer-protected endpoint and verification guidance.
