package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    refreshDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val reduceMotion = Android254Theme.reduceMotion
    val settlingState =
        remember(state, reduceMotion) {
            if (reduceMotion) {
                SnappingPullToRefreshState(state)
            } else {
                state
            }
        }
    PullToRefreshLayout(settlingState, refreshing, onRefresh, refreshDescription, modifier, content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PullToRefreshLayout(
    state: PullToRefreshState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    refreshDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val threshold = PullToRefreshDefaults.PositionalThreshold
    val pulled by remember(state) { derivedStateOf { state.distanceFraction > 0f } }
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier.clipToBounds(),
        state = state,
        threshold = threshold,
        indicator = {
            if (refreshing || pulled) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(threshold)
                        .graphicsLayer { translationY = (state.distanceFraction - 1f) * threshold.toPx() }
                        .semantics { contentDescription = refreshDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    val spinnerModifier = Modifier.size(Android254Theme.sizes.iconLg)
                    if (refreshing) {
                        CircularProgressIndicator(spinnerModifier)
                    } else {
                        CircularProgressIndicator(progress = { state.distanceFraction.coerceIn(0f, 1f) }, modifier = spinnerModifier)
                    }
                }
            }
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = state.distanceFraction * threshold.toPx() },
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private class SnappingPullToRefreshState(
    private val state: PullToRefreshState,
) : PullToRefreshState by state {
    override suspend fun animateToThreshold() = state.snapTo(1f)

    override suspend fun animateToHidden() = state.snapTo(0f)
}

@OptIn(ExperimentalMaterial3Api::class)
private class FixedPullToRefreshState(
    override val distanceFraction: Float,
) : PullToRefreshState {
    override val isAnimating: Boolean = false

    override suspend fun animateToThreshold() = Unit

    override suspend fun animateToHidden() = Unit

    override suspend fun snapTo(targetValue: Float) = Unit
}

private class PullToRefreshPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values = sequenceOf(false, true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Android254ComponentPreviews
@Composable
private fun PullToRefreshPreview(
    @PreviewParameter(PullToRefreshPreviewProvider::class) refreshing: Boolean,
) {
    val fraction =
        if (refreshing) {
            1f
        } else {
            0f
        }
    ComponentPreviewWrapper {
        PullToRefreshLayout(
            state = FixedPullToRefreshState(distanceFraction = fraction),
            refreshing = refreshing,
            onRefresh = {},
            refreshDescription = "Refreshing",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                Text("Nairobi meetup", style = MaterialTheme.typography.titleLarge)
                Text("Pull down to refresh the page.", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
