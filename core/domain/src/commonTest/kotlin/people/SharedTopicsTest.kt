package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TopicId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedTopicsTest {
    private val compose = Topic(TopicId("compose"), "Compose")
    private val kmp = Topic(TopicId("kmp"), "KMP")
    private val ai = Topic(TopicId("ai"), "AI")

    @Test
    fun `shared topics keep the member's order`() {
        val result = sharedTopics(member(listOf(compose, kmp, ai)), myTopics = listOf(ai, compose))

        assertEquals(listOf(compose, ai), result)
    }

    @Test
    fun `no shared topics gives an empty list`() {
        assertEquals(emptyList(), sharedTopics(member(listOf(compose)), myTopics = listOf(kmp)))
    }

    @Test
    fun `empty my topics gives an empty list`() {
        assertEquals(emptyList(), sharedTopics(member(listOf(compose, kmp)), myTopics = emptyList()))
    }

    private fun member(topics: List<Topic>) =
        Member(
            id = MemberId("member-test"),
            displayName = "Test",
            githubHandle = "test",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapter = null,
            followedChapters = CappedList(items = emptyList(), totalCount = 0),
            topics = CappedList(items = topics, totalCount = topics.size),
            links = emptyList(),
            tags = emptyList(),
            acceptsMentees = false,
            openToWork = false,
            joinedOn = LocalDate(2026, 1, 1),
            isOrganiser = false,
        )
}
