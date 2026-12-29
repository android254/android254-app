package ke.kotlinke.android254.core.network.people

import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.MEMBERS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_ORGANISER_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_TAGGED_JSON
import ke.kotlinke.android254.core.network.fixtures.MEMBER_TALKS_JSON
import ke.kotlinke.android254.core.network.fixtures.ONBOARDED_MEMBER_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MembersApiContractTest {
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
            links = listOf(ProfileLinkDto(ProfileLinkType.GITHUB, "https://github.com/zawadi")),
            openToWork = false,
            joinedOn = LocalDate.parse("2026-03-14"),
        )

    @Test
    fun `GET me decodes the signed-in member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.getMe()

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me", request.url.encodedPath)
        }

    @Test
    fun `DELETE me gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.deleteMe()

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me", request.url.encodedPath)
        }

    @Test
    fun `PUT me onboarding decodes the member with the time onboarding finished`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(ONBOARDED_MEMBER_JSON)
                    },
                )

            val result = api.completeOnboarding()

            assertEquals(
                NetworkResult.Success(expectedMember.copy(onboardingCompletedAt = Instant.parse("2026-11-22T08:40:00.123Z"))),
                result,
            )
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/onboarding", request.url.encodedPath)
        }

    @Test
    fun `GET members by ID decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result = api.getMember("mem_01")

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/members/mem_01", request.url.encodedPath)
        }

    @Test
    fun `search sends q, cursor and limit and decodes nextCursor`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBERS_PAGE_JSON)
                    },
                )

            val result = api.searchMembers(query = "zaw", cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedMember), nextCursor = "cur_2")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/members", request.url.encodedPath)
            assertEquals("zaw", request.url.parameters["q"])
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `search on the last page decodes a null nextCursor and omits the unset parameters`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[$MEMBER_JSON],"nextCursor":null}""")
                    },
                )

            val result = api.searchMembers(query = "zaw", cursor = null, limit = null)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedMember), nextCursor = null)), result)
            val request = sent.single()
            assertEquals("zaw", request.url.parameters["q"])
            assertNull(request.url.parameters["cursor"])
            assertNull(request.url.parameters["limit"])
        }

    @Test
    fun `PUT me sends the profile update and decodes the member`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            val result =
                api.updateMe(
                    ProfileUpdateDto(
                        displayName = "Zawadi Otieno",
                        headline = "Android engineer",
                        bio = null,
                        links = listOf(ProfileLinkDto(ProfileLinkType.GITHUB, "https://github.com/zawadi")),
                        openToWork = false,
                    ),
                )

            assertEquals(NetworkResult.Success(expectedMember), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me", request.url.encodedPath)
            // `explicitNulls = false` drops the null `bio`, so it isn't in the body.
            assertEquals(
                buildJsonObject {
                    put("displayName", "Zawadi Otieno")
                    put("headline", "Android engineer")
                    put(
                        "links",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("type", "GITHUB")
                                    put("url", "https://github.com/zawadi")
                                },
                            )
                        },
                    )
                    put("openToWork", false)
                },
                request.jsonBody(),
            )
        }

    @Test
    fun `GET members directory sends q, tag, openToWork, cursor and limit`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBERS_PAGE_JSON)
                    },
                )

            val result = api.getDirectory(q = "zaw", tag = "mentor", openToWork = true, cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedMember), nextCursor = "cur_2")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/members/directory", request.url.encodedPath)
            assertEquals("zaw", request.url.parameters["q"])
            assertEquals("mentor", request.url.parameters["tag"])
            assertEquals("true", request.url.parameters["openToWork"])
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `GET members directory sends an empty q and leaves out the unset filters`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            api.getDirectory(q = "", tag = null, openToWork = false, cursor = null, limit = null)

            val parameters = sent.single().url.parameters
            assertEquals("", parameters["q"])
            assertNull(parameters["tag"])
            assertNull(parameters["openToWork"])
            assertNull(parameters["cursor"])
            assertNull(parameters["limit"])
        }

    @Test
    fun `GET members directory for a guest gives Unauthorized`() =
        runTest {
            val api =
                KtorMembersApi(
                    mockClient { respondJson("""{"code":"UNAUTHORIZED"}""", HttpStatusCode.Unauthorized) },
                )

            assertEquals(
                NetworkResult.Failure(NetworkError.Unauthorized),
                api.getDirectory(q = "", tag = null, openToWork = false, cursor = null, limit = null),
            )
        }

    @Test
    fun `GET suggested members sends the request and decodes the items`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[$MEMBER_JSON]}""")
                    },
                )

            val result = api.getSuggestions()

            assertEquals(NetworkResult.Success(ItemsDto(listOf(expectedMember))), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/suggested-members", request.url.encodedPath)
        }

    @Test
    fun `GET member talks sends the request and decodes the talks`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_TALKS_JSON)
                    },
                )

            val result = api.getTalks("mem_01")

            assertEquals(
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            MemberTalkDto(
                                sessionId = "ses_01",
                                eventId = "evt_01",
                                title = "Compose in production",
                                eventTitle = "Nairobi meetup",
                                startsAt = Instant.parse("2027-01-23T10:00:00Z"),
                                minutes = 30,
                            ),
                        ),
                    ),
                ),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/members/mem_01/talks", request.url.encodedPath)
        }

    @Test
    fun `POST mentorship request gives Success Unit on a 201`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.Created)
                    },
                )

            val result = api.requestMentorship("mem_01")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/members/mem_01/mentorship-requests", request.url.encodedPath)
        }

    @Test
    fun `member with tags and acceptsMentees decodes them`() =
        runTest {
            val api = KtorMembersApi(mockClient { respondJson(MEMBER_TAGGED_JSON) })

            val result = api.getMe()

            assertEquals(
                NetworkResult.Success(
                    expectedMember.copy(
                        tags = listOf(TagDto(id = "mentor", label = "Mentor")),
                        acceptsMentees = true,
                    ),
                ),
                result,
            )
        }

    @Test
    fun `member without tags or acceptsMentees decodes to the defaults`() =
        runTest {
            val api = KtorMembersApi(mockClient { respondJson(MEMBER_JSON) })

            val result = api.getMe() as NetworkResult.Success

            assertEquals(emptyList(), result.value.tags)
            assertEquals(false, result.value.acceptsMentees)
        }

    @Test
    fun `member without isOrganiser decodes to false`() =
        runTest {
            val api = KtorMembersApi(mockClient { respondJson(MEMBER_JSON) })

            val result = api.getMe() as NetworkResult.Success

            assertEquals(false, result.value.isOrganiser)
        }

    @Test
    fun `member with isOrganiser true decodes to true`() =
        runTest {
            val api = KtorMembersApi(mockClient { respondJson(MEMBER_ORGANISER_JSON) })

            val result = api.getMe() as NetworkResult.Success

            assertEquals(true, result.value.isOrganiser)
        }

    @Test
    fun `PUT photo sends the picture itself as a JPEG`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            assertEquals(NetworkResult.Success(expectedMember), api.setPhoto(byteArrayOf(1, 2, 3)))

            val request = sent.single()
            val body = request.body as OutgoingContent.ByteArrayContent
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/photo", request.url.encodedPath)
            assertEquals(ContentType.Image.JPEG, body.contentType)
            assertEquals(listOf<Byte>(1, 2, 3), body.bytes().toList())
        }

    @Test
    fun `DELETE photo gives the member back`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorMembersApi(
                    mockClient { request ->
                        sent += request
                        respondJson(MEMBER_JSON)
                    },
                )

            assertEquals(NetworkResult.Success(expectedMember), api.removePhoto())

            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/me/photo", request.url.encodedPath)
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
