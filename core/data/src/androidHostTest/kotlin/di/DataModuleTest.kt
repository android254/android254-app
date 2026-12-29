package ke.kotlinke.android254.core.data.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.auth.SecureTokenStore
import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstJobRepository
import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.notifications.OfflineFirstNotificationRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstChapterRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstMemberRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstTopicRepository
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.data.sync.Resendable
import ke.kotlinke.android254.core.data.talks.OfflineFirstTalkSubmissionRepository
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.di.networkModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DataModuleTest : RobolectricTests() {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    private fun startDataKoin() =
        startKoin {
            modules(
                module {
                    single<Context> { ApplicationProvider.getApplicationContext() }
                    single { NetworkConfig("https://example.test") }
                    single { SupabaseConfig("https://auth.example.test", "test-publishable-key") }
                },
                localModule,
                // Declared after localModule so it overrides the file-backed database. The DAOs read from it.
                module {
                    single<Android254Database> { inMemoryDatabase() }
                },
                networkModule,
                dataModule,
            )
        }.koin

    @Test
    fun bindsSecureTokenStoreAsTokenStore() {
        val koin = startDataKoin()

        assertIs<SecureTokenStore>(koin.get<TokenStore>())
    }

    @Test
    fun resolvesConnectivityMonitor() {
        val koin = startDataKoin()

        assertIs<PlatformConnectivityMonitor>(koin.get<ConnectivityMonitor>())
    }

    @Test
    fun resolvesResendRunner() {
        val koin = startDataKoin()

        assertIs<ResendRunner>(koin.get<ResendRunner>())
    }

    @Test
    fun resolvesEachRepositoryByItsConcreteClass() {
        val koin = startDataKoin()

        assertIs<OfflineFirstEventRepository>(koin.get<OfflineFirstEventRepository>())
        assertIs<OfflineFirstRsvpRepository>(koin.get<OfflineFirstRsvpRepository>())
        assertIs<NetworkCheckInRepository>(koin.get<NetworkCheckInRepository>())
    }

    @Test
    fun resolvesEachNewRepositoryByItsConcreteClass() {
        val koin = startDataKoin()

        assertIs<OfflineFirstMemberRepository>(koin.get<OfflineFirstMemberRepository>())
        assertIs<OfflineFirstChapterRepository>(koin.get<OfflineFirstChapterRepository>())
        assertIs<OfflineFirstTopicRepository>(koin.get<OfflineFirstTopicRepository>())
        assertIs<OfflineFirstJobRepository>(koin.get<OfflineFirstJobRepository>())
        assertIs<OfflineFirstConnectionRepository>(koin.get<OfflineFirstConnectionRepository>())
        assertIs<OfflineFirstNotificationRepository>(koin.get<OfflineFirstNotificationRepository>())
        assertIs<OfflineFirstTalkSubmissionRepository>(koin.get<OfflineFirstTalkSubmissionRepository>())
    }

    @Test
    fun resendRunnerGetsEveryResendableRepository() {
        val koin = startDataKoin()

        val talks = koin.get<OfflineFirstTalkSubmissionRepository>()
        val requests = koin.get<ConnectionRequestRepository>(RealConnectionRequestRepository)
        val resendables = koin.getAll<Resendable>()

        assertTrue(resendables.any { it === talks })
        assertTrue(resendables.any { it === requests })
    }
}
