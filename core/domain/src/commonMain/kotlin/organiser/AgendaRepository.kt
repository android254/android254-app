package ke.kotlinke.android254.core.domain.organiser

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.result.DomainResult

interface AgendaRepository {
    suspend fun agenda(eventId: EventId): DomainResult<List<Session>>

    suspend fun add(
        eventId: EventId,
        form: SessionFormDomain,
        requestKey: String,
    ): DomainResult<List<Session>>

    suspend fun update(
        eventId: EventId,
        sessionId: SessionId,
        form: SessionFormDomain,
    ): DomainResult<List<Session>>

    suspend fun remove(
        eventId: EventId,
        sessionId: SessionId,
    ): DomainResult<List<Session>>

    suspend fun place(
        eventId: EventId,
        sessionId: SessionId,
        place: SessionPlaceDomain,
    ): DomainResult<List<Session>>

    suspend fun addBreak(
        eventId: EventId,
        form: BreakFormDomain,
        after: SessionId?,
        requestKey: String,
    ): DomainResult<List<Session>>

    suspend fun updateBreak(
        eventId: EventId,
        breakId: SessionId,
        form: BreakFormDomain,
    ): DomainResult<List<Session>>

    suspend fun removeBreak(
        eventId: EventId,
        breakId: SessionId,
    ): DomainResult<List<Session>>

    suspend fun start(
        eventId: EventId,
        sessionId: SessionId,
    ): DomainResult<List<Session>>

    suspend fun followPlannedTimes(eventId: EventId): DomainResult<List<Session>>
}
