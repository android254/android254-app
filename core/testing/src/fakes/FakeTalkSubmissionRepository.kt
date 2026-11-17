package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.SubmissionStart
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

private const val PENDING_TASK = "Task 4"
private const val ALREADY_SUBMITTED = "This talk has already been submitted"

/**
 * An in-memory [TalkSubmissionRepository]. Submissions belong to the signed-in member, so a guest gets `Unauthorized`
 * everywhere, and the paged list fails its first load.
 *
 * [TalkSubmission] has no author field, so [observeMySubmissions] emits every submission in [submissions], in the order
 * they were given.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param submissions the talk and panel submissions to start with. Defaults to [Fixtures.talkSubmissions].
 * @param members the members who can be invited to a panel. Defaults to [Fixtures.members].
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeTalkSubmissionRepository(
    private val session: FakeSession,
    submissions: List<TalkSubmission> = Fixtures.talkSubmissions,
    private val members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
) : TalkSubmissionRepository {
    private val store = MutableStateFlow(submissions)
    private var draftCount = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMySubmissions(): Flow<PagingData<TalkSubmission>> =
        combine(session.state, store) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                conditions.pager(
                    gate = {
                        if (state !is AuthState.SignedIn) {
                            DomainError.Unauthorized
                        } else {
                            null
                        }
                    },
                    items = { all },
                )
            }

    override fun observeSubmission(id: TalkSubmissionId): Flow<DomainResult<TalkSubmission>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                flowOf(
                    when {
                        session.signedInMemberId == null -> DomainResult.Failure(DomainError.Unauthorized)
                        else -> find(id)?.let { DomainResult.Success(it) } ?: DomainResult.Failure(DomainError.NotFound)
                    },
                ),
        )

    override suspend fun saveDraft(submission: TalkSubmission): DomainResult<TalkSubmission> = conditions.call { saveDraftIfAllowed(submission) }

    override suspend fun submit(id: TalkSubmissionId): DomainResult<TalkSubmission> = conditions.call { submitIfAllowed(id) }

    override suspend fun startSubmission(): DomainResult<SubmissionStart> = TODO(PENDING_TASK)

    override suspend fun invitePanelist(
        id: TalkSubmissionId,
        memberId: MemberId,
        role: PanelRole,
    ): DomainResult<PanelInvite> = conditions.call { invitePanelistIfAllowed(id, memberId) }

    override fun observeInvitation(submissionId: TalkSubmissionId): Flow<DomainResult<PanelInvitation>> = TODO(PENDING_TASK)

    override suspend fun respondToInvite(
        submissionId: TalkSubmissionId,
        accept: Boolean,
    ): DomainResult<PanelInvitation> = TODO(PENDING_TASK)

    override suspend fun leavePanel(id: TalkSubmissionId): DomainResult<Unit> = conditions.call { leavePanelIfAllowed(id) }

    private fun saveDraftIfAllowed(submission: TalkSubmission): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val existing = find(submission.id)
        if (existing != null && existing.status !is TalkSubmissionStatus.Draft) {
            return DomainResult.Failure(DomainError.Conflict(reason = ALREADY_SUBMITTED))
        }
        val saved =
            submission.copy(
                id = existing?.id ?: newId(),
                status = TalkSubmissionStatus.Draft(lastSavedAt = SAVED_AT),
            )
        store.update { list ->
            if (existing == null) {
                list + saved
            } else {
                list.map {
                    if (it.id == saved.id) {
                        saved
                    } else {
                        it
                    }
                }
            }
        }
        return DomainResult.Success(saved)
    }

    private fun submitIfAllowed(id: TalkSubmissionId): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val talk = find(id) ?: return DomainResult.Failure(DomainError.NotFound)
        if (talk.status !is TalkSubmissionStatus.Draft) {
            return DomainResult.Failure(DomainError.Conflict(reason = ALREADY_SUBMITTED))
        }
        talk.missingFields().firstOrNull()?.let { missing ->
            return DomainResult.Failure(
                DomainError.Validation(field = missing.fieldName(), reason = "The ${missing.fieldName()} is missing"),
            )
        }
        val submitted = talk.copy(status = TalkSubmissionStatus.Submitted(at = SUBMITTED_AT))
        replace(submitted)
        return DomainResult.Success(submitted)
    }

    private fun invitePanelistIfAllowed(
        id: TalkSubmissionId,
        memberId: MemberId,
    ): DomainResult<PanelInvite> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val talk = find(id) ?: return DomainResult.Failure(DomainError.NotFound)
        if (talk.format != TalkFormat.Panel) {
            return DomainResult.Failure(
                DomainError.Validation(field = null, reason = "Only a panel can take panelists"),
            )
        }
        val member =
            members.firstOrNull { it.id == memberId }
                ?: return DomainResult.Failure(DomainError.Validation(field = "memberId", reason = "Member not found"))
        if (talk.panelists.any { it.member.id == memberId }) {
            return DomainResult.Failure(DomainError.Conflict(reason = "This member is already on the panel"))
        }
        val invite = PanelInvite(member = member.summary(), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = INVITE_EXPIRES_AT)
        replace(talk.copy(panelists = talk.panelists + invite))
        return DomainResult.Success(invite)
    }

    private fun leavePanelIfAllowed(id: TalkSubmissionId): DomainResult<Unit> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        val talk = find(id) ?: return DomainResult.Failure(DomainError.NotFound)
        if (talk.panelists.none { it.member.id == viewerId }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        replace(talk.copy(panelists = talk.panelists.filterNot { it.member.id == viewerId }))
        return DomainResult.Success(Unit)
    }

    private fun find(id: TalkSubmissionId): TalkSubmission? = store.value.firstOrNull { it.id == id }

    private fun replace(talk: TalkSubmission) {
        store.update { list ->
            list.map {
                if (it.id == talk.id) {
                    talk
                } else {
                    it
                }
            }
        }
    }

    /** A talk ID that no submission uses yet, for a draft the app saved without one. */
    private fun newId(): TalkSubmissionId {
        val taken = store.value.map { it.id }.toSet()
        var id: TalkSubmissionId
        do {
            draftCount += 1
            id = TalkSubmissionId("talk-draft-$draftCount")
        } while (id in taken)
        return id
    }

    private fun TalkField.fieldName(): String = name.replaceFirstChar { it.lowercaseChar() }

    private companion object {
        val SAVED_AT: Instant = Instant.parse("2026-10-31T09:00:00Z")
        val SUBMITTED_AT: Instant = Instant.parse("2026-10-31T09:05:00Z")
        val INVITE_EXPIRES_AT: Instant = Instant.parse("2026-11-07T09:00:00Z")
    }
}
