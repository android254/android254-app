package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.attendance.CheckInAvailability

class FakeCheckInAvailability(
    override val isAvailable: Boolean = true,
) : CheckInAvailability
