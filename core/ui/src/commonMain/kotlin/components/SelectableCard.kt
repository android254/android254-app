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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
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
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.painterResource

/** The control a [SelectableCard] draws on its leading edge, and the role TalkBack reads for it. */
enum class SelectableCardControl {
    /** A radio, for one choice out of several. The card is a radio button. */
    Radio,

    /** A checkbox, for picking any number of options. The card is a checkbox. */
    Checkbox,
}

/**
 * An option card for a choice, such as a talk format or a topic (Figma: OptionCard, 112:689 and 257:2048). It has a
 * title, an optional description, an optional trailing [trailingBadge] and a [control] on the leading edge: a radio
 * for a single choice, or a checkbox for picking several.
 *
 * The whole card is one radio button or checkbox for TalkBack, with its selected state. It has a 10% pressed state
 * and the shared focus ring. Selected draws a primaryContainer fill with a 2dp primary outline and a filled control.
 * Unselected draws a surfaceContainerLowest fill with a 1dp outline and an empty control.
 *
 * The card hugs its content, so pass `Modifier.fillMaxWidth()` for a full-width option.
 */
@Composable
fun SelectableCard(
    selected: Boolean,
    title: String,
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    control: SelectableCardControl = SelectableCardControl.Radio,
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
            .then(
                when (control) {
                    SelectableCardControl.Radio -> {
                        Modifier.selectable(
                            selected = selected,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = onClick,
                        )
                    }

                    SelectableCardControl.Checkbox -> {
                        Modifier.toggleable(
                            value = selected,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Checkbox,
                            onValueChange = { onClick() },
                        )
                    }
                },
            ).padding(start = spacing.space4, end = spacing.space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (control) {
            SelectableCardControl.Radio -> RadioControl(selected = selected)
            SelectableCardControl.Checkbox -> CheckboxControl(checked = selected)
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = spacing.space12, top = spacing.space16, bottom = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailingBadge != null) {
            StatusBadge(
                label = trailingBadge,
                modifier =
                    Modifier
                        .align(Alignment.Top)
                        .padding(start = spacing.space12, top = spacing.space16),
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
internal fun RadioControl(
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

/**
 * The checkbox in its 48dp touch slot: an 18dp box with a 2dp stroke, filled primary with a check when checked. The
 * slot is decorative, because the card carries the checkbox role and state.
 */
@Composable
private fun CheckboxControl(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.checkbox
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier.size(sizes.touchMin),
        contentAlignment = Alignment.Center,
    ) {
        val box = Modifier.size(sizes.selectableCheckbox)
        if (checked) {
            Box(box.background(colorScheme.primary, shape), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(Android254Icons.Check),
                    contentDescription = null,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(sizes.selectableCheck),
                )
            }
        } else {
            Box(box.border(sizes.selectableRadioBorder, colorScheme.onSurfaceVariant, shape))
        }
    }
}

/** One SelectableCard sample for previews: its state and the copy shown. */
data class SelectableCardSample(
    val selected: Boolean,
    val title: String,
    val description: String?,
    val trailingBadge: String?,
    val control: SelectableCardControl = SelectableCardControl.Radio,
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
            SelectableCardSample(
                selected = true,
                title = "Jetpack Compose",
                description = "Declarative UI for Android",
                trailingBadge = "Popular",
                control = SelectableCardControl.Checkbox,
            ),
            SelectableCardSample(
                selected = false,
                title = "Kotlin Multiplatform",
                description = null,
                trailingBadge = null,
                control = SelectableCardControl.Checkbox,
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
            control = sample.control,
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
