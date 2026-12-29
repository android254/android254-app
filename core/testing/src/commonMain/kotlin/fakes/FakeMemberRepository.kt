package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.people.sharedTopics
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * An in-memory [MemberRepository]. Reads follow the shared [FakeSession]: guests and signed-out viewers get
 * `Unauthorized` for everything that is about "me" or needs a viewer, and the paged search fails its first load.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param members the members to start with. Defaults to [Fixtures.members].
 * @param conditions the conditions the reads, paged search and writes honour. Defaults to a fast, healthy, online server.
 * @param talks each member's accepted talks, by member ID. Defaults to [Fixtures.memberTalks].
 * @param connectedIds the IDs of the members the viewer is connected to, read each time suggestions are built. Defaults
 * to the members in [Fixtures.connections]. Pass a function over a [FakeConnectionRepository]'s state to keep the two in step.
 */
class FakeMemberRepository(
    private val session: FakeSession,
    members: List<Member> = Fixtures.members,
    private val conditions: FakeConditions = FakeConditions(),
    private val talks: Map<MemberId, List<MemberTalk>> = Fixtures.memberTalks,
    private val connectedIds: () -> Set<MemberId> = { Fixtures.connections.mapTo(HashSet()) { it.member.id } },
) : MemberRepository {
    private val memberList = MutableStateFlow(members)
    private val mentorshipRequests = MutableStateFlow<Set<MemberId>>(emptySet())

    override fun observeMe(): Flow<DomainResult<Member>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, memberList, conditions.state) { state, all, current ->
                    when (state) {
                        is AuthDomain.SignedIn -> findMember(all, state.memberId).map { it.viewedAs(current.viewerRole) }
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

    override fun observeDirectory(
        query: String,
        tag: TagId?,
        openToWork: Boolean,
    ): Flow<PagingData<Member>> {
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
                val all = memberList.value
                val viewer = all.firstOrNull { it.id == session.signedInMemberId }
                val myTopics = viewer?.topics?.items.orEmpty()
                all
                    .filter { it.id != viewer?.id }
                    .filter { needle.isEmpty() || matches(it, needle) || it.topics.items.any { topic -> topic.name.contains(needle, ignoreCase = true) } }
                    .filter { tag == null || it.tags.any { memberTag -> memberTag.id == tag } }
                    .filter { !openToWork || it.openToWork }
                    .sortedWith(
                        compareByDescending<Member> { sharedTopics(it, myTopics).size }
                            .thenBy { it.displayName.lowercase() },
                    )
            },
        )
    }

    override fun observeSuggestions(): Flow<List<Member>> =
        conditions.read(
            whenFailed = { emptyList() },
            source =
                combine(session.state, memberList) { state, all ->
                    val viewerId = (state as? AuthDomain.SignedIn)?.memberId
                    if (viewerId == null) {
                        emptyList()
                    } else {
                        val connected = connectedIds()
                        all.filter { it.id != viewerId && it.id !in connected }.take(SUGGESTION_LIMIT)
                    }
                },
        )

    override fun observeTalks(id: MemberId): Flow<List<MemberTalk>> =
        conditions.read(
            whenFailed = { emptyList() },
            source =
                session.state.map { state ->
                    if (state is AuthDomain.SignedIn) {
                        talks[id].orEmpty().sortedByDescending { it.startsAt }
                    } else {
                        emptyList()
                    }
                },
        )

    override suspend fun requestMentorship(id: MemberId): DomainResult<Unit> = conditions.call { requestIfAllowed(id) }

    override suspend fun updateProfile(update: ProfileUpdate): DomainResult<Member> = conditions.call { updateIfAllowed(update) }

    override suspend fun setPhoto(jpeg: ByteArray): DomainResult<Member> = conditions.call { changePhoto(OWN_PHOTO_URL) }

    override suspend fun removePhoto(): DomainResult<Member> = conditions.call { changePhoto(avatarUrl = null) }

    override suspend fun refresh(): DomainResult<Unit> =
        conditions.call {
            if (session.signedInMemberId == null) {
                DomainResult.Failure(DomainError.Unauthorized)
            } else {
                DomainResult.Success(Unit)
            }
        }

    private fun requestIfAllowed(id: MemberId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val member = memberList.value.firstOrNull { it.id == id } ?: return DomainResult.Failure(DomainError.NotFound)
        if (!member.acceptsMentees) {
            return DomainResult.Failure(
                DomainError.Validation(field = "id", reason = "This member does not accept mentees"),
            )
        }
        if (id in mentorshipRequests.value) {
            return DomainResult.Failure(DomainError.Conflict(reason = "You have already asked this member"))
        }
        mentorshipRequests.update { it + id }
        return DomainResult.Success(Unit)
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
                location = update.location?.ifBlank { null } ?: current.location.takeIf { update.location == null },
                showInNetwork = update.showInNetwork ?: current.showInNetwork,
                openToCollaborate = update.openToCollaborate ?: current.openToCollaborate,
                acceptsMentees = update.acceptsMentees ?: current.acceptsMentees,
                tags =
                    current.tags
                        .withTag(Fixtures.mentorTag, update.acceptsMentees)
                        .withTag(Fixtures.collaborateTag, update.openToCollaborate),
            )
        return save(updated)
    }

    private fun changePhoto(avatarUrl: String?): DomainResult<Member> {
        val memberId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        return when (val current = findMember(memberList.value, memberId)) {
            is DomainResult.Success -> save(current.value.copy(avatarUrl = avatarUrl))
            is DomainResult.Failure -> current
        }
    }

    private fun save(updated: Member): DomainResult<Member> {
        memberList.update { list ->
            list.map {
                if (it.id == updated.id) {
                    updated
                } else {
                    it
                }
            }
        }
        return DomainResult.Success(updated)
    }

    private fun List<MemberTag>.withTag(
        tag: MemberTag,
        wanted: Boolean?,
    ): List<MemberTag> =
        when (wanted) {
            null -> this
            true -> filterNot { it.id == tag.id } + tag
            false -> filterNot { it.id == tag.id }
        }

    private fun Member.viewedAs(role: ViewerRole): Member = copy(isOrganiser = isOrganiser && role == ViewerRole.Organiser)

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
        const val SUGGESTION_LIMIT = 10
        const val OWN_PHOTO_URL = "https://example.invalid/storage/v1/object/public/avatars/me.jpg"
    }
}
