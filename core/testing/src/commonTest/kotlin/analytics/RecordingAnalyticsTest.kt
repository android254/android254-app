package ke.kotlinke.android254.core.testing.analytics

import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics.Call
import kotlin.test.Test
import kotlin.test.assertEquals

class RecordingAnalyticsTest {
    @Test
    fun `calls are recorded in the order they were made`() {
        val analytics = RecordingAnalytics()

        analytics.track("a")
        analytics.screen("Home")

        assertEquals(
            listOf(Call.Track("a", emptyMap()), Call.Screen("Home", emptyMap())),
            analytics.calls,
        )
    }
}
