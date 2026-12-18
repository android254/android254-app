package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FakeEventRepositoryTest {
    private fun Event.startingAt(
        newId: String,
        start: Instant,
        newChapterId: ChapterId = chapterId,
    ) = copy(id = EventId(newId), chapterId = newChapterId, doorsOpenAt = start, startsAt = start, endsAt = start + 2.hours)

    @Test
    fun `observeEvents by dates includes the first and last minute of the window and excludes a minute outside`() =
        runTest {
            val base = Fixtures.meetup
            val chapter = base.chapterId
            val before = base.startingAt("before", Instant.parse("2027-01-19T20:59:00Z"))
            val atFrom = base.startingAt("at-from", Instant.parse("2027-01-19T21:00:00Z"))
            val atTo = base.startingAt("at-to", Instant.parse("2027-01-21T20:59:00Z"))
            val after = base.startingAt("after", Instant.parse("2027-01-21T21:00:00Z"))
            val other = base.startingAt("other", Instant.parse("2027-01-20T09:00:00Z"), ChapterId("other-chapter"))
            val repository = FakeEventRepository(events = listOf(after, other, atTo, before, atFrom))

            val result = repository.observeEvents(chapter, LocalDate(2027, 1, 20), LocalDate(2027, 1, 21)).first()

            assertEquals(listOf(atFrom.id, atTo.id), result.map { it.id })
        }

    @Test
    fun `observeEvents by dates orders by start then ID`() =
        runTest {
            val base = Fixtures.meetup
            val start = Instant.parse("2027-01-20T09:00:00Z")
            val late = base.startingAt("a-late", start + 1.hours)
            val tieB = base.startingAt("b", start)
            val tieA = base.startingAt("a", start)
            val repository = FakeEventRepository(events = listOf(late, tieB, tieA))

            val result = repository.observeEvents(base.chapterId, LocalDate(2027, 1, 20), LocalDate(2027, 1, 20)).first()

            assertEquals(listOf(tieA.id, tieB.id, late.id), result.map { it.id })
        }

    @Test
    fun `observeEvent fails with NotFound for an unknown event`() =
        runTest {
            val repository = FakeEventRepository()

            val result = repository.observeEvent(EventId("event-unknown")).first()

            assertEquals(DomainResult.Failure(DomainError.NotFound), result)
        }

    @Test
    fun `observeEvent emits cancellation when an RSVP race cancels the event`() =
        runTest {
            val conditions = FakeConditions()
            val repository = FakeEventRepository(conditions = conditions)
            val observed = mutableListOf<DomainResult<ke.kotlinke.android254.core.domain.events.Event>>()
            backgroundScope.launch { repository.observeEvent(Fixtures.openEvent.id).take(2).toList(observed) }
            runCurrent()

            conditions.set(FakeConditionsState(rsvpScenario = ke.kotlinke.android254.core.testing.conditions.RsvpScenario.CancelledEventRace, eventCancelledDuringWrite = Fixtures.openEvent.id))
            runCurrent()

            assertEquals(EventStatus.Cancelled, (observed.last() as DomainResult.Success).value.status)
        }

    @Test
    fun `observeSessions lists the event's sessions in start order`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(Fixtures.meetupSessions, repository.observeSessions(Fixtures.meetup.id).first())
        }

    @Test
    fun `observeSession emits the session's topics, takeaways and resources`() =
        runTest {
            val repository = FakeEventRepository()

            val session = (repository.observeSession(Fixtures.openingTalk.id).first() as DomainResult.Success).value

            assertEquals(2, session.topics.size)
            assertEquals(3, session.takeaways.size)
            assertEquals(2, session.resources.count { it.url != null })
        }

    @Test
    fun `refresh succeeds`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(DomainResult.Success(Unit), repository.refresh(Fixtures.nairobi.id))
        }

    @Test
    fun `refresh fails with NotFound for a chapter the repository does not know`() =
        runTest {
            val repository = FakeEventRepository()

            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                repository.refresh(ChapterId("chapter-unknown")),
            )
        }

    @Test
    fun `refreshEvent succeeds for a known event`() =
        runTest {
            assertEquals(DomainResult.Success(true), FakeEventRepository().refreshEvent(Fixtures.meetup.id))
        }

    @Test
    fun `refreshEvent fails with NotFound for an unknown event`() =
        runTest {
            assertEquals(
                DomainResult.Failure(DomainError.NotFound),
                FakeEventRepository().refreshEvent(EventId("evt-unknown")),
            )
        }

    @Test
    fun `refreshEvent fails with Network while offline`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(DomainResult.Failure(DomainError.Network), repository.refreshEvent(Fixtures.meetup.id))
        }

    @Test
    fun `observeEvent emits the read failure while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.observeEvent(Fixtures.meetup.id).first(),
            )
        }

    @Test
    fun `observeSessions emits an empty list while a read failure is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(emptyList(), repository.observeSessions(Fixtures.meetup.id).first())
        }

    @Test
    fun `refresh fails with the write failure while one is set`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Forbidden),
                repository.refresh(Fixtures.nairobi.id),
            )
        }

    @Test
    fun `refresh fails with Network while offline, and reads keep serving the cache`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val repository = FakeEventRepository(conditions = conditions)

            assertEquals(
                DomainResult.Failure(DomainError.Network),
                repository.refresh(Fixtures.nairobi.id),
            )
            assertEquals(DomainResult.Success(Fixtures.meetup), repository.observeEvent(Fixtures.meetup.id).first())
        }

    private class FixedClock(
        private val instant: Instant,
    ) : Clock {
        override fun now(): Instant = instant
    }

    private val now = Instant.parse("2026-12-18T09:00:00Z")

    private fun repositoryFor(
        scenario: EventDayScenario?,
        at: Instant = now,
    ) = FakeEventRepository(
        conditions = FakeConditions(FakeConditionsState(eventDay = scenario)),
        clock = FixedClock(at),
    )

    private suspend fun FakeEventRepository.servedMeetup(): Event = (observeEvent(Fixtures.meetup.id).first() as DomainResult.Success).value

    @Test
    fun `event day off serves the event unchanged`() =
        runTest {
            assertEquals(Fixtures.meetup, repositoryFor(null).servedMeetup())
        }

    @Test
    fun `event day before doors moves the next event to today with doors in an hour`() =
        runTest {
            val served = repositoryFor(EventDayScenario.BeforeDoors).servedMeetup()

            assertEquals(now + 1.hours, served.doorsOpenAt)
            assertEquals(now + 90.minutes, served.startsAt)
            assertEquals(now + 4.hours, served.endsAt)
            assertEquals(Fixtures.meetup.copy(doorsOpenAt = served.doorsOpenAt, startsAt = served.startsAt, endsAt = served.endsAt), served)
        }

    @Test
    fun `event day check-in open has doors opened half an hour ago and ends in three hours`() =
        runTest {
            val served = repositoryFor(EventDayScenario.CheckInOpen).servedMeetup()

            assertEquals(now - 30.minutes, served.doorsOpenAt)
            assertEquals(now + 3.hours, served.endsAt)
        }

    @Test
    fun `event day check-in closed ended an hour ago`() =
        runTest {
            val served = repositoryFor(EventDayScenario.CheckInClosed).servedMeetup()

            assertEquals(now - 4.hours, served.startsAt)
            assertEquals(now - 1.hours, served.endsAt)
        }

    @Test
    fun `event day check-in closed stays within today in EAT just after midnight`() =
        runTest {
            val justAfterMidnight = Instant.parse("2026-12-17T21:30:00Z")
            val served = repositoryFor(EventDayScenario.CheckInClosed, justAfterMidnight).servedMeetup()
            val dayStart = Instant.parse("2026-12-17T21:00:00Z")

            assertEquals(dayStart, served.startsAt)
            assertEquals(dayStart, served.endsAt)
        }

    @Test
    fun `event day override reaches observeEvents in the window of today`() =
        runTest {
            val today = LocalDate(2026, 12, 18)
            val served =
                repositoryFor(EventDayScenario.CheckInOpen)
                    .observeEvents(Fixtures.nairobi.id, today, today)
                    .first()

            assertEquals(listOf(Fixtures.meetup.id), served.map { it.id })
            assertEquals(now + 3.hours, served.single().endsAt)
        }

    @Test
    fun `event day off leaves observeEvents without events today`() =
        runTest {
            val today = LocalDate(2026, 12, 18)

            assertEquals(emptyList(), repositoryFor(null).observeEvents(Fixtures.nairobi.id, today, today).first())
        }
}
