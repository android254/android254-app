package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.data.people.toEntity
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.organiser.models.AnnouncementDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventStatusDomain
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.VenueDto
import ke.kotlinke.android254.core.network.events.WifiInfoDto
import ke.kotlinke.android254.core.network.organiser.models.AnnouncementDto
import ke.kotlinke.android254.core.network.organiser.models.EventFormDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventStatusDto
import ke.kotlinke.android254.core.network.organiser.models.NewVenueDto

internal fun ManagedEventDto.toDomain(): ManagedEventDomain =
    ManagedEventDomain(
        id = EventId(id),
        chapterId = ChapterId(chapterId),
        title = title,
        description = description,
        startsAt = startsAt,
        endsAt = endsAt,
        doorsOpenAt = doorsOpenAt,
        location = location.toDomain(),
        capacity = capacity,
        goingCount = goingCount,
        status = status.toDomain(),
        posterUrl = coverImageUrl,
        topics = topics.map { it.toEntity().toDomain() },
        organisers = organisers.map { it.toDomain() },
        announcedAt = announcedAt,
        canRun = canRun,
    )

internal fun AnnouncementDto.toDomain(): AnnouncementDomain = AnnouncementDomain(event = event.toDomain(), notifiedCount = notifiedCount)

internal fun VenueDto.toDomain(): Venue =
    Venue(
        id = VenueId(id),
        name = name,
        address = address,
        directions = directions,
        wifi = wifi?.let { WifiInfo(it.network, it.password) },
        mapUrl = mapUrl,
    )

internal fun EventFormDomain.toDto(): EventFormDto {
    val newVenue = place as? EventPlaceDomain.NewVenue
    return EventFormDto(
        title = title,
        description = description,
        chapterId = chapterId.value,
        startsAt = startsAt,
        endsAt = endsAt,
        doorsOpenAt = doorsOpenAt,
        locationType =
            when (place) {
                is EventPlaceDomain.Online -> "ONLINE"
                is EventPlaceDomain.SavedVenue, is EventPlaceDomain.NewVenue -> "IN_PERSON"
            },
        venueId = (place as? EventPlaceDomain.SavedVenue)?.venueId?.value,
        newVenue = newVenue?.let { NewVenueDto(it.name, it.address, it.directions, it.mapUrl) },
        joinUrl = (place as? EventPlaceDomain.Online)?.joinUrl,
        capacity = capacity,
        topicIds = topicIds.map { it.value },
        organiserIds = organiserIds.map { it.value },
        copiedFromEventId = copiedFromEventId?.value,
        wifi = WifiInfoDto(network = wifi?.network.orEmpty(), password = wifi?.password.orEmpty()).takeUnless { place is EventPlaceDomain.Online },
    )
}

private fun EventLocationDto.toDomain(): EventLocation =
    when (this) {
        is EventLocationDto.InPerson -> EventLocation.InPerson(venue.toDomain())
        is EventLocationDto.Online -> EventLocation.Online(joinUrl)
    }

private fun ManagedEventStatusDto.toDomain(): ManagedEventStatusDomain =
    when (this) {
        ManagedEventStatusDto.DRAFT -> ManagedEventStatusDomain.Draft
        ManagedEventStatusDto.SCHEDULED -> ManagedEventStatusDomain.Published
        ManagedEventStatusDto.CANCELLED -> ManagedEventStatusDomain.Cancelled
    }
