package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.AndroidWorker
import dev.brewkits.kmpworkmanager.background.domain.WorkerEnvironment
import dev.brewkits.kmpworkmanager.background.domain.WorkerResult
import ke.kotlinke.android254.core.data.sync.ResendRunner

/**
 * Re-sends every unsynced write through [ResendRunner]. It always returns [WorkerResult.Success], because the runner keeps
 * unsynced rows for the next run and a failed feature doesn't stop the others.
 */
class ResendWorker(
    private val resendRunner: ResendRunner,
) : AndroidWorker {
    override suspend fun doWork(
        input: String?,
        env: WorkerEnvironment,
    ): WorkerResult {
        resendRunner.resendAll()
        return WorkerResult.Success()
    }
}
