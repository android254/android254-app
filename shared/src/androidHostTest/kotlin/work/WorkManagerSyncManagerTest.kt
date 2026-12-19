package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.BackgroundTaskScheduler
import dev.brewkits.kmpworkmanager.background.domain.ExistingPolicy
import dev.brewkits.kmpworkmanager.background.domain.TaskState
import dev.brewkits.kmpworkmanager.background.domain.TaskTrigger
import dev.brewkits.kmpworkmanager.testing.FakeBackgroundTaskScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The fake doesn't report task states, so this scheduler adds them. Everything else goes to the fake, which records the
 * enqueues.
 */
private class StateReportingScheduler(
    val fake: FakeBackgroundTaskScheduler,
) : BackgroundTaskScheduler by fake {
    private val states = mutableMapOf<String, MutableStateFlow<TaskState>>()

    fun setState(
        id: String,
        state: TaskState,
    ) {
        stateOf(id).value = state
    }

    override fun observeTaskState(id: String): Flow<TaskState> = stateOf(id)

    private fun stateOf(id: String): MutableStateFlow<TaskState> = states.getOrPut(id) { MutableStateFlow(TaskState.Unknown) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkManagerSyncManagerTest {
    @Test
    fun `is syncing while the start-up sync runs`() =
        runTest {
            val scheduler = StateReportingScheduler(FakeBackgroundTaskScheduler())
            val manager = WorkManagerSyncManager(scheduler, enabled = true, scope = testSyncScope())

            scheduler.setState(SYNC_ON_START_TASK, TaskState.Running)

            assertTrue(manager.isSyncing.first())
        }

    @Test
    fun `is syncing while the periodic sync runs`() =
        runTest {
            val scheduler = StateReportingScheduler(FakeBackgroundTaskScheduler())
            val manager = WorkManagerSyncManager(scheduler, enabled = true, scope = testSyncScope())

            scheduler.setState(SYNC_EVENTS_TASK, TaskState.Running)

            assertTrue(manager.isSyncing.first())
        }

    @Test
    fun `is not syncing when neither sync task runs`() =
        runTest {
            val scheduler = StateReportingScheduler(FakeBackgroundTaskScheduler())
            val manager = WorkManagerSyncManager(scheduler, enabled = true, scope = testSyncScope())

            scheduler.setState(SYNC_ON_START_TASK, TaskState.Succeeded())
            scheduler.setState(SYNC_EVENTS_TASK, TaskState.Failed("network"))

            assertFalse(manager.isSyncing.first())
        }

    @Test
    fun `request sync enqueues the start-up sync`() =
        runTest {
            val fake = FakeBackgroundTaskScheduler()
            val manager = WorkManagerSyncManager(StateReportingScheduler(fake), enabled = true, scope = testSyncScope())

            manager.requestSync()
            advanceUntilIdle()

            val request = fake.enqueuedTasks.single()
            assertEquals(SYNC_ON_START_TASK, request.id)
            assertEquals(SYNC_WORKER, request.workerClassName)
            assertEquals(TaskTrigger.OneTime(), request.trigger)
            assertEquals(ExistingPolicy.KEEP, request.policy)
        }

    @Test
    fun `request sync enqueues nothing when the switch is off`() =
        runTest {
            val fake = FakeBackgroundTaskScheduler()
            val manager = WorkManagerSyncManager(StateReportingScheduler(fake), enabled = false, scope = testSyncScope())

            manager.requestSync()
            advanceUntilIdle()

            assertTrue(fake.enqueuedTasks.isEmpty())
        }
}

private fun TestScope.testSyncScope(): CoroutineScope = CoroutineScope(StandardTestDispatcher(testScheduler))
