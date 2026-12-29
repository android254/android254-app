package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.SubmissionStart
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class FakeTalkSubmissionRepositoryTest {
    @Test
    fun `submit fails with Validation while the draft is missing fields`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.submit(Fixtures.draftTalk.id)

            val failure = assertIs<DomainResult.Failure>(result)
            assertIs<DomainError.Validation>(failure.error)
        }

    @Test
    fun `submit returns a Submitted talk once saveDraft fills the missing fields`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val complete =
                Fixtures.draftTalk.copy(
                    outline = "Three previews, one bad one, and a rule for choosing.",
                    level = TalkLevel.Beginner,
                )
            repository.saveDraft(complete)

            val submitted = assertIs<DomainResult.Success<TalkSubmission>>(repository.submit(complete.id)).value

            assertIs<TalkSubmissionStatus.Submitted>(submitted.status)
        }

    @Test
    fun `saveDraft gives a new draft an ID that no submission uses`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val existingIds = Fixtures.talkSubmissions.map { it.id }.toSet()
            val fresh = Fixtures.draftTalk.copy(id = TalkSubmissionId("talk-unsaved-draft"))

            val saved = assertIs<DomainResult.Success<TalkSubmission>>(repository.saveDraft(fresh)).value

            assertIs<TalkSubmissionStatus.Draft>(saved.status)
            assertFalse(saved.id in existingIds)
        }

    @Test
    fun `submit fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.submit(Fixtures.draftTalk.id),
            )
        }

    @Test
    fun `saveDraft fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.saveDraft(Fixtures.draftTalk),
            )
        }

    @Test
    fun `observeSubmission fails with the read failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeTalkSubmissionRepository(FakeSession(), conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeSubmission(Fixtures.draftTalk.id).first(),
            )
        }

    @Test
    fun `observeMySubmissions lists drafts, submitted, accepted, then declined, each most recent first`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            assertEquals(
                listOf(
                    Fixtures.draftTalk,
                    Fixtures.submittedTalk,
                    Fixtures.submittedPanel,
                    Fixtures.scheduledTalk,
                    Fixtures.acceptedTalk,
                    Fixtures.declinedTalk,
                ),
                repository.observeMySubmissions().asSnapshot(),
            )
        }

    @Test
    fun `openMonths gives the months a talk can be for, and Unauthorized to a guest`() =
        runTest {
            val months = listOf(YearMonth(2027, 3), YearMonth(2027, 4))
            val guest = FakeSession(AuthDomain.Guest)

            assertEquals(DomainResult.Success(months), FakeTalkSubmissionRepository(FakeSession(), openMonths = months).openMonths())
            assertEquals(DomainResult.Failure(DomainError.Unauthorized), FakeTalkSubmissionRepository(guest).openMonths())
        }

    @Test
    fun `saving a draft for a month that is not open fails with Validation on preferredMonth`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.saveDraft(Fixtures.draftTalk.copy(preferredMonth = YearMonth(2027, 12)))

            val failure = assertIs<DomainResult.Failure>(result)
            assertEquals("preferredMonth", assertIs<DomainError.Validation>(failure.error).field)
        }

    @Test
    fun `saveDraft fails with the write failure and leaves the submissions unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeTalkSubmissionRepository(FakeSession(), conditions = conditions)
            val draft = Fixtures.draftTalk.copy(title = "A changed title")

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.saveDraft(draft))
            assertEquals(defaultOrder, repository.observeMySubmissions().asSnapshot())
        }

    @Test
    fun `submit fails with Network while offline and leaves the submissions unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeTalkSubmissionRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.submit(Fixtures.draftTalk.id))
            assertEquals(defaultOrder, repository.observeMySubmissions().asSnapshot())
        }

    @Test
    fun `saveChanges to a submitted talk returns it edited and synced`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val changed = Fixtures.submittedTalk.copy(title = "A new title")

            val saved = assertIs<DomainResult.Success<TalkSubmission>>(repository.saveChanges(changed)).value

            assertEquals("A new title", saved.title)
            assertEquals(TalkSubmissionStatus.Submitted(at = Fixtures.submittedTalk.status.let { (it as TalkSubmissionStatus.Submitted).at }, editedAt = Fixtures.fixedNow), saved.status)
            assertEquals(SyncStatus.Synced, saved.sync)
        }

    @Test
    fun `saveChanges rejected by editError keeps the edit with a failed sync`() =
        runTest {
            val error = DomainError.Validation(field = "title", reason = "Too short")
            val repository = FakeTalkSubmissionRepository(FakeSession(), editError = error)

            val result = repository.saveChanges(Fixtures.submittedTalk.copy(title = "A new title"))
            val stored = assertIs<DomainResult.Success<TalkSubmission>>(repository.observeSubmission(Fixtures.submittedTalk.id).first()).value

            assertEquals(DomainResult.Failure(error), result)
            assertEquals("A new title", stored.title)
            assertIs<TalkSubmissionStatus.Submitted>(stored.status)
            assertEquals(SyncStatus.Failed(error), stored.sync)
        }

    @Test
    fun `saveChanges fails with Validation for the first missing field`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.saveChanges(Fixtures.submittedTalk.copy(abstract = ""))

            val failure = assertIs<DomainResult.Failure>(result)
            assertEquals("abstract", assertIs<DomainError.Validation>(failure.error).field)
        }

    @Test
    fun `saveChanges fails with Conflict for a talk that is not submitted`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val complete = Fixtures.draftTalk.copy(outline = "An outline", level = TalkLevel.Beginner)

            val result = repository.saveChanges(complete)

            assertIs<DomainError.Conflict>(assertIs<DomainResult.Failure>(result).error)
        }

    @Test
    fun `discardChange brings back the server version as synced`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(), editError = DomainError.Network)
            repository.saveChanges(Fixtures.submittedTalk.copy(title = "A new title"))

            val restored = assertIs<DomainResult.Success<TalkSubmission>>(repository.discardChange(Fixtures.submittedTalk.id)).value

            assertEquals(Fixtures.submittedTalk.title, restored.title)
            assertEquals(SyncStatus.Synced, restored.sync)
        }

    @Test
    fun `discardChange fails with Network while offline and leaves the edit`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(), editError = DomainError.Conflict("x"))
            repository.saveChanges(Fixtures.submittedTalk.copy(title = "A new title"))
            val offline = FakeTalkSubmissionRepository(FakeSession(), conditions = FakeConditions(FakeConditionsState(offline = true)))

            assertEquals(DomainResult.Failure(DomainError.Network), offline.discardChange(Fixtures.submittedTalk.id))
            val stored = assertIs<DomainResult.Success<TalkSubmission>>(repository.observeSubmission(Fixtures.submittedTalk.id).first()).value
            assertEquals("A new title", stored.title)
        }

    @Test
    fun `observeMySubmissions split across pages gives the same submissions as one page`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val repository = FakeTalkSubmissionRepository(FakeSession(), conditions = conditions)

            val results = repository.observeMySubmissions().asSnapshot { scrollTo(defaultOrder.lastIndex) }

            assertEquals(defaultOrder, results)
        }

    @Test
    fun `startSubmission with no ID starts a new draft even when a draft exists`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val start = assertIs<DomainResult.Success<SubmissionStart>>(repository.startSubmission()).value

            assertNotEquals(Fixtures.draftTalk.id, start.draft.id)
            assertIs<TalkSubmissionStatus.Draft>(start.draft.status)
            assertEquals(TalkFormat.FullSession, start.draft.format)
            assertTrue(start.isReturningSpeaker)
        }

    @Test
    fun `startSubmission with an ID returns that talk in any status`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val start = assertIs<DomainResult.Success<SubmissionStart>>(repository.startSubmission(Fixtures.declinedTalk.id)).value

            assertEquals(Fixtures.declinedTalk, start.draft)
            assertTrue(start.isReturningSpeaker)
        }

    @Test
    fun `startSubmission with an unknown ID fails with NotFound`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.startSubmission(TalkSubmissionId("talk-unknown")),
            )
        }

    @Test
    fun `startSubmission with no draft prefills a new draft from the latest submission`() =
        runTest {
            val previous = Fixtures.submittedPanel
            val repository = FakeTalkSubmissionRepository(FakeSession(), submissions = listOf(previous))

            val start = assertIs<DomainResult.Success<SubmissionStart>>(repository.startSubmission()).value

            assertIs<TalkSubmissionStatus.Draft>(start.draft.status)
            assertNotEquals(previous.id, start.draft.id)
            assertEquals(TalkFormat.FullSession, start.draft.format)
            assertEquals(previous.priorSpeaking, start.draft.priorSpeaking)
            assertFalse(start.draft.isFirstTimeSpeaker)
            assertTrue(start.isReturningSpeaker)
        }

    @Test
    fun `startSubmission fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession(AuthDomain.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.startSubmission())
        }

    @Test
    fun `reuseAsDraft copies a declined talk into a new draft with no panelists`() =
        runTest {
            val source = Fixtures.declinedTalk
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val draft = assertIs<DomainResult.Success<TalkSubmission>>(repository.reuseAsDraft(source.id)).value

            assertNotEquals(source.id, draft.id)
            assertIs<TalkSubmissionStatus.Draft>(draft.status)
            assertEquals(source.title, draft.title)
            assertEquals(source.format, draft.format)
            assertEquals(source.abstract, draft.abstract)
            assertEquals(source.outline, draft.outline)
            assertEquals(source.level, draft.level)
            assertEquals(source.topics, draft.topics)
            assertEquals(source.priorSpeaking, draft.priorSpeaking)
            assertEquals(source.isFirstTimeSpeaker, draft.isFirstTimeSpeaker)
            assertEquals(source.materialLinks, draft.materialLinks)
            assertEquals(emptyList(), draft.panelists)
            assertEquals(PanelRole.Panelist, draft.ownRole)
            assertTrue(repository.observeMySubmissions().asSnapshot().any { it.id == draft.id })
        }

    @Test
    fun `reuseAsDraft with an unknown ID fails with NotFound`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.reuseAsDraft(TalkSubmissionId("talk-unknown")),
            )
        }

    @Test
    fun `observeInvitation emits the invitation that the viewer has been sent`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val invitation = Fixtures.panelInvitationForMe

            val observed = repository.observeInvitation(invitation.submissionId).first()

            assertEquals(DomainResult.Success(invitation), observed)
        }

    @Test
    fun `observeInvitation fails with NotFound when the viewer is not invited`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.observeInvitation(Fixtures.submittedPanel.id).first(),
            )
        }

    @Test
    fun `accepting an invitation is what observeInvitation shows afterwards`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val id = Fixtures.panelInvitationForMe.submissionId

            val answered = assertIs<DomainResult.Success<PanelInvitation>>(repository.respondToInvite(id, accept = true)).value
            val observed = assertIs<DomainResult.Success<PanelInvitation>>(repository.observeInvitation(id).first()).value

            assertEquals(PanelInviteStatus.Accepted, answered.myStatus)
            assertEquals(PanelInviteStatus.Accepted, observed.myStatus)
        }

    @Test
    fun `leaving a panel after accepting its invitation succeeds and drops the invitation`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val id = Fixtures.panelInvitationForMe.submissionId
            repository.respondToInvite(id, accept = true)

            val left = repository.leavePanel(id)
            val observed = repository.observeInvitation(id).first()

            assertIs<DomainResult.Success<Unit>>(left)
            assertEquals(DomainResult.Failure(DomainError.NotFound), observed)
        }

    @Test
    fun `a talk can be deleted until it is accepted`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val deleted = repository.delete(Fixtures.submittedTalk.id)
            val refused = repository.delete(Fixtures.acceptedTalk.id)

            assertEquals(DomainResult.Success(true), deleted)
            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.observeSubmission(Fixtures.submittedTalk.id).first())
            assertIs<DomainError.Conflict>(assertIs<DomainResult.Failure>(refused).error)
        }

    @Test
    fun `leaving a panel nobody invited the viewer to fails with NotFound`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.leavePanel(TalkSubmissionId("talk-unknown"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun `responding to an expired invitation fails with Validation`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())

            val result = repository.respondToInvite(Fixtures.expiredInvitationForMe.submissionId, accept = true)

            assertIs<DomainError.Validation>(assertIs<DomainResult.Failure>(result).error)
        }

    @Test
    fun `responding twice to an invitation fails with Validation the second time`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val id = Fixtures.panelInvitationForMe.submissionId
            repository.respondToInvite(id, accept = false)

            val second = repository.respondToInvite(id, accept = true)

            assertIs<DomainError.Validation>(assertIs<DomainResult.Failure>(second).error)
        }

    @Test
    fun `an invite keeps the role it was sent with and expires five days after the fixed clock`() =
        runTest {
            val repository = FakeTalkSubmissionRepository(FakeSession())
            val member = Fixtures.zawadi

            val invite =
                assertIs<DomainResult.Success<PanelInvite>>(
                    repository.invitePanelist(Fixtures.submittedPanel.id, member.id, PanelRole.Moderator),
                ).value

            assertEquals(PanelRole.Moderator, invite.role)
            assertEquals(Fixtures.fixedNow + 5.days, invite.expiresAt)
        }

    private val defaultOrder =
        listOf(
            Fixtures.draftTalk,
            Fixtures.submittedTalk,
            Fixtures.submittedPanel,
            Fixtures.scheduledTalk,
            Fixtures.acceptedTalk,
            Fixtures.declinedTalk,
        )
}
