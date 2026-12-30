package ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAgendaRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.feature.organise.api.MeetupAgendaKey
import ke.kotlinke.android254.feature.organise.api.MeetupFormKey
import ke.kotlinke.android254.feature.organise.api.MeetupUpdatesKey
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ManageMeetupViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a draft can be edited, published and removed but not cancelled or announced`() =
        runTest {
            val meetup = assertNotNull(opened(OrganiserFixtures.draft.id).state.value.meetup)

            assertEquals(EventStageDomain.Draft, meetup.stage)
            assertTrue(meetup.canEdit)
            assertTrue(meetup.canRemove)
            assertFalse(meetup.canCancel)
            assertNull(meetup.announcement)
        }

    @Test
    fun `a meetup people are going to can be cancelled but not removed`() =
        runTest {
            val meetup = assertNotNull(opened(OrganiserFixtures.upcoming.id).state.value.meetup)

            assertTrue(meetup.canCancel)
            assertFalse(meetup.canRemove)
            assertEquals(true, meetup.announcement?.canSend)
        }

    @Test
    fun `a past meetup can only be copied`() =
        runTest {
            val meetup = assertNotNull(opened(OrganiserFixtures.past.id).state.value.meetup)

            assertFalse(meetup.canEdit)
            assertFalse(meetup.canCancel)
            assertNull(meetup.announcement)
        }

    @Test
    fun `the feedback on a past meetup opens on its own page`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.past.id)

            viewModel.onEvent(ManageMeetupEvent.FeedbackClicked)

            assertEquals(ManageMeetupEffect.Navigate(FeedbackKey(OrganiserFixtures.past.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `a meetup's updates open on their own page`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.past.id)

            viewModel.onEvent(ManageMeetupEvent.UpdatesClicked)

            assertEquals(ManageMeetupEffect.Navigate(MeetupUpdatesKey(OrganiserFixtures.past.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `a meetup's agenda opens on its own page`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.draft.id)

            viewModel.onEvent(ManageMeetupEvent.AgendaClicked)

            assertEquals(ManageMeetupEffect.Navigate(MeetupAgendaKey(OrganiserFixtures.draft.id.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `the agenda shows on the meetup in order`() =
        runTest {
            val sessions = agendaOf(OrganiserFixtures.upcoming.id)

            val state = opened(OrganiserFixtures.upcoming.id, agenda = FakeAgendaRepository(sessions)).state.value

            assertEquals(sessions.sortedBy { it.startsAt }.map { it.title }, state.agenda?.map { it.title })
            assertFalse(state.agendaFailed)
        }

    @Test
    fun `an agenda that cannot be loaded leaves the rest of the meetup`() =
        runTest {
            val offline = FakeConditions(FakeConditionsState(offline = true))

            val state = opened(OrganiserFixtures.upcoming.id, agenda = FakeAgendaRepository(conditions = offline)).state.value

            assertTrue(state.agendaFailed)
            assertNotNull(state.meetup)
            assertFalse(state.failed)
        }

    @Test
    fun `the main button is the meetup's next step`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.draft.id)
            assertEquals(
                MeetupAction.Publish,
                viewModel.state.value.meetup
                    ?.nextAction,
            )

            viewModel.confirm(MeetupAction.Publish)
            assertEquals(
                MeetupAction.Announce,
                viewModel.state.value.meetup
                    ?.nextAction,
            )

            viewModel.confirm(MeetupAction.Announce)
            assertNull(
                viewModel.state.value.meetup
                    ?.nextAction,
            )
        }

    @Test
    fun `updates can be written once a meetup is published and until it ends`() =
        runTest {
            val stages =
                listOf(OrganiserFixtures.draft, OrganiserFixtures.upcoming, OrganiserFixtures.past).map {
                    opened(it.id)
                        .state.value.meetup
                        ?.canWriteUpdate
                }

            assertEquals(listOf<Boolean?>(false, true, false), stages)
        }

    @Test
    fun `nothing happens until an action is confirmed`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.draft.id)

            viewModel.onEvent(ManageMeetupEvent.ActionClicked(MeetupAction.Publish))
            assertEquals(MeetupAction.Publish, viewModel.state.value.confirming)
            viewModel.onEvent(ManageMeetupEvent.ActionDismissed)

            assertNull(viewModel.state.value.confirming)
            assertEquals(
                EventStageDomain.Draft,
                viewModel.state.value.meetup
                    ?.stage,
            )
        }

    @Test
    fun `publishing makes the meetup upcoming`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.draft.id)

            viewModel.confirm(MeetupAction.Publish)

            assertEquals(ManageMeetupEffect.Published, viewModel.effects.flow.first())
            assertEquals(
                EventStageDomain.Upcoming,
                viewModel.state.value.meetup
                    ?.stage,
            )
            assertNull(viewModel.state.value.running)
        }

    @Test
    fun `an announcement is sent once`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.upcoming.id)

            viewModel.confirm(MeetupAction.Announce)

            assertIs<ManageMeetupEffect.Announced>(viewModel.effects.flow.first())
            val announcement =
                assertNotNull(
                    viewModel.state.value.meetup
                        ?.announcement,
                )
            assertTrue(announcement.sent)
            assertFalse(announcement.canSend)
        }

    @Test
    fun `cancelling keeps the meetup and marks it cancelled`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.upcoming.id)

            viewModel.confirm(MeetupAction.Cancel)

            assertEquals(ManageMeetupEffect.Cancelled, viewModel.effects.flow.first())
            assertEquals(
                EventStageDomain.Cancelled,
                viewModel.state.value.meetup
                    ?.stage,
            )
        }

    @Test
    fun `removing a draft takes it off the list`() =
        runTest {
            val repository = FakeManagedEventRepository()
            val viewModel = opened(OrganiserFixtures.draft.id, repository)

            viewModel.confirm(MeetupAction.Remove)

            assertEquals(ManageMeetupEffect.Removed, viewModel.effects.flow.first())
            assertFalse(repository.current.any { it.id == OrganiserFixtures.draft.id })
        }

    @Test
    fun `a failed action says so and leaves the meetup as it was`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = opened(OrganiserFixtures.draft.id, FakeManagedEventRepository(conditions = conditions))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.confirm(MeetupAction.Publish)

            assertEquals(ManageMeetupEffect.ActionFailed(offline = true), viewModel.effects.flow.first())
            assertEquals(
                EventStageDomain.Draft,
                viewModel.state.value.meetup
                    ?.stage,
            )
            assertNull(viewModel.state.value.running)
        }

    @Test
    fun `an action that fails on the backend is not blamed on the connection`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = opened(OrganiserFixtures.draft.id, FakeManagedEventRepository(conditions = conditions))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))

            viewModel.confirm(MeetupAction.Publish)

            assertEquals(ManageMeetupEffect.ActionFailed(offline = false), viewModel.effects.flow.first())
        }

    @Test
    fun `copy opens the form with this meetup's answers`() =
        runTest {
            val viewModel = opened(OrganiserFixtures.past.id)

            viewModel.onEvent(ManageMeetupEvent.CopyClicked)

            assertEquals(
                ManageMeetupEffect.Navigate(MeetupFormKey(copiedFromEventId = OrganiserFixtures.past.id.value)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `a meetup that cannot be loaded offers a retry`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = opened(OrganiserFixtures.draft.id, FakeManagedEventRepository(conditions = conditions))
            assertTrue(viewModel.state.value.failed)
            assertTrue(viewModel.state.value.offline)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(ManageMeetupEvent.RetryClicked)

            assertEquals(
                OrganiserFixtures.draft.title,
                viewModel.state.value.meetup
                    ?.title,
            )
        }

    private fun agendaOf(id: EventId): List<Session> = Fixtures.meetupSessions.map { it.copy(eventId = id) }

    private fun ManageMeetupViewModel.confirm(action: MeetupAction) {
        onEvent(ManageMeetupEvent.ActionClicked(action))
        onEvent(ManageMeetupEvent.ActionConfirmed)
    }

    private fun opened(
        id: EventId,
        repository: FakeManagedEventRepository = FakeManagedEventRepository(),
        agenda: AgendaRepository = FakeAgendaRepository(),
    ): ManageMeetupViewModel =
        ManageMeetupViewModel(
            eventId = id,
            repository = repository,
            agenda = agenda,
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.parse("2027-01-10T09:00:00Z")
                },
        ).apply { onEvent(ManageMeetupEvent.Opened) }
}
