package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.domain.repository.AuthRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RepositoryModuleTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `each repository interface resolves to its fake`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        assertIs<FakeAuthRepository>(koin.get<AuthRepository>())
        assertIs<FakeChapterRepository>(koin.get<ChapterRepository>())
        assertIs<FakeCheckInRepository>(koin.get<CheckInRepository>())
        assertIs<FakeConnectionRepository>(koin.get<ConnectionRepository>())
        assertIs<FakeEventRepository>(koin.get<EventRepository>())
        assertIs<FakeJobRepository>(koin.get<JobRepository>())
        assertIs<FakeMemberRepository>(koin.get<MemberRepository>())
        assertIs<FakeNotificationRepository>(koin.get<NotificationRepository>())
        assertIs<FakeRsvpRepository>(koin.get<RsvpRepository>())
        assertIs<FakeTalkSubmissionRepository>(koin.get<TalkSubmissionRepository>())
        assertIs<FakeTopicRepository>(koin.get<TopicRepository>())
    }

    @Test
    fun `app starts signed in as the fixture member`() =
        runTest {
            initKoin()
            val member =
                KoinPlatformTools
                    .defaultContext()
                    .get()
                    .get<MemberRepository>()
                    .observeMe()
                    .first()
            assertEquals(DomainResult.Success(Fixtures.me), member)
        }

    @Test
    fun `a read failure on the bound conditions reaches the event and member reads`() =
        runTest {
            initKoin()
            val koin = KoinPlatformTools.defaultContext().get()
            koin.get<FakeConditions>().set(FakeConditionsState(readFailure = DomainError.Network))
            val event = koin.get<EventRepository>().observeEvent(Fixtures.events.first().id).first()
            val me = koin.get<MemberRepository>().observeMe().first()
            assertEquals(DomainResult.Failure(DomainError.Network), event)
            assertEquals(DomainResult.Failure(DomainError.Network), me)
        }
}
