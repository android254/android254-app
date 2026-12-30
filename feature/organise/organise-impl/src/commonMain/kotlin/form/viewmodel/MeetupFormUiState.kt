package ke.kotlinke.android254.feature.organise.impl.form.viewmodel

import ke.kotlinke.android254.core.domain.events.WifiInfo
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal const val TITLE_MIN = 3
internal const val TITLE_MAX = 120
internal const val DESCRIPTION_MAX = 5_000
internal const val TOPICS_MAX = 10
internal const val VENUE_NAME_MAX = 120
internal const val VENUE_ADDRESS_MAX = 300
internal const val VENUE_DIRECTIONS_MAX = 500
internal const val SEATS_MAX_DIGITS = 5
internal const val WIFI_NETWORK_MAX = 32
internal const val WIFI_PASSWORD_MAX = 63

internal enum class MeetupFormMode { New, Copy, Edit }

internal data class MeetupFormUiState(
    val mode: MeetupFormMode,
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val form: MeetupForm = MeetupForm(),
    val poster: MeetupPoster = MeetupPoster.None,
    val problems: Map<MeetupField, MeetupProblem> = emptyMap(),
    val chapters: List<MeetupChoice> = emptyList(),
    val venues: List<MeetupVenueChoice> = emptyList(),
    val topics: List<MeetupChoice> = emptyList(),
    val team: List<MeetupChoice> = emptyList(),
    val today: LocalDate,
    val picker: MeetupPicker? = null,
    val changed: Boolean = false,
    val saving: Boolean = false,
    val confirmDiscard: Boolean = false,
) {
    val canSave: Boolean get() = !loading && !failed && !saving && (changed || mode == MeetupFormMode.Copy)
}

internal data class MeetupForm(
    val title: String = "",
    val description: String = "",
    val chapterId: String? = null,
    val date: LocalDate? = null,
    val startsAt: LocalTime? = null,
    val endsAt: LocalTime? = null,
    val doorsOpenAt: LocalTime? = null,
    val online: Boolean = false,
    val joinUrl: String = "",
    val venue: MeetupVenue? = null,
    val venueName: String = "",
    val venueAddress: String = "",
    val venueDirections: String = "",
    val venueMapUrl: String = "",
    val wifiNetwork: String = "",
    val wifiPassword: String = "",
    val seats: String = "",
    val topicIds: Set<String> = emptySet(),
    val organiserIds: Set<String> = emptySet(),
)

internal sealed interface MeetupVenue {
    data class Saved(
        val id: String,
    ) : MeetupVenue

    data object Another : MeetupVenue
}

internal data class MeetupChoice(
    val id: String,
    val label: String,
)

internal data class MeetupVenueChoice(
    val id: String,
    val name: String,
    val address: String,
    val wifi: WifiInfo? = null,
)

internal sealed interface MeetupPoster {
    data object None : MeetupPoster

    data class Saved(
        val url: String,
    ) : MeetupPoster

    class Picked(
        val jpeg: ByteArray,
    ) : MeetupPoster
}

internal enum class MeetupField {
    Title,
    Description,
    Chapter,
    Date,
    Start,
    End,
    Doors,
    JoinUrl,
    Venue,
    VenueName,
    VenueAddress,
    VenueDirections,
    VenueMapUrl,
    WifiNetwork,
    WifiPassword,
    Seats,
    Topics,
    Organisers,
}

internal enum class MeetupProblem {
    TitleShort,
    DescriptionMissing,
    ChapterMissing,
    DateMissing,
    DatePassed,
    StartMissing,
    EndMissing,
    EndBeforeStart,
    DoorsAfterStart,
    LinkInvalid,
    VenueMissing,
    VenueNameMissing,
    VenueAddressMissing,
    WifiNetworkMissing,
    WifiPasswordMissing,
    SeatsInvalid,
    SeatsTaken,
    NotAccepted,
}

internal enum class MeetupPicker { Date, Start, End, Doors }

internal sealed interface MeetupFormEvent {
    data class TextChanged(
        val field: MeetupField,
        val text: String,
    ) : MeetupFormEvent

    data class ChapterClicked(
        val id: String,
    ) : MeetupFormEvent

    data class PlaceChanged(
        val online: Boolean,
    ) : MeetupFormEvent

    data class VenueClicked(
        val venue: MeetupVenue,
    ) : MeetupFormEvent

    data class TopicClicked(
        val id: String,
    ) : MeetupFormEvent

    data class OrganiserClicked(
        val id: String,
    ) : MeetupFormEvent

    data class PickerOpened(
        val picker: MeetupPicker,
    ) : MeetupFormEvent

    data object PickerDismissed : MeetupFormEvent

    data class DatePicked(
        val date: LocalDate,
    ) : MeetupFormEvent

    data class TimePicked(
        val time: LocalTime,
    ) : MeetupFormEvent

    data object DoorsCleared : MeetupFormEvent

    class PosterPicked(
        val jpeg: ByteArray?,
    ) : MeetupFormEvent

    data object PosterRemoved : MeetupFormEvent

    data object SaveClicked : MeetupFormEvent

    data object BackClicked : MeetupFormEvent

    data object DiscardConfirmed : MeetupFormEvent

    data object DiscardDismissed : MeetupFormEvent

    data object RetryClicked : MeetupFormEvent
}

internal sealed interface MeetupFormEffect {
    data object Close : MeetupFormEffect

    data class Saved(
        val eventId: String,
        val isNew: Boolean,
        val posterSaved: Boolean,
    ) : MeetupFormEffect

    data object CheckAnswers : MeetupFormEffect

    data class SaveFailed(
        val offline: Boolean,
    ) : MeetupFormEffect

    data object SaveRefused : MeetupFormEffect

    data object PosterUnreadable : MeetupFormEffect
}
