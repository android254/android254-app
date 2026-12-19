package ke.kotlinke.android254.demo

import kotlin.time.Clock
import kotlin.time.Instant

internal object EventDayClock : Clock {
    override fun now(): Instant = Instant.parse("2027-01-23T06:20:00Z")
}
