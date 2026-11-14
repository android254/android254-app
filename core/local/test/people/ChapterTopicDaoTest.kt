package ke.kotlinke.android254.core.local.people

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ChapterTopicDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.chapterTopicDao()

    private val nairobi = ChapterEntity("chapter-nbo", "Nairobi", "Nairobi", "City", 120)
    private val mombasa = ChapterEntity("chapter-mba", "Mombasa", "Mombasa", "City", 40)
    private val kisumu = ChapterEntity("chapter-ksm", "Kisumu", null, "Online", 15)

    private val kotlinTopic = TopicEntity("topic-kotlin", "Kotlin")
    private val composeTopic = TopicEntity("topic-compose", "Compose")
    private val androidTopic = TopicEntity("topic-android", "Android")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun chaptersComeBackAlphabeticalByName() =
        runTest {
            dao.replaceChapters(listOf(nairobi, kisumu, mombasa))

            assertEquals(listOf(kisumu, mombasa, nairobi), dao.observeChapters().first())
        }

    @Test
    fun replaceChaptersDropsRowsMissingFromNewList() =
        runTest {
            dao.replaceChapters(listOf(nairobi, mombasa, kisumu))

            dao.replaceChapters(listOf(nairobi))

            assertEquals(listOf(nairobi), dao.observeChapters().first())
            assertEquals(emptyList(), dao.chaptersByIds(listOf(mombasa.id, kisumu.id)))
        }

    @Test
    fun topicsComeBackAlphabeticalAndReplaceDropsMissingRows() =
        runTest {
            dao.replaceTopics(listOf(kotlinTopic, composeTopic, androidTopic))

            dao.replaceTopics(listOf(kotlinTopic, androidTopic))

            assertEquals(listOf(androidTopic, kotlinTopic), dao.observeTopics().first())
            assertEquals(listOf(kotlinTopic), dao.topicsByIds(listOf(kotlinTopic.id)))
        }

    @Test
    fun trendingComesBackByPositionWithTopicJoined() =
        runTest {
            dao.replaceTopics(listOf(kotlinTopic, composeTopic, androidTopic))
            dao.replaceTrending(
                nairobi.id,
                listOf(
                    TrendingTopicEntity(nairobi.id, androidTopic.id, count = 3, position = 2),
                    TrendingTopicEntity(nairobi.id, kotlinTopic.id, count = 9, position = 0),
                    TrendingTopicEntity(nairobi.id, composeTopic.id, count = 5, position = 1),
                ),
            )

            val trending = dao.observeTrending(nairobi.id).first()

            assertEquals(
                listOf(kotlinTopic, composeTopic, androidTopic),
                trending.map { it.topic },
            )
            assertEquals(listOf(0, 1, 2), trending.map { it.trending.position })
            assertEquals(listOf(9, 5, 3), trending.map { it.trending.count })
        }

    @Test
    fun replaceTrendingLeavesOtherChaptersAlone() =
        runTest {
            dao.replaceTopics(listOf(kotlinTopic, composeTopic))
            dao.replaceTrending(
                mombasa.id,
                listOf(TrendingTopicEntity(mombasa.id, composeTopic.id, count = 2, position = 0)),
            )

            dao.replaceTrending(
                nairobi.id,
                listOf(TrendingTopicEntity(nairobi.id, kotlinTopic.id, count = 4, position = 0)),
            )

            assertEquals(listOf(composeTopic), dao.observeTrending(mombasa.id).first().map { it.topic })
            assertEquals(listOf(kotlinTopic), dao.observeTrending(nairobi.id).first().map { it.topic })
        }

    @Test
    fun upsertTopicsAddsAndUpdatesRowsWithoutDroppingOthers() =
        runTest {
            dao.replaceTopics(listOf(kotlinTopic, composeTopic))
            val renamedCompose = composeTopic.copy(name = "Jetpack Compose")

            dao.upsertTopics(listOf(androidTopic, renamedCompose))

            assertEquals(
                listOf(androidTopic, renamedCompose, kotlinTopic),
                dao.observeTopics().first(),
            )
        }

    @Test
    fun replaceMyTopicsThenObserveMyTopicsReturnsThoseTopics() =
        runTest {
            dao.replaceTopics(listOf(kotlinTopic, composeTopic, androidTopic))

            dao.replaceMyTopics(listOf(composeTopic.id, kotlinTopic.id))

            assertEquals(listOf(composeTopic, kotlinTopic), dao.observeMyTopics().first())
        }

    @Test
    fun clearMineEmptiesMyTopicsOnly() =
        runTest {
            dao.replaceChapters(listOf(nairobi))
            dao.replaceTopics(listOf(kotlinTopic, composeTopic))
            dao.replaceMyTopics(listOf(kotlinTopic.id, composeTopic.id))

            dao.clearMine()

            assertEquals(emptyList(), dao.observeMyTopics().first())
            assertEquals(listOf(composeTopic, kotlinTopic), dao.observeTopics().first())
            assertEquals(listOf(nairobi), dao.observeChapters().first())
        }
}
