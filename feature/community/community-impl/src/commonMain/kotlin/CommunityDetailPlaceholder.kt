package ke.kotlinke.android254.feature.community.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import ke.kotlinke.android254.feature.community.api.CommunityTab
import org.koin.compose.getKoin
import org.koin.compose.koinInject

/** The Community root's detail placeholder: the selected tab's own [CommunityTab.DetailPlaceholder]. */
@Composable
fun CommunityDetailPlaceholder() {
    val koin = getKoin()
    val selection = koinInject<CommunitySelection>()
    val tabs = remember { orderedTabs(koin.getAll<CommunityTab>()) }
    tabs.getOrNull(selection.indexIn(tabs.size))?.DetailPlaceholder()
}
