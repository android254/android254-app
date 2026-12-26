package ke.kotlinke.android254.feature.quickconnect.impl.mycode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.platform.qr.QrCode
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCode
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeEvent
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeUiState
import org.jetbrains.compose.resources.stringResource

private val QrSize = 196.dp
private val QrPlatePadding = 12.dp

@Composable
internal fun MyCodeContent(
    state: MyCodeUiState,
    onEvent: (MyCodeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    when (val code = state.code) {
        MyCode.Error -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.QuickConnectCodeErrorTitle),
                    body = stringResource(Android254Strings.QuickConnectCodeErrorBody),
                    actionLabel = stringResource(Android254Strings.QuickConnectTryAgain),
                    onAction = { onEvent(MyCodeEvent.Retry) },
                )
            }
        }

        else -> {
            Column(
                modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin)
                    .padding(top = spacing.space8, bottom = spacing.space24),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.space24),
            ) {
                Android254Card(Modifier.fillMaxWidth(), elevated = false) {
                    Column(
                        Modifier.fillMaxWidth().padding(spacing.space24),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
                    ) {
                        when (code) {
                            is MyCode.Ready -> {
                                ReadyCode(code)
                            }

                            else -> {
                                LoadingCode()
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(Android254Strings.QuickConnectMyCodeHint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                    Button(
                        text = stringResource(Android254Strings.QuickConnectShareCode),
                        onClick = { onEvent(MyCodeEvent.ShareTapped) },
                        modifier = Modifier.fillMaxWidth(),
                        style = ButtonStyle.Tonal,
                        enabled = code is MyCode.Ready,
                        leadingIcon = Android254Icons.Share,
                    )
                    Button(
                        text = stringResource(Android254Strings.QuickConnectResetCode),
                        onClick = { onEvent(MyCodeEvent.ResetTapped) },
                        modifier = Modifier.fillMaxWidth(),
                        style = ButtonStyle.Text,
                        enabled = code is MyCode.Ready && !state.resetting,
                    )
                }
            }
        }
    }
    if (state.confirmingReset) {
        ConfirmDialog(
            title = stringResource(Android254Strings.QuickConnectResetTitle),
            body = stringResource(Android254Strings.QuickConnectResetBody),
            confirmLabel = stringResource(Android254Strings.QuickConnectResetConfirm),
            dismissLabel = stringResource(Android254Strings.QuickConnectResetCancel),
            onConfirm = { onEvent(MyCodeEvent.ConfirmReset) },
            onDismiss = { onEvent(MyCodeEvent.CancelReset) },
            destructive = true,
        )
    }
}

@Composable
private fun ReadyCode(code: MyCode.Ready) {
    Box(
        Modifier
            .clip(Android254Theme.shapes.mark)
            .background(Android254Theme.extendedColors.qrPlate)
            .padding(QrPlatePadding),
    ) {
        QrCode(
            payload = code.payload,
            contentDescription = stringResource(Android254Strings.QuickConnectMyCodeDescription),
            modifier = Modifier.size(QrSize),
        )
    }
    Text(
        text = code.name,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = listOfNotNull("@${code.handle}", code.location).joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LoadingCode() {
    val spacing = Android254Theme.spacing
    Skeleton(Modifier.size(QrSize + QrPlatePadding * 2), shape = Android254Theme.shapes.mark)
    Skeleton(Modifier.fillMaxWidth(FRACTION_NAME).height(spacing.space24))
    Skeleton(Modifier.fillMaxWidth(FRACTION_HANDLE).height(spacing.space16))
}

private const val FRACTION_NAME = 0.5f
private const val FRACTION_HANDLE = 0.4f

private fun sampleReady(location: String?) = MyCode.Ready("sample-payload", "Zawadi Ochieng", "zawadi-ochieng", location)

private class MyCodePreviewProvider : PreviewParameterProvider<MyCodeUiState> {
    override val values: Sequence<MyCodeUiState> =
        sequenceOf(
            MyCodeUiState(code = sampleReady("Nairobi")),
            MyCodeUiState(code = sampleReady(null)),
            MyCodeUiState(code = MyCode.Loading),
            MyCodeUiState(code = MyCode.Error),
            MyCodeUiState(
                code = sampleReady("Nairobi"),
                confirmingReset = true,
            ),
        )
}

@Android254ScreenPreviews
@Composable
private fun MyCodeContentPreview(
    @PreviewParameter(MyCodePreviewProvider::class) state: MyCodeUiState,
) {
    ScreenPreviewWrapper {
        MyCodeContent(state = state, onEvent = {})
    }
}
