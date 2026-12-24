package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class StatusTimelineTest {
    @Test
    fun `description reads title, state and supporting line`() {
        val step = StatusTimelineStep("Submitted", "Thu, 3 Dec 2026", StatusTimelineStepState.Done)

        assertEquals(
            "Submitted, done, Thu, 3 Dec 2026",
            statusTimelineContentDescription(step, "done"),
        )
    }

    @Test
    fun `description leaves out a missing supporting line`() {
        val step = StatusTimelineStep("Scheduled", null, StatusTimelineStepState.Upcoming)

        assertEquals(
            "Scheduled, not started",
            statusTimelineContentDescription(step, "not started"),
        )
    }
}
