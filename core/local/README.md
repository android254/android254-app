# core/local

`core/local` is Android254's on-device storage: a Room database (bundled SQLite driver in production), DataStore
preferences, and secure storage backed by Keystore on Android and Keychain on iOS. It's a Kotlin Multiplatform library
for android, iosArm64 and iosSimulatorArm64.

It depends on Room, SQLite, DataStore, okio, Paging, kotlinx-coroutines, kotlinx-datetime and `koin-core` only. It has
**no dependency on other `core/...` modules** (no `//core/...` in `module.yaml`), so entities mirror the domain and
network models by field, not by import.

## Public API

- `InstantConverter`: Room type converter that stores `kotlin.time.Instant` as epoch milliseconds.
- `InstantConverter.fromInstant(value)`: `Instant?` to `Long?` (epoch millis).
- `InstantConverter.toInstant(value)`: `Long?` to `Instant?`.

## How to add an entity

1. Add the entity class under `core/local/src/<package>/` as a `@Entity(tableName = "...")` data class with the `Entity`
   suffix. Use `String` IDs, enums stored as `String` names, nullable columns for optional fields, and `Instant` for
   instants.
2. Add the entity to the `@Database(entities = [...])` list in `Android254Database` and bump the database version.
3. Add a DAO for it, and an accessor for that DAO on `Android254Database`.
4. Add the DAO's Koin binding in `localModule`.
5. Add a DAO test under `core/local/test/<package>/` that opens `inMemoryDatabase()`, closes it in `@AfterTest`, and
   asserts on what the queries return.
