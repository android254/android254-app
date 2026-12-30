package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.events.SessionFormat

internal data class AgendaUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val open: Boolean = true,
    val items: List<AgendaItem> = emptyList(),
    val changingId: String? = null,
    val removing: AgendaItem? = null,
)

internal data class AgendaItem(
    val id: String,
    val title: String,
    val time: String,
    val format: SessionFormat,
    val room: String?,
    val speakers: List<String>,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
)

internal sealed interface AgendaEvent {
    data object Opened : AgendaEvent

    data object RetryClicked : AgendaEvent

    data object AddClicked : AgendaEvent

    data class ItemClicked(
        val id: String,
    ) : AgendaEvent

    data class MoveUpClicked(
        val id: String,
    ) : AgendaEvent

    data class MoveDownClicked(
        val id: String,
    ) : AgendaEvent

    data class RemoveClicked(
        val id: String,
    ) : AgendaEvent

    data object RemoveConfirmed : AgendaEvent

    data object RemoveDismissed : AgendaEvent
}

internal sealed interface AgendaEffect {
    data class Navigate(
        val key: NavKey,
    ) : AgendaEffect

    data object Removed : AgendaEffect

    data object ChangeRefused : AgendaEffect

    data class ChangeFailed(
        val offline: Boolean,
    ) : AgendaEffect
}
