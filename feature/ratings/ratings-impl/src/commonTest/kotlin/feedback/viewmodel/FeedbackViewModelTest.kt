package ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel

import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRatingRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedbackViewModelTest {
    private val talk = Fixtures.meetupSessions.first { it.format != SessionFormat.Break }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the meetup shows its average, bars and talks without screening`() =
        runTest {
            val state = viewModel().state.value
            val results = assertNotNull(state.results)

            assertEquals(FeedbackPhase.Ready, state.phase)
            assertEquals("4.6", results.average)
            assertEquals(58, results.ratingCount)
            assertEquals(131, results.attendedCount)
            assertEquals(12, results.firstMeetupCount)
            assertEquals(listOf(40, 13, 4, 1), results.bars.map { it.people })
            assertFalse(results.screening)
            assertEquals(Fixtures.meetup.title, state.header?.title)
            assertEquals(Fixtures.meetupSessions.count { it.format != SessionFormat.Break }, state.talks.size)
        }

    @Test
    fun `a talk opens its own feedback`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(FeedbackEvent.TalkClicked(talk.id.value))

            assertEquals(FeedbackEffect.Navigate(FeedbackKey(Fixtures.meetup.id.value, talk.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `an organiser can show and hide a comment on a talk`() =
        runTest {
            val viewModel = viewModel(sessionId = talk.id)
            assertEquals(
                talk.title,
                viewModel.state.value.header
                    ?.title,
            )
            assertTrue(assertNotNull(viewModel.state.value.results).screening)

            viewModel.onEvent(FeedbackEvent.CommentScreened("comment-talk-2", show = true))
            assertEquals(CommentStatusDomain.Approved, viewModel.statusOf("comment-talk-2"))

            viewModel.onEvent(FeedbackEvent.CommentScreened("comment-talk-2", show = false))
            assertEquals(CommentStatusDomain.Hidden, viewModel.statusOf("comment-talk-2"))
            assertNull(viewModel.state.value.savingCommentId)
        }

    @Test
    fun `a failed screening leaves the comment as it was`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(FakeRatingRepository(conditions = conditions), talk.id)

            conditions.set(FakeConditionsState(offline = true))
            viewModel.onEvent(FeedbackEvent.CommentScreened("comment-talk-2", show = true))

            assertEquals(FeedbackEffect.ScreeningFailed(offline = true), viewModel.effects.flow.first())
            assertEquals(CommentStatusDomain.Pending, viewModel.statusOf("comment-talk-2"))
            assertNull(viewModel.state.value.savingCommentId)
        }

    @Test
    fun `a comment that was rewritten meanwhile loads the feedback again`() =
        runTest {
            val viewModel = viewModel(sessionId = talk.id)

            viewModel.onEvent(FeedbackEvent.CommentScreened("comment-gone", show = true))

            assertEquals(FeedbackEffect.CommentChanged, viewModel.effects.flow.first())
            assertEquals(FeedbackPhase.Ready, viewModel.state.value.phase)
        }

    @Test
    fun `too few ratings show nothing about them`() =
        runTest {
            val state = viewModel(FakeRatingRepository(meetupFeedback = FeedbackDomain.NotEnoughRatings)).state.value

            assertEquals(FeedbackPhase.NotEnough, state.phase)
            assertNull(state.results)
        }

    @Test
    fun `feedback loads on retry after a failure`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeRatingRepository(conditions = conditions))
            assertEquals(FeedbackPhase.Failed, viewModel.state.value.phase)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(FeedbackEvent.RetryClicked)

            assertEquals(FeedbackPhase.Ready, viewModel.state.value.phase)
        }

    private fun FeedbackViewModel.statusOf(commentId: String): CommentStatusDomain? =
        state.value.results
            ?.comments
            ?.first { it.id == commentId }
            ?.status

    private fun viewModel(
        ratings: FakeRatingRepository = FakeRatingRepository(),
        sessionId: SessionId? = null,
    ) = FeedbackViewModel(Fixtures.meetup.id, sessionId, ratings, FakeEventRepository())
}
