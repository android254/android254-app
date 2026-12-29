package ke.kotlinke.android254.core.data.talks

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.paging.CursorRemoteMediator
import ke.kotlinke.android254.core.data.paging.RefreshInvalidatedSources
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.people.toSummaryEntity
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.sync.Resendable
import ke.kotlinke.android254.core.data.write.WriteResult
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.resendWrite
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.SubmissionStart
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.paging.RemoteKeyEntity
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.talks.PanelistEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionDao
import ke.kotlinke.android254.core.local.talks.TalkSubmissionEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionWithRelations
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInviteDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.YearMonth
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * The offline-first [TalkSubmissionRepository]. This file covers the reads, [startSubmission], [saveDraft], [submit],
 * [invitePanelist], the invitation reads and answer, [leavePanel] and the re-send of queued writes ([resendUnsynced]).
 *
 * The submission list pages through [TalkSubmissionsApi] into the cache that it reads, with its topics and panelists
 * joined from Room. Each panelist's member profile and summary are stored with the submission, in the same transaction,
 * so the panelist row has a member to join.
 *
 * [observeSubmission] is cache-then-fetch. [leavePanel] is a Persistent write: the cached submission is deleted once the
 * server confirms the leave.
 *
 * A server reply never overwrites a panelist row that still holds a queued, unsent invite: the queued row is kept, and
 * the submission stays unsynced until nothing is queued.
 *
 * A rejected invite fails only that invite. Its panelist row stays with the error in its failure columns, and the
 * submission's own failure columns are left alone, so the talk stays `Synced` unless its own save or submit was rejected.
 */
