package ke.kotlinke.android254.core.testing.fakes

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeSyncManagerTest {
    @Test
    fun `isSyncing emits the initial value first`() =
        runTest {
            val manager = FakeSyncManager(initialSyncing = true)

            assertEquals(true, manager.isSyncing.first())
        }

    @Test
    fun `isSyncing defaults to not syncing`() =
        runTest {
            assertEquals(false, FakeSyncManager().isSyncing.first())
        }

    @Test
    fun `isSyncing emits each set value, once per change`() =
        runTest {
            val manager = FakeSyncManager()

            val seen = mutableListOf<Boolean>()
            val collector = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            collector.launch { manager.isSyncing.toList(seen) }
            manager.set(true)
            manager.set(true)
            manager.set(false)
            collector.cancel()

            assertEquals(listOf(false, true, false), seen)
        }

    @Test
    fun `requestSync counts each request`() {
        val manager = FakeSyncManager()

        manager.requestSync()
        manager.requestSync()
        manager.requestSync()

        assertEquals(3, manager.syncRequests)
    }

    @Test
    fun `syncRequests starts at zero`() {
        assertEquals(0, FakeSyncManager().syncRequests)
    }
}
