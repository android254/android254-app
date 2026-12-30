package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.events.toEntities
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.ChangeAgenda
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first

internal class AgendaRepositoryImpl(
    private val changeAgenda: ChangeAgenda,
    private val eventDao: EventDao,
    private val sessionDao: SessionDao,
) : AgendaRepository {
    override suspend fun agenda(eventId: EventId): DomainResult<List<Session>> = store(eventId, changeAgenda.all(eventId.value))

    override suspend fun add(
        eventId: EventId,
        form: SessionFormDomain,
        requestKey: String,
    ): DomainResult<List<Session>> = store(eventId, changeAgenda.add(eventId.value, form.toDto(), requestKey))

    override suspend fun update(
        eventId: EventId,
        sessionId: SessionId,
        form: SessionFormDomain,
    ): DomainResult<List<Session>> = store(eventId, changeAgenda.update(eventId.value, sessionId.value, form.toDto()))

    override suspend fun remove(
        eventId: EventId,
        sessionId: SessionId,
    ): DomainResult<List<Session>> = store(eventId, changeAgenda.remove(eventId.value, sessionId.value))

    override suspend fun place(
        eventId: EventId,
        sessionId: SessionId,
        place: SessionPlaceDomain,
    ): DomainResult<List<Session>> = store(eventId, changeAgenda.place(eventId.value, sessionId.value, place.toDto()))

    private suspend fun store(
        eventId: EventId,
        result: NetworkResult<List<SessionDto>>,
    ): DomainResult<List<Session>> {
        if (result is NetworkResult.Success && eventDao.observeEvent(eventId.value).first() != null) {
            sessionDao.upsertSessions(eventId.value, result.value.map { it.toEntities() })
        }
        return result.toDomainResult { sessions -> sessions.map { it.toDomain() } }
    }
}
