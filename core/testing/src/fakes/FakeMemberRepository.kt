package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/**
 * An in-memory [MemberRepository]. Reads follow the shared [FakeSession]: guests and signed-out viewers get
 * `Unauthorized` for everything that is about "me" or needs a viewer, and the paged search fails its first load.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param members the members to start with. Defaults to [Fixtures.members].
 * @param conditions the conditions the reads, paged search and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeMemberRepository(
    private val session: FakeSession,
    members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
) : MemberRepository {
    private val memberList = MutableStateFlow(members)

    override fun observeMe(): Flow<DomainResult<Member>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, memberList) { state, all ->
                    when (state) {
                        is AuthDomain.SignedIn -> findMember(all, state.memberId)
                        else -> DomainResult.Failure(DomainError.Unauthorized)
                    }
                },
        )

    override fun observeMember(id: MemberId): Flow<DomainResult<Member>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, memberList) { state, all ->
                    when (state) {
                        is AuthDomain.SignedIn -> findMember(all, id)
                        else -> DomainResult.Failure(DomainError.Unauthorized)
                    }
                },
        )

    override fun searchMembers(query: String): Flow<PagingData<Member>> {
        val needle = query.trim()
        return conditions.pager(
            gate = {
                if (session.signedInMemberId == null) {
                    DomainError.Unauthorized
                } else {
                    null
                }
            },
            items = {
                memberList.value
                    .filter { needle.isEmpty() || matches(it, needle) }
                    .sortedBy { it.displayName.lowercase() }
            },
        )
    }

    override suspend fun updateProfile(update: ProfileUpdate): DomainResult<Member> = conditions.call { updateIfAllowed(update) }

    override suspend fun refresh(): DomainResult<Unit> =
        conditions.call {
            if (session.signedInMemberId == null) {
                DomainResult.Failure(DomainError.Unauthorized)
            } else {
                DomainResult.Success(Unit)
            }
        }

    private fun updateIfAllowed(update: ProfileUpdate): DomainResult<Member> {
        val memberId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        val current =
            memberList.value.firstOrNull { it.id == memberId }
                ?: return DomainResult.Failure(DomainError.NotFound)
        val updated =
            current.copy(
                displayName = update.displayName,
                headline = update.headline,
                bio = update.bio,
                links = update.links,
                openToWork = update.openToWork,
            )
        memberList.update { list ->
            list.map {
                if (it.id == memberId) {
                    updated
                } else {
                    it
                }
            }
        }
        return DomainResult.Success(updated)
    }

    private fun findMember(
        all: List<Member>,
        id: MemberId,
    ): DomainResult<Member> {
        val member = all.firstOrNull { it.id == id } ?: return DomainResult.Failure(DomainError.NotFound)
        return DomainResult.Success(member)
    }

    private fun matches(
        member: Member,
        needle: String,
    ): Boolean =
        member.displayName.contains(needle, ignoreCase = true) ||
            member.githubHandle.contains(needle, ignoreCase = true)
}
