package ke.kotlinke.android254.feature.talks.impl.submit

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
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

class SubmitTalkViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a resumed draft fills the form`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            val state = viewModel.state.value
            assertFalse(state.loading)
            assertEquals("Previews that earn their place", state.title)
            assertEquals(TalkFormat.FullSession, state.format)
            assertEquals(listOf(""), state.takeaways)
            assertTrue(state.isFirstTimeSpeaker)
            assertEquals(Fixtures.talkSubmissions.first().topics, state.selectedTopics)
        }

    @Test
    fun `a failed start shows the error state, and retry starts the draft again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), conditions = conditions)
            assertTrue(viewModel.state.value.error)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(SubmitTalkEvent.Retry)

            assertFalse(viewModel.state.value.error)
            assertEquals("Previews that earn their place", viewModel.state.value.title)
        }

    @Test
    fun `continue with a blank title shows the title error and stays on the first step`() =
        runTest {
            val viewModel = viewModel(draft = blankDraft())

            viewModel.onEvent(SubmitTalkEvent.Continue)

            assertEquals(setOf(TalkField.Title), viewModel.state.value.fieldErrors)
            assertEquals(SubmitTalkStep.Pitch, viewModel.state.value.currentStep)
        }

    @Test
    fun `save draft sends the draft saved toast and tracks the save`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), analytics = analytics)

            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved), viewModel.effects.flow.first())
            assertEquals(listOf(Tracked("talk_draft_saved", emptyMap())), analytics.events)
        }

    @Test
    fun `every successful save sends the draft saved toast, even with no edit in between`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.SaveDraft)
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            val toasts =
                viewModel.effects.flow
                    .take(2)
                    .toList()
            assertEquals(
                listOf(SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved), SubmitTalkEffect.ShowToast(SubmitTalkMessage.DraftSaved)),
                toasts,
            )
        }

    @Test
    fun `switching to a panel changes the steps`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.FormatSelected(TalkFormat.Panel))
            assertEquals(
                listOf(SubmitTalkStep.Pitch, SubmitTalkStep.PanelSpeakers, SubmitTalkStep.Content, SubmitTalkStep.Materials),
                viewModel.state.value.steps,
            )

            viewModel.onEvent(SubmitTalkEvent.FormatSelected(TalkFormat.Workshop))
            assertEquals(
                listOf(SubmitTalkStep.Pitch, SubmitTalkStep.Content, SubmitTalkStep.Experience, SubmitTalkStep.Materials),
                viewModel.state.value.steps,
            )
        }

    @Test
    fun `a failed save keeps the edits and shows a toast`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(SubmitTalkEvent.TitleChanged("A new title"))
            viewModel.onEvent(SubmitTalkEvent.SaveDraft)

            assertEquals("A new title", viewModel.state.value.title)
            assertEquals(SubmitTalkEffect.ShowToast(SubmitTalkMessage.SaveFailed), viewModel.effects.flow.first())
        }

    @Test
    fun `submit on the last step submits the talk and tracks the format`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first(), analytics = analytics)
            completeContentAndExperience(viewModel)

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertTrue(viewModel.state.value.submitted)
            assertEquals(Tracked("talk_submitted", mapOf("format" to "FullSession")), analytics.events.last())
        }

    @Test
    fun `submit that the repository rejects for topics jumps to the content step`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)
            viewModel.onEvent(
                SubmitTalkEvent.TopicToggled(
                    viewModel.state.value.selectedTopics
                        .first(),
                ),
            )

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(SubmitTalkStep.Content, viewModel.state.value.currentStep)
            assertEquals(setOf(TalkField.Topics), viewModel.state.value.fieldErrors)
            assertFalse(viewModel.state.value.submitted)
        }

    @Test
    fun `a material link that is not http or https blocks submit`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())
            completeContentAndExperience(viewModel)
            viewModel.onEvent(SubmitTalkEvent.MaterialAdded)
            viewModel.onEvent(SubmitTalkEvent.MaterialChanged(0, "ftp://slides.example"))

            viewModel.onEvent(SubmitTalkEvent.Submit)

            assertEquals(setOf(0), viewModel.state.value.linkErrors)
            assertFalse(viewModel.state.value.submitted)
        }

    @Test
    fun `back on the first step leaves the flow`() =
        runTest {
            val viewModel = viewModel(draft = Fixtures.talkSubmissions.first())

            viewModel.onEvent(SubmitTalkEvent.Back)

            assertEquals(SubmitTalkEffect.Close, viewModel.effects.flow.first())
        }

    /** Fills the Pitch, Content and Experience steps of [Fixtures.talkSubmissions] first draft and leaves the viewer on Materials. */
    private fun completeContentAndExperience(viewModel: SubmitTalkViewModel) {
        viewModel.onEvent(SubmitTalkEvent.Continue)
        viewModel.onEvent(SubmitTalkEvent.TakeawayChanged(0, "One thing to take home"))
        viewModel.onEvent(SubmitTalkEvent.LevelSelected(TalkLevel.Beginner))
        viewModel.onEvent(SubmitTalkEvent.Continue)
        viewModel.onEvent(SubmitTalkEvent.Continue)
    }

    private fun blankDraft(): TalkSubmission =
        Fixtures.talkSubmissions.first().copy(
            title = "",
            abstract = "",
            outline = "",
            level = null,
            topics = emptyList(),
        )

    private fun viewModel(
        draft: TalkSubmission,
        conditions: FakeConditions = FakeConditions(),
        analytics: Analytics = RecordingAnalytics(),
    ): SubmitTalkViewModel {
        val session = FakeSession()
        return SubmitTalkViewModel(
            talks = FakeTalkSubmissionRepository(session, submissions = listOf(draft), conditions = conditions),
            topics = FakeTopicRepository(session),
            analytics = analytics,
        )
    }
}

/** One recorded [Analytics.track] call. */
private data class Tracked(
    val event: String,
    val properties: Map<String, Any>,
)

/** An [Analytics] that keeps each tracked event, so tests can assert on what the flow reported. */
private class RecordingAnalytics : Analytics {
    val events = mutableListOf<Tracked>()

    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) {
        events += Tracked(event, properties)
    }

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) = Unit
}
