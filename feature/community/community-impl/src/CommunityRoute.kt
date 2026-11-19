package ke.kotlinke.android254.feature.community.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ke.kotlinke.android254.feature.community.api.CommunityTab
import org.koin.compose.getKoin

/** The Community root: connects the tabs Koin holds to [CommunityContent] and keeps the selected tab across rotation and process death. */
@Composable
fun CommunityRoute() {
    val koin = getKoin()
    val tabs = remember { orderedTabs(koin.getAll<CommunityTab>()) }
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val index = selectedIndex.coerceIn(0, tabs.lastIndex)
    val labels = tabs.map { it.label() }
    CommunityContent(
        tabLabels = labels,
        selectedIndex = index,
        onSelect = { selectedIndex = it },
        content = { tabs[index].Content() },
    )
}
