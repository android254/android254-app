package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.datetime.YearMonth
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private const val ALREADY_SUBMITTED = "This talk has already been submitted"

/**
 * An in-memory [TalkSubmissionRepository]. Submissions belong to the signed-in member, so a guest gets `Unauthorized`
 * everywhere, and the paged list fails its first load.
 *
 * [TalkSubmission] has no author field, so [observeMySubmissions] emits every submission in [submissions], grouped by
 * status. Within a group the last one given is the most recent, so it comes first.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param submissions the talk and panel submissions to start with. Defaults to [Fixtures.talkSubmissions].
 * @param members the members who can be invited to a panel. Defaults to [Fixtures.members].
 * @param invitations the panel invitations the viewer has received. Defaults to [Fixtures.panelInvitationForMe] and
 *   [Fixtures.expiredInvitationForMe]. Answering one updates it here.
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 * @param queueSubmits when true, a successful [submit] returns the talk with [SyncStatus.Pending], as if the submit is
 *   waiting on the device to be sent. Defaults to false, which leaves the talk's sync status unchanged.
 * @param submitError when set, every [submit] fails with this error, before any other check, while saves still succeed.
 *   It lets a test fail the submit itself, which the save before it would otherwise hide. Defaults to null, which is off.
 * @param editError when set, every [saveChanges] that passes its checks is rejected with this error: the edited talk is
 *   kept with `sync = Failed(error)` and the call fails. Defaults to null, which is off.
 * @param openMonths the months a talk can be for. Saving or submitting a talk for any other month fails with
 *   `Validation` on `preferredMonth`. Defaults to [Fixtures.openTalkMonths].
 * @param clock the time [saveChanges] stamps. Defaults to a fixed clock at [Fixtures.fixedNow].
 */
