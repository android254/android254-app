package ke.kotlinke.android254.core.network.notifications

import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DecodeNotificationTargetImplTest {
    private val decode = DecodeNotificationTargetImpl()

    @Test
    fun `it reads the target a push carries`() {
        assertEquals(
            NetworkResult.Success(NotificationTargetDto.Event("evt_01")),
            decode("""{ "type": "EVENT", "id": "evt_01" }"""),
        )
    }

    @Test
    fun `text that is not JSON fails`() {
        assertIs<NetworkResult.Failure>(decode("not json"))
        assertIs<NetworkResult.Failure>(decode(""))
    }
}
