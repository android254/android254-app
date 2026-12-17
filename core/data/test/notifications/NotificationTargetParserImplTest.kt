package ke.kotlinke.android254.core.data.notifications

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.notifications.DecodeNotificationTarget
import ke.kotlinke.android254.core.network.notifications.NotificationTargetDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NotificationTargetParserImplTest {
    @Test
    fun `an event target opens that event`() {
        val parser = parserFor(NetworkResult.Success(NotificationTargetDto.Event("evt_01")))

        assertEquals(DomainResult.Success(NotificationTarget.Event(EventId("evt_01"))), parser.parse(""))
    }

    @Test
    fun `an ID that could change a request path opens nothing`() {
        val parser = parserFor(NetworkResult.Success(NotificationTargetDto.Event("../me")))

        assertEquals(DomainResult.Success(NotificationTarget.None), parser.parse(""))
    }

    @Test
    fun `text that is not a target fails`() {
        val parser = parserFor(NetworkResult.Failure(NetworkError.Unknown(status = null, message = null)))

        assertIs<DomainResult.Failure>(parser.parse(""))
    }

    private fun parserFor(decoded: NetworkResult<NotificationTargetDto>) = NotificationTargetParserImpl(DecodeNotificationTarget { decoded })
}
