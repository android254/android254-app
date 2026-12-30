package ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaItem

internal data class ManageMeetupUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val meetup: MeetupDetails? = null,
    val agenda: List<AgendaItem>? = null,
    val agendaFailed: Boolean = false,
    val confirming: MeetupAction? = null,
    val running: MeetupAction? = null,
)

internal data class MeetupDetails(
    val title: String,
    val description: String,
    val stage: EventStageDomain,
    val date: String,
    val time: String,
    val venue: String?,
    val goingCount: Int,
    val capacity: Int?,
    val posterUrl: String?,
    val topics: List<String>,
    val organisers: List<MeetupOrganiser>,
    val announcement: MeetupAnnouncement?,
    val canEdit: Boolean,
    val canCancel: Boolean,
    val canRemove: Boolean,
    val canRun: Boolean = true,
) {
    val nextAction: MeetupAction? get() =
        when {
            stage == EventStageDomain.Draft -> MeetupAction.Publish
            announcement?.canSend == true -> MeetupAction.Announce
            else -> null
        }
    val canWriteUpdate: Boolean get() = canRun && stage == EventStageDomain.Upcoming
    val canChangeAgenda: Boolean get() = canRun && (stage == EventStageDomain.Draft || stage == EventStageDomain.Upcoming)
}

internal data class MeetupOrganiser(
    val name: String,
    val avatarUrl: String?,
)

internal data class MeetupAnnouncement(
    val sent: Boolean,
    val canSend: Boolean,
    val day: String,
    val time: String,
)

internal enum class MeetupAction { Publish, Announce, Cancel, Remove }

internal sealed interface ManageMeetupEvent {
    data object Opened : ManageMeetupEvent

    data object RetryClicked : ManageMeetupEvent

    data object EditClicked : ManageMeetupEvent

    data object CopyClicked : ManageMeetupEvent

    data object ViewPageClicked : ManageMeetupEvent

    data object FeedbackClicked : ManageMeetupEvent

    data object UpdatesClicked : ManageMeetupEvent

    data object AgendaClicked : ManageMeetupEvent

    data class ActionClicked(
        val action: MeetupAction,
    ) : ManageMeetupEvent

    data object ActionConfirmed : ManageMeetupEvent

    data object ActionDismissed : ManageMeetupEvent
}

internal sealed interface ManageMeetupEffect {
    data class Navigate(
        val key: NavKey,
    ) : ManageMeetupEffect

    data object Published : ManageMeetupEffect

    data class Announced(
        val notifiedCount: Int,
    ) : ManageMeetupEffect

    data object Cancelled : ManageMeetupEffect

    data object Removed : ManageMeetupEffect

    data class ActionRefused(
        val action: MeetupAction,
    ) : ManageMeetupEffect

    data class ActionFailed(
        val offline: Boolean,
    ) : ManageMeetupEffect

    data class RefreshFailed(
        val offline: Boolean,
    ) : ManageMeetupEffect
}
