# Phase 14: Design

### Store the full event graph
**Decision:** Room stores events, venues, sponsors (with an event cross-ref carrying role and position), attendee previews (member summaries with an event cross-ref carrying position), sessions, speakers (with a session cross-ref carrying position), my RSVPs and my tickets. An event row keeps `attendeeCount`, the capped list's `totalCount`.
**Why:** `core/data` builds every domain `Event` and `Session` from Room, Room being the single source of truth, and offline event day needs all of it.
**Tradeoff:** More tables now than the event-day screens strictly need. Their shape follows the contract DTOs, so it shouldn't churn.

### Events page through a Room `PagingSource`
**Decision:** Add `androidx.room:room-paging`. The events DAO returns `PagingSource<Int, EventWithDetails>` for a chapter, ordered by `startsAt` then `id`.
**Why:** The domain's `observeEvents` returns `PagingData`. A Room `PagingSource` is what a `RemoteMediator` in `core/data` pairs with.
**Tradeoff:** One more dependency. `paging-common` is already in the catalog.

### Entities don't know the domain or the network
**Decision:** Entities use plain columns: `String` IDs, `String` enum names (`status`, `format`, `role`, `entryType`), nullable columns for optional fields, and `kotlin.time.Instant` stored as epoch milliseconds through one `TypeConverter`.
**Why:** `core/local` depends on no `//core/...` module (epic #50). `core/data` owns every mapping.
**Tradeoff:** The domain's sealed types and enums aren't enforced in SQL; `core/data`'s mappers validate them.

### Relation order comes from a `position` column
**Decision:** Cross-ref rows carry `position`. The `...WithDetails` relation classes expose their lists sorted by `position`.
**Why:** Room `@Relation` doesn't guarantee order, and sponsor, attendee and speaker order is display order.
**Tradeoff:** A sort in Kotlin per read. The lists are small (capped).

### Bundled driver in production, framework driver in Android tests
**Decision:** Production builders use `BundledSQLiteDriver` on both platforms. Android host tests use Robolectric with `Room.inMemoryDatabaseBuilder` and `AndroidSQLiteDriver` (`sqlite-framework`).
**Why:** The architecture picks the bundled driver, and the build spike showed it can't load `sqliteJni` on the host JVM.
**Tradeoff:** The bundled driver stays unverified on Android until it runs on a device; this is logged in the walkthrough.

### Common DAO tests behind a `RobolectricTests` base
**Decision:** DAO tests live in `core/local/test/` and extend `expect abstract class RobolectricTests()`. The Android `actual` is annotated `@RunWith(RobolectricTestRunner::class)`; the iOS one is empty. An `expect fun inMemoryDatabase(): Android254Database` test helper builds the database per platform.
**Why:** Preferences want shared code tested with `kotlin.test` in `test/`, and Room's Android in-memory builder needs a `Context`.
**Tradeoff:** Robolectric runs for non-UI tests, a narrow exception to "Robolectric only for Android-only UI tests", justified by Room needing a `Context`.

### Secure storage follows the intellisoft implementation
**Decision:** `SecureStorage` is a string key-value interface (`get`, `put`, `remove`). On Android, `EncryptedSecureStorage` keeps AES-256/GCM ciphertext (Base64 of IV + ciphertext) in its own DataStore file, through `AesGcmCipher`, whose key comes from Android Keystore. The key provider is an `internal` constructor parameter, so tests pass an in-memory AES key. On iOS, `KeychainSecureStorage` stores one generic-password item per key. Prior art: `../intellisoft_patient_registration/shared` (`AesGcmEncryptor`, `EncryptedTokenStorage`, `KeychainTokenStorage`).
**Why:** Robolectric has no AndroidKeyStore shadow, so the injectable key lets host tests cover the real cipher and storage logic. `EncryptedSharedPreferences` is deprecated. Keychain already encrypts at rest. String keys keep `core/local` free of `core/network`'s `AuthTokensDto`.
**Tradeoff:** The Keystore key lookup and the Keychain code are only checked on a device; both are logged as unverified. `core/data` serializes tokens to strings.

### Schema export off until the first release
**Decision:** `@Database(version = 1, exportSchema = false)`. Each task that adds entities lists them in the same version 1.
**Why:** Nothing has shipped, so no migration is needed yet.
**Tradeoff:** Before the first release, turn export on and start writing migrations.
