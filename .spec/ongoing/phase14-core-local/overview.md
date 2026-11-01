# Phase 14: core/local

## Goal

Build `core/local`, the app's on-device storage: a Room (KMP) database with the bundled SQLite driver holding everything a screen needs offline on event day, DataStore preferences, and secure token storage on Android Keystore and iOS Keychain. It delivers epic #50 (sub-issues #51–#54), so `core/data` can make Room its single source of truth and replace `InMemoryTokenStore`.

## What This Phase Delivers

- A `core/local` KMP module (android, iosArm64, iosSimulatorArm64) that depends on no `//core/...` module (#51).
- `Android254Database`: built per platform with the database file path, bundled SQLite driver in production, in-memory in tests (#51).
- Entities and DAOs with `Flow` queries for the full event graph (events, venues, sponsors, attendee previews, sessions, speakers) plus my RSVPs and my tickets. The events DAO exposes a Room `PagingSource` (#52).
- `AppPreferences` on multiplatform DataStore: theme, home chapter, onboarding done (#53).
- `SecureStorage`: on Android, AES/GCM ciphertext in DataStore under an Android Keystore key; on iOS, Keychain items (#54).
- A Koin `localModule` and a `core/local/README.md` listing every public declaration.

## Out of Scope

- Notification settings in DataStore. The contract leaves their payload to the Notifications feature's first sub-issue, so they arrive with that feature.
- DTO ↔ entity and entity ↔ domain mapping, `RemoteMediator`, and adapting `SecureStorage` to `core/network`'s `TokenStore`: all `core/data`.
- Adding `localModule` to `shared`'s `initKoin`, which happens with the first real repository.
- iOS builds and tests (Xcode is uninstalled). The iOS code is written but logged as unverified.
- Schema export and migrations, until the first release.

## Success Criteria

- `./kotlin test -m core/local -p android` passes. DAO tests run against an in-memory database and assert query results (epic acceptance).
- Preference tests read back written values. Secure-storage tests store, read and clear values, and show the stored bytes aren't plaintext.
- `scripts/lint.sh` is clean.
- `core/local/module.yaml` lists no `//core/...` dependency.

## Related Docs

- `docs/architecture.md`: the stack table (Local data), the build-spike Room notes, module layout, and the `TokenStore` decision.
- `docs/roadmap.md`: Module layout and Sprint 2 Track B.
- `docs/requirements.md`: Domain → Repositories (list orders the DAOs must match).
- `docs/preferences.md`: Testing and Dependency injection.
- Prior art: `../intellisoft_patient_registration/shared` (`AesGcmEncryptor`, `EncryptedTokenStorage`, `KeychainTokenStorage`).
