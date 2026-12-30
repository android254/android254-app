package ke.kotlinke.android254.core.domain.organiser

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.models.AgendaTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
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
        moveTimes: Boolean,
    ): DomainResult<List<Session>>

    suspend fun previewStart(
        eventId: EventId,
        sessionId: SessionId,
        moveTimes: Boolean,
    ): DomainResult<AgendaTimesDomain>

    suspend fun changeTimes(
        eventId: EventId,
        sessionId: SessionId,
        form: TimesFormDomain,
    ): DomainResult<List<Session>>

    suspend fun previewTimes(
        eventId: EventId,
        sessionId: SessionId,
        form: TimesFormDomain,
    ): DomainResult<AgendaTimesDomain>

    suspend fun answerTimeAlert(
        eventId: EventId,
        alertId: String,
        addMinutes: Int?,
    ): DomainResult<List<Session>>

    suspend fun followPlannedTimes(eventId: EventId): DomainResult<List<Session>>
}
