package ke.kotlinke.android254.core.network.di

import io.ktor.client.HttpClient
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.auth.AuthApi
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.network.community.ConnectionsApi
import ke.kotlinke.android254.core.network.community.JobsApi
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.notifications.NotificationsApi
import ke.kotlinke.android254.core.network.people.ChaptersApi
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.people.TopicsApi
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class NetworkModuleTest {
    private val testModule =
        module {
            single { NetworkConfig("https://example.test") }
            single { SupabaseConfig("https://auth.example.test", "test-publishable-key") }
            single<TokenStore> { InMemoryTokenStore() }
        }

    private fun startedKoin(): KoinApplication = koinApplication { modules(testModule, networkModule) }

    @Test
    fun `every API interface resolves from the module`() {
        val app = startedKoin()
        try {
            val koin = app.koin
            assertNotNull(koin.get<AuthApi>())
            assertNotNull(koin.get<MembersApi>())
            assertNotNull(koin.get<ChaptersApi>())
            assertNotNull(koin.get<TopicsApi>())
            assertNotNull(koin.get<EventsApi>())
            assertNotNull(koin.get<RsvpApi>())
            assertNotNull(koin.get<CheckInApi>())
            assertNotNull(koin.get<JobsApi>())
            assertNotNull(koin.get<ConnectionsApi>())
            assertNotNull(koin.get<TalkSubmissionsApi>())
            assertNotNull(koin.get<NotificationsApi>())
        } finally {
            app.close()
        }
    }

    @Test
    fun `HttpClient resolves to the same instance twice`() {
        val app = startedKoin()
        try {
            val first: HttpClient = app.koin.get()
            val second: HttpClient = app.koin.get()
            assertSame(first, second)
        } finally {
            app.close()
        }
    }
}
