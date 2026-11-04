package ke.kotlinke.android254.core.local.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.local.events.VenueDao
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.local.preferences.ThemePreference
import ke.kotlinke.android254.core.local.secure.SecureStorage
import ke.kotlinke.android254.core.local.support.RobolectricTests
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LocalModuleTest : RobolectricTests() {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    private fun startLocalKoin(): Koin =
        startKoin {
            modules(
                module { single<Context> { ApplicationProvider.getApplicationContext() } },
                localModule,
            )
        }.koin

    @Test
    fun resolvesDatabaseAndEveryDao() {
        val koin = startLocalKoin()

        assertNotNull(koin.get<Android254Database>())
        assertNotNull(koin.get<VenueDao>())
        assertNotNull(koin.get<EventDao>())
        assertNotNull(koin.get<SessionDao>())
        assertNotNull(koin.get<MyAttendanceDao>())
        assertNotNull(koin.get<DatabaseTransactionRunner>())
    }

    @Test
    fun resolvesPreferencesAndSecureStorage() =
        runTest {
            val koin = startLocalKoin()

            val preferences = koin.get<AppPreferences>()
            assertEquals(ThemePreference.System, preferences.theme.first())
            assertNotNull(koin.get<SecureStorage>())
        }
}
