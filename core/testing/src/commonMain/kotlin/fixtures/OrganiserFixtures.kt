package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventStatusDomain
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.summary
import kotlin.time.Instant

object OrganiserFixtures {
    val team: List<MemberSummary> = listOf(PeopleFixtures.me, PeopleFixtures.brian, PeopleFixtures.faith).map { it.summary() }

    val venues: List<Venue> = listOf(EventFixtures.techHub)

    val upcoming =
        ManagedEventDomain(
            id = EventFixtures.meetup.id,
            chapterId = EventFixtures.meetup.chapterId,
            title = EventFixtures.meetup.title,
            description = EventFixtures.meetup.description,
            startsAt = EventFixtures.meetup.startsAt,
            endsAt = EventFixtures.meetup.endsAt,
            doorsOpenAt = EventFixtures.meetup.doorsOpenAt,
            location = EventFixtures.meetup.location,
            capacity = EventFixtures.meetup.capacity,
            goingCount = EventFixtures.meetup.attendees.totalCount,
            status = ManagedEventStatusDomain.Published,
            posterUrl = null,
            topics = listOf(PeopleFixtures.compose, PeopleFixtures.kotlinMultiplatform),
            organisers = team.take(2),
            announcedAt = null,
        )

    val draft =
        ManagedEventDomain(
            id = EventId("event-nairobi-2027-03-draft"),
            chapterId = PeopleFixtures.nairobi.id,
            title = "Nairobi meetup: March 2027",
            description = "Talks on testing and a hands-on hour with Compose.",
            startsAt = Instant.parse("2027-03-20T06:00:00Z"),
            endsAt = Instant.parse("2027-03-20T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-03-20T05:30:00Z"),
            location = EventLocation.InPerson(EventFixtures.techHub),
            capacity = 80,
            goingCount = 0,
            status = ManagedEventStatusDomain.Draft,
            posterUrl = null,
            topics = listOf(PeopleFixtures.testing),
            organisers = team.take(1),
            announcedAt = null,
        )

    val past =
        upcoming.copy(
            id = EventFixtures.pastEvent.id,
            title = EventFixtures.pastEvent.title,
            description = EventFixtures.pastEvent.description,
            startsAt = EventFixtures.pastEvent.startsAt,
            endsAt = EventFixtures.pastEvent.endsAt,
            doorsOpenAt = EventFixtures.pastEvent.doorsOpenAt,
            goingCount = EventFixtures.pastEvent.attendees.totalCount,
            topics = listOf(PeopleFixtures.gradle),
            announcedAt = Instant.parse("2026-11-02T07:00:00Z"),
        )

    val cancelled =
        upcoming.copy(
            id = EventFixtures.cancelledEvent.id,
            title = EventFixtures.cancelledEvent.title,
            description = EventFixtures.cancelledEvent.description,
            startsAt = EventFixtures.cancelledEvent.startsAt,
            endsAt = EventFixtures.cancelledEvent.endsAt,
            doorsOpenAt = EventFixtures.cancelledEvent.doorsOpenAt,
            goingCount = 0,
            status = ManagedEventStatusDomain.Cancelled,
        )

    val managedEvents: List<ManagedEventDomain> = listOf(upcoming, draft, past, cancelled)
}
