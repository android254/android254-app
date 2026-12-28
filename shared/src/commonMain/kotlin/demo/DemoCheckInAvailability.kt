package ke.kotlinke.android254.demo

import ke.kotlinke.android254.core.domain.attendance.CheckInAvailability

internal class DemoCheckInAvailability(
    private val demoMode: DemoModeSwitch,
) : CheckInAvailability {
    override val isAvailable: Boolean
        get() = demoMode.enabled
}
