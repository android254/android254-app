package ke.kotlinke.android254.core.platform.qr

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Decides which scanned payloads reach the app. A payload is accepted when it hasn't been accepted in the last [window];
 * a repeat inside the window is rejected and doesn't restart it. Only the last accepted time is kept for each payload.
 *
 * The camera reads the same code many times a second, so [QrScanner] runs every read through this before it calls back.
 */
class ScanDeduplicator(
    private val clock: Clock = Clock.System,
    private val window: Duration = 2.seconds,
) {
    private val lastAccepted = mutableMapOf<String, Instant>()

    /** Returns true, and records the time, when [payload] wasn't accepted in the last [window]. */
    fun accept(payload: String): Boolean {
        val now = clock.now()
        val previous = lastAccepted[payload]
        if (previous != null && now - previous < window) {
            return false
        }
        lastAccepted[payload] = now
        return true
    }
}
