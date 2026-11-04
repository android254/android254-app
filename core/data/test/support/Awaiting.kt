package ke.kotlinke.android254.core.data.support

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Waits, in real time, until [condition] holds, polling every 10 ms. Room and the repositories do their work off the
 * test scheduler, so the wait has to use the wall clock. Fails the test if [condition] is still false after [timeout].
 *
 * The condition is read on the test's own thread, where the test's collectors also run, so it never reads a list
 * while a collector is writing to it.
 */
suspend fun awaitUntil(
    timeout: Duration = 5.seconds,
    condition: () -> Boolean,
) {
    val deadline = TimeSource.Monotonic.markNow() + timeout
    while (!condition()) {
        if (deadline.hasPassedNow()) {
            fail("Condition was not met within $timeout")
        }
        withContext(Dispatchers.Default) { delay(10.milliseconds) }
    }
}

/**
 * Lets work that is expected to add nothing more finish, in real time. Use it only after [awaitUntil] has seen the
 * condition the test cares about, in tests that assert nothing else arrives.
 */
suspend fun quietPeriod(duration: Duration = 200.milliseconds) {
    withContext(Dispatchers.Default) { delay(duration) }
}
