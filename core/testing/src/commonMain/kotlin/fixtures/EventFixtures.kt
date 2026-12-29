package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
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
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.architecture
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.brian
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.compose
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.faith
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kevin
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kisumu
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.kotlinMultiplatform
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.me
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.mombasa
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.nairobi
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.online
import ke.kotlinke.android254.core.testing.fixtures.PeopleFixtures.zawadi
import kotlin.time.Instant

/**
 * Sample events: venues, speakers, sponsors, events, sessions and tickets. Tests reach these through [Fixtures].
 */
internal object EventFixtures {
    private const val TWIGA_CLOUD = "Twiga Cloud Services"
    private const val PWANI_STUDIO = "Pwani Studio"
    private const val HALL_A = "Hall A"

    // Venues

    /** A Nairobi tech hub with guest Wi-Fi, used for the January meetup. */
    val techHub =
        Venue(
            id = VenueId("venue-westlands-tech-hub"),
            name = "Westlands Tech Hub",
            address = "Westlands, Nairobi",
            directions = "Take the lift to the third floor and follow the signs to the main hall.",
            wifi = WifiInfo(network = "Hub-Guest", password = "welcome-254"),
            mapUrl = "https://maps.example.com/westlands-tech-hub",
        )

    /** A community hall in Nyali, used for the Mombasa meetup. */
    val mombasaHall =
        Venue(
            id = VenueId("venue-nyali-community-hall"),
            name = "Nyali Community Hall",
            address = "Nyali, Mombasa",
            directions = null,
            wifi = null,
            mapUrl = null,
        )

    /** A lakeside room in Kisumu, used for the open study nights. */
    val lakesideRoom =
        Venue(
            id = VenueId("venue-kisumu-lakeside-room"),
            name = "Lakeside Room",
            address = "Kisumu waterfront",
            directions = "Use the side entrance facing the lake.",
            wifi = null,
            mapUrl = null,
        )

    /** Every venue. */
    val venues: List<Venue> = listOf(techHub, mombasaHall, lakesideRoom)

    // Speakers

    /** A speaker who is not a member of the community. */
    val amina =
        Speaker(
            id = SpeakerId("speaker-amina"),
            name = "Amina Yusuf",
            headline = "Staff engineer",
            company = TWIGA_CLOUD,
            avatarUrl = avatarUrl("kendi"),
            bio = "Works on Compose tooling for large apps.",
            memberId = null,
            tag = "Google Developer Expert",
        )

    /** A speaker linked to the fixture member [faith]. */
    val faithSpeaker =
        Speaker(
            id = SpeakerId("speaker-faith"),
            name = faith.displayName,
            headline = faith.headline,
            company = PWANI_STUDIO,
            avatarUrl = avatarUrl("fatuma"),
            bio = faith.bio,
            memberId = faith.id,
        )

    /** A speaker who is not a member of the community and has no company listed. */
    val joseph =
        Speaker(
            id = SpeakerId("speaker-joseph"),
            name = "Joseph Mutua",
            headline = null,
            company = null,
            avatarUrl = avatarUrl("abdi"),
            bio = null,
            memberId = null,
        )

    /** Every speaker. */
    val speakers: List<Speaker> = listOf(amina, faithSpeaker, joseph)

    // Sponsors

    /** A sponsor that hosts the January meetup. */
    val savannaCloud =
        Sponsor(
            id = SponsorId("sponsor-savanna-cloud"),
            name = TWIGA_CLOUD,
            logoUrl = logoUrl("twiga"),
            websiteUrl = "https://savanna.example.com",
            description = "Hosts the meetup venue and streams the talks.",
        )

    /** A sponsor that supports events without hosting them. */
    val pwaniLabs =
        Sponsor(
            id = SponsorId("sponsor-pwani-labs"),
            name = PWANI_STUDIO,
            logoUrl = logoUrl("pwani"),
            websiteUrl = null,
            description = null,
        )

