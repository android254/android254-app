package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeTopicRepositoryTest {
    @Test
    fun `observeTopics emits the catalogue sorted by name`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            assertEquals(
                Fixtures.topics.sortedBy { it.name },
                repository.observeTopics().first(),
            )
        }

    @Test
    fun `observeMyTopics emits the topics set by setMyTopics`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            val result = repository.setMyTopics(listOf(Fixtures.compose.id, Fixtures.kotlin.id))

            assertEquals(DomainResult.Success(Unit), result)
            assertEquals(listOf(Fixtures.compose, Fixtures.kotlin), repository.observeMyTopics().first())
        }

    @Test
    fun `observeMyTopics emits the signed-in member's starting topics`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            assertEquals(Fixtures.me.topics.items, repository.observeMyTopics().first())
        }

    @Test
    fun `observeMyTopics emits an empty list for a guest`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession(AuthDomain.Guest))

            assertEquals(emptyList(), repository.observeMyTopics().first())
        }

    @Test
    fun `setMyTopics fails with Validation on topicIds for an unknown topic and keeps the selection`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            val result = repository.setMyTopics(listOf(Fixtures.kotlin.id, TopicId("topic-unknown")))

            assertEquals(
                DomainResult.Failure(DomainError.Validation(field = "topicIds", reason = "An unknown topic was selected.")),
                result,
            )
            assertEquals(Fixtures.me.topics.items, repository.observeMyTopics().first())
        }

    @Test
    fun `setMyTopics creates a typed topic that only the member sees`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            repository.setMyTopics(emptyList(), listOf("Flutter", "jetpack compose"))

            val mine = repository.observeMyTopics().first()
            assertEquals(listOf("Flutter", Fixtures.compose.name), mine.map { it.name })
            assertEquals(Fixtures.topics.sortedBy { it.name }, repository.observeTopics().first())
        }

    @Test
    fun `setMyTopics fails with Unauthorized for a guest`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession(AuthDomain.Guest))

            val result = repository.setMyTopics(listOf(Fixtures.kotlin.id))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), result)
        }

    @Test
    fun `observeTrending emits the trending topics for a chapter, highest count first`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            assertEquals(Fixtures.trendingTopics, repository.observeTrending(Fixtures.nairobi.id).first())
        }

    @Test
    fun `observeTrending emits an empty list for a chapter with no trending topics`() =
        runTest {
            val repository = FakeTopicRepository(FakeSession())

            assertEquals(emptyList(), repository.observeTrending(ChapterId("chapter-kisumu")).first())
        }

    @Test
    fun `observeTopics emits no topics while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeTopicRepository(FakeSession(), conditions = conditions)

            assertEquals(emptyList(), repository.observeTopics().first())
        }

    @Test
    fun `setMyTopics fails with the write failure and leaves the selection unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeTopicRepository(FakeSession(), conditions = conditions)
            val before = repository.observeMyTopics().first()

            assertEquals(DomainResult.Failure(DomainError.Forbidden), repository.setMyTopics(emptyList()))
            assertEquals(before, repository.observeMyTopics().first())
        }

    @Test
    fun `setMyTopics fails with Network while offline and leaves the selection unchanged`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeTopicRepository(FakeSession(), conditions = conditions)
            val before = repository.observeMyTopics().first()

            assertEquals(DomainResult.Failure(DomainError.Network), repository.setMyTopics(emptyList()))
            assertEquals(before, repository.observeMyTopics().first())
        }
}
