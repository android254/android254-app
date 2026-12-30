package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.models.AgendaTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FakeAgendaRepository(
    sessions: List<Session> = Fixtures.meetupSessions,
    private val conditions: FakeConditions = FakeConditions(),
    private val clock: Clock = Clock.System,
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

    override suspend fun addBreak(
        eventId: EventId,
        form: BreakFormDomain,
        after: SessionId?,
        requestKey: String,
    ): DomainResult<List<Session>> =
        conditions.call {
            val sessions = sessionsOf(eventId)
            val previous = sessions.firstOrNull { it.id == after }
            val next = sessions.getOrNull(sessions.indexOf(previous) + 1)
            val startsAt = previous?.endsAt ?: next?.startsAt
            when {
                requestKey in addedByKey -> {
                    DomainResult.Success(sessions)
                }

                startsAt == null || (after != null && previous == null) -> {
                    DomainResult.Failure(DomainError.NotFound)
                }

                else -> {
                    val id = SessionId("session-added-${addedByKey.size + 1}")
                    addedByKey[requestKey] = id
                    val added = breakSession(id, eventId, form.title, startsAt, startsAt + form.minutes.minutes)
                    if (next != null) {
                        moveFrom(eventId, next.startsAt, (added.endsAt - next.startsAt).coerceAtLeast(Duration.ZERO))
                    }
                    saved = saved + added
                    DomainResult.Success(sessionsOf(eventId))
                }
            }
        }

    override suspend fun updateBreak(
        eventId: EventId,
        breakId: SessionId,
        form: BreakFormDomain,
    ): DomainResult<List<Session>> =
        changing(eventId, breakId) {
            val current = sessionsOf(eventId).first { it.id == breakId }
            val changed = current.copy(title = form.title, endsAt = current.startsAt + form.minutes.minutes)
            moveFrom(eventId, current.endsAt, changed.endsAt - current.endsAt)
            saved = saved.map { session -> session.takeIf { it.id != breakId } ?: changed }
            DomainResult.Success(sessionsOf(eventId))
        }

    override suspend fun removeBreak(
        eventId: EventId,
        breakId: SessionId,
    ): DomainResult<List<Session>> =
        changing(eventId, breakId) {
            val current = sessionsOf(eventId).first { it.id == breakId }
            saved = saved - current
            moveFrom(eventId, current.endsAt, current.startsAt - current.endsAt)
            DomainResult.Success(sessionsOf(eventId))
        }

    override suspend fun start(
        eventId: EventId,
        sessionId: SessionId,
        moveTimes: Boolean,
    ): DomainResult<List<Session>> =
        changing(eventId, sessionId) {
            if (moveTimes) {
                saved = startedNow(eventId, sessionId)
            }
            val sessions = sessionsOf(eventId)
            val picked = sessions.indexOfFirst { it.id == sessionId }
            val phases =
                sessions
                    .mapIndexed { index, session ->
                        session.id to
                            when {
                                index < picked -> Phase.Ended
                                index == picked -> Phase.Live
                                else -> Phase.Upcoming
                            }
                    }.toMap()
            saved = saved.map { session -> phases[session.id]?.let { session.copy(pickedPhase = it) } ?: session }
            DomainResult.Success(sessionsOf(eventId))
        }

    override suspend fun previewStart(
        eventId: EventId,
        sessionId: SessionId,
        moveTimes: Boolean,
    ): DomainResult<AgendaTimesDomain> =
        conditions.call {
            val sessions =
                when (moveTimes) {
                    true -> startedNow(eventId, sessionId)
                    false -> saved
                }
            DomainResult.Success(sessions.timesOf(eventId))
        }

    override suspend fun changeTimes(
        eventId: EventId,
        sessionId: SessionId,
        form: TimesFormDomain,
    ): DomainResult<List<Session>> =
        changing(eventId, sessionId) {
            withTimes(eventId, sessionId, form).map { changed ->
                saved = changed
                sessionsOf(eventId)
            }
        }

    override suspend fun previewTimes(
        eventId: EventId,
        sessionId: SessionId,
        form: TimesFormDomain,
    ): DomainResult<AgendaTimesDomain> = conditions.call { withTimes(eventId, sessionId, form).map { it.timesOf(eventId) } }

    private fun startedNow(
        eventId: EventId,
        sessionId: SessionId,
    ): List<Session> {
        val now = clock.now()
        val picked = saved.first { it.id == sessionId }
        val pickedEnds = now + (picked.endsAt - picked.startsAt)
        val skipped = saved.filter { it.eventId == eventId && it.startsAt > now && it.startsAt < picked.startsAt }.sortedBy { it.startsAt }
        val skippedMove = skipped.firstOrNull()?.let { pickedEnds - it.startsAt } ?: Duration.ZERO
        val laterMove = (skipped.lastOrNull()?.let { it.endsAt + skippedMove } ?: pickedEnds) - picked.endsAt
        return saved.map { session ->
            when {
                session.id == sessionId -> session.copy(startsAt = now, endsAt = pickedEnds)
                session in skipped -> session.movedBy(skippedMove)
                session.eventId == eventId && session.startsAt > picked.startsAt -> session.movedBy(laterMove)
                session.eventId == eventId && session.startsAt <= now && session.endsAt > now -> session.copy(startsAt = minOf(session.startsAt, now - 1.minutes), endsAt = now)
                else -> session
            }
        }
    }

    private fun withTimes(
        eventId: EventId,
        sessionId: SessionId,
        form: TimesFormDomain,
    ): DomainResult<List<Session>> {
        val current = saved.first { it.id == sessionId }
        val changed =
            saved.map { session ->
                when {
                    session.id == sessionId -> session.copy(startsAt = form.startsAt, endsAt = form.endsAt)
                    form.moveLater && session.eventId == eventId && session.startsAt > current.startsAt -> session.movedBy(form.endsAt - current.endsAt)
                    else -> session
                }
            }
        return when {
            current.startsAt != form.previousStartsAt || current.endsAt != form.previousEndsAt -> DomainResult.Failure(DomainError.Conflict("changed"))
            changed.any { it.eventId == eventId && it.id != sessionId && it.startsAt < form.endsAt && it.endsAt > form.startsAt } -> OVERLAP
            else -> DomainResult.Success(changed)
        }
    }

    private fun Session.movedBy(by: Duration): Session = copy(startsAt = startsAt + by, endsAt = endsAt + by)

    private fun List<Session>.timesOf(eventId: EventId): AgendaTimesDomain {
        val sessions = filter { it.eventId == eventId }.sortedBy { it.startsAt }
        return AgendaTimesDomain(endsAt = sessions.maxOf { it.endsAt }, sessions = sessions.map { SessionTimesDomain(it.id, it.startsAt, it.endsAt) })
    }

    override suspend fun answerTimeAlert(
        eventId: EventId,
        alertId: String,
        addMinutes: Int?,
    ): DomainResult<List<Session>> {
        val sessions = sessionsOf(eventId)
        val live = sessions.firstOrNull { it.pickedPhase == Phase.Live }
        val next = sessions.getOrNull(sessions.indexOf(live) + 1)
        return when {
            live == null || (addMinutes == null && next == null) -> conditions.call { DomainResult.Failure(DomainError.Conflict("settled")) }
            addMinutes == null -> start(eventId, checkNotNull(next).id, moveTimes = true)
            else -> changeTimes(eventId, live.id, TimesFormDomain(live.startsAt, live.endsAt + addMinutes.minutes, live.startsAt, live.endsAt, moveLater = true))
        }
    }

    override suspend fun followPlannedTimes(eventId: EventId): DomainResult<List<Session>> =
        conditions.call {
            saved = saved.map { session -> session.takeIf { it.eventId != eventId } ?: session.copy(pickedPhase = null) }
            DomainResult.Success(sessionsOf(eventId))
        }

    private fun moveFrom(
        eventId: EventId,
        from: Instant,
        by: Duration,
    ) {
        saved =
            saved.map { session ->
                when {
                    session.eventId == eventId && session.startsAt >= from -> session.copy(startsAt = session.startsAt + by, endsAt = session.endsAt + by)
                    else -> session
                }
            }
    }

    private fun breakSession(
        id: SessionId,
        eventId: EventId,
        title: String,
        startsAt: Instant,
        endsAt: Instant,
    ): Session =
        Session(
            id = id,
            eventId = eventId,
            title = title,
            description = "",
            format = SessionFormat.Break,
            startsAt = startsAt,
            endsAt = endsAt,
            speakers = emptyList(),
            room = null,
            poll = null,
        )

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
