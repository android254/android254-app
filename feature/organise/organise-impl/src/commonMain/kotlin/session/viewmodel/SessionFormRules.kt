package ke.kotlinke.android254.feature.organise.impl.session.viewmodel

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.SHORTEST_MINUTES
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val USUAL_LENGTH = 30.minutes

internal data class SessionSetting(
    val sessionId: SessionId?,
    val date: LocalDate,
    val opensAt: Instant,
    val endsAt: Instant,
    val others: List<Session>,
)

internal fun sessionSetting(
    sessionId: SessionId?,
    event: ManagedEventDomain,
    sessions: List<Session>,
): SessionSetting =
    SessionSetting(
        sessionId = sessionId,
        date = (sessions.firstOrNull { it.id == sessionId }?.startsAt ?: event.startsAt).toEatDate(),
        opensAt = event.doorsOpenAt,
        endsAt = event.endsAt,
        others = sessions.filter { it.id != sessionId },
    )

internal fun newSessionForm(
    event: ManagedEventDomain,
    sessions: List<Session>,
): SessionForm {
    val start = sessions.maxOfOrNull { it.endsAt } ?: event.startsAt
    if (start >= event.endsAt) {
        return SessionForm()
    }
    return SessionForm(
        startsAt = start.toEatDateTime().time,
        endsAt = minOf(start + USUAL_LENGTH, event.endsAt).toEatDateTime().time,
        room = sessions.lastOrNull { it.room != null }?.room.orEmpty(),
    )
}

internal fun Session.toForm(): SessionForm =
    SessionForm(
        title = title,
        description = description,
        format = format,
        startsAt = startsAt.toEatDateTime().time,
        endsAt = endsAt.toEatDateTime().time,
        room = room.orEmpty(),
        speakers = speakers.map { SessionSpeaker(it.name, SessionSpeakerDomain.Listed(it.id)) },
    )

internal fun SessionForm.problems(setting: SessionSetting): Map<SessionField, SessionProblem> =
    buildMap {
        if (title.trim().length < SESSION_TITLE_MIN) {
            put(SessionField.Title, SessionProblem.TitleShort)
        }
        if (startsAt == null) {
            put(SessionField.Start, SessionProblem.StartMissing)
        }
        if (endsAt == null) {
            put(SessionField.End, SessionProblem.EndMissing)
        }
        if (startsAt != null && endsAt != null) {
            timeProblem(startsAt, endsAt, setting)?.let { (field, problem) -> put(field, problem) }
        }
    }

private fun timeProblem(
    startsAt: LocalTime,
    endsAt: LocalTime,
    setting: SessionSetting,
): Pair<SessionField, SessionProblem>? {
    val start = instantOf(setting.date, startsAt)
    val end = instantOf(setting.date, endsAt)
    val clash = setting.others.firstOrNull { it.startsAt < end && it.endsAt > start }
    return when {
        end <= start -> {
            SessionField.End to SessionProblem.EndBeforeStart
        }

        start < setting.opensAt || start >= setting.endsAt -> {
            SessionField.Start to SessionProblem.OutsideMeetup
        }

        end - start < SHORTEST_MINUTES.minutes -> {
            SessionField.End to SessionProblem.TooShort
        }

        end > setting.endsAt -> {
            SessionField.End to SessionProblem.OutsideMeetup
        }

        clash != null -> {
            SessionField.Start to SessionProblem.Overlap(clash.title, clash.startsAt.formatEatClockTime(), clash.endsAt.formatEatClockTime())
        }

        else -> {
            null
        }
    }
}

internal fun SessionForm.toDomain(date: LocalDate): SessionFormDomain? {
    if (startsAt == null || endsAt == null) {
        return null
    }
    return SessionFormDomain(
        title = title.trim(),
        description = description.trim(),
        format = format,
        startsAt = instantOf(date, startsAt),
        endsAt = instantOf(date, endsAt),
        room = room.trim().ifEmpty { null },
        speakers = speakers.map { it.source },
    )
}

internal fun refusedField(name: String?): Pair<SessionField, SessionProblem>? =
    when (name) {
        "title" -> SessionField.Title to SessionProblem.NotAccepted
        "description" -> SessionField.Description to SessionProblem.NotAccepted
        "format" -> SessionField.Format to SessionProblem.NotAccepted
        "startsAt" -> SessionField.Start to SessionProblem.OutsideMeetup
        "endsAt" -> SessionField.End to SessionProblem.OutsideMeetup
        "overlap" -> SessionField.Start to SessionProblem.OverlapOther
        "room" -> SessionField.Room to SessionProblem.NotAccepted
        "speakers" -> SessionField.Speakers to SessionProblem.NotAccepted
        else -> null
    }

internal fun instantOf(
    date: LocalDate,
    time: LocalTime,
): Instant = date.atTime(time).toInstant(Eat)
