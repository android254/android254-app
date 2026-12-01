package ke.kotlinke.android254.feature.home.impl.home

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterOption
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeChapterSheet
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeFollowOption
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
}
