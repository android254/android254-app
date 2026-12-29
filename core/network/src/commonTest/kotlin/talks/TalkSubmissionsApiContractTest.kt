package ke.kotlinke.android254.core.network.talks

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.NOT_FOUND_JSON
import ke.kotlinke.android254.core.network.fixtures.PANEL_INVITATION_ACCEPTED_JSON
import ke.kotlinke.android254.core.network.fixtures.PANEL_INVITATION_JSON
import ke.kotlinke.android254.core.network.fixtures.PANEL_INVITE_EXPIRED_JSON
import ke.kotlinke.android254.core.network.fixtures.PANEL_INVITE_JSON
import ke.kotlinke.android254.core.network.fixtures.TALK_CONFLICT_JSON
import ke.kotlinke.android254.core.network.fixtures.TALK_SUBMISSIONS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.TALK_SUBMISSION_DRAFT_JSON
import ke.kotlinke.android254.core.network.fixtures.TALK_SUBMISSION_PANEL_SUBMITTED_JSON
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.ProfileLinkDto
import ke.kotlinke.android254.core.network.people.ProfileLinkType
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TalkSubmissionsApiContractTest {
    private val expectedMember =
        MemberDto(
            id = "mem_01",
            displayName = "Zawadi Otieno",
            githubHandle = "zawadi",
            avatarUrl = null,
            headline = "Android engineer",
            bio = null,
            homeChapterId = "chp_nairobi",
            followedChapterIds = listOf("chp_nairobi", "chp_online"),
            topicIds = listOf("top_compose", "top_kmp"),
            links = listOf(ProfileLinkDto(type = ProfileLinkType.GITHUB, url = "https://github.com/zawadi")),
            openToWork = false,
            joinedOn = LocalDate.parse("2026-03-14"),
        )

    private val expectedDraft =
        TalkSubmissionDto(
            id = "tsb_01",
            title = "Compose state without tears",
            format = TalkFormat.FULL_SESSION,
            abstract = "A practical tour of state hoisting.",
            outline = "Problem, three patterns, a demo.",
            level = null,
            topicIds = listOf("top_compose"),
            priorSpeaking = "Two meetup talks in 2026.",
            isFirstTimeSpeaker = false,
            materialLinks = listOf("https://speakerdeck.com/example/compose-state"),
            panelists = emptyList(),
            ownRole = PanelRoleDto.PANELIST,
            status = TalkSubmissionStatusDto.Draft(lastSavedAt = Instant.parse("2027-01-10T09:00:00Z")),
        )

    private val expectedPanel =
        TalkSubmissionDto(
            id = "tsb_02",
            title = "Panel: Android at scale",
            format = TalkFormat.PANEL,
            abstract = "Four engineers on shipping large apps.",
            outline = "Introductions, questions, audience Q&A.",
            level = TalkLevel.ADVANCED,
            topicIds = listOf("top_compose", "top_kmp"),
            priorSpeaking = "Panels at two conferences.",
            isFirstTimeSpeaker = false,
            materialLinks = emptyList(),
            panelists =
                listOf(
                    PanelInviteDto(
                        member = expectedMember,
                        role = PanelRoleDto.PANELIST,
                        expiresAt = Instant.parse("2027-01-17T09:00:00Z"),
                        status = PanelInviteStatus.PENDING,
                    ),
                ),
            ownRole = PanelRoleDto.MODERATOR,
            preferredMonth = YearMonth(2027, 3),
            status = TalkSubmissionStatusDto.Submitted(at = Instant.parse("2027-01-11T12:30:00Z")),
        )

    private val expectedInvite =
        PanelInviteDto(
            member = expectedMember,
            role = PanelRoleDto.PANELIST,
            expiresAt = Instant.parse("2027-01-17T09:00:00Z"),
            status = PanelInviteStatus.PENDING,
        )

    private val expectedInvitation =
        PanelInvitationDto(
            submissionId = "tsb_02",
            title = "Panels that don't run over",
            format = TalkFormat.PANEL,
            topicIds = listOf("top_compose"),
            invitedBy = MemberSummaryDto(id = "mem_01", displayName = "Amara Otieno", githubHandle = "amara", avatarUrl = null),
            expiresAt = Instant.parse("2027-01-17T09:00:00Z"),
            myStatus = PanelInviteStatus.PENDING,
            myRole = PanelRoleDto.PANELIST,
            speakers =
                listOf(
                    PanelSpeakerDto(
                        member = MemberSummaryDto(id = "mem_01", displayName = "Amara Otieno", githubHandle = "amara", avatarUrl = null),
                        role = PanelRoleDto.MODERATOR,
                        status = PanelInviteStatus.ACCEPTED,
                    ),
                    PanelSpeakerDto(
                        member = MemberSummaryDto(id = "mem_07", displayName = "Wanjiru Kamau", githubHandle = "wanjiru", avatarUrl = null),
                        role = PanelRoleDto.PANELIST,
                        status = PanelInviteStatus.PENDING,
                    ),
                ),
        )

    @Test
    fun `GET my submissions sends paging and decodes a draft with a null level`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TALK_SUBMISSIONS_PAGE_JSON)
                    },
                )

            val result = api.getMySubmissions(cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedDraft), nextCursor = "cur_2")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/talk-submissions", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `GET my submissions leaves out cursor and limit when they are null`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            api.getMySubmissions(cursor = null, limit = null)

            val parameters = sent.single().url.parameters
            assertNull(parameters["cursor"])
            assertNull(parameters["limit"])
        }

    @Test
    fun `GET submission decodes a submitted panel with its nested panel invite`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TALK_SUBMISSION_PANEL_SUBMITTED_JSON)
                    },
                )

            val result = api.getSubmission("tsb_02")

            assertEquals(NetworkResult.Success(expectedPanel), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/talk-submissions/tsb_02", request.url.encodedPath)
        }

    @Test
    fun `GET submission decodes the organisers' ACCEPTED and DECLINED statuses`() =
        runTest {
            val draftStatus = "\"type\": \"DRAFT\", \"lastSavedAt\": \"2027-01-10T09:00:00Z\""
            val cases =
                mapOf(
                    "\"type\": \"ACCEPTED\", \"submittedAt\": \"2027-01-02T09:00:00Z\"" to
                        TalkSubmissionStatusDto.Accepted(submittedAt = Instant.parse("2027-01-02T09:00:00Z")),
                    "\"type\": \"ACCEPTED\", \"submittedAt\": \"2027-01-02T09:00:00Z\", \"slot\": {\"eventId\": \"evt_05\", \"sessionId\": \"ses_12\", \"eventTitle\": \"February meetup\", \"startsAt\": \"2027-02-23T15:30:00Z\", \"venueName\": \"Main hall\"}" to
                        TalkSubmissionStatusDto.Accepted(
                            submittedAt = Instant.parse("2027-01-02T09:00:00Z"),
                            slot = TalkSlotDto("evt_05", "ses_12", "February meetup", Instant.parse("2027-02-23T15:30:00Z"), "Main hall"),
                        ),
                    "\"type\": \"DECLINED\", \"submittedAt\": \"2027-01-02T09:00:00Z\"" to
                        TalkSubmissionStatusDto.Declined(submittedAt = Instant.parse("2027-01-02T09:00:00Z")),
                    "\"type\": \"SUBMITTED\", \"at\": \"2027-01-02T09:00:00Z\"" to
                        TalkSubmissionStatusDto.Submitted(at = Instant.parse("2027-01-02T09:00:00Z")),
                    "\"type\": \"SUBMITTED\", \"at\": \"2027-01-02T09:00:00Z\", \"editedAt\": \"2027-01-05T09:00:00Z\"" to
                        TalkSubmissionStatusDto.Submitted(Instant.parse("2027-01-02T09:00:00Z"), Instant.parse("2027-01-05T09:00:00Z")),
                )
            for ((statusJson, expectedStatus) in cases) {
                val body = TALK_SUBMISSION_DRAFT_JSON.replace(draftStatus, statusJson)
                val api = KtorTalkSubmissionsApi(mockClient { respondJson(body) })

                val result = api.getSubmission("tsb_01")

                assertEquals(NetworkResult.Success(expectedDraft.copy(status = expectedStatus)), result)
            }
        }

    @Test
    fun `GET unknown submission gives NotFound`() =
        runTest {
            val api = KtorTalkSubmissionsApi(mockClient { respondJson(NOT_FOUND_JSON, HttpStatusCode.NotFound) })

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.getSubmission("tsb_missing"))
        }

    @Test
    fun `PUT submission sends the draft as the body and decodes the saved draft`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TALK_SUBMISSION_DRAFT_JSON)
                    },
                )

            val result = api.saveSubmission("tsb_01", expectedDraft)

            assertEquals(NetworkResult.Success(expectedDraft), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/talk-submissions/tsb_01", request.url.encodedPath)
            assertEquals(
                JsonObject(Json.parseToJsonElement(TALK_SUBMISSION_DRAFT_JSON).withoutNulls() + ("preferredMonth" to JsonNull)),
                request.jsonBody(),
            )
        }

    @Test
    fun `PUT submission sends the month the speaker chose`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TALK_SUBMISSION_DRAFT_JSON)
                    },
                )

            api.saveSubmission("tsb_01", expectedDraft.copy(preferredMonth = YearMonth(2027, 3)))

            assertEquals(JsonPrimitive("2027-03"), sent.single().jsonBody().jsonObject["preferredMonth"])
        }

    @Test
    fun `GET talk months decodes the open months`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":["2027-01","2027-02","2027-10"]}""")
                    },
                )

            val result = api.getTalkMonths()

            assertEquals(
                NetworkResult.Success(TalkMonthsDto(listOf(YearMonth(2027, 1), YearMonth(2027, 2), YearMonth(2027, 10)))),
                result,
            )
            assertEquals("GET", sent.single().method.value)
            assertEquals("/v1/me/talk-months", sent.single().url.encodedPath)
        }

    @Test
    fun `PUT submission on a submitted talk gives Conflict with its message`() =
        runTest {
            val api = KtorTalkSubmissionsApi(mockClient { respondJson(TALK_CONFLICT_JSON, HttpStatusCode.Conflict) })

            val result = api.saveSubmission("tsb_02", expectedPanel)

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("Already submitted.")), result)
        }

    @Test
    fun `POST submit sends the idempotency key and decodes the submitted talk`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(TALK_SUBMISSION_PANEL_SUBMITTED_JSON)
                    },
                )

            val result = api.submit("tsb_02", idempotencyKey = "key-submit-1")

            assertEquals(NetworkResult.Success(expectedPanel), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/talk-submissions/tsb_02/submit", request.url.encodedPath)
            assertEquals("key-submit-1", request.headers["Idempotency-Key"])
        }

    @Test
    fun `POST panelists sends the member and idempotency key and decodes the invite`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(PANEL_INVITE_JSON, HttpStatusCode.Created)
                    },
                )

            val result =
                api.invitePanelist("tsb_02", memberId = "mem_01", role = PanelRoleDto.PANELIST, idempotencyKey = "key-invite-1")

            assertEquals(NetworkResult.Success(expectedInvite), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/talk-submissions/tsb_02/panelists", request.url.encodedPath)
            assertEquals("key-invite-1", request.headers["Idempotency-Key"])
            assertEquals(
                buildJsonObject {
                    put("memberId", "mem_01")
                    put("role", "PANELIST")
                },
                request.jsonBody(),
            )
        }

    @Test
    fun `POST panelists for a member already invited gives Conflict with its message`() =
        runTest {
            val api =
                KtorTalkSubmissionsApi(
                    mockClient {
                        respondJson("""{"code":"CONFLICT","message":"Already invited."}""", HttpStatusCode.Conflict)
                    },
                )

            val result =
                api.invitePanelist("tsb_02", memberId = "mem_01", role = PanelRoleDto.PANELIST, idempotencyKey = "key-invite-2")

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("Already invited.")), result)
        }

    @Test
    fun `DELETE my panel seat gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.leavePanel("tsb_02")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/talk-submissions/tsb_02/panelists/me", request.url.encodedPath)
        }

    @Test
    fun `DELETE submission sends the talk's path and succeeds on 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.deleteSubmission("tsb_02")

            assertEquals(NetworkResult.Success(Unit), result)
            assertEquals("DELETE", sent.single().method.value)
            assertEquals("/v1/me/talk-submissions/tsb_02", sent.single().url.encodedPath)
        }

    @Test
    fun `GET submission decodes every format the contract lists`() =
        runTest {
            val cases =
                mapOf(
                    "LIGHTNING" to TalkFormat.LIGHTNING,
                    "FULL_SESSION" to TalkFormat.FULL_SESSION,
                    "WORKSHOP" to TalkFormat.WORKSHOP,
                    "PANEL" to TalkFormat.PANEL,
                )
            for ((formatJson, expectedFormat) in cases) {
                val body = TALK_SUBMISSION_DRAFT_JSON.replace("\"format\": \"FULL_SESSION\"", "\"format\": \"$formatJson\"")
                val api = KtorTalkSubmissionsApi(mockClient { respondJson(body) })

                val result = api.getSubmission("tsb_01")

                assertEquals(NetworkResult.Success(expectedDraft.copy(format = expectedFormat)), result)
            }
        }

    @Test
    fun `GET submission decodes a MODERATOR own role`() =
        runTest {
            val body = TALK_SUBMISSION_DRAFT_JSON.replace("\"ownRole\": \"PANELIST\"", "\"ownRole\": \"MODERATOR\"")
            val api = KtorTalkSubmissionsApi(mockClient { respondJson(body) })

            val result = api.getSubmission("tsb_01")

            assertEquals(NetworkResult.Success(expectedDraft.copy(ownRole = PanelRoleDto.MODERATOR)), result)
        }

    @Test
    fun `GET panel invitation sends the path and decodes the viewer's invitation`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(PANEL_INVITATION_JSON)
                    },
                )

            val result = api.getPanelInvitation("tsb_02")

            assertEquals(NetworkResult.Success(expectedInvitation), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/panel-invites/tsb_02", request.url.encodedPath)
        }

    @Test
    fun `GET panel invitation gives NotFound when the viewer is not invited`() =
        runTest {
            val api = KtorTalkSubmissionsApi(mockClient { respondJson(NOT_FOUND_JSON, HttpStatusCode.NotFound) })

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.getPanelInvitation("tsb_missing"))
        }

    @Test
    fun `POST panel invite response sends accept and decodes the updated invitation`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorTalkSubmissionsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(PANEL_INVITATION_ACCEPTED_JSON)
                    },
                )

            val result = api.respondToPanelInvite("tsb_02", accept = true)

            assertEquals(
                NetworkResult.Success(
                    expectedInvitation.copy(
                        myStatus = PanelInviteStatus.ACCEPTED,
                        speakers =
                            expectedInvitation.speakers.map { speaker ->
                                if (speaker.member.id == "mem_07") {
                                    speaker.copy(status = PanelInviteStatus.ACCEPTED)
                                } else {
                                    speaker
                                }
                            },
                    ),
                ),
                result,
            )
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/panel-invites/tsb_02/response", request.url.encodedPath)
            assertEquals(buildJsonObject { put("accept", true) }, request.jsonBody())
        }

    @Test
    fun `POST panel invite response on an expired invite gives Conflict with its message`() =
        runTest {
            val api = KtorTalkSubmissionsApi(mockClient { respondJson(PANEL_INVITE_EXPIRED_JSON, HttpStatusCode.Conflict) })

            val result = api.respondToPanelInvite("tsb_02", accept = false)

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("The invite has expired.")), result)
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }

    /** Drops the `null` fields, which the app's JSON leaves out when it encodes a body. */
    private fun JsonElement.withoutNulls(): JsonObject = JsonObject(jsonObject.filterValues { it != JsonNull })
}
