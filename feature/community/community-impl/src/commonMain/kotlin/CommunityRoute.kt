package ke.kotlinke.android254.feature.community.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ke.kotlinke.android254.feature.community.api.CommunityTab
import org.koin.compose.getKoin
import org.koin.compose.koinInject

/**
 * The Community root: connects the tabs Koin holds to [CommunityContent]. The selected tab lives in [CommunitySelection]
 * so [CommunityDetailPlaceholder] can read it, and is also saved here so it survives process death.
 */
@Composable
fun CommunityRoute() {
    val koin = getKoin()
    val selection = koinInject<CommunitySelection>()
    val tabs = remember { orderedTabs(koin.getAll<CommunityTab>()) }
    var savedIndex by rememberSaveable { mutableIntStateOf(selection.index) }
    LaunchedEffect(savedIndex) { selection.select(savedIndex) }
    val requestedOrder = selection.requestedOrder
    LaunchedEffect(requestedOrder) {
        if (requestedOrder != null) {
            tabIndexForOrder(tabs, requestedOrder)?.let { savedIndex = it }
            selection.clearRequest()
        }
    }
    val index = savedIndex.coerceIn(0, tabs.lastIndex)
    val labels = tabs.map { it.label() }
    CommunityContent(
        tabLabels = labels,
        selectedIndex = index,
        onSelect = {
            savedIndex = it
            selection.select(it)
        },
        pageContent = { tabs[it].Content() },
    )
}
