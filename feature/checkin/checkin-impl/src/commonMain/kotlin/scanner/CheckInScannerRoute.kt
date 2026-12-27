package ke.kotlinke.android254.feature.checkin.impl.scanner

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.platform.appearance.LightSystemBarIcons
import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberCameraPermission
import ke.kotlinke.android254.core.platform.qr.QrScanner
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerEvent
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
    LaunchedEffect(permission.status) {
        if (permission.status is CameraPermissionStatus.NotGranted && !hasRequestedCamera) {
            hasRequestedCamera = true
            permission.request()
        }
    }
    LightSystemBarIcons()
    CheckInScannerContent(
        camera = cameraPanelState(permission.status, permission.hasAnswered, isDelivering = hasTorch != null),
        checkedIn = state.checkedIn,
        totalAttendees = state.totalAttendees,
        isChecking = state.isChecking,
        checkInFailed = state.checkInFailed,
        hasTorch = hasTorch == true,
        torchOn = torchOn,
        onBack = onBack,
        onToggleTorch = { torchOn = !torchOn },
        onOpenSettings = permission::openSettings,
        onDismissFailure = { viewModel.onEvent(CheckInScannerEvent.FailureDismissed) },
        viewfinder = {
            if (permission.status !is CameraPermissionStatus.NotGranted) {
                DisposableEffect(Unit) { onDispose { hasTorch = null } }
                QrScanner(
                    onScanned = { viewModel.onEvent(CheckInScannerEvent.QrScanned(it)) },
                    modifier = Modifier.fillMaxSize(),
                    torchOn = torchOn,
                    onReady = { hasTorch = it },
                )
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
