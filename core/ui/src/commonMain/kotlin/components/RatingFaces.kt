package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val DIMMED_ALPHA = 0.6f

private class RatingFace(
    val icon: DrawableResource,
    val label: StringResource,
)

private val Faces =
    listOf(
        RatingFace(Android254Icons.Rating1, Android254Strings.RatingFaceNotForMe),
        RatingFace(Android254Icons.Rating2, Android254Strings.RatingFaceMeh),
        RatingFace(Android254Icons.Rating3, Android254Strings.RatingFaceOkay),
        RatingFace(Android254Icons.Rating4, Android254Strings.RatingFaceGood),
        RatingFace(Android254Icons.Rating5, Android254Strings.RatingFaceLovedIt),
    )

fun ratingLabel(stars: Int): StringResource = Faces[stars - 1].label

@Composable
fun RatingFaces(
    stars: Int?,
    onRate: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val spacing = Android254Theme.spacing
    val haptics = LocalHapticFeedback.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Faces.forEachIndexed { index, face ->
                val value = index + 1
                RatingFaceTile(
                    face = face,
                    selected = value == stars,
                    dimmed = stars != null && value != stars,
                    enabled = enabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onRate(value.takeUnless { it == stars })
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = stringResource(stars?.let(::ratingLabel) ?: Android254Strings.RatingTapAFace),
            modifier = Modifier.clearAndSetSemantics { },
            style = MaterialTheme.typography.labelLarge,
            color =
                when (stars) {
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                },
        )
    }
}

@Composable
private fun RatingFaceTile(
    face: RatingFace,
    selected: Boolean,
    dimmed: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.tile
    val scheme = MaterialTheme.colorScheme
    val motion = Android254Theme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val container by animateColorAsState(scheme.primaryContainer.takeIf { selected } ?: scheme.surfaceContainer, motion.effects<Color>())
    val content by animateColorAsState(scheme.onPrimaryContainer.takeIf { selected } ?: scheme.onSurfaceVariant, motion.effects<Color>())
    val alpha by animateFloatAsState(DIMMED_ALPHA.takeIf { dimmed } ?: 1f, motion.effects<Float>())
    val iconSize by animateDpAsState(
        sizes.ratingFaceSelected.takeIf { selected } ?: sizes.ratingFace,
        Android254MotionTokens.spatialBouncySpec<Dp>(Android254Theme.reduceMotion),
    )
    val outline =
        when {
            selected -> Modifier.border(sizes.selectedCardBorder, scheme.primary, shape)
            else -> Modifier
        }
    Box(
        modifier
            .height(sizes.ratingFaceTile)
            .focusRing(focused && enabled, shape)
            .clip(shape)
            .background(container)
            .then(outline)
            .stateLayer(content.copy(alpha = Android254StateLayer.PRESSED_OPACITY), active = pressed)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(face.icon),
            contentDescription = stringResource(face.label),
            modifier = Modifier.size(iconSize).alpha(alpha),
            tint = content,
        )
    }
}

private class RatingFacesSample(
    val stars: Int?,
    val enabled: Boolean = true,
)

private class RatingFacesPreviewProvider : PreviewParameterProvider<RatingFacesSample> {
    override val values =
        sequenceOf(
            RatingFacesSample(stars = null),
            RatingFacesSample(stars = 1),
            RatingFacesSample(stars = 4),
            RatingFacesSample(stars = 5),
            RatingFacesSample(stars = 3, enabled = false),
        )
}

@Android254ComponentPreviews
@Composable
private fun RatingFacesPreview(
    @PreviewParameter(RatingFacesPreviewProvider::class) sample: RatingFacesSample,
) {
    ComponentPreviewWrapper {
        RatingFaces(stars = sample.stars, onRate = {}, enabled = sample.enabled)
    }
}

@Android254ComponentPreviews
@Composable
private fun RatingFacesInteractivePreview() {
    ComponentPreviewWrapper {
        var stars by remember { mutableStateOf<Int?>(null) }
        RatingFaces(stars = stars, onRate = { stars = it })
    }
}
