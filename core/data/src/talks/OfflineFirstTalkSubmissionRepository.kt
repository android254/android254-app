package ke.kotlinke.android254.core.data.talks

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.paging.CursorRemoteMediator
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.write.WriteResult
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.paging.RemoteKeyDao
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionDao
import ke.kotlinke.android254.core.local.talks.TalkSubmissionWithRelations
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionsApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/**
 * The offline-first [TalkSubmissionRepository]. This file covers the reads, [saveDraft] and [leavePanel]. The submit and
 * invite writes are queued in later tasks.
 *
 * The submission list pages through [TalkSubmissionsApi] into the cache that it reads, with its topics and panelists
 * joined from Room. Each panelist's member profile and summary are stored with the submission, in the same transaction,
 * so the panelist row has a member to join.
 *
 * [observeSubmission] is cache-then-fetch. [leavePanel] is a Persistent write: the cached submission is deleted once the
 * server confirms the leave.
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
) : TalkSubmissionRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeMySubmissions(): Flow<PagingData<TalkSubmission>> =
        combine(
            Pager(
                config = PagingConfig(pageSize = SUBMISSION_PAGE_SIZE),
                remoteMediator =
                    CursorRemoteMediator<TalkSubmissionDto, TalkSubmissionWithRelations>(
                        listKey = SUBMISSIONS_LIST_KEY,
                        remoteKeyDao = remoteKeyDao,
                        transactionRunner = transactionRunner,
                        fetch = { cursor, limit -> talkSubmissionsApi.getMySubmissions(cursor, limit) },
                        storePage = { items, isRefresh -> storeSubmissionPage(items, isRefresh) },
                    ),
                pagingSourceFactory = { talkSubmissionDao.pagingSource() },
            ).flow,
            chapterTopicDao.observeTopics(),
        ) { pages, topics ->
            val topicsById = topics.associateBy { it.id }
            pages.map { row -> row.toDomain(topicsById) }
        }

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

    override suspend fun submit(id: TalkSubmissionId): DomainResult<TalkSubmission> = TODO("Task 24")

    override suspend fun invitePanelist(
        id: TalkSubmissionId,
        memberId: MemberId,
    ): DomainResult<PanelInvite> = TODO("Task 25")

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
        val position = talkSubmissionDao.submission(dto.id)?.submission?.position ?: ((talkSubmissionDao.maxPosition() ?: -1) + 1)
        val rows = dto.toEntities(position)
        transactionRunner.inTransaction {
            storeMembers(listOf(rows))
            talkSubmissionDao.upsertLocal(rows.graph.submission, rows.graph.topicIds, rows.graph.panelists)
        }
    }

    /** Keeps the cached fields of [id] and stores the failure of its queued change. */
    private suspend fun storeFailure(
        id: String,
        error: DomainError,
    ) {
        val stored = talkSubmissionDao.submission(id) ?: return
        val columns = error.toColumns()
        talkSubmissionDao.upsertLocal(
            entity =
                stored.submission.copy(
                    failedErrorType = columns.type,
                    failedErrorField = columns.field,
                    failedErrorMessage = columns.message,
                ),
            topicIds = stored.topicIds,
            panelists = stored.panelists.map { it.panelist },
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
    private suspend fun topicsOf(row: TalkSubmissionWithRelations): Map<String, TopicEntity> = chapterTopicDao.topicsByIds(row.topicIds).associateBy { it.id }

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
                memberDao.upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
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
    }
}
