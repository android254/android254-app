package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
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
    fun `observeNextEvent compares end times with the clock as it was when collected`() =
        runTest {
            var now = Fixtures.meetup.startsAt
            val clock =
                object : Clock {
                    override fun now(): Instant = now
                }
            val conditions = FakeConditions()
            val repository = FakeEventRepository(events = listOf(Fixtures.meetup), conditions = conditions, clock = clock)
            val seen = mutableListOf<DomainResult<Event?>>()
            backgroundScope.launch { repository.observeNextEvent(Fixtures.meetup.chapterId).toList(seen) }
            runCurrent()

            now = Fixtures.meetup.endsAt + 1.hours
            conditions.set(FakeConditionsState(offline = true))
            runCurrent()

            assertEquals(DomainResult.Success(Fixtures.meetup), seen.last())
            assertEquals(DomainResult.Success(null), repository.observeNextEvent(Fixtures.meetup.chapterId).first())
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
}
