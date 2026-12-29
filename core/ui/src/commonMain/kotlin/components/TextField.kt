package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

/**
 * The line under the field. An error replaces the supporting text, as in Figma. Null when both are null.
 */
fun textFieldMessage(
    supportingText: String?,
    errorText: String?,
): String? = errorText ?: supportingText

/** The counter shown after the field, as "length/max". Null when there is no [maxLength]. */
fun counterText(
    value: String,
    maxLength: Int?,
): String? = maxLength?.let { "${value.length}/$it" }

/** Caps [value] at [maxLength] characters. With no max, the value comes back unchanged. */
fun limitToMaxLength(
    value: String,
    maxLength: Int?,
): String = maxLength?.let { value.take(it) } ?: value

/** Whether the placeholder shows. It shows only while the value is empty and a placeholder is set. */
fun showPlaceholder(
    value: String,
    placeholder: String?,
): Boolean = value.isEmpty() && !placeholder.isNullOrEmpty()

/**
 * A labelled text field from Figma (Lists & inputs, node 68:262), single-line or multiline. The label sits above
 * the field. [supportingText] sits below it, and [errorText] replaces it with an error icon and error colours.
 * When [maxLength] is set, a counter shows "length/max" and input stops at the max. Figma draws the counter in
 * every state, faded when disabled. [keyboardOptions] picks the soft keyboard, such as a URI keyboard for a link,
 * and [keyboardActions] runs when its action key is pressed.
 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    maxLength: Int? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    TextFieldContent(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        supportingText = supportingText,
        errorText = errorText,
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        maxLength = maxLength,
        placeholder = placeholder,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        focused = focused,
        onFocusChange = { focused = it },
    )
}

/**
 * The stateless body of [TextField]. [focused] and [onFocusChange] are passed in, so previews can show the
 * Focused state without focusing a field.
 */
