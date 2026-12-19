package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.calendar.CalendarService

class FakeCalendarService : CalendarService {
    private val events = mutableListOf<Event>()

    val added: List<Event>
        get() = events.toList()

    var failWith: DomainError? = null

    override suspend fun addEvent(event: Event): DomainResult<Boolean> {
        failWith?.let { return DomainResult.Failure(it) }
        events += event
        return DomainResult.Success(true)
    }
}
