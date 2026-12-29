package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Spacing
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.MonoTypography
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private const val FULL_TIME_LABEL = "Full-time"
private const val COROUTINES_TALK_LABEL = "Kotlin coroutines and structured concurrency in practice"

/** The Chip styles from Figma (Actions, node 64:110). */
enum class ChipStyle { Assist, Filter, Topic }

/**
 * Whether [style] has a selected state. Assist has no selected variant in Figma, so it ignores `selected` and
 * always draws unselected. Filter and Topic toggle.
 */
fun ChipStyle.allowsSelected(): Boolean = this != ChipStyle.Assist

/** Whether a chip in [style] draws a check. Only a selected Filter or Topic does, as in Figma. */
fun ChipStyle.showsCheck(selected: Boolean): Boolean = allowsSelected() && selected

/** Whether [style] has a count pill. Only Topic does, as in Figma. */
fun ChipStyle.showsCount(): Boolean = this == ChipStyle.Topic

/** Colours of the count pill in a Topic chip. */
data class ChipCountColors(
    val container: Color,
    val content: Color,
)

/**
 * Colours from theme colour roles for one Chip style and selection, following Figma. [selected] has no effect
 * on Assist. Enabled and pressed colours come from Figma. Filter's disabled states follow Figma too.
 *
 * Topic's disabled colours are derived, because Figma draws no Topic Disabled state and no selected Pressed
 * state. Topic disabled uses an onSurface container at 12% with onSurface content at 38%, and no border, as
 * Button and IconButton do. Topic selected pressed uses the onPrimaryContainer overlay at 10%, as Filter
 * selected pressed does. Both are derived until Figma draws them.
 */
fun ChipStyle.colors(
    selected: Boolean,
    colorScheme: ColorScheme,
): ButtonColorsSpec {
    val isSelected = selected && allowsSelected()
    val disabledContent = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTENT_OPACITY)
    val disabledSelectedContainer = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTAINER_OPACITY)
    return when (this) {
        ChipStyle.Assist -> {
            ButtonColorsSpec(
                container = Color.Transparent,
                content = colorScheme.onSurface,
                border = colorScheme.outline,
                pressedOverlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                disabledContainer = Color.Transparent,
                disabledContent = disabledContent,
                disabledBorder = colorScheme.outlineVariant,
            )
        }

        ChipStyle.Filter -> {
            if (isSelected) {
                ButtonColorsSpec(
                    container = colorScheme.primaryContainer,
                    content = colorScheme.onPrimaryContainer,
                    border = Color.Transparent,
                    pressedOverlay = colorScheme.onPrimaryContainer.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    disabledContainer = disabledSelectedContainer,
                    disabledContent = disabledContent,
                    disabledBorder = Color.Transparent,
                )
            } else {
                ButtonColorsSpec(
                    container = Color.Transparent,
                    content = colorScheme.onSurfaceVariant,
                    border = colorScheme.outline,
                    pressedOverlay = colorScheme.onSurfaceVariant.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    disabledContainer = Color.Transparent,
                    disabledContent = disabledContent,
                    disabledBorder = colorScheme.outlineVariant,
                )
            }
        }

        ChipStyle.Topic -> {
            if (isSelected) {
                ButtonColorsSpec(
                    container = colorScheme.primaryContainer,
                    content = colorScheme.onPrimaryContainer,
                    border = Color.Transparent,
                    pressedOverlay = colorScheme.onPrimaryContainer.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    disabledContainer = disabledSelectedContainer,
                    disabledContent = disabledContent,
                    disabledBorder = Color.Transparent,
                )
            } else {
                ButtonColorsSpec(
                    container = Color.Transparent,
                    content = colorScheme.onSurfaceVariant,
                    border = colorScheme.outline,
                    pressedOverlay = colorScheme.onSurfaceVariant.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    disabledContainer = disabledSelectedContainer,
                    disabledContent = disabledContent,
                    disabledBorder = Color.Transparent,
                )
            }
        }
    }
}

/**
 * Colours of the count pill for [style], or `null` when the style has no count. The pill is surfaceContainerHighest
 * when unselected and primary when selected, as in Figma. A disabled chip draws its count in the disabled colours.
 */
fun ChipStyle.countColors(
    selected: Boolean,
    colorScheme: ColorScheme,
): ChipCountColors? {
    if (!showsCount()) {
        return null
    }
    return if (selected && allowsSelected()) {
        ChipCountColors(container = colorScheme.primary, content = colorScheme.onPrimary)
    } else {
        ChipCountColors(container = colorScheme.surfaceContainerHighest, content = colorScheme.onSurfaceVariant)
    }
}

/** The label style for [style]: Topic uses the mono meta style, and the others use Label/Large. */
fun ChipStyle.labelStyle(
    typography: Typography,
    monoTypography: MonoTypography,
): TextStyle =
    if (this == ChipStyle.Topic) {
        monoTypography.meta
    } else {
        typography.labelLarge
    }

/** The horizontal padding of a chip, from its start and end edges. */
data class ChipInsets(
    val start: Dp,
    val end: Dp,
)

