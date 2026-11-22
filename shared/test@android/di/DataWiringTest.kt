package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstChapterRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstMemberRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstTopicRepository
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
class DataWiringTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    private fun startWith(vararg overrides: Module): Koin =
        startKoin {
            modules(listOf(appModule, androidContextModule(RuntimeEnvironment.getApplication())) + overrides)
        }.koin

    @Test
    fun `default app module keeps the three repositories on their fakes`() {
        val koin = startWith()
        assertIs<FakeEventRepository>(koin.get<EventRepository>())
        assertIs<FakeRsvpRepository>(koin.get<RsvpRepository>())
        assertIs<FakeCheckInRepository>(koin.get<CheckInRepository>())
    }

    @Test
    fun `member, chapter and topic data come from the real repositories and the functions API`() {
        val koin = startWith()
        assertIs<OfflineFirstMemberRepository>(koin.get<MemberRepository>())
        assertIs<OfflineFirstChapterRepository>(koin.get<ChapterRepository>())
        assertIs<OfflineFirstTopicRepository>(koin.get<TopicRepository>())
        assertEquals(BackendConfig.functionsUrl(koin.get<SupabaseConfig>().url), koin.get<NetworkConfig>().baseUrl)
    }

    @Test
    fun `auth is bound to the real repository`() {
        val koin = startWith()
        assertFalse(koin.get<AuthRepository>() is FakeAuthRepository)
    }

    @Test
    fun `event switch line binds the real event repository`() {
        val koin = startWith(module { single<EventRepository> { get<OfflineFirstEventRepository>() } })
        assertIs<OfflineFirstEventRepository>(koin.get<EventRepository>())
    }

    @Test
    fun `rsvp switch line binds the real rsvp repository`() {
        val koin = startWith(module { single<RsvpRepository> { get<OfflineFirstRsvpRepository>() } })
        assertIs<OfflineFirstRsvpRepository>(koin.get<RsvpRepository>())
    }

    @Test
    fun `check-in switch line binds the real check-in repository`() {
        val koin = startWith(module { single<CheckInRepository> { get<NetworkCheckInRepository>() } })
        assertIs<NetworkCheckInRepository>(koin.get<CheckInRepository>())
    }
}
