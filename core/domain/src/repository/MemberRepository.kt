package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads and updates member profiles. Reads come from the local cache first, then refresh from the backend. */
interface MemberRepository {
    /**
     * The signed-in member's own profile.
     *
     * Emits: the cached profile first when there is one, then the fresh profile after [refresh] or the first network
     * read succeeds. Emits `Failure(Unauthorized)` when nobody is signed in, and `Failure(NotFound)` when the profile
     * does not exist.
     */
    fun observeMe(): Flow<DomainResult<Member>>

    /**
     * Another member's profile.
     *
     * Emits: the cached profile first when there is one, then the fresh profile. Emits `Failure(NotFound)` when no
     * member has the given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * @param id the member to read.
     */
    fun observeMember(id: MemberId): Flow<DomainResult<Member>>

    /**
     * Searches members by name or GitHub handle.
     *
     * Returns: `Success` with the matching members, one page at a time. `Failure` with `Network`, `Unauthorized` or
     * `Validation` (the [query] is too short).
     *
     * @param query the text to search for.
     */
    suspend fun searchMembers(query: String): DomainResult<List<Member>>

    /**
     * Saves the editable fields of the signed-in member's profile: display name, headline, bio, links and open to work.
     *
     * Returns: `Success` with the saved profile. `Failure` with `Validation` (`field` names the bad field, such as
     * `links` for a bad URL), `Unauthorized` or `Network`.
     *
     * @param member the profile with the new values.
     */
    suspend fun updateProfile(member: Member): DomainResult<Member>

    /**
     * Fetches the signed-in member's profile from the backend and updates the cache that [observeMe] reads.
     *
     * Returns: `Success(Unit)` when the cache is up to date. `Failure` with `Network`, `Unauthorized` or `Unknown`.
     */
    suspend fun refresh(): DomainResult<Unit>
}
