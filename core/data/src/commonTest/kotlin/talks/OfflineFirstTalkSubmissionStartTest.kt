package ke.kotlinke.android254.core.data.talks

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeTalkSubmissionsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.talks.PanelInvitationDto
import ke.kotlinke.android254.core.network.talks.PanelRoleDto
import ke.kotlinke.android254.core.network.talks.PanelSpeakerDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionDto
import ke.kotlinke.android254.core.network.talks.TalkSubmissionStatusDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.talks.PanelInviteStatus as PanelInviteStatusDto
import ke.kotlinke.android254.core.network.talks.TalkFormat as TalkFormatDto
import ke.kotlinke.android254.core.network.talks.TalkLevel as TalkLevelDto

/** Tests for starting a submission and for reading and answering a panel invitation. */
class OfflineFirstTalkSubmissionStartTest : RobolectricTests() {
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
    fun startWithNoIdAlwaysStartsANewDraftEvenWhenADraftExists() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items =
                            listOf(
                                submissionDto("tsb_new_draft", TalkSubmissionStatusDto.Draft(Instant.parse("2026-03-02T00:00:00Z"))),
                                submissionDto("tsb_old_draft", TalkSubmissionStatusDto.Draft(Instant.parse("2026-03-01T00:00:00Z"))),
                            ),
                        nextCursor = null,
                    ),
                ),
            )

            val start = (repository.startSubmission() as DomainResult.Success).value

            assertNotEquals(TalkSubmissionId("tsb_new_draft"), start.draft.id)
            assertIs<TalkSubmissionStatus.Draft>(start.draft.status)
            assertEquals(false, start.isReturningSpeaker)
        }

    @Test
    fun startWithAnIdReturnsThatTalkInAnyStatus() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(submissionDto("tsb_declined", TalkSubmissionStatusDto.Declined(Instant.parse("2026-03-01T00:00:00Z")))),
                        nextCursor = null,
                    ),
                ),
            )

            val start = (repository.startSubmission(TalkSubmissionId("tsb_declined")) as DomainResult.Success).value

            assertEquals(TalkSubmissionId("tsb_declined"), start.draft.id)
            assertIs<TalkSubmissionStatus.Declined>(start.draft.status)
            assertEquals(true, start.isReturningSpeaker)
        }

    @Test
    fun startWithAnUnknownIdFailsWithNotFound() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(PageDto(items = listOf(submissionDto("tsb_draft", status = TalkSubmissionStatusDto.Draft(Instant.parse("2026-03-01T00:00:00Z")))), nextCursor = null)),
            )

            val result = repository.startSubmission(TalkSubmissionId("tsb_unknown"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun startWithAnIdFromTheCacheWhenTheRefreshFails() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(items = listOf(submissionDto("tsb_cached", TalkSubmissionStatusDto.Draft(Instant.parse("2026-03-01T00:00:00Z")))), nextCursor = null),
                ),
            )
            repository.startSubmission()
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val start = (repository.startSubmission(TalkSubmissionId("tsb_cached")) as DomainResult.Success).value

            assertEquals(TalkSubmissionId("tsb_cached"), start.draft.id)
        }

    @Test
    fun startFailsWithTheMappedErrorWhenTheRefreshFailsAndNothingIsCached() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.startSubmission()

            assertEquals(DomainResult.Failure(DomainError.Network), result)
        }

    @Test
    fun aReturningSpeakerGetsANewDraftWithTheirPriorSpeakingCopied() =
        runTest {
            talkSubmissionsApi.getMySubmissionsReplies.enqueue(
                NetworkResult.Success(
                    PageDto(
                        items = listOf(submissionDto("tsb_done", TalkSubmissionStatusDto.Submitted(Instant.parse("2026-03-01T00:00:00Z")), priorSpeaking = "DroidCon 2025")),
                        nextCursor = null,
                    ),
                ),
            )

            val start = (repository.startSubmission() as DomainResult.Success).value

            assertEquals(true, start.isReturningSpeaker)
            assertEquals("DroidCon 2025", start.draft.priorSpeaking)
            assertIs<TalkSubmissionStatus.Draft>(start.draft.status)
        }

    @Test
    fun observeInvitationEmitsTheMappedInvitation() =
        runTest {
            talkSubmissionsApi.getPanelInvitationReplies.enqueue(NetworkResult.Success(invitationDto()))

            val invitation = (repository.observeInvitation(TalkSubmissionId("tsb_panel")).first() as DomainResult.Success).value

            assertEquals(TalkSubmissionId("tsb_panel"), invitation.submissionId)
            assertEquals(PanelRole.Moderator, invitation.myRole)
            assertEquals(PanelInviteStatus.Pending, invitation.myStatus)
            assertEquals(Instant.parse("2026-11-07T09:00:00Z"), invitation.expiresAt)
            assertEquals(MemberId("mem_host"), invitation.invitedBy.id)
            assertEquals(listOf(PanelRole.Panelist), invitation.speakers.map { it.role })
        }

    @Test
    fun observeInvitationFailsWithNotFoundWhenTheViewerIsNotInvited() =
        runTest {
            talkSubmissionsApi.getPanelInvitationReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.observeInvitation(TalkSubmissionId("tsb_panel")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun respondReturnsTheUpdatedInvitation() =
        runTest {
            talkSubmissionsApi.respondToPanelInviteReplies.enqueue(NetworkResult.Success(invitationDto(myStatus = PanelInviteStatusDto.ACCEPTED)))

            val result = repository.respondToInvite(TalkSubmissionId("tsb_panel"), accept = true)

            assertEquals(PanelInviteStatus.Accepted, (result as DomainResult.Success).value.myStatus)
        }

    @Test
    fun respondWithA409IsAValidationFailure() =
        runTest {
            talkSubmissionsApi.respondToPanelInviteReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Invitation expired")))

            val result = repository.respondToInvite(TalkSubmissionId("tsb_panel"), accept = true)

            assertIs<DomainError.Validation>((result as DomainResult.Failure).error)
        }

    @Test
    fun respondWith404IsNotFound() =
        runTest {
            talkSubmissionsApi.respondToPanelInviteReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.respondToInvite(TalkSubmissionId("tsb_panel"), accept = false)

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    private fun submissionDto(
        id: String,
        status: TalkSubmissionStatusDto,
        priorSpeaking: String = "",
    ): TalkSubmissionDto =
        TalkSubmissionDto(
            id = id,
            title = "Talk $id",
            format = TalkFormatDto.FULL_SESSION,
            abstract = "Abstract",
            outline = "Outline",
            level = TalkLevelDto.INTERMEDIATE,
            topicIds = emptyList(),
            priorSpeaking = priorSpeaking,
            isFirstTimeSpeaker = false,
            materialLinks = emptyList(),
            panelists = emptyList(),
            ownRole = PanelRoleDto.PANELIST,
            status = status,
        )

    private fun summaryDto(id: String): MemberSummaryDto = MemberSummaryDto(id = id, displayName = "Member $id", githubHandle = "gh-$id", avatarUrl = null)

    private fun invitationDto(myStatus: PanelInviteStatusDto = PanelInviteStatusDto.PENDING): PanelInvitationDto =
        PanelInvitationDto(
            submissionId = "tsb_panel",
            title = "Panel",
            format = TalkFormatDto.PANEL,
            topicIds = emptyList(),
            invitedBy = summaryDto("mem_host"),
            expiresAt = Instant.parse("2026-11-07T09:00:00Z"),
            myStatus = myStatus,
            myRole = PanelRoleDto.MODERATOR,
            speakers = listOf(PanelSpeakerDto(member = summaryDto("mem_other"), role = PanelRoleDto.PANELIST, status = PanelInviteStatusDto.ACCEPTED)),
        )
}
