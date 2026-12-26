package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.NotificationRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeJobRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRsvpRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.demo.DemoModeSwitch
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
    fun `the repositories not yet backed by the API resolve to their fakes`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        assertIs<FakeCheckInRepository>(koin.get<CheckInRepository>())
    }

    @Test
    fun `demo mode keeps jobs, connections and talk submissions on their fakes`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        koin.get<DemoModeSwitch>().enable()
        assertIs<FakeConnectionRepository>(koin.get<ConnectionRepository>())
        assertIs<FakeJobRepository>(koin.get<JobRepository>())
        assertIs<FakeTalkSubmissionRepository>(koin.get<TalkSubmissionRepository>())
    }

    @Test
    fun `demo mode serves connection requests from the fake`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        koin.get<DemoModeSwitch>().enable()
        assertIs<FakeConnectionRequestRepository>(koin.get<ConnectionRequestRepository>())
    }

    @Test
    fun `demo mode keeps events and RSVPs and notifications on their fakes`() {
        initKoin()
        val koin = KoinPlatformTools.defaultContext().get()
        koin.get<DemoModeSwitch>().enable()
        assertIs<FakeEventRepository>(koin.get<EventRepository>())
        assertIs<FakeRsvpRepository>(koin.get<RsvpRepository>())
        assertIs<FakeNotificationRepository>(koin.get<NotificationRepository>())
    }

    @Test
    fun `the API is served from the Supabase project's functions`() {
        assertEquals("https://abc.supabase.co/functions", BackendConfig.functionsUrl("https://abc.supabase.co/"))
    }

    @Test
    fun `in demo mode a read failure on the bound conditions reaches the event reads`() =
        runTest {
            initKoin()
            val koin = KoinPlatformTools.defaultContext().get()
            koin.get<DemoModeSwitch>().enable()
            koin.get<FakeConditions>().set(FakeConditionsState(readFailure = DomainError.Network))
            val event = koin.get<EventRepository>().observeEvent(Fixtures.events.first().id).first()
            assertEquals(DomainResult.Failure(DomainError.Network), event)
        }
}
