package ke.kotlinke.android254.core.network.attendance

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.fixtures.ALREADY_CHECKED_IN_JSON
import ke.kotlinke.android254.core.network.fixtures.CHECKED_IN_JSON
import ke.kotlinke.android254.core.network.fixtures.CHECK_INS_RECENT_PAGE_JSON
import ke.kotlinke.android254.core.network.fixtures.CHECK_IN_SUMMARY_JSON
import ke.kotlinke.android254.core.network.fixtures.CHECK_IN_SUMMARY_UNLIMITED_JSON
import ke.kotlinke.android254.core.network.fixtures.CONFLICT_JSON
import ke.kotlinke.android254.core.network.fixtures.NOT_ON_LIST_JSON
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class CheckInApiContractTest {
    private val checkedIn =
        CheckInResultDto.CheckedIn(
            attendeeName = "Zawadi Otieno",
            entryType = EntryType.GENERAL,
            at = Instant.parse("2027-01-22T14:30:00Z"),
        )

    @Test
    fun `check-in with a QR payload sends it as type and value with the idempotency key`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CHECKED_IN_JSON)
                    },
                )

            val result =
                api.checkIn(
                    "evt_2701",
                    CheckInCodeDto.QrPayload("A254:tkt_9981:sig_3f9a"),
                    idempotencyKey = "key-checkin-1",
                )

            assertEquals(NetworkResult.Success(checkedIn), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/events/evt_2701/check-ins", request.url.encodedPath)
            assertEquals("key-checkin-1", request.headers["Idempotency-Key"])
            assertEquals(
                Json.parseToJsonElement("""{"type":"QR_PAYLOAD","value":"A254:tkt_9981:sig_3f9a"}"""),
                request.jsonBody(),
            )
        }

    @Test
    fun `check-in with a short code sends it as type and value`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson(NOT_ON_LIST_JSON)
                    },
                )

            api.checkIn("evt_2701", CheckInCodeDto.ShortCode("AB12CD"), idempotencyKey = "key-checkin-2")

            val request = sent.single()
            assertEquals("key-checkin-2", request.headers["Idempotency-Key"])
            assertEquals(
                Json.parseToJsonElement("""{"type":"SHORT_CODE","value":"AB12CD"}"""),
                request.jsonBody(),
            )
        }

    @Test
    fun `check-in decodes every check-in result case`() =
        runTest {
            val cases =
                listOf(
                    CHECKED_IN_JSON to checkedIn,
                    ALREADY_CHECKED_IN_JSON to
                        CheckInResultDto.AlreadyCheckedIn(
                            attendeeName = "Zawadi Otieno",
                            firstCheckedInAt = Instant.parse("2027-01-22T14:30:00Z"),
                        ),
                    NOT_ON_LIST_JSON to CheckInResultDto.NotOnList(scannedCode = "AB12CD"),
                )

            cases.forEach { (json, expected) ->
                val api = KtorCheckInApi(mockClient { respondJson(json) })

                val result =
                    api.checkIn("evt_2701", CheckInCodeDto.ShortCode("AB12CD"), idempotencyKey = "key-checkin-3")

                assertEquals(NetworkResult.Success(expected), result)
            }
        }

    @Test
    fun `check-in with a CONFLICT reply gives Conflict with its message`() =
        runTest {
            val api =
                KtorCheckInApi(
                    mockClient {
                        respondJson(
                            """{"code":"CONFLICT","message":"Online events have no door check-in."}""",
                            status = HttpStatusCode.Conflict,
                        )
                    },
                )

            val result = api.checkIn("evt_2701", CheckInCodeDto.ShortCode("AB12CD"), idempotencyKey = "key-checkin-4")

            assertEquals(
                NetworkResult.Failure(NetworkError.Conflict("Online events have no door check-in.")),
                result,
            )
        }

    @Test
    fun `undo decodes every check-in result case`() =
        runTest {
            val cases =
                listOf(
                    CHECKED_IN_JSON to checkedIn,
                    ALREADY_CHECKED_IN_JSON to
                        CheckInResultDto.AlreadyCheckedIn(
                            attendeeName = "Zawadi Otieno",
                            firstCheckedInAt = Instant.parse("2027-01-22T14:30:00Z"),
                        ),
                    NOT_ON_LIST_JSON to CheckInResultDto.NotOnList(scannedCode = "AB12CD"),
                )

            cases.forEach { (json, expected) ->
                val api = KtorCheckInApi(mockClient { respondJson(json) })

                val result = api.undoLastCheckIn("evt_2701", idempotencyKey = "key-undo-1")

                assertEquals(NetworkResult.Success(expected), result)
            }
        }

    @Test
    fun `undo sends the idempotency key and decodes the undone check-in`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CHECKED_IN_JSON)
                    },
                )

            val result = api.undoLastCheckIn("evt_2701", idempotencyKey = "key-undo-1")

            assertEquals(NetworkResult.Success(checkedIn), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/events/evt_2701/check-ins/undo", request.url.encodedPath)
            assertEquals("key-undo-1", request.headers["Idempotency-Key"])
        }

    @Test
    fun `undo with nothing to undo gives Conflict with its message`() =
        runTest {
            val api =
                KtorCheckInApi(
                    mockClient {
                        respondJson(CONFLICT_JSON, status = HttpStatusCode.Conflict)
                    },
                )

            val result = api.undoLastCheckIn("evt_2701", idempotencyKey = "key-undo-1")

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("Nothing to undo.")), result)
        }

    @Test
    fun `GET check-in summary decodes the summary`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CHECK_IN_SUMMARY_JSON)
                    },
                )

            val result = api.getSummary("evt_2701")

            val expected = CheckInSummaryDto(eventId = "evt_2701", checkedIn = 62, capacity = 100)
            assertEquals(NetworkResult.Success(expected), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/check-in-summary", request.url.encodedPath)
            assertNull(request.headers["Idempotency-Key"])
        }

    @Test
    fun `GET check-in summary decodes a null capacity for an event with no limit`() =
        runTest {
            val api = KtorCheckInApi(mockClient { respondJson(CHECK_IN_SUMMARY_UNLIMITED_JSON) })

            val result = api.getSummary("evt_2702")

            val expected = CheckInSummaryDto(eventId = "evt_2702", checkedIn = 12, capacity = null)
            assertEquals(NetworkResult.Success(expected), result)
        }

    @Test
    fun `GET recent check-ins decodes every case, the cursor and limit, and sends no idempotency key`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson(CHECK_INS_RECENT_PAGE_JSON)
                    },
                )

            val result = api.getRecentCheckIns("evt_2701", cursor = "cur_1", limit = 20)

            val expected =
                PageDto(
                    items =
                        listOf(
                            checkedIn,
                            CheckInResultDto.AlreadyCheckedIn(
                                attendeeName = "Amina Hassan",
                                firstCheckedInAt = Instant.parse("2027-01-22T14:01:00Z"),
                            ),
                            CheckInResultDto.NotOnList(scannedCode = "AB12CD"),
                        ),
                    nextCursor = "cur_2",
                )
            assertEquals(NetworkResult.Success(expected), result)
            val request = sent.single()
            assertEquals("GET", request.method.value)
            assertEquals("/v1/events/evt_2701/check-ins/recent", request.url.encodedPath)
            assertEquals("cur_1", request.url.parameters["cursor"])
            assertEquals("20", request.url.parameters["limit"])
            assertNull(request.headers["Idempotency-Key"])
        }

    @Test
    fun `GET recent check-ins omits the unset parameters`() =
        runTest {
            val sent = mutableListOf<HttpRequestData>()
            val api =
                KtorCheckInApi(
                    mockClient { request ->
                        sent += request
                        respondJson("""{"items":[],"nextCursor":null}""")
                    },
                )

            val result = api.getRecentCheckIns("evt_2701", cursor = null, limit = null)

            assertEquals(NetworkResult.Success(PageDto<CheckInResultDto>(emptyList(), nextCursor = null)), result)
            val request = sent.single()
            assertNull(request.url.parameters["cursor"])
            assertNull(request.url.parameters["limit"])
        }

    /** The request body as parsed JSON, so key order and whitespace don't matter. */
    private fun HttpRequestData.jsonBody(): JsonElement {
        val content = body as OutgoingContent.ByteArrayContent
        return Json.parseToJsonElement(content.bytes().decodeToString())
    }
}
