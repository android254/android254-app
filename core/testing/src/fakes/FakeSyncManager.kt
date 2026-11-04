package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * An in-memory [SyncManager] that the test drives with [set]. [isSyncing] emits the current state on collect, then each
 * change. Each [requestSync] call adds one to [syncRequests].
 *
 * @param initialSyncing whether a sync starts as running. Defaults to `false`.
 */
class FakeSyncManager(
    initialSyncing: Boolean = false,
) : SyncManager {
    private val syncing = MutableStateFlow(initialSyncing)

    override val isSyncing: Flow<Boolean> = syncing.asStateFlow()

    /** How many times [requestSync] has been called. */
    var syncRequests: Int = 0
        private set

    override fun requestSync() {
        syncRequests++
    }

    /**
     * Changes whether a sync is running.
     *
     * @param syncing the new state.
     */
    fun set(syncing: Boolean) {
        this.syncing.value = syncing
    }
}
