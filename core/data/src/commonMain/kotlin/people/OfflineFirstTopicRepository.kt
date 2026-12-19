package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.read.cacheThenFetchList
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.TopicsApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The offline-first [TopicRepository]. Reads come from the cache first, then from [TopicsApi], and fresh replies are
 * stored in the cache that the observe functions read.
 *
 * [setMyTopics] is a Persistent write. The member it returns is stored as the viewer, and the viewer's topics are
 * replaced with the returned IDs, in one transaction, so [observeMyTopics] shows the change.
 */
class OfflineFirstTopicRepository(
    private val topicsApi: TopicsApi,
    private val chapterTopicDao: ChapterTopicDao,
    private val memberDao: MemberDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : TopicRepository {
    override fun observeTopics(): Flow<List<Topic>> =
        cacheThenFetchList(
            cached = chapterTopicDao.observeTopics().map { rows -> rows.map { it.toDomain() } },
            fetch = { topicsApi.getTopics() },
            store = { page -> chapterTopicDao.replaceTopics(page.items.map { it.toEntity() }) },
        )

    override fun observeMyTopics(): Flow<List<Topic>> =
        cacheThenFetchList(
            cached = chapterTopicDao.observeMyTopics().map { rows -> rows.map { it.toDomain() } },
            fetch = { topicsApi.getMyTopics() },
            store = { page ->
                transactionRunner.inTransaction {
                    chapterTopicDao.upsertTopics(page.items.map { it.toEntity() })
                    chapterTopicDao.replaceMyTopics(page.items.map { it.id })
                }
            },
        )

    override fun observeTrending(chapterId: ChapterId): Flow<List<TrendingTopic>> =
        cacheThenFetchList(
            // A row whose topic isn't cached yet is skipped. The store lambda caches each reply's topics first, so this only happens before the first reply lands.
            cached =
                chapterTopicDao.observeTrending(chapterId.value).map { rows ->
                    rows.mapNotNull { it.toDomain() }
                },
            fetch = { topicsApi.getTrendingTopics(chapterId.value) },
            store = { page ->
                transactionRunner.inTransaction {
                    chapterTopicDao.upsertTopics(page.items.map { it.topic.toEntity() })
                    chapterTopicDao.replaceTrending(
                        chapterId = chapterId.value,
                        rows = page.items.mapIndexed { position, dto -> dto.toEntity(chapterId.value, position) },
                    )
                }
            },
        )

    override suspend fun setMyTopics(
        ids: List<TopicId>,
        newTopics: List<String>,
    ): DomainResult<Unit> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = { topicsApi.setMyTopics(ids.map { it.value }, newTopics) },
            onSynced = { dto -> storeViewerAndTopics(dto) },
            onNeedsAttention = {},
        ).toDomainResult().map { }

    /** Stores [dto] as the viewer and replaces the viewer's topics with its topic IDs, in one transaction. */
    private suspend fun storeViewerAndTopics(dto: MemberDto) {
        transactionRunner.inTransaction {
            upsertViewer(memberDao, chapterTopicDao, dto)
            chapterTopicDao.replaceMyTopics(dto.topicIds)
        }
    }
}
