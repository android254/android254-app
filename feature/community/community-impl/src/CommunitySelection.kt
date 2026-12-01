package ke.kotlinke.android254.feature.community.impl

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The selected Community tab, shared by [CommunityRoute] and [CommunityDetailPlaceholder]. They are separate panes of
 * one scene with no common ViewModel owner, so a Koin single holds the index for both.
 *
 * It survives rotation because it lives with the process. [CommunityRoute] also saves the index with the screen's saved
 * state and writes it back here after process death.
 */
internal class CommunitySelection {
    /** The selected tab's position in the ordered tabs. It starts at the first tab. */
    var index: Int by mutableIntStateOf(0)
        private set

    fun select(index: Int) {
        this.index = index
    }

    var requestedOrder: Int? by mutableStateOf(null)
        private set

    fun request(order: Int) {
        requestedOrder = order
    }

    fun clearRequest() {
        requestedOrder = null
    }

    /** [index] kept inside `0 until count`, so a tab that has gone doesn't leave a stale selection. */
    fun indexIn(count: Int): Int = index.coerceIn(0, (count - 1).coerceAtLeast(0))
}
