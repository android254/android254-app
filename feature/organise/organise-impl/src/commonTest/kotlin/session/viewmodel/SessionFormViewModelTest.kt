package ke.kotlinke.android254.feature.organise.impl.session.viewmodel

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class SessionFormViewModelTest {
    private val eventId = OrganiserFixtures.upcoming.id
    private val panel = Fixtures.testingPanel
    private val conditions = FakeConditions()
    private val agenda = FakeAgendaRepository(conditions = conditions)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a new session starts where the last one ends`() =
        runTest {
            val form = form().state.value.form

            assertEquals(LocalTime(11, 15), form.startsAt)
            assertEquals(LocalTime(11, 45), form.endsAt)
            assertEquals("Hall A", form.room)
        }

    @Test
    fun `the first session starts with the meetup`() =
        runTest {
            val form = form(id = OrganiserFixtures.draft.id).state.value.form

            assertEquals(LocalTime(9, 0), form.startsAt)
            assertEquals(LocalTime(9, 30), form.endsAt)
        }

    @Test
    fun `a new session is added`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")
            viewModel.onEvent(SessionFormEvent.FormatClicked(SessionFormat.Lightning))
            viewModel.speaker(SessionSpeaker("Jane Doe", SessionSpeakerDomain.Named("Jane Doe")))

            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionFormEffect.Saved(isNew = true), viewModel.effects.flow.first())
            val added = sessions().last()
            assertEquals("Closing words", added.title)
            assertEquals(SessionFormat.Lightning, added.format)
            assertEquals(Instant.parse("2027-01-23T08:15:00Z"), added.startsAt)
            assertEquals(listOf("Jane Doe"), added.speakers.map { it.name })
        }

    @Test
    fun `an edited session keeps its speakers`() =
        runTest {
            val viewModel = form(panel.id)
            viewModel.title("Testing shared code")

            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionFormEffect.Saved(isNew = false), viewModel.effects.flow.first())
            val saved = sessions().first { it.id == panel.id }
            assertEquals("Testing shared code", saved.title)
            assertEquals(panel.speakers, saved.speakers)
            assertEquals(panel.startsAt, saved.startsAt)
        }

    @Test
    fun `a clash names the other session`() =
        runTest {
            val viewModel = form(panel.id)

            viewModel.time(SessionPicker.Start, LocalTime(9, 30))
            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(
                SessionProblem.Overlap(Fixtures.openingTalk.title, "9:15 AM", "9:45 AM"),
                viewModel.state.value.problems[SessionField.Start],
            )
            assertEquals(SessionFormEffect.CheckAnswers, viewModel.effects.flow.first())
            assertEquals(panel, sessions().first { it.id == panel.id })
        }

    @Test
    fun `a session stays inside the meetup`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")

            viewModel.time(SessionPicker.End, LocalTime(12, 30))
            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(mapOf<SessionField, SessionProblem>(SessionField.End to SessionProblem.OutsideMeetup), viewModel.state.value.problems)
        }

    @Test
    fun `it can't end before it starts`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")

            viewModel.time(SessionPicker.End, LocalTime(11, 0))
            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionProblem.EndBeforeStart, viewModel.state.value.problems[SessionField.End])
        }

    @Test
    fun `it lasts at least 5 minutes`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")

            viewModel.time(SessionPicker.Start, LocalTime(11, 30))
            viewModel.time(SessionPicker.End, LocalTime(11, 34))
            viewModel.onEvent(SessionFormEvent.SaveClicked)
            assertEquals(SessionProblem.TooShort, viewModel.state.value.problems[SessionField.End])

            viewModel.time(SessionPicker.End, LocalTime(11, 35))
            assertEquals(null, viewModel.state.value.problems[SessionField.End])
        }

    @Test
    fun `it needs a title`() =
        runTest {
            val viewModel = form()

            viewModel.title("  a ")
            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionProblem.TitleShort, viewModel.state.value.problems[SessionField.Title])
        }

    @Test
    fun `a clash only the server knows about is shown on the start time`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")
            conditions.set(FakeConditionsState(writeFailure = DomainError.Validation("overlap", "Something is on")))

            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionProblem.OverlapOther, viewModel.state.value.problems[SessionField.Start])
            assertEquals(SessionFormEffect.CheckAnswers, viewModel.effects.flow.first())
        }

    @Test
    fun `a failed save keeps the answers and can be tried again`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")
            conditions.set(FakeConditionsState(offline = true))

            viewModel.onEvent(SessionFormEvent.SaveClicked)

            assertEquals(SessionFormEffect.SaveFailed(offline = true), viewModel.effects.flow.first())
            assertEquals("Closing words", viewModel.state.value.form.title)
            assertTrue(viewModel.state.value.canSave)
        }

    @Test
    fun `the same speaker isn't added twice`() =
        runTest {
            val viewModel = form()
            val brian = SessionSpeaker("Brian Otieno", SessionSpeakerDomain.FromMember(Fixtures.brian.id))

            viewModel.speaker(brian)
            viewModel.speaker(brian)

            assertEquals(listOf(brian), viewModel.state.value.form.speakers)
            assertFalse(viewModel.state.value.addingSpeaker)
        }

    @Test
    fun `members are found by name`() =
        runTest {
            val viewModel = form()

            viewModel.onEvent(SessionFormEvent.SpeakerQueryChanged("Brian"))

            assertEquals(listOf("Brian Otieno"), viewModel.speakerResults.asSnapshot().map { it.displayName })
        }

    @Test
    fun `leaving with changes asks first`() =
        runTest {
            val viewModel = form()
            viewModel.title("Closing words")

            viewModel.onEvent(SessionFormEvent.BackClicked)
            assertTrue(viewModel.state.value.confirmDiscard)
            viewModel.onEvent(SessionFormEvent.DiscardConfirmed)

            assertEquals(SessionFormEffect.Close, viewModel.effects.flow.first())
        }

    @Test
    fun `a session that was removed can't be opened`() =
        runTest {
            assertTrue(form(SessionId("gone")).state.value.failed)
        }

    private fun form(
        sessionId: SessionId? = null,
        id: EventId = eventId,
    ): SessionFormViewModel =
        SessionFormViewModel(
            eventId = id,
            sessionId = sessionId,
            agenda = agenda,
            meetups = FakeManagedEventRepository(conditions = conditions),
            members = FakeMemberRepository(FakeSession(), conditions = conditions),
        )

    private fun sessions(): List<Session> = agenda.sessionsOf(eventId)

    private fun SessionFormViewModel.title(text: String) = onEvent(SessionFormEvent.TextChanged(SessionField.Title, text))

    private fun SessionFormViewModel.speaker(speaker: SessionSpeaker) {
        onEvent(SessionFormEvent.SpeakerSheetOpened)
        onEvent(SessionFormEvent.SpeakerPicked(speaker))
    }

    private fun SessionFormViewModel.time(
        picker: SessionPicker,
        time: LocalTime,
    ) {
        onEvent(SessionFormEvent.PickerOpened(picker))
        onEvent(SessionFormEvent.TimePicked(time))
    }
}
