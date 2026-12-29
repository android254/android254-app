package ke.kotlinke.android254.core.data.talks

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeTalkSubmissionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitItems
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInviteDto
import ke.kotlinke.android254.core.network.talks.PanelRoleDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionStatusDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Clock
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.talks.PanelInviteStatus as PanelInviteStatusDto
import ke.kotlinke.android254.core.network.talks.TalkFormat as TalkFormatDto
import ke.kotlinke.android254.core.network.talks.TalkLevel as TalkLevelDto

/** The expiry the server dates an invite with. */
private val INVITE_EXPIRY = Instant.parse("2026-11-07T09:00:00Z")

@Suppress("LargeClass") // One class covers every write path; splitting it would scatter the shared fixtures.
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
            val ids = repository.observeMySubmissions().awaitItems(2).map { it.id.value }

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
            val items = repository.observeMySubmissions().awaitItems(1)

            assertEquals("Local title", items.single { it.id.value == "tsb_pending" }.title)
        }

    @Test
    fun aDraftMissingItsAbstractFailsAndStoresNothing() =
        runTest {
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_blank", abstract = ""))

            val result = repository.submit(TalkSubmissionId("tsb_blank"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_blank")).first()

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "abstract", reason = "Required to submit")), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Pending, stored.sync)
            assertEquals(TalkSubmissionStatus.Draft(savedAt), stored.status)
        }

    @Test
    fun aSubmissionSentOnlineIsSubmittedAndSynced() =
        runTest {
            seedTopic()
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_online", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_online", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
            )
            repository.saveDraft(draft("tsb_online", topics = listOf(TOPIC)))

            val result = repository.submit(TalkSubmissionId("tsb_online"))

            val submitted = (result as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), submitted.status)
            assertEquals(SyncStatus.Synced, submitted.sync)
        }

    @Test
    fun aSubmissionSentOfflineIsSubmittedAndPending() =
        runTest {
            seedTopic()
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_queued", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            repeat(3) { talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveDraft(draft("tsb_queued", topics = listOf(TOPIC)))

            val result = repository.submit(TalkSubmissionId("tsb_queued"))

            val submitted = (result as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), submitted.status)
            assertEquals(SyncStatus.Pending, submitted.sync)
        }

    @Test
    fun aDraftSavedOfflineIsSentBeforeItsSubmitOnceOnline() =
        runTest {
            seedTopic()
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveDraft(draft("tsb_queued_save", topics = listOf(TOPIC)))
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_queued_save", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_queued_save", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
            )

            val result = repository.submit(TalkSubmissionId("tsb_queued_save"))

            val submitted = (result as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), submitted.status)
            assertEquals(SyncStatus.Synced, submitted.sync)
            assertEquals(0, talkSubmissionsApi.saveSubmissionReplies.remaining)
        }

    @Test
    fun aRejectedSubmitGoesBackToDraftWithItsFailure() =
        runTest {
            seedTopic()
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_conflict", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Already submitted")))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_conflict", topics = listOf(TOPIC)))

            val result = repository.submit(TalkSubmissionId("tsb_conflict"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_conflict")).first()

            assertEquals(DomainResult.Failure(DomainError.Conflict("Already submitted")), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Draft(savedAt), stored.status)
            assertEquals(SyncStatus.Failed(DomainError.Conflict("Already submitted")), stored.sync)
        }

    @Test
    fun aRejectedSubmitOnAnAlreadySubmittedTalkKeepsItsSubmittedStatusWithItsFailure() =
        runTest {
            seedTopic()
            val submittedAt = at("2026-03-02T09:00:00Z")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_resubmit", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_resubmit", topicIds = listOf(TOPIC_ID), status = submittedStatus(submittedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Already submitted")))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_resubmit", topics = listOf(TOPIC)))
            repository.submit(TalkSubmissionId("tsb_resubmit"))

            val result = repository.submit(TalkSubmissionId("tsb_resubmit"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_resubmit")).first()

            assertEquals(DomainResult.Failure(DomainError.Conflict("Already submitted")), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(submittedAt), stored.status)
            assertEquals(SyncStatus.Failed(DomainError.Conflict("Already submitted")), stored.sync)
        }

    @Test
    fun aChangeToASubmittedTalkSentOnlineIsEditedAndSynced() =
        runTest {
            seedSubmitted("tsb_edit_online")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto("tsb_edit_online", title = "Edited", topicIds = listOf(TOPIC_ID), status = editedStatus()),
                ),
            )

            val result = repository.saveChanges(draft("tsb_edit_online", title = "Edited", topics = listOf(TOPIC)))

            val saved = (result as DomainResult.Success).value
            assertEquals("Edited", saved.title)
            assertEquals(TalkSubmissionStatus.Submitted(savedAt, editedAt = savedAt), saved.status)
            assertEquals(SyncStatus.Synced, saved.sync)
        }

    @Test
    fun aChangeToASubmittedTalkSentOfflineIsPendingAndKeepsTheEdit() =
        runTest {
            seedSubmitted("tsb_edit_queued")
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            val result = repository.saveChanges(draft("tsb_edit_queued", title = "Edited", topics = listOf(TOPIC)))

            val saved = (result as DomainResult.Success).value
            assertEquals("Edited", saved.title)
            assertEquals(TalkSubmissionStatus.Submitted(savedAt, editedAt = savedAt), saved.status)
            assertEquals(SyncStatus.Pending, saved.sync)
        }

    @Test
    fun aRejectedChangeKeepsTheEditedTalkSubmittedWithItsFailure() =
        runTest {
            seedSubmitted("tsb_edit_rejected")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Too short")),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.saveChanges(draft("tsb_edit_rejected", title = "Edited", topics = listOf(TOPIC)))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_edit_rejected")).first()

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "title", reason = "Too short")), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals("Edited", stored.title)
            assertEquals(TalkSubmissionStatus.Submitted(savedAt, editedAt = savedAt), stored.status)
            assertEquals(SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")), stored.sync)
        }

    @Test
    fun aChangeMissingItsAbstractFailsAndStoresNothing() =
        runTest {
            seedSubmitted("tsb_edit_blank")
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.saveChanges(draft("tsb_edit_blank", title = "Edited", abstract = "", topics = listOf(TOPIC)))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_edit_blank")).first()

            assertEquals(
                DomainResult.Failure(DomainError.Validation(field = "abstract", reason = "Required to submit")),
                result,
            )
            val stored = (observed as DomainResult.Success).value
            assertEquals("Talk tsb_edit_blank", stored.title)
            assertEquals(SyncStatus.Synced, stored.sync)
        }

    @Test
    fun aSubmittedTalkCanStillBeEditedAfterTheTenthOfFebruary() =
        runTest {
            val editedAt = at("2027-02-11T00:00:00Z")
            seedSubmitted("tsb_edit_late")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto(
                        "tsb_edit_late",
                        title = "Edited",
                        topicIds = listOf(TOPIC_ID),
                        status = TalkSubmissionStatusDto.Submitted(savedAt, editedAt),
                    ),
                ),
            )

            val result = repositoryAt(editedAt).saveChanges(draft("tsb_edit_late", title = "Edited", topics = listOf(TOPIC)))

            val saved = (result as DomainResult.Success).value
            assertEquals("Edited", saved.title)
            assertEquals(TalkSubmissionStatus.Submitted(savedAt, editedAt = editedAt), saved.status)
        }

    @Test
    fun aDraftSavedWithAMonthSendsItAndKeepsIt() =
        runTest {
            val month = YearMonth(2027, 3)
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_month", status = draftStatus(savedAt)).copy(preferredMonth = month)),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.saveDraft(draft("tsb_month").copy(preferredMonth = month))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_month")).first()

            assertEquals(month, talkSubmissionsApi.saveSubmissionBodies.single().preferredMonth)
            assertEquals(month, (observed as DomainResult.Success).value.preferredMonth)
        }

    @Test
    fun aMonthChosenOfflineIsKeptOnThisDevice() =
        runTest {
            val month = YearMonth(2027, 3)
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.saveDraft(draft("tsb_month_offline").copy(preferredMonth = month))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_month_offline")).first()

            assertEquals(month, (observed as DomainResult.Success).value.preferredMonth)
        }

    @Test
    fun goingBackToAnyMonthClearsTheSavedMonth() =
        runTest {
            val saved = submissionDto("tsb_month_cleared", status = draftStatus(savedAt))
            talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Success(saved.copy(preferredMonth = YearMonth(2027, 3))))
            talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Success(saved))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_month_cleared").copy(preferredMonth = YearMonth(2027, 3)))

            repository.saveDraft(draft("tsb_month_cleared"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_month_cleared")).first()

            assertEquals(null, (observed as DomainResult.Success).value.preferredMonth)
        }

    @Test
    fun aChangeToATalkThatIsNotSubmittedFailsWithConflict() =
        runTest {
            seedTopic()
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_edit_draft", status = draftStatus(savedAt))),
            )
            repository.saveDraft(draft("tsb_edit_draft", topics = listOf(TOPIC)))

            val result = repository.saveChanges(draft("tsb_edit_draft", title = "Edited", topics = listOf(TOPIC)))

            assertEquals(
                DomainResult.Failure(DomainError.Conflict("Only a submitted talk can be edited")),
                result,
            )
        }

    @Test
    fun aQueuedChangeIsSentAgainByResendUnsynced() =
        runTest {
            seedSubmitted("tsb_edit_resend")
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveChanges(draft("tsb_edit_resend", title = "Edited", topics = listOf(TOPIC)))
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto("tsb_edit_resend", title = "Edited", topicIds = listOf(TOPIC_ID), status = editedStatus()),
                ),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.resendUnsynced()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_edit_resend")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals("Edited", stored.title)
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(0, talkSubmissionsApi.saveSubmissionReplies.remaining)
        }

    @Test
    fun discardingAChangeOnlineTakesTheServersVersionAsSynced() =
        runTest {
            seedSubmitted("tsb_discard")
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveChanges(draft("tsb_discard", title = "Edited", topics = listOf(TOPIC)))
            talkSubmissionsApi.getSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto("tsb_discard", title = "Server title", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt)),
                ),
            )

            val result = repository.discardChange(TalkSubmissionId("tsb_discard"))

            val restored = (result as DomainResult.Success).value
            assertEquals("Server title", restored.title)
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), restored.status)
            assertEquals(SyncStatus.Synced, restored.sync)
        }

    @Test
    fun discardingAChangeOfflineFailsWithNetworkAndLeavesTheLocalEdit() =
        runTest {
            seedSubmitted("tsb_discard_offline")
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveChanges(draft("tsb_discard_offline", title = "Edited", topics = listOf(TOPIC)))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.discardChange(TalkSubmissionId("tsb_discard_offline"))
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_discard_offline")).first()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals("Edited", stored.title)
            assertEquals(SyncStatus.Pending, stored.sync)
        }

    private suspend fun seedSubmitted(id: String) {
        seedTopic()
        talkSubmissionsApi.saveSubmissionReplies.enqueue(
            NetworkResult.Success(submissionDto(id, topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
        )
        talkSubmissionsApi.submitReplies.enqueue(
            NetworkResult.Success(submissionDto(id, topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
        )
        repository.saveDraft(draft(id, topics = listOf(TOPIC)))
        repository.submit(TalkSubmissionId(id))
    }

    private fun editedStatus(): TalkSubmissionStatusDto = TalkSubmissionStatusDto.Submitted(savedAt, savedAt)

    private fun repositoryAt(now: Instant): OfflineFirstTalkSubmissionRepository =
        OfflineFirstTalkSubmissionRepository(
            talkSubmissionsApi = talkSubmissionsApi,
            talkSubmissionDao = database.talkSubmissionDao(),
            memberDao = database.memberDao(),
            chapterTopicDao = database.chapterTopicDao(),
            remoteKeyDao = database.remoteKeyDao(),
            transactionRunner = DirectTransactionRunner,
            clock = fixedClock(now),
        )

    /** A panel draft saved online, so the invite tests start from a synced panel. */
    private suspend fun savePanelOnline(id: String) {
        talkSubmissionsApi.saveSubmissionReplies.enqueue(
            NetworkResult.Success(submissionDto(id, format = TalkFormatDto.PANEL, status = draftStatus(savedAt))),
        )
        repository.saveDraft(draft(id, format = TalkFormat.Panel))
    }

    @Test
    fun reuseAsDraftCopiesACachedDeclinedTalkIntoANewDraft() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                submissionDto(
                                    "tsb_reuse_declined",
                                    title = "Declined title",
                                    status = TalkSubmissionStatusDto.Declined(at("2026-03-01T00:00:00Z")),
                                ).copy(preferredMonth = YearMonth(2026, 4)),
                            ),
                        nextCursor = null,
                    ),
                ),
            )
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.observeMySubmissions().awaitItems(1)

            val draft = (repository.reuseAsDraft(TalkSubmissionId("tsb_reuse_declined")) as DomainResult.Success).value

            assertNotEquals(TalkSubmissionId("tsb_reuse_declined"), draft.id)
            assertEquals(TalkSubmissionStatus.Draft(savedAt), draft.status)
            assertEquals("Declined title", draft.title)
            assertEquals(null, draft.preferredMonth)
            assertEquals(emptyList(), draft.panelists)
            assertEquals(PanelRole.Panelist, draft.ownRole)
        }

    @Test
    fun reuseAsDraftOfAnUncachedTalkFailsWithNotFound() =
        runTest {
            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.reuseAsDraft(TalkSubmissionId("tsb_not_cached")),
            )
        }

    private suspend fun seedMember(id: String) {
        database.memberDao().upsertSummaries(
            listOf(MemberSummaryEntity(id = id, displayName = "Member $id", githubHandle = "gh-$id", avatarUrl = null)),
        )
    }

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

    private suspend fun seedTopic() {
        database.chapterTopicDao().replaceTopics(listOf(TopicEntity(id = TOPIC_ID, name = "Compose")))
    }

    private fun draft(
        id: String,
        title: String = "Talk $id",
        abstract: String = "Abstract",
        topics: List<Topic> = emptyList(),
        format: TalkFormat = TalkFormat.FullSession,
    ): TalkSubmission =
        TalkSubmission(
            id = TalkSubmissionId(id),
            title = title,
            format = format,
            abstract = abstract,
            outline = "Outline",
            level = TalkLevel.Intermediate,
            topics = topics,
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
        topicIds: List<String> = emptyList(),
        format: TalkFormatDto = TalkFormatDto.FULL_SESSION,
    ): TalkSubmissionDto =
        TalkSubmissionDto(
            id = id,
            title = title,
            format = format,
            abstract = "Abstract",
            outline = "Outline",
            level = TalkLevelDto.INTERMEDIATE,
            topicIds = topicIds,
            priorSpeaking = "",
            isFirstTimeSpeaker = true,
            materialLinks = emptyList(),
            panelists = emptyList(),
            ownRole = PanelRoleDto.PANELIST,
            status = status,
        )

    private fun draftStatus(at: Instant): TalkSubmissionStatusDto = TalkSubmissionStatusDto.Draft(at)

    private fun submittedStatus(at: Instant): TalkSubmissionStatusDto = TalkSubmissionStatusDto.Submitted(at)

    @Test
    fun aRejectedQueuedSaveIsNotSentAgain() =
        runTest {
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_rejected_queue", title = "Local title"))
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Too short")),
            )

            repository.resendUnsynced()
            // Nothing is queued now: a second send would fail the test, so this asserts the rejected row is skipped.
            repository.resendUnsynced()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_rejected_queue")).first()

            assertEquals(
                SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")),
                (observed as DomainResult.Success).value.sync,
            )
        }

    @Test
    fun inviteToATalkFailsWithValidationAndStoresNothing() =
        runTest {
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_talk", status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.saveDraft(draft("tsb_talk"))
            seedMember("mem_talk")

            val result = repository.invitePanelist(TalkSubmissionId("tsb_talk"), MemberId("mem_talk"), PanelRole.Panelist)
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_talk")).first()

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "panelists", reason = "Only a panel takes panelists")), result)
            assertEquals(emptyList(), (observed as DomainResult.Success).value.panelists)
        }

    @Test
    fun anUncachedMemberFailsWithValidationAndAddsNoRow() =
        runTest {
            savePanelOnline("tsb_uncached")
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.invitePanelist(TalkSubmissionId("tsb_uncached"), MemberId("mem_unknown"), PanelRole.Panelist)
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_uncached")).first()

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "memberId", reason = "Member not found")), result)
            assertEquals(emptyList(), (observed as DomainResult.Success).value.panelists)
        }

    @Test
    fun aPanelInviteSentOfflineIsPendingAndTheSubmissionIsPending() =
        runTest {
            savePanelOnline("tsb_invite_offline")
            seedMember("mem_offline")
            repeat(3) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.invitePanelist(TalkSubmissionId("tsb_invite_offline"), MemberId("mem_offline"), PanelRole.Panelist)
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_invite_offline")).first()

            assertEquals(
                DomainResult.Success(PanelInvite(member = memberSummary("mem_offline"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = UNDATED_INVITE_EXPIRY, sync = SyncStatus.Pending)),
                result,
            )
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Pending, stored.sync)
            assertEquals(
                listOf(PanelInvite(member = memberSummary("mem_offline"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = UNDATED_INVITE_EXPIRY, sync = SyncStatus.Pending)),
                stored.panelists,
            )
        }

    @Test
    fun aRejectedInviteFailsOnlyThatInviteAndLeavesTheTalkSynced() =
        runTest {
            savePanelOnline("tsb_invite_rejected")
            seedMember("mem_rejected")
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "memberId", message = "Not eligible")),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.invitePanelist(TalkSubmissionId("tsb_invite_rejected"), MemberId("mem_rejected"), PanelRole.Panelist)
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_invite_rejected")).first()

            val rejected = DomainError.Validation(field = "memberId", reason = "Not eligible")
            assertEquals(DomainResult.Failure(rejected), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(
                listOf(
                    PanelInvite(
                        member = memberSummary("mem_rejected"),
                        status = PanelInviteStatus.Pending,
                        role = PanelRole.Panelist,
                        expiresAt = UNDATED_INVITE_EXPIRY,
                        sync = SyncStatus.Failed(rejected),
                    ),
                ),
                stored.panelists,
            )
        }

    @Test
    fun aReInviteAfterARejectedInviteIsPendingWhileOffline() =
        runTest {
            savePanelOnline("tsb_reinvite")
            seedMember("mem_reinvite")
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "memberId", message = "Not eligible")),
            )
            repeat(3) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            repository.invitePanelist(TalkSubmissionId("tsb_reinvite"), MemberId("mem_reinvite"), PanelRole.Panelist)

            val result = repository.invitePanelist(TalkSubmissionId("tsb_reinvite"), MemberId("mem_reinvite"), PanelRole.Panelist)
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_reinvite")).first()

            val invite = PanelInvite(member = memberSummary("mem_reinvite"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = UNDATED_INVITE_EXPIRY, sync = SyncStatus.Pending)
            assertEquals(DomainResult.Success(invite), result)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Pending, stored.sync)
            assertEquals(listOf(invite), stored.panelists)
        }

    @Test
    fun queuedDraftSaveSubmitAndInviteAreSentOnceOnlineWithTheirStoredKeys() =
        runTest {
            seedTopic()
            seedMember("mem_queued")
            seedMember("mem_mod")
            // The save, then the submit's save attempt, all fail while offline; then the resend's save succeeds.
            repeat(6) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repeat(6) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveDraft(draft("tsb_scenario", topics = listOf(TOPIC), format = TalkFormat.Panel))
            repository.invitePanelist(TalkSubmissionId("tsb_scenario"), MemberId("mem_queued"), PanelRole.Panelist)
            repository.invitePanelist(TalkSubmissionId("tsb_scenario"), MemberId("mem_mod"), PanelRole.Moderator)
            repository.submit(TalkSubmissionId("tsb_scenario"))

            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto(
                        "tsb_scenario",
                        topicIds = listOf(TOPIC_ID),
                        format = TalkFormatDto.PANEL,
                        status = draftStatus(savedAt),
                    ),
                ),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(
                    submissionDto(
                        "tsb_scenario",
                        topicIds = listOf(TOPIC_ID),
                        format = TalkFormatDto.PANEL,
                        status = submittedStatus(savedAt),
                    ),
                ),
            )
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_queued"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_mod"), role = PanelRoleDto.MODERATOR, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            talkSubmissionsApi.invitePanelistRoles.clear()
            val queued = checkNotNull(database.talkSubmissionDao().submission("tsb_scenario"))
            val submitKey = checkNotNull(queued.submission.idempotencyKey)
            val inviteKeys = queued.panelists.map { checkNotNull(it.panelist.pendingInviteKey) }.toSet()

            repository.resendUnsynced()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_scenario")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), stored.status)
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(
                setOf(
                    PanelInvite(member = memberSummary("mem_queued"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = INVITE_EXPIRY),
                    PanelInvite(member = memberSummary("mem_mod"), status = PanelInviteStatus.Pending, role = PanelRole.Moderator, expiresAt = INVITE_EXPIRY),
                ),
                stored.panelists.toSet(),
            )
            assertEquals(setOf(submitKey), talkSubmissionsApi.submitKeys.toSet())
            assertEquals(inviteKeys, talkSubmissionsApi.invitePanelistKeys.toSet())
            assertEquals(setOf(PanelRoleDto.PANELIST, PanelRoleDto.MODERATOR), talkSubmissionsApi.invitePanelistRoles.toSet())
        }

    @Test
    fun aQueuedModeratorInviteIsResentAsAModerator() =
        runTest {
            savePanelOnline("tsb_moderator_queued")
            seedMember("mem_moderator")
            repeat(3) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.invitePanelist(TalkSubmissionId("tsb_moderator_queued"), MemberId("mem_moderator"), PanelRole.Moderator)
            talkSubmissionsApi.invitePanelistRoles.clear()
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_moderator"), role = PanelRoleDto.MODERATOR, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            ResendRunner(listOf(repository)).resendAll()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_moderator_queued")).first()

            assertEquals(listOf(PanelRoleDto.MODERATOR), talkSubmissionsApi.invitePanelistRoles)
            assertEquals(
                listOf(PanelInvite(member = memberSummary("mem_moderator"), status = PanelInviteStatus.Pending, role = PanelRole.Moderator, expiresAt = INVITE_EXPIRY, sync = SyncStatus.Synced)),
                (observed as DomainResult.Success).value.panelists,
            )
        }

    @Test
    fun aQueuedSubmitWithNoUnsavedEditSendsOnlyTheSubmit() =
        runTest {
            seedTopic()
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_resubmit_queued", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_resubmit_queued", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
            )
            repository.saveDraft(draft("tsb_resubmit_queued", topics = listOf(TOPIC)))
            repository.submit(TalkSubmissionId("tsb_resubmit_queued"))
            repeat(3) { talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.submit(TalkSubmissionId("tsb_resubmit_queued"))
            val queuedKey =
                checkNotNull(
                    database
                        .talkSubmissionDao()
                        .submission("tsb_resubmit_queued")
                        ?.submission
                        ?.idempotencyKey,
                )
            // No save is queued and none is answered: a save sent on resend would fail the test.
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_resubmit_queued", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
            )
            talkSubmissionsApi.saveSubmissionIds.clear()
            talkSubmissionsApi.submitKeys.clear()

            repository.resendUnsynced()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_resubmit_queued")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), stored.status)
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(emptyList(), talkSubmissionsApi.saveSubmissionIds)
            assertEquals(listOf(queuedKey), talkSubmissionsApi.submitKeys)
        }

    @Test
    fun aQueuedSaveThenSubmitIsSentSaveFirstOnResend() =
        runTest {
            seedTopic()
            // The save and the submit's save attempt each fail three times while offline.
            repeat(6) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveDraft(draft("tsb_save_then_submit", topics = listOf(TOPIC)))
            repository.submit(TalkSubmissionId("tsb_save_then_submit"))
            val queuedKey =
                checkNotNull(
                    database
                        .talkSubmissionDao()
                        .submission("tsb_save_then_submit")
                        ?.submission
                        ?.idempotencyKey,
                )
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_save_then_submit", topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.submitReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_save_then_submit", topicIds = listOf(TOPIC_ID), status = submittedStatus(savedAt))),
            )

            talkSubmissionsApi.saveSubmissionIds.clear()
            talkSubmissionsApi.submitKeys.clear()

            repository.resendUnsynced()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_save_then_submit")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Submitted(savedAt), stored.status)
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(listOf("tsb_save_then_submit"), talkSubmissionsApi.saveSubmissionIds)
            assertEquals(listOf(queuedKey), talkSubmissionsApi.submitKeys)
        }

    @Test
    fun theTalk169ScenarioSendsTheEditAndTheOtherInviteAndFailsOnlyTheRejectedOne() =
        runTest {
            savePanelOnline("tsb_169")
            seedMember("mem_a")
            seedMember("mem_b")
            repeat(3) { talkSubmissionsApi.saveSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            // Each offline invite makes three attempts, so two invites use six failed replies.
            repeat(6) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.saveDraft(draft("tsb_169", title = "Edited title", format = TalkFormat.Panel))
            repository.invitePanelist(TalkSubmissionId("tsb_169"), MemberId("mem_a"), PanelRole.Panelist)
            repository.invitePanelist(TalkSubmissionId("tsb_169"), MemberId("mem_b"), PanelRole.Panelist)
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(submissionDto("tsb_169", title = "Edited title", format = TalkFormatDto.PANEL, status = draftStatus(savedAt))),
            )
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_a"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "memberId", message = "Not eligible")),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            ResendRunner(listOf(repository)).resendAll()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_169")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals("Edited title", stored.title)
            assertEquals(SyncStatus.Synced, stored.sync)
            assertEquals(
                listOf(
                    PanelInvite(
                        member = memberSummary("mem_a"),
                        status = PanelInviteStatus.Pending,
                        role = PanelRole.Panelist,
                        expiresAt = INVITE_EXPIRY,
                        sync = SyncStatus.Synced,
                    ),
                    PanelInvite(
                        member = memberSummary("mem_b"),
                        status = PanelInviteStatus.Pending,
                        role = PanelRole.Panelist,
                        expiresAt = UNDATED_INVITE_EXPIRY,
                        sync = SyncStatus.Failed(DomainError.Validation(field = "memberId", reason = "Not eligible")),
                    ),
                ),
                stored.panelists,
            )
        }

    @Test
    fun aTalkWhoseOwnChangeWasRejectedStillSendsItsQueuedInviteOnResend() =
        runTest {
            savePanelOnline("tsb_own_rejected")
            seedMember("mem_own")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Too short")),
            )
            repository.saveDraft(draft("tsb_own_rejected", title = "Rejected title", format = TalkFormat.Panel))
            repeat(3) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.invitePanelist(TalkSubmissionId("tsb_own_rejected"), MemberId("mem_own"), PanelRole.Panelist)
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_own"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            talkSubmissionsApi.saveSubmissionIds.clear()

            ResendRunner(listOf(repository)).resendAll()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_own_rejected")).first()

            // The rejected save is not sent again, so only the invite goes out.
            assertEquals(emptyList(), talkSubmissionsApi.saveSubmissionIds)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")), stored.sync)
            assertEquals(
                listOf(PanelInvite(member = memberSummary("mem_own"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = INVITE_EXPIRY, sync = SyncStatus.Synced)),
                stored.panelists,
            )
            // The talk must stay unsynced after the invite reply, so its rejected save is still listed for a later re-send.
            assertEquals(listOf("tsb_own_rejected"), database.talkSubmissionDao().unsynced().map { it.submission.id })
        }

    @Test
    fun aTalkWhoseOwnSubmitWasRejectedStillSendsItsQueuedInviteOnResend() =
        runTest {
            // A panel submit needs a topic and a panelist, so the talk is saved with a topic, the invite is queued
            // offline first, and then the submit is queued offline.
            seedTopic()
            seedMember("mem_submit_rejected")
            seedMember("mem_submit_mod")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Success(
                    submissionDto("tsb_submit_rejected", format = TalkFormatDto.PANEL, topicIds = listOf(TOPIC_ID), status = draftStatus(savedAt)),
                ),
            )
            repository.saveDraft(draft("tsb_submit_rejected", format = TalkFormat.Panel, topics = listOf(TOPIC)))
            repeat(6) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.invitePanelist(TalkSubmissionId("tsb_submit_rejected"), MemberId("mem_submit_rejected"), PanelRole.Panelist)
            repository.invitePanelist(TalkSubmissionId("tsb_submit_rejected"), MemberId("mem_submit_mod"), PanelRole.Moderator)
            repeat(3) { talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.submit(TalkSubmissionId("tsb_submit_rejected"))
            talkSubmissionsApi.submitReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Already submitted")))
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_submit_rejected"), role = PanelRoleDto.PANELIST, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.invitePanelistReplies.enqueue(
                NetworkResult.Success(PanelInviteDto(member = memberDto("mem_submit_mod"), role = PanelRoleDto.MODERATOR, expiresAt = INVITE_EXPIRY, status = PanelInviteStatusDto.PENDING)),
            )
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            ResendRunner(listOf(repository)).resendAll()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_submit_rejected")).first()

            val stored = (observed as DomainResult.Success).value
            assertEquals(TalkSubmissionStatus.Draft(savedAt), stored.status)
            assertEquals(SyncStatus.Failed(DomainError.Conflict("Already submitted")), stored.sync)
            assertEquals(
                setOf(
                    PanelInvite(member = memberSummary("mem_submit_rejected"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = INVITE_EXPIRY, sync = SyncStatus.Synced),
                    PanelInvite(member = memberSummary("mem_submit_mod"), status = PanelInviteStatus.Pending, role = PanelRole.Moderator, expiresAt = INVITE_EXPIRY, sync = SyncStatus.Synced),
                ),
                stored.panelists.toSet(),
            )
        }

    @Test
    fun aTalkNeverConfirmedWhoseFirstSaveWasRejectedKeepsItsQueuedInvitePending() =
        runTest {
            seedMember("mem_unconfirmed")
            talkSubmissionsApi.saveSubmissionReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Too short")),
            )
            repository.saveDraft(draft("tsb_never_confirmed", title = "Rejected first save", format = TalkFormat.Panel))
            repeat(3) { talkSubmissionsApi.invitePanelistReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }
            repository.invitePanelist(TalkSubmissionId("tsb_never_confirmed"), MemberId("mem_unconfirmed"), PanelRole.Panelist)
            talkSubmissionsApi.getSubmissionReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            talkSubmissionsApi.saveSubmissionIds.clear()
            talkSubmissionsApi.invitePanelistKeys.clear()

            ResendRunner(listOf(repository)).resendAll()
            val observed = repository.observeSubmission(TalkSubmissionId("tsb_never_confirmed")).first()

            // Nothing is sent: the first save was rejected and the talk was never confirmed, so its invite waits.
            assertEquals(emptyList(), talkSubmissionsApi.saveSubmissionIds)
            assertEquals(emptyList(), talkSubmissionsApi.invitePanelistKeys)
            val stored = (observed as DomainResult.Success).value
            assertEquals(SyncStatus.Failed(DomainError.Validation(field = "title", reason = "Too short")), stored.sync)
            assertEquals(
                listOf(PanelInvite(member = memberSummary("mem_unconfirmed"), status = PanelInviteStatus.Pending, role = PanelRole.Panelist, expiresAt = UNDATED_INVITE_EXPIRY, sync = SyncStatus.Pending)),
                stored.panelists,
            )
        }

    private companion object {
        const val TOPIC_ID = "top_compose"
        val TOPIC = Topic(TopicId(TOPIC_ID), "Compose")
    }

    private fun fixedClock(now: Instant): Clock =
        object : Clock {
            override fun now(): Instant = now
        }

    private fun at(value: String): Instant = Instant.parse(value)
}
