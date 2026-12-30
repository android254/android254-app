package ke.kotlinke.android254.core.network.notifications

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestData
import io.ktor.http.content.OutgoingContent
import ke.kotlinke.android254.core.network.client.BackendClient
import ke.kotlinke.android254.core.network.notifications.models.NotificationSettingsDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import ke.kotlinke.android254.core.network.support.mockClient
import ke.kotlinke.android254.core.network.support.respondJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NotificationSettingsContractTest {
    private val sent = mutableListOf<HttpRequestData>()
    private val json = """{ "meetupReminders": false, "events": true, "rsvps": true }"""
    private val client =
        object : BackendClient {
            override val httpClient: HttpClient =
                mockClient { request ->
                    sent += request
                    respondJson(json)
                }
        }

    @Test
    fun `GET notification settings decodes every switch`() =
        runTest {
            val result = GetNotificationSettingsImpl(client).invoke()

            assertEquals(NetworkResult.Success(NotificationSettingsDto(meetupReminders = false, events = true, rsvps = true)), result)
            assertEquals("GET", sent.single().method.value)
            assertEquals("/v1/me/notification-settings", sent.single().url.encodedPath)
        }

    @Test
    fun `PUT notification settings sends every switch`() =
        runTest {
            val settings = NotificationSettingsDto(meetupReminders = false, events = true, rsvps = true)

            val result = UpdateNotificationSettingsImpl(client).invoke(settings)

            assertEquals(NetworkResult.Success(settings), result)
            val request = sent.single()
            assertEquals("PUT", request.method.value)
            assertEquals("/v1/me/notification-settings", request.url.encodedPath)
            val body = assertIs<OutgoingContent.ByteArrayContent>(request.body).bytes().decodeToString()
            assertEquals(Json.parseToJsonElement(json), Json.parseToJsonElement(body))
        }
}
