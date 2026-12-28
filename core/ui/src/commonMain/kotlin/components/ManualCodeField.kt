package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper

const val MANUAL_CODE_LENGTH = 6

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
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    onDone: () -> Unit = {},
) {
    TextField(
        value = value,
        onValueChange = { onValueChange(filterManualCode(it)) },
        label = label,
        modifier = modifier,
        supportingText = supportingText,
        errorText = errorText,
        enabled = enabled,
        placeholder = placeholder,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

internal data class ManualCodeSample(
    val value: String,
    val enabled: Boolean,
    val errorText: String? = null,
)

internal class ManualCodePreviewProvider : PreviewParameterProvider<ManualCodeSample> {
    override val values: Sequence<ManualCodeSample> =
        sequenceOf(
            ManualCodeSample(value = "", enabled = true),
            ManualCodeSample(value = "M4X", enabled = true),
            ManualCodeSample(value = "M4XK7Q", enabled = true),
            ManualCodeSample(value = "ZZ99ZZ", enabled = true, errorText = "Not on the RSVP list"),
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
            placeholder = "e.g. KK7F3Q",
            supportingText = "If the QR won’t scan, type the 6-character code",
            errorText = sample.errorText,
            enabled = sample.enabled,
        )
    }
}
