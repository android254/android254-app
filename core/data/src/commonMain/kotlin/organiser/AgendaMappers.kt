package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.events.toDomain
import ke.kotlinke.android254.core.data.events.toEntities
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.models.AgendaTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
import ke.kotlinke.android254.core.local.events.SessionSpeakerCrossRef
import ke.kotlinke.android254.core.local.events.SessionSpeakerWithSpeaker
import ke.kotlinke.android254.core.local.events.SessionWithSpeakers
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.organiser.models.AgendaTimesDto
import ke.kotlinke.android254.core.network.organiser.models.BreakFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionFormDto
import ke.kotlinke.android254.core.network.organiser.models.SessionPlaceDto
import ke.kotlinke.android254.core.network.organiser.models.SessionSpeakerDto
import ke.kotlinke.android254.core.network.organiser.models.TimesFormDto
import ke.kotlinke.android254.core.network.events.SessionFormat as SessionFormatDto

internal fun SessionDto.toDomain(): Session {
    val (session, speakers) = toEntities()
    val links = speakers.mapIndexed { index, speaker -> SessionSpeakerWithSpeaker(SessionSpeakerCrossRef(session.id, speaker.id, index), speaker) }
    return SessionWithSpeakers(session = session, speakerLinks = links, pollSponsor = null).toDomain()
}

internal fun SessionFormDomain.toDto(): SessionFormDto =
    SessionFormDto(
        title = title,
        description = description,
        format = format.toDto(),
        startsAt = startsAt,
        endsAt = endsAt,
        room = room,
        speakers = speakers.map { it.toDto() },
    )

internal fun SessionPlaceDomain.toDto(): SessionPlaceDto =
    when (this) {
        is SessionPlaceDomain.Before -> SessionPlaceDto(before = other.value)
        is SessionPlaceDomain.After -> SessionPlaceDto(after = other.value)
    }

internal fun BreakFormDomain.toDto(after: SessionId? = null): BreakFormDto = BreakFormDto(title = title, minutes = minutes, after = after?.value)

internal fun TimesFormDomain.toDto(): TimesFormDto =
    TimesFormDto(
        startsAt = startsAt,
        endsAt = endsAt,
        previousStartsAt = previousStartsAt,
        previousEndsAt = previousEndsAt,
        moveLater = moveLater,
    )

internal fun AgendaTimesDto.toDomain(): AgendaTimesDomain =
    AgendaTimesDomain(
        endsAt = endsAt,
        sessions = items.map { SessionTimesDomain(id = SessionId(it.id), startsAt = it.startsAt, endsAt = it.endsAt) },
    )

private fun SessionSpeakerDomain.toDto(): SessionSpeakerDto =
    when (this) {
        is SessionSpeakerDomain.Listed -> SessionSpeakerDto(speakerId = id.value)
        is SessionSpeakerDomain.FromMember -> SessionSpeakerDto(memberId = id.value)
        is SessionSpeakerDomain.Named -> SessionSpeakerDto(name = name)
    }

private fun SessionFormat.toDto(): SessionFormatDto =
    when (this) {
        SessionFormat.Talk -> SessionFormatDto.TALK
        SessionFormat.Panel -> SessionFormatDto.PANEL
        SessionFormat.Workshop -> SessionFormatDto.WORKSHOP
        SessionFormat.Lightning -> SessionFormatDto.LIGHTNING
        SessionFormat.Break -> SessionFormatDto.BREAK
    }
