package ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel

import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeNotificationSettingsRepository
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

class NotificationSettingsViewModelTest {
    private val bothOn = NotificationSettingsDomain(meetupReminders = true, events = true)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `turning a switch off saves only that one`() {
        val repository = FakeNotificationSettingsRepository(bothOn)
        val viewModel = viewModel(repository)
        assertEquals(bothOn, viewModel.state.value.settings)

        viewModel.onEvent(NotificationSettingsEvent.EventsChanged(false))

        assertEquals(bothOn.copy(events = false), viewModel.state.value.settings)
        assertEquals(bothOn.copy(events = false), repository.settings)
        assertFalse(viewModel.state.value.saving)
    }

    @Test
    fun `a change that cannot be saved goes back and says so`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(FakeNotificationSettingsRepository(bothOn, conditions))

            viewModel.onEvent(NotificationSettingsEvent.MeetupRemindersChanged(false))

            assertEquals(bothOn, viewModel.state.value.settings)
            assertEquals(NotificationSettingsEffect.ShowSaveFailed(offline = true), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(NotificationSettingsEvent.MeetupRemindersChanged(false))
            assertEquals(NotificationSettingsEffect.ShowSaveFailed(offline = false), viewModel.effects.flow.first())
        }

    @Test
    fun `settings that cannot load say so`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))

        val state = viewModel(FakeNotificationSettingsRepository(bothOn, conditions)).state.value

        assertTrue(state.failed)
        assertTrue(state.offline)
        assertNull(state.settings)
    }

    @Test
    fun `settings the server refuses are not blamed on the connection`() {
        val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Unknown(null)))

        val state = viewModel(FakeNotificationSettingsRepository(bothOn, conditions)).state.value

        assertTrue(state.failed)
        assertFalse(state.offline)
    }

    @Test
    fun `a change made on one screen shows on the other`() {
        val repository = FakeNotificationSettingsRepository(bothOn)
        val hub = viewModel(repository)
        val screen = viewModel(repository)

        screen.onEvent(NotificationSettingsEvent.MeetupRemindersChanged(false))

        assertEquals(bothOn.copy(meetupReminders = false), hub.state.value.settings)
    }

    @Test
    fun `an organiser can turn off RSVP pushes`() {
        val repository = FakeNotificationSettingsRepository(bothOn)
        val viewModel = viewModel(repository, isOrganiser = true)
        assertTrue(viewModel.state.value.isOrganiser)

        viewModel.onEvent(NotificationSettingsEvent.RsvpsChanged(false))

        assertEquals(bothOn.copy(rsvps = false), repository.settings)
    }

    @Test
    fun `saved session pushes can be turned off by themselves`() {
        val repository = FakeNotificationSettingsRepository(bothOn)

        viewModel(repository).onEvent(NotificationSettingsEvent.SavedSessionsChanged(false))

        assertEquals(bothOn.copy(savedSessions = false), repository.settings)
    }

    @Test
    fun `a member who is not an organiser has no RSVP switch`() {
        assertFalse(viewModel(FakeNotificationSettingsRepository(bothOn)).state.value.isOrganiser)
    }

    private fun viewModel(
        repository: FakeNotificationSettingsRepository,
        isOrganiser: Boolean = false,
    ) = NotificationSettingsViewModel(
        notificationSettingsRepository = repository,
        memberRepository = FakeMemberRepository(FakeSession(), members = listOf(Fixtures.me.copy(isOrganiser = isOrganiser))),
    )
}
