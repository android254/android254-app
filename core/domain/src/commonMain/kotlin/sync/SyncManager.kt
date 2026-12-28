package ke.kotlinke.android254.core.domain.sync

import kotlinx.coroutines.flow.Flow

/** Lets features read whether a sync is running and ask for one to start. */
interface SyncManager {
    /**
     * Whether a sync is running.
     *
     * Emits: the current state on collect, then each change. Repeated states are not emitted. Collecting does not start a
     * sync.
     */
    val isSyncing: Flow<Boolean>

    /**
     * Asks for a sync to start. Returns at once and does not wait for the sync to finish. A platform with no background
     * work ignores the request.
     */
    fun requestSync()
}
