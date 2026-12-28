package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.BackgroundTaskScheduler
import dev.brewkits.kmpworkmanager.background.domain.Constraints
import dev.brewkits.kmpworkmanager.background.domain.ExistingPolicy
import dev.brewkits.kmpworkmanager.background.domain.TaskState
import dev.brewkits.kmpworkmanager.background.domain.enqueueOneTime
import ke.kotlinke.android254.core.domain.sync.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * The Android [SyncManager]. [isSyncing] is true while either sync task runs. [requestSync] enqueues the start-up sync, and
 * does nothing when [enabled] is false.
 *
 * @param scheduler the WorkManager scheduler that runs the tasks.
 * @param enabled whether background work is on, as in `BackendConfig.BACKGROUND_WORK_ENABLED`.
 * @param scope the scope the enqueue runs on, so [requestSync] returns at once.
 */
class WorkManagerSyncManager(
    private val scheduler: BackgroundTaskScheduler,
    private val enabled: Boolean,
    private val scope: CoroutineScope,
) : SyncManager {
    override val isSyncing: Flow<Boolean> =
        combine(
            scheduler.observeTaskState(SYNC_ON_START_TASK),
            scheduler.observeTaskState(SYNC_EVENTS_TASK),
        ) { startup, periodic ->
            startup is TaskState.Running || periodic is TaskState.Running
        }.distinctUntilChanged().conflate()

    override fun requestSync() {
        if (!enabled) {
            return
        }
        scope.launch {
            scheduler.enqueueOneTime(
                id = SYNC_ON_START_TASK,
                workerClassName = SYNC_WORKER,
                constraints = Constraints(requiresNetwork = true),
                policy = ExistingPolicy.KEEP,
            )
        }
    }
}
