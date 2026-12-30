package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.events.SessionFormat
import kotlinx.datetime.LocalTime
import kotlin.time.Instant

internal data class AgendaUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val open: Boolean = true,
    val items: List<AgendaItem> = emptyList(),
    val changingId: String? = null,
    val removing: AgendaItem? = null,
    val breakForm: BreakForm? = null,
    val running: Boolean = false,
    val picked: Boolean = false,
    val nextUpId: String? = null,
    val timesForm: TimesForm? = null,
) {
    val live: AgendaItem? get() = items.firstOrNull { it.live }
    val waitingToStart: AgendaItem? get() = live.takeIf { !picked }
    val nextUp: AgendaItem? get() = items.firstOrNull { it.id == nextUpId }
}

internal data class AgendaItem(
    val id: String,
    val title: String,
    val time: String,
    val format: SessionFormat,
    val room: String?,
    val speakers: List<String>,
    val minutes: Int = 0,
    val canMoveUp: Boolean = false,
    val canMoveDown: Boolean = false,
    val canOpen: Boolean = true,
    val startsLater: Boolean = true,
    val breakFits: Boolean = false,
    val live: Boolean = false,
    val plannedForNow: Boolean = false,
    val canStart: Boolean = false,
    val canChangeTimes: Boolean = false,
) {
    val isBreak: Boolean get() = format == SessionFormat.Break
}

internal val BREAK_LENGTHS = listOf(5, 10, 15, 20, 30, 45, 60, 90)

internal const val BREAK_TITLE_MIN = 3
internal const val BREAK_TITLE_MAX = 120

internal data class BreakForm(
    val id: String? = null,
    val title: String,
    val minutes: Int = 15,
    val after: String? = null,
    val places: List<BreakPlace> = emptyList(),
    val saving: Boolean = false,
    val problem: BreakProblem? = null,
) {
    val lengths: List<Int> get() = (BREAK_LENGTHS + minutes).distinct().sorted()
    val canSave: Boolean get() = !saving && title.trim().length >= BREAK_TITLE_MIN
}

internal data class BreakPlace(
    val after: String?,
    val title: String?,
)

internal enum class BreakProblem { Offline, Failed, NotAccepted }

internal const val TIMES_STEP = 5
internal const val SHORTEST_MINUTES = 5

internal data class TimesForm(
    val id: String,
    val title: String,
    val starting: Boolean,
    val previousStartsAt: Instant,
    val previousEndsAt: Instant,
    val startsAt: Instant = previousStartsAt,
    val endsAt: Instant = previousEndsAt,
    val canMoveStart: Boolean = false,
    val moveLater: Boolean = true,
    val changes: List<TimeChange>? = null,
    val meetupEnds: String? = null,
    val saving: Boolean = false,
    val problem: TimesProblem? = null,
    val picker: TimesPicker? = null,
) {
    val minutes: Int get() = (endsAt - startsAt).inWholeMinutes.toInt()
    val edited: Boolean get() = startsAt != previousStartsAt || endsAt != previousEndsAt
    val loading: Boolean get() = changes == null && problem == null
    val canSave: Boolean get() = !saving && changes != null && problem == null && (starting || edited)
}

internal data class TimeChange(
    val title: String,
    val before: String,
    val after: String,
)

internal enum class TimesPicker { Start, End }

internal enum class TimesProblem { Offline, Failed, Overlap, NotAccepted, TooShort }

internal sealed interface AgendaEvent {
    data object Opened : AgendaEvent

    data object Paused : AgendaEvent

    data class StartClicked(
        val id: String,
    ) : AgendaEvent

    data object PlannedTimesClicked : AgendaEvent

    data class TimesClicked(
        val id: String,
    ) : AgendaEvent

    data class TimesChanged(
        val form: TimesForm,
    ) : AgendaEvent

    data class TimesPickerOpened(
        val picker: TimesPicker,
    ) : AgendaEvent

    data object TimesPickerDismissed : AgendaEvent

    data class TimePicked(
        val time: LocalTime,
    ) : AgendaEvent

    data object TimesSaveClicked : AgendaEvent

    data object TimesDismissed : AgendaEvent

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

    data class AddBreakClicked(
        val title: String,
    ) : AgendaEvent

    data class BreakChanged(
        val form: BreakForm,
    ) : AgendaEvent

    data object BreakSaveClicked : AgendaEvent

    data object BreakDismissed : AgendaEvent
}

internal sealed interface AgendaEffect {
    data class Navigate(
        val key: NavKey,
    ) : AgendaEffect

    data object Removed : AgendaEffect

    data object BreakSaved : AgendaEffect

    data class Started(
        val title: String,
    ) : AgendaEffect

    data object TimesSaved : AgendaEffect

    data object ChangeRefused : AgendaEffect

    data class ChangeFailed(
        val offline: Boolean,
    ) : AgendaEffect
}
