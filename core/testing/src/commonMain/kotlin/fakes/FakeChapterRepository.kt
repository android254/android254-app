package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * An in-memory [ChapterRepository]. Public reads work for everyone; the home chapter and the follow actions need a
 * signed-in viewer, and a guest or signed-out viewer gets `Unauthorized`.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param chapters the chapters to start with. Defaults to [Fixtures.chapters].
 * @param homeChapterId the signed-in member's home chapter, or null for a member with none. Defaults to Nairobi.
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeChapterRepository(
    private val session: FakeSession,
    chapters: List<Chapter> = Fixtures.chapters,
    homeChapterId: ChapterId? = Fixtures.me.homeChapter?.id,
    private val conditions: FakeConditions = FakeConditions(),
) : ChapterRepository {
    private val chapterList = MutableStateFlow(chapters)
    private val homeId = MutableStateFlow(homeChapterId)
    private val followedIds =
        MutableStateFlow(
            Fixtures.me.followedChapters.items
                .map { it.id }
                .toSet(),
        )

    override fun observeChapters(): Flow<List<Chapter>> =
        conditions.read(
            whenFailed = { emptyList() },
            source = chapterList.map { list -> list.sortedBy { it.name } },
        )

    override fun observeHomeChapter(): Flow<DomainResult<Chapter>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, chapterList, homeId) { state, all, id ->
                    when {
                        state !is AuthDomain.SignedIn -> {
                            DomainResult.Failure(DomainError.Unauthorized)
                        }

                        id == null -> {
                            DomainResult.Failure(DomainError.NotFound)
                        }

                        else -> {
                            all
                                .firstOrNull { it.id == id }
                                ?.let { DomainResult.Success(it) }
                                ?: DomainResult.Failure(DomainError.NotFound)
                        }
                    }
                },
        )

    override suspend fun setHomeChapter(id: ChapterId): DomainResult<Unit> = conditions.call { setHomeIfAllowed(id) }

    override suspend fun followChapter(id: ChapterId): DomainResult<Unit> = conditions.call { followIfAllowed(id) }

    override suspend fun unfollowChapter(id: ChapterId): DomainResult<Unit> = conditions.call { unfollowIfAllowed(id) }

    override suspend fun refresh(): DomainResult<Unit> = conditions.call { DomainResult.Success(Unit) }

    private fun setHomeIfAllowed(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        homeId.value = id
        return DomainResult.Success(Unit)
    }

    private fun followIfAllowed(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        followedIds.update { it + id }
        return DomainResult.Success(Unit)
    }

    private fun unfollowIfAllowed(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        followedIds.update { it - id }
        return DomainResult.Success(Unit)
    }
}
