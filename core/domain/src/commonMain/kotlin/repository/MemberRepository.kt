package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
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
     *
     * Guest: `Failure(Unauthorized)`.
     */
    fun observeMe(): Flow<DomainResult<Member>>

    /**
     * Another member's profile.
     *
     * Emits: the cached profile first when there is one, then the fresh profile. Emits `Failure(NotFound)` when no
     * member has the given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the member to read.
     */
    fun observeMember(id: MemberId): Flow<DomainResult<Member>>

    /**
     * Searches members by name or GitHub handle, one page at a time.
     *
     * Emits: pages come from the local cache, and more load from the network as the list is read. Failures arrive as
     * `LoadState.Error` holding a `DomainException`; a query that is too short fails with `Validation`. Ordered by
     * `displayName`, A to Z.
     *
     * Guest: the first load fails with `LoadState.Error` holding `Unauthorized`.
     *
     * @param query the text to search for.
     */
    fun searchMembers(query: String): Flow<PagingData<Member>>

    /**
     * Saves the editable fields of the signed-in member's profile: display name, headline, bio, links and open to work.
     *
     * Returns: `Success` with the saved profile. `Failure` with `Validation` (`field` names the bad field, such as
     * `links` for a bad URL), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param update the new values for the editable fields.
     */
    suspend fun updateProfile(update: ProfileUpdate): DomainResult<Member>

    suspend fun setPhoto(jpeg: ByteArray): DomainResult<Member>

    suspend fun removePhoto(): DomainResult<Member>

    /**
     * Fetches the signed-in member's profile from the backend and updates the cache that [observeMe] reads.
     *
     * Returns: `Success(Unit)` when the cache is up to date. `Failure` with `Network`, `Unauthorized` or `Unknown`.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    suspend fun refresh(): DomainResult<Unit>

    /**
     * The member directory, one page at a time, without the viewer.
     *
     * Emits: pages come from the network as the list is read, and the members read are cached. An empty [query] is
     * allowed and lists everyone. Failures arrive as `LoadState.Error` holding a `DomainException`. Ordered by shared
     * topics with the viewer, most first, then `displayName`, A to Z.
     *
     * Guest: the first load fails with `LoadState.Error` holding `Unauthorized`.
     *
     * @param query text matched against name, handle and topic names; empty matches everyone.
     * @param tag keeps only members with this tag, or null for any.
     * @param openToWork when true, keeps only members who are open to work.
     */
    fun observeDirectory(
        query: String,
        tag: TagId?,
        openToWork: Boolean,
    ): Flow<PagingData<Member>>

    /**
     * Members the viewer may want to connect with.
     *
     * Emits: up to 10 members the viewer is not connected to, or an empty list when there are none or the backend
     * cannot be reached. It is not paged because the list is short and chosen by the backend, so it has no fixed order.
     *
     * Guest: an empty list.
     */
    fun observeSuggestions(): Flow<List<Member>>

    /**
     * A member's accepted talks.
     *
     * Emits: the cached talks first when there are any, then the fresh talks. Newest `startsAt` first. An empty list
     * when the member has none, or when the member is unknown or the backend cannot be reached and nothing is cached.
     *
     * Guest: an empty list.
     *
     * @param id the member whose talks to read.
     */
    fun observeTalks(id: MemberId): Flow<List<MemberTalk>>

    /**
     * Asks a member to mentor the viewer.
     *
     * Returns: `Success(Unit)` once the request is sent. `Failure` with `Validation` (the member doesn't accept
     * mentees), `Conflict` (already requested), `NotFound`, `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the member to ask.
     */
    suspend fun requestMentorship(id: MemberId): DomainResult<Unit>
}
