package ke.kotlinke.android254.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.resources.Res
import ke.kotlinke.android254.resources.placeholder_back
import ke.kotlinke.android254.resources.placeholder_detail_title
import ke.kotlinke.android254.resources.placeholder_item_title
import ke.kotlinke.android254.resources.placeholder_open_detail
import ke.kotlinke.android254.resources.placeholder_open_sheet
import ke.kotlinke.android254.resources.placeholder_open_supporting
import ke.kotlinke.android254.resources.placeholder_root_body
import ke.kotlinke.android254.resources.placeholder_sheet_body
import ke.kotlinke.android254.resources.placeholder_sheet_close
import ke.kotlinke.android254.resources.placeholder_supporting_title
import ke.kotlinke.android254.resources.tab_community
import ke.kotlinke.android254.resources.tab_events
import ke.kotlinke.android254.resources.tab_home
import ke.kotlinke.android254.resources.tab_profile
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** How many items Events' list shows. */
private const val PLACEHOLDER_ITEM_COUNT = 10

/**
 * A tab's root screen: its name, and its actions. Only Community's root has a supporting pane. Reads the navigator, so
 * use [PlaceholderRootRoute].
 */
@Composable
fun PlaceholderRootRoute(tab: TopLevelDestination) {
    val navigator = LocalNavigator.current
    PlaceholderRootContent(
        title = stringResource(tab.labelResource()),
        onOpenDetail = { navigator.push(PlaceholderDetail(tab, 1)) },
        onOpenSheet = { navigator.push(PlaceholderSheet(tab)) },
        onOpenSupporting =
            if (tab == TopLevelDestination.Community) {
                { navigator.push(PlaceholderSupporting(tab)) }
            } else {
                null
            },
    )
}

/** Events' root: a list of placeholder items. Tapping one pushes its [PlaceholderItem]. */
@Composable
fun PlaceholderListRoute() {
    val navigator = LocalNavigator.current
    PlaceholderListContent(
        items = (1..PLACEHOLDER_ITEM_COUNT).toList(),
        onItemClick = { id -> navigator.push(PlaceholderItem(TopLevelDestination.Events, id)) },
        onOpenSheet = { navigator.push(PlaceholderSheet(TopLevelDestination.Events)) },
    )
}

/** A placeholder detail screen. Pushes the next depth and goes back through the navigator. */
@Composable
fun PlaceholderDetailRoute(key: PlaceholderDetail) {
    val navigator = LocalNavigator.current
    PlaceholderDetailContent(
        depth = key.depth,
        onOpenDetail = { navigator.push(PlaceholderDetail(key.tab, key.depth + 1)) },
        onBack = { navigator.goBack() },
    )
}

/** A placeholder item, shown as Events' detail. Goes back through the navigator. */
@Composable
fun PlaceholderItemRoute(key: PlaceholderItem) {
    val navigator = LocalNavigator.current
    PlaceholderItemContent(id = key.id, onBack = { navigator.goBack() })
}

/** The placeholder supporting pane beside Community's root. Goes back through the navigator. */
@Composable
fun PlaceholderSupportingRoute() {
    val navigator = LocalNavigator.current
    PlaceholderSupportingContent(onBack = { navigator.goBack() })
}

/** The placeholder sheet over a tab's root, named after that tab. Its close action goes back through the navigator. */
@Composable
fun PlaceholderSheetRoute(key: PlaceholderSheet) {
    val navigator = LocalNavigator.current
    PlaceholderSheetContent(
        tabName = stringResource(key.tab.labelResource()),
        onClose = { navigator.goBack() },
    )
}

/**
 * The stateless root screen. [title] is the tab's name. [onOpenDetail] and [onOpenSheet] are always shown, and
 * [onOpenSupporting] only when it's set.
 */
@Composable
fun PlaceholderRootContent(
    title: String,
    onOpenDetail: () -> Unit,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSupporting: (() -> Unit)? = null,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.placeholder_root_body, title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            text = stringResource(Res.string.placeholder_open_detail),
            onClick = onOpenDetail,
        )
        if (onOpenSupporting != null) {
            Button(
                text = stringResource(Res.string.placeholder_open_supporting),
                onClick = onOpenSupporting,
                style = ButtonStyle.Tonal,
            )
        }
        Button(
            text = stringResource(Res.string.placeholder_open_sheet),
            onClick = onOpenSheet,
            style = ButtonStyle.Outlined,
        )
    }
}

