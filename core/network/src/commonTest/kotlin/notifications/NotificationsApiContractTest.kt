package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.NOTIFICATIONS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.NOT_FOUND_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class NotificationsApiContractTest {
    private val expectedPage =
        PageDto(
            items =
                listOf(
                    NotificationDto(
                        id = "not_08",
                        type = NotificationType.GENERAL,
                        title = "Welcome",
                        body = "Thanks for joining Android254.",
                        createdAt = Instant.parse("2027-01-12T08:00:00Z"),
                        isRead = true,
                        target = NotificationTargetDto.None,
                    ),
                    NotificationDto(
                        id = "not_07",
                        type = NotificationType.TALK_ACCEPTED,
                        title = "Your talk was accepted",
                        body = "Compose state without tears is on the 22 January agenda.",
                        createdAt = Instant.parse("2027-01-11T10:00:00Z"),
                        isRead = false,
                        target = NotificationTargetDto.TalkSubmission(id = "tsb_01"),
                    ),
                    NotificationDto(
                        id = "not_06",
                        type = NotificationType.MEETUP_REMINDER,
                        title = "Meetup tomorrow",
                        body = "The Nairobi meetup starts at 18:00.",
                        createdAt = Instant.parse("2027-01-10T09:00:00Z"),
                        isRead = false,
                        target = NotificationTargetDto.Event(id = "evt_2701"),
                    ),
                    NotificationDto(
                        id = "not_05",
                        type = NotificationType.MENTOR_ASSIGNED,
                        title = "Mentor assigned",
                        body = "Wanjiru Kamau will mentor you.",
                        createdAt = Instant.parse("2027-01-09T16:45:00Z"),
                        isRead = false,
                        target = NotificationTargetDto.Member(id = "mem_07"),
                    ),
                    NotificationDto(
                        id = "not_04",
                        type = NotificationType.RECORDING_AVAILABLE,
                        title = "Recording ready",
                        body = "The Compose session recording is online.",
                        createdAt = Instant.parse("2027-01-08T12:00:00Z"),
                        isRead = true,
                        target = NotificationTargetDto.Session(eventId = "evt_2701", sessionId = "ses_01"),
                    ),
                    NotificationDto(
                        id = "not_03",
                        type = NotificationType.TRENDING_TOPIC,
                        title = "Compose is trending",
                        body = "Compose is trending in Nairobi.",
                        createdAt = Instant.parse("2027-01-07T07:30:00Z"),
                        isRead = false,
                        target = NotificationTargetDto.Topic(id = "top_compose"),
                    ),
                    NotificationDto(
                        id = "not_02",
                        type = NotificationType.WAITLIST_PROMOTED,
                        title = "You are going",
                        body = "A place opened up for you.",
                        createdAt = Instant.parse("2027-01-06T18:20:00Z"),
                        isRead = true,
                        target = NotificationTargetDto.Event(id = "evt_2702"),
                    ),
                    NotificationDto(
                        id = "not_01",
                        type = NotificationType.GENERAL,
                        title = "New job",
                        body = "A role matching your topics was posted.",
                        createdAt = Instant.parse("2027-01-05T11:00:00Z"),
                        isRead = false,
                        target = NotificationTargetDto.Job(id = "job_12"),
                    ),
                ),
            nextCursor = "cur_2",
        )

    @Test
    fun `GET notifications sends paging and decodes every type and target case`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorNotificationsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(NOTIFICATIONS_PAGE_JSON)
                    },
                )

            val result = api.getNotifications(cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(expectedPage), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/me/notifications", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `a type and a target this version doesn't know keep the rest of the page`() =
        runTest {
            val api =
                KtorNotificationsApi(
                    mockClient {
                        respondJson(
                            """
                            {"items":[
                              {"id":"not_02","type":"BADGE_EARNED","title":"New badge","body":"b","createdAt":"2027-01-12T08:00:00Z","isRead":false,"target":{"type":"BADGE","id":"first_talk"}},
                              {"id":"not_01","type":"EVENT_CANCELLED","title":"Event cancelled","body":"b","createdAt":"2027-01-11T08:00:00Z","isRead":false,"target":{"type":"EVENT","id":"evt_2701"}}
                            ],"nextCursor":null}
                            """.trimIndent(),
                        )
                    },
                )

            val page = (api.getNotifications(cursor = null, limit = null) as NetworkResult.Success).value

            assertEquals(
                listOf(
                    NotificationType.GENERAL to NotificationTargetDto.None,
                    NotificationType.EVENT_CANCELLED to NotificationTargetDto.Event("evt_2701"),
                ),
                page.items.map { it.type to it.target },
            )
        }

    @Test
    fun `GET notifications leaves out cursor and limit when they are null`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorNotificationsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            api.getNotifications(cursor = null, limit = null)

            val parameters = sent.single().url.parameters
            assertNull(parameters["cursor"])
            assertNull(parameters["limit"])
        }

    @Test
    fun `POST read sends the request and gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorNotificationsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.markRead("not_01")

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/notifications/not_01/read", request.url.encodedPath)
        }

    @Test
    fun `POST read for an unknown notification gives NotFound`() =
        runTest {
            val api = KtorNotificationsApi(mockClient { respondJson(NOT_FOUND_JSON, HttpStatusCode.NotFound) })

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), api.markRead("not_missing"))
        }

    @Test
    fun `POST read-all sends the request and gives Success Unit on a 204`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorNotificationsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("", HttpStatusCode.NoContent)
                    },
                )

            val result = api.markAllRead()

            assertEquals(NetworkResult.Success(Unit), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/me/notifications/read-all", request.url.encodedPath)
        }

    @Test
    fun `POST read-all without a token gives Unauthorized`() =
        runTest {
            val api =
                KtorNotificationsApi(
                    mockClient {
                        respondJson("""{"code":"UNAUTHORIZED","message":"Sign in first."}""", HttpStatusCode.Unauthorized)
                    },
                )

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), api.markAllRead())
        }
}
