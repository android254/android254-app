package ke.kotlinke.android254.core.data.sync

import ke.kotlinke.android254.core.data.write.resendWrite
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the [Resendable] contract with a small in-memory feature. Each row keeps its `Idempotency-Key`, and the test
 * server answers from a queue, so each run's replies are fixed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ResendableContractTest {
    @Test
    fun aSuccessfulResendMarksTheRowSynced() =
        runTest {
            val feature = InMemoryFeature(Row("a", key = "key-a"))
            feature.server.replies += NetworkResult.Success("ok")

            feature.resendUnsynced()

            assertEquals(listOf(Row("a", key = "key-a", synced = true)), feature.rows)
            assertEquals(listOf("key-a"), feature.server.sentKeys)
        }

    @Test
    fun anUnreachablePushLeavesTheRowUnsyncedAndALaterRunWithTheSameKeySucceeds() =
        runTest {
            val feature = InMemoryFeature(Row("a", key = "key-a"))
            repeat(3) { feature.server.replies += NetworkResult.Failure(NetworkError.Unreachable) }

            feature.resendUnsynced()

            assertEquals(listOf(Row("a", key = "key-a", synced = false)), feature.rows)

            feature.server.replies += NetworkResult.Success("ok")
            feature.resendUnsynced()

            assertEquals(listOf(Row("a", key = "key-a", synced = true)), feature.rows)
            assertTrue(feature.server.sentKeys.all { it == "key-a" })
        }

    @Test
    fun aValidationFailureReachesOnNeedsAttention() =
        runTest {
            val feature = InMemoryFeature(Row("a", key = "key-a"))
            feature.server.replies += NetworkResult.Failure(NetworkError.Validation(field = "title", message = "Required"))

            feature.resendUnsynced()

            assertEquals(listOf(Row("a", key = "key-a", synced = false)), feature.rows)
            assertEquals(listOf<DomainError>(DomainError.Validation("title", "Required")), feature.attention)
        }

    private data class Row(
        val id: String,
        val key: String,
        val synced: Boolean = false,
    )

    /** Replies from a queue and records the key of each call, in order. */
    private class FakeServer {
        val replies = mutableListOf<NetworkResult<String>>()
        val sentKeys = mutableListOf<String>()

        fun push(key: String): NetworkResult<String> {
            sentKeys += key
            return replies.removeAt(0)
        }
    }

    private class InMemoryFeature(
        vararg initial: Row,
    ) : Resendable {
        var rows: List<Row> = initial.toList()
            private set
        val attention = mutableListOf<DomainError>()
        val server = FakeServer()

        override suspend fun resendUnsynced() {
            rows.filterNot { it.synced }.forEach { row ->
                resendWrite(
                    remotePush = { server.push(row.key) },
                    onSynced = { markSynced(row.id) },
                    onNeedsAttention = { attention += it },
                )
            }
        }

        private fun markSynced(id: String) {
            rows =
                rows.map { row ->
                    when (row.id) {
                        id -> row.copy(synced = true)
                        else -> row
                    }
                }
        }
    }
}
