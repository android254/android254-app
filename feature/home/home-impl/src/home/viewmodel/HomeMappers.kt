package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.people.TrendingTopic

internal fun Event.toHomeMeetup(rsvp: RsvpStatus): HomeMeetup =
    HomeMeetup(
        eventId = id.value,
        title = title,
        startsAt = startsAt,
        venueName = (location as? EventLocation.InPerson)?.venue?.name,
        attendeeNames = attendees.items.map { it.displayName },
        extraAttendees = attendees.remaining,
        sessionCount = sessionCount,
        rsvp = rsvp,
    )

internal fun Session.toHomeSession(): HomeSession =
    HomeSession(
        eventId = eventId.value,
        title = title,
        startsAt = startsAt,
        endsAt = endsAt,
        speakerName = speakers.firstOrNull()?.name,
        speakerHeadline = speakers.firstOrNull()?.headline,
    )

internal fun TrendingTopic.toHomeTopic(): HomeTopic = HomeTopic(name = topic.name, count = count)
