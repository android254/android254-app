package ke.kotlinke.android254.core.data.write

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PersistentWriteTest {
    @Test
    fun successOnTheFirstAttemptMakesOneAttemptAndIsSynced() =
        runTest {
            val push = ScriptedPush(NetworkResult.Success("ticket"))
            val synced = mutableListOf<String>()

            val result = write(WriteStrategy.Persistent, push::next, { synced += it }, { error("unused") })

            assertEquals(WriteResult.Synced("ticket"), result)
            assertEquals(listOf("ticket"), synced)
            assertEquals(1, push.attempts)
        }

    @Test
    fun unreachableThenSuccessIsSyncedAfterOneSecond() =
        runTest {
            val push = ScriptedPush(NetworkResult.Failure(NetworkError.Unreachable), NetworkResult.Success("ticket"))

            val result = write(WriteStrategy.Persistent, push::next, {}, { error("unused") })

            assertEquals(WriteResult.Synced("ticket"), result)
            assertEquals(2, push.attempts)
            assertEquals(1_000L, testScheduler.currentTime)
        }

    @Test
    fun serverErrorTwiceThenSuccessIsSynced() =
        runTest {
            val push =
                ScriptedPush(
                    NetworkResult.Failure(NetworkError.Server(503, null)),
                    NetworkResult.Failure(NetworkError.Server(503, null)),
                    NetworkResult.Success("ticket"),
                )

            val result = write(WriteStrategy.Persistent, push::next, {}, { error("unused") })

            assertEquals(WriteResult.Synced("ticket"), result)
            assertEquals(3, push.attempts)
            assertEquals(3_000L, testScheduler.currentTime)
        }

    @Test
    fun threeUnreachableNeedsAttentionAfterThreeAttempts() =
        runTest {
            val push = ScriptedPush<String>(NetworkResult.Failure(NetworkError.Unreachable))
            val attention = mutableListOf<DomainError>()

            val result = write(WriteStrategy.Persistent, push::next, {}, { attention += it })

            assertEquals(WriteResult.NeedsAttention(DomainError.Network), result)
            assertEquals(listOf<DomainError>(DomainError.Network), attention)
            assertEquals(3, push.attempts)
            assertEquals(3_000L, testScheduler.currentTime)
        }

    @Test
    fun permanentFailuresMakeOneAttemptAndNeedAttention() =
        runTest {
            val cases =
                listOf(
                    NetworkError.Conflict("already responded") to DomainError.Conflict("already responded"),
                    NetworkError.Validation("name", "too long") to DomainError.Validation("name", "too long"),
                    NetworkError.Forbidden to DomainError.Forbidden,
                    NetworkError.NotFound to DomainError.NotFound,
                    NetworkError.Unauthorized to DomainError.Unauthorized,
                    NetworkError.Unknown(429, null) to DomainError.Unknown("HTTP 429"),
                )

            for ((networkError, expected) in cases) {
                val push = ScriptedPush<String>(NetworkResult.Failure(networkError))
                val attention = mutableListOf<DomainError>()

                val result = write(WriteStrategy.Persistent, push::next, {}, { attention += it })

                assertEquals(WriteResult.NeedsAttention(expected), result, "for $networkError")
                assertEquals(listOf(expected), attention, "callback for $networkError")
                assertEquals(1, push.attempts, "attempts for $networkError")
                assertEquals(0L, testScheduler.currentTime, "wait for $networkError")
            }
        }

    @Test
    fun waitNeverPassesMaxDelayWithSixAttempts() =
        runTest {
            val push = ScriptedPush<String>(NetworkResult.Failure(NetworkError.Unreachable))
            val policy = RetryPolicy(maxAttempts = 6)

            val result = write(WriteStrategy.Persistent, push::next, {}, {}, policy)

            assertEquals(WriteResult.NeedsAttention(DomainError.Network), result)
            assertEquals(6, push.attempts)
            // Waits 1, 2, 4, 8, then 10 capped at maxDelay: 25 s in total.
            assertEquals(25_000L, testScheduler.currentTime)
        }

    @Test
    fun cancellingDuringTheWaitStopsFurtherAttempts() =
        runTest {
            val push = ScriptedPush<String>(NetworkResult.Failure(NetworkError.Unreachable))
            val job = launch { write(WriteStrategy.Persistent, push::next, {}, {}) }

            runCurrent()
            advanceTimeBy(500)
            job.cancelAndJoin()
            advanceTimeBy(60.seconds)

            assertTrue(job.isCancelled)
            assertEquals(1, push.attempts)
        }

    @Test
    fun toDomainResultMapsEachWriteResult() {
        assertEquals(DomainResult.Success("ticket"), WriteResult.Synced("ticket").toDomainResult())
        assertEquals(DomainResult.Failure(DomainError.Network), WriteResult.Pending.toDomainResult())
        assertEquals(
            DomainResult.Failure(DomainError.Conflict(null)),
            WriteResult.NeedsAttention(DomainError.Conflict(null)).toDomainResult(),
        )
    }

    @Test
    fun onlyUnreachableAndServerAreRetriable() {
        assertTrue(NetworkError.Unreachable.isRetriable)
        assertTrue(NetworkError.Server(500, null).isRetriable)
        assertEquals(false, NetworkError.Unknown(429, null).isRetriable)
        assertEquals(false, NetworkError.Conflict(null).isRetriable)
    }
}

/**
 * A hand-written push for the tests. Each attempt takes the next scripted reply; once the script runs out, the last
 * reply repeats. [attempts] counts the calls made.
 */
private class ScriptedPush<T>(
    vararg replies: NetworkResult<T>,
) {
    private val script = replies.toList()

    var attempts: Int = 0
        private set

    suspend fun next(): NetworkResult<T> {
        val reply = script[minOf(attempts, script.lastIndex)]
        attempts++
        return reply
    }
}
