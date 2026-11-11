package ke.kotlinke.android254.core.network.result

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.cancel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SafeRequestTest {
    @Test
    fun `cancellation thrown by the request is rethrown`() =
        runTest {
            assertFailsWith<CancellationException> {
                safeRequest<Unit>(
                    block = { throw CancellationException("stop") },
                    decode = { },
                )
            }
        }

    @Test
    fun `an unexpected exception from the request gives Unknown with its message and no status`() =
        runTest {
            val result =
                safeRequest<Unit>(
                    block = { throw IllegalStateException("engine broke") },
                    decode = { },
                )

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(status = null, message = "engine broke")), result)
        }

    @Test
    fun `cancellation thrown while decoding is rethrown`() =
        runTest {
            val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) })

            assertFailsWith<CancellationException> {
                safeRequest(
                    block = { client.get("https://api.test/v1/things") },
                    decode = { throw CancellationException("stop") },
                )
            }
            client.close()
        }

    @Test
    fun `an IOException while decoding gives Unreachable`() =
        runTest {
            val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) })

            val result =
                safeRequest(
                    block = { client.get("https://api.test/v1/things") },
                    decode = { throw IOException("Connection reset") },
                )
            client.close()

            assertEquals(NetworkResult.Failure(NetworkError.Unreachable), result)
        }

    @Test
    fun `an unexpected exception while decoding gives Unknown with the status and a null message`() =
        runTest {
            val client = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) })

            val result =
                safeRequest(
                    block = { client.get("https://api.test/v1/things") },
                    decode = { throw IllegalStateException("bad shape") },
                )
            client.close()

            assertEquals(NetworkResult.Failure(NetworkError.Unknown(status = 200, message = null)), result)
        }

    @Test
    fun `cancellation while reading an error body is rethrown`() =
        runTest {
            val client =
                HttpClient(
                    MockEngine {
                        val body = ByteChannel()
                        body.cancel(CancellationException("stop"))
                        respond(body, HttpStatusCode.InternalServerError, headersOf(HttpHeaders.ContentType, "application/json"))
                    },
                )

            assertFailsWith<CancellationException> {
                safeRequest(
                    block = { client.get("https://api.test/v1/things") },
                    decode = { it.bodyAsText() },
                )
            }
            client.close()
        }
}
