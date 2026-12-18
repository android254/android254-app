package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import ke.kotlinke.android254.core.domain.people.sameTopicName
import ke.kotlinke.android254.core.domain.people.topicName
import ke.kotlinke.android254.core.domain.repository.TopicRepository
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * An in-memory [TopicRepository]. The catalogue and trending topics are public; the viewer's own topics need a
 * signed-in viewer, so a guest sees an empty list and cannot save a selection.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param topics the topic catalogue to start with. Defaults to [Fixtures.topics].
 * @param myTopicIds the signed-in member's selected topics. Defaults to the topics on [Fixtures.me].
 * @param trending the trending topics for [trendingChapterId]. Defaults to [Fixtures.trendingTopics].
 * @param trendingChapterId the chapter that [trending] belongs to. Every other chapter has no trending topics.
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeTopicRepository(
    private val session: FakeSession,
    topics: List<Topic> = Fixtures.topics,
    myTopicIds: List<TopicId> =
        Fixtures.me.topics.items
            .map { it.id },
    private val trending: List<TrendingTopic> = Fixtures.trendingTopics,
    private val trendingChapterId: ChapterId = Fixtures.nairobi.id,
    private val conditions: FakeConditions = FakeConditions(),
) : TopicRepository {
    private val topicList = MutableStateFlow(topics)
    private val mySelection = MutableStateFlow(myTopicIds)

    override fun observeTopics(): Flow<List<Topic>> =
        conditions.read(
            whenFailed = { emptyList() },
            source = topicList.map { list -> list.filterNot { it.isCustom }.sortedBy { it.name } },
        )

    override fun observeMyTopics(): Flow<List<Topic>> =
        conditions.read(
            whenFailed = { emptyList() },
            source =
                combine(session.state, mySelection, topicList) { state, ids, all ->
                    if (state !is AuthDomain.SignedIn) {
                        emptyList()
                    } else {
                        ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
                    }
                },
        )

    override fun observeTrending(chapterId: ChapterId): Flow<List<TrendingTopic>> =
        conditions.read(
            whenFailed = { emptyList() },
            source =
                flowOf(
                    if (chapterId == trendingChapterId) {
                        trending.sortedByDescending { it.count }
                    } else {
                        emptyList()
                    },
                ),
        )

    override suspend fun setMyTopics(
        ids: List<TopicId>,
        newTopics: List<String>,
    ): DomainResult<Unit> = conditions.call { setMyTopicsIfAllowed(ids, newTopics) }

    private fun setMyTopicsIfAllowed(
        ids: List<TopicId>,
        newTopics: List<String>,
    ): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val known = topicList.value.map { it.id }.toSet()
        if (ids.any { it !in known }) {
            return DomainResult.Failure(DomainError.Validation(field = "topicIds", reason = "An unknown topic was selected."))
        }
        val names =
            newTopics.map { text ->
                when (val name = topicName(text)) {
                    is DomainResult.Success -> name.value
                    is DomainResult.Failure -> return DomainResult.Failure(name.error)
                }
            }
        val selection = ids + names.map { findOrCreate(it).id }
        mySelection.value = selection.distinct()
        topicList.update { all -> all.filter { !it.isCustom || it.id in selection } }
        return DomainResult.Success(Unit)
    }

    private fun findOrCreate(name: String): Topic =
        topicList.value.firstOrNull { sameTopicName(it.name, name) }
            ?: Topic(id = TopicId("topic-custom-${name.lowercase()}"), name = name, isCustom = true)
                .also { created -> topicList.update { it + created } }
}
