package ke.kotlinke.android254.analytics

import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics.Call
import ke.kotlinke.android254.navigation.EventsRoot
import ke.kotlinke.android254.navigation.HomeRoot
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenTrackerTest {
    @Test
    fun `a screen is recorded once for each change of destination`() {
        val analytics = RecordingAnalytics()
        val tracker = ScreenTracker(analytics)

        listOf(HomeRoot, HomeRoot, EventsRoot, HomeRoot).forEach(tracker::onVisible)

        assertEquals(
            listOf(
                Call.Screen("Home", emptyMap()),
                Call.Screen("Events", emptyMap()),
                Call.Screen("Home", emptyMap()),
            ),
            analytics.calls,
        )
    }
}
