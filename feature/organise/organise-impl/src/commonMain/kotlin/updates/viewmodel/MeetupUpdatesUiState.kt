package ke.kotlinke.android254.feature.organise.impl.updates.viewmodel

internal data class MeetupUpdatesUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val audienceCount: Int = 0,
    val sent: List<SentUpdate> = emptyList(),
    val text: String = "",
    val confirming: Boolean = false,
    val sending: Boolean = false,
) {
    val canSend: Boolean get() = text.isNotBlank() && !sending
}

internal data class SentUpdate(
    val id: String,
    val text: String,
    val sentAt: String,
)

internal sealed interface MeetupUpdatesEvent {
    data object Opened : MeetupUpdatesEvent

    data object RetryClicked : MeetupUpdatesEvent

    data class TextChanged(
        val text: String,
    ) : MeetupUpdatesEvent

    data object SendClicked : MeetupUpdatesEvent

    data object SendConfirmed : MeetupUpdatesEvent

    data object SendDismissed : MeetupUpdatesEvent
}

internal sealed interface MeetupUpdatesEffect {
    data class Sent(
        val notifiedCount: Int,
    ) : MeetupUpdatesEffect

    data object SendRefused : MeetupUpdatesEffect

    data class SendFailed(
        val offline: Boolean,
    ) : MeetupUpdatesEffect
}
