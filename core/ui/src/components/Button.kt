package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.elevation
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The Button styles from Figma (Actions, node 62:82). */
enum class ButtonStyle { Filled, Tonal, Outlined, Text, Inverse }

/**
 * The colours of one Button style. A transparent [border] or [disabledBorder] means no border.
 * [pressedOverlay] is the state layer drawn over the container while the button is pressed (enabled only).
 */
@Immutable
data class ButtonColorsSpec(
    val container: Color,
    val content: Color,
    val border: Color,
    val pressedOverlay: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
    val disabledBorder: Color,
)

/**
 * Colours from theme colour roles, following Figma. Filled and Inverse use a solid container. Tonal uses
 * primaryContainer. Outlined and Text have no container. Disabled Filled, Tonal and Inverse draw an onSurface
 * container at 12%, and every disabled label is onSurface at 38%.
 */
fun ButtonStyle.colors(colorScheme: ColorScheme): ButtonColorsSpec {
    val disabledContainer = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTAINER_OPACITY)
    val disabledContent = colorScheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTENT_OPACITY)
    return when (this) {
        ButtonStyle.Filled -> {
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

        ButtonStyle.Tonal -> {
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

        ButtonStyle.Outlined -> {
            ButtonColorsSpec(
                container = Color.Transparent,
                content = colorScheme.primary,
                border = colorScheme.outline,
                pressedOverlay = colorScheme.primary.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                disabledContainer = Color.Transparent,
                disabledContent = disabledContent,
                disabledBorder = colorScheme.outlineVariant,
            )
        }

        ButtonStyle.Text -> {
            ButtonColorsSpec(
                container = Color.Transparent,
                content = colorScheme.primary,
                border = Color.Transparent,
                pressedOverlay = colorScheme.primary.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                disabledContainer = Color.Transparent,
                disabledContent = disabledContent,
                disabledBorder = Color.Transparent,
            )
        }

        ButtonStyle.Inverse -> {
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

/** Only Filled takes Primary Glow: it's the single primary call to action on a screen. */
fun ButtonStyle.allowsGlow(): Boolean = this == ButtonStyle.Filled

/**
 * A pill button with an optional leading icon. It's at least 48dp tall. The label is single-line and truncates with
 * an ellipsis at large font sizes. The icon and label are centred in the pill, even when the button is wider than its
 * content. Pressed and focused states come from the interaction source. Focus draws the shared focus ring. Its label
 * and icon read as one button for TalkBack.
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Filled,
    enabled: Boolean = true,
    leadingIcon: DrawableResource? = null,
    glow: Boolean = false,
    trailingIcon: DrawableResource? = null,
) {
    val spacing = Android254Theme.spacing
    Button(
        text = text,
        onClick = onClick,
        colors = style.colors(MaterialTheme.colorScheme),
        horizontalPadding =
            if (style == ButtonStyle.Text) {
                spacing.space12
            } else {
                spacing.space24
            },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        glow = glow && style.allowsGlow(),
        trailingIcon = trailingIcon,
    )
}

/** The styled overload. It takes explicit [colors] and [horizontalPadding], for styles Figma doesn't draw. */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColorsSpec,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: DrawableResource? = null,
    glow: Boolean = false,
    trailingIcon: DrawableResource? = null,
) {
    val sizes = Android254Theme.sizes
    val shape = Android254Theme.shapes.button
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val showFocus = enabled && focused
    // Enabled changes fade the colours on the effects spring. Under reduce motion they snap.
    val colorSpec = Android254Theme.motion.effects<Color>()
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
    val hasBorder =
        (
            if (enabled) {
                colors.border
            } else {
                colors.disabledBorder
            }
        ) != Color.Transparent

    Row(
        modifier
            .then(
                if (glow) {
                    Modifier.elevation(Android254Theme.elevation.primaryGlow, shape)
                } else {
                    Modifier
                },
            ).defaultMinSize(minHeight = sizes.touchMin)
            .background(containerColor, shape)
            .stateLayer(colors.pressedOverlay, active = enabled && pressed, shape)
            .then(
                if (hasBorder) {
                    Modifier.border(sizes.outlineBorder, borderColor, shape)
                } else {
                    Modifier
                },
            ).focusRing(showFocus, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ).padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconMd),
                tint = contentColor,
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).naturalWidthWhenUnbounded(),
        )
        if (trailingIcon != null) {
            Icon(
                painter = painterResource(trailingIcon),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconMd),
                tint = contentColor,
            )
        }
    }
}

/** One Button sample for previews. */
data class ButtonSample(
    val style: ButtonStyle,
    val enabled: Boolean,
    val withIcon: Boolean,
    val glow: Boolean = false,
    val fillWidth: Boolean = false,
    val text: String = "Button",
)

class ButtonPreviewProvider : PreviewParameterProvider<ButtonSample> {
    override val values: Sequence<ButtonSample> =
        sequence {
            for (style in ButtonStyle.entries) {
                for (enabled in listOf(true, false)) {
                    yield(ButtonSample(style, enabled, withIcon = false))
                    yield(ButtonSample(style, enabled, withIcon = true))
                }
            }
            yield(ButtonSample(ButtonStyle.Filled, enabled = true, withIcon = false, glow = true))
            yield(ButtonSample(ButtonStyle.Filled, enabled = true, withIcon = true, glow = true))
            yield(ButtonSample(ButtonStyle.Filled, enabled = true, withIcon = false, fillWidth = true, text = "Save event"))
            yield(ButtonSample(ButtonStyle.Filled, enabled = true, withIcon = true, fillWidth = true, text = "Save event"))
            yield(
                ButtonSample(
                    ButtonStyle.Filled,
                    enabled = true,
                    withIcon = false,
                    fillWidth = true,
                    text = "Register for this event with a long label that truncates with an ellipsis",
                ),
            )
        }
}

@Android254ComponentPreviews
@Composable
private fun ButtonPreview(
    @PreviewParameter(ButtonPreviewProvider::class) sample: ButtonSample,
) {
    ComponentPreviewWrapper {
        Button(
            text = sample.text,
            onClick = {},
            style = sample.style,
            enabled = sample.enabled,
            leadingIcon =
                if (sample.withIcon) {
                    Android254Icons.Add
                } else {
                    null
                },
            glow = sample.glow,
            modifier =
                if (sample.fillWidth) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                },
        )
    }
}

/** Buttons in a horizontally scrolling row, where the width is unbounded. Every label must still show. */
@Android254ComponentPreviews
@Composable
private fun ButtonScrollingRowPreview() {
    ComponentPreviewWrapper {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            Button(text = "Register for event", onClick = {}, style = ButtonStyle.Filled, leadingIcon = Android254Icons.Add)
            Button(text = "Save", onClick = {}, style = ButtonStyle.Tonal)
            Button(text = "Share with a friend", onClick = {}, style = ButtonStyle.Outlined, trailingIcon = Android254Icons.Add)
        }
    }
}

/** Two Buttons in a Row with `height(IntrinsicSize.Min)`. Intrinsic measurement must not throw. */
@Android254ComponentPreviews
@Composable
private fun ButtonIntrinsicSizePreview() {
    ComponentPreviewWrapper {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
            Button(text = "Register", onClick = {}, style = ButtonStyle.Filled)
            Button(text = "Share with a friend", onClick = {}, style = ButtonStyle.Outlined, trailingIcon = Android254Icons.Add)
        }
    }
}
