package ke.kotlinke.android254.core.data.talks

import androidx.paging.cachedIn
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeTalkSubmissionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitItems
import ke.kotlinke.android254.core.data.support.awaitPresented
import ke.kotlinke.android254.core.data.support.awaitRefreshFailure
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.local.talks.TalkSubmissionEntity
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInviteDto
import ke.kotlinke.android254.core.network.talks.PanelRoleDto
import ke.kotlinke.android254.core.network.talks.TalkMonthsDto
import ke.kotlinke.android254.core.network.talks.TalkSlotDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionStatusDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.talks.PanelInviteStatus as PanelInviteStatusDto
import ke.kotlinke.android254.core.network.talks.TalkFormat as TalkFormatDto
import ke.kotlinke.android254.core.network.talks.TalkLevel as TalkLevelDto

/** The expiry the server dates an invite with. */
private val INVITE_EXPIRY = Instant.parse("2026-11-07T09:00:00Z")

class OfflineFirstTalkSubmissionRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val talkSubmissionsApi = FakeTalkSubmissionsApi()
    private val repository =
        OfflineFirstTalkSubmissionRepository(
            talkSubmissionsApi = talkSubmissionsApi,
            talkSubmissionDao = database.talkSubmissionDao(),
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun draftSubmittedAcceptedAndPanelSubmissionsReadBackAsTheServerSentThem() =
        runTest {
            database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = "top_compose", name = "Compose")))
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                submissionDto(
                                    "tsb_draft",
                                    level = null,
                                    status = TalkSubmissionStatusDto.Draft(at("2026-02-01T00:00:00Z")),
                                    topicIds = listOf("top_compose"),
                                ),
                                submissionDto(
                                    "tsb_submitted",
                                    status = TalkSubmissionStatusDto.Submitted(at("2026-02-02T00:00:00Z")),
                                ),
                                submissionDto(
                                    "tsb_accepted",
                                    status = TalkSubmissionStatusDto.Accepted(submittedAt = at("2026-02-04T00:00:00Z")),
                                    materialLinks = listOf("https://a.example/slides", "https://b.example/notes"),
                                ),
                                submissionDto(
                                    "tsb_panel",
                                    format = TalkFormatDto.PANEL,
                                    status = TalkSubmissionStatusDto.Submitted(at("2026-02-03T00:00:00Z")),
                                    panelists = listOf(PanelInviteDto(member = memberDto("mem_07"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
                                ),
                            ),
                        nextCursor = null,
                    ),
                ),
            )

            val submissions = repository.observeMySubmissions().awaitItems(4)

            val draft = submissions.single { it.id == TalkSubmissionId("tsb_draft") }
            assertEquals(TalkSubmissionStatus.Draft(at("2026-02-01T00:00:00Z")), draft.status)
            assertEquals(null, draft.level)
            assertEquals(listOf(Topic(TopicId("top_compose"), "Compose")), draft.topics)
            assertEquals(SyncStatus.Synced, draft.sync)

            val submitted = submissions.single { it.id == TalkSubmissionId("tsb_submitted") }
            assertEquals(TalkSubmissionStatus.Submitted(at("2026-02-02T00:00:00Z")), submitted.status)
            assertEquals(TalkLevel.Intermediate, submitted.level)

            val accepted = submissions.single { it.id == TalkSubmissionId("tsb_accepted") }
            assertEquals(TalkSubmissionStatus.Accepted(submittedAt = at("2026-02-04T00:00:00Z")), accepted.status)
            assertEquals(listOf("https://a.example/slides", "https://b.example/notes"), accepted.materialLinks)

            val panel = submissions.single { it.id == TalkSubmissionId("tsb_panel") }
            assertEquals(TalkFormat.Panel, panel.format)
            assertEquals(
                listOf(PanelInvite(member = memberSummary("mem_07"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = INVITE_EXPIRY)),
                panel.panelists,
            )
        }

    @Test
    fun aTopicChangeUpdatesAListThatIsAlreadyShowing() =
        runTest {
            database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = "top_compose", name = "Compose")))
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(submissionDto("tsb_1", topicIds = listOf("top_compose"))), nextCursor = null)),
            )
            var renamed = false

            val shown =
                repository.observeMySubmissions().awaitPresented { list ->
                    val names = list.items.flatMap { talk -> talk.topics.map { it.name } }
                    if (names == listOf("Compose") && !renamed) {
                        renamed = true
                        runBlocking { database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = "top_compose", name = "Jetpack Compose"))) }
                    }
                    names == listOf("Jetpack Compose")
                }

            assertEquals(listOf("tsb_1"), shown.items.map { it.id.value })
        }

    @Test
    fun pagesArriveInServerOrder() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(submissionDto("tsb_1"), submissionDto("tsb_2")), nextCursor = "c2")),
            )
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(submissionDto("tsb_3")), nextCursor = null)),
            )

            val ids = repository.observeMySubmissions().awaitItems(3).map { it.id.value }

            assertEquals(listOf("tsb_1", "tsb_2", "tsb_3"), ids)
        }

    @Test
    fun observeMySubmissionsGroupsByStatus() =
        runTest {
            val page =
                PageDto(
                    items =
                        listOf(
                            submissionDto("tsb_draft", status = TalkSubmissionStatusDto.Draft(at("2026-02-01T00:00:00Z"))),
                            submissionDto("tsb_submitted", status = TalkSubmissionStatusDto.Submitted(at("2026-02-02T00:00:00Z"))),
                            submissionDto("tsb_accepted", status = TalkSubmissionStatusDto.Accepted(at("2026-02-03T00:00:00Z"))),
                            submissionDto("tsb_declined", status = TalkSubmissionStatusDto.Declined(at("2026-02-04T00:00:00Z"))),
                        ),
                    nextCursor = null,
                )
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(NetworkResult.Success(page))

            val ids = repository.observeMySubmissions().awaitItems(4).map { it.id.value }

            assertEquals(listOf("tsb_draft", "tsb_submitted", "tsb_accepted", "tsb_declined"), ids)
        }

    @Test
    fun openMonthsReturnsTheMonthsTheServerOffers() =
        runTest {
            val months = listOf(YearMonth(2027, 3), YearMonth(2027, 4))
            talkSubmissionsApi.getTalkMonthsReplies.enqueue(NetworkResult.Success(TalkMonthsDto(months)))

            assertEquals(DomainResult.Success(months), repository.openMonths())
        }

    @Test
    fun openMonthsFailsWithNetworkWhenTheServerCannotBeReached() =
        runTest {
            talkSubmissionsApi.getTalkMonthsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.openMonths())
        }

    @Test
    fun aGuestsFirstLoadFailsWithUnauthorized() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val failure = assertIs<DomainException>(repository.observeMySubmissions().awaitRefreshFailure())

            assertEquals(DomainError.Unauthorized, failure.error)
        }

    @Test
    fun aCachedSubmissionIsEmittedThenTheFetchedOne() =
        runTest {
            database.talkSubmissionDao().upsertFromServer(listOf(submissionDto("tsb_1", title = "Old title").toEntities(0).graph))
            talkSubmissionsApi.getSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_1", title = "New title")),
            )

            val emissions = repository.observeSubmission(TalkSubmissionId("tsb_1")).take(2).toList()

            assertEquals(
                listOf("Old title", "New title"),
                emissions.map { (it as DomainResult.Success).value.title },
            )
        }

    @Test
    fun aMissingSubmissionWithNoCacheFailsWithNotFound() =
        runTest {
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.observeSubmission(TalkSubmissionId("tsb_missing")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun aQueuedChangeReadsAsPendingAndARejectedOneAsFailed() =
        runTest {
            val dao = database.talkSubmissionDao()
            dao.upsertLocal(localRow("tsb_pending", synced = false), topicIds = emptyList(), panelists = emptyList())
            dao.upsertLocal(
                localRow(
                    "tsb_rejected",
                    synced = false,
                    failedErrorType = "Validation",
                    failedErrorField = "title",
                    failedErrorMessage = "Too short",
                ),
                topicIds = emptyList(),
                panelists = emptyList(),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val pending = repository.observeSubmission(TalkSubmissionId("tsb_pending")).first()
            val rejected = repository.observeSubmission(TalkSubmissionId("tsb_rejected")).first()

            assertEquals(SyncStatus.Pending, (pending as DomainResult.Success).value.sync)
            assertEquals(
                SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")),
                (rejected as DomainResult.Success).value.sync,
            )
        }

    @Test
    fun aPanelsInvitesReadAsPendingFailedOrSynced() =
        runTest {
            val rows =
                submissionDto(
                    "tsb_panel",
                    format = TalkFormatDto.PANEL,
                    panelists =
                        listOf(
                            PanelInviteDto(member = memberDto("mem_queued"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING),
                            PanelInviteDto(member = memberDto("mem_rejected"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING),
                            PanelInviteDto(member = memberDto("mem_plain"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING),
                        ),
                ).toEntities(0)
            database.memberDao().upsertSummaries(rows.summaries)
            val panelists =
                rows.graph.panelists.map { panelist ->
                    when (panelist.memberId) {
                        "mem_queued" -> {
                            panelist.copy(pendingInviteKey = "key-mem_queued")
                        }

                        "mem_rejected" -> {
                            panelist.copy(
                                failedErrorType = "Validation",
                                failedErrorField = "memberId",
                                failedErrorMessage = "Not invitable",
                            )
                        }

                        else -> {
                            panelist
                        }
                    }
                }
            database.talkSubmissionDao().upsertFromServer(listOf(rows.graph.copy(panelists = panelists)))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val panel = (repository.observeSubmission(TalkSubmissionId("tsb_panel")).first() as DomainResult.Success).value

            assertEquals(
                listOf(
                    SyncStatus.Pending,
                    SyncStatus.Failed(DomainError.Validation(field = "memberId", reason = "Not invitable")),
                    SyncStatus.Synced,
                ),
                panel.panelists.map { it.sync },
            )
        }

    @Test
    fun leavingAPanelRemovesItFromTheCache() =
        runTest {
            database.talkSubmissionDao().upsertFromServer(
                listOf(submissionDto("tsb_panel", format = TalkFormatDto.PANEL).toEntities(0).graph),
            )
            talkSubmissionsApi.leavePanelReplies.enqueue(NetworkResult.Success(Unit))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val left = repository.leavePanel(TalkSubmissionId("tsb_panel"))
            val afterLeaving = repository.observeSubmission(TalkSubmissionId("tsb_panel")).first()

            assertEquals(DomainResult.Success(Unit), left)
            assertEquals(DomainResult.Failure(DomainError.NotFound), afterLeaving)
        }

    @Test
    fun `a deleted talk leaves the cache`() =
        runTest {
            seedTalk("tsb_gone")
            talkSubmissionsApi.deleteSubmissionReplies.enqueue(NetworkResult.Success(Unit))

            val deleted = repository.delete(TalkSubmissionId("tsb_gone"))

            assertEquals(DomainResult.Success(true), deleted)
            assertEquals(null, database.talkSubmissionDao().submission("tsb_gone"))
        }

    @Test
    fun `a talk the server doesn't have is deleted from the cache`() =
        runTest {
            seedTalk("tsb_never_sent")
            talkSubmissionsApi.deleteSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val deleted = repository.delete(TalkSubmissionId("tsb_never_sent"))

            assertEquals(DomainResult.Success(true), deleted)
            assertEquals(null, database.talkSubmissionDao().submission("tsb_never_sent"))
        }

    @Test
    fun `a talk stays when it can't be deleted`() =
        runTest {
            seedTalk("tsb_kept")
            repeat(3) { talkSubmissionsApi.deleteSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.deleteSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Accepted")))

            val offline = repository.delete(TalkSubmissionId("tsb_kept"))
            val accepted = repository.delete(TalkSubmissionId("tsb_kept"))

            assertEquals(DomainResult.Failure(DomainError.Network), offline)
            assertEquals(DomainResult.Failure(DomainError.Conflict("Accepted")), accepted)
            assertEquals(
                "tsb_kept",
                database
                    .talkSubmissionDao()
                    .submission("tsb_kept")
                    ?.submission
                    ?.id,
            )
        }

    private suspend fun seedTalk(id: String) {
        database.talkSubmissionDao().upsertFromServer(listOf(submissionDto(id).toEntities(0).graph))
    }

    @Test
    fun `every status keeps its edit time, submission time and slot`() =
        runTest {
            val slotDto = TalkSlotDto("evt_05", "ses_12", "February meetup", at("2027-02-23T15:30:00Z"), "Main hall")
            val slot = TalkSlotDomain(EventId("evt_05"), SessionId("ses_12"), "February meetup", at("2027-02-23T15:30:00Z"), "Main hall")
            val statuses =
                listOf(
                    TalkSubmissionStatusDto.Submitted(at("2026-02-02T00:00:00Z")) to TalkSubmissionStatus.Submitted(at("2026-02-02T00:00:00Z")),
                    TalkSubmissionStatusDto.Submitted(at("2026-02-02T00:00:00Z"), at("2026-02-03T00:00:00Z")) to
                        TalkSubmissionStatus.Submitted(at("2026-02-02T00:00:00Z"), at("2026-02-03T00:00:00Z")),
                    TalkSubmissionStatusDto.Accepted(at("2026-02-02T00:00:00Z")) to TalkSubmissionStatus.Accepted(at("2026-02-02T00:00:00Z")),
                    TalkSubmissionStatusDto.Accepted(at("2026-02-02T00:00:00Z"), slotDto) to TalkSubmissionStatus.Accepted(at("2026-02-02T00:00:00Z"), slot),
                    TalkSubmissionStatusDto.Declined(at("2026-02-02T00:00:00Z")) to TalkSubmissionStatus.Declined(at("2026-02-02T00:00:00Z")),
                )
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = statuses.mapIndexed { index, (dto, _) -> submissionDto("tsb_$index", status = dto) },
                        nextCursor = null,
                    ),
                ),
            )

            val submissions = repository.observeMySubmissions().awaitItems(statuses.size)

            statuses.forEachIndexed { index, (_, expected) ->
                assertEquals(expected, submissions.single { it.id == TalkSubmissionId("tsb_$index") }.status)
            }
        }

    @Test
    fun aTopicChangeWhileTheListIsCollectedKeepsItsTopicsResolved() =
        runTest {
            database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = "top_compose", name = "Compose")))
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(submissionDto("tsb_1", topicIds = listOf("top_compose"))), nextCursor = null),
                ),
            )
            val submissions = repository.observeMySubmissions().cachedIn(backgroundScope)
            assertEquals(listOf(Topic(TopicId("top_compose"), "Compose")), submissions.awaitItems(1).single().topics)

            database.chapterTopicDao().replaceTopics(
                listOf(TopicEntity(id = "top_compose", name = "Compose"), TopicEntity(id = "top_kotlin", name = "Kotlin")),
            )

            assertEquals(listOf(Topic(TopicId("top_compose"), "Compose")), submissions.awaitItems(1).single().topics)
        }

    private fun submissionDto(
        id: String,
        title: String = "Talk $id",
        format: TalkFormatDto = TalkFormatDto.FULL_SESSION,
        level: TalkLevelDto? = TalkLevelDto.INTERMEDIATE,
        status: TalkSubmissionStatusDto = TalkSubmissionStatusDto.Draft(at("2026-01-01T00:00:00Z")),
        topicIds: List<String> = emptyList(),
        materialLinks: List<String> = emptyList(),
        panelists: List<PanelInviteDto> = emptyList(),
    ): TalkSubmissionDto =
        TalkSubmissionDto(
            id = id,
            title = title,
            format = format,
            abstract = "Abstract",
            outline = "Outline",
            level = level,
            topicIds = topicIds,
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = materialLinks,
            panelists = panelists,
            ownRole = PanelRoleDto.PANELIST,
            status = status,
        )

    private fun memberDto(id: String): MemberDto =
        MemberDto(
            id = id,
            displayName = "Member $id",
            githubHandle = "gh-$id",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 1, 1),
        )

    private fun memberSummary(id: String): MemberSummary = MemberSummary(id = MemberId(id), displayName = "Member $id", githubHandle = "gh-$id", avatarUrl = null, tags = emptyList())

    private fun localRow(
        id: String,
        synced: Boolean,
        failedErrorType: String? = null,
        failedErrorField: String? = null,
        failedErrorMessage: String? = null,
    ): TalkSubmissionEntity =
        TalkSubmissionEntity(
            id = id,
            title = "Local $id",
            format = "FullSession",
            abstractText = "",
            outline = "",
            level = null,
            priorSpeaking = "",
            isFirstTimeSpeaker = false,
            materialLinks = "",
            ownRole = "Panelist",
            statusType = "Draft",
            statusAt = at("2026-01-01T00:00:00Z"),
            synced = synced,
            pendingOp = "SAVE",
            idempotencyKey = "key-$id",
            failedErrorType = failedErrorType,
            failedErrorField = failedErrorField,
            failedErrorMessage = failedErrorMessage,
            lastSyncedStatusType = null,
            lastSyncedStatusAt = null,
            position = 0,
        )

    private fun at(value: String): Instant = Instant.parse(value)
}
