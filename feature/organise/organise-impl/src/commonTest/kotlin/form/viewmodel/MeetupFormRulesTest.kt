package ke.kotlinke.android254.feature.organise.impl.form.viewmodel

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.organiser.models.EventPlaceDomain
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.fixtures.OrganiserFixtures
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MeetupFormRulesTest {
    private val now = Instant.parse("2027-01-10T09:00:00Z")

    private val complete =
        MeetupForm(
            title = "  Nairobi meetup  ",
            description = "Talks on Compose.",
            chapterId = "chapter-nairobi",
            date = LocalDate(2027, 3, 20),
            startsAt = LocalTime(9, 0),
            endsAt = LocalTime(12, 0),
            venue = MeetupVenue.Saved("venue-hub"),
        )

    @Test
    fun `a complete form has no problems`() {
        assertEquals(emptyMap(), complete.problems(now))
    }

    @Test
    fun `an empty form names every answer it needs`() {
        assertEquals(
            mapOf(
                MeetupField.Title to MeetupProblem.TitleShort,
                MeetupField.Description to MeetupProblem.DescriptionMissing,
                MeetupField.Chapter to MeetupProblem.ChapterMissing,
                MeetupField.Date to MeetupProblem.DateMissing,
                MeetupField.Start to MeetupProblem.StartMissing,
                MeetupField.End to MeetupProblem.EndMissing,
                MeetupField.Venue to MeetupProblem.VenueMissing,
            ),
            MeetupForm().problems(now),
        )
    }

    @Test
    fun `times must run doors, start, end`() {
        assertEquals(
            mapOf(
                MeetupField.End to MeetupProblem.EndBeforeStart,
                MeetupField.Doors to MeetupProblem.DoorsAfterStart,
            ),
            complete.copy(endsAt = LocalTime(9, 0), doorsOpenAt = LocalTime(9, 30)).problems(now),
        )
    }

    @Test
    fun `a meetup that would already be over is refused`() {
        assertEquals(
            mapOf(MeetupField.Date to MeetupProblem.DatePassed),
            complete.copy(date = LocalDate(2027, 1, 9)).problems(now),
        )
    }

    @Test
    fun `an online meetup needs a secure link and no venue`() {
        val online = complete.copy(online = true, venue = null)

        assertEquals(mapOf(MeetupField.JoinUrl to MeetupProblem.LinkInvalid), online.copy(joinUrl = "http://meet.example.com").problems(now))
        assertEquals(emptyMap(), online.copy(joinUrl = "https://meet.example.com/kotlin").problems(now))
    }

    @Test
    fun `a new venue needs a name and an address`() {
        assertEquals(
            mapOf(
                MeetupField.VenueName to MeetupProblem.VenueNameMissing,
                MeetupField.VenueAddress to MeetupProblem.VenueAddressMissing,
                MeetupField.VenueMapUrl to MeetupProblem.LinkInvalid,
            ),
            complete.copy(venue = MeetupVenue.Another, venueMapUrl = "maps").problems(now),
        )
    }

    @Test
    fun `seats can be left out but not be zero`() {
        assertEquals(mapOf(MeetupField.Seats to MeetupProblem.SeatsInvalid), complete.copy(seats = "0").problems(now))
        assertNull(complete.toDomain(copiedFrom = null)?.capacity)
    }

    @Test
    fun `the times are sent as Nairobi time`() {
        val sent = complete.toDomain(copiedFrom = null)

        assertEquals("Nairobi meetup", sent?.title)
        assertEquals(Instant.parse("2027-03-20T06:00:00Z"), sent?.startsAt)
        assertEquals(Instant.parse("2027-03-20T09:00:00Z"), sent?.endsAt)
        assertNull(sent?.doorsOpenAt)
        assertEquals(EventPlaceDomain.SavedVenue(VenueId("venue-hub")), sent?.place)
    }

    @Test
    fun `a saved meetup fills the form without listing the viewer as an organiser`() {
        val form = OrganiserFixtures.upcoming.toForm(Fixtures.me.id)
        val venue = (OrganiserFixtures.upcoming.location as EventLocation.InPerson).venue

        assertEquals(OrganiserFixtures.upcoming.title, form.title)
        assertEquals(LocalDate(2027, 1, 23), form.date)
        assertEquals(LocalTime(9, 0), form.startsAt)
        assertEquals(MeetupVenue.Saved(venue.id.value), form.venue)
        assertEquals(setOf(OrganiserFixtures.team[1].id.value), form.organiserIds)
        assertEquals(
            OrganiserFixtures.upcoming.topics
                .map { it.id.value }
                .toSet(),
            form.topicIds,
        )
    }
}