class OfflineFirstTalkSubmissionRepository(
    private val talkSubmissionsApi: TalkSubmissionsApi,
    private val talkSubmissionDao: TalkSubmissionDao,
    private val memberDao: MemberDao,
    private val chapterTopicDao: ChapterTopicDao,
    private val remoteKeyDao: RemoteKeyDao,
    private val transactionRunner: DatabaseTransactionRunner,
    /** Stamps the time a draft is saved. */
    private val clock: Clock = Clock.System,
) : TalkSubmissionRepository,
    Resendable {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeMySubmissions(): Flow<PagingData<TalkSubmission>> {
        val sources = RefreshInvalidatedSources { talkSubmissionDao.pagingSource() }
        val pager =
            Pager(
                config = PagingConfig(pageSize = SUBMISSION_PAGE_SIZE),
                remoteMediator =
                    CursorRemoteMediator<TalkSubmissionDto, TalkSubmissionWithRelations>(
                        listKey = SUBMISSIONS_LIST_KEY,
                        remoteKeyDao = remoteKeyDao,
                        transactionRunner = transactionRunner,
                        fetch = { cursor, limit -> talkSubmissionsApi.getMySubmissions(cursor, limit) },
                        storePage = { items, isRefresh -> storeSubmissionPage(items, isRefresh) },
                        onStored = sources::invalidate,
                    ),
                pagingSourceFactory = sources::newSource,
            )
        return channelFlow {
            // A PagingData can be collected only once, so a topic change reloads the source instead of mapping the same pages again.
            launch { chapterTopicDao.observeTopics().drop(1).collect { sources.invalidate() } }
            pager.flow.collect { pages -> send(pages.map { row -> row.toDomain(topicsOf(row)) }) }
        }
    }

    override suspend fun openMonths(): DomainResult<List<YearMonth>> = talkSubmissionsApi.getTalkMonths().toDomainResult { months -> months.items }

    override fun observeSubmission(id: TalkSubmissionId): Flow<DomainResult<TalkSubmission>> =
        cacheThenFetch(
            cached =
                talkSubmissionDao.observeSubmission(id.value).map { row ->
                    row?.toDomain(topicsOf(row))
                },
            fetch = { talkSubmissionsApi.getSubmission(id.value) },
            store = { dto -> storeSubmission(dto) },
        )

    /**
     * Saves a draft under the [WriteStrategy.OfflineFirst] rules. The draft is stored as a `Draft` saved now, unsynced,
     * with its pending `SAVE`, then pushed. The result is read back from the cache.
     */
    override suspend fun saveDraft(submission: TalkSubmission): DomainResult<TalkSubmission> {
        val id = submission.id.value
        val savedAt = clock.now()
        val draft = submission.copy(status = TalkSubmissionStatus.Draft(lastSavedAt = savedAt))
        val result =
            write(
                strategy = WriteStrategy.OfflineFirst,
                localWrite = {
                    val stored = talkSubmissionDao.submission(id)
                    val position = stored?.submission?.position ?: ((talkSubmissionDao.minPosition() ?: 0) - 1)
                    val graph = draft.toLocalDraftRow(position, stored, savedAt)
                    talkSubmissionDao.upsertLocal(graph.submission, graph.topicIds, graph.panelists)
                },
                remotePush = { talkSubmissionsApi.saveSubmission(id, draft.toDto()) },
                onSynced = { dto -> storeSyncedSubmission(dto) },
                onNeedsAttention = { error -> storeFailure(id, error) },
            )
        return result.toTalkResult(id)
    }

    /**
     * Submits a draft under the [WriteStrategy.OfflineFirst] rules. A missing field fails before anything is stored. Otherwise
     * the submission is stored as `Submitted` and unsynced, with its pending `SUBMIT` and a new idempotency key. The
     * last status the server confirmed is kept, so a rejection can put it back: a draft stays a draft, and an already
     * submitted talk stays submitted. A draft the server never confirmed keeps its own draft status. An unsynced save from
     * before is sent first, and a submit with no unsynced save sends only the submit.
     */
    override suspend fun submit(id: TalkSubmissionId): DomainResult<TalkSubmission> {
        val key = id.value
        val stored = talkSubmissionDao.submission(key) ?: return DomainResult.Failure(DomainError.NotFound)
        val draft = stored.toDomain(topicsOf(stored))
        val missing = TalkField.entries.firstOrNull { it in draft.missingFields() }
        if (missing != null) {
            return DomainResult.Failure(DomainError.Validation(field = missing.jsonName(), reason = MISSING_FIELD_REASON))
        }
        val pendingOp = stored.submission.pendingOp
        val hadUnsyncedSave =
            !stored.submission.synced && (pendingOp == PENDING_SAVE || pendingOp == PENDING_SAVE_THEN_SUBMIT)
        val queuedOp =
            if (hadUnsyncedSave) {
                PENDING_SAVE_THEN_SUBMIT
            } else {
                PENDING_SUBMIT
            }
        val idempotencyKey = Uuid.random().toString()
        val submittedAt = clock.now()
        val result =
            write(
                strategy = WriteStrategy.OfflineFirst,
                localWrite = {
                    talkSubmissionDao.upsertLocal(
                        entity =
                            stored.submission.copy(
                                statusType = STATUS_SUBMITTED,
                                statusAt = submittedAt,
                                synced = false,
                                pendingOp = queuedOp,
                                idempotencyKey = idempotencyKey,
                                failedErrorType = null,
                                failedErrorField = null,
                                failedErrorMessage = null,
                                lastSyncedStatusType = stored.submission.lastSyncedStatusType ?: stored.submission.statusType,
                                lastSyncedStatusAt = stored.submission.lastSyncedStatusAt ?: stored.submission.statusAt,
                            ),
                        topicIds = stored.topicIds,
                        panelists = stored.panelists.map { it.panelist },
                    )
                },
                remotePush = {
                    val saved =
                        if (hadUnsyncedSave) {
                            talkSubmissionsApi.saveSubmission(key, draft.toDto())
                        } else {
                            null
                        }
                    when (saved) {
                        is NetworkResult.Failure -> saved
                        else -> talkSubmissionsApi.submit(key, idempotencyKey)
                    }
                },
                onSynced = { dto -> storeSyncedSubmission(dto) },
                onNeedsAttention = { error ->
                    storeFailure(key, error) { row -> row.restoredLastSynced() }
                },
            )
        return result.toTalkResult(key)
    }

    override suspend fun saveChanges(submission: TalkSubmission): DomainResult<TalkSubmission> {
        val id = submission.id.value
        val missing = TalkField.entries.firstOrNull { it in submission.missingFields() }
        if (missing != null) {
            return DomainResult.Failure(DomainError.Validation(field = missing.jsonName(), reason = MISSING_FIELD_REASON))
        }
        val stored = talkSubmissionDao.submission(id) ?: return DomainResult.Failure(DomainError.NotFound)
        val editedAt = clock.now()
        if (stored.submission.statusType != STATUS_SUBMITTED) {
            return DomainResult.Failure(DomainError.Conflict(reason = NOT_SUBMITTED_REASON))
        }
        val edited =
            submission.copy(
                status = TalkSubmissionStatus.Submitted(at = checkNotNull(stored.submission.statusAt), editedAt = editedAt),
            )
        val result =
            write(
                strategy = WriteStrategy.OfflineFirst,
                localWrite = {
                    val graph = edited.toLocalEditRow(stored, editedAt)
                    talkSubmissionDao.upsertLocal(graph.submission, graph.topicIds, graph.panelists)
                },
                remotePush = { talkSubmissionsApi.saveSubmission(id, edited.toDto()) },
                onSynced = { dto -> storeSyncedSubmission(dto) },
                onNeedsAttention = { error -> storeFailure(id, error) },
            )
        return result.toTalkResult(id)
    }

    override suspend fun discardChange(id: TalkSubmissionId): DomainResult<TalkSubmission> =
        when (val reply = talkSubmissionsApi.getSubmission(id.value)) {
            is NetworkResult.Success -> {
                storeSyncedSubmission(reply.value)
                val row = checkNotNull(talkSubmissionDao.submission(id.value)) { "Submission ${id.value} was not cached after a discard" }
                DomainResult.Success(row.toDomain(topicsOf(row)))
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(reply.error.toDomainError())
            }
        }

    /**
     * Starts a submission under the rules of [TalkSubmissionRepository.startSubmission]. The first page of the viewer's
     * submissions is refreshed into the cache. A failed refresh still answers from the cache, unless the failure is
     * `Unauthorized` or nothing is cached. With an [id], the cached talk with that ID is returned, or `NotFound`.
     *
     * A new draft is not stored: it is saved when the viewer first saves it.
     */
    override suspend fun startSubmission(id: TalkSubmissionId?): DomainResult<SubmissionStart> {
        val refreshError = refreshFirstPage()
        val rows = talkSubmissionDao.allByPosition()
        if (refreshError != null && (refreshError == DomainError.Unauthorized || rows.isEmpty())) {
            return DomainResult.Failure(refreshError)
        }
        val isReturningSpeaker = rows.any { it.submission.statusType != STATUS_DRAFT }
        if (id != null) {
            val row = rows.firstOrNull { it.submission.id == id.value } ?: return DomainResult.Failure(DomainError.NotFound)
            val topics = topicsById(row.topicIds)
            return DomainResult.Success(SubmissionStart(draft = row.toDomain(topics), isReturningSpeaker = isReturningSpeaker))
        }
        val previous = rows.firstOrNull { it.submission.statusType != STATUS_DRAFT }
        val draft =
            TalkSubmission(
                id = TalkSubmissionId(Uuid.random().toString()),
                title = "",
                format = TalkFormat.FullSession,
                abstract = "",
                outline = "",
                level = null,
                topics = emptyList(),
                priorSpeaking = previous?.submission?.priorSpeaking.orEmpty(),
                isFirstTimeSpeaker = false,
                materialLinks = emptyList(),
                panelists = emptyList(),
                status = TalkSubmissionStatus.Draft(lastSavedAt = clock.now()),
            )
        return DomainResult.Success(SubmissionStart(draft = draft, isReturningSpeaker = isReturningSpeaker))
    }

    override suspend fun reuseAsDraft(id: TalkSubmissionId): DomainResult<TalkSubmission> {
        val row = talkSubmissionDao.submission(id.value) ?: return DomainResult.Failure(DomainError.NotFound)
        val source = row.toDomain(topicsById(row.topicIds))
        return saveDraft(
            source.copy(
                id = TalkSubmissionId(Uuid.random().toString()),
                panelists = emptyList(),
                ownRole = PanelRole.Panelist,
                preferredMonth = null,
            ),
        )
    }

    override suspend fun delete(id: TalkSubmissionId): DomainResult<Boolean> {
        val result =
            write(
                strategy = WriteStrategy.Persistent,
                remotePush = { talkSubmissionsApi.deleteSubmission(id.value) },
                onSynced = { talkSubmissionDao.delete(id.value) },
                onNeedsAttention = { error ->
                    if (error == DomainError.NotFound) {
                        talkSubmissionDao.delete(id.value)
                    }
                },
            )
        return when {
            result is WriteResult.NeedsAttention && result.error == DomainError.NotFound -> DomainResult.Success(true)
            else -> result.toDomainResult().map { true }
        }
    }

    /**
     * Emits the viewer's invitation, fetched each time the flow is collected. Nothing is cached, so a failed fetch arrives as
     * the mapped failure: `NotFound` when the viewer isn't invited, `Network` when the server can't be reached.
     */
    override fun observeInvitation(submissionId: TalkSubmissionId): Flow<DomainResult<PanelInvitation>> =
        flow {
            when (val result = talkSubmissionsApi.getPanelInvitation(submissionId.value)) {
                is NetworkResult.Success -> {
                    val invitation = result.value.toDomain(topicsById(result.value.topicIds))
                    emit(DomainResult.Success(invitation))
                }

                is NetworkResult.Failure -> {
                    emit(DomainResult.Failure(result.error.toDomainError()))
                }
            }
        }

    /**
     * Answers the viewer's invitation under the [WriteStrategy.Persistent] rules: the answer is sent and nothing is stored.
     * A `409` from the server means the invitation has expired or was already answered, so it is a `Validation` failure
     * rather than a `Conflict`.
     */
    override suspend fun respondToInvite(
        submissionId: TalkSubmissionId,
        accept: Boolean,
    ): DomainResult<PanelInvitation> {
        val result =
            write(
                strategy = WriteStrategy.Persistent,
                remotePush = { talkSubmissionsApi.respondToPanelInvite(submissionId.value, accept) },
                onSynced = {},
                onNeedsAttention = {},
            )
        return when (result) {
            is WriteResult.Synced -> DomainResult.Success(result.value.toDomain(topicsById(result.value.topicIds)))
            is WriteResult.NeedsAttention -> DomainResult.Failure(result.error.answerError())
            WriteResult.Pending -> DomainResult.Failure(DomainError.Network)
        }
    }

    /**
     * Invites a member to a panel under the [WriteStrategy.OfflineFirst] rules. The checks return before anything is stored.
     * The invite is stored as a `Pending` panelist with its own key, and the submission is marked unsynced. It is then
     * pushed. The server's reply replaces the panelist row and clears its key. A rejected invite keeps its row with the
     * failure stored on it, and the submission's own sync is unchanged.
     *
     * Inviting a member whose earlier invite failed replaces that row with a new `Pending` invite and a new key.
     *
     * Returns `Success` with the invite, whose status is `Pending` when it is still queued. Returns `Failure` with the
     * error when the server rejects it.
     */
    override suspend fun invitePanelist(
        id: TalkSubmissionId,
        memberId: MemberId,
        role: PanelRole,
    ): DomainResult<PanelInvite> {
        val submissionId = id.value
        val stored = talkSubmissionDao.submission(submissionId) ?: return DomainResult.Failure(DomainError.NotFound)
        if (stored.submission.format != TalkFormat.Panel.name) {
            return DomainResult.Failure(DomainError.Validation(field = "panelists", reason = NOT_A_PANEL_REASON))
        }
        if (memberDao.summary(memberId.value) == null) {
            return DomainResult.Failure(DomainError.Validation(field = "memberId", reason = MEMBER_NOT_CACHED_REASON))
        }
        val inviteKey = Uuid.random().toString()
        val result =
            write(
                strategy = WriteStrategy.OfflineFirst,
                localWrite = {
                    val others = stored.panelists.map { it.panelist }.filter { it.memberId != memberId.value }
                    val position = (others.maxOfOrNull { it.position } ?: -1) + 1
                    val invite =
                        PanelistEntity(
                            submissionId = submissionId,
                            memberId = memberId.value,
                            role = role.name,
                            status = PanelInviteStatus.Pending.name,
                            // Null until the server sends the invite and dates it.
                            expiresAt = null,
                            position = position,
                            pendingInviteKey = inviteKey,
                            failedErrorType = null,
                            failedErrorField = null,
                            failedErrorMessage = null,
                        )
                    talkSubmissionDao.upsertLocal(
                        entity = stored.submission.copy(synced = false),
                        topicIds = stored.topicIds,
                        panelists = others + invite,
                    )
                },
                remotePush = { talkSubmissionsApi.invitePanelist(submissionId, memberId.value, role.toDto(), inviteKey) },
                onSynced = { dto -> storeInviteReply(submissionId, dto) },
                onNeedsAttention = { error -> storeInviteFailure(submissionId, memberId.value, error) },
            )
        return when (result) {
            is WriteResult.Synced, WriteResult.Pending -> {
                val row = checkNotNull(talkSubmissionDao.submission(submissionId)) { "Submission $submissionId was not cached" }
                val panelist = row.panelists.first { it.panelist.memberId == memberId.value }
                DomainResult.Success(panelist.toDomain())
            }

            is WriteResult.NeedsAttention -> {
                DomainResult.Failure(result.error)
            }
        }
    }

    /**
     * Re-sends every unsynced submission, in list order, with the stored keys. A talk's own save or submit that the server
     * rejected is not sent again, so it doesn't retry forever; a row whose change was rejected still has its queued invites
     * sent. Once a talk has a server-confirmed version and no save or submit is still queued, every queued invite that
     * hasn't failed is sent. A failed invite is never re-sent, and the other invites on the same talk still are. An invite
     * the server rejects on a re-send fails only that invite.
     */
    override suspend fun resendUnsynced() {
        for (row in talkSubmissionDao.unsynced()) {
            resendRow(row)
        }
    }

    /**
     * Re-sends one unsynced row. Its pending save or submit goes first, unless the talk's own change was rejected. Its queued
     * invites follow only when the talk has a server-confirmed version and no save or submit is still queued.
     */
    private suspend fun resendRow(row: TalkSubmissionWithRelations) {
        val submissionId = row.submission.id
        if (row.submission.failedErrorType == null) {
            resendPendingWrite(row)
        }
        val current = talkSubmissionDao.submission(submissionId) ?: return
        val writeQueued = current.submission.pendingOp != null && current.submission.failedErrorType == null
        if (writeQueued || current.submission.lastSyncedStatusType == null) {
            return
        }
        current.panelists
            .map { it.panelist }
            .filter { it.pendingInviteKey != null && it.failedErrorType == null }
            .forEach { invite -> resendInvite(submissionId, invite) }
    }

    /**
     * Re-sends the row's pending save or submit. A submit sends the draft first only when a save was queued before it, as
     * the original submit does, then the submit with its stored key. The outcome is stored on the row by the write's callbacks.
     */
    private suspend fun resendPendingWrite(row: TalkSubmissionWithRelations) {
        val entity = row.submission
        val submissionId = entity.id
        val pendingOp = entity.pendingOp ?: return
        when (pendingOp) {
            PENDING_SAVE -> {
                val draft = row.toDomain(topicsOf(row))
                resendWrite(
                    remotePush = { talkSubmissionsApi.saveSubmission(submissionId, draft.toDto()) },
                    onSynced = { dto -> storeSyncedSubmission(dto) },
                    onNeedsAttention = { error -> storeFailure(submissionId, error) },
                )
            }

            PENDING_SUBMIT, PENDING_SAVE_THEN_SUBMIT -> {
                val key = checkNotNull(entity.idempotencyKey) { "Submission $submissionId is queued without a key" }
                val saveFirst = entity.pendingOp == PENDING_SAVE_THEN_SUBMIT
                val draft =
                    row.toDomain(topicsOf(row)).copy(
                        status = TalkSubmissionStatus.Draft(lastSavedAt = checkNotNull(entity.lastSyncedStatusAt)),
                    )
                resendWrite(
                    remotePush = {
                        val saved =
                            if (saveFirst) {
                                talkSubmissionsApi.saveSubmission(submissionId, draft.toDto())
                            } else {
                                null
                            }
                        when (saved) {
                            is NetworkResult.Failure -> saved
                            else -> talkSubmissionsApi.submit(submissionId, key)
                        }
                    },
                    onSynced = { dto -> storeSyncedSubmission(dto) },
                    onNeedsAttention = { error ->
                        storeFailure(submissionId, error) { change -> change.restoredLastSynced() }
                    },
                )
            }

            PENDING_EDIT -> {
                val edited = row.toDomain(topicsOf(row))
                resendWrite(
                    remotePush = { talkSubmissionsApi.saveSubmission(submissionId, edited.toDto()) },
                    onSynced = { dto -> storeSyncedSubmission(dto) },
                    onNeedsAttention = { error -> storeFailure(submissionId, error) },
                )
            }

            else -> {
                error("Unknown pending operation ${entity.pendingOp}")
            }
        }
    }

    /** Re-sends one queued invite with its stored key. */
    private suspend fun resendInvite(
        submissionId: String,
        invite: PanelistEntity,
    ) {
        val key = checkNotNull(invite.pendingInviteKey)
        resendWrite(
            remotePush = {
                talkSubmissionsApi.invitePanelist(submissionId, invite.memberId, PanelRole.valueOf(invite.role).toDto(), key)
            },
            onSynced = { dto -> storeInviteReply(submissionId, dto) },
            onNeedsAttention = { error -> storeInviteFailure(submissionId, invite.memberId, error) },
        )
    }

    /**
     * Stores the server's reply to a queued invite: the invited member and their summary first, then the panelist row with
     * the reply's status and no key. The submission is synced once nothing else is queued and its own change was not rejected,
     * so a reply to an invite never clears the talk's own failure.
     */
    private suspend fun storeInviteReply(
        submissionId: String,
        dto: PanelInviteDto,
    ) {
        val stored = talkSubmissionDao.submission(submissionId) ?: return
        val member = dto.member.toEntities()
        val summary = dto.member.toSummaryEntity()
        val status = dto.status.toDomain().name
        val role = dto.role.toDomain().name
        transactionRunner.inTransaction {
            memberDao.upsertMember(member.member, member.links, member.tags, member.chapterIds, member.topicIds)
            memberDao.upsertSummaries(listOf(summary))
            val panelists =
                stored.panelists.map { it.panelist }.map { panelist ->
                    if (panelist.memberId == dto.member.id) {
                        panelist.copy(status = status, role = role, expiresAt = dto.expiresAt, pendingInviteKey = null)
                    } else {
                        panelist
                    }
                }
            talkSubmissionDao.upsertLocal(
                entity = stored.submission.copy(synced = isSettled(stored.submission, panelists)),
                topicIds = stored.topicIds,
                panelists = panelists,
            )
        }
    }

    /**
     * Removes the viewer from a panel under the Persistent rules. The cached submission is deleted once the server confirms
     * the leave.
     */
    override suspend fun leavePanel(id: TalkSubmissionId): DomainResult<Unit> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { talkSubmissionsApi.leavePanel(id.value) },
            onSynced = { talkSubmissionDao.delete(id.value) },
            onNeedsAttention = {},
        ).toDomainResult()

    /**
     * Stores the server's copy of a queued change as synced, with its panelists and their members, in one transaction.
     * [TalkSubmissionDao.upsertLocal] is used because the stored row is still unsynced when this runs.
     */
    private suspend fun storeSyncedSubmission(dto: TalkSubmissionDto) {
        val stored = talkSubmissionDao.submission(dto.id)
        val position = stored?.submission?.position ?: ((talkSubmissionDao.maxPosition() ?: -1) + 1)
        val rows = dto.toEntities(position)
        val queuedInvites =
            stored
                ?.panelists
                ?.map { it.panelist }
                ?.filter { it.pendingInviteKey != null }
                .orEmpty()
        val queuedIds = queuedInvites.map { it.memberId }.toSet()
        val panelists = queuedInvites + rows.graph.panelists.filter { it.memberId !in queuedIds }
        transactionRunner.inTransaction {
            storeMembers(listOf(rows))
            talkSubmissionDao.upsertLocal(
                entity = rows.graph.submission.copy(synced = isSettled(rows.graph.submission, panelists)),
                topicIds = rows.graph.topicIds,
                panelists = panelists,
            )
        }
    }

    /**
     * Keeps the cached fields of [id] and stores the failure of its queued change. [change] first adjusts the row, such as
     * putting a rejected submit's status back to its last server-confirmed status.
     */
    private suspend fun storeFailure(
        id: String,
        error: DomainError,
        change: (TalkSubmissionEntity) -> TalkSubmissionEntity = { it },
    ) {
        val stored = talkSubmissionDao.submission(id) ?: return
        val columns = error.toColumns()
        talkSubmissionDao.upsertLocal(
            entity =
                change(stored.submission).copy(
                    failedErrorType = columns.type,
                    failedErrorField = columns.field,
                    failedErrorMessage = columns.message,
                ),
            topicIds = stored.topicIds,
            panelists = stored.panelists.map { it.panelist },
        )
    }

    /**
     * Stores the failure of one queued invite. The panelist row for [memberId] is kept, its key is cleared and the error is
     * written to its failure columns. The submission's own failure columns are left alone, and it is synced once nothing
     * else is queued.
     */
    private suspend fun storeInviteFailure(
        submissionId: String,
        memberId: String,
        error: DomainError,
    ) {
        val stored = talkSubmissionDao.submission(submissionId) ?: return
        val columns = error.toColumns()
        val panelists =
            stored.panelists.map { it.panelist }.map { panelist ->
                if (panelist.memberId == memberId) {
                    panelist.copy(
                        pendingInviteKey = null,
                        failedErrorType = columns.type,
                        failedErrorField = columns.field,
                        failedErrorMessage = columns.message,
                    )
                } else {
                    panelist
                }
            }
        talkSubmissionDao.upsertLocal(
            entity = stored.submission.copy(synced = isSettled(stored.submission, panelists)),
            topicIds = stored.topicIds,
            panelists = panelists,
        )
    }

    /**
     * Maps a save's outcome to the result. Synced and pending both read the cached row, so the caller sees what the
     * list shows: `sync` is `Synced` or `Pending`. A rejection is a failure.
     */
    private suspend fun WriteResult<TalkSubmissionDto>.toTalkResult(id: String): DomainResult<TalkSubmission> =
        when (this) {
            is WriteResult.Synced, WriteResult.Pending -> {
                val row = checkNotNull(talkSubmissionDao.submission(id)) { "Submission $id was not cached after a save" }
                DomainResult.Success(row.toDomain(topicsOf(row)))
            }

            is WriteResult.NeedsAttention -> {
                DomainResult.Failure(error)
            }
        }

    /** The cached topics that [row] links to, by ID. */
    private suspend fun topicsOf(row: TalkSubmissionWithRelations): Map<String, TopicEntity> = topicsById(row.topicIds)

    /** The cached topics with [ids], by ID. An ID that isn't cached is left out. */
    private suspend fun topicsById(ids: List<String>): Map<String, TopicEntity> = chapterTopicDao.topicsByIds(ids).associateBy { it.id }

    /**
     * Refreshes the first page of the viewer's submissions into the cache, as the list's refresh does: the page and its
     * next cursor are stored in one transaction. Returns the failure, or null when the page was stored.
     */
    private suspend fun refreshFirstPage(): DomainError? =
        when (val result = talkSubmissionsApi.getMySubmissions(cursor = null, limit = SUBMISSION_PAGE_SIZE)) {
            is NetworkResult.Success -> {
                transactionRunner.inTransaction {
                    storeSubmissionPage(result.value.items, isRefresh = true)
                    remoteKeyDao.upsert(RemoteKeyEntity(listKey = SUBMISSIONS_LIST_KEY, nextCursor = result.value.nextCursor))
                }
                null
            }

            is NetworkResult.Failure -> {
                result.error.toDomainError()
            }
        }

    /**
     * Stores one page of submissions with their panelists' members. A refresh replaces the list; any other page is
     * appended after the current last position. The mediator runs this inside its own transaction.
     */
    private suspend fun storeSubmissionPage(
        items: List<TalkSubmissionDto>,
        isRefresh: Boolean,
    ) {
        val base =
            if (isRefresh) {
                0
            } else {
                (talkSubmissionDao.maxPosition() ?: -1) + 1
            }
        val rows = items.mapIndexed { index, dto -> dto.toEntities(base + index) }
        storeMembers(rows)
        val graphs = rows.map { it.graph }
        if (isRefresh) {
            talkSubmissionDao.replaceFirstPageFromServer(graphs)
        } else {
            talkSubmissionDao.appendPageFromServer(graphs)
        }
    }

    /**
     * Stores one fetched submission. It keeps its cached position, or goes to the end of the list when it isn't cached.
     * The members and the row are written in one transaction.
     */
    private suspend fun storeSubmission(dto: TalkSubmissionDto) {
        val position = talkSubmissionDao.submission(dto.id)?.submission?.position ?: ((talkSubmissionDao.maxPosition() ?: -1) + 1)
        val rows = dto.toEntities(position)
        transactionRunner.inTransaction {
            storeMembers(listOf(rows))
            talkSubmissionDao.upsertFromServer(listOf(rows.graph))
        }
    }

    /** Stores the panel members' profiles and summaries, so the panelist rows have a member to join. */
    private suspend fun storeMembers(rows: List<TalkSubmissionRows>) {
        rows.forEach { row ->
            row.members.forEach { graph ->
                memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
            }
        }
        val summaries = rows.flatMap { it.summaries }
        if (summaries.isNotEmpty()) {
            memberDao.upsertSummaries(summaries)
        }
    }

    private companion object {
        const val SUBMISSION_PAGE_SIZE = 20
        const val SUBMISSIONS_LIST_KEY = "talk_submissions"
        const val MISSING_FIELD_REASON = "Required to submit"
        const val NOT_SUBMITTED_REASON = "Only a submitted talk can be edited"
        const val NOT_A_PANEL_REASON = "Only a panel takes panelists"
        const val MEMBER_NOT_CACHED_REASON = "Member not found"
    }
}

