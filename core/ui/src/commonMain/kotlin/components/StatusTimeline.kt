package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

enum class StatusTimelineStepState { Done, Current, Upcoming, Closed }

data class StatusTimelineStep(
    val title: String,
    val supporting: String?,
    val state: StatusTimelineStepState,
)

fun StatusTimelineStepState.label(): StringResource =
    when (this) {
        StatusTimelineStepState.Done -> Android254Strings.StatusTimelineDone
        StatusTimelineStepState.Current -> Android254Strings.StatusTimelineCurrent
        StatusTimelineStepState.Upcoming -> Android254Strings.StatusTimelineUpcoming
        StatusTimelineStepState.Closed -> Android254Strings.StatusTimelineClosed
    }

fun statusTimelineContentDescription(
    step: StatusTimelineStep,
    stateLabel: String,
): String = listOfNotNull(step.title, stateLabel, step.supporting).joinToString(separator = ", ")

@Composable
fun StatusTimeline(
    steps: List<StatusTimelineStep>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val isLast = index == steps.lastIndex
            val stateLabel = stringResource(step.state.label())
            val textBottom =
                if (isLast) {
                    0.dp
                } else {
                    spacing.stackGap
                }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .semantics(mergeDescendants = true) {
                        contentDescription = statusTimelineContentDescription(step, stateLabel)
                    },
                horizontalArrangement = Arrangement.spacedBy(spacing.stackGap),
            ) {
                Column(
                    Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StatusTimelineMarker(step.state)
                    if (!isLast) {
                        Box(
                            Modifier
                                .weight(1f)
                                .width(Android254Theme.sizes.statusTimelineStroke)
                                .background(connectorColor(step.state, MaterialTheme.colorScheme)),
                        )
                    }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(bottom = textBottom),
                    verticalArrangement = Arrangement.spacedBy(spacing.space2),
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    step.supporting?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusTimelineMarker(state: StatusTimelineStepState) {
    val sizes = Android254Theme.sizes
    val colors = MaterialTheme.colorScheme
    val pill = Android254Theme.shapes.pill
    val markerModifier = Modifier.size(sizes.statusTimelineMarker).clip(pill)
    val ringModifier = { color: Color ->
        markerModifier.border(sizes.statusTimelineStroke, color, pill)
    }
    Box(markerModifier, contentAlignment = Alignment.Center) {
        when (state) {
            StatusTimelineStepState.Done -> {
                Box(
                    Modifier.matchParentSize().background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Android254Icons.Check),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(sizes.iconSm),
                    )
                }
            }

            StatusTimelineStepState.Current -> {
                Box(ringModifier(colors.primary), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(sizes.badgeDot).clip(pill).background(colors.primary))
                }
            }

            StatusTimelineStepState.Upcoming -> {
                Box(ringModifier(colors.outline))
            }

            StatusTimelineStepState.Closed -> {
                Box(ringModifier(colors.outline), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Android254Icons.Close),
                        contentDescription = null,
                        tint = colors.outline,
                        modifier = Modifier.size(sizes.iconSm),
                    )
                }
            }
        }
    }
}

private fun connectorColor(
    state: StatusTimelineStepState,
    colorScheme: ColorScheme,
): Color =
    when (state) {
        StatusTimelineStepState.Done -> colorScheme.primary
        else -> colorScheme.outlineVariant
    }

@Android254ComponentPreviews
@Composable
private fun StatusTimelinePreview() {
    ComponentPreviewWrapper {
        StatusTimeline(
            steps =
                listOf(
                    StatusTimelineStep("Submitted", "Thu, 3 Dec 2026", StatusTimelineStepState.Done),
                    StatusTimelineStep("Under review", "Thu, 10 Dec 2026", StatusTimelineStepState.Current),
                    StatusTimelineStep("Scheduled", null, StatusTimelineStepState.Upcoming),
                    StatusTimelineStep("Closed", "Thu, 17 Dec 2026", StatusTimelineStepState.Closed),
                ),
        )
    }
}
