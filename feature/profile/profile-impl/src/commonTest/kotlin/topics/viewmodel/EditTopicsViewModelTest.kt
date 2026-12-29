package ke.kotlinke.android254.feature.profile.impl.topics.viewmodel

import ke.kotlinke.android254.core.domain.people.MAX_CUSTOM_TOPICS
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val OWN_TOPIC = "Ktor plugins"

class EditTopicsViewModelTest {
    private val conditions = FakeConditions()
    private val repository = FakeTopicRepository(FakeSession(), conditions = conditions)
    private val mine =
        Fixtures.me.topics.items
            .map { it.name }
            .toSet()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the sheet opens with the member's topics selected`() {
        val state = openSheet().state.value

        assertEquals(mine, state.selected)
        assertEquals(3, state.selectedCount)
        assertFalse(state.changed)
    }

    @Test
    fun `every topic is in a group including ones with no category`() {
        val names =
            openSheet()
                .state.value.groups
                .flatMap { group -> group.choices.map { it.name } }

        assertEquals(Fixtures.topics.map { it.name }.toSet(), names.toSet())
    }

    @Test
    fun `adding is offered only when no topic has that name`() {
        val viewModel = openSheet()

        viewModel.onEvent(EditTopicsEvent.QueryChanged("  jetpack   COMPOSE "))
        assertNull(viewModel.state.value.addable)

        viewModel.onEvent(EditTopicsEvent.QueryChanged("  $OWN_TOPIC "))
        assertEquals(OWN_TOPIC, viewModel.state.value.addable)
    }

    @Test
    fun `a link can't be added`() {
        val viewModel = openSheet()

        viewModel.onEvent(EditTopicsEvent.QueryChanged("https://example.com"))

        assertNull(viewModel.state.value.addable)
        assertTrue(viewModel.state.value.nameInvalid)
    }

    @Test
    fun `an added topic is selected under the member's own topics`() {
        val viewModel = openSheet()

        viewModel.add(OWN_TOPIC)

        val state = viewModel.state.value
        assertEquals("", state.query)
        assertEquals(TopicGroup(TopicGroupKind.Mine, listOf(TopicChoice(OWN_TOPIC, selected = true))), state.groups.first())
    }

    @Test
    fun `saving stores the chosen and created topics`() =
        runTest {
            val viewModel = openSheet()
            viewModel.add(OWN_TOPIC)
            viewModel.onEvent(EditTopicsEvent.TopicToggled(Fixtures.compose.name))

            viewModel.onEvent(EditTopicsEvent.SaveClicked)

            assertEquals(EditTopicsEffect.Saved, viewModel.effects.flow.first())
            assertEquals(
                mine - Fixtures.compose.name + OWN_TOPIC,
                repository
                    .observeMyTopics()
                    .first()
                    .map { it.name }
                    .toSet(),
            )
        }

    @Test
    fun `nothing is saved when the sheet is closed`() =
        runTest {
            val viewModel = openSheet()
            viewModel.add(OWN_TOPIC)

            viewModel.onEvent(EditTopicsEvent.Closed)
            viewModel.onEvent(EditTopicsEvent.Opened)

            assertEquals(mine, viewModel.state.value.selected)
        }

    @Test
    fun `a failed save keeps the selection`() {
        val viewModel = openSheet()
        viewModel.add(OWN_TOPIC)
        conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

        viewModel.onEvent(EditTopicsEvent.SaveClicked)

        val state = viewModel.state.value
        assertEquals(EditTopicsProblem.SaveFailed, state.problem)
        assertEquals(mine + OWN_TOPIC, state.selected)
        assertFalse(state.saving)

        conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
        viewModel.onEvent(EditTopicsEvent.SaveClicked)
        assertEquals(EditTopicsProblem.ServerFailed, viewModel.state.value.problem)
    }

    @Test
    fun `Reset goes back to the saved topics`() {
        val viewModel = openSheet()
        viewModel.add(OWN_TOPIC)
        viewModel.onEvent(EditTopicsEvent.TopicToggled(Fixtures.compose.name))

        viewModel.onEvent(EditTopicsEvent.ResetClicked)

        assertEquals(mine, viewModel.state.value.selected)
        assertFalse(viewModel.state.value.changed)
    }

    @Test
    fun `a member can't go over the limit of their own topics`() {
        val viewModel = openSheet()
        repeat(MAX_CUSTOM_TOPICS) { viewModel.add("My topic $it") }

        viewModel.add("One too many")

        assertEquals(EditTopicsProblem.TooManyOwnTopics, viewModel.state.value.problem)
        assertEquals(mine.size + MAX_CUSTOM_TOPICS, viewModel.state.value.selectedCount)
    }

    private fun openSheet(): EditTopicsViewModel = EditTopicsViewModel(repository).also { it.onEvent(EditTopicsEvent.Opened) }

    private fun EditTopicsViewModel.add(name: String) {
        onEvent(EditTopicsEvent.QueryChanged(name))
        onEvent(EditTopicsEvent.AddClicked)
    }
}