/**
 * The padding from Figma. Assist is 8dp start and 16dp end. Unselected Filter is 16dp on both sides, and selected
 * Filter is 8dp start and 16dp end to fit its check. Topic is 12dp start and 8dp end.
 */
fun ChipStyle.insets(
    selected: Boolean,
    spacing: Android254Spacing,
): ChipInsets {
    val isSelected = selected && allowsSelected()
    return when (this) {
        ChipStyle.Assist -> {
            ChipInsets(start = spacing.space8, end = spacing.space16)
        }

        ChipStyle.Filter -> {
            if (isSelected) {
                ChipInsets(start = spacing.space8, end = spacing.space16)
            } else {
                ChipInsets(start = spacing.space16, end = spacing.space16)
            }
        }

        ChipStyle.Topic -> {
            ChipInsets(start = spacing.space12, end = spacing.space8)
        }
    }
}

/**
 * A pill of 32dp visual height inside a touch target of at least 48dp. [selected] is `null` for a plain chip, and
 * `true` or `false` for a toggle. Pressed and focused come from the interaction source. Focus draws the shared focus
 * ring. The count shows only when both [count] and [countColors] are set. A null [onClick] draws the same pill as a
 * label that can't be pressed and isn't announced as a button.
 * Set [animateSelection] to false to update the check and content width immediately.
 */
