package ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel

import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics.Call
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOnboardingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingStepsViewModelTest {
    private val session = FakeSession()
    private val conditions = FakeConditions()
    private val onboarding = FakeOnboardingRepository(conditions = conditions)
    private val analytics = RecordingAnalytics()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun chapterRepository(hasHomeChapter: Boolean = true) =
        when (hasHomeChapter) {
            true -> FakeChapterRepository(session, chapters = Fixtures.severalChapters, conditions = conditions)
            false -> FakeChapterRepository(session, chapters = Fixtures.severalChapters, homeChapterId = null, conditions = conditions)
        }

    private fun viewModel(
        chapters: FakeChapterRepository = chapterRepository(),
        topics: FakeTopicRepository = FakeTopicRepository(session, conditions = conditions),
    ) = OnboardingStepsViewModel(chapters, FakeMemberRepository(session, conditions = conditions), topics, onboarding, analytics)

    private fun tracked(event: String) =
        analytics.calls
            .filterIsInstance<Call.Track>()
            .filter { it.event == event }
            .map { it.properties }

    @Test
    fun `each step shown is tracked as viewed, and skipping tracks the step skipped`() {
        val viewModel = viewModel()

        viewModel.onEvent(OnboardingStepsEvent.Skip)

        assertEquals(
            listOf(
                Call.Track("onboarding_viewed", mapOf("variant" to "B", "step" to "chapter")),
                Call.Track("onboarding_skipped", mapOf("variant" to "B", "step" to "chapter")),
                Call.Track("onboarding_viewed", mapOf("variant" to "B", "step" to "stack")),
            ),
            analytics.calls,
        )
    }

    @Test
    fun `selecting a topic is tracked, unselecting it is not`() {
        val viewModel = onStackStep()

        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.compose.id))
        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.compose.id))

        assertEquals(listOf(mapOf("variant" to "B", "topic" to Fixtures.compose.id.value)), tracked("interest_selected"))
    }

    @Test
    fun `finishing onboarding is tracked with the topic count`() {
        val viewModel = withTopicsSaved()

        viewModel.onEvent(OnboardingStepsEvent.GoHome)

        assertEquals(listOf(mapOf("variant" to "B", "topics" to 2, "signed_in" to true)), tracked("onboarding_completed"))
    }

    @Test
    fun `a failed finish is not tracked as completed`() {
        val viewModel = withTopicsSaved()
        conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

        viewModel.onEvent(OnboardingStepsEvent.GoHome)

        assertEquals(emptyList(), tracked("onboarding_completed"))
    }

    private fun topicRepository(myTopicIds: List<TopicId> = emptyList()) = FakeTopicRepository(session, myTopicIds = myTopicIds, conditions = conditions)

    private fun onStep(
        step: OnboardingStep,
        topics: FakeTopicRepository = topicRepository(),
    ): OnboardingStepsViewModel {
        val viewModel = viewModel(topics = topics)
        repeat(step.ordinal) { viewModel.onEvent(OnboardingStepsEvent.Skip) }
        return viewModel
    }

    private fun onStackStep(myTopicIds: List<TopicId> = emptyList()) = onStep(OnboardingStep.Stack, topicRepository(myTopicIds))

    @Test
    fun `the architecture step offers only architecture topics and needs one picked`() {
        val viewModel = onStep(OnboardingStep.Architecture, topicRepository(listOf(Fixtures.compose.id)))

        assertEquals(
            Fixtures.topics.filter { it.category == TopicCategoryDomain.Architecture }.toSet(),
            viewModel.state.value
                .topicsIn(TopicCategoryDomain.Architecture)
                .toSet(),
        )
        assertFalse(viewModel.state.value.canContinue)

        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.testing.id))
        viewModel.onEvent(OnboardingStepsEvent.Continue)

        assertEquals(OnboardingStep.Emerging, viewModel.state.value.step)
        assertTrue(viewModel.state.value.isLastStep)
    }

    @Test
    fun `enter community saves the picks from every step at once`() =
        runTest {
            val topics = topicRepository(listOf(Fixtures.compose.id))
            val viewModel = onStep(OnboardingStep.Emerging, topics)

            viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.testing.id))
            viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.aiOnDevice.id))
            viewModel.onEvent(OnboardingStepsEvent.Continue)

            assertEquals(
                setOf(Fixtures.compose, Fixtures.testing, Fixtures.aiOnDevice),
                topics.observeMyTopics().first().toSet(),
            )
            assertTrue(viewModel.state.value.topicsSaved)
        }

    @Test
    fun `skipping the last step still saves the earlier picks`() =
        runTest {
            val topics = topicRepository()
            val viewModel = onStep(OnboardingStep.Architecture, topics)

            viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.testing.id))
            viewModel.onEvent(OnboardingStepsEvent.Continue)
            viewModel.onEvent(OnboardingStepsEvent.Skip)

            assertEquals(listOf(Fixtures.testing), topics.observeMyTopics().first())
            assertTrue(viewModel.state.value.topicsSaved)
        }

    private fun withTopicsSaved(): OnboardingStepsViewModel {
        val viewModel = onStep(OnboardingStep.Emerging, topicRepository(listOf(Fixtures.compose.id)))
        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.aiOnDevice.id))
        viewModel.onEvent(OnboardingStepsEvent.Continue)
        return viewModel
    }

    @Test
    fun `go to home after saving the topics finishes onboarding`() =
        runTest {
            val viewModel = withTopicsSaved()
            assertEquals(2, viewModel.state.value.savedTopicIds.size)

            viewModel.onEvent(OnboardingStepsEvent.GoHome)

            assertTrue(onboarding.onboardingDone.first())
        }

    @Test
    fun `go to home before the topics are saved does not finish onboarding`() =
        runTest {
            val viewModel = onStep(OnboardingStep.Emerging)

            viewModel.onEvent(OnboardingStepsEvent.GoHome)

            assertFalse(onboarding.onboardingDone.first())
        }

    @Test
    fun `a failed finish shows the error and leaves onboarding unfinished`() =
        runTest {
            val viewModel = withTopicsSaved()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(OnboardingStepsEvent.GoHome)

            assertEquals(
                OnboardingStepsEffect.ShowError(OnboardingStepsMessage.CompleteFailed),
                viewModel.effects.flow.first(),
            )
            assertFalse(onboarding.onboardingDone.first())
            assertFalse(viewModel.state.value.saving)
        }

    @Test
    fun `a failed topic save shows the error and stays on the last step`() =
        runTest {
            val viewModel = onStep(OnboardingStep.Emerging, topicRepository())
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.aiOnDevice.id))
            viewModel.onEvent(OnboardingStepsEvent.Continue)

            assertEquals(
                OnboardingStepsEffect.ShowError(OnboardingStepsMessage.TopicsSaveFailed),
                viewModel.effects.flow.first(),
            )
            assertEquals(OnboardingStep.Emerging, viewModel.state.value.step)

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(OnboardingStepsEvent.Continue)
            assertEquals(OnboardingStepsEffect.ShowError(OnboardingStepsMessage.ServerFailed), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.topicsSaved)
            assertFalse(viewModel.state.value.saving)
        }

    @Test
    fun `the stack step offers only the stack topics`() {
        val viewModel = onStackStep()

        assertEquals(
            Fixtures.topics.filter { it.category == TopicCategoryDomain.Stack }.toSet(),
            viewModel.state.value
                .topicsIn(TopicCategoryDomain.Stack)
                .toSet(),
        )
    }

    @Test
    fun `the member's saved topics start selected`() {
        val viewModel = onStackStep(myTopicIds = listOf(Fixtures.compose.id, Fixtures.testing.id))

        assertEquals(setOf(Fixtures.compose.id, Fixtures.testing.id), viewModel.state.value.selectedTopicIds)
        assertEquals(1, viewModel.state.value.selectedCountIn(TopicCategoryDomain.Stack))
    }

    @Test
    fun `with no stack topic selected Continue is disabled and does not move on`() {
        val viewModel = onStackStep(myTopicIds = listOf(Fixtures.testing.id))

        assertFalse(viewModel.state.value.canContinue)
        viewModel.onEvent(OnboardingStepsEvent.Continue)

        assertEquals(OnboardingStep.Stack, viewModel.state.value.step)
    }

    @Test
    fun `picking a stack topic enables Continue, which moves to the architecture step`() {
        val viewModel = onStackStep()

        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.kotlin.id))
        assertTrue(viewModel.state.value.canContinue)
        viewModel.onEvent(OnboardingStepsEvent.Continue)

        assertEquals(OnboardingStep.Architecture, viewModel.state.value.step)
        assertEquals(setOf(Fixtures.kotlin.id), viewModel.state.value.selectedTopicIds)
    }

    @Test
    fun `toggling a selected topic again deselects it`() {
        val viewModel = onStackStep(myTopicIds = listOf(Fixtures.compose.id))

        viewModel.onEvent(OnboardingStepsEvent.TopicToggled(Fixtures.compose.id))

        assertEquals(emptySet(), viewModel.state.value.selectedTopicIds)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun `the chapter step lists city chapters by size and the online chapter last`() {
        val viewModel = viewModel()

        assertEquals(
            listOf(Fixtures.nairobi, Fixtures.kampala, Fixtures.mombasa, Fixtures.kisumu, Fixtures.online),
            viewModel.state.value.chapters,
        )
    }

    @Test
    fun `the title greets the member by first name`() {
        val viewModel = viewModel()

        assertEquals(Fixtures.me.displayName.substringBefore(' '), viewModel.state.value.firstName)
    }

    @Test
    fun `the member's home chapter starts selected`() {
        val viewModel = viewModel()

        assertEquals(Fixtures.nairobi.id, viewModel.state.value.selectedChapterId)
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `with no home chapter nothing is selected and Continue is disabled`() {
        val viewModel = viewModel(chapterRepository(hasHomeChapter = false))

        assertNull(viewModel.state.value.selectedChapterId)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun `continue saves the selected chapter as home and moves to the stack step`() =
        runTest {
            val chapters = chapterRepository()
            val viewModel = viewModel(chapters)

            viewModel.onEvent(OnboardingStepsEvent.ChapterSelected(Fixtures.mombasa.id))
            viewModel.onEvent(OnboardingStepsEvent.Continue)

            assertEquals(OnboardingStep.Stack, viewModel.state.value.step)
            assertEquals(2, viewModel.state.value.stepNumber)
            assertEquals(DomainResult.Success(Fixtures.mombasa), chapters.observeHomeChapter().first())
        }

    @Test
    fun `a failed save shows the error and stays on the chapter step`() =
        runTest {
            val viewModel = viewModel()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(OnboardingStepsEvent.ChapterSelected(Fixtures.mombasa.id))
            viewModel.onEvent(OnboardingStepsEvent.Continue)

            assertEquals(
                OnboardingStepsEffect.ShowError(OnboardingStepsMessage.ChapterSaveFailed),
                viewModel.effects.flow.first(),
            )

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(OnboardingStepsEvent.Continue)
            assertEquals(OnboardingStepsEffect.ShowError(OnboardingStepsMessage.ServerFailed), viewModel.effects.flow.first())
            assertEquals(OnboardingStep.Chapter, viewModel.state.value.step)
            assertFalse(viewModel.state.value.saving)
        }

    @Test
    fun `skip moves to the stack step without changing the home chapter`() =
        runTest {
            val chapters = chapterRepository()
            val viewModel = viewModel(chapters)

            viewModel.onEvent(OnboardingStepsEvent.ChapterSelected(Fixtures.mombasa.id))
            viewModel.onEvent(OnboardingStepsEvent.Skip)

            assertEquals(OnboardingStep.Stack, viewModel.state.value.step)
            assertEquals(DomainResult.Success(Fixtures.nairobi), chapters.observeHomeChapter().first())
        }

    @Test
    fun `back returns to the previous step and does nothing on the first step`() {
        val viewModel = viewModel()

        viewModel.onEvent(OnboardingStepsEvent.Back)
        assertEquals(OnboardingStep.Chapter, viewModel.state.value.step)
        assertTrue(viewModel.state.value.isFirstStep)

        viewModel.onEvent(OnboardingStepsEvent.Skip)
        viewModel.onEvent(OnboardingStepsEvent.Back)

        assertEquals(OnboardingStep.Chapter, viewModel.state.value.step)
    }

    @Test
    fun `the progress header counts four steps`() {
        val viewModel = viewModel()

        assertEquals(1, viewModel.state.value.stepNumber)
        assertEquals(4, viewModel.state.value.stepCount)
    }
}
