package ke.kotlinke.android254.core.data.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ResendRunnerTest {
    @Test
    fun aFailingFeatureDoesNotStopTheRest() =
        runTest {
            val after = RecordingResendable()
            val runner = ResendRunner(listOf(ThrowingResendable(), after))

            runner.resendAll()

            assertTrue(after.ran)
        }

    @Test
    fun cancellationPropagates() =
        runTest {
            val after = RecordingResendable()
            val runner = ResendRunner(listOf(CancellingResendable(), after))

            assertFailsWith<CancellationException> { runner.resendAll() }

            assertEquals(false, after.ran)
        }

    @Test
    fun anEmptyListDoesNothing() =
        runTest {
            ResendRunner(emptyList()).resendAll()
        }

    @Test
    fun everyFeatureRunsOnce() =
        runTest {
            val first = RecordingResendable()
            val second = RecordingResendable()

            ResendRunner(listOf(first, second)).resendAll()

            assertEquals(1, first.runs)
            assertEquals(1, second.runs)
        }

    private class RecordingResendable : Resendable {
        var runs = 0
        val ran: Boolean get() = runs > 0

        override suspend fun resendUnsynced() {
            runs++
        }
    }

    private class ThrowingResendable : Resendable {
        override suspend fun resendUnsynced() = error("feature failed")
    }

    private class CancellingResendable : Resendable {
        override suspend fun resendUnsynced() = throw CancellationException("cancelled")
    }
}
