package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeEventRepositoryTest {
    @Test
    fun `observeEvents lists the chapter's events and no event from another chapter`() =
        runTest {
            val repository = FakeEventRepository()

            val results = repository.observeEvents(Fixtures.nairobi.id).asSnapshot()

            assertContains(results, Fixtures.meetup)
            assertTrue(results.all { it.chapterId == Fixtures.nairobi.id })
        }

    @Test
    fun `observeEvent fails with NotFound for an unknown event`() =
        runTest {
            val repository = FakeEventRepository()

            val result = repository.observeEvent(EventId("event-unknown")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun `observeSessions lists the event's sessions in start order`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(Fixtures.meetupSessions, repository.observeSessions(Fixtures.meetup.id).first())
        }

    @Test
    fun `refresh succeeds`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(DomainResult.Success(Unit), repository.refresh(Fixtures.nairobi.id))
        }

    @Test
    fun `refresh fails with NotFound for a chapter the repository does not know`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.refresh(ChapterId("chapter-unknown")),
            )
        }
}
