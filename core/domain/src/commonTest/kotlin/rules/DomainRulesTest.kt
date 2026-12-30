package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class DomainRulesTest {
    private val start = Instant.parse("2027-01-22T10:00:00Z")
    private val end = Instant.parse("2027-01-22T14:00:00Z")

    @Test
    fun `exactly 15 percent of seats left is available`() {
        assertEquals(SeatStatus.Available(15), seatStatus(event(capacity = 100, goingCount = 85)))
    }

    @Test
    fun `just under 15 percent of seats left is few left`() {
        assertEquals(SeatStatus.FewLeft(14), seatStatus(event(capacity = 100, goingCount = 86)))
    }

    @Test
    fun `one seat left is few left`() {
        assertEquals(SeatStatus.FewLeft(1), seatStatus(event(capacity = 100, goingCount = 99)))
    }

    @Test
    fun `zero seats left is full`() {
        assertEquals(SeatStatus.Full, seatStatus(event(capacity = 100, goingCount = 100)))
    }

    @Test
    fun `more members going than seats is full`() {
        assertEquals(SeatStatus.Full, seatStatus(event(capacity = 100, goingCount = 120)))
    }

    @Test
    fun `an event with no capacity is full`() {
        assertEquals(SeatStatus.Full, seatStatus(event(capacity = 0, goingCount = 0)))
    }

    @Test
    fun `an event with no capacity has unlimited seats`() {
        assertEquals(SeatStatus.Unlimited, seatStatus(event(capacity = null, goingCount = 500)))
    }

    @Test
    fun `seats left come from the going count and not the loaded attendees`() {
        val loaded = List(3) { MemberSummary(MemberId("mem_$it"), "Member $it", "member$it", null, emptyList()) }

        assertEquals(SeatStatus.Available(15), seatStatus(event(capacity = 100, goingCount = 85, loaded = loaded)))
    }

    @Test
    fun `an event before its start is upcoming`() {
        assertEquals(Phase.Upcoming, eventPhase(event(), start - 1.seconds))
    }

    @Test
    fun `an event at its start is live`() {
        assertEquals(Phase.Live, eventPhase(event(), start))
    }

    @Test
    fun `an event one second before its end is live`() {
        assertEquals(Phase.Live, eventPhase(event(), end - 1.seconds))
    }

    @Test
    fun `an event at its end is ended`() {
        assertEquals(Phase.Ended, eventPhase(event(), end))
    }

    @Test
    fun `a cancelled event is cancelled whatever the time`() {
        val cancelled = event(status = EventStatus.Cancelled)

        assertEquals(Phase.Cancelled, eventPhase(cancelled, start - 1.seconds))
        assertEquals(Phase.Cancelled, eventPhase(cancelled, start))
        assertEquals(Phase.Cancelled, eventPhase(cancelled, end))
    }

    @Test
    fun `a session before its start is upcoming`() {
        assertEquals(Phase.Upcoming, sessionPhase(session(), start - 1.seconds))
    }

    @Test
    fun `a session at its start is live`() {
        assertEquals(Phase.Live, sessionPhase(session(), start))
    }

    @Test
    fun `a session one second before its end is live`() {
        assertEquals(Phase.Live, sessionPhase(session(), end - 1.seconds))
    }

    @Test
    fun `a session at its end is ended`() {
        assertEquals(Phase.Ended, sessionPhase(session(), end))
    }

    @Test
    fun `what an organiser picked wins over the planned times`() {
        assertEquals(Phase.Live, sessionPhase(session().copy(pickedPhase = Phase.Live), start - 1.seconds))
        assertEquals(Phase.Live, sessionPhase(session().copy(pickedPhase = Phase.Live), end))
        assertEquals(Phase.Upcoming, sessionPhase(session().copy(pickedPhase = Phase.Upcoming), start))
    }

    @Test
    fun `a pick doesn't last past its own day`() {
        assertEquals(Phase.Ended, sessionPhase(session().copy(pickedPhase = Phase.Live), end + 1.days))
        assertEquals(Phase.Upcoming, sessionPhase(session().copy(pickedPhase = Phase.Ended), start - 1.days))
    }

    @Test
    fun `the instant before midnight EAT on the day before is not event day`() {
        assertFalse(isEventDay(event(), Instant.parse("2027-01-21T20:59:59Z")))
    }

    @Test
    fun `midnight EAT at the start of the event day is event day`() {
        assertTrue(isEventDay(event(), Instant.parse("2027-01-21T21:00:00Z")))
    }

    @Test
    fun `the last second of the event day in EAT is event day`() {
        assertTrue(isEventDay(event(), Instant.parse("2027-01-22T20:59:59Z")))
    }

    @Test
    fun `midnight EAT the day after is not event day`() {
        assertFalse(isEventDay(event(), Instant.parse("2027-01-22T21:00:00Z")))
    }

    @Test
    fun `the second day of a two-day event is event day`() {
        assertTrue(isEventDay(twoDayEvent(), Instant.parse("2027-01-23T06:00:00Z")))
    }

    @Test
    fun `the last second of the second day of a two-day event is event day`() {
        assertTrue(isEventDay(twoDayEvent(), Instant.parse("2027-01-23T20:59:59Z")))
    }

    @Test
    fun `midnight EAT the day after a two-day event is not event day`() {
        assertFalse(isEventDay(twoDayEvent(), Instant.parse("2027-01-23T21:00:00Z")))
    }

    @Test
    fun `an open job is open before its closing time`() {
        assertEquals(JobStatus.Open, jobStatus(job(closesAt = end), end - 1.seconds))
    }

    @Test
    fun `a job is closed at its closing time`() {
        assertEquals(JobStatus.Closed, jobStatus(job(closesAt = end), end))
    }

    @Test
    fun `a job is closed after its closing time`() {
        assertEquals(JobStatus.Closed, jobStatus(job(closesAt = end), end + 1.seconds))
    }

    @Test
    fun `a job with no closing time is open`() {
        assertEquals(JobStatus.Open, jobStatus(job(closesAt = null), end + 1.seconds))
    }

    @Test
    fun `a job already marked closed is closed before its closing time`() {
        assertEquals(JobStatus.Closed, jobStatus(job(status = JobStatus.Closed, closesAt = end), start))
    }

    private fun job(
        status: JobStatus = JobStatus.Open,
        closesAt: Instant?,
    ) = Job(
        id = JobId("job_12"),
        title = "Android engineer",
        company = "Kasha Health",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkMode.Hybrid,
        placement = JobPlacement.Standard,
        salaryRange = null,
        status = status,
        postedAt = start,
        closesAt = closesAt,
        applyUrl = "https://example.com/apply",
        description = "Build the Android app.",
        topics = CappedList(items = emptyList<Topic>(), totalCount = 0),
        employmentType = EmploymentType.FullTime,
        seniority = null,
        responsibilities = emptyList(),
        companyAbout = null,
    )

    private fun twoDayEvent() = event(endsAt = Instant.parse("2027-01-23T14:00:00Z"))

    private fun event(
        capacity: Int? = 100,
        goingCount: Int = 0,
        loaded: List<MemberSummary> = emptyList(),
        status: EventStatus = EventStatus.Scheduled,
        endsAt: Instant = end,
    ) = Event(
        id = EventId("evt_2701"),
        chapterId = ChapterId("chp_nairobi"),
        title = "Android254 January meetup",
        description = "Compose, coroutines and a lightning round.",
        startsAt = start,
        endsAt = endsAt,
        doorsOpenAt = start,
        location =
            EventLocation.InPerson(
                venue =
                    Venue(
                        id = VenueId("ven_01"),
                        name = "Kasha Hub",
                        address = "Westlands, Nairobi",
                        directions = null,
                        wifi = null,
                        mapUrl = null,
                    ),
            ),
        capacity = capacity,
        attendees = CappedList(items = loaded, totalCount = goingCount),
        sessionCount = 6,
        status = status,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    private fun session() =
        Session(
            id = SessionId("ses_01"),
            eventId = EventId("evt_2701"),
            title = "Compose state without tears",
            description = "Where state lives and why.",
            format = SessionFormat.Talk,
            startsAt = start,
            endsAt = end,
            speakers = emptyList(),
            room = "Hall A",
            poll = null,
        )
}
