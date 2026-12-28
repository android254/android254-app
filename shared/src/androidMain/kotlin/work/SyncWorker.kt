package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.AndroidWorker
import dev.brewkits.kmpworkmanager.background.domain.WorkerEnvironment
import dev.brewkits.kmpworkmanager.background.domain.WorkerResult
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.sync.Syncable
import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex

/**
 * Allows one sync at a time. [withLockOrNull] runs its block only when no other sync holds the lock, and returns null
 * without running it otherwise.
 */
class SyncLock {
    private val mutex = Mutex()

    /**
     * Runs [block] while holding the lock, or returns null at once when another sync holds it.
     *
     * @param block the sync work to run under the lock.
     * @return the value [block] returns, or null when the lock was already held.
     */
    suspend fun <T> withLockOrNull(block: suspend () -> T): T? {
        if (!mutex.tryLock()) {
            return null
        }
        return try {
            block()
        } finally {
            mutex.unlock()
        }
    }
}

/**
 * Runs every [Syncable] in [syncables] in parallel and reports the outcome to WorkManager. It returns [WorkerResult.Success]
 * when all of them succeed, [WorkerResult.Retry] otherwise, and [WorkerResult.Success] without running anything when another
 * sync holds [syncLock].
 *
 * It tracks `sync_started` and `sync_finished` with a `success` property. Neither carries personal data.
 */
class SyncWorker(
    private val syncables: List<Syncable>,
    private val transactionRunner: DatabaseTransactionRunner,
    private val syncLock: SyncLock,
    private val analytics: Analytics,
) : AndroidWorker,
    Synchronizer {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = transactionRunner.inTransaction(block)

    override suspend fun doWork(
        input: String?,
        env: WorkerEnvironment,
    ): WorkerResult =
        syncLock.withLockOrNull {
            analytics.track("sync_started")
            val success =
                coroutineScope {
                    syncables.map { syncable -> async { syncable.sync() } }.awaitAll().all { it }
                }
            analytics.track("sync_finished", mapOf("success" to success))
            if (success) {
                WorkerResult.Success()
            } else {
                WorkerResult.Retry(reason = "A sync failed")
            }
        } ?: WorkerResult.Success()
}
