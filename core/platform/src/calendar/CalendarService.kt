package ke.kotlinke.android254.core.platform.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.result.DomainResult

interface CalendarService {
    suspend fun addEvent(event: Event): DomainResult<Boolean>
}
