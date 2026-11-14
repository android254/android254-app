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
 * On timeout the failure message carries [describe]'s last observed state (pass nothing and only the thread dump is
 * shown), followed by a [threadDump] of every live thread, so a CI-only timeout shows what the test and the work it
 * waited on were doing. [describe] is called once, on the test's thread, and only when the wait fails.
 *
 * The condition is read on the test's own thread, where the test's collectors also run, so it never reads a list
 * while a collector is writing to it.
 */
suspend fun awaitUntil(
    timeout: Duration = 5.seconds,
    describe: () -> String = { "" },
    condition: () -> Boolean,
) {
    val deadline = TimeSource.Monotonic.markNow() + timeout
    while (!condition()) {
        if (deadline.hasPassedNow()) {
            fail(timeoutMessage(timeout, describe))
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

private fun timeoutMessage(
    timeout: Duration,
    describe: () -> String,
): String {
    val state = runCatching(describe).getOrElse { "describe() threw: $it" }
    return buildString {
        append("Condition was not met within ").append(timeout)
        if (state.isNotBlank()) {
            append("\nLast observed state:\n").append(state)
        }
        append("\nThread dump:\n").append(threadDump())
    }
}
