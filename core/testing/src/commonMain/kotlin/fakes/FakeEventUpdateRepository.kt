package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdatesDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class FakeEventUpdateRepository(
    updates: Map<EventId, List<EventUpdateDomain>> = emptyMap(),
    private val audienceCount: Int = 42,
    private val conditions: FakeConditions = FakeConditions(),
    private val clock: Clock = Clock.System,
) : EventUpdateRepository {
    private val updatesState = MutableStateFlow(updates)
    private val sentByKey = mutableMapOf<String, EventUpdateDomain>()

    override fun observeUpdates(eventId: EventId): Flow<List<EventUpdateDomain>> = updatesState.map { it[eventId].orEmpty() }

    override suspend fun sentUpdates(eventId: EventId): DomainResult<SentUpdatesDomain> = conditions.call { DomainResult.Success(SentUpdatesDomain(updatesState.value[eventId].orEmpty(), audienceCount)) }

    override suspend fun send(
        eventId: EventId,
        text: String,
        requestKey: String,
    ): DomainResult<SentUpdateDomain> =
        conditions.call {
            val update =
                sentByKey.getOrPut(requestKey) {
                    EventUpdateDomain("update-${sentByKey.size + 1}", text, clock.now()).also { sent ->
                        updatesState.value += eventId to listOf(sent) + updatesState.value[eventId].orEmpty()
                    }
                }
            DomainResult.Success(SentUpdateDomain(update, audienceCount))
        }
}
