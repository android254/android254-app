package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeChapterRepositoryTest {
    @Test
    fun `observeChapters emits the chapters sorted by name`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            assertEquals(
                listOf(Fixtures.kampala, Fixtures.kisumu, Fixtures.mombasa, Fixtures.nairobi, Fixtures.online),
                repository.observeChapters().first(),
            )
        }

    @Test
    fun `observeHomeChapter emits the signed-in member's home chapter`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            assertEquals(DomainResult.Success(Fixtures.nairobi), repository.observeHomeChapter().first())
        }

    @Test
    fun `observeHomeChapter fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest), chapters = Fixtures.severalChapters)

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeHomeChapter().first())
        }

    @Test
    fun `observeHomeChapter fails with NotFound when no home chapter is set`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters, homeChapterId = null)

            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.observeHomeChapter().first())
        }

    @Test
    fun `setHomeChapter makes the observed home chapter the new one`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            val result = repository.setHomeChapter(Fixtures.mombasa.id)

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(DomainResult.Success(Fixtures.mombasa), repository.observeHomeChapter().first())
        }

    @Test
    fun `setHomeChapter fails with NotFound for an unknown chapter`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            val result = repository.setHomeChapter(ChapterId("chapter-unknown"))

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
            assertEquals(DomainResult.Success(Fixtures.nairobi), repository.observeHomeChapter().first())
        }

    @Test
    fun `setHomeChapter fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest), chapters = Fixtures.severalChapters)

            val result = repository.setHomeChapter(Fixtures.mombasa.id)

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), result)
        }

    @Test
    fun `followChapter fails with NotFound for an unknown chapter`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.followChapter(ChapterId("chapter-unknown")),
            )
        }

    @Test
    fun `followChapter and unfollowChapter succeed for a signed-in viewer`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters)

            assertEquals(DomainResult.Success(Unit), repository.followChapter(Fixtures.kisumu.id))
            assertEquals(DomainResult.Success(Unit), repository.unfollowChapter(Fixtures.kisumu.id))
        }

    @Test
    fun `followChapter fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest), chapters = Fixtures.severalChapters)

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.followChapter(Fixtures.kisumu.id),
            )
        }

    @Test
    fun `refresh succeeds`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest), chapters = Fixtures.severalChapters)

            assertEquals(DomainResult.Success(Unit), repository.refresh())
        }

    @Test
    fun `observeChapters emits no chapters while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters, conditions = conditions)

            assertEquals(emptyList(), repository.observeChapters().first())
        }

    @Test
    fun `setHomeChapter fails with the write failure and leaves the home chapter unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters, conditions = conditions)
            val before = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.setHomeChapter(Fixtures.mombasa.id))
            assertEquals(before, repository.observeHomeChapter().first())
        }

    @Test
    fun `setHomeChapter fails with Network while offline and leaves the home chapter unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters, conditions = conditions)
            val before = repository.observeHomeChapter().first()

            assertEquals(DomainResult.Failure(DomainError.Network), repository.setHomeChapter(Fixtures.mombasa.id))
            assertEquals(before, repository.observeHomeChapter().first())
        }
}
