package ke.kotlinke.android254.core.network.result

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import ke.kotlinke.android254.core.network.NetworkJson
import ke.kotlinke.android254.core.network.common.page
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkErrorMappingTest {
    @Test
    fun `401 maps to Unauthorized`() =
        runTest {
            val result = outcome(HttpStatusCode.Unauthorized, """{"code":"UNAUTHORIZED","message":"Sign in again."}""")

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), result)
        }

    @Test
    fun `403 maps to Forbidden`() =
        runTest {
            val result = outcome(HttpStatusCode.Forbidden, """{"code":"FORBIDDEN","message":"Organisers only."}""")

            assertEquals(NetworkResult.Failure(NetworkError.Forbidden), result)
        }

    @Test
    fun `404 maps to NotFound`() =
        runTest {
            val result = outcome(HttpStatusCode.NotFound, """{"code":"NOT_FOUND","message":"No such event."}""")

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), result)
        }

    @Test
    fun `a 401 with an empty body maps to Unauthorized`() =
        runTest {
            val result = outcome(HttpStatusCode.Unauthorized, "")

            assertEquals(NetworkResult.Failure(NetworkError.Unauthorized), result)
        }

    @Test
    fun `a 403 with an HTML body maps to Forbidden`() =
        runTest {
            val result = outcome(HttpStatusCode.Forbidden, "<html>Forbidden</html>")

            assertEquals(NetworkResult.Failure(NetworkError.Forbidden), result)
        }

    @Test
    fun `a 404 with an empty body maps to NotFound`() =
        runTest {
            val result = outcome(HttpStatusCode.NotFound, "")

            assertEquals(NetworkResult.Failure(NetworkError.NotFound), result)
        }

    @Test
    fun `400 maps to Validation with the field and message`() =
        runTest {
            val result = outcome(HttpStatusCode.BadRequest, VALIDATION_BODY)

            assertEquals(NetworkResult.Failure(NetworkError.Validation("title", "Title is required.")), result)
        }

    @Test
    fun `422 maps to Validation with the field and message`() =
        runTest {
            val result = outcome(HttpStatusCode.UnprocessableEntity, VALIDATION_BODY)

            assertEquals(NetworkResult.Failure(NetworkError.Validation("title", "Title is required.")), result)
        }

    @Test
    fun `409 maps to Conflict with the message`() =
        runTest {
            val result = outcome(HttpStatusCode.Conflict, """{"code":"CONFLICT","message":"Already RSVP'd."}""")

            assertEquals(NetworkResult.Failure(NetworkError.Conflict("Already RSVP'd.")), result)
        }

    @Test
    fun `500 maps to Server with the status and message`() =
        runTest {
            val result = outcome(HttpStatusCode.InternalServerError, """{"code":"INTERNAL","message":"Something broke."}""")

            assertEquals(NetworkResult.Failure(NetworkError.Server(500, "Something broke.")), result)
        }

    @Test
    fun `an unlisted status maps to Unknown with the status and message`() =
        runTest {
            val result = outcome(HttpStatusCode(418, "I'm a Teapot"), """{"code":"TEAPOT","message":"Short and stout."}""")

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(418, "Short and stout.")), result)
        }

    @Test
    fun `an unparseable 500 body maps to Unknown with a null message`() =
        runTest {
            val result = outcome(HttpStatusCode.InternalServerError, "<html>Bad gateway</html>")

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(500, null)), result)
        }

    @Test
    fun `an unparseable 200 body maps to Unknown with a null message`() =
        runTest {
            val result = outcome(HttpStatusCode.OK, "not json")

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(200, null)), result)
        }

    @Test
    fun `a transport failure maps to Unreachable`() =
        runTest {
            val client = HttpClient(MockEngine { throw IOException("Connection refused") })

            val result = safeRequest({ client.get("https://api.test/v1/things") }, ::decodeThing)
            client.close()

            assertEquals(NetworkResult.Failure(NetworkError.Unreachable), result)
        }

    @Test
    fun `a 204 reply gives Success with Unit`() =
        runTest {
            val client = HttpClient(MockEngine { respond("", HttpStatusCode.NoContent) })

            val result = safeRequest { client.delete("https://api.test/v1/things/1") }
            client.close()

            assertEquals(NetworkResult.Success(Unit), result)
        }

    @Test
    fun `page sends only the limit when the cursor is null`() =
        runTest {
            var sentQuery: String? = null
            val client =
                HttpClient(
                    MockEngine { request ->
                        sentQuery = request.url.encodedQuery
                        respond("{}")
                    },
                )

            client.get("https://api.test/v1/things") { page(null, 20) }
            client.close()

            assertEquals("limit=20", sentQuery)
        }

    private suspend fun outcome(
        status: HttpStatusCode,
        body: String,
    ): NetworkResult<Thing> {
        val client =
            HttpClient(
                MockEngine {
                    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                },
            )
        val result = safeRequest({ client.get("https://api.test/v1/things") }, ::decodeThing)
        client.close()
        return result
    }

    private suspend fun decodeThing(response: HttpResponse): Thing = NetworkJson.decodeFromString(response.bodyAsText())

    private companion object {
        const val VALIDATION_BODY = """{"code":"VALIDATION_FAILED","message":"Title is required.","field":"title"}"""
    }
}

@Serializable
private data class Thing(
    val name: String,
)