@Composable
fun Chip(
    label: String,
    onClick: (() -> Unit)?,
    colors: ButtonColorsSpec,
    labelStyle: TextStyle,
    insets: ChipInsets,
    modifier: Modifier = Modifier,
    leadingIcon: DrawableResource? = null,
    showCheck: Boolean = false,
    selected: Boolean? = null,
    count: String? = null,
    countColors: ChipCountColors? = null,
    enabled: Boolean = true,
    animateSelection: Boolean = true,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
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
    val countTarget =
        countColors?.let {
            if (enabled) {
                it
            } else {
                ChipCountColors(container = colors.disabledContainer, content = colors.disabledContent)
            }
        }
    val countContainer by animateColorAsState(countTarget?.container ?: Color.Transparent, colorSpec)
    val countContent by animateColorAsState(countTarget?.content ?: Color.Transparent, colorSpec)

    // A toggle (non-null selected) exposes its checked state to TalkBack. A plain chip does not.
    val touchModifier =
        if (onClick == null) {
            Modifier.semantics(mergeDescendants = true) {}
        } else if (selected != null) {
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
            .defaultMinSize(minHeight = sizes.touchMin)
            .then(touchModifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .defaultMinSize(minHeight = sizes.chipHeight)
                .then(
                    if (animateSelection) {
                        Modifier.animateContentSize(motion.spatial<IntSize>())
                    } else {
                        Modifier
                    },
                ).background(containerColor, shape)
                .stateLayer(colors.pressedOverlay, active = enabled && pressed, shape)
                .border(sizes.outlineBorder, borderColor, shape)
                .focusRing(showFocus, shape)
                .padding(start = insets.start, end = insets.end),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space8, Alignment.CenterHorizontally),
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconMd),
                    tint = contentColor,
                )
            }
            // The check scales and fades in on the spatial spring. The Row's animateContentSize animates the width.
            if (animateSelection) {
                AnimatedVisibility(
                    visible = showCheck,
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
                        modifier = Modifier.size(sizes.iconMd),
                        tint = contentColor,
                    )
                }
            } else if (showCheck) {
                Icon(
                    painter = painterResource(Android254Icons.Check),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconMd),
                    tint = contentColor,
                )
            }
            Text(
                text = label,
                style = labelStyle,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (count != null && countTarget != null) {
                Box(
                    Modifier
                        .defaultMinSize(minHeight = sizes.chipCountHeight)
                        .background(countContainer, Android254Theme.shapes.pill)
                        .padding(horizontal = spacing.space4),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = count,
                        style = MaterialTheme.typography.labelSmall,
                        color = countContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The typed overload. It takes a [style] and maps it to colours, padding and label type with the pure mappers above.
 * [selected] is ignored for Assist. [count] shows only for Topic. [leadingIcon] comes from `Android254Icons` and is
 * drawn for any style. A selected Filter or Topic draws a check.
 */
@Composable
fun Chip(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    style: ChipStyle = ChipStyle.Assist,
    selected: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: DrawableResource? = null,
    count: String? = null,
    animateSelection: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Chip(
        label = label,
        onClick = onClick,
        colors = style.colors(selected, scheme),
        labelStyle = style.labelStyle(MaterialTheme.typography, Android254Theme.monoTypography),
        insets = style.insets(selected, Android254Theme.spacing),
        modifier = modifier,
        leadingIcon = leadingIcon,
        showCheck = style.showsCheck(selected),
        selected =
            if (style.allowsSelected()) {
                selected
            } else {
                null
            },
        count = count.takeIf { style.showsCount() },
        countColors = style.countColors(selected, scheme),
        enabled = enabled,
        animateSelection = animateSelection,
    )
}

/** One Chip sample for previews. [count] is only drawn for Topic. */
data class ChipSample(
    val style: ChipStyle,
    val selected: Boolean,
    val enabled: Boolean,
    val count: String?,
)

class ChipPreviewProvider : PreviewParameterProvider<ChipSample> {
    override val values: Sequence<ChipSample> =
        sequence {
            for (style in ChipStyle.entries) {
                for (selected in listOf(false, true)) {
                    for (enabled in listOf(true, false)) {
                        yield(
                            ChipSample(
                                style,
                                selected,
                                enabled,
                                count =
                                    if (style.showsCount()) {
                                        "12"
                                    } else {
                                        null
                                    },
                            ),
                        )
                    }
                }
            }
            // Topic without its count.
            for (selected in listOf(false, true)) {
                for (enabled in listOf(true, false)) {
                    yield(ChipSample(ChipStyle.Topic, selected, enabled, count = null))
                }
            }
        }
}

private fun previewLabel(style: ChipStyle): String =
    if (style == ChipStyle.Topic) {
        "Jetpack Compose"
    } else {
        "Kotlin 2.0+"
    }

@Android254ComponentPreviews
@Composable
private fun ChipPreview(
    @PreviewParameter(ChipPreviewProvider::class) sample: ChipSample,
) {
    ComponentPreviewWrapper {
        Chip(
            label = previewLabel(sample.style),
            onClick = {},
            style = sample.style,
            selected = sample.selected,
            enabled = sample.enabled,
            leadingIcon =
                if (sample.style == ChipStyle.Assist) {
                    Android254Icons.CalendarMonth
                } else {
                    null
                },
            count = sample.count,
        )
    }
}

/**
 * A long label in a narrow chip and a full-width chip. The label truncates with an ellipsis, and the icon and label
 * stay together as one centred group.
 */
@Android254ComponentPreviews
@Composable
private fun ChipEllipsisLabelPreview() {
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Chip(
                label = COROUTINES_TALK_LABEL,
                onClick = {},
                style = ChipStyle.Filter,
                selected = true,
                modifier = Modifier.width(160.dp),
            )
            Chip(
                label = COROUTINES_TALK_LABEL,
                onClick = {},
                style = ChipStyle.Assist,
                leadingIcon = Android254Icons.CalendarMonth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** A selected and an unselected Filter chip side by side. The selected one draws the check and its container. */
@Android254ComponentPreviews
@Composable
private fun ChipSelectedPairPreview() {
    ComponentPreviewWrapper {
        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Chip(label = FULL_TIME_LABEL, onClick = {}, style = ChipStyle.Filter, selected = true)
            Chip(label = FULL_TIME_LABEL, onClick = {}, style = ChipStyle.Filter)
        }
    }
}

/** Chips in a horizontally scrolling row, where the width is unbounded. Every label must still show. */
@Android254ComponentPreviews
@Composable
private fun ChipScrollingRowPreview() {
    ComponentPreviewWrapper {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            Chip(label = FULL_TIME_LABEL, onClick = {}, style = ChipStyle.Filter, selected = true)
            Chip(label = "Part-time", onClick = {}, style = ChipStyle.Filter)
            Chip(label = "Remote", onClick = {}, style = ChipStyle.Topic, count = "12")
        }
    }
}

/**
 * A long label in every style. The 200% font scale preview is the check that it truncates with an ellipsis and
 * doesn't clip.
 */
@Android254ComponentPreviews
@Composable
private fun ChipLongLabelPreview() {
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Chip(
                label = COROUTINES_TALK_LABEL,
                onClick = {},
                style = ChipStyle.Assist,
                leadingIcon = Android254Icons.CalendarMonth,
            )
            Chip(
                label = COROUTINES_TALK_LABEL,
                onClick = {},
                style = ChipStyle.Filter,
                selected = true,
            )
            Chip(
                label = COROUTINES_TALK_LABEL,
                onClick = {},
                style = ChipStyle.Topic,
                selected = true,
                count = "12",
            )
        }
    }
}

/** A Filter chip that flips its own selection, so the colour and check animations can be watched. */
@Composable
private fun ChipToggleDemo() {
    var selected by remember { mutableStateOf(false) }
    Chip(
        label = "Jetpack Compose",
        onClick = { selected = !selected },
        style = ChipStyle.Filter,
        selected = selected,
    )
}

/** Tap to toggle the chip. The colours fade and the check springs in. */
@Android254ComponentPreviews
@Composable
private fun ChipInteractivePreview() {
    ComponentPreviewWrapper {
        ChipToggleDemo()
    }
}

/** The same toggle under reduce motion. Everything snaps, with no fade or spring. */
@Android254ComponentPreviews
@Composable
private fun ChipReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            ChipToggleDemo()
        }
    }
}

/** Two Chips in a Row with `height(IntrinsicSize.Min)`. Intrinsic measurement must not throw. */
@Android254ComponentPreviews
@Composable
private fun ChipIntrinsicSizePreview() {
    ComponentPreviewWrapper {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Chip(label = FULL_TIME_LABEL, onClick = {}, style = ChipStyle.Filter, selected = true)
            Chip(label = "Remote", onClick = {}, style = ChipStyle.Topic, count = "12")
        }
    }
}
