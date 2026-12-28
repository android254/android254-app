package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.elevation
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer

/**
 * The shared card container: a surfaceCard fill, a 1dp outlineVariant border, the card shape, the card padding and
 * elevation level 1 by default. Set [elevated] to false for components whose design has a flat surface. It holds
 * [content] in a column and is at most 560dp wide. Pass `Modifier.fillMaxWidth()` for a
 * full-width card, since the card hugs its content otherwise.
 *
 * When [onClick] is set, the whole card is one button: it's one merged TalkBack node with Role.Button, it has a 10%
 * pressed state, and it shows the shared focus ring. Leave [onClick] null for a card that isn't interactive.
 */
@Composable
fun Android254Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevated: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val overlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY)
    val interaction =
        if (onClick != null) {
            Modifier
                .semantics(mergeDescendants = true) {}
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
        } else {
            Modifier
        }

    val baseModifier = modifier.widthIn(max = sizes.cardMaxWidth)
    Column(
        (
            if (elevated) {
                baseModifier.elevation(Android254Theme.elevation.level1, shapes.card)
            } else {
                baseModifier
            }
        ).background(Android254Theme.extendedColors.surfaceCard, shapes.card)
            .stateLayer(overlay, active = onClick != null && pressed, shapes.card)
            .border(sizes.outlineBorder, colorScheme.outlineVariant, shapes.card)
            .focusRing(onClick != null && focused, shapes.card)
            .then(interaction)
            .padding(spacing.cardPadding),
        content = content,
    )
}

/** One Card preview: static, or clickable with the pressed and focus states. */
data class CardSample(
    val clickable: Boolean,
)

class CardPreviewProvider : PreviewParameterProvider<CardSample> {
    override val values: Sequence<CardSample> = sequenceOf(CardSample(clickable = false), CardSample(clickable = true))
}

@Android254ComponentPreviews
@Composable
private fun Android254CardPreview(
    @PreviewParameter(CardPreviewProvider::class) sample: CardSample,
) {
    ComponentPreviewWrapper {
        Android254Card(
            modifier = Modifier.fillMaxWidth(),
            onClick =
                if (sample.clickable) {
                    ({})
                } else {
                    null
                },
        ) {
            Text(
                text = "Kotlin meetup",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Nairobi · 18:30",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
