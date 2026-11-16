package ke.kotlinke.android254.core.platform.qr

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class ScanDeduplicatorTest {
    private val clock = FakeClock()
    private val deduplicator = ScanDeduplicator(clock = clock)

    @Test
    fun aFirstPayloadIsAccepted() {
        assertTrue(deduplicator.accept("A"))
    }

    @Test
    fun aRepeatAt1Point9SecondsIsRejected() {
        deduplicator.accept("A")
        clock.advance(1900.milliseconds)

        assertFalse(deduplicator.accept("A"))
    }

    @Test
    fun aRepeatAtTwoSecondsIsAccepted() {
        deduplicator.accept("A")
        clock.advance(1900.milliseconds)
        deduplicator.accept("A")
        clock.advance(100.milliseconds)

        assertTrue(deduplicator.accept("A"))
    }

    @Test
    fun aDifferentPayloadIsAcceptedAtOnce() {
        deduplicator.accept("A")
        clock.advance(100.milliseconds)

        assertTrue(deduplicator.accept("B"))
    }

    private class FakeClock : Clock {
        private var current: Instant = Instant.fromEpochMilliseconds(0)

        override fun now(): Instant = current

        fun advance(by: Duration) {
            current += by
        }
    }
}
