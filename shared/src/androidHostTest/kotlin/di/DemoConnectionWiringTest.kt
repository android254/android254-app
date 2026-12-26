package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.connectionrequests.ConnectionRequestRepository
import ke.kotlinke.android254.core.domain.repository.ConnectionRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.demo.enableDemoMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertIs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DemoConnectionWiringTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `in demo mode a request sent offline reads RequestSent once back online`() =
        runTest {
            val koin = startKoin { modules(appModule, androidContextModule(RuntimeEnvironment.getApplication())) }.koin
            enableDemoMode()
            val conditions = koin.get<FakeConditions>()
            val target = Fixtures.members.first { member -> member.id != Fixtures.me.id && Fixtures.connections.none { it.member.id == member.id } }.id

            conditions.set(FakeConditionsState(offline = true))
            koin.get<ConnectionRequestRepository>().send(target, null)
            conditions.set(FakeConditionsState(offline = false))

            val state = koin.get<ConnectionRepository>().observeConnectionState(target).first()
            assertIs<ConnectionState.RequestSent>(assertIs<DomainResult.Success<ConnectionState>>(state).value)
        }
}
