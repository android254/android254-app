package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetContent
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ManualCodeField
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualCodeSheet(
    code: String,
    isChecking: Boolean,
    canSubmit: Boolean,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    Android254BottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Android254Strings.CheckInScannerEnterCode),
        closeContentDescription = stringResource(Android254Strings.SheetClose),
        lightStatusBarIcons = true,
    ) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        ManualCodeSheetContent(
            code = code,
            isChecking = isChecking,
            canSubmit = canSubmit,
            onCodeChange = onCodeChange,
            onSubmit = onSubmit,
            fieldModifier = Modifier.focusRequester(focusRequester),
        )
    }
}

@Composable
private fun ColumnScope.ManualCodeSheetContent(
    code: String,
    isChecking: Boolean,
    canSubmit: Boolean,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    fieldModifier: Modifier = Modifier,
) {
    Column(
        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16),
    ) {
        ManualCodeField(
            value = code,
            onValueChange = onCodeChange,
            label = stringResource(Android254Strings.CheckInManualCodeLabel),
            modifier = fieldModifier.fillMaxWidth(),
            placeholder = stringResource(Android254Strings.CheckInManualCodePlaceholder),
            supportingText = stringResource(Android254Strings.CheckInManualCodeHelp),
            enabled = !isChecking,
            onDone = onSubmit,
        )
        Button(
            text =
                if (isChecking) {
                    stringResource(Android254Strings.CheckInScannerChecking)
                } else {
                    stringResource(Android254Strings.CheckInManualCodeSubmit)
                },
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = canSubmit,
        )
    }
}

private data class ManualCodeSheetSample(
    val code: String,
    val isChecking: Boolean = false,
    val canSubmit: Boolean = false,
)

private class ManualCodeSheetSampleProvider : PreviewParameterProvider<ManualCodeSheetSample> {
    override val values =
        sequenceOf(
            ManualCodeSheetSample(code = ""),
            ManualCodeSheetSample(code = "M4XK7Q", canSubmit = true),
            ManualCodeSheetSample(code = "M4XK7Q", isChecking = true),
        )
}

@Android254ComponentPreviews
@Composable
private fun ManualCodeSheetPreview(
    @PreviewParameter(ManualCodeSheetSampleProvider::class) sample: ManualCodeSheetSample,
) {
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = stringResource(Android254Strings.CheckInScannerEnterCode),
            onClose = {},
            closeContentDescription = stringResource(Android254Strings.SheetClose),
        ) {
            ManualCodeSheetContent(
                code = sample.code,
                isChecking = sample.isChecking,
                canSubmit = sample.canSubmit,
                onCodeChange = {},
                onSubmit = {},
            )
        }
    }
}
