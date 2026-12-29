package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkRow
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalksSection

internal data class MyTalksUiState(
    val offline: Boolean = false,
    val confirmingDelete: TalkToDelete? = null,
    val deletingIds: Set<String> = emptySet(),
)

internal data class TalkToDelete(
    val id: String,
    val title: String,
    val submitted: Boolean,
)

internal sealed interface MyTalksItem {
    data class Header(
        val section: MyTalksSection,
    ) : MyTalksItem

    data class Row(
        val row: MyTalkRow,
        val section: MyTalksSection,
    ) : MyTalksItem
}

internal sealed interface MyTalksEvent {
    data object StartNewTalkClicked : MyTalksEvent

    data class RowClicked(
        val id: String,
        val opensForm: Boolean,
    ) : MyTalksEvent

    data class EditClicked(
        val id: String,
    ) : MyTalksEvent

    data class DeleteClicked(
        val talk: TalkToDelete,
    ) : MyTalksEvent

    data object DeleteConfirmed : MyTalksEvent

    data object DeleteDismissed : MyTalksEvent

    data object RetryClicked : MyTalksEvent
}

internal sealed interface MyTalksEffect {
    data class Navigate(
        val key: NavKey,
    ) : MyTalksEffect

    data class ShowToast(
        val message: MyTalksMessage,
    ) : MyTalksEffect
}

internal enum class MyTalksMessage { Deleted, DeleteFailed, ServerFailed, DeleteRefused }
