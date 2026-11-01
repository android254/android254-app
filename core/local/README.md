# core/local

`core/local` is Android254's on-device storage: a Room database (bundled SQLite driver in production), DataStore
preferences, and secure storage backed by Keystore on Android and Keychain on iOS. It's a Kotlin Multiplatform library
for android, iosArm64 and iosSimulatorArm64.

It depends on Room, SQLite, DataStore, okio, Paging, kotlinx-coroutines, kotlinx-datetime and `koin-core` only. It has
**no dependency on other `core/...` modules** (no `//core/...` in `module.yaml`), so entities mirror the domain and
network models by field, not by import.

## Public API

### database

- `InstantConverter`: Room type converter that stores `kotlin.time.Instant` as epoch milliseconds.
- `InstantConverter.fromInstant(value)`: `Instant?` to `Long?` (epoch millis).
- `InstantConverter.toInstant(value)`: `Long?` to `Instant?`.
- `Android254Database`: the app's Room database (version 1), with `venueDao()`.
- `Android254DatabaseConstructor`: expect object Room's KSP processor implements per platform for `Android254Database`.
- `buildAndroid254Database(builder)`: finishes a platform builder with the bundled SQLite driver and IO dispatching.
- `android254DatabaseBuilder(context)` (Android): builder for `android254.db` at the app's database path.
- `android254DatabaseBuilder()` (iOS): builder for `android254.db` in the documents directory. Unverified: not built on iOS.

### events

- `VenueEntity`: cached venue (table `venues`); Wi-Fi details are flattened into `wifiNetwork` and `wifiPassword`.
- `VenueDao.upsert(venue)`: inserts or replaces a venue by ID.
- `VenueDao.observe(id)`: emits the cached venue for an ID, or `null` when there is none.

## How to add an entity

1. Add the entity class under `core/local/src/<package>/` as a `@Entity(tableName = "...")` data class with the `Entity`
   suffix. Use `String` IDs, enums stored as `String` names, nullable columns for optional fields, and `Instant` for
   instants.
2. Add the entity to the `@Database(entities = [...])` list in `Android254Database` and bump the database version.
3. Add a DAO for it, and an accessor for that DAO on `Android254Database`.
4. Add the DAO's Koin binding in `localModule`.
5. Add a DAO test under `core/local/test/<package>/` that opens `inMemoryDatabase()`, closes it in `@AfterTest`, and
   asserts on what the queries return.
