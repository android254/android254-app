package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PeopleFixturesTest {
    @Test
    fun `chapter, topic and member IDs are unique`() {
        assertEquals(
            Fixtures.chapters.size,
            Fixtures.chapters
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            Fixtures.topics.size,
            Fixtures.topics
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            Fixtures.members.size,
            Fixtures.members
                .map { it.id }
                .toSet()
                .size,
        )
    }

    @Test
    fun `the online chapter has no city`() {
        val online = Fixtures.chapters.single { it.kind == ChapterKind.Online }

        assertNull(online.city)
    }

    @Test
    fun `the signed-in member's home chapter is Nairobi`() {
        assertEquals(Fixtures.nairobi, Fixtures.me.homeChapter)
    }

    @Test
    fun `every chapter and topic a member refers to is in the fixture lists`() {
        val chapterIds = Fixtures.chapters.map { it.id }.toSet()
        val topicIds = Fixtures.topics.map { it.id }.toSet()

        Fixtures.members.forEach { member ->
            member.homeChapter?.let { assertTrue(it.id in chapterIds, "${member.id} home chapter") }
            member.followedChapters.items.forEach { assertTrue(it.id in chapterIds, "${member.id} followed chapter") }
            member.topics.items.forEach { assertTrue(it.id in topicIds, "${member.id} topic") }
        }
        Fixtures.trendingTopics.forEach { assertTrue(it.topic.id in topicIds, "trending topic") }
    }

    @Test
    fun `every onboarding category has at least one topic`() {
        val categories = Fixtures.topics.map { it.category }.toSet()

        assertTrue(
            categories.containsAll(listOf(TopicCategoryDomain.Stack, TopicCategoryDomain.Architecture, TopicCategoryDomain.Emerging)),
        )
    }

    @Test
    fun `the Kampala chapter is listed`() {
        assertTrue(Fixtures.kampala in Fixtures.chapters)
    }

    @Test
    fun `the fixtures meet the minimum counts`() {
        assertTrue(Fixtures.chapters.size >= 4)
        assertTrue(Fixtures.topics.size >= 8)
        assertTrue(Fixtures.members.size >= 5)
        assertEquals(Fixtures.me, Fixtures.members.first())
    }
}
