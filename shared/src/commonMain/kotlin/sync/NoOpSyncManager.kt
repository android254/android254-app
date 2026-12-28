package ke.kotlinke.android254.sync

import ke.kotlinke.android254.core.domain.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * The default [SyncManager] binding. It never syncs, so the app runs before a platform module supplies background work.
 * It is a class rather than an object so `singleOf` can bind it.
 */
class NoOpSyncManager : SyncManager {
    override val isSyncing: Flow<Boolean> = flowOf(false)

    override fun requestSync() = Unit
}
