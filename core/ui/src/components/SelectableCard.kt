package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer

/**
 * A radio-style option card for a single choice, such as a talk format or a speaking experience (Figma: OptionCard,
 * 112:689 and 257:2048). It has a title, a description, an optional trailing [trailingBadge] and a radio on the
 * leading edge.
 *
 * The whole card is one radio button for TalkBack, with its selected state. It has a 10% pressed state and the
 * shared focus ring. Selected draws a primaryContainer fill with a 2dp primary outline and a filled radio dot.
 * Unselected draws a surfaceContainerLowest fill with a 1dp outline and an empty radio.
 *
 * The card hugs its content, so pass `Modifier.fillMaxWidth()` for a full-width option.
 */
@Composable
fun SelectableCard(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.tile
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val container =
        if (selected) {
            colorScheme.primaryContainer
        } else {
            colorScheme.surfaceContainerLowest
        }
    val outline =
        if (selected) {
            colorScheme.primary
        } else {
            colorScheme.outlineVariant
        }
    val outlineWidth =
        if (selected) {
            sizes.selectedCardBorder
        } else {
            sizes.outlineBorder
        }
    val overlayBase =
        if (selected) {
            colorScheme.onPrimaryContainer
        } else {
            colorScheme.onSurface
        }
    val overlay = overlayBase.copy(alpha = Android254StateLayer.PRESSED_OPACITY)

    Row(
        modifier
            .widthIn(max = sizes.cardMaxWidth)
            .background(container, shape)
            .stateLayer(overlay, active = pressed, shape)
            .border(outlineWidth, outline, shape)
            .focusRing(focused, shape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ).padding(
                start = spacing.space4,
                top = spacing.space4,
                end = spacing.space16,
                bottom = spacing.space16,
            ),
        verticalAlignment = Alignment.Top,
    ) {
        RadioControl(
            selected = selected,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = spacing.space12),
            verticalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        if (trailingBadge != null) {
            StatusBadge(
                label = trailingBadge,
                modifier =
                    Modifier
                        .align(Alignment.Top)
                        .padding(start = spacing.space12),
                tone = StatusBadgeTone.Neutral,
            )
        }
    }
}

/**
 * The radio in its 48dp touch slot: a 20dp ring with a 2dp stroke, and a 10dp dot when selected. The slot is
 * decorative, because the card carries the radio role and state.
 */
@Composable
private fun RadioControl(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val ringColor =
        if (selected) {
            colorScheme.primary
        } else {
            colorScheme.onSurfaceVariant
        }
    Box(
        modifier.size(sizes.touchMin),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(sizes.selectableRadio)
                .border(sizes.selectableRadioBorder, ringColor, Android254Theme.shapes.pill),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(sizes.selectableRadioDot)
                        .background(colorScheme.primary, Android254Theme.shapes.pill),
                )
            }
        }
    }
}

/** One SelectableCard sample for previews: its state and the copy shown. */
data class SelectableCardSample(
    val selected: Boolean,
    val title: String,
    val description: String,
    val trailingBadge: String?,
)

class SelectableCardPreviewProvider : PreviewParameterProvider<SelectableCardSample> {
    override val values: Sequence<SelectableCardSample> =
        sequenceOf(
            SelectableCardSample(
                selected = false,
                title = "Lightning talk",
                description = "A quick hack, tool recap or library peek.",
                trailingBadge = "15 min",
            ),
            SelectableCardSample(
                selected = true,
                title = "Full session",
                description = "A standard engineering talk with time for questions.",
                trailingBadge = "35 min",
            ),
            SelectableCardSample(
                selected = false,
                title = "Not yet",
                description = "This would be my first talk. First-time speakers can get a mentor.",
                trailingBadge = null,
            ),
            SelectableCardSample(
                selected = true,
                title = "A long option title that keeps going when the font is large",
                description = "A description long enough to wrap onto several lines at the largest font scale.",
                trailingBadge = "Closes Wed, 10 Feb",
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun SelectableCardPreview(
    @PreviewParameter(SelectableCardPreviewProvider::class) sample: SelectableCardSample,
) {
    ComponentPreviewWrapper {
        SelectableCard(
            selected = sample.selected,
            title = sample.title,
            description = sample.description,
            trailingBadge = sample.trailingBadge,
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
