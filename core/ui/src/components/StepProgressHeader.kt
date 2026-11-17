package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * The header of a multi-step flow: a mono overline such as "STEP 2 OF 4 · CONTENT" above a determinate progress bar
 * at `step / total` (Figma: StepIndicator, 112:717). It sits in the screen margins.
 *
 * The overline is uppercase on screen. TalkBack reads the whole header as one item, "Step 2 of 4, Content", and
 * announces the progress as a fraction of the flow. [step] is 1-based and must be within `1..total`. The fill animates
 * to the new fraction on the spatial spring, and snaps under reduce motion.
 */
@Composable
fun StepProgressHeader(
    step: Int,
    total: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    require(total > 0 && step in 1..total) { "Step $step is outside 1..$total." }
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val fraction = step.toFloat() / total
    val fillFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = Android254Theme.motion.spatial<Float>(),
        label = "StepProgressFill",
    )
    val description = stringResource(Android254Strings.StepProgressDescription, step, total, label)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenMargin)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            },
        verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        Text(
            text = stringResource(Android254Strings.StepProgressLabel, step, total, label).uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(sizes.stepProgressHeight)
                .clip(Android254Theme.shapes.pill)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/** One StepProgressHeader sample for previews. */
data class StepProgressSample(
    val step: Int,
    val total: Int,
    val label: String,
)

class StepProgressPreviewProvider : PreviewParameterProvider<StepProgressSample> {
    override val values: Sequence<StepProgressSample> =
        sequenceOf(
            StepProgressSample(step = 1, total = 4, label = "The pitch"),
            StepProgressSample(step = 2, total = 4, label = "Content"),
            StepProgressSample(step = 4, total = 4, label = "Review"),
            StepProgressSample(step = 2, total = 4, label = "Speaker details and a much longer section name"),
        )
}

@Android254ComponentPreviews
@Composable
private fun StepProgressHeaderPreview(
    @PreviewParameter(StepProgressPreviewProvider::class) sample: StepProgressSample,
) {
    ComponentPreviewWrapper {
        StepProgressHeader(step = sample.step, total = sample.total, label = sample.label)
    }
}
