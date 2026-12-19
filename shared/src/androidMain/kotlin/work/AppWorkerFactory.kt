package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.AndroidWorker
import dev.brewkits.kmpworkmanager.background.domain.AndroidWorkerFactory

/** The name WorkManager uses for [SyncWorker]. */
const val SYNC_WORKER = "SyncWorker"

/** The name WorkManager uses for [ResendWorker]. */
const val RESEND_WORKER = "ResendWorker"

/**
 * Builds each app worker by name. A builder runs on first use, so a worker's dependencies resolve only when that worker runs.
 * An unknown name fails with a named error.
 */
class AppWorkerFactory(
    private val workers: Map<String, () -> AndroidWorker>,
) : AndroidWorkerFactory {
    override fun createWorker(workerClassName: String): AndroidWorker {
        val build = workers[workerClassName] ?: error("Unknown worker: $workerClassName")
        return build()
    }
}
