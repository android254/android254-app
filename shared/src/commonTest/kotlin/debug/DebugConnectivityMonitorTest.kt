package ke.kotlinke.android254.debug

import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DebugConnectivityMonitorTest {
    @Test
    fun `default conditions pass the delegate's online state through`() =
        runTest {
            val monitor = DebugConnectivityMonitor(FakeConnectivityMonitor(initial = true), FakeConditions())
            assertEquals(true, monitor.isOnline.first())
        }

    @Test
    fun `default conditions pass the delegate's offline state through`() =
        runTest {
            val monitor = DebugConnectivityMonitor(FakeConnectivityMonitor(initial = false), FakeConditions())
            assertEquals(false, monitor.isOnline.first())
        }

    @Test
    fun `offline conditions report false while the delegate is online`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val monitor = DebugConnectivityMonitor(FakeConnectivityMonitor(initial = true), conditions)
            assertEquals(false, monitor.isOnline.first())
        }

    @Test
    fun `clearing offline restores the delegate's value`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val delegate = FakeConnectivityMonitor(initial = true)
            val monitor = DebugConnectivityMonitor(delegate, conditions)
            assertEquals(false, monitor.isOnline.first())
            conditions.set(FakeConditionsState(offline = false))
            assertEquals(true, monitor.isOnline.first())
        }

    @Test
    fun `changes in the delegate reach collectors while online`() =
        runTest {
            val delegate = FakeConnectivityMonitor(initial = true)
            val monitor = DebugConnectivityMonitor(delegate, FakeConditions())
            val seen = mutableListOf<Boolean>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler), start = CoroutineStart.UNDISPATCHED) {
                monitor.isOnline.collect { seen += it }
            }
            delegate.set(false)
            assertEquals(listOf(true, false), seen)
        }

    @Test
    fun `repeated states are emitted once`() =
        runTest {
            val delegate = FakeConnectivityMonitor(initial = true)
            val conditions = FakeConditions()
            val monitor = DebugConnectivityMonitor(delegate, conditions)
            val seen = mutableListOf<Boolean>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler), start = CoroutineStart.UNDISPATCHED) {
                monitor.isOnline.collect { seen += it }
            }
            delegate.set(true)
            conditions.set(FakeConditionsState(pageSize = 2))
            delegate.set(false)
            delegate.set(false)
            conditions.set(FakeConditionsState(offline = true))
            conditions.set(FakeConditionsState(offline = true, pageSize = 2))
            conditions.set(FakeConditionsState())
            delegate.set(true)
            assertEquals(listOf(true, false, true), seen)
        }
}
