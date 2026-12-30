package ke.kotlinke.android254.feature.organise.impl.form.viewmodel

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.Instant

private const val SECURE_LINK = "https://"

internal fun MeetupForm.problems(now: Instant): Map<MeetupField, MeetupProblem> =
    buildMap {
        if (title.trim().length < TITLE_MIN) {
            put(MeetupField.Title, MeetupProblem.TitleShort)
        }
        if (description.isBlank()) {
            put(MeetupField.Description, MeetupProblem.DescriptionMissing)
        }
        if (chapterId == null) {
            put(MeetupField.Chapter, MeetupProblem.ChapterMissing)
        }
        if (seats.isNotEmpty() && (seats.toIntOrNull() ?: 0) < 1) {
            put(MeetupField.Seats, MeetupProblem.SeatsInvalid)
        }
        putAll(timeProblems(now))
        putAll(placeProblems())
        putAll(wifiProblems())
    }

private fun MeetupForm.timeProblems(now: Instant): Map<MeetupField, MeetupProblem> =
    buildMap {
        if (startsAt == null) {
            put(MeetupField.Start, MeetupProblem.StartMissing)
        }
        when {
            endsAt == null -> put(MeetupField.End, MeetupProblem.EndMissing)
            startsAt != null && endsAt <= startsAt -> put(MeetupField.End, MeetupProblem.EndBeforeStart)
        }
        if (startsAt != null && doorsOpenAt != null && doorsOpenAt > startsAt) {
            put(MeetupField.Doors, MeetupProblem.DoorsAfterStart)
        }
        when {
            date == null -> put(MeetupField.Date, MeetupProblem.DateMissing)
            endsAt != null && instantOf(date, endsAt) <= now -> put(MeetupField.Date, MeetupProblem.DatePassed)
        }
    }

private fun MeetupForm.placeProblems(): Map<MeetupField, MeetupProblem> =
    buildMap {
        when {
            online -> {
                if (!joinUrl.isSecureLink()) {
                    put(MeetupField.JoinUrl, MeetupProblem.LinkInvalid)
                }
            }

            venue == null -> {
                put(MeetupField.Venue, MeetupProblem.VenueMissing)
            }

            venue == MeetupVenue.Another -> {
                if (venueName.isBlank()) {
                    put(MeetupField.VenueName, MeetupProblem.VenueNameMissing)
                }
                if (venueAddress.isBlank()) {
                    put(MeetupField.VenueAddress, MeetupProblem.VenueAddressMissing)
                }
                if (venueMapUrl.isNotBlank() && !venueMapUrl.isSecureLink()) {
                    put(MeetupField.VenueMapUrl, MeetupProblem.LinkInvalid)
                }
            }
        }
    }

private fun MeetupForm.wifiProblems(): Map<MeetupField, MeetupProblem> =
    when {
        online || wifiNetwork.isBlank() == wifiPassword.isBlank() -> emptyMap()
        wifiNetwork.isBlank() -> mapOf(MeetupField.WifiNetwork to MeetupProblem.WifiNetworkMissing)
        else -> mapOf(MeetupField.WifiPassword to MeetupProblem.WifiPasswordMissing)
    }

internal fun MeetupForm.toDomain(copiedFrom: EventId?): EventFormDomain? {
    val place = place()
    if (chapterId == null || date == null || startsAt == null || endsAt == null || place == null) {
        return null
    }
    return EventFormDomain(
        title = title.trim(),
        description = description.trim(),
        chapterId = ChapterId(chapterId),
        startsAt = instantOf(date, startsAt),
        endsAt = instantOf(date, endsAt),
        doorsOpenAt = doorsOpenAt?.let { instantOf(date, it) },
        place = place,
        capacity = seats.toIntOrNull(),
        topicIds = topicIds.map(::TopicId),
        organiserIds = organiserIds.map(::MemberId),
        copiedFromEventId = copiedFrom,
        wifi = WifiInfo(wifiNetwork.trim(), wifiPassword.trim()).takeIf { !online && it.network.isNotEmpty() },
    )
}

private fun MeetupForm.place(): EventPlaceDomain? =
    when {
        online -> {
            EventPlaceDomain.Online(joinUrl.trim())
        }

        venue is MeetupVenue.Saved -> {
            EventPlaceDomain.SavedVenue(VenueId(venue.id))
        }

        venue == MeetupVenue.Another -> {
            EventPlaceDomain.NewVenue(
                name = venueName.trim(),
                address = venueAddress.trim(),
                directions = venueDirections.trim().ifEmpty { null },
                mapUrl = venueMapUrl.trim().ifEmpty { null },
            )
        }

        else -> {
            null
        }
    }

internal fun ManagedEventDomain.toForm(viewerId: MemberId?): MeetupForm {
    val start = startsAt.toEatDateTime()
    val place = location
    val wifi = (place as? EventLocation.InPerson)?.venue?.wifi
    return MeetupForm(
        title = title,
        description = description,
        chapterId = chapterId.value,
        date = start.date,
        startsAt = start.time,
        endsAt = endsAt.toEatDateTime().time,
        doorsOpenAt = doorsOpenAt.toEatDateTime().time.takeIf { doorsOpenAt != startsAt },
        online = place is EventLocation.Online,
        joinUrl = (place as? EventLocation.Online)?.joinUrl.orEmpty(),
        venue = (place as? EventLocation.InPerson)?.let { MeetupVenue.Saved(it.venue.id.value) },
        seats = capacity?.toString().orEmpty(),
        topicIds = topics.map { it.id.value }.toSet(),
        organiserIds =
            organisers
                .map { it.id }
                .filter { it != viewerId }
                .map { it.value }
                .toSet(),
        wifiNetwork = wifi?.network.orEmpty(),
        wifiPassword = wifi?.password.orEmpty(),
    )
}

internal fun fieldNamed(name: String?): MeetupField? =
    when (name) {
        "title" -> MeetupField.Title
        "description" -> MeetupField.Description
        "chapterId" -> MeetupField.Chapter
        "startsAt" -> MeetupField.Date
        "endsAt" -> MeetupField.End
        "doorsOpenAt" -> MeetupField.Doors
        "capacity" -> MeetupField.Seats
        "venueId" -> MeetupField.Venue
        "venueName" -> MeetupField.VenueName
        "venueAddress" -> MeetupField.VenueAddress
        "venueDirections" -> MeetupField.VenueDirections
        "venueMapUrl" -> MeetupField.VenueMapUrl
        "wifiNetwork" -> MeetupField.WifiNetwork
        "wifiPassword" -> MeetupField.WifiPassword
        "joinUrl" -> MeetupField.JoinUrl
        "topicIds" -> MeetupField.Topics
        "organiserIds" -> MeetupField.Organisers
        else -> null
    }

internal fun MeetupField.refusal(): MeetupProblem =
    when (this) {
        MeetupField.Date -> MeetupProblem.DatePassed
        MeetupField.End -> MeetupProblem.EndBeforeStart
        MeetupField.Doors -> MeetupProblem.DoorsAfterStart
        MeetupField.Seats -> MeetupProblem.SeatsTaken
        MeetupField.Venue -> MeetupProblem.VenueMissing
        else -> MeetupProblem.NotAccepted
    }

private fun instantOf(
    date: LocalDate,
    time: LocalTime,
): Instant = date.atTime(time).toInstant(Eat)

private fun String.isSecureLink(): Boolean = trim().let { it.startsWith(SECURE_LINK) && it.length > SECURE_LINK.length && ' ' !in it }