    /** Every sponsor. */
    val sponsors: List<Sponsor> = listOf(savannaCloud, pwaniLabs)

    /**
     * The 23 January 2027 Nairobi meetup. It is in person, with 90 of 100 seats taken, so only a few seats are left.
     */
    val meetup =
        Event(
            id = EventId("event-nairobi-2027-01"),
            chapterId = nairobi.id,
            title = "Nairobi meetup: January 2027",
            description = "The monthly Nairobi meetup. Talks, a panel on shared Kotlin code, and time to talk over tea.",
            startsAt = Instant.parse("2027-01-23T06:00:00Z"),
            endsAt = Instant.parse("2027-01-23T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-01-23T05:30:00Z"),
            location = EventLocation.InPerson(techHub),
            capacity = 100,
            attendees = CappedList(items = listOf(me.summary(), brian.summary(), faith.summary()), totalCount = 90),
            sessionCount = 4,
            status = EventStatus.Scheduled,
            sponsors =
                listOf(
                    EventSponsor(sponsor = savannaCloud, role = SponsorRole.Host),
                    EventSponsor(sponsor = pwaniLabs, role = SponsorRole.Support),
                ),
            coverImageUrl = null,
            topics = listOf(compose, kotlinMultiplatform),
            organisers = listOf(me.summary(), brian.summary()),
        )

    /** The March 2027 Mombasa meetup. Every seat is taken, so it is full. */
    val fullEvent =
        Event(
            id = EventId("event-mombasa-2027-03"),
            chapterId = mombasa.id,
            title = "Mombasa meetup: March 2027",
            description = "A coast meetup on testing shared code, with a short talk and questions.",
            startsAt = Instant.parse("2027-03-13T15:00:00Z"),
            endsAt = Instant.parse("2027-03-13T18:00:00Z"),
            doorsOpenAt = Instant.parse("2027-03-13T14:30:00Z"),
            location = EventLocation.InPerson(mombasaHall),
            capacity = 40,
            attendees = CappedList(items = listOf(faith.summary()), totalCount = 40),
            sessionCount = 0,
            status = EventStatus.Scheduled,
            sponsors = listOf(EventSponsor(sponsor = pwaniLabs, role = SponsorRole.Support)),
            coverImageUrl = null,
        )

