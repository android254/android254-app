package ke.kotlinke.android254.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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

/** The depths the detail preview shows: the first detail and a deeper one. */
class PlaceholderDepthPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(1, 3)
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
