package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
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
 */
class FakeChapterRepository(
    private val session: FakeSession,
    chapters: List<Chapter> = Fixtures.chapters,
    homeChapterId: ChapterId? = Fixtures.me.homeChapter.id,
) : ChapterRepository {
    private val chapterList = MutableStateFlow(chapters)
    private val homeId = MutableStateFlow(homeChapterId)
    private val followedIds =
        MutableStateFlow(
            Fixtures.me.followedChapters.items
                .map { it.id }
                .toSet(),
        )

    override fun observeChapters(): Flow<List<Chapter>> = chapterList.map { list -> list.sortedBy { it.name } }

    override fun observeHomeChapter(): Flow<DomainResult<Chapter>> =
        combine(session.state, chapterList, homeId) { state, all, id ->
            when {
                state !is AuthState.SignedIn -> {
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
        }

    override suspend fun setHomeChapter(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        homeId.value = id
        return DomainResult.Success(Unit)
    }

    override suspend fun followChapter(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        followedIds.update { it + id }
        return DomainResult.Success(Unit)
    }

    override suspend fun unfollowChapter(id: ChapterId): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (chapterList.value.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        followedIds.update { it - id }
        return DomainResult.Success(Unit)
    }

    override suspend fun refresh(): DomainResult<Unit> = DomainResult.Success(Unit)
}
