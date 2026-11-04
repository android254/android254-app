package ke.kotlinke.android254.core.testing.connectivity

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeConnectivityMonitorTest {
    @Test
    fun `emits the initial value first`() =
        runTest {
            val monitor = FakeConnectivityMonitor(initial = false)

            val seen = mutableListOf<Boolean>()
            val collector = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            collector.launch { monitor.isOnline.toList(seen) }
            collector.cancel()

            assertEquals(listOf(false), seen)
        }

    @Test
    fun `emits each new value, once per change`() =
        runTest {
            val monitor = FakeConnectivityMonitor()

            val seen = mutableListOf<Boolean>()
            val collector = CoroutineScope(UnconfinedTestDispatcher(testScheduler))
            collector.launch { monitor.isOnline.toList(seen) }
            monitor.set(false)
            monitor.set(false)
            monitor.set(true)
            monitor.set(true)
            monitor.set(false)
            collector.cancel()

            assertEquals(listOf(true, false, true, false), seen)
        }

    @Test
    fun `defaults to online`() =
        runTest {
            val first = FakeConnectivityMonitor().isOnline.first()

            assertEquals(true, first)
        }
}
