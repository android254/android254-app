package ke.kotlinke.android254.feature.quickconnect.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickConnectContent(
    selected: QuickConnectView,
    onSelect: (QuickConnectView) -> Unit,
    onClose: () -> Unit,
    scan: @Composable () -> Unit,
    myCode: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.HomeQuickConnect),
                onBack = onClose,
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            SegmentedButton(
                options =
                    listOf(
                        stringResource(Android254Strings.QuickConnectViewScan),
                        stringResource(Android254Strings.QuickConnectViewMyCode),
                    ),
                selectedIndex = selected.ordinal,
                onSelect = { onSelect(QuickConnectView.entries[it]) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenMargin)
                        .padding(top = spacing.space4, bottom = spacing.space16),
            )
            Box(Modifier.weight(1f)) {
                when (selected) {
                    QuickConnectView.Scan -> scan()
                    QuickConnectView.MyCode -> myCode()
                }
            }
        }
    }
}

@Android254ScreenPreviews
@Composable
private fun QuickConnectContentScanPreview() {
    ScreenPreviewWrapper {
        QuickConnectContent(
            selected = QuickConnectView.Scan,
            onSelect = {},
            onClose = {},
            scan = { Box(Modifier) },
            myCode = { Box(Modifier) },
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun QuickConnectContentMyCodePreview() {
    ScreenPreviewWrapper {
        QuickConnectContent(
            selected = QuickConnectView.MyCode,
            onSelect = {},
            onClose = {},
            scan = { Box(Modifier) },
            myCode = { Box(Modifier) },
        )
    }
}
