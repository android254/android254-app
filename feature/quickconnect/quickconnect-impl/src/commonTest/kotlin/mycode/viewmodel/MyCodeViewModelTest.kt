package ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MyCodeViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the code shows the payload, name, handle and location`() =
        runTest {
            val viewModel = viewModel(location = "Nairobi")

            val ready = assertIs<MyCode.Ready>(viewModel.state.value.code)
            assertEquals(Fixtures.meCode, ready.payload)
            assertEquals(Fixtures.me.displayName, ready.name)
            assertEquals(Fixtures.me.githubHandle, ready.handle)
            assertEquals("Nairobi", ready.location)
        }

    @Test
    fun `a member with no location has a null location`() =
        runTest {
            val viewModel = viewModel()

            val ready = assertIs<MyCode.Ready>(viewModel.state.value.code)
            assertNull(ready.location)
        }

    @Test
    fun `a code that cannot be read shows the error and retry recovers`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(conditions = conditions)
            assertEquals(MyCode.Error, viewModel.state.value.code)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(MyCodeEvent.Retry)

            assertIs<MyCode.Ready>(viewModel.state.value.code)
        }

    @Test
    fun `sharing sends the handle text to the share sheet and is tracked`() =
        runTest {
            val share = FakeShareService()
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(share = share, analytics = analytics)

            viewModel.onEvent(MyCodeEvent.ShareTapped)

            assertEquals(listOf("Connect with me on Android254: @${Fixtures.me.githubHandle}"), share.shared)
            assertEquals(listOf(RecordingAnalytics.Call.Track("quick_connect_code_shared", emptyMap())), analytics.calls)
        }

    @Test
    fun `tapping reset opens the dialog and cancel closes it`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(MyCodeEvent.ResetTapped)
            assertTrue(viewModel.state.value.confirmingReset)

            viewModel.onEvent(MyCodeEvent.CancelReset)
            assertFalse(viewModel.state.value.confirmingReset)
        }

    @Test
    fun `confirming reset replaces the payload, closes the dialog and shows the toast`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics)
            viewModel.onEvent(MyCodeEvent.ResetTapped)

            viewModel.onEvent(MyCodeEvent.ConfirmReset)

            val ready = assertIs<MyCode.Ready>(viewModel.state.value.code)
            assertNotEquals(Fixtures.meCode, ready.payload)
            assertFalse(viewModel.state.value.confirmingReset)
            assertFalse(viewModel.state.value.resetting)
            assertEquals(MyCodeEffect.ShowToast(MyCodeToast.Reset), viewModel.effects.flow.first())
            assertEquals(listOf(RecordingAnalytics.Call.Track("quick_connect_code_reset", emptyMap())), analytics.calls)
        }

    @Test
    fun `a failed reset keeps the payload and shows the failure toast`() =
        runTest {
            val conditions = FakeConditions()
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(conditions = conditions, analytics = analytics)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            viewModel.onEvent(MyCodeEvent.ResetTapped)

            viewModel.onEvent(MyCodeEvent.ConfirmReset)

            val ready = assertIs<MyCode.Ready>(viewModel.state.value.code)
            assertEquals(Fixtures.meCode, ready.payload)
            assertFalse(viewModel.state.value.resetting)
            assertEquals(MyCodeEffect.ShowToast(MyCodeToast.ResetFailed), viewModel.effects.flow.first())
            assertTrue(analytics.calls.isEmpty())
        }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        conditions: FakeConditions = FakeConditions(),
        share: FakeShareService = FakeShareService(),
        analytics: RecordingAnalytics = RecordingAnalytics(),
        location: String? = null,
    ): MyCodeViewModel {
        val members =
            Fixtures.members.map { member ->
                when (member.id) {
                    Fixtures.me.id -> member.copy(location = location)
                    else -> member
                }
            }
        return MyCodeViewModel(
            connections = FakeConnectionRepository(session, conditions = conditions),
            members = FakeMemberRepository(session, members = members, conditions = conditions),
            shareService = share,
            analytics = analytics,
        )
    }
}
