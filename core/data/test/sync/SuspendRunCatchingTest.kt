package ke.kotlinke.android254.core.data.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SuspendRunCatchingTest {
    @Test
    fun aSuccessfulBlockGivesItsValue() =
        runTest {
            val result = suspendRunCatching { "value" }

            assertTrue(result.isSuccess)
            assertEquals("value", result.getOrNull())
        }

    @Test
    fun anExceptionBecomesAFailure() =
        runTest {
            val error = IllegalStateException("boom")

            val result = suspendRunCatching<String> { throw error }

            assertTrue(result.isFailure)
            assertEquals(error, result.exceptionOrNull())
        }

    @Test
    fun cancellationIsRethrownNotSwallowed() =
        runTest {
            assertFailsWith<CancellationException> {
                suspendRunCatching<String> { throw CancellationException("cancelled") }
            }
        }
}
