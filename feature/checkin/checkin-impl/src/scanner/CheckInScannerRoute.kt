package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberCameraPermission
import ke.kotlinke.android254.core.platform.qr.QrScanner
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerEvent
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckInScannerRoute(
    key: CheckInKey,
    onBack: () -> Unit,
) {
    val viewModel: CheckInScannerViewModel = koinViewModel(key = key.eventId) { parametersOf(EventId(key.eventId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permission = rememberCameraPermission()
    var hasRequestedCamera by rememberSaveable { mutableStateOf(false) }
    CheckInScannerContent(
        eventTitle = state.eventTitle,
        camera = permission.status.toCameraPanelState(hasRequestedCamera),
        isChecking = state.isChecking,
        isManualEntryOpen = state.isManualEntryOpen,
        manualCode = state.manualCode,
        canSubmitCode = state.canSubmitCode,
        failure = state.failure,
        isOffline = state.isOffline,
        onBack = onBack,
        onAllowCamera = {
            hasRequestedCamera = true
            permission.request()
        },
        onTypeCode = { viewModel.onEvent(CheckInScannerEvent.TypeCodeClicked) },
        onManualCodeChange = { viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(it)) },
        onSubmitCode = { viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted) },
        onRetry = { viewModel.onEvent(CheckInScannerEvent.RetryClicked) },
        onDismissFailure = { viewModel.onEvent(CheckInScannerEvent.FailureDismissed) },
        viewfinder = {
            QrScanner(
                onScanned = { viewModel.onEvent(CheckInScannerEvent.QrScanned(it)) },
                modifier = Modifier.fillMaxSize(),
            )
        },
    )
    state.result?.let { result ->
        Android254BottomSheet(
            onDismissRequest = { viewModel.onEvent(CheckInScannerEvent.ResultDismissed) },
            title = stringResource(checkInResultTitle(result)),
            closeContentDescription = stringResource(Android254Strings.SheetClose),
            primaryAction =
                BottomSheetAction(stringResource(Android254Strings.CheckInResultScanNext)) {
                    viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
                },
        ) {
            CheckInResultSheetContent(result = result)
        }
    }
}

private fun CameraPermissionStatus.toCameraPanelState(hasRequestedCamera: Boolean): CameraPanelState =
    when (this) {
        CameraPermissionStatus.Granted, CameraPermissionStatus.Unavailable -> {
            CameraPanelState.Ready
        }

        is CameraPermissionStatus.NotGranted -> {
            if (shouldShowRationale || !hasRequestedCamera) {
                CameraPanelState.NeedsPermission
            } else {
                CameraPanelState.Denied
            }
        }
    }
