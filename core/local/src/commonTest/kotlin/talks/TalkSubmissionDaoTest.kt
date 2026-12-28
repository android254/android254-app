package ke.kotlinke.android254.core.local.talks

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TalkSubmissionDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.talkSubmissionDao()

    private val savedAt = Instant.parse("2026-11-02T10:00:00Z")
    private val expiry = Instant.parse("2026-11-09T10:00:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun pagingGroupsRowsByStatusThenPositionKeepingUnsyncedInPlace() =
        runTest {
            dao.upsertFromServer(
                listOf(
                    graph(talk("draft-synced", position = 0)),
                    graph(talk("submitted", position = 1).copy(statusType = "Submitted")),
                    graph(talk("accepted", position = 2).copy(statusType = "Accepted")),
                    graph(talk("declined", position = 3).copy(statusType = "Declined")),
                ),
            )
            dao.upsertLocal(talk("draft-unsynced", position = 5, synced = false), emptyList(), emptyList())

            assertEquals(listOf("draft-synced", "draft-unsynced", "submitted", "accepted", "declined"), pagedIds())
            assertEquals(
                listOf("accepted", "declined", "submitted", "draft-synced", "draft-unsynced"),
                pagedIds(decidedFirst = true),
            )
        }

    @Test
    fun replaceFirstPageKeepsAnUnsyncedRowAndItsLocalTitle() =
        runTest {
            dao.upsertLocal(talk("draft", title = "My local title", position = 0, synced = false), emptyList(), emptyList())
            dao.upsertFromServer(listOf(graph(talk("old-server", position = 1))))

            dao.replaceFirstPageFromServer(
                listOf(
                    graph(talk("draft", title = "Server title", position = 0)),
                    graph(talk("new-server", position = 1)),
                ),
            )

            assertEquals(listOf("draft", "new-server"), pagedIds())
            assertEquals("My local title", dao.submission("draft")?.submission?.title)
            assertNull(dao.submission("old-server"))
        }

    @Test
    fun upsertFromServerDoesNotOverwriteAnUnsyncedRow() =
        runTest {
            val local = talk("draft", title = "My local title", position = 0, synced = false)
            dao.upsertLocal(local, listOf("topic-kotlin"), emptyList())

            dao.upsertFromServer(listOf(graph(talk("draft", title = "Server title", position = 0), topicIds = listOf("topic-go"))))

            val stored = dao.submission("draft")
            assertEquals(local, stored?.submission)
            assertEquals(listOf("topic-kotlin"), stored?.topicIds)
        }

    @Test
    fun editTimeAndSlotReadBackEqual() =
        runTest {
            val slotted =
                talk("accepted", position = 0).copy(
                    statusType = "Accepted",
                    slotEventId = "evt_05",
                    slotSessionId = "ses_12",
                    slotEventTitle = "February meetup",
                    slotStartsAt = Instant.parse("2027-02-23T15:30:00Z"),
                    slotVenueName = "Main hall",
                )
            val edited = talk("edited", position = 1).copy(statusType = "Submitted", editedAt = Instant.parse("2026-11-05T10:00:00Z"))
            val declined = talk("declined", position = 2).copy(statusType = "Declined")
            dao.upsertFromServer(listOf(graph(slotted), graph(edited), graph(declined)))

            assertEquals(slotted, dao.submission("accepted")?.submission)
            assertEquals(edited, dao.submission("edited")?.submission)
            assertEquals(declined, dao.submission("declined")?.submission)
        }

    @Test
    fun upsertFromServerWritesSyncedRowsWithTheirTopicsAndPanelists() =
        runTest {
            cacheMembers()
            val panelist = panelist("panel", memberId = "member-ada", position = 0)
            dao.upsertFromServer(
                listOf(
                    graph(
                        talk("panel", position = 0),
                        topicIds = listOf("topic-compose", "topic-kotlin"),
                        panelists = listOf(panelist),
                    ),
                ),
            )

            val stored = dao.observeSubmission("panel").first()

            assertEquals(listOf("topic-compose", "topic-kotlin"), stored?.topicIds)
            assertEquals(listOf("member-ada"), stored?.panelists?.map { it.panelist.memberId })
        }

    @Test
    fun unsyncedReturnsOnlyUnsyncedRowsWithTheirPanelistsInOrder() =
        runTest {
            cacheMembers()
            dao.upsertFromServer(listOf(graph(talk("synced", position = 0))))
            dao.upsertLocal(
                talk("second", position = 2, synced = false),
                topicIds = emptyList(),
                panelists =
                    listOf(
                        panelist("second", memberId = "member-bo", position = 1),
                        panelist("second", memberId = "member-ada", position = 0),
                    ),
            )
            dao.upsertLocal(talk("first", position = 1, synced = false), emptyList(), emptyList())

            val unsynced = dao.unsynced()

            assertEquals(listOf("first", "second"), unsynced.map { it.submission.id })
            assertEquals(
                listOf("member-ada", "member-bo"),
                unsynced.last().panelists.map { it.panelist.memberId },
            )
        }

    @Test
    fun panelistJoinsItsMemberSummary() =
        runTest {
            cacheMembers()
            dao.upsertLocal(
                talk("panel", position = 0),
                emptyList(),
                listOf(panelist("panel", memberId = "member-ada", position = 0)),
            )

            val panelists = dao.submission("panel")?.panelists

            assertEquals(listOf("Ada Lovelace"), panelists?.map { it.member.displayName })
            assertEquals(listOf("member-ada"), panelists?.map { it.member.id })
        }

    @Test
    fun upsertLocalReplacesTopicsAndPanelists() =
        runTest {
            cacheMembers()
            dao.upsertLocal(
                talk("panel", position = 0),
                listOf("topic-go"),
                listOf(panelist("panel", memberId = "member-ada", position = 0)),
            )

            dao.upsertLocal(talk("panel", position = 0), listOf("topic-kotlin"), emptyList())

            val stored = dao.submission("panel")
            assertEquals(listOf("topic-kotlin"), stored?.topicIds)
            assertEquals(emptyList(), stored?.panelists)
        }

    @Test
    fun panelRolesAndInviteExpiryReadBackEqual() =
        runTest {
            cacheMembers()
            val submission = talk("panel", position = 0).copy(ownRole = "Moderator")
            val invites =
                listOf(
                    panelist("panel", memberId = "member-ada", position = 0).copy(
                        role = "Moderator",
                        status = "Accepted",
                        expiresAt = expiry,
                    ),
                    panelist("panel", memberId = "member-bo", position = 1).copy(
                        role = "Panelist",
                        expiresAt = expiry,
                    ),
                )
            dao.upsertFromServer(listOf(graph(submission, panelists = invites)))

            val stored = dao.submission("panel")

            assertEquals("Moderator", stored?.submission?.ownRole)
            assertEquals(invites, stored?.panelists?.map { it.panelist })
        }

    @Test
    fun deleteRemovesTheSubmissionAndItsLinks() =
        runTest {
            cacheMembers()
            dao.upsertLocal(talk("panel", position = 0), listOf("topic-go"), listOf(panelist("panel", "member-ada", 0)))

            dao.delete("panel")

            assertNull(dao.submission("panel"))
        }

    @Test
    fun clearMineRemovesEverySubmission() =
        runTest {
            dao.upsertFromServer(listOf(graph(talk("synced", position = 0))))
            dao.upsertLocal(talk("unsynced", position = 1, synced = false), emptyList(), emptyList())

            dao.clearMine()

            assertEquals(emptyList(), pagedIds())
            assertNull(dao.minPosition())
        }

    /** Caches the member summaries the panelist tests join to. */
    private suspend fun cacheMembers() {
        database.memberDao().upsertSummaries(
            listOf(
                memberSummary("member-ada", "Ada Lovelace"),
                memberSummary("member-bo", "Bo Mwangi"),
            ),
        )
    }

    private suspend fun pagedIds(decidedFirst: Boolean = false): List<String> =
        Pager(PagingConfig(pageSize = 10, enablePlaceholders = false)) { dao.pagingSource(decidedFirst) }
            .flow
            .asSnapshot()
            .map { it.submission.id }

    private fun talk(
        id: String,
        title: String = "Talk $id",
        position: Int,
        synced: Boolean = true,
    ) = TalkSubmissionEntity(
        id = id,
        title = title,
        format = "Talk",
        abstractText = "",
        outline = "",
        level = null,
        priorSpeaking = "",
        isFirstTimeSpeaker = true,
        materialLinks = "",
        ownRole = "Panelist",
        statusType = "Draft",
        statusAt = savedAt,
        synced = synced,
        pendingOp = pendingOp(synced),
        idempotencyKey = pendingOp(synced)?.let { "key-$id" },
        failedErrorType = null,
        failedErrorField = null,
        failedErrorMessage = null,
        lastSyncedStatusType = null,
        lastSyncedStatusAt = null,
        position = position,
    )

    private fun pendingOp(synced: Boolean): String? =
        if (synced) {
            null
        } else {
            "SAVE"
        }

    private fun panelist(
        submissionId: String,
        memberId: String,
        position: Int,
    ) = PanelistEntity(
        submissionId = submissionId,
        memberId = memberId,
        role = "Panelist",
        status = "Pending",
        expiresAt = null,
        position = position,
        pendingInviteKey = null,
        failedErrorType = null,
        failedErrorField = null,
        failedErrorMessage = null,
    )

    private fun graph(
        submission: TalkSubmissionEntity,
        topicIds: List<String> = emptyList(),
        panelists: List<PanelistEntity> = emptyList(),
    ) = TalkSubmissionGraph(submission, topicIds, panelists)

    private fun memberSummary(
        id: String,
        displayName: String,
    ) = MemberSummaryEntity(
        id = id,
        displayName = displayName,
        githubHandle = id.removePrefix("member-"),
        avatarUrl = null,
    )
}
