package ke.kotlinke.android254.feature.home.impl.home

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeGreeting
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeMeetup
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeSession
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeTopic
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeUiState
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.TimeOfDay
import kotlin.time.Instant

internal object HomePreviewData {
    val callClosesAt: Instant = Instant.parse("2027-02-10T20:59:00Z")

    val meetup =
        HomeMeetup(
            eventId = "evt_jan",
            title = "January Android254 & Kotlin Meetup",
            startsAt = Instant.parse("2027-01-24T06:30:00Z"),
            venueName = "iHub Nairobi, Senteu Plaza",
            attendeeNames = listOf("Amani Kimani", "Faith Jeptoo", "Mwangi Waweru"),
            extraAttendees = 42,
            sessionCount = 4,
            rsvp = RsvpStatus.Going,
        )

    val session =
        HomeSession(
            eventId = "evt_jan",
            title = "Building Better Compose UIs for Large & Foldable Screens",
            startsAt = Instant.parse("2027-01-24T06:45:00Z"),
            endsAt = Instant.parse("2027-01-24T07:30:00Z"),
            speakerName = "Amani Kimani",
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
}
