@file:OptIn(ExperimentalCoroutinesApi::class)

package ke.kotlinke.android254.core.testing.conditions

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class FakeConditionsTest {
    @Test
    fun `defaults are fast, healthy, online and a page size of 50`() {
        assertEquals(FakeConditionsState(), FakeConditions().state.value)
        assertEquals(50, FakeConditions().state.value.pageSize)
    }

    @Test
    fun `set is seen on state`() {
        val conditions = FakeConditions()
        val changed = FakeConditionsState(offline = true, pageSize = 2)

        conditions.set(changed)

        assertEquals(changed, conditions.state.value)
    }

    @Test
    fun `call returns the block's result by default`() =
        runTest {
            val result = FakeConditions().call { DomainResult.Success("saved") }

            assertEquals(DomainResult.Success("saved"), result)
        }

    @Test
    fun `call fails with Network when offline, even with a write failure set`() =
        runTest {
            val conditions =
                FakeConditions(FakeConditionsState(offline = true, writeFailure = DomainError.Forbidden))
            var ran = false

            val result =
                conditions.call {
                    ran = true
                    DomainResult.Success("saved")
                }

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertFalse(ran)
        }

    @Test
    fun `call fails with the write failure without running the block`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            var ran = false

            val result =
                conditions.call {
                    ran = true
                    DomainResult.Success("saved")
                }

            assertEquals(DomainResult.Failure(DomainError.Forbidden), result)
            assertFalse(ran)
        }

    @Test
    fun `call waits for the latency in virtual time`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 500.milliseconds))

            conditions.call { DomainResult.Success(Unit) }

            assertEquals(500, testScheduler.currentTime)
        }

    @Test
    fun `read emits the source, then the failure after it is set, then the source after it is cleared`() =
        runTest {
            val conditions = FakeConditions()
            val values = collectRead(conditions, source = MutableStateFlow("live"))

            runCurrent()
            assertEquals(listOf("live"), values)

            conditions.set(FakeConditionsState(readFailure = DomainError.Network))
            runCurrent()
            assertEquals(listOf("live", "failed"), values)

            conditions.set(FakeConditionsState())
            runCurrent()
            assertEquals(listOf("live", "failed", "live"), values)
        }

    @Test
    fun `read waits for the latency before its first emission`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 2.seconds))
            val values = collectRead(conditions, source = MutableStateFlow("live"))

            runCurrent()
            assertEquals(emptyList(), values)

            testScheduler.advanceTimeBy(2.seconds)
            runCurrent()
            assertEquals(listOf("live"), values)
        }

    private fun TestScope.collectRead(
        conditions: FakeConditions,
        source: Flow<String>,
    ): List<String> {
        val values = mutableListOf<String>()
        val flow = conditions.read(whenFailed = { "failed" }, source = source)
        backgroundScope.launch { flow.collect { values += it } }
        return values
    }
}
