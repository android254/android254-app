package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme

private const val MANUAL_CODE_LENGTH = 6

fun filterManualCode(input: String): String =
    input
        .filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' }
        .uppercase()
        .take(MANUAL_CODE_LENGTH)

@Composable
fun ManualCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDone: () -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val shape = MaterialTheme.shapes.medium
    val codeStyle =
        MaterialTheme.typography.titleMedium.copy(
            fontFamily = Android254Theme.monoTypography.code.fontFamily,
        )
    val activeSlot =
        if (focused && enabled) {
            minOf(value.length, MANUAL_CODE_LENGTH - 1)
        } else {
            -1
        }

    val colorSpec = Android254Theme.motion.effects<Color>()
    val borderTarget =
        if (enabled) {
            scheme.outline
        } else {
            scheme.outlineVariant
        }
    val borderColor by animateColorAsState(borderTarget, colorSpec)
    val containerTarget =
        if (enabled) {
            scheme.surfaceContainerLowest
        } else {
            scheme.surfaceContainerHighest
        }
    val containerColor by animateColorAsState(containerTarget, colorSpec)
    val alphaTarget =
        if (enabled) {
            1f
        } else {
            Android254StateLayer.DISABLED_FIELD_OPACITY
        }
    val fieldAlpha by animateFloatAsState(alphaTarget, Android254Theme.motion.effects<Float>())
    val labelColor =
        if (enabled) {
            scheme.onSurface
        } else {
            scheme.onSurface.copy(alpha = Android254StateLayer.DISABLED_CONTENT_OPACITY)
        }

    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = labelColor)
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(filterManualCode(it)) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(sizes.fieldMinHeight)
                    .onFocusChanged { focused = it.isFocused },
            enabled = enabled,
            singleLine = true,
            textStyle = codeStyle.copy(color = Color.Transparent),
            cursorBrush = SolidColor(Color.Transparent),
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().height(sizes.fieldMinHeight).alpha(fieldAlpha)) {
                    Row(
                        Modifier.fillMaxWidth().height(sizes.fieldMinHeight),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        repeat(MANUAL_CODE_LENGTH) { index ->
                            val isActive = index == activeSlot
                            val slotBorderWidth =
                                if (isActive) {
                                    sizes.fieldFocusBorder
                                } else {
                                    sizes.outlineBorder
                                }
                            val slotBorderColor =
                                if (isActive) {
                                    scheme.primary
                                } else {
                                    borderColor
                                }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(containerColor, shape)
                                    .border(
                                        slotBorderWidth,
                                        slotBorderColor,
                                        shape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = value.getOrNull(index)?.toString().orEmpty(),
                                    style = codeStyle,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    inner()
                }
            },
        )
    }
}

internal data class ManualCodeSample(
    val value: String,
    val enabled: Boolean,
)

internal class ManualCodePreviewProvider : PreviewParameterProvider<ManualCodeSample> {
    override val values: Sequence<ManualCodeSample> =
        sequenceOf(
            ManualCodeSample(value = "", enabled = true),
            ManualCodeSample(value = "M4X", enabled = true),
            ManualCodeSample(value = "M4XK7Q", enabled = true),
            ManualCodeSample(value = "M4X", enabled = false),
        )
}

@Android254ComponentPreviews
@Composable
private fun ManualCodeFieldPreview(
    @PreviewParameter(ManualCodePreviewProvider::class) sample: ManualCodeSample,
) {
    ComponentPreviewWrapper {
        ManualCodeField(
            value = sample.value,
            onValueChange = {},
            label = "Ticket code",
            modifier = Modifier.fillMaxWidth(),
            enabled = sample.enabled,
        )
    }
}
