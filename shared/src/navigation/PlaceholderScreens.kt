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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.di.BuildFlags
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * A tab's root screen: its name, and its actions. Only Community's root has a supporting pane. Reads the navigator, so
 * use [PlaceholderRootRoute].
 */
@Composable
fun PlaceholderRootRoute(tab: TopLevelDestination) {
    val buildFlags = koinInject<BuildFlags>()
    val viewModel: PlaceholderRootViewModel = viewModel { PlaceholderRootViewModel(tab, isDebugBuild = buildFlags.isDebug) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val title = stringResource(tab.labelResource())
    val helloMessage = stringResource(Android254Strings.PlaceholderHello, title)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PlaceholderRootEffect.Navigate -> navigator.push(effect.key)
            PlaceholderRootEffect.ShowHello -> toasts.show(ToastMessage(message = helloMessage))
        }
    }
    PlaceholderRootContent(
        title = title,
        showSupporting = state.showSupporting,
        showDebugMenu = state.showDebugMenu,
        showTalkLinks = state.showTalkLinks,
        onEvent = viewModel::onEvent,
    )
}

/** Events' root: a list of placeholder items. Tapping one pushes its [PlaceholderItem]. */
@Composable
fun PlaceholderListRoute() {
    val viewModel: PlaceholderListViewModel = viewModel { PlaceholderListViewModel() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PlaceholderListEffect.Navigate -> navigator.push(effect.key)
        }
    }
    PlaceholderListContent(
        items = state.items,
        onEvent = viewModel::onEvent,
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
 * The stateless root screen. [title] is the tab's name. The supporting pane action shows only when [showSupporting] is
 * true, the debug menu action only when [showDebugMenu] is true, and the talk links only when [showTalkLinks] is true.
 * Every action goes to [onEvent].
 */
@Composable
fun PlaceholderRootContent(
    title: String,
    showSupporting: Boolean,
    showDebugMenu: Boolean,
    showTalkLinks: Boolean,
    onEvent: (PlaceholderRootEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(modifier = modifier) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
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
                text = stringResource(Android254Strings.PlaceholderRootBody, title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                text = stringResource(Android254Strings.PlaceholderOpenDetail),
                onClick = { onEvent(PlaceholderRootEvent.OpenDetailClicked) },
            )
            if (showSupporting) {
                Button(
                    text = stringResource(Android254Strings.PlaceholderOpenSupporting),
                    onClick = { onEvent(PlaceholderRootEvent.OpenSupportingClicked) },
                    style = ButtonStyle.Tonal,
                )
            }
            Button(
                text = stringResource(Android254Strings.PlaceholderOpenSheet),
                onClick = { onEvent(PlaceholderRootEvent.OpenSheetClicked) },
                style = ButtonStyle.Outlined,
            )
            Button(
                text = stringResource(Android254Strings.PlaceholderSayHello),
                onClick = { onEvent(PlaceholderRootEvent.SayHelloClicked) },
                style = ButtonStyle.Text,
            )
            if (showTalkLinks) {
                Button(
                    text = stringResource(Android254Strings.HomeCallForSpeakers),
                    onClick = { onEvent(PlaceholderRootEvent.CallForSpeakersClicked) },
                )
                Button(
                    text = stringResource(Android254Strings.HomePanelInviteDemo),
                    onClick = { onEvent(PlaceholderRootEvent.PanelInviteDemoClicked) },
                    style = ButtonStyle.Outlined,
                )
            }
            if (showDebugMenu) {
                Button(
                    text = stringResource(Android254Strings.DebugMenuOpen),
                    onClick = { onEvent(PlaceholderRootEvent.OpenDebugMenuClicked) },
                    style = ButtonStyle.Text,
                )
            }
        }
    }
}

/** The stateless list root: an "Open sheet" action, then one row per item. Every action goes to [onEvent]. */
@Composable
fun PlaceholderListContent(
    items: List<Int>,
    onEvent: (PlaceholderListEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(modifier = modifier) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item(key = "open_sheet") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenMargin, vertical = spacing.stackGap),
                ) {
                    Button(
                        text = stringResource(Android254Strings.PlaceholderOpenSheet),
                        onClick = { onEvent(PlaceholderListEvent.OpenSheetClicked) },
                        style = ButtonStyle.Outlined,
                    )
                }
            }
            items(items = items, key = { it }) { id ->
                ListItem(
                    headline = stringResource(Android254Strings.PlaceholderItemTitle, id),
                    leading = { ListItemIcon(icon = Android254Icons.Event) },
                    onClick = { onEvent(PlaceholderListEvent.ItemClicked(id)) },
                )
            }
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
        title = stringResource(Android254Strings.PlaceholderItemTitle, id),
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
        title = stringResource(Android254Strings.PlaceholderSupportingTitle),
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
            text = stringResource(Android254Strings.PlaceholderSheetBody, tabName),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(
            text = stringResource(Android254Strings.PlaceholderSheetClose),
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
    Android254Scaffold(modifier = modifier) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            IconButton(
                icon = Android254Icons.ArrowBack,
                contentDescription = stringResource(Android254Strings.PlaceholderBack),
                onClick = onBack,
            )
            SectionHeader(title = title)
        }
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
    Android254Scaffold(modifier = modifier) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            IconButton(
                icon = Android254Icons.ArrowBack,
                contentDescription = stringResource(Android254Strings.PlaceholderBack),
                onClick = onBack,
            )
            SectionHeader(title = stringResource(Android254Strings.PlaceholderDetailTitle, depth))
            Button(
                text = stringResource(Android254Strings.PlaceholderOpenDetail),
                onClick = onOpenDetail,
            )
        }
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
    ScreenPreviewWrapper {
        PlaceholderRootContent(
            title = "Community",
            showSupporting = withSupporting,
            showDebugMenu = false,
            showTalkLinks = false,
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderHomeContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderRootContent(
            title = "Home",
            showSupporting = false,
            showDebugMenu = false,
            showTalkLinks = true,
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderRootDebugMenuContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderRootContent(
            title = "Profile",
            showSupporting = false,
            showDebugMenu = true,
            showTalkLinks = false,
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderListContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderListContent(
            items = (1..PLACEHOLDER_ITEM_COUNT).toList(),
            onEvent = {},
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
        TopLevelDestination.Home -> Android254Strings.TabHome
        TopLevelDestination.Events -> Android254Strings.TabEvents
        TopLevelDestination.Community -> Android254Strings.TabCommunity
        TopLevelDestination.Profile -> Android254Strings.TabProfile
    }
