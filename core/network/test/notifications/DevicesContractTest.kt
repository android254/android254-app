package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.notifications.models.DeviceDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DevicesContractTest {
    private val sent = mutableListOf<HttpRequestData>()

    @Test
    fun `POST devices sends the token and platform and decodes the ID`() =
        runTest {
            val result = RegisterDeviceImpl(client("""{ "id": "dev_01" }""")).invoke("token-1")

            assertEquals(NetworkResult.Success(DeviceDto("dev_01")), result)
            val request = sent.single()
            assertEquals("POST", request.method.value)
            assertEquals("/v1/devices", request.url.encodedPath)
            val body = assertIs<OutgoingContent.ByteArrayContent>(request.body).bytes().decodeToString()
            val expected =
                buildJsonObject {
                    put("token", "token-1")
                    put("platform", devicePlatform().name)
                }
            assertEquals(expected, Json.parseToJsonElement(body))
        }

    @Test
    fun `DELETE devices removes one by ID`() =
        runTest {
            val result = RemoveDeviceImpl(client("", HttpStatusCode.NoContent)).invoke("dev_01")

            assertEquals(NetworkResult.Success(true), result)
            val request = sent.single()
            assertEquals("DELETE", request.method.value)
            assertEquals("/v1/devices/dev_01", request.url.encodedPath)
        }

    private fun client(
        json: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): BackendClient =
        object : BackendClient {
            override val httpClient: HttpClient =
                mockClient { request ->
                    sent += request
                    respondJson(json, status)
                }
        }
}
