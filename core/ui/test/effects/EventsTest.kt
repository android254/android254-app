package ke.kotlinke.android254.core.ui.effects

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EventsTest {
    @Test
    fun `events come out in the order they were sent`() =
        runTest {
            val events = Events<String>()
            events.send("saved")
            events.send("synced")
            events.send("dismissed")

            assertEquals(
                listOf("saved", "synced", "dismissed"),
                events.flow.take(3).toList(),
            )
        }

    @Test
    fun `an event sent before anyone collects is kept for the first collector`() =
        runTest {
            val events = Events<String>()
            events.send("sign-in failed")

            assertEquals(
                listOf("sign-in failed"),
                events.flow.take(1).toList(),
            )
        }
}