/** The stateless list root: an "Open sheet" action, then one row per item. [onItemClick] receives the item's id. */
@Composable
fun PlaceholderListContent(
    items: List<Int>,
    onItemClick: (Int) -> Unit,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    LazyColumn(modifier.fillMaxSize()) {
        item(key = "open_sheet") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.stackGap),
            ) {
                Button(
                    text = stringResource(Res.string.placeholder_open_sheet),
                    onClick = onOpenSheet,
                    style = ButtonStyle.Outlined,
                )
            }
        }
        items(items = items, key = { it }) { id ->
            ListItem(
                headline = stringResource(Res.string.placeholder_item_title, id),
                leading = { ListItemIcon(icon = Android254Icons.Event) },
                onClick = { onItemClick(id) },
            )
        }
    }
}

/** The stateless item detail: the item's number, and a back button. */
@Composable
fun PlaceholderItemContent(
    id: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderPaneContent(
        title = stringResource(Res.string.placeholder_item_title, id),
        onBack = onBack,
        modifier = modifier,
    )
}

/** The stateless supporting pane: its title, and a back button. */
@Composable
fun PlaceholderSupportingContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaceholderPaneContent(
        title = stringResource(Res.string.placeholder_supporting_title),
        onBack = onBack,
        modifier = modifier,
    )
}

/** The stateless sheet: a line naming [tabName], and a close button that calls [onClose]. */
@Composable
fun PlaceholderSheetContent(
    tabName: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxWidth()
            .padding(spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Text(
            text = stringResource(Res.string.placeholder_sheet_body, tabName),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(
            text = stringResource(Res.string.placeholder_sheet_close),
            onClick = onClose,
            style = ButtonStyle.Tonal,
        )
    }
}

/** A detail or pane with a back button and a header. Shared by the stateless item and supporting pane. */
@Composable
private fun PlaceholderPaneContent(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        IconButton(
            icon = Android254Icons.ArrowBack,
            contentDescription = stringResource(Res.string.placeholder_back),
            onClick = onBack,
        )
        SectionHeader(title = title)
    }
}

/** The stateless detail screen. It shows [depth], an action to open the next depth, and a back button. */
@Composable
fun PlaceholderDetailContent(
    depth: Int,
    onOpenDetail: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        IconButton(
            icon = Android254Icons.ArrowBack,
            contentDescription = stringResource(Res.string.placeholder_back),
            onClick = onBack,
        )
        SectionHeader(title = stringResource(Res.string.placeholder_detail_title, depth))
        Button(
            text = stringResource(Res.string.placeholder_open_detail),
            onClick = onOpenDetail,
        )
    }
}

/** Whether a root shows Community's supporting pane action. */
class PlaceholderRootPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(false, true)
}

/** The depths the detail preview shows: the first detail and a deeper one. */
class PlaceholderDepthPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(1, 3)
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderRootContentPreview(
    @PreviewParameter(PlaceholderRootPreviewProvider::class) withSupporting: Boolean,
) {
    val supporting: () -> Unit = {}
    ScreenPreviewWrapper {
        PlaceholderRootContent(
            title = "Community",
            onOpenDetail = {},
            onOpenSheet = {},
            onOpenSupporting =
                if (withSupporting) {
                    supporting
                } else {
                    null
                },
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderListContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderListContent(
            items = (1..PLACEHOLDER_ITEM_COUNT).toList(),
            onItemClick = {},
            onOpenSheet = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderDetailContentPreview(
    @PreviewParameter(PlaceholderDepthPreviewProvider::class) depth: Int,
) {
    ScreenPreviewWrapper {
        PlaceholderDetailContent(depth = depth, onOpenDetail = {}, onBack = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderItemContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderItemContent(id = 3, onBack = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderSupportingContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderSupportingContent(onBack = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderSheetContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderSheetContent(tabName = "Events", onClose = {})
    }
}

private fun TopLevelDestination.labelResource(): StringResource =
    when (this) {
        TopLevelDestination.Home -> Res.string.tab_home
        TopLevelDestination.Events -> Res.string.tab_events
        TopLevelDestination.Community -> Res.string.tab_community
        TopLevelDestination.Profile -> Res.string.tab_profile
    }
