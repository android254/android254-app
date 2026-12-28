package ke.kotlinke.android254.work

import android.content.Context
import dev.brewkits.kmpworkmanager.KmpWorkManager
import dev.brewkits.kmpworkmanager.KmpWorkManagerConfig
import dev.brewkits.kmpworkmanager.background.domain.BackgroundTaskScheduler
import dev.brewkits.kmpworkmanager.background.domain.Constraints
import dev.brewkits.kmpworkmanager.background.domain.ExistingPolicy
import dev.brewkits.kmpworkmanager.background.domain.TaskTrigger
import dev.brewkits.kmpworkmanager.background.domain.enqueueOneTime
import dev.brewkits.kmpworkmanager.background.domain.enqueuePeriodic
import ke.kotlinke.android254.di.BackendConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** The task ID of the one-time sync that runs on start, and that [WorkManagerSyncManager.requestSync] enqueues. */
const val SYNC_ON_START_TASK = "sync-on-start"

/** The task ID of the sync that repeats every [SYNC_EVENTS_INTERVAL_MS]. */
const val SYNC_EVENTS_TASK = "sync-events"

/** The task ID of the periodic re-send of unsynced writes. */
const val RESEND_UNSYNCED_TASK = "resend-unsynced"

/** How often the periodic sync runs: six hours. */
const val SYNC_EVENTS_INTERVAL_MS = 6 * 60 * 60 * 1000L

/**
 * Starts WorkManager on Android and schedules the background work, as Now in Android does. Call it from `Application.onCreate`
 * after Koin has started.
 */
object Sync {
    /**
     * Initializes KmpWorkManager with [AppWorkerFactory] from Koin, then schedules the background work off the main thread.
     *
     * @param context the application context.
     */
    fun initialize(context: Context) {
        val workerFactory = GlobalContext.get().get<AppWorkerFactory>()
        KmpWorkManager.initialize(context, workerFactory, KmpWorkManagerConfig())
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            KmpWorkManager.getInstance().backgroundTaskScheduler.scheduleBackgroundWork(BackendConfig.BACKGROUND_WORK_ENABLED)
        }
    }
}

/**
 * Enqueues the three background tasks when [enabled] is true, and does nothing when it is false. Each task needs a network,
 * and uses [ExistingPolicy.KEEP], so scheduling again keeps the existing timers.
 *
 * @param enabled whether background work is on.
 */
suspend fun BackgroundTaskScheduler.scheduleBackgroundWork(enabled: Boolean) {
    if (!enabled) {
        return
    }
    val networkOnly = Constraints(requiresNetwork = true)
    enqueueOneTime(
        id = SYNC_ON_START_TASK,
        workerClassName = SYNC_WORKER,
        constraints = networkOnly,
        policy = ExistingPolicy.KEEP,
    )
    enqueuePeriodic(
        id = SYNC_EVENTS_TASK,
        workerClassName = SYNC_WORKER,
        intervalMs = SYNC_EVENTS_INTERVAL_MS,
        constraints = networkOnly,
        policy = ExistingPolicy.KEEP,
    )
    enqueuePeriodic(
        id = RESEND_UNSYNCED_TASK,
        workerClassName = RESEND_WORKER,
        intervalMs = TaskTrigger.Periodic.MIN_INTERVAL_MS,
        constraints = networkOnly,
        policy = ExistingPolicy.KEEP,
    )
}
