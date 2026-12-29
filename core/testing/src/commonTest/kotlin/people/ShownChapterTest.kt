package ke.kotlinke.android254.core.testing.people

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.people.observeShownChapter
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fakes.FakeChapterRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ShownChapterTest {
    @Test
    fun `a member sees their home chapter`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), chapters = Fixtures.severalChapters, homeChapterId = Fixtures.mombasa.id)

            assertEquals(DomainResult.Success(Fixtures.mombasa), repository.observeShownChapter().first())
        }

    @Test
    fun `a member with no home chapter sees Nairobi`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(), homeChapterId = null)

            assertEquals(DomainResult.Success(Fixtures.nairobi), repository.observeShownChapter().first())
        }

    @Test
    fun `a guest sees Nairobi`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest))

            assertEquals(DomainResult.Success(Fixtures.nairobi), repository.observeShownChapter().first())
        }

    @Test
    fun `a guest sees the first chapter by name when Nairobi is not listed`() =
        runTest {
            val repository =
                FakeChapterRepository(
                    FakeSession(AuthDomain.Guest),
                    chapters = listOf(Fixtures.mombasa, Fixtures.kisumu),
                )

            assertEquals(DomainResult.Success(Fixtures.kisumu), repository.observeShownChapter().first())
        }

    @Test
    fun `a guest with no chapters gets the home chapter failure`() =
        runTest {
            val repository = FakeChapterRepository(FakeSession(AuthDomain.Guest), chapters = emptyList())

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeShownChapter().first())
        }
}
