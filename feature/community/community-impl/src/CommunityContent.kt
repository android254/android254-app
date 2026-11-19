package ke.kotlinke.android254.feature.community.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.AppLogo
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TabRow
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * The Community root without its tabs' state: a top bar with the app logo and "Community", the [TabRow], and a
 * horizontal pager with one page per tab. [pageContent] renders the page at an index.
 *
 * Tapping a tab scrolls the pager to it (snapping under reduce motion), and swiping the pager calls [onSelect] with the
 * page it settles on. [selectedIndex] changing from outside also scrolls the pager. Nested horizontal scrollables, such
 * as a filter chip row, scroll first and hand over to the pager at their ends. The tab row shows only when there are
 * two or more tabs, because a lone tab has nothing to switch to.
 */
@Composable
internal fun CommunityContent(
    tabLabels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    pageContent: @Composable (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = selectedIndex) { tabLabels.size }
    val reduceMotion = Android254Theme.reduceMotion
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // Tab tap or outside change → scroll the pager. Snap under reduce motion. A pager that already rests on the
    // selected page is left alone, so a swipe that just reported it doesn't scroll back.
    LaunchedEffect(selectedIndex) {
        if (pagerState.settledPage != selectedIndex) {
            if (reduceMotion) {
                pagerState.scrollToPage(selectedIndex)
            } else {
                pagerState.animateScrollToPage(selectedIndex)
            }
        }
    }

    // Swipe settles → report the page. settledPage (not currentPage) changes only once a scroll lands, so a tap two
    // tabs away doesn't report the page the pager passes through on the way.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page != currentSelectedIndex) {
                currentOnSelect(page)
            }
        }
    }

    Android254Scaffold(
        modifier = modifier,
        topBar = { CommunityTopBar() },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (tabLabels.size >= 2) {
                TabRow(tabs = tabLabels, selectedIndex = selectedIndex, onSelect = onSelect)
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { it },
                ) { page ->
                    pageContent(page)
                }
            }
        }
    }
}

/** The app logo and the Community title, with no navigation icon. */
@Composable
private fun CommunityTopBar() {
    val spacing = Android254Theme.spacing
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Android254Theme.sizes.topBarHeight)
            .padding(horizontal = spacing.screenMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        AppLogo()
        Text(
            text = stringResource(Android254Strings.TabCommunity),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Tab labels for the previews: two fake tabs, or one. */
private class CommunityTabLabelsProvider : PreviewParameterProvider<List<String>> {
    override val values: Sequence<List<String>> =
        sequenceOf(listOf("Jobs", "People"), listOf("People"))
}

@Android254ScreenPreviews
@Composable
private fun CommunityContentPreview(
    @PreviewParameter(CommunityTabLabelsProvider::class) labels: List<String>,
) {
    ScreenPreviewWrapper {
        CommunityContent(
            tabLabels = labels,
            selectedIndex = 0,
            onSelect = {},
            pageContent = { index ->
                StateMessage(
                    type = StateMessageType.Empty,
                    title = "${labels[index]} content",
                    body = "A fake tab for the preview.",
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}
