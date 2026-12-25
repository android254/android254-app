package ke.kotlinke.android254.feature.quickconnect.impl.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberCameraPermission
import ke.kotlinke.android254.core.platform.qr.QrScanner
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanEffect
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanEvent
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanSheet
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanToast
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val NAME_TOKEN = "{name}"

@Composable
internal fun ScanRoute(
    source: QuickConnectSource,
    onShowMyCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ScanViewModel = koinViewModel { parametersOf(source) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val cameraPermission = rememberCameraPermission()
    val status = cameraPermission.status
    val permission =
        when (status) {
            CameraPermissionStatus.Granted -> {
                ScanPermission.Granted
            }

            is CameraPermissionStatus.NotGranted -> {
                if (status.permanentlyDenied) {
                    ScanPermission.OpenSettings
                } else {
                    ScanPermission.Ask
                }
            }

            CameraPermissionStatus.Unavailable -> {
                ScanPermission.Unavailable
            }
        }
    val notMemberMessage = stringResource(Android254Strings.QuickConnectToastNotMember)
    val ownCodeMessage = stringResource(Android254Strings.QuickConnectToastOwnCode)
    val networkErrorMessage = stringResource(Android254Strings.QuickConnectToastNetworkError)
    val connectedMessage = stringResource(Android254Strings.QuickConnectToastConnected, NAME_TOKEN)
    val viewLabel = stringResource(Android254Strings.PeopleToastView)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ScanEffect.ShowToast -> {
                val toast =
                    when (effect.kind) {
                        ScanToast.NotAMemberCode -> {
                            ToastMessage(notMemberMessage, ToastTone.Error)
                        }

                        ScanToast.OwnCode -> {
                            ToastMessage(ownCodeMessage, ToastTone.Info)
                        }

                        ScanToast.NetworkError -> {
                            ToastMessage(networkErrorMessage, ToastTone.Error)
                        }

                        ScanToast.Connected -> {
                            val memberId = effect.memberId
                            ToastMessage(
                                message = connectedMessage.replace(NAME_TOKEN, effect.name.orEmpty()),
                                tone = ToastTone.Celebrate,
                                actionLabel = viewLabel.takeIf { memberId != null },
                                onAction = memberId?.let { { navigator.push(MemberProfileKey(it.value)) } },
                            )
                        }
                    }
                toasts.show(toast)
            }

            is ScanEffect.OpenProfile -> {
                navigator.push(MemberProfileKey(effect.memberId.value))
            }

            ScanEffect.OpenPeople -> {
                navigator.goBack()
                navigator.selectTab(TopLevelDestination.Community)
            }
        }
    }
    ScanContent(
        guest = state.guest,
        permission = permission,
        onAllowCamera = cameraPermission::request,
        onOpenSettings = cameraPermission::openSettings,
        onShowMyCode = onShowMyCode,
        onFindByName = { viewModel.onEvent(ScanEvent.FindByName) },
        camera = { QrScanner(onScanned = { viewModel.onEvent(ScanEvent.Scanned(it)) }, modifier = Modifier) },
        modifier = modifier,
    )
    when (val sheet = state.sheet) {
        ScanSheet.None -> {}

        is ScanSheet.MemberFound -> {
            MemberFoundSheet(
                sheet = sheet,
                onConnect = { viewModel.onEvent(ScanEvent.ConnectTapped) },
                onDismiss = { viewModel.onEvent(ScanEvent.DismissSheet) },
                onViewProfile = { viewModel.onEvent(ScanEvent.ViewProfile) },
            )
        }

        is ScanSheet.FirstConnection -> {
            FirstConnectionSheet(
                member = sheet.member,
                onScanAnother = { viewModel.onEvent(ScanEvent.ScanAnother) },
                onViewProfile = { viewModel.onEvent(ScanEvent.ViewProfile) },
                onDismiss = { viewModel.onEvent(ScanEvent.DismissSheet) },
            )
        }
    }
}
