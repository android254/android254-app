package ke.kotlinke.android254.core.domain.sync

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
