package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.events.Event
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
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Clock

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
    override fun observeEvents(chapterId: ChapterId): Flow<PagingData<Event>> =
        conditions.pager(
            items = {
                events
                    .filter { it.chapterId == chapterId }
                    .sortedBy { it.startsAt }
            },
        )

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
                flowOf(
                    events
                        .filter { it.chapterId == chapterId && it.startsAt >= fromInclusive && it.startsAt < toExclusive }
                        .sortedWith(compareBy({ it.startsAt }, { it.id.value })),
                ),
        )
    }

    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                conditions.state.map { conditionsState ->
                    events
                        .firstOrNull { it.id == id }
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
                        events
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
            if (events.any { it.id == id }) {
                DomainResult.Success(true)
            } else {
                DomainResult.Failure(DomainError.NotFound)
            }
        }

    override suspend fun syncWith(synchronizer: Synchronizer): Boolean = true
}
