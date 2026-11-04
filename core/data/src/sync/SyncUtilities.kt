package ke.kotlinke.android254.core.data.sync

import kotlinx.coroutines.CancellationException

/**
 * A model that can bring its local copy up to date with the server.
 *
 * [syncWith] returns true when the sync succeeded. A failed sync returns false and must not throw.
 */
interface Syncable {
    suspend fun syncWith(synchronizer: Synchronizer): Boolean
}

/**
 * Runs syncs for [Syncable]s. [inTransaction] runs [block] as one unit of local writes, committing when it returns and
 * rolling back when it throws.
 *
 * Syncs must not run concurrently. The [Synchronizer] ensures this, as in Now in Android.
 */
interface Synchronizer {
    suspend fun <T> inTransaction(block: suspend () -> T): T

    suspend fun Syncable.sync(): Boolean = this@sync.syncWith(this@Synchronizer)
}

/**
 * Runs [block] and wraps its outcome in a [Result]. Coroutine cancellation is rethrown, so a cancelled sync stops
 * instead of reporting a failure. Any other [Exception] becomes a failure.
 */
internal suspend fun <T> suspendRunCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/**
 * Syncs a full remote snapshot into local storage. [snapshotFetcher] runs first, outside any transaction, so a failed
 * fetch writes nothing. An empty snapshot changes nothing and succeeds. Otherwise, in one [inTransaction], this reads
 * the local IDs with [localIdReader], stores the remote items with [modelUpdater], and deletes the local IDs that the
 * snapshot no longer contains with [modelDeleter].
 *
 * Returns true when the sync succeeded. Any exception makes it return false, and the transaction rolls back.
 */
internal suspend fun <T> Synchronizer.snapshotSync(
    snapshotFetcher: suspend () -> List<T>,
    localIdReader: suspend () -> List<String>,
    idSelector: (T) -> String,
    modelUpdater: suspend (List<T>) -> Unit,
    modelDeleter: suspend (List<String>) -> Unit,
): Boolean =
    suspendRunCatching {
        val remote = snapshotFetcher()
        if (remote.isEmpty()) {
            return@suspendRunCatching
        }

        inTransaction {
            val localIds = localIdReader()
            modelUpdater(remote)

            val remoteIds = remote.mapTo(HashSet(), idSelector)
            val staleIds = localIds.filterNot { it in remoteIds }
            if (staleIds.isNotEmpty()) {
                modelDeleter(staleIds)
            }
        }
    }.isSuccess
