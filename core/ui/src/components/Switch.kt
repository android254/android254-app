package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import org.jetbrains.compose.resources.painterResource

/** Colours of a Switch for one selection state, from theme colour roles (Figma: Switch, node 188:16427). */
data class SwitchColorsSpec(
    val track: Color,
    val trackBorder: Color,
    val thumb: Color,
    val check: Color,
)

/**
 * Colours for a Switch that is [checked] or not. On has a primary track, an onPrimary thumb and a primary check.
 * Off has a surfaceContainerHighest track, an outline border and an outline thumb. Off has no check, so its
 * check colour is transparent. Disabled colours are not included here: [switchAlpha] fades the whole control.
 */
fun switchColors(
    checked: Boolean,
    colorScheme: ColorScheme,
): SwitchColorsSpec =
    if (checked) {
        SwitchColorsSpec(
            track = colorScheme.primary,
            trackBorder = Color.Transparent,
            thumb = colorScheme.onPrimary,
            check = colorScheme.primary,
        )
    } else {
        SwitchColorsSpec(
            track = colorScheme.surfaceContainerHighest,
            trackBorder = colorScheme.outline,
            thumb = colorScheme.outline,
            check = Color.Transparent,
        )
    }

/** The opacity of the whole Switch: full when enabled, and the disabled content opacity (38%) when not. */
fun switchAlpha(enabled: Boolean): Float =
    if (enabled) {
        1f
    } else {
        Android254StateLayer.DISABLED_CONTENT_OPACITY
    }

/**
 * A two-state switch that is on when [checked]. Pass [onCheckedChange] to make it interactive; it receives the
 * new value. Pass `null` when a row around the switch handles the toggle, as in SettingsRow. Then the switch
 * draws with no toggle semantics. The touch target is at least 48dp in both directions. Figma draws no pressed
 * state, so the switch has none. Focus draws the shared focus ring on the track, from the shared focus rule (not
 * Figma). The ring sits outside the track, and doesn't change the layout.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val touchModifier =
        if (onCheckedChange != null) {
            Modifier.toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
        } else {
            Modifier
        }

    // Only a focusable switch (one with onCheckedChange, and enabled) can take focus.
    SwitchContent(
        checked = checked,
        modifier = modifier,
        touchModifier = touchModifier,
        enabled = enabled,
        showFocus = onCheckedChange != null && enabled && focused,
    )
}

/**
 * The stateless body of [Switch]. [showFocus] draws the focus ring, so previews can show the Focused state.
 * [touchModifier] carries the toggle semantics and is empty when the switch isn't interactive.
 */
@Composable
internal fun SwitchContent(
    checked: Boolean,
    modifier: Modifier,
    touchModifier: Modifier,
    enabled: Boolean,
    showFocus: Boolean,
) {
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.pill
    val motion = Android254Theme.motion
    val target = switchColors(checked, MaterialTheme.colorScheme)
    val colorSpec = motion.effects<Color>()
    // Colours fade on the effects spring. The thumb slides, resizes and moves its inset on the spatial spring.
    val track by animateColorAsState(target.track, colorSpec)
    val trackBorder by animateColorAsState(target.trackBorder, colorSpec)
    val thumbColor by animateColorAsState(target.thumb, colorSpec)
    val checkColor by animateColorAsState(target.check, colorSpec)
    val controlAlpha by animateFloatAsState(switchAlpha(enabled), motion.effects<Float>())
    val thumbSize by animateDpAsState(
        if (checked) {
            sizes.switchThumbChecked
        } else {
            sizes.switchThumbUnchecked
        },
        motion.spatial<Dp>(),
    )
    // The off track's border sits inside the 52dp width, so the off thumb's inset starts after the border.
    val inset by animateDpAsState(
        if (checked) {
            sizes.switchInsetChecked
        } else {
            sizes.switchTrackBorder + sizes.switchInsetUnchecked
        },
        motion.spatial<Dp>(),
    )
    val thumbBias by animateFloatAsState(
        if (checked) {
            1f
        } else {
            -1f
        },
        motion.spatial<Float>(),
    )

    Box(
        modifier
            .defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin)
            .then(touchModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = sizes.switchWidth, height = sizes.switchHeight)
                .alpha(controlAlpha)
                .background(track, shape)
                .border(sizes.switchTrackBorder, trackBorder, shape)
                .focusRing(showFocus, shape),
        ) {
            // The thumb slides from one end to the other as the bias moves from -1 to 1.
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = inset),
                contentAlignment = BiasAlignment(horizontalBias = thumbBias, verticalBias = 0f),
            ) {
                Box(
                    Modifier
                        .size(thumbSize)
                        .background(thumbColor, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    // The check pops in on the spatial spring when the switch turns on.
                    AnimatedVisibility(
                        visible = checked,
                        enter =
                            fadeIn(motion.spatial<Float>()) +
                                scaleIn(motion.spatial<Float>(), initialScale = Android254MotionTokens.BADGE_POP_FROM_SCALE),
                        exit =
                            fadeOut(motion.spatial<Float>()) +
                                scaleOut(motion.spatial<Float>(), targetScale = Android254MotionTokens.BADGE_POP_FROM_SCALE),
                    ) {
                        Icon(
                            painter = painterResource(Android254Icons.Check),
                            contentDescription = null,
                            modifier = Modifier.size(sizes.iconSm),
                            tint = checkColor,
                        )
                    }
                }
            }
        }
    }
}

/** One Switch sample for previews. [focused] draws the focus ring, which the public API can't force. */
data class SwitchSample(
    val checked: Boolean,
    val enabled: Boolean,
    val focused: Boolean = false,
)

class SwitchPreviewProvider : PreviewParameterProvider<SwitchSample> {
    override val values: Sequence<SwitchSample> =
        sequence {
            for (checked in listOf(true, false)) {
                for (enabled in listOf(true, false)) {
                    yield(SwitchSample(checked, enabled))
                }
            }
            for (checked in listOf(true, false)) {
                yield(SwitchSample(checked, enabled = true, focused = true))
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun SwitchPreview(
    @PreviewParameter(SwitchPreviewProvider::class) sample: SwitchSample,
) {
    ComponentPreviewWrapper {
        SwitchContent(
            checked = sample.checked,
            modifier = Modifier,
            touchModifier = Modifier,
            enabled = sample.enabled,
            showFocus = sample.focused,
        )
    }
}

/** A Switch that flips its own value, so the track, thumb and check animations can be watched. */
@Composable
private fun SwitchToggleDemo() {
    var checked by remember { mutableStateOf(false) }
    Switch(checked = checked, onCheckedChange = { checked = it })
}

/** Tap to toggle the switch. The track fades, the thumb slides and resizes, and the check pops in. */
@Android254ComponentPreviews
@Composable
private fun SwitchInteractivePreview() {
    ComponentPreviewWrapper {
        SwitchToggleDemo()
    }
}

/** The same toggle under reduce motion. Everything snaps, with no slide or pop. */
@Android254ComponentPreviews
@Composable
private fun SwitchReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            SwitchToggleDemo()
        }
    }
}