class FakeTalkSubmissionRepository(
    private val session: FakeSession,
    submissions: List<TalkSubmission> = Fixtures.talkSubmissions,
    private val members: List<Member> = Fixtures.members,
    invitations: List<PanelInvitation> = listOf(Fixtures.panelInvitationForMe, Fixtures.expiredInvitationForMe),
    private val conditions: FakeConditions = FakeConditions(),
    private val queueSubmits: Boolean = false,
    private val submitError: DomainError? = null,
    private val editError: DomainError? = null,
    private val openMonths: List<YearMonth> = Fixtures.openTalkMonths,
    private val clock: Clock =
        object : Clock {
            override fun now(): Instant = Fixtures.fixedNow
        },
) : TalkSubmissionRepository {
    private val store = MutableStateFlow(submissions)
    private val invitationStore = MutableStateFlow(invitations)
    private val serverCopies = submissions.associateBy { it.id }.toMutableMap()
    private var draftCount = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMySubmissions(): Flow<PagingData<TalkSubmission>> =
        combine(session.state, store) { state, all -> state to all }
            .flatMapLatest { (state, all) ->
                conditions.pager(
                    gate = {
                        if (state !is AuthDomain.SignedIn) {
                            DomainError.Unauthorized
                        } else {
                            null
                        }
                    },
                    items = { all.groupedByStatus() },
                )
            }

    override suspend fun openMonths(): DomainResult<List<YearMonth>> =
        conditions.call {
            when (session.signedInMemberId) {
                null -> DomainResult.Failure(DomainError.Unauthorized)
                else -> DomainResult.Success(openMonths)
            }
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

    override suspend fun saveChanges(submission: TalkSubmission): DomainResult<TalkSubmission> = conditions.call { saveChangesIfAllowed(submission) }

    override suspend fun discardChange(id: TalkSubmissionId): DomainResult<TalkSubmission> = conditions.call { discardChangeIfAllowed(id) }

    override suspend fun startSubmission(id: TalkSubmissionId?): DomainResult<SubmissionStart> = conditions.call { startSubmissionIfAllowed(id) }

    override suspend fun reuseAsDraft(id: TalkSubmissionId): DomainResult<TalkSubmission> = conditions.call { reuseAsDraftIfAllowed(id) }

    override suspend fun delete(id: TalkSubmissionId): DomainResult<Boolean> =
        conditions.call {
            val talk = find(id)
            when {
                session.signedInMemberId == null -> {
                    DomainResult.Failure(DomainError.Unauthorized)
                }

                talk?.status is TalkSubmissionStatus.Accepted -> {
                    DomainResult.Failure(DomainError.Conflict(reason = "An accepted talk cannot be deleted"))
                }

                else -> {
                    store.update { list -> list.filterNot { it.id == id } }
                    serverCopies -= id
                    DomainResult.Success(true)
                }
            }
        }

    override suspend fun invitePanelist(
        id: TalkSubmissionId,
        memberId: MemberId,
        role: PanelRole,
    ): DomainResult<PanelInvite> = conditions.call { invitePanelistIfAllowed(id, memberId, role) }

    override fun observeInvitation(submissionId: TalkSubmissionId): Flow<DomainResult<PanelInvitation>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                flow<DomainResult<PanelInvitation>> {
                    emit(
                        when {
                            session.signedInMemberId == null -> {
                                DomainResult.Failure(DomainError.Unauthorized)
                            }

                            else -> {
                                invitation(submissionId)?.let { DomainResult.Success(it) }
                                    ?: DomainResult.Failure(DomainError.NotFound)
                            }
                        },
                    )
                },
        )

    override suspend fun respondToInvite(
        submissionId: TalkSubmissionId,
        accept: Boolean,
    ): DomainResult<PanelInvitation> = conditions.call { respondToInviteIfAllowed(submissionId, accept) }

    override suspend fun leavePanel(id: TalkSubmissionId): DomainResult<Unit> = conditions.call { leavePanelIfAllowed(id) }

    private fun saveDraftIfAllowed(submission: TalkSubmission): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val existing = find(submission.id)
        if (existing != null && existing.status !is TalkSubmissionStatus.Draft) {
            return DomainResult.Failure(DomainError.Conflict(reason = ALREADY_SUBMITTED))
        }
        if (submission.preferredMonth != existing?.preferredMonth && submission.monthIsClosed()) {
            return DomainResult.Failure(MONTH_CLOSED)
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
        submitError?.let { return DomainResult.Failure(it) }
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
        if (talk.monthIsClosed()) {
            return DomainResult.Failure(MONTH_CLOSED)
        }
        val submitted =
            talk.copy(
                status = TalkSubmissionStatus.Submitted(at = SUBMITTED_AT),
                sync =
                    if (queueSubmits) {
                        SyncStatus.Pending
                    } else {
                        talk.sync
                    },
            )
        replace(submitted)
        serverCopies[submitted.id] = submitted
        return DomainResult.Success(submitted)
    }

    private fun saveChangesIfAllowed(submission: TalkSubmission): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        submission.missingFields().firstOrNull()?.let { missing ->
            return DomainResult.Failure(
                DomainError.Validation(field = missing.fieldName(), reason = "The ${missing.fieldName()} is missing"),
            )
        }
        val existing = find(submission.id) ?: return DomainResult.Failure(DomainError.NotFound)
        val status = existing.status as? TalkSubmissionStatus.Submitted
        if (status == null) {
            return DomainResult.Failure(DomainError.Conflict(reason = "Only a submitted talk can be edited"))
        }
        if (submission.preferredMonth != existing.preferredMonth && submission.monthIsClosed()) {
            return DomainResult.Failure(MONTH_CLOSED)
        }
        val edited = submission.copy(status = status.copy(editedAt = clock.now()), sync = SyncStatus.Synced)
        editError?.let { error ->
            replace(edited.copy(sync = SyncStatus.Failed(error)))
            return DomainResult.Failure(error)
        }
        replace(edited)
        serverCopies[edited.id] = edited
        return DomainResult.Success(edited)
    }

    private fun discardChangeIfAllowed(id: TalkSubmissionId): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val server = serverCopies[id] ?: return DomainResult.Failure(DomainError.NotFound)
        val restored = server.copy(sync = SyncStatus.Synced)
        replace(restored)
        return DomainResult.Success(restored)
    }

    private fun startSubmissionIfAllowed(id: TalkSubmissionId?): DomainResult<SubmissionStart> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val submissions = store.value
        if (id != null) {
            val talk = find(id) ?: return DomainResult.Failure(DomainError.NotFound)
            return DomainResult.Success(SubmissionStart(draft = talk, isReturningSpeaker = submissions.any { it.status !is TalkSubmissionStatus.Draft }))
        }
        val nonDrafts = submissions.filter { it.status !is TalkSubmissionStatus.Draft }
        val isReturningSpeaker = nonDrafts.isNotEmpty()
        // Non-drafts carry no single timestamp (Accepted has none), so the newest is the last one added to the store.
        val previous = nonDrafts.lastOrNull()
        val draft =
            TalkSubmission(
                id = newId(),
                title = "",
                format = TalkFormat.FullSession,
                abstract = "",
                outline = "",
                level = null,
                topics = emptyList(),
                priorSpeaking = previous?.priorSpeaking.orEmpty(),
                isFirstTimeSpeaker = false,
                materialLinks = emptyList(),
                panelists = emptyList(),
                status = TalkSubmissionStatus.Draft(lastSavedAt = Fixtures.fixedNow),
            )
        return DomainResult.Success(SubmissionStart(draft = draft, isReturningSpeaker = isReturningSpeaker))
    }

    private fun reuseAsDraftIfAllowed(id: TalkSubmissionId): DomainResult<TalkSubmission> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val source = find(id) ?: return DomainResult.Failure(DomainError.NotFound)
        return saveDraftIfAllowed(
            source.copy(
                id = newId(),
                panelists = emptyList(),
                ownRole = PanelRole.Panelist,
                preferredMonth = null,
            ),
        )
    }

    private fun TalkSubmission.monthIsClosed(): Boolean = preferredMonth != null && preferredMonth !in openMonths

    private fun invitePanelistIfAllowed(
        id: TalkSubmissionId,
        memberId: MemberId,
        role: PanelRole,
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
        val existing = talk.panelists.firstOrNull { it.member.id == memberId }
        // An invite that failed is replaced by the new one, as the repository's contract says.
        if (existing != null && existing.sync !is SyncStatus.Failed) {
            return DomainResult.Failure(DomainError.Conflict(reason = "This member is already on the panel"))
        }
        val invite =
            PanelInvite(
                member = member.summary(),
                status = PanelInviteStatus.Pending,
                role = role,
                expiresAt = Fixtures.fixedNow + INVITE_LIFETIME,
            )
        replace(talk.copy(panelists = talk.panelists.filter { it.member.id != memberId } + invite))
        return DomainResult.Success(invite)
    }

    private fun respondToInviteIfAllowed(
        submissionId: TalkSubmissionId,
        accept: Boolean,
    ): DomainResult<PanelInvitation> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val invitation = invitation(submissionId) ?: return DomainResult.Failure(DomainError.NotFound)
        if (invitation.myStatus == PanelInviteStatus.Expired) {
            return DomainResult.Failure(DomainError.Validation(field = null, reason = "This invitation has expired"))
        }
        if (invitation.myStatus != PanelInviteStatus.Pending) {
            return DomainResult.Failure(DomainError.Validation(field = null, reason = "This invitation has already been answered"))
        }
        val answer =
            if (accept) {
                PanelInviteStatus.Accepted
            } else {
                PanelInviteStatus.Declined
            }
        val answered =
            invitation.copy(
                myStatus = answer,
                speakers =
                    invitation.speakers.map {
                        if (it.isViewer()) {
                            it.copy(status = answer)
                        } else {
                            it
                        }
                    },
            )
        invitationStore.update { list ->
            list.map {
                if (it.submissionId == submissionId) {
                    answered
                } else {
                    it
                }
            }
        }
        return DomainResult.Success(answered)
    }

    private fun PanelSpeaker.isViewer(): Boolean = member.id == session.signedInMemberId

    private fun invitation(submissionId: TalkSubmissionId): PanelInvitation? = invitationStore.value.firstOrNull { it.submissionId == submissionId }

    private fun leavePanelIfAllowed(id: TalkSubmissionId): DomainResult<Unit> {
        val viewerId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        // A panel the viewer was invited to by someone else is only in the invitations, not in their own submissions.
        val invited = invitation(id) != null
        val talk = find(id)?.takeIf { panel -> panel.panelists.any { it.member.id == viewerId } }
        if (!invited && talk == null) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        invitationStore.update { list -> list.filterNot { it.submissionId == id } }
        if (talk != null) {
            replace(talk.copy(panelists = talk.panelists.filterNot { it.member.id == viewerId }))
        }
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

    private companion object {
        val MONTH_CLOSED = DomainError.Validation(field = "preferredMonth", reason = "Pick a month that is open for talks")
        val SAVED_AT: Instant = Instant.parse("2026-10-31T09:00:00Z")
        val SUBMITTED_AT: Instant = Instant.parse("2026-10-31T09:05:00Z")
        val INVITE_LIFETIME = 5.days
    }
}

private fun TalkField.fieldName(): String = name.replaceFirstChar { it.lowercaseChar() }

private fun List<TalkSubmission>.groupedByStatus(): List<TalkSubmission> =
    withIndex()
        .sortedWith(compareBy({ it.value.status.listRank() }, { -it.index }))
        .map { it.value }

private fun TalkSubmissionStatus.listRank(): Int =
    when (this) {
        is TalkSubmissionStatus.Draft -> 0
        is TalkSubmissionStatus.Submitted -> 1
        is TalkSubmissionStatus.Accepted -> 2
        is TalkSubmissionStatus.Declined -> 3
    }
