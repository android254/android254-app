package ke.kotlinke.android254.feature.events.impl.ticket.viewmodel

import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.events.Event

sealed interface TicketUiState {
    data object Loading : TicketUiState

    data object NoTicket : TicketUiState

    data class Error(
        val offline: Boolean,
    ) : TicketUiState

    data class Content(
        val ticket: Ticket,
        val event: Event,
        val today: Boolean,
        val offline: Boolean = false,
    ) : TicketUiState
}

sealed interface TicketEvent {
    data object Retry : TicketEvent

    data object Resumed : TicketEvent

    data object Paused : TicketEvent
}

sealed interface TicketEffect {
    data class Welcome(
        val firstName: String,
        val eventTitle: String,
    ) : TicketEffect
}
