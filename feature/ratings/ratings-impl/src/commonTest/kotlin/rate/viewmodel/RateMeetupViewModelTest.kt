package ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel

import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkRatingDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeRatingRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.RatingFixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RateMeetupViewModelTest {
    private val firstTalk = RatingFixtures.unrated.talks.first()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the form lists every talk with nothing chosen and nothing to send`() =
        runTest {
            val state = viewModel().state.value

            assertEquals(RateMeetupPhase.Form, state.phase)
            assertEquals(RatingFixtures.unrated.talks.map { it.title }, state.talks.map { it.title })
            assertEquals(0, state.ratingCount)
            assertNull(state.meetup.firstMeetup)
            assertFalse(state.canSend)
        }

    @Test
    fun `sending saves the faces and trimmed comments, then thanks the rated speakers`() =
        runTest {
            val ratings = FakeRatingRepository()
            val viewModel = viewModel(ratings)

            viewModel.onEvent(RateMeetupEvent.TalkRated(firstTalk.sessionId.value, 5))
            viewModel.onEvent(RateMeetupEvent.TalkCommentChanged(firstTalk.sessionId.value, " Clear demo. "))
            viewModel.onEvent(RateMeetupEvent.MeetupRated(4))
            viewModel.onEvent(RateMeetupEvent.CommentChanged("   "))
            viewModel.onEvent(RateMeetupEvent.FirstMeetupAnswered(true))
            assertEquals(2, viewModel.state.value.ratingCount)
            assertTrue(viewModel.state.value.canSend)
            viewModel.onEvent(RateMeetupEvent.SendClicked)

            assertEquals(RateMeetupPhase.Thanks, viewModel.state.value.phase)
            assertEquals(firstTalk.speakerNames, viewModel.state.value.thankedSpeakers)
            assertEquals(MeetupRatingDomain(stars = 4, comment = null, firstMeetup = true), ratings.ratings.rating)
            assertEquals(
                TalkRatingDomain(stars = 5, comment = "Clear demo."),
                ratings.ratings.talks
                    .first()
                    .rating,
            )
        }

    @Test
    fun `a rating can be taken back before sending`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(RateMeetupEvent.TalkRated(firstTalk.sessionId.value, 3))
            viewModel.onEvent(RateMeetupEvent.TalkRated(firstTalk.sessionId.value, null))
            viewModel.onEvent(RateMeetupEvent.FirstMeetupAnswered(false))
            viewModel.onEvent(RateMeetupEvent.FirstMeetupAnswered(false))

            assertEquals(0, viewModel.state.value.ratingCount)
            assertNull(viewModel.state.value.meetup.firstMeetup)
            assertFalse(viewModel.state.value.canSend)
        }

    @Test
    fun `a failed send keeps the ratings on the form`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(FakeRatingRepository(conditions = conditions))
            viewModel.onEvent(RateMeetupEvent.MeetupRated(5))

            conditions.set(FakeConditionsState(offline = true))
            viewModel.onEvent(RateMeetupEvent.SendClicked)

            assertEquals(RateMeetupEffect.SendFailed(offline = true), viewModel.effects.flow.first())
            assertEquals(RateMeetupPhase.Form, viewModel.state.value.phase)
            assertEquals(5, viewModel.state.value.meetup.stars)
            assertTrue(viewModel.state.value.canSend)
        }

    @Test
    fun `rating that closed while the form was open shows it is closed`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(FakeRatingRepository(conditions = conditions))
            viewModel.onEvent(RateMeetupEvent.MeetupRated(5))

            conditions.set(FakeConditionsState(writeFailure = DomainError.Conflict("closed")))
            viewModel.onEvent(RateMeetupEvent.SendClicked)

            assertEquals(RateMeetupPhase.Closed, viewModel.state.value.phase)
        }

    @Test
    fun `a meetup that can't be rated shows it is closed`() =
        runTest {
            val viewModel = viewModel(FakeRatingRepository(ratings = RatingFixtures.unrated.copy(canRate = false)))

            assertEquals(RateMeetupPhase.Closed, viewModel.state.value.phase)
        }

    @Test
    fun `skipping remembers the meetup and says when rating closes`() =
        runTest {
            val ratings = FakeRatingRepository()
            val viewModel = viewModel(ratings)

            viewModel.onEvent(RateMeetupEvent.SkipClicked)

            assertEquals(RateMeetupEffect.Skipped(DayOfWeek.FRIDAY), viewModel.effects.flow.first())
            assertEquals(RatingFixtures.unrated.eventId, ratings.skippedMeetup().getOrNull())
        }

    @Test
    fun `the form loads on retry after a failure`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeRatingRepository(conditions = conditions))
            assertEquals(RateMeetupPhase.Failed, viewModel.state.value.phase)
            assertTrue(viewModel.state.value.offline)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(RateMeetupEvent.RetryClicked)

            assertEquals(RateMeetupPhase.Form, viewModel.state.value.phase)
            assertEquals(Fixtures.me.firstName, viewModel.state.value.firstName)
        }

    private fun viewModel(ratings: FakeRatingRepository = FakeRatingRepository()) = RateMeetupViewModel(RatingFixtures.unrated.eventId, ratings, FakeMemberRepository(FakeSession()))
}
