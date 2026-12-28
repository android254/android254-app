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
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class FakeMemberRepositoryTest {
    @Test
    fun `observeMe emits the signed-in member`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            assertEquals(DomainResult.Success(Fixtures.me), repository.observeMe().first())
        }

    @Test
    fun `observeMe follows the viewer role`() =
        runTest {
            val conditions = FakeConditions()
            val repository = FakeMemberRepository(FakeSession(), conditions = conditions)

            assertEquals(DomainResult.Success(Fixtures.me.copy(isOrganiser = true)), repository.observeMe().first())

            conditions.set(FakeConditionsState(viewerRole = ViewerRole.Member))

            assertEquals(DomainResult.Success(Fixtures.me.copy(isOrganiser = false)), repository.observeMe().first())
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

            val results = repository.searchMembers("faith ach").asSnapshot()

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

    @Test
    fun `observeDirectory excludes the viewer and sorts by shared topics then name`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val names = repository.observeDirectory("", null, false).asSnapshot().map { it.displayName }

            assertEquals(
                listOf(
                    "Amani Kimani",
                    "Achieng Odhiambo",
                    "Faith Achieng",
                    "Kevin Kipkemboi",
                    "Mercy Chelangat",
                    "Wanjiku Njeri",
                    "Zawadi Hassan",
                    "Brian Otieno",
                    "Kevin Mutua",
                ),
                names,
            )
        }

    @Test
    fun `observeDirectory filters by name, handle or topic name ignoring case`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            fun ids(query: String) = repository.observeDirectory(query, null, false)

            assertEquals(listOf(Fixtures.amani.id), ids("AMANI K").asSnapshot().map { it.id })
            assertEquals(listOf(Fixtures.wanjiku.id), ids("wanjiku-nj").asSnapshot().map { it.id })
            assertEquals(
                listOf(Fixtures.kevin.id, Fixtures.kevinMutua.id),
                ids("android tv").asSnapshot().map { it.id },
            )
        }

    @Test
    fun `observeDirectory filters by tag`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val mentors = repository.observeDirectory("", Fixtures.mentorTag.id, false).asSnapshot().map { it.id }

            assertEquals(listOf(Fixtures.amani.id, Fixtures.achieng.id, Fixtures.faith.id), mentors)
        }

    @Test
    fun `observeDirectory filters by open to work`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val open = repository.observeDirectory("", null, true).asSnapshot().map { it.id }

            assertEquals(listOf(Fixtures.kevin.id, Fixtures.brian.id), open)
        }

    @Test
    fun `observeDirectory fails its first load with Unauthorized for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))

            val failure =
                assertFailsWith<DomainException> {
                    repository.observeDirectory("", null, false).asSnapshot()
                }
            assertEquals(DomainError.Unauthorized, failure.error)
        }

    @Test
    fun `observeSuggestions excludes the viewer and connections`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val ids = repository.observeSuggestions().first().map { it.id }

            val excluded = setOf(Fixtures.me.id) + Fixtures.connections.map { it.member.id }
            assertEquals(Fixtures.members.map { it.id }.filterNot { it in excluded }, ids)
        }

    @Test
    fun `observeSuggestions follows the injected connections and caps at ten`() =
        runTest {
            val extra =
                (1..12).map { Fixtures.zawadi.copy(id = MemberId("extra-$it")) }
            val repository =
                FakeMemberRepository(FakeSession(), members = Fixtures.members + extra, connectedIds = { setOf(Fixtures.brian.id) })

            val ids = repository.observeSuggestions().first().map { it.id }

            assertEquals(10, ids.size)
            assertEquals(Fixtures.faith.id, ids.first())
        }

    @Test
    fun `observeSuggestions is empty for a guest`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession(AuthDomain.Guest))

            assertEquals(emptyList(), repository.observeSuggestions().first())
        }

    @Test
    fun `observeTalks emits a member's talks newest first`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            assertEquals(
                listOf(Fixtures.amaniUpcomingTalk, Fixtures.amaniPastTalk),
                repository.observeTalks(Fixtures.amani.id).first(),
            )
        }

    @Test
    fun `observeTalks is empty for a member with none and for a guest`() =
        runTest {
            assertEquals(emptyList(), FakeMemberRepository(FakeSession()).observeTalks(Fixtures.brian.id).first())
            assertEquals(
                emptyList(),
                FakeMemberRepository(FakeSession(AuthDomain.Guest)).observeTalks(Fixtures.amani.id).first(),
            )
        }

    @Test
    fun `requestMentorship succeeds for a member who accepts mentees`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            assertEquals(DomainResult.Success(Unit), repository.requestMentorship(Fixtures.amani.id))
        }

    @Test
    fun `requestMentorship fails with Conflict when already requested`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())
            repository.requestMentorship(Fixtures.amani.id)

            val result = repository.requestMentorship(Fixtures.amani.id)

            assertIs<DomainError.Conflict>(assertIs<DomainResult.Failure>(result).error)
        }

    @Test
    fun `requestMentorship fails with Validation when the member does not accept mentees`() =
        runTest {
            val repository = FakeMemberRepository(FakeSession())

            val result = repository.requestMentorship(Fixtures.brian.id)

            assertIs<DomainError.Validation>(assertIs<DomainResult.Failure>(result).error)
        }

    @Test
    fun `requestMentorship fails with NotFound for an unknown member and Unauthorized for a guest`() =
        runTest {
            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                FakeMemberRepository(FakeSession()).requestMentorship(MemberId("nobody")),
            )
            assertEquals(
                DomainResult.Failure(DomainError.Unauthorized),
                FakeMemberRepository(FakeSession(AuthDomain.Guest)).requestMentorship(Fixtures.amani.id),
            )
        }
}
