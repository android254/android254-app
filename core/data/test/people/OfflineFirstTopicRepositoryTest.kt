package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeTopicsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.TopicDto
import ke.kotlinke.android254.core.network.people.TrendingTopicDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OfflineFirstTopicRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val chapterTopicDao = database.chapterTopicDao()
    private val memberDao = database.memberDao()
    private val topicsApi = FakeTopicsApi()
    private val repository =
        OfflineFirstTopicRepository(
            topicsApi = topicsApi,
            chapterTopicDao = chapterTopicDao,
            memberDao = memberDao,
            transactionRunner = DirectTransactionRunner,
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeTopicsEmitsTopicsInNameOrder() =
        runTest {
            topicsApi.getTopicsReplies.enqueue(
                NetworkResult.Success(ItemsDto(listOf(topicDto(id = "top_compose", name = "Compose"), topicDto(id = "top_android", name = "Android")))),
            )

            val first = repository.observeTopics().first { it.isNotEmpty() }

            assertEquals(listOf(domainTopic("top_android", "Android"), domainTopic("top_compose", "Compose")), first)
        }

    @Test
    fun guestObserveMyTopicsEmitsAnEmptyListAndNeverFails() =
        runTest {
            topicsApi.getMyTopicsReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val first = repository.observeMyTopics().first()

            assertEquals(emptyList(), first)
        }

    @Test
    fun observeTrendingKeepsTheServersOrderByCount() =
        runTest {
            chapterTopicDao.replaceTopics(listOf(topicEntity("top_kotlin", "Kotlin"), topicEntity("top_compose", "Compose")))
            topicsApi.getTrendingReplies.enqueue(
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            trendingDto(topicId = "top_kotlin", name = "Kotlin", count = 9),
                            trendingDto(topicId = "top_compose", name = "Compose", count = 5),
                        ),
                    ),
                ),
            )

            // The cache writes topics and trending rows in separate commits, so an empty list can arrive between them.
            val trending = repository.observeTrending(ChapterId("chp_nairobi")).first { it.isNotEmpty() }

            assertEquals(
                listOf(TrendingTopic(domainTopic("top_kotlin", "Kotlin"), 9), TrendingTopic(domainTopic("top_compose", "Compose"), 5)),
                trending,
            )
        }

    @Test
    fun observeTrendingOnAFreshInstallEmitsBothTopicsInServerOrder() =
        runTest {
            topicsApi.getTrendingReplies.enqueue(
                NetworkResult.Success(
                    ItemsDto(
                        listOf(
                            trendingDto(topicId = "top_compose", name = "Compose", count = 9),
                            trendingDto(topicId = "top_kotlin", name = "Kotlin", count = 5),
                        ),
                    ),
                ),
            )

            val trending = repository.observeTrending(ChapterId("chp_nairobi")).first { it.isNotEmpty() }

            assertEquals(
                listOf(TrendingTopic(domainTopic("top_compose", "Compose"), 9), TrendingTopic(domainTopic("top_kotlin", "Kotlin"), 5)),
                trending,
            )
        }

    @Test
    fun observeMyTopicsOnAFreshInstallEmitsTheRepliedTopics() =
        runTest {
            topicsApi.getMyTopicsReplies.enqueue(
                NetworkResult.Success(ItemsDto(listOf(topicDto(id = "top_kotlin", name = "Kotlin"), topicDto(id = "top_compose", name = "Compose")))),
            )

            val mine = repository.observeMyTopics().first { it.isNotEmpty() }

            assertEquals(listOf(domainTopic("top_compose", "Compose"), domainTopic("top_kotlin", "Kotlin")), mine)
        }

    @Test
    fun unknownChapterTrendingEmitsAnEmptyList() =
        runTest {
            topicsApi.getTrendingReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val first = repository.observeTrending(ChapterId("chp_missing")).first()

            assertEquals(emptyList(), first)
        }

    @Test
    fun setMyTopicsSuccessMakesObserveMyTopicsEmitTheNewSet() =
        runTest {
            chapterTopicDao.replaceTopics(listOf(topicEntity("top_kotlin", "Kotlin"), topicEntity("top_compose", "Compose")))
            topicsApi.getMyTopicsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            topicsApi.setMyTopicsReplies.enqueue(NetworkResult.Success(memberDto(topicIds = listOf("top_kotlin"))))

            val saved = repository.setMyTopics(listOf(TopicId("top_kotlin")))
            val mine = repository.observeMyTopics().first()

            assertEquals(DomainResult.Success(Unit), saved)
            assertEquals(listOf(domainTopic("top_kotlin", "Kotlin")), mine)
        }

    @Test
    fun aCreatedTopicIsFollowedButStaysOutOfThePublicList() =
        runTest {
            val created = TopicDto(id = "top_flutter", name = "Flutter", isCustom = true)
            topicsApi.getMyTopicsReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            topicsApi.getTopicsReplies.enqueue(NetworkResult.Success(ItemsDto(listOf(topicDto("top_kotlin", "Kotlin")))))
            topicsApi.setMyTopicsReplies.enqueue(
                NetworkResult.Success(memberDto(topicIds = listOf("top_flutter")).copy(customTopics = listOf(created))),
            )

            repository.setMyTopics(emptyList(), listOf("Flutter"))
            val everyone = repository.observeTopics().first { it.isNotEmpty() }
            val mine = repository.observeMyTopics().first()

            assertEquals(listOf(domainTopic("top_kotlin", "Kotlin")), everyone)
            assertEquals(listOf(domainTopic("top_flutter", "Flutter").copy(isCustom = true)), mine)
        }

    @Test
    fun setMyTopicsWithAnUnknownTopicReturnsTheValidationFailure() =
        runTest {
            topicsApi.setMyTopicsReplies.enqueue(
                NetworkResult.Failure(NetworkError.Validation(field = "topicIds", message = "Unknown topic")),
            )

            val saved = repository.setMyTopics(listOf(TopicId("top_missing")))

            assertEquals(DomainResult.Failure(DomainError.Validation(field = "topicIds", reason = "Unknown topic")), saved)
        }

    private fun topicEntity(
        id: String,
        name: String,
    ): TopicEntity = TopicEntity(id = id, name = name)

    private fun topicDto(
        id: String,
        name: String,
    ): TopicDto = TopicDto(id = id, name = name)

    private fun trendingDto(
        topicId: String,
        name: String,
        count: Int,
    ): TrendingTopicDto = TrendingTopicDto(topic = topicDto(id = topicId, name = name), count = count)

    private fun domainTopic(
        id: String,
        name: String,
    ): Topic = Topic(id = TopicId(id), name = name)

    private fun memberDto(topicIds: List<String>): MemberDto =
        MemberDto(
            id = "mem_01",
            displayName = "Ada Lovelace",
            githubHandle = "ada",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = topicIds,
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 3, 1),
        )
}
