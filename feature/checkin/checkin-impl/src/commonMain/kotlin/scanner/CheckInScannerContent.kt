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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ManualCodeField
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInFailure
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CheckInScannerContent(
    eventTitle: String?,
    camera: CameraPanelState,
    isChecking: Boolean,
    isManualEntryOpen: Boolean,
    manualCode: String,
    canSubmitCode: Boolean,
    failure: CheckInFailure?,
    isOffline: Boolean,
    onBack: () -> Unit,
    onAllowCamera: () -> Unit,
    onTypeCode: () -> Unit,
    onManualCodeChange: (String) -> Unit,
    onSubmitCode: () -> Unit,
    onRetry: () -> Unit,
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
            if (isOffline) {
                InlineNote(
                    text = stringResource(Android254Strings.CheckInOfflineNote),
                    tone = InlineNoteTone.Warning,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (failure != null) {
                    CheckInFailureMessage(
                        failure = failure,
                        onRetry = onRetry,
                        onDismiss = onDismissFailure,
                    )
                } else {
                    CameraPanel(
                        camera = camera,
                        isChecking = isChecking,
                        onAllowCamera = onAllowCamera,
                        viewfinder = viewfinder,
                    )
                }
            }
            if (failure == null) {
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
private fun CheckInFailureMessage(
    failure: CheckInFailure,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val copy = failure.copy()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StateMessage(
            type = StateMessageType.Error,
            title = stringResource(copy.title),
            body = stringResource(copy.body),
            icon = Android254Icons.Warning,
            actionLabel = stringResource(copy.actionLabel),
            onAction =
                if (failure == CheckInFailure.Retryable) {
                    onRetry
                } else {
                    onDismiss
                },
        )
        if (failure == CheckInFailure.Retryable) {
            Button(
                text = stringResource(Android254Strings.CheckInResultScanNext),
                onClick = onDismiss,
                style = ButtonStyle.Text,
            )
        }
    }
}

private class CheckInFailureCopy(
    val title: StringResource,
    val body: StringResource,
    val actionLabel: StringResource,
)

private fun CheckInFailure.copy(): CheckInFailureCopy =
    when (this) {
        CheckInFailure.Retryable -> {
            CheckInFailureCopy(
                Android254Strings.CheckInFailureRetryableTitle,
                Android254Strings.CheckInFailureRetryableBody,
                Android254Strings.CheckInFailureRetry,
            )
        }

        CheckInFailure.NotATicket -> {
            CheckInFailureCopy(
                Android254Strings.CheckInFailureNotATicketTitle,
                Android254Strings.CheckInFailureNotATicketBody,
                Android254Strings.CheckInResultScanNext,
            )
        }

        CheckInFailure.NotOrganiser -> {
            CheckInFailureCopy(
                Android254Strings.CheckInFailureNotOrganiserTitle,
                Android254Strings.CheckInFailureNotOrganiserBody,
                Android254Strings.CheckInFailureClose,
            )
        }

        CheckInFailure.OnlineEvent -> {
            CheckInFailureCopy(
                Android254Strings.CheckInFailureOnlineEventTitle,
                Android254Strings.CheckInFailureOnlineEventBody,
                Android254Strings.CheckInFailureClose,
            )
        }

        CheckInFailure.EventNotFound -> {
            CheckInFailureCopy(
                Android254Strings.CheckInFailureEventNotFoundTitle,
                Android254Strings.CheckInFailureEventNotFoundBody,
                Android254Strings.CheckInFailureClose,
            )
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

private class CheckInFailureProvider : PreviewParameterProvider<CheckInFailure> {
    override val values = CheckInFailure.entries.asSequence()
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
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            failure = null,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            failure = null,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            failure = CheckInFailure.Retryable,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
            isManualEntryOpen = true,
            manualCode = "",
            canSubmitCode = false,
            failure = null,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
            isManualEntryOpen = true,
            manualCode = "M4XK7Q",
            canSubmitCode = true,
            failure = null,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
private fun CheckInScannerFailurePreview(
    @PreviewParameter(CheckInFailureProvider::class) failure: CheckInFailure,
) {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = false,
            isManualEntryOpen = false,
            manualCode = "",
            canSubmitCode = false,
            failure = failure,
            isOffline = false,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
            onDismissFailure = {},
            viewfinder = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun CheckInScannerOfflinePreview() {
    ScreenPreviewWrapper {
        CheckInScannerContent(
            eventTitle = PREVIEW_EVENT_TITLE,
            camera = CameraPanelState.Ready,
            isChecking = false,
            isManualEntryOpen = true,
            manualCode = "M4XK7Q",
            canSubmitCode = false,
            failure = null,
            isOffline = true,
            onBack = {},
            onAllowCamera = {},
            onTypeCode = {},
            onManualCodeChange = {},
            onSubmitCode = {},
            onRetry = {},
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
