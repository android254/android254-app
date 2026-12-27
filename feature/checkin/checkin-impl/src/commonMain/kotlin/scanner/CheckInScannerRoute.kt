package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.platform.appearance.LightSystemBarIcons
import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberCameraPermission
import ke.kotlinke.android254.core.platform.qr.QrScanner
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerEvent
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerUiState
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun CheckInScannerRoute(
    key: CheckInKey,
    onBack: () -> Unit,
) {
    val viewModel: CheckInScannerViewModel = koinViewModel(key = key.eventId) { parametersOf(EventId(key.eventId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permission = rememberCameraPermission()
    var hasRequestedCamera by rememberSaveable { mutableStateOf(false) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var hasTorch by remember { mutableStateOf<Boolean?>(null) }
    var cameraFailed by remember { mutableStateOf(false) }
    var cameraAttempt by remember { mutableIntStateOf(0) }
    val camera =
        cameraPanelState(
            status = permission.status,
            hasAnswered = permission.hasAnswered,
            isDelivering = hasTorch != null,
            hasFailed = cameraFailed,
        )
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isAwaitingFrames =
        camera == CameraPanelState.Starting && permission.status == CameraPermissionStatus.Granted && !state.checkInFailed && !state.isManualEntryOpen
    LaunchedEffect(isAwaitingFrames, cameraAttempt, lifecycle) {
        if (isAwaitingFrames) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(CAMERA_START_TIMEOUT)
                cameraFailed = true
            }
        }
    }
    LaunchedEffect(permission.status) {
        if (permission.status is CameraPermissionStatus.NotGranted && !hasRequestedCamera) {
            hasRequestedCamera = true
            permission.request()
        }
    }
    LightSystemBarIcons()
    if (state.isManualEntryOpen) {
        ManualCodeEntry(state, viewModel::onEvent)
        return
    }
    CheckInScannerContent(
        camera = camera,
        checkedIn = state.checkedIn,
        totalAttendees = state.totalAttendees,
        isChecking = state.isChecking,
        checkInFailed = state.checkInFailed,
        countFailed = state.countFailed,
        hasTorch = hasTorch == true,
        torchOn = torchOn,
        onBack = onBack,
        onToggleTorch = { torchOn = !torchOn },
        onOpenSettings = permission::openSettings,
        onEnterCode = { viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked) },
        onDismissFailure = { viewModel.onEvent(CheckInScannerEvent.FailureDismissed) },
        onRetryCount = { viewModel.onEvent(CheckInScannerEvent.CountRetried) },
        onRetryCamera = {
            cameraFailed = false
            hasTorch = null
            cameraAttempt++
        },
        viewfinder = {
            if (permission.status !is CameraPermissionStatus.NotGranted) {
                key(cameraAttempt) {
                    DisposableEffect(Unit) {
                        onDispose {
                            hasTorch = null
                            cameraFailed = false
                        }
                    }
                    QrScanner(
                        onScanned = { viewModel.onEvent(CheckInScannerEvent.QrScanned(it)) },
                        modifier = Modifier.fillMaxSize(),
                        torchOn = torchOn,
                        onReady = {
                            hasTorch = it
                            cameraFailed = false
                        },
                        onError = {
                            hasTorch = null
                            cameraFailed = true
                        },
                    )
                }
            }
        },
    )
    state.result?.let { result ->
        CheckInResultSheet(
            result = result,
            onDismiss = { viewModel.onEvent(CheckInScannerEvent.ResultDismissed) },
        )
    }
}

@Composable
private fun ManualCodeEntry(
    state: CheckInScannerUiState,
    onEvent: (CheckInScannerEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = { onEvent(CheckInScannerEvent.ManualEntryDismissed) },
    )
    ManualCodeContent(
        checkedIn = state.checkedIn,
        totalAttendees = state.totalAttendees,
        countFailed = state.countFailed,
        code = state.manualCode,
        isChecking = state.isChecking,
        canSubmit = state.canSubmitCode,
        result = state.manualResult,
        hasFailed = state.manualFailed,
        onCodeChange = { onEvent(CheckInScannerEvent.ManualCodeChanged(it)) },
        onSubmit = { onEvent(CheckInScannerEvent.ManualCodeSubmitted) },
        onRetryCount = { onEvent(CheckInScannerEvent.CountRetried) },
        onBack = { onEvent(CheckInScannerEvent.ManualEntryDismissed) },
        fieldModifier = Modifier.focusRequester(focusRequester),
    )
}

private val CAMERA_START_TIMEOUT = 10.seconds
