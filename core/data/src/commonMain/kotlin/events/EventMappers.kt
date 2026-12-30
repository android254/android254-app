package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.people.toTopicCategoryDomain
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.LivePoll
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.events.models.SessionResourceKindDomain
import ke.kotlinke.android254.core.domain.events.models.SessionTakeawayDomain
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TagId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.local.events.EventEntity
import ke.kotlinke.android254.core.local.events.EventGraph
import ke.kotlinke.android254.core.local.events.EventOrganiserEntry
import ke.kotlinke.android254.core.local.events.EventWithDetails
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import ke.kotlinke.android254.core.local.events.SessionEntity
import ke.kotlinke.android254.core.local.events.SessionResourceEntry
import ke.kotlinke.android254.core.local.events.SessionTakeawayEntry
import ke.kotlinke.android254.core.local.events.SessionTopicEntry
import ke.kotlinke.android254.core.local.events.SessionWithSpeakers
import ke.kotlinke.android254.core.local.events.SpeakerEntity
import ke.kotlinke.android254.core.local.events.SponsorEntity
import ke.kotlinke.android254.core.local.events.VenueEntity
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventSponsorDto
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionResourceKindDto
import ke.kotlinke.android254.core.network.events.SessionStageDto
import ke.kotlinke.android254.core.network.events.SpeakerDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import ke.kotlinke.android254.core.network.events.VenueDto
import ke.kotlinke.android254.core.network.events.EventStatus as EventStatusDto
import ke.kotlinke.android254.core.network.events.SessionFormat as SessionFormatDto
import ke.kotlinke.android254.core.network.events.SponsorRole as SponsorRoleDto

// DTO → entity. Entities store the domain enum names (`Scheduled`, `Talk`, `Host`), which the read mappers parse back.

/**
 * Maps an event payload to the rows written by `EventDao.upsertEvent`. The venue is cached only for an in-person
 * event. The payload has no attendee previews, so none are written and the event's going count is saved as its
 * attendee total.
 */
internal fun EventDto.toGraph(): EventGraph {
    val venue = (location as? EventLocationDto.InPerson)?.venue
    val joinUrl = (location as? EventLocationDto.Online)?.joinUrl
    return EventGraph(
        event =
            EventEntity(
                id = id,
                chapterId = chapterId,
                title = title,
                description = description,
                startsAt = startsAt,
                endsAt = endsAt,
                doorsOpenAt = doorsOpenAt,
                venueId = venue?.id,
                joinUrl = joinUrl,
                capacity = capacity,
                attendeeCount = goingCount,
                sessionCount = sessionCount,
                status = status.toDomain().name,
                coverImageUrl = coverImageUrl,
                topics = topics.map { SessionTopicEntry(topicId = it.id, name = it.name, category = it.category, description = it.description) },
                organisers = organisers.map { EventOrganiserEntry(memberId = it.id, displayName = it.displayName, githubHandle = it.githubHandle, avatarUrl = it.avatarUrl) },
                wifiNetwork = venue?.wifi?.network,
                wifiPassword = venue?.wifi?.password,
            ),
        venue = venue?.toEntity(),
        sponsors = sponsors.map { it.toEntityPair() },
        attendees = emptyList(),
    )
}

/**
 * Maps a session payload to its row and its speaker rows, in the shape `SessionDao.upsertSessions` takes. The poll's
 * sponsor is referenced by ID only; its row must already be cached.
 */
internal fun SessionDto.toEntities(): Pair<SessionEntity, List<SpeakerEntity>> =
    SessionEntity(
        id = id,
        eventId = eventId,
        title = title,
        description = description,
        format = format.toDomain().name,
        startsAt = startsAt,
        endsAt = endsAt,
        room = room,
        pollOpen = poll?.isOpen,
        pollSponsorId = poll?.sponsor?.id,
        topics = topics.map { SessionTopicEntry(topicId = it.id, name = it.name, category = it.category, description = it.description) },
        takeaways = takeaways.map { SessionTakeawayEntry(title = it.title, description = it.description) },
        resources = resources.map { SessionResourceEntry(kind = it.kind.toDomain().name, url = it.url, detail = it.detail) },
        pickedPhase = stage?.toDomain()?.name,
    ) to speakers.map { it.toEntity() }

// Entity → domain.

/**
 * Maps a cached event to the domain [Event]. Attendees are the cached previews with the saved going count as their
 * total. An event with a venue is in person; otherwise it is online and must have a join link.
 */
internal fun EventWithDetails.toDomain(): Event =
    Event(
        id = EventId(event.id),
        chapterId = ChapterId(event.chapterId),
        title = event.title,
        description = event.description,
        startsAt = event.startsAt,
        endsAt = event.endsAt,
        doorsOpenAt = event.doorsOpenAt,
        location = location(),
        capacity = event.capacity,
        attendees =
            CappedList(
                items = attendees.map { it.toDomain() },
                totalCount = event.attendeeCount,
            ),
        sessionCount = event.sessionCount,
        status = EventStatus.valueOf(event.status),
        sponsors = sponsors.map { EventSponsor(sponsor = it.sponsor.toDomain(), role = SponsorRole.valueOf(it.role)) },
        coverImageUrl = event.coverImageUrl,
        topics = event.topics.map { it.toDomain() },
        organisers = event.organisers.map { MemberSummary(MemberId(it.memberId), it.displayName, it.githubHandle, it.avatarUrl, tags = emptyList()) },
    )

