package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FakeMemberRepositoryTest {
    @Test
    fun `observeMe emits the signed-in member`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            assertEquals(DomainResult.Success(Fixtures.me), repository.observeMe().first())
        }

    @Test
    fun `observeMe fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthState.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeMe().first())
        }

    @Test
    fun `observeMember fails with NotFound for an unknown ID`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.observeMember(MemberId("member-unknown")).first(),
            )
        }

    @Test
    fun `observeMe reflects the profile after updateProfile`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())
            val update =
                ProfileUpdate(
                    displayName = "Njeri M.",
                    headline = "Kotlin engineer",
                    bio = null,
                    links = emptyList(),
                    openToWork = true,
                )

            repository.updateProfile(update)

            val expected =
                Fixtures.me.copy(
                    displayName = "Njeri M.",
                    headline = "Kotlin engineer",
                    bio = null,
                    links = emptyList(),
                    openToWork = true,
                )
            assertEquals(DomainResult.Success(expected), repository.observeMe().first())
        }

    @Test
    fun `searchMembers matches a lowercase part of a name`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val results = repository.searchMembers("achieng").asSnapshot()

            assertEquals(listOf(Fixtures.faith), results)
        }

    @Test
    fun `updateProfile fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthState.Guest))
            val update =
                ProfileUpdate(
                    displayName = "Njeri M.",
                    headline = "Kotlin engineer",
                    bio = null,
                    links = emptyList(),
                    openToWork = true,
                )

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.updateProfile(update))
        }

    @Test
    fun `refresh fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthState.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.refresh())
        }

    @Test
    fun `searchMembers first load fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthState.Guest))

            val error =
                assertFailsWith<DomainException> {
                    repository.searchMembers("achieng").asSnapshot()
                }

            assertEquals(DomainError.Unauthorized, error.error)
        }
}
