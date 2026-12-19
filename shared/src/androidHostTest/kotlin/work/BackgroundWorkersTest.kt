package ke.kotlinke.android254.work

import dev.brewkits.kmpworkmanager.background.domain.WorkerEnvironment
import dev.brewkits.kmpworkmanager.background.domain.WorkerResult
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.data.sync.Resendable
import ke.kotlinke.android254.core.domain.sync.Syncable
import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private object DirectTransactionRunner : DatabaseTransactionRunner {
    override suspend fun <R> inTransaction(block: suspend () -> R): R = block()
}

private class FakeSyncable(
    private val succeeds: Boolean = true,
) : Syncable {
    var ran = false
        private set

    override suspend fun syncWith(synchronizer: Synchronizer): Boolean {
        ran = true
        return succeeds
    }
}

private class FakeResendable(
    private val throws: Boolean = false,
) : Resendable {
    var ran = false
        private set

    override suspend fun resendUnsynced() {
        ran = true
        check(!throws) { "send failed" }
    }
}

private fun syncWorker(
    syncables: List<Syncable>,
    lock: SyncLock = SyncLock(),
    analytics: RecordingAnalytics = RecordingAnalytics(),
) = SyncWorker(syncables, DirectTransactionRunner, lock, analytics)

class BackgroundWorkersTest {
    @Test
    fun `sync worker runs every syncable and succeeds when all succeed`() =
        runTest {
            val first = FakeSyncable()
            val second = FakeSyncable()

            val result = syncWorker(listOf(first, second)).doWork(null, WorkerEnvironment())

            assertIs<WorkerResult.Success>(result)
            assertTrue(first.ran)
            assertTrue(second.ran)
        }

    @Test
    fun `sync worker retries when one syncable fails and still runs the rest`() =
        runTest {
            val failing = FakeSyncable(succeeds = false)
            val passing = FakeSyncable()

            val result = syncWorker(listOf(failing, passing)).doWork(null, WorkerEnvironment())

            assertIs<WorkerResult.Retry>(result)
            assertTrue(passing.ran)
        }

    @Test
    fun `sync worker runs nothing and succeeds while another sync holds the lock`() =
        runTest {
            val syncable = FakeSyncable()
            val lock = SyncLock()
            val worker = syncWorker(listOf(syncable), lock)

            val result = lock.withLockOrNull { worker.doWork(null, WorkerEnvironment()) }

            assertIs<WorkerResult.Success>(result)
            assertFalse(syncable.ran)
        }

    @Test
    fun `lock is free again after a normal sync run`() =
        runTest {
            val lock = SyncLock()

            syncWorker(listOf(FakeSyncable()), lock).doWork(null, WorkerEnvironment())

            assertNotNull(lock.withLockOrNull { "free" })
        }

    @Test
    fun `lock is free again after a sync that retries`() =
        runTest {
            val lock = SyncLock()

            syncWorker(listOf(FakeSyncable(succeeds = false)), lock).doWork(null, WorkerEnvironment())

            assertNotNull(lock.withLockOrNull { "free" })
        }

    @Test
    fun `lock withLockOrNull returns null while the lock is held`() =
        runTest {
            val lock = SyncLock()

            val nested = lock.withLockOrNull { lock.withLockOrNull { "inner" } }

            assertNull(nested)
        }

    @Test
    fun `sync worker tracks started and finished with success`() =
        runTest {
            val analytics = RecordingAnalytics()

            syncWorker(listOf(FakeSyncable()), analytics = analytics).doWork(null, WorkerEnvironment())

            assertEquals(
                listOf(
                    RecordingAnalytics.Call.Track("sync_started", emptyMap()),
                    RecordingAnalytics.Call.Track("sync_finished", mapOf("success" to true)),
                ),
                analytics.calls,
            )
        }

    @Test
    fun `sync worker tracks finished with success false when a syncable fails`() =
        runTest {
            val analytics = RecordingAnalytics()

            syncWorker(listOf(FakeSyncable(succeeds = false)), analytics = analytics).doWork(null, WorkerEnvironment())

            assertEquals(
                RecordingAnalytics.Call.Track("sync_finished", mapOf("success" to false)),
                analytics.calls.last(),
            )
        }

    @Test
    fun `resend worker succeeds even when a resendable throws`() =
        runTest {
            val throwing = FakeResendable(throws = true)
            val after = FakeResendable()
            val worker = ResendWorker(ResendRunner(listOf(throwing, after)))

            val result = worker.doWork(null, WorkerEnvironment())

            assertIs<WorkerResult.Success>(result)
            assertTrue(after.ran)
        }

    @Test
    fun `factory builds the sync worker by name`() {
        val factory = AppWorkerFactory(mapOf(SYNC_WORKER to { syncWorker(emptyList()) }))

        assertIs<SyncWorker>(factory.createWorker(SYNC_WORKER))
    }

    @Test
    fun `factory fails with a named error for an unknown worker`() {
        val factory = AppWorkerFactory(emptyMap())

        val error = assertFailsWith<IllegalStateException> { factory.createWorker("NoSuchWorker") }

        assertEquals("Unknown worker: NoSuchWorker", error.message)
    }
}
