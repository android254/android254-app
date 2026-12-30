package ke.kotlinke.android254.feature.organise.impl.session.viewmodel

import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.organiser.models.SessionSpeakerDomain
import kotlinx.datetime.LocalTime

internal const val SESSION_TITLE_MIN = 3
internal const val SESSION_TITLE_MAX = 120
internal const val SESSION_DESCRIPTION_MAX = 5_000
internal const val SESSION_ROOM_MAX = 60
internal const val SESSION_SPEAKERS_MAX = 10
internal const val SPEAKER_NAME_MAX = 80
internal const val SPEAKER_QUERY_MIN = 2

internal data class SessionFormUiState(
    val isNew: Boolean,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val form: SessionForm = SessionForm(),
    val opensAt: String = "",
    val endsAt: String = "",
    val problems: Map<SessionField, SessionProblem> = emptyMap(),
    val picker: SessionPicker? = null,
    val addingSpeaker: Boolean = false,
    val speakerQuery: String = "",
    val changed: Boolean = false,
    val saving: Boolean = false,
    val confirmDiscard: Boolean = false,
) {
    val canSave: Boolean get() = !loading && !failed && !saving && changed
    val canAddSpeaker: Boolean get() = form.speakers.size < SESSION_SPEAKERS_MAX
}

internal data class SessionForm(
    val title: String = "",
    val description: String = "",
    val format: SessionFormat = SessionFormat.Talk,
    val startsAt: LocalTime? = null,
    val endsAt: LocalTime? = null,
    val room: String = "",
    val speakers: List<SessionSpeaker> = emptyList(),
)

internal data class SessionSpeaker(
    val name: String,
    val source: SessionSpeakerDomain,
)

internal enum class SessionField { Title, Description, Format, Start, End, Room, Speakers }

internal sealed interface SessionProblem {
    data object TitleShort : SessionProblem

    data object StartMissing : SessionProblem

    data object EndMissing : SessionProblem

    data object EndBeforeStart : SessionProblem

    data object TooShort : SessionProblem

    data object OutsideMeetup : SessionProblem

    data class Overlap(
        val title: String,
        val startsAt: String,
        val endsAt: String,
    ) : SessionProblem

    data object OverlapOther : SessionProblem

    data object NotAccepted : SessionProblem
}

internal enum class SessionPicker { Start, End }

internal sealed interface SessionFormEvent {
    data class TextChanged(
        val field: SessionField,
        val text: String,
    ) : SessionFormEvent

    data class FormatClicked(
        val format: SessionFormat,
    ) : SessionFormEvent

    data class PickerOpened(
        val picker: SessionPicker,
    ) : SessionFormEvent

    data object PickerDismissed : SessionFormEvent

    data class TimePicked(
        val time: LocalTime,
    ) : SessionFormEvent

    data object SpeakerSheetOpened : SessionFormEvent

    data object SpeakerSheetClosed : SessionFormEvent

    data class SpeakerQueryChanged(
        val query: String,
    ) : SessionFormEvent

    data class SpeakerPicked(
        val speaker: SessionSpeaker,
    ) : SessionFormEvent

    data class SpeakerRemoved(
        val speaker: SessionSpeaker,
    ) : SessionFormEvent

    data object SaveClicked : SessionFormEvent

    data object BackClicked : SessionFormEvent

    data object DiscardConfirmed : SessionFormEvent

    data object DiscardDismissed : SessionFormEvent

    data object RetryClicked : SessionFormEvent
}

internal sealed interface SessionFormEffect {
    data object Close : SessionFormEffect

    data class Saved(
        val isNew: Boolean,
    ) : SessionFormEffect

    data object CheckAnswers : SessionFormEffect

    data object SaveRefused : SessionFormEffect

    data class SaveFailed(
        val offline: Boolean,
    ) : SessionFormEffect
}
