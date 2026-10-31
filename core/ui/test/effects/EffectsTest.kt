package ke.kotlinke.android254.core.ui.effects

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EffectsTest {
    @Test
    fun `effects come out in the order they were sent`() =
        runTest {
            val effects = Effects<String>()
            effects.send("saved")
            effects.send("synced")
            effects.send("dismissed")

            assertEquals(
                listOf("saved", "synced", "dismissed"),
                effects.flow.take(3).toList(),
            )
        }

    @Test
    fun `an effect sent before anyone collects is kept for the first collector`() =
        runTest {
            val effects = Effects<String>()
            effects.send("sign-in failed")

            assertEquals(
                listOf("sign-in failed"),
                effects.flow.take(1).toList(),
            )
        }
}
