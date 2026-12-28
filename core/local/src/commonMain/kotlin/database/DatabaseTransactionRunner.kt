package ke.kotlinke.android254.core.local.database

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

/**
 * Runs a block of database work in one write transaction, so the writes inside it commit together or not at all.
 *
 * A block that throws rolls back every write it made, and the exception is rethrown. A block that returns keeps its
 * writes and its result is returned.
 */
interface DatabaseTransactionRunner {
    /**
     * Runs [block] in one immediate write transaction and returns its result.
     *
     * @param block the database work to run. Its writes commit when it returns and roll back when it throws.
     * @return the value [block] returns.
     */
    suspend fun <R> inTransaction(block: suspend () -> R): R
}

/** Runs blocks on Room's writer connection inside an immediate transaction. */
internal class RoomTransactionRunner(
    private val database: Android254Database,
) : DatabaseTransactionRunner {
    override suspend fun <R> inTransaction(block: suspend () -> R): R = database.useWriterConnection { it.immediateTransaction { block() } }
}
