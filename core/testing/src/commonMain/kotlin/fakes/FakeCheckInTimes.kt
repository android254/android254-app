package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.ids.TicketId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

class FakeCheckInTimes {
    private val times = MutableStateFlow<Map<TicketId, Instant>>(emptyMap())
    val state: StateFlow<Map<TicketId, Instant>> = times.asStateFlow()

    fun record(
        ticketId: TicketId,
        at: Instant,
    ) {
        times.update { it + (ticketId to at) }
    }

    fun remove(ticketId: TicketId) {
        times.update { it - ticketId }
    }
}
