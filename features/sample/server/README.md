# Sample server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Responsibility and API

The server `SampleFeature` remains a distinct nominal interface extending the [common contract](../common/README.md). The server plugin binds the interface and `SimpleSampleFeatureService` to the same Koin singleton and registers a qualified routing configurator. The service text is generated when the singleton is created and remains stable for that instance.

The routing configurator installs the GET inside the existing authentication guard, using the shared path segments beneath the common API prefix. The module exposes Sample common and common server dependencies. Its JVM plugin installs the server plugin. The server requires the existing authentication configuration. See the [feature guide](../README.md) for the endpoint and verification guidance.
