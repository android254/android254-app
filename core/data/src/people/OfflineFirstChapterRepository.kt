package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.read.cacheThenFetchList
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.people.ChaptersApi
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * The offline-first [ChapterRepository]. Reads come from the cache first, then from [ChaptersApi] or [MembersApi], and
 * fresh replies are stored in the cache that the observe functions read.
 *
 * The home chapter is read from the viewer's row. It is looked up through the cached chapter list. When the viewer names a
 * home chapter that isn't cached yet, the chapter list is fetched to fill the gap, and the chapter appears once it lands. Writes that return the viewer's profile store it as the viewer, so the new
 * home chapter and followed chapters show up in [observeHomeChapter] straight away.
 */
class OfflineFirstChapterRepository(
    private val chaptersApi: ChaptersApi,
    private val membersApi: MembersApi,
    private val chapterTopicDao: ChapterTopicDao,
    private val memberDao: MemberDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : ChapterRepository {
    override fun observeChapters(): Flow<List<Chapter>> =
        cacheThenFetchList(
            cached = chapterTopicDao.observeChapters().map { rows -> rows.map { it.toDomain() } },
            fetch = { chaptersApi.getChapters() },
            store = { page -> chapterTopicDao.replaceChapters(page.items.map { it.toEntity() }) },
        )

    override fun observeHomeChapter(): Flow<DomainResult<Chapter>> {
        // Re-reads the viewer whenever the chapter list changes, so a home chapter cached after the viewer shows up.
        val viewer = combine(memberDao.observeViewer(), chapterTopicDao.observeChapters()) { row, _ -> row }
        val lookups =
            viewer
                .map { row -> row?.let { lookupHomeChapter(it.member.homeChapterId) } }
                .distinctUntilChanged()
                // The viewer names a home chapter that isn't cached yet: fill the chapter list, then wait for it to land.
                .onEach { lookup ->
                    if (lookup?.isPending == true) {
                        refresh()
                    }
                }.map { lookup -> lookup?.takeUnless { it.isPending } }
        return cacheThenFetch(
            cached = lookups,
            fetch = { membersApi.getMe() },
            store = { storeViewer(it) },
        ).map { result -> homeChapterResult(result) }
    }

    override suspend fun setHomeChapter(id: ChapterId): DomainResult<Unit> = persistViewer { chaptersApi.setHomeChapter(id.value) }

    override suspend fun followChapter(id: ChapterId): DomainResult<Unit> = persistViewer { chaptersApi.followChapter(id.value) }

    override suspend fun unfollowChapter(id: ChapterId): DomainResult<Unit> = persistViewer { chaptersApi.unfollowChapter(id.value) }

    override suspend fun refresh(): DomainResult<Unit> =
        chaptersApi.getChapters().toDomainResult { page ->
            chapterTopicDao.replaceChapters(page.items.map { it.toEntity() })
        }

    /** A Persistent write of a viewer-changing call: the returned member is stored as the viewer, then the call succeeds. */
    private suspend fun persistViewer(push: suspend () -> NetworkResult<MemberDto>): DomainResult<Unit> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = push,
            onSynced = { storeViewer(it) },
            onNeedsAttention = {},
        ).toDomainResult().map { }

    /** Stores [dto] as the signed-in member, in one transaction with the viewer row. */
    private suspend fun storeViewer(dto: MemberDto) {
        transactionRunner.inTransaction {
            val graph = dto.toEntities()
            memberDao.upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
            memberDao.setViewer(dto.id)
        }
    }

    /** Reads the viewer's home chapter ID and its cached chapter. The ID is null when the viewer has no home chapter. */
    private suspend fun lookupHomeChapter(homeChapterId: String?): HomeChapterLookup {
        if (homeChapterId == null) {
            return HomeChapterLookup(homeChapterId = null, chapter = null)
        }
        val chapter = chapterTopicDao.chaptersByIds(listOf(homeChapterId)).firstOrNull()?.toDomain()
        return HomeChapterLookup(homeChapterId = homeChapterId, chapter = chapter)
    }

    /**
     * Turns the viewer's lookup into the home chapter. `NotFound` only when the viewer has no home chapter ID. A lookup
     * that is still pending never reaches here, because it is held back until the chapter is cached. Failures pass through.
     */
    private fun homeChapterResult(result: DomainResult<HomeChapterLookup>): DomainResult<Chapter> =
        when (result) {
            is DomainResult.Success -> {
                val chapter = result.value.chapter ?: return DomainResult.Failure(DomainError.NotFound)
                DomainResult.Success(chapter)
            }

            is DomainResult.Failure -> {
                result
            }
        }

    /**
     * What the cache knows about the viewer's home chapter. [chapter] is null when [homeChapterId] is null (no home
     * chapter) or when the ID is set but its chapter isn't cached yet, which [isPending] tells apart.
     */
    private data class HomeChapterLookup(
        val homeChapterId: String?,
        val chapter: Chapter?,
    ) {
        val isPending: Boolean get() = homeChapterId != null && chapter == null
    }
}