@Composable
internal fun TextFieldContent(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    supportingText: String?,
    errorText: String?,
    singleLine: Boolean,
    minLines: Int,
    enabled: Boolean,
    maxLength: Int?,
    placeholder: String?,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focused: Boolean,
    onFocusChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val isError = errorText != null
    val showFocus = enabled && focused

    // Colour and alpha changes (focus, error, enabled) fade on the effects spring. Under reduce motion they snap.
    val colorSpec = Android254Theme.motion.effects<Color>()
    val borderTarget =
        when {
            isError -> scheme.error
            !enabled -> scheme.outlineVariant
            showFocus -> scheme.primary
            else -> scheme.outline
        }
    val borderColor by animateColorAsState(borderTarget, colorSpec)
    val borderWidth =
        if (isError || showFocus) {
            sizes.fieldFocusBorder
        } else {
            sizes.outlineBorder
        }
    val containerTarget =
        if (enabled) {
            scheme.surfaceContainerLowest
        } else {
            scheme.surfaceContainerHighest
        }
    val containerColor by animateColorAsState(containerTarget, colorSpec)
    val fieldAlpha by animateFloatAsState(
        if (enabled) {
            1f
        } else {
            Android254StateLayer.DISABLED_FIELD_OPACITY
        },
        Android254Theme.motion.effects<Float>(),
    )
    val minHeight =
        if (singleLine) {
            sizes.fieldMinHeight
        } else {
            sizes.fieldMultilineMinHeight
        }
    val disabledAlpha = Android254StateLayer.DISABLED_CONTENT_OPACITY

    val labelColor by animateColorAsState(
        when {
            isError -> scheme.error
            enabled -> scheme.onSurface
            else -> scheme.onSurface.copy(alpha = disabledAlpha)
        },
        colorSpec,
    )
    val supportingColor by animateColorAsState(
        when {
            isError -> scheme.error
            enabled -> scheme.onSurfaceVariant
            else -> scheme.onSurfaceVariant.copy(alpha = disabledAlpha)
        },
        colorSpec,
    )
    val counterColor by animateColorAsState(
        if (enabled) {
            scheme.onSurfaceVariant
        } else {
            scheme.onSurfaceVariant.copy(alpha = disabledAlpha)
        },
        colorSpec,
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        // The label and the field are one node for TalkBack, which reads the label, then the value. While the value is
        // empty it reads the placeholder instead, because the placeholder Text is only composed then.
        Column(
            Modifier.semantics(mergeDescendants = true) { errorText?.let { error(it) } },
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Text(label, style = typography.labelLarge, color = labelColor)
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(fieldAlpha)
                    .heightIn(min = minHeight)
                    .background(containerColor, MaterialTheme.shapes.medium)
                    .border(borderWidth, borderColor, MaterialTheme.shapes.medium)
                    .padding(spacing.space16),
                horizontalArrangement = Arrangement.spacedBy(spacing.space12),
                verticalAlignment =
                    if (singleLine) {
                        Alignment.CenterVertically
                    } else {
                        Alignment.Top
                    },
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(limitToMaxLength(it, maxLength)) },
                    modifier =
                        Modifier
                            .weight(1f)
                            .onFocusChanged { onFocusChange(it.isFocused) },
                    enabled = enabled,
                    singleLine = singleLine,
                    minLines = minLines,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    textStyle = typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush =
                        SolidColor(
                            if (isError) {
                                scheme.error
                            } else {
                                scheme.primary
                            },
                        ),
                    decorationBox = { inner ->
                        Box(
                            contentAlignment =
                                if (singleLine) {
                                    Alignment.CenterStart
                                } else {
                                    Alignment.TopStart
                                },
                        ) {
                            if (showPlaceholder(value, placeholder)) {
                                Text(
                                    placeholder.orEmpty(),
                                    style = typography.bodyLarge,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (isError) {
                    Icon(
                        painter = painterResource(Android254Icons.Error),
                        contentDescription = null,
                        modifier = Modifier.size(sizes.iconLg),
                        tint = scheme.error,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val message = textFieldMessage(supportingText, errorText)
            if (message != null) {
                Text(
                    message,
                    modifier = Modifier.weight(1f),
                    style = typography.bodySmall,
                    color = supportingColor,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            counterText(value, maxLength)?.let {
                Text(it, style = Android254Theme.monoTypography.meta, color = counterColor)
            }
        }
    }
}

/** The Figma states of a TextField. */
internal enum class TextFieldPreviewState { Enabled, Focused, Error, Disabled }

/** One TextField sample for previews. */
internal data class TextFieldSample(
    val singleLine: Boolean,
    val state: TextFieldPreviewState,
)

internal class TextFieldPreviewProvider : PreviewParameterProvider<TextFieldSample> {
    override val values: Sequence<TextFieldSample> =
        sequence {
            for (singleLine in listOf(true, false)) {
                for (state in TextFieldPreviewState.entries) {
                    yield(TextFieldSample(singleLine, state))
                }
            }
        }
}

@Android254ComponentPreviews
@Composable
private fun TextFieldPreview(
    @PreviewParameter(TextFieldPreviewProvider::class) sample: TextFieldSample,
) {
    val text =
        if (sample.singleLine) {
            "Demystifying KSP in Compose"
        } else {
            "Kotlin Symbol Processing powers Room, Moshi and Hilt. This talk walks through writing a processor for Compose previews."
        }
    ComponentPreviewWrapper {
        TextFieldContent(
            value =
                if (sample.state == TextFieldPreviewState.Enabled) {
                    ""
                } else {
                    text
                },
            onValueChange = {},
            label = "Talk title",
            modifier = Modifier.fillMaxWidth(),
            supportingText = "Keep it under 60 characters",
            errorText =
                if (sample.state == TextFieldPreviewState.Error) {
                    "Title is required"
                } else {
                    null
                },
            singleLine = sample.singleLine,
            minLines = 1,
            enabled = sample.state != TextFieldPreviewState.Disabled,
            maxLength =
                if (sample.singleLine) {
                    60
                } else {
                    600
                },
            placeholder =
                if (sample.state == TextFieldPreviewState.Enabled) {
                    "e.g. Demystifying KSP in Compose"
                } else {
                    null
                },
            keyboardOptions = KeyboardOptions.Default,
            focused = sample.state == TextFieldPreviewState.Focused,
            onFocusChange = {},
        )
    }
}
