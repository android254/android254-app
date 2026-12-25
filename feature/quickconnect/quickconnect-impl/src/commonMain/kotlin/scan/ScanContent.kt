package ke.kotlinke.android254.feature.quickconnect.impl.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ScannerViewfinder
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

internal enum class ScanPermission { Granted, Ask, OpenSettings, Unavailable }

@Composable
internal fun ScanContent(
    guest: Boolean,
    permission: ScanPermission,
    onAllowCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowMyCode: () -> Unit,
    onFindByName: () -> Unit,
    camera: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    when {
        guest -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StateMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.QuickConnectGuestTitle),
                    body = stringResource(Android254Strings.QuickConnectGuestBody),
                    icon = Android254Icons.QrCodeScanner,
                )
            }
        }

        permission == ScanPermission.Ask || permission == ScanPermission.OpenSettings -> {
            val openSettings = permission == ScanPermission.OpenSettings
            Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    StateMessage(
                        type = StateMessageType.Empty,
                        title = stringResource(Android254Strings.QuickConnectPermissionTitle),
                        body = stringResource(Android254Strings.QuickConnectPermissionBody),
                        icon = Android254Icons.QrCodeScanner,
                        actionLabel =
                            if (openSettings) {
                                stringResource(Android254Strings.QuickConnectOpenSettings)
                            } else {
                                stringResource(Android254Strings.QuickConnectAllowCamera)
                            },
                        onAction =
                            if (openSettings) {
                                onOpenSettings
                            } else {
                                onAllowCamera
                            },
                    )
                }
                Button(
                    text = stringResource(Android254Strings.QuickConnectShowMyCode),
                    onClick = onShowMyCode,
                    style = ButtonStyle.Text,
                )
                FindByNameButton(onFindByName, Modifier.padding(bottom = spacing.stackGap))
            }
        }

        else -> {
            Column(modifier.fillMaxSize()) {
                ScannerViewfinder(
                    hint = stringResource(Android254Strings.QuickConnectScanHint),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    camera = camera,
                )
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin, vertical = spacing.stackGap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    InlineNote(text = stringResource(Android254Strings.QuickConnectScanNote))
                    FindByNameButton(onFindByName)
                }
            }
        }
    }
}

@Composable
private fun FindByNameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        text = stringResource(Android254Strings.QuickConnectFindByName),
        onClick = onClick,
        modifier = modifier,
        style = ButtonStyle.Text,
        leadingIcon = Android254Icons.Search,
    )
}

internal data class ScanContentSample(
    val guest: Boolean,
    val permission: ScanPermission,
)

private class ScanContentPreviewProvider : PreviewParameterProvider<ScanContentSample> {
    override val values: Sequence<ScanContentSample> =
        sequenceOf(
            ScanContentSample(guest = false, permission = ScanPermission.Granted),
            ScanContentSample(guest = false, permission = ScanPermission.Ask),
            ScanContentSample(guest = false, permission = ScanPermission.OpenSettings),
            ScanContentSample(guest = true, permission = ScanPermission.Granted),
        )
}

@Android254ScreenPreviews
@Composable
private fun ScanContentPreview(
    @PreviewParameter(ScanContentPreviewProvider::class) sample: ScanContentSample,
) {
    ScreenPreviewWrapper {
        ScanContent(
            guest = sample.guest,
            permission = sample.permission,
            onAllowCamera = {},
            onOpenSettings = {},
            onShowMyCode = {},
            onFindByName = {},
            camera = {},
        )
    }
}
