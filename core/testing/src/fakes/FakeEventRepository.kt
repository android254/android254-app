package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * An in-memory [EventRepository]. Every read is public, so a guest sees the same events as a member.
 *
 * @param events the events to start with. Defaults to [Fixtures.events].
 * @param sessions the sessions to start with, across all events. Defaults to [Fixtures.meetupSessions].
 * @param chapters the chapters that [refresh] accepts. Defaults to [Fixtures.chapters].
 * @param conditions the conditions the reads and [refresh] honour. Defaults to a fast, healthy, online server.
 * @param clock the clock [observeNextEvent] compares event end times with. Defaults to the system clock.
 */
class FakeEventRepository(
    private val events: List<Event> = Fixtures.events,
    private val sessions: List<Session> = Fixtures.meetupSessions,
    private val chapters: List<Chapter> = Fixtures.chapters,
    private val conditions: FakeConditions = FakeConditions(),
    private val clock: Clock = Clock.System,
) : EventRepository {
    private val eventList = MutableStateFlow(events)
    private val removedEventIds = MutableStateFlow(emptySet<EventId>())

    fun addEvent(event: Event) {
        eventList.update { it + event }
    }

    fun removeEvent(id: EventId) {
        removedEventIds.update { it + id }
    }

    override fun observeEvents(
        chapterId: ChapterId,
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<Event>> {
        val fromInclusive = from.atStartOfDayIn(Eat)
        val toExclusive = to.plus(DatePeriod(days = 1)).atStartOfDayIn(Eat)
        return conditions.read(
            whenFailed = { emptyList() },
            source =
                combine(conditions.state, eventList) { conditionsState, events ->
                    eventsFor(conditionsState.eventDay, events)
                        .filter { it.chapterId == chapterId && it.startsAt >= fromInclusive && it.startsAt < toExclusive }
                        .sortedWith(compareBy({ it.startsAt }, { it.id.value }))
                },
        )
    }

    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(conditions.state, removedEventIds) { conditionsState, removed ->
                    eventsFor(conditionsState.eventDay, eventList.value)
                        .firstOrNull { it.id == id && it.id !in removed }
                        ?.let { event ->
                            DomainResult.Success(
                                if (conditionsState.eventCancelledDuringWrite == id) {
                                    event.copy(status = EventStatus.Cancelled)
                                } else {
                                    event
                                },
                            )
                        }
                        ?: DomainResult.Failure(DomainError.NotFound)
                },
        )

    override fun observeNextEvent(chapterId: ChapterId): Flow<DomainResult<Event?>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                flowOf(
                    DomainResult.Success(
                        eventList.value
                            .filter { it.chapterId == chapterId && it.status == EventStatus.Scheduled && it.endsAt > clock.now() }
                            .minByOrNull { it.startsAt },
                    ),
                ),
        )

    override fun observeSessions(eventId: EventId): Flow<List<Session>> =
        conditions.read(
            whenFailed = { emptyList() },
            source =
                flowOf(
                    sessions
                        .filter { it.eventId == eventId }
                        .sortedBy { it.startsAt },
                ),
        )

    override fun observeSession(id: SessionId): Flow<DomainResult<Session>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                flowOf(
                    sessions
                        .firstOrNull { it.id == id }
                        ?.let { DomainResult.Success(it) }
                        ?: DomainResult.Failure(DomainError.NotFound),
                ),
        )

    override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> =
        conditions.call {
            if (chapters.any { it.id == chapterId }) {
                DomainResult.Success(Unit)
            } else {
                DomainResult.Failure(DomainError.NotFound)
            }
        }

    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> =
        conditions.call {
            if (eventList.value.any { it.id == id && it.id !in removedEventIds.value }) {
                DomainResult.Success(true)
            } else {
                DomainResult.Failure(DomainError.NotFound)
            }
        }

    override suspend fun syncWith(synchronizer: Synchronizer): Boolean = true

    private fun eventsFor(
        scenario: EventDayScenario?,
        events: List<Event>,
    ): List<Event> {
        if (scenario == null) {
            return events
        }
        val now = clock.now()
        val target =
            events
                .filter { it.location is EventLocation.InPerson && it.status == EventStatus.Scheduled && it.endsAt > now }
                .minByOrNull { it.startsAt }
                ?: return events
        return events.map {
            if (it.id == target.id) {
                it.movedToToday(scenario, now)
            } else {
                it
            }
        }
    }

    private fun Event.movedToToday(
        scenario: EventDayScenario,
        now: Instant,
    ): Event {
        val dayStart = now.toEatDate().atStartOfDayIn(Eat)
        return when (scenario) {
            EventDayScenario.BeforeDoors -> {
                copy(doorsOpenAt = now + 1.hours, startsAt = now + 90.minutes, endsAt = now + 4.hours)
            }

            EventDayScenario.CheckInOpen -> {
                copy(doorsOpenAt = now - 30.minutes, startsAt = now - 15.minutes, endsAt = now + 3.hours)
            }

            EventDayScenario.CheckInClosed -> {
                val started = maxOf(now - 4.hours, dayStart)
                copy(doorsOpenAt = started, startsAt = started, endsAt = maxOf(now - 1.hours, dayStart))
            }
        }
    }
}
