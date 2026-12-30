package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeSavedSessionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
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

class SavedSessionsViewModelTest {
    private val talk = Fixtures.openingTalk.id

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `pressing the bookmark saves and unsaves the session`() {
        val viewModel = SavedSessionsViewModel(FakeSavedSessionRepository())

        viewModel.onEvent(SavedSessionsEvent.SaveToggled(talk))
        assertEquals(setOf(talk), viewModel.state.value.savedIds)

        viewModel.onEvent(SavedSessionsEvent.SaveToggled(talk))
        assertEquals(emptySet(), viewModel.state.value.savedIds)
    }

    @Test
    fun `a save that fails says so and changes nothing`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            val viewModel = SavedSessionsViewModel(FakeSavedSessionRepository(conditions = conditions))

            viewModel.onEvent(SavedSessionsEvent.SaveToggled(talk))

            assertEquals(SavedSessionsEffect.SaveFailed, viewModel.effects.flow.first())
            assertEquals(emptySet(), viewModel.state.value.savedIds)
        }
}
