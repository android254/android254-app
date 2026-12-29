package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.ExtendedColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The StatusBadge tones from Figma (Indicators & identity: StatusBadge, node 65:40). */
enum class StatusBadgeTone { Primary, Success, Warning, Error, Neutral }

/** The container and label colours of a StatusBadge tone. */
data class StatusBadgeColors(
    val container: Color,
    val content: Color,
)

/** Colours from theme colour roles for each tone, following Figma. */
fun StatusBadgeTone.colors(
    colorScheme: ColorScheme,
    extendedColors: ExtendedColors,
): StatusBadgeColors =
    when (this) {
        StatusBadgeTone.Primary -> StatusBadgeColors(colorScheme.primaryContainer, colorScheme.onPrimaryContainer)
        StatusBadgeTone.Success -> StatusBadgeColors(extendedColors.successContainer, extendedColors.onSuccessContainer)
        StatusBadgeTone.Warning -> StatusBadgeColors(extendedColors.warningContainer, extendedColors.onWarningContainer)
        StatusBadgeTone.Error -> StatusBadgeColors(colorScheme.errorContainer, colorScheme.onErrorContainer)
        StatusBadgeTone.Neutral -> StatusBadgeColors(colorScheme.surfaceContainerHighest, colorScheme.onSurfaceVariant)
    }

/**
 * The glyph a tone always shows when its icon is on. Each tone has a fixed glyph, so status isn't conveyed by
 * colour alone (Figma: Primary bolt, Success check_circle, Warning schedule, Error error, Neutral info).
 */
fun StatusBadgeTone.icon(): DrawableResource =
    when (this) {
        StatusBadgeTone.Primary -> Android254Icons.Bolt
        StatusBadgeTone.Success -> Android254Icons.CheckCircle
        StatusBadgeTone.Warning -> Android254Icons.Schedule
        StatusBadgeTone.Error -> Android254Icons.Error
        StatusBadgeTone.Neutral -> Android254Icons.Info
    }

/**
 * A non-interactive status label as a pill, such as an RSVP state or a deadline. With [showIcon] it leads with
 * the tone's glyph, which is decorative because the label carries the meaning.
 *
 * @param maxLines the most lines the label may take. Longer labels are cut off with an ellipsis.
 */
@Composable
fun StatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: StatusBadgeTone = StatusBadgeTone.Neutral,
    showIcon: Boolean = false,
    maxLines: Int = 1,
) {
    val colors = tone.colors(MaterialTheme.colorScheme, Android254Theme.extendedColors)
    val spacing = Android254Theme.spacing
    val startPadding =
        when {
            showIcon -> spacing.space8
            else -> spacing.space12
        }
    Row(
        modifier
            .clip(Android254Theme.shapes.pill)
            .background(colors.container)
            .padding(start = startPadding, top = spacing.space4, end = spacing.space12, bottom = spacing.space4),
        horizontalArrangement = Arrangement.spacedBy(spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            Icon(
                painter = painterResource(tone.icon()),
                contentDescription = null,
                modifier = Modifier.size(Android254Theme.sizes.iconSm),
                tint = colors.content,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.content,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A small error-coloured dot that marks something new. It's decorative, so the screen should describe it. */
@Composable
fun DotIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(Android254Theme.sizes.badgeDot)
            .clip(Android254Theme.shapes.pill)
            .background(MaterialTheme.colorScheme.error),
    )
}

/** An error-coloured count pill. Counts above 99 show "99+" (see [countLabel]). */
@Composable
fun CountIndicator(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .defaultMinSize(
                minWidth = Android254Theme.sizes.badgeCountMin,
                minHeight = Android254Theme.sizes.badgeCountMin,
            ).clip(Android254Theme.shapes.pill)
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = Android254Theme.spacing.space4),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = countLabel(count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onError,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The text a count indicator shows: the number itself, or "99+" above 99. */
fun countLabel(count: Int): String =
    if (count > 99) {
        "99+"
    } else {
        count.toString()
    }

/** One StatusBadge sample for previews. */
data class StatusBadgeSample(
    val tone: StatusBadgeTone,
    val showIcon: Boolean,
)

class StatusBadgePreviewProvider : PreviewParameterProvider<StatusBadgeSample> {
    override val values: Sequence<StatusBadgeSample> =
        sequence {
            for (tone in StatusBadgeTone.entries) {
                yield(StatusBadgeSample(tone, showIcon = false))
                yield(StatusBadgeSample(tone, showIcon = true))
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun StatusBadgePreview(
    @PreviewParameter(StatusBadgePreviewProvider::class) sample: StatusBadgeSample,
) {
    ComponentPreviewWrapper {
        StatusBadge(
            label = "Status",
            tone = sample.tone,
            showIcon = sample.showIcon,
        )
    }
}

/** A long label in a narrow badge. At 200% font it truncates with an ellipsis, and the pill keeps its height. */
@Android254ComponentPreviews
@Composable
private fun StatusBadgeLongLabelPreview() {
    ComponentPreviewWrapper {
        StatusBadge(
            label = "Registration closes on Friday at 5pm",
            tone = StatusBadgeTone.Warning,
            showIcon = true,
            modifier = Modifier.width(160.dp),
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun StatusBadgeWrappingLabelPreview() {
    ComponentPreviewWrapper {
        StatusBadge(
            label = "Event cancelled by the organisers",
            tone = StatusBadgeTone.Error,
            showIcon = true,
            maxLines = Int.MAX_VALUE,
            modifier = Modifier.width(160.dp),
        )
    }
}

class IndicatorPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(3, 120)
}

@Android254ComponentPreviews
@Composable
private fun IndicatorPreview(
    @PreviewParameter(IndicatorPreviewProvider::class) count: Int,
) {
    ComponentPreviewWrapper {
        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
            DotIndicator()
            CountIndicator(count = count)
        }
    }
}

/** Badges in a horizontally scrolling row, where the width is unbounded. Every label must still show. */
@Android254ComponentPreviews
@Composable
private fun StatusBadgeScrollingRowPreview() {
    ComponentPreviewWrapper {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            StatusBadge(label = "Registration open", tone = StatusBadgeTone.Success, showIcon = true)
            StatusBadge(label = "Going", tone = StatusBadgeTone.Primary)
            StatusBadge(label = "Closes Friday at 5pm", tone = StatusBadgeTone.Warning, showIcon = true)
        }
    }
}

/** Two StatusBadges in a Row with `height(IntrinsicSize.Min)`. Intrinsic measurement must not throw. */
@Android254ComponentPreviews
@Composable
private fun StatusBadgeIntrinsicSizePreview() {
    ComponentPreviewWrapper {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            StatusBadge(label = "Going", tone = StatusBadgeTone.Primary)
            StatusBadge(label = "Registration open", tone = StatusBadgeTone.Success, showIcon = true)
        }
    }
}
