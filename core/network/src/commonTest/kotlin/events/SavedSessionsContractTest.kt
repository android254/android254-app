package ke.kotlinke.android254.core.network.events

import io.ktor.client.HttpClient
import io.ktor.http.HttpStatusCode
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.events.models.SessionSavesDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedSessionsContractTest {
    private val sent = mutableListOf<String>()
    private val client =
        object : BackendClient {
            override val httpClient: HttpClient =
                mockClient { request ->
                    sent += "${request.method.value} ${request.url.encodedPath}"
                    when {
                        request.method.value != "GET" -> respondJson("", HttpStatusCode.NoContent)
                        request.url.encodedPath.endsWith("/saves") -> respondJson("""{ "count": 12 }""")
                        else -> respondJson("""{ "items": ["ses_01"] }""")
                    }
                }
        }

    @Test
    fun `GET saved sessions decodes the IDs`() =
        runTest {
            assertEquals(NetworkResult.Success(listOf("ses_01")), GetSavedSessionsImpl(client).invoke())
            assertEquals(listOf("GET /v1/me/saved-sessions"), sent)
        }

    @Test
    fun `GET a session's saves decodes the count`() =
        runTest {
            assertEquals(NetworkResult.Success(SessionSavesDto(count = 12)), GetSessionSaveCountImpl(client).invoke("ses_01"))
            assertEquals(listOf("GET /v1/sessions/ses_01/saves"), sent)
        }

    @Test
    fun `saving is a PUT and unsaving a DELETE`() =
        runTest {
            val change = ChangeSavedSessionImpl(client)

            assertEquals(NetworkResult.Success(Unit), change("ses_01", true))
            assertEquals(NetworkResult.Success(Unit), change("ses_01", false))

            assertEquals(listOf("PUT /v1/me/saved-sessions/ses_01", "DELETE /v1/me/saved-sessions/ses_01"), sent)
        }
}
