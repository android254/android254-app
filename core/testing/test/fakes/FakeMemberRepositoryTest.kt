package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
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
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))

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
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))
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
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.refresh())
        }

    @Test
    fun `searchMembers first load fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))

            val error =
                assertFailsWith<DomainException> {
                    repository.searchMembers("achieng").asSnapshot()
                }

            assertEquals(DomainError.Unauthorized, error.error)
        }

    @Test
    fun `observeMe fails with the read failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeMemberRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.observeMe().first())
        }

    @Test
    fun `updateProfile fails with the write failure and leaves the profile unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeMemberRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.updateProfile(profileUpdate()))
            assertEquals(DomainResult.Success(Fixtures.me), repository.observeMe().first())
        }

    @Test
    fun `updateProfile fails with Network while offline and leaves the profile unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeMemberRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.updateProfile(profileUpdate()))
            assertEquals(DomainResult.Success(Fixtures.me), repository.observeMe().first())
        }

    @Test
    fun `searchMembers serves every match across pages of the page size`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val repository = FakeMemberRepository(FakeSession(), conditions = conditions)

            val results = repository.searchMembers("").asSnapshot { scrollTo(Fixtures.members.lastIndex) }

            assertEquals(Fixtures.members.sortedBy { it.displayName.lowercase() }, results)
        }

    private fun profileUpdate(): ProfileUpdate =
        ProfileUpdate(
            displayName = "Njeri M.",
            headline = "Kotlin engineer",
            bio = null,
            links = emptyList(),
            openToWork = true,
        )
}
