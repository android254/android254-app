package ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain

internal data class MyMeetupsUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val drafts: List<MeetupRow> = emptyList(),
    val upcoming: List<MeetupRow> = emptyList(),
    val earlier: List<MeetupRow> = emptyList(),
    val hasCalendar: Boolean = false,
)

internal data class MeetupRow(
    val id: String,
    val title: String,
    val month: String,
    val day: String,
    val timeOrYear: String,
    val venue: String?,
    val stage: EventStageDomain,
    val announced: Boolean,
    val goingCount: Int,
    val capacity: Int?,
)

internal sealed interface MyMeetupsEvent {
    data object Opened : MyMeetupsEvent

    data object RetryClicked : MyMeetupsEvent

    data object NewClicked : MyMeetupsEvent

    data class MeetupClicked(
        val id: String,
    ) : MyMeetupsEvent

    data object CopyCalendarClicked : MyMeetupsEvent
}

internal sealed interface MyMeetupsEffect {
    data class Navigate(
        val key: NavKey,
    ) : MyMeetupsEffect

    data object CalendarCopied : MyMeetupsEffect

    data object CalendarCopyFailed : MyMeetupsEffect

    data class RefreshFailed(
        val offline: Boolean,
    ) : MyMeetupsEffect
}
