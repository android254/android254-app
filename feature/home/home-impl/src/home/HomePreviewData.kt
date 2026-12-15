package ke.kotlinke.android254.feature.home.impl.home

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeAgendaItem
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterOption
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterSheet
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEventDay
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeFollowOption
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeGreeting
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeHost
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeMeetup
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeSession
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeTicket
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeTopic
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeUiState
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeVenue
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeWifi
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.TimeOfDay
import kotlin.time.Instant

private const val EVENT_ID = "evt_jan"
private const val AMANI = "Amani Kimani"
private val TALK_CHANGE: Instant = Instant.parse("2027-01-24T06:45:00Z")

internal object HomePreviewData {
    val callClosesAt: Instant = Instant.parse("2027-02-10T20:59:00Z")

    val meetup =
        HomeMeetup(
            eventId = EVENT_ID,
            title = "January Android254 & Kotlin Meetup",
            startsAt = Instant.parse("2027-01-24T06:30:00Z"),
            venueName = "iHub Nairobi, Senteu Plaza",
            attendeeNames = listOf(AMANI, "Faith Jeptoo", "Mwangi Waweru"),
            extraAttendees = 42,
            sessionCount = 4,
            rsvp = RsvpStatus.Going,
        )

    val session =
        HomeSession(
            eventId = EVENT_ID,
            title = "Building Better Compose UIs for Large & Foldable Screens",
            startsAt = TALK_CHANGE,
            endsAt = Instant.parse("2027-01-24T07:30:00Z"),
            speakerName = AMANI,
            speakerHeadline = "Android GDE",
        )

    val topics =
        listOf(
            HomeTopic("Jetpack Compose", 12),
            HomeTopic("Coroutines", 8),
            HomeTopic("KMP", 7),
            HomeTopic("Architecture", 5),
        )

    val state =
        HomeUiState(
            loading = false,
            chapterName = "Nairobi",
            greeting = HomeGreeting(TimeOfDay.Morning, "Zawadi"),
            nextMeetup = meetup,
            openingSession = session,
            openRoles = 48,
            callForSpeakersClosesAt = callClosesAt,
            trendingTopics = topics,
        )

    val chapterSheet =
        HomeChapterSheet(
            homeChapters =
                listOf(
                    HomeChapterOption("chp_nairobi", "Nairobi", 1240, Instant.parse("2027-01-24T06:30:00Z"), selected = true),
                    HomeChapterOption("chp_mombasa", "Mombasa", 310, Instant.parse("2027-02-07T06:30:00Z"), selected = false),
                    HomeChapterOption("chp_kisumu", "Kisumu", 140, nextMeetupAt = null, selected = false),
                ),
            followChapters =
                listOf(
                    HomeFollowOption("chp_kampala", "Kampala", 520, following = true),
                    HomeFollowOption("chp_kigali", "Kigali", 210, following = false),
                    HomeFollowOption("chp_online", "Online only", 1, following = false),
                ),
            single = false,
        )

    val singleChapterSheet =
        HomeChapterSheet(
            homeChapters = chapterSheet.homeChapters.take(1),
            followChapters = emptyList(),
            single = true,
        )

    val eventDay =
        HomeEventDay(
            eventId = EVENT_ID,
            doorsOpenAt = Instant.parse("2027-01-24T05:30:00Z"),
            ticket =
                HomeTicket(
                    attendeeName = "Njeri Kamau",
                    qrPayload = "android254-ticket-preview",
                    hall = "Main Hall",
                    floor = "Ground floor",
                ),
            now =
                HomeAgendaItem(
                    sessionId = "ses_compose",
                    title = "Building Better Compose UIs for Large & Foldable Screens",
                    startsAt = Instant.parse("2027-01-24T06:15:00Z"),
                    endsAt = TALK_CHANGE,
                    speakerNames = listOf(AMANI),
                    opens = true,
                ),
            next =
                HomeAgendaItem(
                    sessionId = "ses_talk",
                    title = "Kotlin Multiplatform in Production",
                    startsAt = TALK_CHANGE,
                    endsAt = Instant.parse("2027-01-24T07:15:00Z"),
                    speakerNames = listOf("Amina Yusuf"),
                    opens = true,
                ),
            venue =
                HomeVenue(
                    name = "iHub Nairobi",
                    address = "Senteu Plaza, Galana Road, Kilimani",
                    directions = "Take the lift to the 2nd floor. Reception will point you to the hall.",
                    mapUrl = "https://maps.example.com/ihub",
                    wifi = HomeWifi(network = "Hub-Guest", password = "welcome-254"),
                ),
            host =
                HomeHost(
                    name = "iHub Nairobi",
                    description = "Venue partner · Gold sponsor",
                    logoUrl = "https://example.com/ihub.png",
                    websiteUrl = "https://example.com",
                ),
        )

    val eventDayBare =
        eventDay.copy(
            next = eventDay.next?.copy(sessionId = "ses_break", title = "Break", speakerNames = emptyList(), opens = false),
            venue = eventDay.venue.copy(directions = null, mapUrl = null, wifi = null),
            host = eventDay.host?.copy(description = null),
        )
}
