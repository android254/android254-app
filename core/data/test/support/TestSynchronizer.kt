package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner

/** A [Synchronizer] for tests that delegates [inTransaction] to [transactionRunner]. */
class TestSynchronizer(
    private val transactionRunner: DatabaseTransactionRunner,
) : Synchronizer {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = transactionRunner.inTransaction(block)
}

/** Runs the block directly with no transaction, for tests that don't need rollback. */
object DirectTransactionRunner : DatabaseTransactionRunner {
    override suspend fun <R> inTransaction(block: suspend () -> R): R = block()
}
