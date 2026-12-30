package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdateDomain
import ke.kotlinke.android254.core.domain.events.models.SentUpdatesDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface EventUpdateRepository {
    fun observeUpdates(eventId: EventId): Flow<List<EventUpdateDomain>>

    suspend fun sentUpdates(eventId: EventId): DomainResult<SentUpdatesDomain>

    suspend fun send(
        eventId: EventId,
        text: String,
        requestKey: String,
    ): DomainResult<SentUpdateDomain>
}
