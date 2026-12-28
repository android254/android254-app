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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.platform.appearance.LightSystemBarIcons
import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberCameraPermission
import ke.kotlinke.android254.core.platform.qr.QrScanner
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerEvent
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.ManualEntryMode
import kotlinx.coroutines.Dispatchers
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
    // Immediate, so a fast typist's next letter never lands on an older value of the code field.
    val state by viewModel.state.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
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
        camera == CameraPanelState.Starting && permission.status == CameraPermissionStatus.Granted && state.failure == null && !state.isManualEntryOpen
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
    if (state.manualEntry != ManualEntryMode.Full) {
        LightSystemBarIcons(navigationBar = state.manualEntry == null)
    }
    CheckInScannerContent(
        camera = camera,
        checkedIn = state.checkedIn,
        totalAttendees = state.totalAttendees,
        isChecking = state.isChecking,
        failure = state.failure,
        isOffline = state.isOffline,
        countFailed = state.countFailed,
        hasTorch = hasTorch == true,
        torchOn = torchOn,
        onBack = onBack,
        onToggleTorch = { torchOn = !torchOn },
        onOpenSettings = permission::openSettings,
        onEnterCode = { viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = camera.isLive)) },
        onRetry = { viewModel.onEvent(CheckInScannerEvent.RetryClicked) },
        onDismissFailure = { viewModel.onEvent(CheckInScannerEvent.FailureDismissed) },
        onRetryCount = { viewModel.onEvent(CheckInScannerEvent.CountRetried) },
        onRetryCamera = {
            cameraFailed = false
            hasTorch = null
            cameraAttempt++
        },
        modifier =
            if (state.isManualEntryOpen) {
                Modifier.clearAndSetSemantics {}
            } else {
                Modifier
            },
        viewfinder = {
            if (permission.status !is CameraPermissionStatus.NotGranted && state.manualEntry != ManualEntryMode.Full) {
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
    CodeEntrySheet(state = state, onEvent = viewModel::onEvent)
    state.result?.let { result ->
        CheckInResultSheet(
            result = result,
            onDismiss = { viewModel.onEvent(CheckInScannerEvent.ResultDismissed) },
        )
    }
}

private val CAMERA_START_TIMEOUT = 10.seconds
