package ke.kotlinke.android254.feature.talks.impl.details.viewmodel

import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeSavedSessionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeShareService
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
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
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TalkDetailsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a full session shows its fields and no speakers`() =
        runTest {
            val talk = Fixtures.acceptedTalk
            val viewModel = viewModel(talk)

            val loaded = loaded(viewModel)
            assertEquals(talk, loaded.submission)
            assertTrue(loaded.speakers.isEmpty())
            assertFalse(loaded.isSending)
        }

    @Test
    fun `a panel lists the author first, then each invite with its role and status`() =
        runTest {
            val panel = Fixtures.submittedPanel
            val viewModel = viewModel(panel)

            val speakers = loaded(viewModel).speakers
            assertEquals(panel.panelists.size + 1, speakers.size)
            assertEquals(Fixtures.me.displayName, speakers.first().member.displayName)
            assertEquals(PanelRole.Moderator, speakers.first().role)
            assertEquals(PanelInviteStatus.Accepted, speakers.first().status)
            assertEquals(
                panel.panelists.map { Triple(it.member.displayName, it.role, it.status) },
                speakers.drop(1).map { Triple(it.member.displayName, it.role, it.status) },
            )
        }

    @Test
    fun `a queued submission is sending`() =
        runTest {
            val viewModel = viewModel(Fixtures.submittedPanel.copy(sync = SyncStatus.Pending))

            assertTrue(loaded(viewModel).isSending)
        }

    @Test
    fun `a submission that does not exist shows Error`() =
        runTest {
            val viewModel = viewModel(Fixtures.acceptedTalk, id = TalkSubmissionId("missing"))

            assertEquals(TalkDetailsUiState.Error(offline = false), viewModel.state.value)
        }

    @Test
    fun `retry reads the submission again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(Fixtures.acceptedTalk, conditions = conditions)
            assertEquals(TalkDetailsUiState.Error(offline = true), viewModel.state.value)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(TalkDetailsEvent.Retry)

            assertEquals(Fixtures.acceptedTalk, loaded(viewModel).submission)
        }

    @Test
    fun `edit and fix and resend open the form for the talk`() =
        runTest {
            val talk = Fixtures.submittedTalk
            val viewModel = viewModel(talk)

            viewModel.onEvent(TalkDetailsEvent.EditClicked)
            viewModel.onEvent(TalkDetailsEvent.FixAndResendClicked)

            val expected = TalkDetailsEffect.Navigate(SubmitTalkKey(talk.id.value))
            assertEquals(expected, viewModel.effects.flow.first())
            assertEquals(expected, viewModel.effects.flow.first())
        }

    @Test
    fun `view session opens the event of the slot`() =
        runTest {
            val talk = Fixtures.scheduledTalk
            val slot = assertIs<TalkSubmissionStatus.Accepted>(talk.status).slot!!
            val viewModel = viewModel(talk)

            viewModel.onEvent(TalkDetailsEvent.ViewSessionClicked)

            assertEquals(TalkDetailsEffect.Navigate(EventDetailKey(slot.eventId.value)), viewModel.effects.flow.first())
        }

    @Test
    fun `a talk has been given once its slot has started`() =
        runTest {
            val talk = Fixtures.scheduledTalk
            val slot = assertIs<TalkSubmissionStatus.Accepted>(talk.status).slot!!

            assertFalse(loaded(viewModel(talk, now = slot.startsAt - 1.minutes)).given)
            assertTrue(loaded(viewModel(talk, now = slot.startsAt)).given)
        }

    @Test
    fun `a talk on the programme shows how many people saved it`() =
        runTest {
            val talk = Fixtures.scheduledTalk
            val slot = assertIs<TalkSubmissionStatus.Accepted>(talk.status).slot!!
            val saved = FakeSavedSessionRepository(saveCounts = mapOf(slot.sessionId to 12))

            assertEquals(12, loaded(viewModel(talk, saved = saved)).saveCount)
            assertEquals(0, loaded(viewModel(Fixtures.acceptedTalk, saved = saved)).saveCount)
        }

    @Test
    fun `see feedback opens the feedback on the talk`() =
        runTest {
            val talk = Fixtures.scheduledTalk
            val slot = assertIs<TalkSubmissionStatus.Accepted>(talk.status).slot!!
            val viewModel = viewModel(talk, now = slot.startsAt)

            viewModel.onEvent(TalkDetailsEvent.SeeFeedbackClicked)

            assertEquals(
                TalkDetailsEffect.Navigate(FeedbackKey(slot.eventId.value, slot.sessionId.value)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `share the news shares the title`() =
        runTest {
            val talk = Fixtures.acceptedTalk
            val share = FakeShareService()
            val viewModel = viewModel(talk, share = share)

            viewModel.onEvent(TalkDetailsEvent.ShareNewsClicked)

            assertEquals(listOf("I'm speaking at Android254: ${talk.title}"), share.shared)
        }

    @Test
    fun `share the news adds the event and date once there is a slot`() =
        runTest {
            val talk = Fixtures.scheduledTalk
            val slot = assertIs<TalkSubmissionStatus.Accepted>(talk.status).slot!!
            val share = FakeShareService()
            val viewModel = viewModel(talk, share = share)

            viewModel.onEvent(TalkDetailsEvent.ShareNewsClicked)

            val text = share.shared.single()
            assertTrue(text.startsWith("I'm speaking at Android254: ${talk.title} · ${slot.eventTitle}, "))
        }

    @Test
    fun `discarding a change online shows the server version again`() =
        runTest {
            val talk = Fixtures.submittedTalk.copy(sync = SyncStatus.Failed(DomainError.Network))
            val repository = repository(talk)
            val viewModel = viewModel(talk, repository = repository)

            viewModel.onEvent(TalkDetailsEvent.DiscardChangeClicked)

            val stored = (repository.observeSubmission(talk.id).first() as DomainResult.Success).value
            assertEquals(SyncStatus.Synced, stored.sync)
        }

    @Test
    fun `discarding a change offline shows a toast and keeps the talk`() =
        runTest {
            val talk = Fixtures.submittedTalk.copy(sync = SyncStatus.Failed(DomainError.Network))
            val conditions = FakeConditions()
            val viewModel = viewModel(talk, conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(TalkDetailsEvent.DiscardChangeClicked)

            assertEquals(TalkDetailsEffect.ShowToast(TalkDetailsMessage.DiscardFailed), viewModel.effects.flow.first())
            assertEquals(talk, loaded(viewModel).submission)
        }

    @Test
    fun `reusing a declined talk replaces the screen with the form on a new draft`() =
        runTest {
            val talk = Fixtures.declinedTalk
            val repository = repository(talk)
            val viewModel = viewModel(talk, repository = repository)

            viewModel.onEvent(TalkDetailsEvent.ReuseClicked)

            val effect = assertIs<TalkDetailsEffect.ReplaceWith>(viewModel.effects.flow.first())
            val key = assertIs<SubmitTalkKey>(effect.key)
            val draft = (repository.observeSubmission(TalkSubmissionId(key.submissionId!!)).first() as DomainResult.Success).value
            assertIs<TalkSubmissionStatus.Draft>(draft.status)
            assertEquals(talk.title, draft.title)
        }

    @Test
    fun `deleting a talk asks first, then leaves with a toast`() =
        runTest {
            val talk = Fixtures.submittedTalk
            val repository = repository(talk)
            val viewModel = viewModel(talk, repository = repository)

            viewModel.onEvent(TalkDetailsEvent.DeleteConfirmed)
            assertFalse(loaded(viewModel).deleting)
            viewModel.onEvent(TalkDetailsEvent.DeleteClicked)
            assertTrue(loaded(viewModel).confirmingDelete)
            viewModel.onEvent(TalkDetailsEvent.DeleteConfirmed)

            assertEquals(TalkDetailsEffect.ShowToast(TalkDetailsMessage.Deleted), viewModel.effects.flow.first())
            assertEquals(TalkDetailsEffect.Close, viewModel.effects.flow.first())
            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.observeSubmission(talk.id).first())
        }

    @Test
    fun `a delete that fails keeps the talk on screen`() =
        runTest {
            val talk = Fixtures.submittedTalk
            val conditions = FakeConditions()
            val viewModel = viewModel(talk, conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            viewModel.onEvent(TalkDetailsEvent.DeleteClicked)
            viewModel.onEvent(TalkDetailsEvent.DeleteConfirmed)

            assertEquals(TalkDetailsEffect.ShowToast(TalkDetailsMessage.DeleteFailed), viewModel.effects.flow.first())

            conditions.set(FakeConditionsState(writeFailure = DomainError.Unknown(null)))
            viewModel.onEvent(TalkDetailsEvent.DeleteClicked)
            viewModel.onEvent(TalkDetailsEvent.DeleteConfirmed)
            assertEquals(TalkDetailsEffect.ShowToast(TalkDetailsMessage.ServerFailed), viewModel.effects.flow.first())
            assertEquals(talk, loaded(viewModel).submission)
            assertFalse(loaded(viewModel).deleting)
        }

    @Test
    fun `an accepted talk can't be deleted`() =
        runTest {
            val viewModel = viewModel(Fixtures.acceptedTalk)

            viewModel.onEvent(TalkDetailsEvent.DeleteClicked)

            assertFalse(loaded(viewModel).canDelete)
            assertFalse(loaded(viewModel).confirmingDelete)
        }

    private fun loaded(viewModel: TalkDetailsViewModel): TalkDetailsUiState.Loaded = assertIs<TalkDetailsUiState.Loaded>(viewModel.state.value)

    private fun repository(
        talk: TalkSubmission,
        conditions: FakeConditions = FakeConditions(),
        session: FakeSession = FakeSession(),
    ) = FakeTalkSubmissionRepository(session, submissions = listOf(talk), conditions = conditions)

    private fun viewModel(
        talk: TalkSubmission,
        id: TalkSubmissionId = talk.id,
        conditions: FakeConditions = FakeConditions(),
        share: FakeShareService = FakeShareService(),
        repository: FakeTalkSubmissionRepository? = null,
        saved: FakeSavedSessionRepository = FakeSavedSessionRepository(),
        now: Instant = Instant.parse("2027-01-04T09:00:00Z"),
    ): TalkDetailsViewModel {
        val session = FakeSession()
        return TalkDetailsViewModel(
            submissionId = id,
            talks = repository ?: repository(talk, conditions, session),
            members = FakeMemberRepository(session, conditions = conditions),
            savedSessions = saved,
            shareService = share,
            clock =
                object : Clock {
                    override fun now(): Instant = now
                },
        )
    }
}
