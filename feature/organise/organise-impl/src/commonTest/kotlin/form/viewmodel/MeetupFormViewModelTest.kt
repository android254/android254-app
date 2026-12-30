package ke.kotlinke.android254.feature.organise.impl.form.viewmodel

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventStatusDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fakes.FakeManagedEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOrganiserChoicesRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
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

class MeetupFormViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a new meetup starts in the home chapter with nothing to save`() =
        runTest {
            val state = viewModel().state.value

            assertEquals(MeetupFormMode.New, state.mode)
            assertFalse(state.loading)
            assertEquals(Fixtures.nairobi.id.value, state.form.chapterId)
            assertFalse(state.canSave)
            assertFalse(state.team.any { it.id == Fixtures.me.id.value })
        }

    @Test
    fun `saving with missing answers points at them and saves nothing`() =
        runTest {
            val meetups = FakeManagedEventRepository()
            val viewModel = viewModel(meetups)
            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, "Nairobi meetup"))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            assertEquals(MeetupFormEffect.CheckAnswers, viewModel.effects.flow.first())
            assertEquals(MeetupProblem.DescriptionMissing, viewModel.state.value.problems[MeetupField.Description])
            assertNull(viewModel.state.value.problems[MeetupField.Title])
            assertEquals(OrganiserFixtures.managedEvents, meetups.current)
        }

    @Test
    fun `a new meetup is saved as a draft with its poster, topics and organisers`() =
        runTest {
            val meetups = FakeManagedEventRepository()
            val viewModel = viewModel(meetups)
            viewModel.fill()
            viewModel.onEvent(
                MeetupFormEvent.TopicClicked(
                    OrganiserFixtures.draft.topics
                        .first()
                        .id.value,
                ),
            )
            viewModel.onEvent(MeetupFormEvent.OrganiserClicked(OrganiserFixtures.team[1].id.value))
            viewModel.onEvent(MeetupFormEvent.PosterPicked(byteArrayOf(1, 2, 3)))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            val saved = meetups.current.last()
            assertEquals(MeetupFormEffect.Saved(saved.id.value, isNew = true, posterSaved = true), viewModel.effects.flow.first())
            assertEquals(ManagedEventStatusDomain.Draft, saved.status)
            assertEquals("Nairobi meetup", saved.title)
            assertEquals(OrganiserFixtures.draft.topics, saved.topics)
            assertEquals(listOf(OrganiserFixtures.team[1]), saved.organisers)
            assertNotNull(saved.posterUrl)
        }

    @Test
    fun `a copy keeps every answer except the date`() =
        runTest {
            val source = OrganiserFixtures.upcoming.copy(posterUrl = "https://example.com/poster.jpg")
            val meetups = FakeManagedEventRepository(events = listOf(source))
            val viewModel = viewModel(meetups, copiedFrom = source.id)
            val state = viewModel.state.value

            assertEquals(MeetupFormMode.Copy, state.mode)
            assertNull(state.form.date)
            assertTrue(state.canSave)

            viewModel.onEvent(MeetupFormEvent.DatePicked(LocalDate(2027, 3, 20)))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            val saved = meetups.current.last()
            assertEquals(2, meetups.current.size)
            assertEquals(source.title, saved.title)
            assertEquals(source.topics, saved.topics)
            assertEquals(source.location, saved.location)
            assertEquals(source.posterUrl, saved.posterUrl)
            assertEquals(ManagedEventStatusDomain.Draft, saved.status)
        }

    @Test
    fun `editing changes the same meetup`() =
        runTest {
            val meetups = FakeManagedEventRepository()
            val viewModel = viewModel(meetups, eventId = OrganiserFixtures.draft.id)
            assertFalse(viewModel.state.value.canSave)

            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, "April meetup"))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            assertEquals(MeetupFormEffect.Saved(OrganiserFixtures.draft.id.value, isNew = false, posterSaved = true), viewModel.effects.flow.first())
            assertEquals("April meetup", meetups.current.first { it.id == OrganiserFixtures.draft.id }.title)
            assertEquals(OrganiserFixtures.managedEvents.size, meetups.current.size)
        }

    @Test
    fun `a meetup starts with the venue's Wi-Fi and can have its own`() =
        runTest {
            val meetups = FakeManagedEventRepository()
            val viewModel = viewModel(meetups)
            viewModel.fill()
            val venueWifi = assertNotNull(OrganiserFixtures.venues.first().wifi)
            assertEquals(venueWifi.network, viewModel.state.value.form.wifiNetwork)
            assertEquals(venueWifi.password, viewModel.state.value.form.wifiPassword)

            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiNetwork, "Guest"))
            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiPassword, "today"))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            val saved = assertIs<EventLocation.InPerson>(meetups.current.last().location)
            assertEquals(WifiInfo("Guest", "today"), saved.venue.wifi)
        }

    @Test
    fun `a Wi-Fi name needs a password and a password needs a name`() =
        runTest {
            fun problemsWith(
                network: String,
                password: String,
            ): Map<MeetupField, MeetupProblem> {
                val viewModel = viewModel().apply { fill() }
                viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiNetwork, network))
                viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiPassword, password))
                viewModel.onEvent(MeetupFormEvent.SaveClicked)
                return viewModel.state.value.problems
            }

            assertEquals(mapOf(MeetupField.WifiPassword to MeetupProblem.WifiPasswordMissing), problemsWith("Guest", ""))
            assertEquals(mapOf(MeetupField.WifiNetwork to MeetupProblem.WifiNetworkMissing), problemsWith("", "today"))
            assertEquals(emptyMap(), problemsWith("", ""))
        }

    @Test
    fun `picking the same venue again keeps the Wi-Fi typed for the meetup`() =
        runTest {
            val viewModel = viewModel().apply { fill() }
            val venue = assertNotNull(viewModel.state.value.form.venue)
            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.WifiNetwork, "Guest"))

            viewModel.onEvent(MeetupFormEvent.VenueClicked(venue))
            assertEquals("Guest", viewModel.state.value.form.wifiNetwork)

            viewModel.onEvent(MeetupFormEvent.VenueClicked(MeetupVenue.Another))
            assertEquals("", viewModel.state.value.form.wifiNetwork)
        }

    @Test
    fun `undoing a change leaves nothing to save`() =
        runTest {
            val viewModel = viewModel(eventId = OrganiserFixtures.draft.id)

            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, "April meetup"))
            assertTrue(viewModel.state.value.canSave)

            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, OrganiserFixtures.draft.title))
            assertFalse(viewModel.state.value.canSave)
        }

    @Test
    fun `a failed save keeps the answers and can be tried again`() =
        runTest {
            val conditions = FakeConditions()
            val meetups = FakeManagedEventRepository(conditions = conditions)
            val viewModel = viewModel(meetups)
            viewModel.fill()
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            assertEquals(MeetupFormEffect.SaveFailed(offline = true), viewModel.effects.flow.first())
            assertEquals("Nairobi meetup", viewModel.state.value.form.title)
            assertTrue(viewModel.state.value.canSave)
        }

    @Test
    fun `an answer the backend refuses is marked on its field`() =
        runTest {
            val conditions = FakeConditions()
            val viewModel = viewModel(FakeManagedEventRepository(conditions = conditions), eventId = OrganiserFixtures.upcoming.id)
            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Seats, "1"))
            conditions.set(FakeConditionsState(writeFailure = DomainError.Validation(field = "capacity", reason = "Too few seats")))
            viewModel.onEvent(MeetupFormEvent.SaveClicked)

            assertEquals(MeetupFormEffect.CheckAnswers, viewModel.effects.flow.first())
            assertEquals(mapOf(MeetupField.Seats to MeetupProblem.SeatsTaken), viewModel.state.value.problems)
        }

    @Test
    fun `leaving with changes asks first`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, "Nairobi meetup"))

            viewModel.onEvent(MeetupFormEvent.BackClicked)
            assertTrue(viewModel.state.value.confirmDiscard)

            viewModel.onEvent(MeetupFormEvent.DiscardConfirmed)
            assertEquals(MeetupFormEffect.Close, viewModel.effects.flow.first())
        }

    @Test
    fun `no more than ten topics can be picked`() =
        runTest {
            val viewModel = viewModel()

            repeat(TOPICS_MAX + 1) { viewModel.onEvent(MeetupFormEvent.TopicClicked("topic-$it")) }

            assertEquals(TOPICS_MAX, viewModel.state.value.form.topicIds.size)
        }

    @Test
    fun `a failed load can be tried again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(FakeManagedEventRepository(conditions = conditions), eventId = OrganiserFixtures.draft.id)
            assertTrue(viewModel.state.value.failed)
            assertTrue(viewModel.state.value.offline)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(MeetupFormEvent.RetryClicked)

            assertFalse(viewModel.state.value.failed)
            assertEquals(OrganiserFixtures.draft.title, viewModel.state.value.form.title)
        }

    @Test
    fun `a load that fails on the backend is not blamed on the connection`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.NotFound))
            val viewModel = viewModel(FakeManagedEventRepository(conditions = conditions), eventId = OrganiserFixtures.draft.id)

            assertTrue(viewModel.state.value.failed)
            assertFalse(viewModel.state.value.offline)
        }

    private fun MeetupFormViewModel.fill() {
        onEvent(MeetupFormEvent.TextChanged(MeetupField.Title, "Nairobi meetup"))
        onEvent(MeetupFormEvent.TextChanged(MeetupField.Description, "Talks on Compose."))
        onEvent(MeetupFormEvent.DatePicked(LocalDate(2027, 3, 20)))
        onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.Start))
        onEvent(MeetupFormEvent.TimePicked(LocalTime(9, 0)))
        onEvent(MeetupFormEvent.PickerOpened(MeetupPicker.End))
        onEvent(MeetupFormEvent.TimePicked(LocalTime(12, 0)))
        onEvent(
            MeetupFormEvent.VenueClicked(
                MeetupVenue.Saved(
                    OrganiserFixtures.venues
                        .first()
                        .id.value,
                ),
            ),
        )
    }

    private fun viewModel(
        meetups: FakeManagedEventRepository = FakeManagedEventRepository(),
        eventId: EventId? = null,
        copiedFrom: EventId? = null,
    ): MeetupFormViewModel {
        val session = FakeSession()
        return MeetupFormViewModel(
            eventId = eventId,
            copiedFrom = copiedFrom,
            meetups = meetups,
            choices = FakeOrganiserChoicesRepository(),
            members = FakeMemberRepository(session),
            chapters = FakeChapterRepository(session),
            topics = FakeTopicRepository(session),
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.parse("2027-01-10T09:00:00Z")
                },
        )
    }
}