    /** A Kisumu study night with no capacity limit. */
    val openEvent =
        Event(
            id = EventId("event-kisumu-2027-02-study"),
            chapterId = kisumu.id,
            title = "Kisumu open study night",
            description = "Bring a laptop and a project. Come when you can and leave when you like.",
            startsAt = Instant.parse("2027-02-10T16:00:00Z"),
            endsAt = Instant.parse("2027-02-10T18:00:00Z"),
            doorsOpenAt = Instant.parse("2027-02-10T15:30:00Z"),
            location = EventLocation.InPerson(lakesideRoom),
            capacity = null,
            attendees = CappedList(items = listOf(kevin.summary()), totalCount = 5),
            sessionCount = 0,
            status = EventStatus.Scheduled,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    /** An online clinic for the online chapter. It has a join link and no capacity. */
    val onlineEvent =
        Event(
            id = EventId("event-online-2027-02-clinic"),
            chapterId = online.id,
            title = "Online: Compose testing clinic",
            description = "An hour of bringing your Compose screens under test, with questions taken live.",
            startsAt = Instant.parse("2027-02-03T17:00:00Z"),
            endsAt = Instant.parse("2027-02-03T18:30:00Z"),
            doorsOpenAt = Instant.parse("2027-02-03T16:45:00Z"),
            location = EventLocation.Online(joinUrl = "https://meet.example.com/compose-testing-clinic"),
            capacity = null,
            attendees = CappedList(items = listOf(zawadi.summary()), totalCount = 12),
            sessionCount = 0,
            status = EventStatus.Scheduled,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    /** The November 2026 Nairobi meetup, which ended before 2027. */
    val pastEvent =
        Event(
            id = EventId("event-nairobi-2026-11"),
            chapterId = nairobi.id,
            title = "Nairobi meetup: November 2026",
            description = "The November meetup, with a talk on Gradle build times.",
            startsAt = Instant.parse("2026-11-21T06:00:00Z"),
            endsAt = Instant.parse("2026-11-21T09:00:00Z"),
            doorsOpenAt = Instant.parse("2026-11-21T05:30:00Z"),
            location = EventLocation.InPerson(techHub),
            capacity = 100,
            attendees = CappedList(items = listOf(brian.summary()), totalCount = 80),
            sessionCount = 0,
            status = EventStatus.Scheduled,
            sponsors = listOf(EventSponsor(sponsor = savannaCloud, role = SponsorRole.Host)),
            coverImageUrl = null,
        )

    /** The October 2026 Nairobi meetup, which ended before the November meetup. */
    val octoberEvent =
        Event(
            id = EventId("event-nairobi-2026-10"),
            chapterId = nairobi.id,
            title = "Nairobi meetup: October 2026",
            description = "The October meetup, with a talk on architecture you can delete.",
            startsAt = Instant.parse("2026-10-24T06:00:00Z"),
            endsAt = Instant.parse("2026-10-24T09:00:00Z"),
            doorsOpenAt = Instant.parse("2026-10-24T05:30:00Z"),
            location = EventLocation.InPerson(techHub),
            capacity = 100,
            attendees = CappedList(items = emptyList(), totalCount = 70),
            sessionCount = 1,
            status = EventStatus.Scheduled,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    /** The February 2027 Nairobi meetup, which was cancelled. */
    val cancelledEvent =
        Event(
            id = EventId("event-nairobi-2027-02-cancelled"),
            chapterId = nairobi.id,
            title = "Nairobi meetup: February 2027",
            description = "This meetup has been cancelled. Watch the chapter feed for the next date.",
            startsAt = Instant.parse("2027-02-27T06:00:00Z"),
            endsAt = Instant.parse("2027-02-27T09:00:00Z"),
            doorsOpenAt = Instant.parse("2027-02-27T05:30:00Z"),
            location = EventLocation.InPerson(techHub),
            capacity = 100,
            attendees = CappedList(items = emptyList(), totalCount = 0),
            sessionCount = 0,
            status = EventStatus.Cancelled,
            sponsors = emptyList(),
            coverImageUrl = null,
        )

    /** Every event. */
    val events: List<Event> = listOf(meetup, fullEvent, openEvent, onlineEvent, pastEvent, octoberEvent, cancelledEvent)

    // Sessions

    /** The opening talk at the January meetup. */
    val openingTalk =
        Session(
            id = SessionId("session-meetup-opening-talk"),
            eventId = meetup.id,
            title = "Compose previews that earn their place",
            description = "Which previews to write, and which ones to leave out.",
            format = SessionFormat.Talk,
            startsAt = Instant.parse("2027-01-23T06:15:00Z"),
            endsAt = Instant.parse("2027-01-23T06:45:00Z"),
            speakers = listOf(amina),
            room = HALL_A,
            poll = null,
            topics = listOf(compose, architecture),
            takeaways =
                listOf(
                    SessionTakeawayDomain(
                        title = "Which previews earn their place",
                        description = "The states and screens worth a preview, and the ones that aren’t.",
                    ),
                    SessionTakeawayDomain(
                        title = "How to keep previews cheap",
                        description = "Fake data over real data, and one preview per state.",
                    ),
                    SessionTakeawayDomain(title = "When to delete a preview", description = null),
                ),
            resources =
                listOf(
                    SessionResourceDomain(
                        kind = SessionResourceKindDomain.Slides,
                        url = "https://slides.example.com/compose-previews.pdf",
                        detail = "PDF · 14 MB",
                    ),
                    SessionResourceDomain(
                        kind = SessionResourceKindDomain.DemoRepo,
                        url = "https://github.com/android254/compose-previews",
                        detail = "android254/compose-previews",
                    ),
                    SessionResourceDomain(
                        kind = SessionResourceKindDomain.Recording,
                        url = null,
                        detail = null,
                    ),
                ),
        )

    /** The tea break between the first talk and the panel. */
    val teaBreak =
        Session(
            id = SessionId("session-meetup-tea-break"),
            eventId = meetup.id,
            title = "Tea and networking",
            description = "Tea, samosas and time to meet people.",
            format = SessionFormat.Break,
            startsAt = Instant.parse("2027-01-23T06:45:00Z"),
            endsAt = Instant.parse("2027-01-23T07:00:00Z"),
            speakers = emptyList(),
            room = null,
            poll = null,
        )

    /** The panel on testing shared Kotlin code, with two panelists. */
    val testingPanel =
        Session(
            id = SessionId("session-meetup-testing-panel"),
            eventId = meetup.id,
            title = "Testing shared Kotlin code",
            description = "Two people who test shared code on Android and iOS, and what breaks.",
            format = SessionFormat.Panel,
            startsAt = Instant.parse("2027-01-23T07:00:00Z"),
            endsAt = Instant.parse("2027-01-23T07:45:00Z"),
            speakers = listOf(faithSpeaker, joseph),
            room = HALL_A,
            poll = null,
        )

    /** The closing talk on running models on the phone. */
    val onDeviceTalk =
        Session(
            id = SessionId("session-meetup-on-device-talk"),
            eventId = meetup.id,
            title = "Running models on the phone",
            description = "What fits on a phone, what does not, and how to tell the difference.",
            format = SessionFormat.Talk,
            startsAt = Instant.parse("2027-01-23T07:45:00Z"),
            endsAt = Instant.parse("2027-01-23T08:15:00Z"),
            speakers = listOf(joseph),
            room = HALL_A,
            poll = null,
        )

    /** The schedule of the January meetup, in start order. */
    val meetupSessions: List<Session> = listOf(openingTalk, teaBreak, testingPanel, onDeviceTalk)

    /** The one talk at the October 2026 meetup. Kept out of [meetupSessions], which is the January schedule. */
    val octoberTalk =
        Session(
            id = SessionId("session-nairobi-2026-10-architecture"),
            eventId = octoberEvent.id,
            title = "Architecture you can delete",
            description = "Keeping an architecture small enough to remove its parts.",
            format = SessionFormat.Talk,
            startsAt = Instant.parse("2026-10-24T06:15:00Z"),
            endsAt = Instant.parse("2026-10-24T06:40:00Z"),
            speakers = emptyList(),
            room = HALL_A,
            poll = null,
        )

    // Tickets

    /** The signed-in member's ticket for the January meetup. */
    val meTicket =
        Ticket(
            id = TicketId("ticket-njeri-meetup"),
            eventId = meetup.id,
            attendeeName = me.displayName,
            entryType = EntryType.General,
            hall = "Main hall",
            floor = "Ground floor",
            qrPayload = "kke254:ticket:njeri-meetup-M4XK7Q",
            shortCode = "M4XK7Q",
        )

    /** Brian's ticket for the January meetup, so the fixtures include another member's ticket. */
    val brianTicket =
        Ticket(
            id = TicketId("ticket-brian-meetup"),
            eventId = meetup.id,
            attendeeName = brian.displayName,
            entryType = EntryType.General,
            hall = "Main hall",
            floor = "Ground floor",
            qrPayload = "kke254:ticket:brian-meetup-B7R2KD",
            shortCode = "B7R2KD",
        )

    /** Every ticket in the fixtures. */
    val tickets: List<Ticket> = listOf(meTicket, brianTicket)
}
