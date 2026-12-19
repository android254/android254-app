package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.Constraints
import dev.brewkits.kmpworkmanager.background.domain.ExistingPolicy
import dev.brewkits.kmpworkmanager.background.domain.TaskTrigger
import dev.brewkits.kmpworkmanager.testing.FakeBackgroundTaskScheduler
import ke.kotlinke.android254.di.BackendConfig
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackgroundSchedulingTest {
    private val sixHoursMs = 6 * 60 * 60 * 1000L

    @Test
    fun `switch off schedules nothing`() =
        runTest {
            val scheduler = FakeBackgroundTaskScheduler()

            scheduler.scheduleBackgroundWork(enabled = false)

            assertTrue(scheduler.enqueuedTasks.isEmpty())
        }

    @Test
    fun `switch on schedules the start-up sync, the periodic sync and the re-send`() =
        runTest {
            val scheduler = FakeBackgroundTaskScheduler()

            scheduler.scheduleBackgroundWork(enabled = true)

            val tasks = scheduler.enqueuedTasks.associateBy { it.id }
            assertEquals(setOf(SYNC_ON_START_TASK, SYNC_EVENTS_TASK, RESEND_UNSYNCED_TASK), tasks.keys)

            val startup = tasks.getValue(SYNC_ON_START_TASK)
            assertEquals(SYNC_WORKER, startup.workerClassName)
            assertEquals(TaskTrigger.OneTime(), startup.trigger)

            val events = tasks.getValue(SYNC_EVENTS_TASK)
            assertEquals(SYNC_WORKER, events.workerClassName)
            assertEquals(TaskTrigger.Periodic(sixHoursMs), events.trigger)

            val resend = tasks.getValue(RESEND_UNSYNCED_TASK)
            assertEquals(RESEND_WORKER, resend.workerClassName)
            assertEquals(TaskTrigger.Periodic(TaskTrigger.Periodic.MIN_INTERVAL_MS), resend.trigger)

            scheduler.enqueuedTasks.forEach {
                assertEquals(Constraints(requiresNetwork = true), it.constraints)
                assertEquals(ExistingPolicy.KEEP, it.policy)
            }
        }

    @Test
    fun `scheduling twice still holds the same three tasks`() =
        runTest {
            val scheduler = FakeBackgroundTaskScheduler()

            scheduler.scheduleBackgroundWork(enabled = true)
            scheduler.scheduleBackgroundWork(enabled = true)

            assertEquals(
                setOf(SYNC_ON_START_TASK, SYNC_EVENTS_TASK, RESEND_UNSYNCED_TASK),
                scheduler.enqueuedTasks.map { it.id }.toSet(),
            )
            assertTrue(scheduler.enqueuedTasks.all { it.policy == ExistingPolicy.KEEP })
        }

    @Test
    fun `the background work switch is off until the repositories are real`() {
        assertEquals(false, BackendConfig.BACKGROUND_WORK_ENABLED)
    }
}
