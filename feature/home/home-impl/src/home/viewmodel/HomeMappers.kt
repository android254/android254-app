package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.TrendingTopic
import kotlin.time.Instant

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

internal fun Chapter.toHomeChapterOption(
    nextMeetupAt: Instant?,
    selected: Boolean,
): HomeChapterOption =
    HomeChapterOption(
        id = id.value,
        name = name,
        memberCount = memberCount,
        nextMeetupAt = nextMeetupAt,
        selected = selected,
    )

internal fun Chapter.toHomeFollowOption(following: Boolean): HomeFollowOption = HomeFollowOption(id = id.value, name = name, memberCount = memberCount, following = following)
