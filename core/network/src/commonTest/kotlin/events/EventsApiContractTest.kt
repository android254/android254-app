package ke.kotlinke.android254.core.network.events

import io.ktor.client.request.HttpRequestData
import ke.kotlinke.android254.core.network.NetworkJson
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.ATTENDEES_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.EVENTS_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.EVENT_IN_PERSON_JSON
import ke.kotlinke.android254.core.network.fixtures.EVENT_ONLINE_JSON
import ke.kotlinke.android254.core.network.fixtures.SESSIONS_JSON
import ke.kotlinke.android254.core.network.fixtures.SESSION_WITHOUT_POLL_JSON
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class EventsApiContractTest {
    private val expectedSponsor =
        SponsorDto(
            id = "spn_kasha",
            name = "Kasha Health",
            logoUrl = "https://cdn.example.com/kasha.png",
            websiteUrl = null,
            description = null,
        )

    private val expectedInPersonEvent =
        EventDto(
            id = "evt_2701",
            chapterId = "chp_nairobi",
            title = "Android254 January meetup",
            description = "Compose, coroutines and a lightning round.",
            startsAt = Instant.parse("2027-01-22T15:00:00Z"),
            endsAt = Instant.parse("2027-01-22T18:00:00Z"),
            doorsOpenAt = Instant.parse("2027-01-22T14:00:00Z"),
            location =
                EventLocationDto.InPerson(
                    VenueDto(
                        id = "ven_01",
                        name = "Kasha Hub",
                        address = "Westlands, Nairobi",
                        directions = "Lifts on the left after security. Bring an ID.",
                        wifi = WifiInfoDto(network = "Android254", password = "compose2027"),
                        mapUrl = null,
                    ),
                ),
            capacity = 120,
            goingCount = 85,
            sessionCount = 6,
            status = EventStatus.SCHEDULED,
            sponsors = listOf(EventSponsorDto(expectedSponsor, SponsorRole.HOST)),
            coverImageUrl = null,
        )

    private val expectedOnlineEvent =
        EventDto(
            id = "evt_2702",
            chapterId = "chp_online",
            title = "Online Kotlin hour",
            description = "Flows in practice.",
            startsAt = Instant.parse("2027-02-05T17:00:00Z"),
            endsAt = Instant.parse("2027-02-05T18:00:00Z"),
            doorsOpenAt = Instant.parse("2027-02-05T16:55:00Z"),
            location = EventLocationDto.Online(joinUrl = "https://meet.example.com/android254"),
            capacity = null,
            goingCount = 12,
            sessionCount = 1,
            status = EventStatus.CANCELLED,
            sponsors = emptyList(),
            coverImageUrl = "https://cdn.example.com/cover.png",
        )

    private val expectedSpeaker =
        SpeakerDto(
            id = "spk_01",
            name = "Wanjiru Kamau",
            headline = "Android lead",
            company = "Safaricom",
            avatarUrl = null,
            bio = null,
            memberId = "mem_07",
            tag = "Google Developer Expert",
        )

    private val expectedSessionWithPoll =
        SessionDto(
            id = "ses_01",
            eventId = "evt_2701",
            title = "Compose state without tears",
            description = "Where state lives and why.",
            format = SessionFormat.TALK,
            startsAt = Instant.parse("2027-01-22T15:20:00Z"),
            endsAt = Instant.parse("2027-01-22T15:45:00Z"),
            speakers = listOf(expectedSpeaker),
            room = "Hall A",
            poll = LivePollDto(sponsor = expectedSponsor, isOpen = true),
            topics =
                listOf(
                    TopicDto("top_compose", "Compose", "STACK", "Declarative UI on Android."),
                    TopicDto("top_architecture", "Architecture", "ARCHITECTURE", null),
                ),
            takeaways =
                listOf(
                    SessionTakeawayDto("Where state should live", "Hoist it to the lowest common ancestor."),
                    SessionTakeawayDto("When to use remember", null),
                    SessionTakeawayDto("How to test state holders", "Plain functions and a fake clock."),
                ),
            resources =
                listOf(
                    SessionResourceDto(
                        SessionResourceKindDto.SLIDES,
                        "https://slides.example.com/compose-state.pdf",
                        "PDF · 14 MB",
                    ),
                    SessionResourceDto(
                        SessionResourceKindDto.DEMO_REPO,
                        "https://github.com/android254/compose-previews",
                        "android254/compose-previews",
                    ),
                    SessionResourceDto(SessionResourceKindDto.RECORDING, url = null, detail = null),
                ),
        )

    private val expectedSessionWithoutPoll =
        SessionDto(
            id = "ses_02",
            eventId = "evt_2701",
            title = "Lunch",
            description = "Food and networking.",
            format = SessionFormat.BREAK,
            startsAt = Instant.parse("2027-01-22T16:00:00Z"),
            endsAt = Instant.parse("2027-01-22T16:30:00Z"),
            speakers = emptyList(),
            room = null,
            poll = null,
        )

    @Test
    fun anOnlineLocationWithoutItsJoinLinkIsRead() {
        val expected = EventLocationDto.Online(joinUrl = null)

        assertEquals<EventLocationDto>(expected, NetworkJson.decodeFromString(EventLocationDto.serializer(), """{ "type": "ONLINE", "joinUrl": null }"""))
        assertEquals<EventLocationDto>(expected, NetworkJson.decodeFromString(EventLocationDto.serializer(), """{ "type": "ONLINE" }"""))
    }

    @Test
    fun `GET chapter events decodes an in-person event and sends the cursor and limit`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(EVENTS_PAGE_JSON)
                    },
                )

            val result = api.getChapterEvents(chapterId = "chp_nairobi", cursor = "cur_1", limit = 20)

            assertEquals(NetworkResult.Success(PageDto(listOf(expectedInPersonEvent), nextCursor = "cur_2")), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/chapters/chp_nairobi/events", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
        }

    @Test
    fun `GET chapter events omits the unset parameters`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            val result = api.getChapterEvents(chapterId = "chp_nairobi", cursor = null, limit = null)

            assertEquals(NetworkResult.Success(PageDto(emptyList<EventDto>(), nextCursor = null)), result)
            val request = sent.single()
            assertNull(request.url.parameters["cursor"])
            assertNull(request.url.parameters["limit"])
        }

    @Test
    fun `GET event decodes an online event with a null capacity`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(EVENT_ONLINE_JSON)
                    },
                )

            val result = api.getEvent("evt_2702")

            assertEquals(NetworkResult.Success(expectedOnlineEvent), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2702", request.url.encodedPath)
        }

    @Test
    fun `GET event decodes an in-person event`() =
        runTest {
            val api = KtorEventsApi(mockClient { respondJson(EVENT_IN_PERSON_JSON) })

            val result = api.getEvent("evt_2701")

            assertEquals(NetworkResult.Success(expectedInPersonEvent), result)
        }

    @Test
    fun `GET attendees decodes the member summaries and sends the cursor and limit`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(ATTENDEES_PAGE_JSON)
                    },
                )

            val result = api.getAttendees(eventId = "evt_2701", cursor = "cur_1", limit = 10)

            val expected =
                PageDto(
                    listOf(MemberSummaryDto("mem_01", "Zawadi Otieno", "zawadi", avatarUrl = null)),
                    nextCursor = "cur_2",
                )
            assertEquals(NetworkResult.Success(expected), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/attendees", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("10", request.url.parameters["limit"])
        }

    @Test
    fun `GET sessions decodes a session with a poll and a session with no poll`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(SESSIONS_JSON)
                    },
                )

            val result = api.getSessions("evt_2701")

            assertEquals(
                NetworkResult.Success(ItemsDto(listOf(expectedSessionWithPoll, expectedSessionWithoutPoll))),
                result,
            )
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/sessions", request.url.encodedPath)
        }

    @Test
    fun `GET session decodes a session whose poll is null`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorEventsApi(
                    mockClient { request ->
                        sent += request
                        respondJson(SESSION_WITHOUT_POLL_JSON)
                    },
                )

            val result = api.getSession("ses_02")

            assertEquals(NetworkResult.Success(expectedSessionWithoutPoll), result)
            assertEquals("/v1/sessions/ses_02", sent.single().url.encodedPath)
        }
}
