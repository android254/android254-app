package ke.kotlinke.android254.core.data.talks

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeTalkSubmissionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionStatusDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.talks.TalkFormat as TalkFormatDto
import ke.kotlinke.android254.core.network.talks.TalkLevel as TalkLevelDto

class OfflineFirstTalkSubmissionWritesTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val talkSubmissionsApi = FakeTalkSubmissionsApi()
    private val savedAt = at("2026-03-01T10:00:00Z")
    private val repository =
        OfflineFirstTalkSubmissionRepository(
            talkSubmissionsApi = talkSubmissionsApi,
            talkSubmissionDao = database.talkSubmissionDao(),
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
            clock = fixedClock(savedAt),
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun aDraftSavedOnlineIsSynced() =
        runTest {
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_online", title = "Online title", status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.saveDraft(draft("tsb_online", title = "Online title"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_online")).first()

            assertEquals(SyncStatus.Synced, (result as DomainResult.Success).value.sync)
            assertEquals(SyncStatus.Synced, (observed as DomainResult.Success).value.sync)
        }

    @Test
    fun aDraftSavedOfflineIsPendingAndListedFirst() =
        runTest {
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(submissionDto("tsb_server")), nextCursor = null)),
            )

            val result = repository.saveDraft(draft("tsb_offline"))
            val ids = repository.observeMySubmissions().asSnapshot().map { it.id.value }

            assertEquals(SyncStatus.Pending, (result as DomainResult.Success).value.sync)
            assertEquals(listOf("tsb_offline", "tsb_server"), ids)
        }

    @Test
    fun aRejectedDraftFailsAndKeepsTheLocalTitle() =
        runTest {
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Too short")),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.saveDraft(draft("tsb_rejected", title = "Local title"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_rejected")).first()

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "title", reason = "Too short")), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")), stored.sync)
            assertEquals("Local title", stored.title)
        }

    @Test
    fun aRefreshWhilePendingKeepsTheLocalTitle() =
        runTest {
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(submissionDto("tsb_pending", title = "Server title")), nextCursor = null),
                ),
            )

            repository.saveDraft(draft("tsb_pending", title = "Local title"))
            val items = repository.observeMySubmissions().asSnapshot()

            assertEquals("Local title", items.single { it.id.value == "tsb_pending" }.title)
        }

    private fun draft(
        id: String,
        title: String = "Talk $id",
    ): TalkSubmission =
        TalkSubmission(
            id = TalkSubmissionId(id),
            title = title,
            format = TalkFormat.Talk,
            abstract = "Abstract",
            outline = "Outline",
            level = TalkLevel.Intermediate,
            topics = emptyList(),
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status = TalkSubmissionStatus.Draft(lastSavedAt = savedAt),
        )

    private fun submissionDto(
        id: String,
        title: String = "Talk $id",
        status: TalkSubmissionStatusDto = TalkSubmissionStatusDto.Draft(at("2026-01-01T00:00:00Z")),
    ): TalkSubmissionDto =
        TalkSubmissionDto(
            id = id,
            title = title,
            format = TalkFormatDto.TALK,
            abstract = "Abstract",
            outline = "Outline",
            level = TalkLevelDto.INTERMEDIATE,
            topicIds = emptyList(),
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = emptyList(),
            panelists = emptyList(),
            status = status,
        )

    private fun draftStatus(at: Instant): TalkSubmissionStatusDto = TalkSubmissionStatusDto.Draft(at)

    private fun fixedClock(now: Instant): Clock =
        object : Clock {
            override fun now(): Instant = now
        }

    private fun at(value: String): Instant = Instant.parse(value)
}
