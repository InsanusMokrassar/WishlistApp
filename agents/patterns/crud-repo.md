# Pattern: CRUD Repository (Exposed + cache)

Apply the [feature package layout](../roles/feature-layout.md#package-layout) and [value-class property naming rule](../CODE_STYLE.md#value-class-property-naming).

This is the canonical pattern for adding a persistent, cache-backed CRUD repository to a feature. Names use a generic `Item` entity — replace `Item`/`ItemId`/`ItemName` and `FEATURE_NAME` with your feature's own types.

Use domain types owned by the feature. Trace the registered repository through the application’s dependency injection before adding or moving a data-access operation.

## Shared models in `common/src/commonMain/kotlin/models`

Define three model types:

- **`Id`** — inline value class wrapping a primitive (used as the primary key):
  ```kotlin
  @Serializable @JvmInline value class ItemId(val long: Long)
  ```
- **`NewObject`** — data sent on create (no id yet):
  ```kotlin
  @Serializable data class NewItem(override val name: ItemName) : Item
  ```
- **`RegisteredObject`** — stored entity returned after create/read (carries the id):
  ```kotlin
  @Serializable data class RegisteredItem(val id: ItemId, override val name: ItemName) : Item
  ```

A sealed `Item` interface must be used as the shared base for `NewItem` and `RegisteredItem`; fields common to both variants are declared there.

Auxiliary value types (e.g. `ItemName`) should also be inline value classes so they carry type-safety with zero runtime overhead:

```kotlin
@Serializable @JvmInline value class ItemName(val string: String)
```

## Repository interfaces in `common/src/commonMain/kotlin/repos`

Put data types that belong only to repository operations and have only repository consumers under `models/repos` in the owning source set. Keep domain types used by features in their domain models package.

Declare a `*Repo` interface in the owning module’s `commonMain` for each externally used Exposed table. Use a JVM implementation named `Exposed*Repo`. Modules and features access those operations through the repository interface. Keep the Exposed `Table` declaration and all direct table access inside its owning implementation. A private table nested in the only class that accesses it can share that class’s repository contract. Keep multi-table writes and their locks in one transaction when atomicity requires it.

Split the repository into three interfaces:

```kotlin
// ReadItemsRepo.kt
interface ReadItemsRepo : ReadCRUDRepo<RegisteredItem, ItemId>

// WriteItemsRepo.kt
interface WriteItemsRepo : WriteCRUDRepo<RegisteredItem, ItemId, NewItem>

// ItemsRepo.kt
interface ItemsRepo : ReadItemsRepo, WriteItemsRepo, CRUDRepo<RegisteredItem, ItemId, NewItem>
```

- `ReadCRUDRepo`, `WriteCRUDRepo`, and `CRUDRepo` are from `dev.inmo.micro_utils.repos`.
- Splitting read and write allows consumers that only need read access to depend only on `ReadItemsRepo`.

## Cache repository

Place a reusable multiplatform cache in the owning common module's `repos` package when both clients and the server need it. A server-only cache belongs in the server module's `repos` package.

Wrap the real repo with `FullCRUDCacheRepo` from `dev.inmo.micro_utils.repos.cache.full`:

```kotlin
class CacheItemsRepo(
    parentRepo: ItemsRepo,
    scope: CoroutineScope,
    kvCache: KeyValueRepo<ItemId, RegisteredItem> = MapKeyValueRepo(),
    locker: SmartRWLocker = SmartRWLocker()
) : ItemsRepo, FullCRUDCacheRepo<RegisteredItem, ItemId, NewItem>(
    crudRepo = parentRepo,
    kvCache = kvCache,
    scope = scope,
    skipStartInvalidate = false,
    locker = locker,
    idGetter = RegisteredItem::id
)
```

- `kvCache` defaults to an in-memory `MapKeyValueRepo`; swap for a persistent implementation if needed.
- `skipStartInvalidate = false` causes the cache to pre-fill from the DB on startup.
- `idGetter` is a function reference pointing to the id property of the registered type.

## Exposed implementation in `server/src/jvmMain/kotlin/repos`

Extend `AbstractExposedCRUDRepo` from `dev.inmo.micro_utils.repos.exposed`:

```kotlin
class ExposedItemsRepo(
    override val database: Database
) : ItemsRepo, AbstractExposedCRUDRepo<RegisteredItem, ItemId, NewItem>(tableName = "items") {

    private val idColumn = long("id").autoIncrement()
    private val nameColumn = text("name").uniqueIndex()

    override val primaryKey = PrimaryKey(idColumn)

    override val ResultRow.asObject: RegisteredItem
        get() = RegisteredItem(
            id = ItemId(get(idColumn)),
            name = ItemName(get(nameColumn))
        )

    override val ResultRow.asId: ItemId
        get() = ItemId(get(idColumn))

    override val selectById: (ItemId) -> Op<Boolean> = { idColumn.eq(it.long) }

    override fun update(id: ItemId?, value: NewItem, it: UpdateBuilder<Int>) {
        it[nameColumn] = value.name.string
    }

    override fun InsertStatement<Number>.asObject(value: NewItem): RegisteredItem =
        RegisteredItem(
            id = ItemId(this[idColumn]),
            name = value.name
        )

    init { initTable() }
}
```

- `initTable()` (from `dev.inmo.micro_utils.repos.exposed`) runs `SchemaUtils.createMissingTablesAndColumns` inside a transaction on `init`.
- The `update` function is called for both insert-fill and explicit update paths; `id` is `null` during insert.
- `InsertStatement<Number>.asObject` constructs the registered object from the auto-generated id returned by the insert statement.

## Server DI wiring in `server/src/jvmMain/kotlin/JVMPlugin.kt`

Register `ExposedItemsRepo` as a plain `single`, then wrap it in `CacheItemsRepo` and bind both `ReadItemsRepo` and `WriteItemsRepo` via `singleWithBinds`:

```kotlin
object JVMPlugin : StartPlugin {
    override fun Module.setupDI(config: JsonObject) {
        with(Plugin) { setupDI(config) }

        single { ExposedItemsRepo(get()) }           // raw DB repo; only needed for cache wiring
        singleWithBinds<ItemsRepo> {
            CacheItemsRepo(parentRepo = get<ExposedItemsRepo>(), scope = get())
        }
    }

    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
        Plugin.startPlugin(koin)
    }
}
```

- `singleWithBinds` registers the `CacheItemsRepo` as `ItemsRepo`, `ReadItemsRepo`, and `WriteItemsRepo` simultaneously — any consumer that injects any of those three interfaces gets the cache-backed instance.
- `ExposedItemsRepo` is registered separately so it can be retrieved by type when constructing `CacheItemsRepo`; consumers should never inject it directly.

Load the owning server plugin alongside the common server plugin that provides `Database`. The server feature receives the repository interface from this binding. Client consumers can depend on the interface in common and supply their own local implementation.

## Existing common module wiring

The [users common JVM plugin](../../features/users/common/src/jvmMain/kotlin/JVMPlugin.kt)
binds `ExposedUsersRepo` behind the cache and its read/write interfaces. The
[users server JVM plugin](../../features/users/server/src/jvmMain/kotlin/JVMPlugin.kt)
delegates setup and startup to the common plugin and registers server routes.
Follow the existing delegation, dependencies and shared database binding when
changing these repositories. Check those bindings and their consumers when
ownership moves as part of the task.

## Exposed ownership and initialization

Declare a `*Repo` interface in the owning module’s `commonMain` for each externally used Exposed table. Place a new server-only `Exposed*Repo` in `server/src/jvmMain/kotlin/repos`. Follow the existing binding for repositories already owned by a common JVM module. Modules and features access those operations through the repository interface. Keep the Exposed `Table` declaration and all direct table access inside its owning implementation. A private table nested in the only class that accesses it can share that class’s repository contract. Keep multi-table writes and their locks in one transaction when atomicity requires it.

Keep wholly internal tables inside the implementation that uses them. Expose their operations through the owning repository contract. A group of internal tables can share the contract and transaction.

Initialize each Exposed table in an `init` block with `initTable()` from `dev.inmo.micro_utils.repos.exposed`.

Prefer a fully cached repository for CRUD, with a cache over Exposed. A non-CRUD or key-value repository can bind its Exposed implementation directly. [Database infrastructure](server-runtime.md#database-infrastructure)
