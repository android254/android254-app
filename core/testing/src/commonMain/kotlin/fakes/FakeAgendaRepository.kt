package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures

class FakeAgendaRepository(
    sessions: List<Session> = Fixtures.meetupSessions,
    private val conditions: FakeConditions = FakeConditions(),
) : AgendaRepository {
    private var saved = sessions
    private val addedByKey = mutableMapOf<String, SessionId>()

    fun sessionsOf(eventId: EventId): List<Session> = saved.filter { it.eventId == eventId }.sortedBy { it.startsAt }

    override suspend fun agenda(eventId: EventId): DomainResult<List<Session>> = conditions.call { DomainResult.Success(sessionsOf(eventId)) }

    override suspend fun add(
        eventId: EventId,
        form: SessionFormDomain,
        requestKey: String,
    ): DomainResult<List<Session>> =
        conditions.call {
            when {
                requestKey in addedByKey -> {
                    DomainResult.Success(sessionsOf(eventId))
                }

                form.clashes(eventId, except = null) -> {
                    OVERLAP
                }

                else -> {
                    val id = SessionId("session-added-${addedByKey.size + 1}")
                    addedByKey[requestKey] = id
                    saved = saved + form.toSession(id, eventId)
                    DomainResult.Success(sessionsOf(eventId))
                }
            }
        }

    override suspend fun update(
        eventId: EventId,
        sessionId: SessionId,
        form: SessionFormDomain,
    ): DomainResult<List<Session>> =
        changing(eventId, sessionId) {
            if (form.clashes(eventId, except = sessionId)) {
                OVERLAP
            } else {
                saved = saved.map { session -> session.takeIf { it.id != sessionId } ?: form.toSession(sessionId, eventId) }
                DomainResult.Success(sessionsOf(eventId))
            }
        }

    override suspend fun remove(
        eventId: EventId,
        sessionId: SessionId,
    ): DomainResult<List<Session>> =
        changing(eventId, sessionId) {
            saved = saved.filter { it.id != sessionId }
            DomainResult.Success(sessionsOf(eventId))
        }

    override suspend fun place(
        eventId: EventId,
        sessionId: SessionId,
        place: SessionPlaceDomain,
    ): DomainResult<List<Session>> =
        changing(eventId, sessionId) {
            val pair = sessionsOf(eventId).filter { it.id == sessionId || it.id == place.other }
            val alreadyThere = (pair.first().id == sessionId) == (place is SessionPlaceDomain.Before)
            if (pair.size == 2 && !alreadyThere) {
                swap(pair.first(), pair.last())
            }
            DomainResult.Success(sessionsOf(eventId))
        }

    private fun swap(
        earlier: Session,
        later: Session,
    ) {
        val gap = later.startsAt - earlier.endsAt
        val laterEnds = earlier.startsAt + (later.endsAt - later.startsAt)
        val moved =
            listOf(
                later.copy(startsAt = earlier.startsAt, endsAt = laterEnds),
                earlier.copy(startsAt = laterEnds + gap, endsAt = later.endsAt),
            ).associateBy { it.id }
        saved = saved.map { moved[it.id] ?: it }
    }

    private suspend fun changing(
        eventId: EventId,
        sessionId: SessionId,
        change: () -> DomainResult<List<Session>>,
    ): DomainResult<List<Session>> =
        conditions.call {
            when {
                sessionsOf(eventId).any { it.id == sessionId } -> change()
                else -> DomainResult.Failure(DomainError.NotFound)
            }
        }

    private fun SessionFormDomain.clashes(
        eventId: EventId,
        except: SessionId?,
    ): Boolean = sessionsOf(eventId).any { it.id != except && it.startsAt < endsAt && it.endsAt > startsAt }

    private fun SessionFormDomain.toSession(
        id: SessionId,
        eventId: EventId,
    ): Session =
        Session(
            id = id,
            eventId = eventId,
            title = title,
            description = description,
            format = format,
            startsAt = startsAt,
            endsAt = endsAt,
            speakers = speakers.mapNotNull { it.toSpeaker() },
            room = room,
            poll = null,
        )

    private fun SessionSpeakerDomain.toSpeaker(): Speaker? =
        when (this) {
            is SessionSpeakerDomain.Listed -> saved.flatMap { it.speakers }.firstOrNull { it.id == id }
            is SessionSpeakerDomain.FromMember -> Fixtures.members.firstOrNull { it.id == id }?.let { speaker(it.displayName).copy(memberId = id) }
            is SessionSpeakerDomain.Named -> speaker(name)
        }

    private fun speaker(name: String): Speaker = Speaker(id = SpeakerId("speaker-$name"), name = name, headline = null, company = null, avatarUrl = null, bio = null, memberId = null)

    private companion object {
        val OVERLAP = DomainResult.Failure(DomainError.Validation(field = "overlap", reason = "Another session is on then"))
    }
}
