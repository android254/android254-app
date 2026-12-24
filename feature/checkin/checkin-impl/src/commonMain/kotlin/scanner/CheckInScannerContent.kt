package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ManualCodeField
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CheckInScannerContent(
    eventTitle: String?,
    camera: CameraPanelState,
    isChecking: Boolean,
    checkInFailed: Boolean,
    isManualEntryOpen: Boolean,
    manualCode: String,
    canSubmitCode: Boolean,
    onBack: () -> Unit,
    onAllowCamera: () -> Unit,
    onTypeCode: () -> Unit,
    onManualCodeChange: (String) -> Unit,
    onSubmitCode: () -> Unit,
    onDismissFailure: () -> Unit,
    viewfinder: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopBar(
                    title = stringResource(Android254Strings.CheckInScannerTitle),
                    onBack = onBack,
                    navigationIcon = Android254Icons.Close,
                    navigationDescription = stringResource(Android254Strings.TopBarClose),
                )
                if (eventTitle != null) {
                    Text(
                        text = eventTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.screenMargin),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    checkInFailed -> {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.CheckInFailedTitle),
                            body = stringResource(Android254Strings.CheckInFailedBody),
                            actionLabel = stringResource(Android254Strings.CheckInResultScanNext),
                            onAction = onDismissFailure,
                        )
                    }

                    else -> {
                        CameraPanel(
                            camera = camera,
                            isChecking = isChecking,
                            onAllowCamera = onAllowCamera,
                            viewfinder = viewfinder,
                        )
                    }
                }
            }
            if (!checkInFailed) {
                if (isManualEntryOpen) {
                    ManualCodeField(
                        value = manualCode,
                        onValueChange = onManualCodeChange,
                        label = stringResource(Android254Strings.CheckInManualCodeLabel),
                        modifier = Modifier.fillMaxWidth(),
                        onDone = {
                            if (canSubmitCode) {
                                onSubmitCode()
                            }
                        },
                    )
                    Button(
                        text = stringResource(Android254Strings.CheckInManualCodeSubmit),
                        onClick = onSubmitCode,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = canSubmitCode,
                    )
                } else {
                    Button(
                        text = stringResource(Android254Strings.CheckInScannerTypeCode),
                        onClick = onTypeCode,
                        style = ButtonStyle.Text,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPanel(
    camera: CameraPanelState,
    isChecking: Boolean,
    onAllowCamera: () -> Unit,
    viewfinder: @Composable () -> Unit,
) {
    val spacing = Android254Theme.spacing
    when (camera) {
        CameraPanelState.NeedsPermission -> {
            StateMessage(
                type = StateMessageType.Empty,
                title = stringResource(Android254Strings.CheckInPermissionTitle),
                body = stringResource(Android254Strings.CheckInPermissionBody),
                icon = Android254Icons.QrCodeScanner,
                actionLabel = stringResource(Android254Strings.CheckInPermissionAction),
                onAction = onAllowCamera,
            )
        }

        CameraPanelState.Denied -> {
            StateMessage(
                type = StateMessageType.Offline,
                title = stringResource(Android254Strings.CheckInDeniedTitle),
                body = stringResource(Android254Strings.CheckInDeniedBody),
                icon = Android254Icons.QrCodeScanner,
            )
        }

        CameraPanelState.Ready -> {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(Android254Theme.shapes.card),
                ) {
                    viewfinder()
                }
                Text(
                    text =
                        stringResource(
                            if (isChecking) {
                                Android254Strings.CheckInScannerChecking
                            } else {
                                Android254Strings.CheckInScannerHint
                            },
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private class CameraPanelStateProvider : PreviewParameterProvider<CameraPanelState> {
    override val values = CameraPanelState.entries.asSequence()
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerContentPreview(
    @PreviewParameter(CameraPanelStateProvider::class) camera: CameraPanelState,
) {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = camera,
            isChecking = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            checkInFailed = false,
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            onDismissFailure = {},
            viewfinder = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            },
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerCheckingPreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = true,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            checkInFailed = false,
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            onDismissFailure = {},
            viewfinder = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            },
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerFailedPreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = false,
            checkInFailed = true,
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onDismissFailure = {},
            viewfinder = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerManualEntryEmptyPreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = false,
            checkInFailed = false,
            isManualEntryOpen = true,
            manualCode = "",
            canSubmitCode = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onDismissFailure = {},
            viewfinder = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            },
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerManualEntryFullPreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = false,
            checkInFailed = false,
            isManualEntryOpen = true,
            manualCode = "M4XK7Q",
            canSubmitCode = true,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onDismissFailure = {},
            viewfinder = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            },
        )
    }
}

private const val PREVIEW_EVENT_TITLE = "Kotlin Nairobi Meetup"
