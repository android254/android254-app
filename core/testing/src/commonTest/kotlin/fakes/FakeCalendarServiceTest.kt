package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeCalendarServiceTest {
    @Test
    fun `addEvent records each event in order and succeeds`() =
        runTest {
            val service = FakeCalendarService()

            val first = service.addEvent(Fixtures.fullEvent)
            val second = service.addEvent(Fixtures.onlineEvent)

            assertEquals(DomainResult.Success(true), first)
            assertEquals(DomainResult.Success(true), second)
            assertEquals(listOf(Fixtures.fullEvent, Fixtures.onlineEvent), service.added)
        }

    @Test
    fun `addEvent fails with the configured error and records nothing`() =
        runTest {
            val service = FakeCalendarService().apply { failWith = DomainError.NotFound }

            val result = service.addEvent(Fixtures.fullEvent)

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
            assertEquals(emptyList(), service.added)
        }
}
