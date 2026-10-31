package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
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
 */
class FakeMemberRepository(
    private val session: FakeSession,
    members: List<Member> = Fixtures.members,
) : MemberRepository {
    private val memberList = MutableStateFlow(members)

    override fun observeMe(): Flow<DomainResult<Member>> =
        combine(session.state, memberList) { state, all ->
            when (state) {
                is AuthState.SignedIn -> findMember(all, state.memberId)
                else -> DomainResult.Failure(DomainError.Unauthorized)
            }
        }

    override fun observeMember(id: MemberId): Flow<DomainResult<Member>> =
        combine(session.state, memberList) { state, all ->
            when (state) {
                is AuthState.SignedIn -> findMember(all, id)
                else -> DomainResult.Failure(DomainError.Unauthorized)
            }
        }

    override fun searchMembers(query: String): Flow<PagingData<Member>> {
        val needle = query.trim()
        return Pager(
            config = PagingConfig(pageSize = PAGE_SIZE),
            pagingSourceFactory = {
                MemberSearchPagingSource(
                    matches =
                        memberList.value
                            .filter { needle.isEmpty() || matches(it, needle) }
                            .sortedBy { it.displayName.lowercase() },
                    session = session,
                )
            },
        ).flow
    }

    override suspend fun updateProfile(update: ProfileUpdate): DomainResult<Member> {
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

    override suspend fun refresh(): DomainResult<Unit> =
        if (session.signedInMemberId == null) {
            DomainResult.Failure(DomainError.Unauthorized)
        } else {
            DomainResult.Success(Unit)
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

    private companion object {
        const val PAGE_SIZE = 50
    }
}

/**
 * Serves the search results in a single page. A viewer who isn't signed in gets a load error holding `Unauthorized`
 * instead of the matches.
 */
private class MemberSearchPagingSource(
    private val matches: List<Member>,
    private val session: FakeSession,
) : PagingSource<Int, Member>() {
    override fun getRefreshKey(state: PagingState<Int, Member>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Member> {
        if (session.signedInMemberId == null) {
            return LoadResult.Error(DomainException(DomainError.Unauthorized))
        }
        return LoadResult.Page(data = matches, prevKey = null, nextKey = null)
    }
}
