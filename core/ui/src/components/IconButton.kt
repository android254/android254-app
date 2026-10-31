package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.MotionSpeed
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The IconButton styles from Figma (Actions, node 64:56). */
enum class IconButtonStyle { Standard, Tonal, Filled, Outlined }

/**
 * Colours from theme colour roles for one IconButton style. [selected] is `null` for a plain button, and
 * `true` or `false` for a toggle.
 *
 * A plain button (`null`) follows Figma. A toggle follows Material 3's icon toggle-button defaults, because
 * Figma draws no toggle state for Tonal, Filled and Outlined. Standard's toggle matches its plain colours,
 * and Standard selected follows Figma (primary icon). Disabled Filled, Tonal and selected Outlined draw an
 * onSurface container at 12%, and every disabled icon is onSurface at 38%.
 */
fun IconButtonStyle.colors(
    selected: Boolean?,
    colorScheme: ColorScheme,
): ButtonColorsSpec {
    val disabledContainer = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTAINER_OPACITY)
    val disabledContent = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTENT_OPACITY)
    val onSurfaceVariantOverlay = colorScheme.onSurfaceVariant.copy(alpha = Android254StateLayer.PRESSED_OPACITY)
    return when (this) {
        IconButtonStyle.Standard -> {
            if (selected == true) {
                ButtonColorsSpec(
                    container = Color.Transparent,
                    content = colorScheme.primary,
                    border = Color.Transparent,
                    pressedOverlay = onSurfaceVariantOverlay,
                    disabledContainer = Color.Transparent,
                    disabledContent = disabledContent,
                    disabledBorder = Color.Transparent,
                )
            } else {
                ButtonColorsSpec(
                    container = Color.Transparent,
                    content = colorScheme.onSurfaceVariant,
                    border = Color.Transparent,
                    pressedOverlay = onSurfaceVariantOverlay,
                    disabledContainer = Color.Transparent,
                    disabledContent = disabledContent,
                    disabledBorder = Color.Transparent,
                )
            }
        }

        IconButtonStyle.Tonal -> {
            when (selected) {
                null -> {
                    ButtonColorsSpec(
                        container = colorScheme.primaryContainer,
                        content = colorScheme.onPrimaryContainer,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.onPrimaryContainer.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }

                false -> {
                    ButtonColorsSpec(
                        container = colorScheme.secondaryContainer,
                        content = colorScheme.onSecondaryContainer,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.onSecondaryContainer.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }

                true -> {
                    ButtonColorsSpec(
                        container = colorScheme.secondary,
                        content = colorScheme.onSecondary,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.onSecondary.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }
            }
        }

        IconButtonStyle.Filled -> {
            when (selected) {
                null -> {
                    ButtonColorsSpec(
                        container = colorScheme.primary,
                        content = colorScheme.onPrimary,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.onPrimary.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }

                false -> {
                    ButtonColorsSpec(
                        container = colorScheme.surfaceContainer,
                        content = colorScheme.onSurfaceVariant,
                        border = Color.Transparent,
                        pressedOverlay = onSurfaceVariantOverlay,
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }

                true -> {
                    ButtonColorsSpec(
                        container = colorScheme.primary,
                        content = colorScheme.onPrimary,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.onPrimary.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }
            }
        }

        IconButtonStyle.Outlined -> {
            when (selected) {
                null -> {
                    ButtonColorsSpec(
                        container = Color.Transparent,
                        content = colorScheme.onSurfaceVariant,
                        border = colorScheme.outline,
                        pressedOverlay = onSurfaceVariantOverlay,
                        disabledContainer = Color.Transparent,
                        disabledContent = disabledContent,
                        disabledBorder = colorScheme.outlineVariant,
                    )
                }

                false -> {
                    ButtonColorsSpec(
                        container = Color.Transparent,
                        content = colorScheme.onSurfaceVariant,
                        border = colorScheme.outlineVariant,
                        pressedOverlay = onSurfaceVariantOverlay,
                        disabledContainer = Color.Transparent,
                        disabledContent = disabledContent,
                        disabledBorder = colorScheme.outlineVariant,
                    )
                }

                true -> {
                    ButtonColorsSpec(
                        container = colorScheme.inverseSurface,
                        content = colorScheme.inverseOnSurface,
                        border = Color.Transparent,
                        pressedOverlay = colorScheme.inverseOnSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                        disabledContainer = disabledContainer,
                        disabledContent = disabledContent,
                        disabledBorder = Color.Transparent,
                    )
                }
            }
        }
    }
}

/**
 * An icon in a 40dp container, inside a touch target of at least 48dp. Pass [selected] as `null` for a plain
 * button, or as `true` or `false` for a toggle. Pressed and focused states come from the interaction source.
 * Focus draws the shared focus ring. [contentDescription] names the button for TalkBack.
 */
@Composable
fun IconButton(
    icon: DrawableResource,
    contentDescription: String?,
    onClick: () -> Unit,
    colors: ButtonColorsSpec,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    enabled: Boolean = true,
) {
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.pill
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val motion = Android254Theme.motion
    val colorSpec = motion.effects<Color>()
    val showFocus = enabled && focused
    // Colour changes (selection, enabled) fade on the effects spring. Under reduce motion they snap.
    val containerColor by animateColorAsState(
        if (enabled) {
            colors.container
        } else {
            colors.disabledContainer
        },
        colorSpec,
    )
    val contentColor by animateColorAsState(
        if (enabled) {
            colors.content
        } else {
            colors.disabledContent
        },
        colorSpec,
    )
    val borderColor by animateColorAsState(
        if (enabled) {
            colors.border
        } else {
            colors.disabledBorder
        },
        colorSpec,
    )
    // A new icon (Bookmark to BookmarkFilled, say) scales and fades in on the spatial fast spring, with a bounce.
    val iconFade = motion.spatial<Float>(MotionSpeed.Fast)
    val iconScaleIn = Android254MotionTokens.BADGE_POP_FROM_SCALE

    // A toggle (non-null selected) exposes its checked state to TalkBack. A plain button does not.
    val touchModifier =
        if (selected != null) {
            Modifier.selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
        } else {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
        }

    Box(
        modifier
            .defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin)
            .then(touchModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(sizes.iconContainer)
                .background(containerColor, shape)
                .stateLayer(colors.pressedOverlay, active = enabled && pressed, shape)
                .border(sizes.outlineBorder, borderColor, shape)
                .focusRing(showFocus, shape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    (fadeIn(iconFade) + scaleIn(iconFade, initialScale = iconScaleIn)) togetherWith
                        (fadeOut(iconFade) + scaleOut(iconFade, targetScale = iconScaleIn))
                },
                label = "IconButtonIcon",
            ) { target ->
                Icon(
                    painter = painterResource(target),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(sizes.iconLg),
                    tint = contentColor,
                )
            }
        }
    }
}

/**
 * The typed overload. It takes a [style] and maps it to colours with [IconButtonStyle.colors]. Pass [selected] as
 * `null` for a plain button, or as `true` or `false` for a toggle.
 */
@Composable
fun IconButton(
    icon: DrawableResource,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Standard,
    selected: Boolean? = null,
    enabled: Boolean = true,
) {
    IconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        colors = style.colors(selected, MaterialTheme.colorScheme),
        modifier = modifier,
        selected = selected,
        enabled = enabled,
    )
}

/** One IconButton sample for previews. [selected] is `null` for a plain button. */
data class IconButtonSample(
    val style: IconButtonStyle,
    val selected: Boolean?,
    val enabled: Boolean,
)

class IconButtonPreviewProvider : PreviewParameterProvider<IconButtonSample> {
    override val values: Sequence<IconButtonSample> =
        sequence {
            for (style in IconButtonStyle.entries) {
                for (selected in listOf(null, false, true)) {
                    for (enabled in listOf(true, false)) {
                        yield(IconButtonSample(style, selected, enabled))
                    }
                }
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun IconButtonPreview(
    @PreviewParameter(IconButtonPreviewProvider::class) sample: IconButtonSample,
) {
    ComponentPreviewWrapper {
        IconButton(
            icon = Android254Icons.Bookmark,
            contentDescription = "Save",
            onClick = {},
            style = sample.style,
            selected = sample.selected,
            enabled = sample.enabled,
        )
    }
}

/** A Standard IconButton that toggles its own saved state, swapping the bookmark icon. */
@Composable
private fun IconButtonToggleDemo() {
    var saved by remember { mutableStateOf(false) }
    IconButton(
        icon =
            if (saved) {
                Android254Icons.BookmarkFilled
            } else {
                Android254Icons.Bookmark
            },
        contentDescription = "Save",
        onClick = { saved = !saved },
        style = IconButtonStyle.Standard,
        selected = saved,
    )
}

/** Tap to toggle. The colours fade, and the icon swaps with a scale bounce. */
@Android254ComponentPreviews
@Composable
private fun IconButtonInteractivePreview() {
    ComponentPreviewWrapper {
        IconButtonToggleDemo()
    }
}

/** The same toggle under reduce motion. Everything snaps, with no fade or bounce. */
@Android254ComponentPreviews
@Composable
private fun IconButtonReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            IconButtonToggleDemo()
        }
    }
}