/** Maps a cached session with its speakers and poll sponsor to the domain [Session]. */
internal fun SessionWithSpeakers.toDomain(): Session =
    Session(
        id = SessionId(session.id),
        eventId = EventId(session.eventId),
        title = session.title,
        description = session.description,
        format = SessionFormat.valueOf(session.format),
        startsAt = session.startsAt,
        endsAt = session.endsAt,
        speakers = speakers.map { it.toDomain() },
        room = session.room,
        poll = session.pollOpen?.let { LivePoll(sponsor = pollSponsor?.toDomain(), isOpen = it) },
        topics = session.topics.map { it.toDomain() },
        takeaways = session.takeaways.map { SessionTakeawayDomain(title = it.title, description = it.description) },
        resources = session.resources.map { SessionResourceDomain(kind = SessionResourceKindDomain.valueOf(it.kind), url = it.url, detail = it.detail) },
        pickedPhase = session.pickedPhase?.let(Phase::valueOf),
    )

private fun SessionStageDto.toDomain(): Phase =
    when (this) {
        SessionStageDto.UPCOMING -> Phase.Upcoming
        SessionStageDto.LIVE -> Phase.Live
        SessionStageDto.ENDED -> Phase.Ended
    }

private fun SessionTopicEntry.toDomain(): Topic = Topic(id = TopicId(topicId), name = name, category = category.toTopicCategoryDomain(), description = description)

private fun EventWithDetails.location(): EventLocation {
    val venue = venue
    val joinUrl = event.joinUrl
    return when {
        venue != null -> EventLocation.InPerson(venue.toDomain().copy(wifi = wifiInfo(event.wifiNetwork, event.wifiPassword)))
        joinUrl != null -> EventLocation.Online(joinUrl)
        else -> error("Event ${event.id} has neither a venue nor a join link")
    }
}

// Helpers.

private fun EventSponsorDto.toEntityPair(): Pair<SponsorEntity, String> = sponsor.toEntity() to role.toDomain().name

internal fun SponsorDto.toEntity(): SponsorEntity = SponsorEntity(id, name, logoUrl, websiteUrl, description)

internal fun SponsorEntity.toDomain(): Sponsor = Sponsor(SponsorId(id), name, logoUrl, websiteUrl, description)

private fun VenueDto.toEntity(): VenueEntity =
    VenueEntity(
        id = id,
        name = name,
        address = address,
        directions = directions,
        wifiNetwork = wifi?.network,
        wifiPassword = wifi?.password,
        mapUrl = mapUrl,
    )

private fun VenueEntity.toDomain(): Venue =
    Venue(
        id = VenueId(id),
        name = name,
        address = address,
        directions = directions,
        wifi = wifiInfo(wifiNetwork, wifiPassword),
        mapUrl = mapUrl,
    )

private fun wifiInfo(
    network: String?,
    password: String?,
): WifiInfo? = network?.let { name -> password?.let { WifiInfo(name, it) } }

private fun SpeakerDto.toEntity(): SpeakerEntity = SpeakerEntity(id, name, headline, company, avatarUrl, bio, memberId, tag)

private fun SpeakerEntity.toDomain(): Speaker =
    Speaker(
        id = SpeakerId(id),
        name = name,
        headline = headline,
        company = company,
        avatarUrl = avatarUrl,
        bio = bio,
        memberId = memberId?.let(::MemberId),
        tag = tag,
    )

private fun MemberSummaryEntity.toDomain(): MemberSummary = MemberSummary(MemberId(id), displayName, githubHandle, avatarUrl, tags = tags.map { MemberTag(TagId(it.tagId), it.label) })

private fun EventStatusDto.toDomain(): EventStatus =
    when (this) {
        EventStatusDto.SCHEDULED -> EventStatus.Scheduled
        EventStatusDto.CANCELLED -> EventStatus.Cancelled
    }

private fun SponsorRoleDto.toDomain(): SponsorRole =
    when (this) {
        SponsorRoleDto.HOST -> SponsorRole.Host
        SponsorRoleDto.SUPPORT -> SponsorRole.Support
    }

private fun SessionResourceKindDto.toDomain(): SessionResourceKindDomain =
    when (this) {
        SessionResourceKindDto.SLIDES -> SessionResourceKindDomain.Slides
        SessionResourceKindDto.DEMO_REPO -> SessionResourceKindDomain.DemoRepo
        SessionResourceKindDto.RECORDING -> SessionResourceKindDomain.Recording
    }

private fun SessionFormatDto.toDomain(): SessionFormat =
    when (this) {
        SessionFormatDto.TALK -> SessionFormat.Talk
        SessionFormatDto.PANEL -> SessionFormat.Panel
        SessionFormatDto.WORKSHOP -> SessionFormat.Workshop
        SessionFormatDto.LIGHTNING -> SessionFormat.Lightning
        SessionFormatDto.BREAK -> SessionFormat.Break
    }