/**
 * Puts the row's status back to the last one the server confirmed, which a rejected submit leaves in place. Every submit
 * stores one before it is sent, so there is always a status to restore.
 */
private fun TalkSubmissionEntity.restoredLastSynced(): TalkSubmissionEntity =
    copy(
        statusType = checkNotNull(lastSyncedStatusType) { "Submission $id has no synced status to restore" },
        statusAt = lastSyncedStatusAt,
    )

/**
 * A submission is synced when none of its own writes is queued, its own save or submit was not rejected, and no panelist
 * invite is waiting to be sent. A failed invite is not queued, so it doesn't hold the submission back, and a failed
 * panelist never makes the talk unsynced.
 */
private fun isSettled(
    submission: TalkSubmissionEntity,
    panelists: List<PanelistEntity>,
): Boolean =
    submission.pendingOp == null &&
        submission.failedErrorType == null &&
        panelists.none { it.pendingInviteKey != null }

/**
 * Maps a failed answer to an invitation. The server's `409` means the invitation has expired or was already answered, so a
 * `Conflict` becomes a `Validation` with no field.
 */
private fun DomainError.answerError(): DomainError =
    if (this is DomainError.Conflict) {
        DomainError.Validation(field = null, reason = reason ?: "This invitation has expired or was already answered")
    } else {
        this
    }

/** The name a missing field is reported under, as the API sends it. */
private fun TalkField.jsonName(): String =
    when (this) {
        TalkField.Title -> "title"

        TalkField.Abstract -> "abstract"

        TalkField.Outline -> "outline"

        TalkField.Level -> "level"

        TalkField.Topics -> "topicIds"

        TalkField.Panelists -> "panelists"

        // The contract leaves this name open (open questions); it follows the camelCase pattern of the other names.
        TalkField.Moderator -> "moderator"

        TalkField.PreferredMonth -> "preferredMonth"
    }
