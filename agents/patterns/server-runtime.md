# JVM server runtime

## Server module change scope

Manage the plugin list or extend existing code in the application `server/` module within the assigned task scope. For any other change, use an explicit requirement in the original task or its referenced documents, or obtain explicit operator approval before implementation. Changes to the entry point or launch contract require this authorization. Record the requirement or approval reference before editing.

## Server Architecture

### Entry Point

The server has **no Kotlin source files** of its own. It uses `dev.inmo.micro_utils.startup.launcher.MainKt` as its main class (configured in `server/build.gradle`). This reads a JSON config file (first CLI argument), instantiates plugins by reflection, and runs them.

### Startup Flow

```
MainKt (microutils launcher)
  └─ reads config.json (first CLI arg)
  └─ instantiates plugins from "plugins" array by FQCN
  └─ For each plugin: setupDI(config), then startPlugin(koin)
       └─ features.common.server.JVMPlugin
            ├─ features.common.common.JVMPlugin → Plugin
            │    └─ registers: Json, CoroutineScope, ContentType
            ├─ features.common.server.Plugin (Echo service binding)
            ├─ parses Config & KtorConfig from JSON
            ├─ connects to the configured database via Exposed
            ├─ creates VersionsRepo (tables_versions table)
            ├─ registers Ktor configurators:
            │    ├─ WebSockets (with JSON converter)
            │    ├─ ContentNegotiation (JSON)
            │    ├─ GZip compression (min 1024 bytes)
            │    ├─ Authentication (extensible)
            │    ├─ Sessions (extensible)
            │    ├─ StatusPages (extensible)
            │    ├─ CachingHeaders (extensible)
            │    └─ ApplicationRoutingConfigurator (site-root routes)
            │         ├─ APIApplicationRoutingConfigurator (feature routes under /api)
            │         └─ Static file serving at site root `/` (from config.staticFolders)
            ├─ creates EmbeddedServer<Netty> with 32-thread pool
            │    ├─ installs application plugins before ApplicationRoutingConfigurator
            │    └─ installs CallLogging (TRACE in debug, WARN in prod)
            └─ starts server (blocking)
```

### Server Configuration Model

When adding settings read from the server configuration file, add a valid example to [server/sample.config.json](../../server/sample.config.json). Match the section key, field structure and value types used by the actual decoder. Use placeholders for credentials and other sensitive values.

For each feature with a server `JVMPlugin`, include its fully qualified object name in the sample configuration's `plugins` array. Use the Kotlin package declared by the plugin followed by `.JVMPlugin`.

[Production configuration](../../README.md#server-configuration) documents the launcher fields and plugin list. [Local development](../../README.md#running-the-server-with-the-web-client) uses `server/dev.config.json` and SQLite.

| Field | Type | Purpose |
|---|---|---|
| `host` | String | Ktor bind address (default `"0.0.0.0"`) |
| `port` | Int | Ktor bind port (default `8083` in model, `8196` in sample) |
| `publicHost` | String | Public hostname for link generation |
| `wss` | Boolean | Use `wss://` scheme for WebSocket links |
| `staticFolders` | Map<String, String> | URL path prefix → local directory |
| `database.url` | String | JDBC URL |
| `database.username` | String | DB username |
| `database.password` | String | DB password |
| `plugins` | List<String> | FQCNs of `StartPlugin` objects, loaded by reflection |

`DEBUG=true` environment variable switches Ktor into development mode and raises log verbosity to TRACE.

## Database infrastructure

- Exposed uses JDBC with PostgreSQL in production and SQLite in local development and the served-browser gate.
- Connection established eagerly in `DatabaseConfig` data class constructor.
- A `VersionsRepo<Database>` tracks schema versions in a `tables_versions` key-value table (`table_name: String → version: Int`).

Follow the [repository ownership and initialization rules](crud-repo.md#exposed-ownership-and-initialization) for Exposed tables.
