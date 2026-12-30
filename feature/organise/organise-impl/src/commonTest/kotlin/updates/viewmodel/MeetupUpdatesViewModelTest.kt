package ke.kotlinke.android254.feature.organise.impl.updates.viewmodel

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeEventUpdateRepository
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
import kotlin.test.assertTrue

class MeetupUpdatesViewModelTest {
    private val eventId = EventId("event-1")
    private val conditions = FakeConditions()
    private val repository = FakeEventUpdateRepository(audienceCount = 42, conditions = conditions)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `it asks first and says how many people it goes to`() =
        runTest {
            val viewModel = opened()

            viewModel.write("We moved to Hall B")

            assertTrue(viewModel.state.value.confirming)
            assertEquals(42, viewModel.state.value.audienceCount)
            assertEquals(emptyList(), viewModel.state.value.sent)
        }

    @Test
    fun `a sent update moves to the list and clears the field`() =
        runTest {
            val viewModel = opened()
            viewModel.write("We moved to Hall B")

            viewModel.onEvent(MeetupUpdatesEvent.SendConfirmed)

            assertEquals(MeetupUpdatesEffect.Sent(42), viewModel.effects.flow.first())
            assertEquals(listOf("We moved to Hall B"), viewModel.sentTexts())
            assertEquals("", viewModel.state.value.text)
        }

    @Test
    fun `a second update is sent too`() =
        runTest {
            val viewModel = opened()
            viewModel.write("We moved to Hall B")
            viewModel.onEvent(MeetupUpdatesEvent.SendConfirmed)
            viewModel.write("We moved to Hall B")
            viewModel.onEvent(MeetupUpdatesEvent.SendConfirmed)

            assertEquals(2, viewModel.sentTexts().size)
        }

    @Test
    fun `an empty update can't be sent`() =
        runTest {
            val viewModel = opened()

            viewModel.write("   ")

            assertFalse(viewModel.state.value.confirming)
        }

    @Test
    fun `a failed send keeps the text`() =
        runTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(offline = true))
            viewModel.write("We moved to Hall B")

            viewModel.onEvent(MeetupUpdatesEvent.SendConfirmed)

            assertEquals(MeetupUpdatesEffect.SendFailed(offline = true), viewModel.effects.flow.first())
            assertEquals("We moved to Hall B", viewModel.state.value.text)
            assertTrue(viewModel.state.value.canSend)
        }

    @Test
    fun `a meetup that ended says it can't be sent`() =
        runTest {
            val viewModel = opened()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Conflict("ended")))
            viewModel.write("We moved to Hall B")

            viewModel.onEvent(MeetupUpdatesEvent.SendConfirmed)

            assertEquals(MeetupUpdatesEffect.SendRefused, viewModel.effects.flow.first())
        }

    private fun opened(): MeetupUpdatesViewModel = MeetupUpdatesViewModel(eventId, repository).apply { onEvent(MeetupUpdatesEvent.Opened) }

    private fun MeetupUpdatesViewModel.write(text: String) {
        onEvent(MeetupUpdatesEvent.TextChanged(text))
        onEvent(MeetupUpdatesEvent.SendClicked)
    }

    private fun MeetupUpdatesViewModel.sentTexts(): List<String> = state.value.sent.map { it.text }
}
