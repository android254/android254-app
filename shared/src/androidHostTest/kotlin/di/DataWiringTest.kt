package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstConnectionRepository
import ke.kotlinke.android254.core.data.community.OfflineFirstJobRepository
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstChapterRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstMemberRepository
import ke.kotlinke.android254.core.data.people.OfflineFirstTopicRepository
import ke.kotlinke.android254.core.data.talks.OfflineFirstTalkSubmissionRepository
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataWiringTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    private fun startWith(): Koin =
        startKoin {
            modules(listOf(appModule, androidContextModule(RuntimeEnvironment.getApplication())))
        }.koin

    @Test
    fun `check-ins come from the real repository outside demo mode`() {
        val koin = startWith()
        assertIs<NetworkCheckInRepository>(koin.get<CheckInRepository>())
    }

    @Test
    fun `member, chapter, topic, event and rsvp data come from the real repositories and the functions API`() {
        val koin = startWith()
        assertIs<OfflineFirstMemberRepository>(koin.get<MemberRepository>())
        assertIs<OfflineFirstChapterRepository>(koin.get<ChapterRepository>())
        assertIs<OfflineFirstTopicRepository>(koin.get<TopicRepository>())
        assertIs<OfflineFirstEventRepository>(koin.get<EventRepository>())
        assertIs<OfflineFirstRsvpRepository>(koin.get<RsvpRepository>())
        assertEquals(BackendConfig.functionsUrl(koin.get<SupabaseConfig>().url), koin.get<NetworkConfig>().baseUrl)
    }

    @Test
    fun `jobs, connections and talk submissions come from the real repositories outside demo mode`() {
        val koin = startWith()
        assertIs<OfflineFirstJobRepository>(koin.get<JobRepository>())
        assertIs<OfflineFirstConnectionRepository>(koin.get<ConnectionRepository>())
        assertIs<OfflineFirstTalkSubmissionRepository>(koin.get<TalkSubmissionRepository>())
    }

    @Test
    fun `auth is bound to the real repository`() {
        val koin = startWith()
        assertFalse(koin.get<AuthRepository>() is FakeAuthRepository)
    }
}
