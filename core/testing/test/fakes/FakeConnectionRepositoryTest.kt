package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class FakeConnectionRepositoryTest {
    @Test
    fun `connectByCode adds the connection to observeConnections`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())
            val code = Fixtures.memberCodes.getValue(Fixtures.kevin.id)

            val result = repository.connectByCode(code)

            val connection = assertIs<DomainResult.Success<Connection>>(result).value
            assertContains(repository.observeConnections().asSnapshot(), connection)
        }

    @Test
    fun `removeConnection drops the connection from observeConnections`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            repository.removeConnection(Fixtures.brian.id)

            val remaining = repository.observeConnections().asSnapshot().map { it.member.id }
            assertFalse(Fixtures.brian.id in remaining)
        }

    @Test
    fun `connectByCode fails with NotFound for an unknown code`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.connectByCode("kke254:member:nobody-here"),
            )
        }

    @Test
    fun `resetMyCode returns a new code that observeMyCode then emits`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession())
            val previous = Fixtures.meCode

            val reset = assertIs<DomainResult.Success<String>>(repository.resetMyCode()).value

            assertNotEquals(previous, reset)
            assertEquals(DomainResult.Success(reset), repository.observeMyCode().first())
        }

    @Test
    fun `connectByCode fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeConnectionRepository(FakeSession(AuthState.Guest))

            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                repository.connectByCode(Fixtures.memberCodes.getValue(Fixtures.kevin.id)),
            )
        }
}
