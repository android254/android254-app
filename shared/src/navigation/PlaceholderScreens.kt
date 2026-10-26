package ke.kotlinke.android254.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.resources.Res
import ke.kotlinke.android254.resources.placeholder_back
import ke.kotlinke.android254.resources.placeholder_detail_title
import ke.kotlinke.android254.resources.placeholder_open_detail
import ke.kotlinke.android254.resources.placeholder_root_body
import ke.kotlinke.android254.resources.tab_community
import ke.kotlinke.android254.resources.tab_events
import ke.kotlinke.android254.resources.tab_home
import ke.kotlinke.android254.resources.tab_profile
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A tab's root screen: its name, and an action that pushes its first detail. Reads the navigator, so use [PlaceholderRootRoute]. */
@Composable
fun PlaceholderRootRoute(tab: TopLevelDestination) {
    val navigator = LocalNavigator.current
    PlaceholderRootContent(
        title = stringResource(tab.labelResource()),
        onOpenDetail = { navigator.push(PlaceholderDetail(tab, 1)) },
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

/** The stateless root screen. [title] is the tab's name, and [onOpenDetail] is its action. */
@Composable
fun PlaceholderRootContent(
    title: String,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        StateMessage(
            type = StateMessageType.Empty,
            title = title,
            body = stringResource(Res.string.placeholder_root_body, title),
            actionLabel = stringResource(Res.string.placeholder_open_detail),
            onAction = onOpenDetail,
        )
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

/** The depths the detail preview shows: the first detail and a deeper one. */
class PlaceholderDepthPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(1, 3)
}

@Android254ScreenPreviews
@Composable
private fun PlaceholderRootContentPreview() {
    ScreenPreviewWrapper {
        PlaceholderRootContent(title = "Events", onOpenDetail = {})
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

private fun TopLevelDestination.labelResource(): StringResource =
    when (this) {
        TopLevelDestination.Home -> Res.string.tab_home
        TopLevelDestination.Events -> Res.string.tab_events
        TopLevelDestination.Community -> Res.string.tab_community
        TopLevelDestination.Profile -> Res.string.tab_profile
    }
