package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkRow
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalksSection

internal data class MyTalksUiState(
    val offline: Boolean = false,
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

    data object RetryClicked : MyTalksEvent
}

internal sealed interface MyTalksEffect {
    data class Navigate(
        val key: NavKey,
    ) : MyTalksEffect
}
