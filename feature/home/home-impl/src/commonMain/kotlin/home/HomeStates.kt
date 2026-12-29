package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val SKELETON_AVATARS = 3
private const val OVERLINE_WIDTH = 0.45f
private const val TITLE_WIDTH = 0.85f
private const val VENUE_WIDTH = 0.6f

@Composable
internal fun HomeLoading(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
        Android254Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
                SkeletonBar(width = OVERLINE_WIDTH, height = spacing.space12)
                SkeletonBar(width = TITLE_WIDTH, height = spacing.space24)
                SkeletonBar(width = VENUE_WIDTH, height = spacing.space12)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    repeat(SKELETON_AVATARS) {
                        Skeleton(Modifier.size(sizes.avatarSm), shape = Android254Theme.shapes.pill)
                    }
                }
                Skeleton(Modifier.fillMaxWidth().height(sizes.touchMin), shape = Android254Theme.shapes.pill)
            }
        }
        repeat(SKELETON_ROWS) { SkeletonListItem() }
    }
}

@Composable
private fun SkeletonBar(
    width: Float,
    height: Dp,
) {
    Skeleton(Modifier.fillMaxWidth(width).height(height), shape = Android254Theme.shapes.pill)
}

@Composable
internal fun HomeError(
    offline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        StateMessage(
            type = StateMessageType.Error,
            title = stringResource(Android254Strings.HomeErrorTitle),
            body = failureText(offline, whenOffline = Android254Strings.HomeErrorBody),
            icon = Android254Icons.Warning,
            actionLabel = stringResource(Android254Strings.HomeTryAgain),
            onAction = onRetry,
        )
    }
}

@Composable
internal fun NoMeetupSection(
    onBrowseEventsClick: () -> Unit,
    onAllEventsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
        SectionHeader(
            title = stringResource(Android254Strings.HomeNextMeetup),
            actionLabel = stringResource(Android254Strings.HomeAllEvents),
            onAction = onAllEventsClick,
        )
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.HomeNoMeetupTitle),
            body = stringResource(Android254Strings.HomeNoMeetupBody),
            icon = Android254Icons.Event,
            actionLabel = stringResource(Android254Strings.HomeBrowseEvents),
            onAction = onBrowseEventsClick,
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun HomeLoadingPreview() {
    ComponentPreviewWrapper { HomeLoading() }
}

@Android254ComponentPreviews
@Composable
private fun HomeErrorPreview() {
    ComponentPreviewWrapper { HomeError(offline = true, onRetry = {}) }
}

@Android254ComponentPreviews
@Composable
private fun NoMeetupSectionPreview() {
    ComponentPreviewWrapper { NoMeetupSection(onBrowseEventsClick = {}, onAllEventsClick = {}) }
}
