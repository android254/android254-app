# core/data

`core/data` is Android254's data layer: it implements the repository interfaces from `core/domain` on top of
`core/network` (remote) and `core/local` (on-device storage), maps DTOs, entities and domain models, and turns network
errors into `DomainError`. It's a Kotlin Multiplatform library for android, iosArm64 and iosSimulatorArm64.

It depends on `core/domain`, `core/network`, `core/local`, Koin core, kotlinx-coroutines, kotlinx-datetime,
kotlinx-serialization and Paging only. It has no feature or `core/ui` dependency. Only this module sees DTOs, entities and
domain models together.

## Public API

Empty for now. Internal helpers aren't listed.

## Tests

- `./kotlin test -m data`: unit and Robolectric tests for the module.
- Test support: `inMemoryDatabase()` and `RobolectricTests` under `test/support/`, with Android and iOS actuals.
