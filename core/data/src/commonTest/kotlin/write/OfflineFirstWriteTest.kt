package ke.kotlinke.android254.core.data.write

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstWriteTest {
    @Test
    fun onlineWriteIsSyncedAndMarksTheRowSynced() =
        runTest {
            val row = PendingRow(idempotencyKey = "key-1")
            val push = OfflinePush(NetworkResult.Success("ticket"))

            val result =
                write(
                    WriteStrategy.OfflineFirst,
                    { row.insert() },
                    { row.send(push) },
                    { row.markSynced() },
                    { error("unused") },
                )

            assertEquals(WriteResult.Synced("ticket"), result)
            assertEquals(true, row.synced)
            assertEquals(listOf("key-1"), push.keysSent)
        }

    @Test
    fun unreachableOnEveryAttemptIsPendingAndTheRowStaysUnsynced() =
        runTest {
            val row = PendingRow(idempotencyKey = "key-1")
            val push = OfflinePush<String>(NetworkResult.Failure(NetworkError.Unreachable))
            val attention = mutableListOf<DomainError>()
            val synced = mutableListOf<String>()

            val result =
                write(
                    WriteStrategy.OfflineFirst,
                    { row.insert() },
                    { row.send(push) },
                    { synced += it },
                    { attention += it },
                )

            assertEquals(WriteResult.Pending, result)
            assertEquals(3, push.attempts)
            assertEquals(1, row.inserts)
            assertEquals(false, row.synced)
            assertEquals(emptyList(), synced)
            assertEquals(emptyList(), attention)
        }

    @Test
    fun laterResendIsSyncedWithTheSameKeyAndDoesNotInsertTheRowAgain() =
        runTest {
            val row = PendingRow(idempotencyKey = "key-1")
            val failing = OfflinePush<String>(NetworkResult.Failure(NetworkError.Unreachable))
            write(
                WriteStrategy.OfflineFirst,
                { row.insert() },
                { row.send(failing) },
                { row.markSynced() },
                { error("unused") },
            )
            val later = OfflinePush(NetworkResult.Success("ticket"))

            val result = resendWrite({ row.send(later) }, { row.markSynced() }, { error("unused") })

            assertEquals(WriteResult.Synced("ticket"), result)
            assertEquals(true, row.synced)
            assertEquals(List(4) { "key-1" }, failing.keysSent + later.keysSent)
            assertEquals(1, row.inserts)
        }

    @Test
    fun validationNeedsAttentionWithTheMappedErrorAndKeepsTheRow() =
        runTest {
            val row = PendingRow(idempotencyKey = "key-1")
            val push = OfflinePush<String>(NetworkResult.Failure(NetworkError.Validation("name", "too long")))
            val attention = mutableListOf<DomainError>()

            val result =
                write(
                    WriteStrategy.OfflineFirst,
                    { row.insert() },
                    { row.send(push) },
                    { row.markSynced() },
                    { attention += it },
                )

            assertEquals(WriteResult.NeedsAttention(DomainError.Validation("name", "too long")), result)
            assertEquals(listOf<DomainError>(DomainError.Validation("name", "too long")), attention)
            assertEquals(1, push.attempts)
            assertEquals(1, row.inserts)
            assertEquals(false, row.synced)
        }

    @Test
    fun aThrowingLocalWritePushesNothingAndPropagates() =
        runTest {
            val push = OfflinePush(NetworkResult.Success("ticket"))

            assertFailsWith<IllegalStateException> {
                write(WriteStrategy.OfflineFirst, { error("disk full") }, { push.next("") }, {}, {})
            }

            assertEquals(0, push.attempts)
        }
}

/**
 * A small in-memory row with a `synced` flag and the `Idempotency-Key` stored on it. [inserts] counts how many times the
 * row was stored by its local write.
 */
private class PendingRow(
    val idempotencyKey: String,
) {
    var synced: Boolean = false
        private set

    var inserts: Int = 0
        private set

    fun insert() {
        inserts++
    }

    fun markSynced() {
        synced = true
    }

    suspend fun <T> send(push: OfflinePush<T>): NetworkResult<T> = push.next(idempotencyKey)
}

/**
 * A hand-written push for the tests. Each attempt takes the next scripted reply; once the script runs out, the last reply
 * repeats. [attempts] counts the calls made and [keysSent] records the key each call carried.
 */
private class OfflinePush<T>(
    vararg replies: NetworkResult<T>,
) {
    private val script = replies.toList()
    private val keys = mutableListOf<String>()

    val attempts: Int
        get() = keys.size

    val keysSent: List<String>
        get() = keys.toList()

    suspend fun next(key: String): NetworkResult<T> {
        val reply = script[minOf(keys.size, script.lastIndex)]
        keys += key
        return reply
    }
}
