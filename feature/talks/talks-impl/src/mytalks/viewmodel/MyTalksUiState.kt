package ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkRow
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalksSection
import kotlin.time.Instant

internal data class MyTalksUiState(
    val callClosed: Boolean = false,
    val offline: Boolean = false,
    val closesAt: Instant = CallForSpeakers.closesAt,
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
