package ke.kotlinke.android254.core.data.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.auth.SecureTokenStore
import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.di.networkModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertIs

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
                },
                localModule,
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
}
