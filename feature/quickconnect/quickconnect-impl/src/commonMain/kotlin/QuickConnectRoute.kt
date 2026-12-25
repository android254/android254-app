package ke.kotlinke.android254.feature.quickconnect.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.MyCodeRoute
import ke.kotlinke.android254.feature.quickconnect.impl.scan.ScanRoute

@Composable
internal fun QuickConnectRoute(source: QuickConnectSource) {
    val navigator = LocalNavigator.current
    var selected by rememberSaveable { mutableStateOf(QuickConnectView.Scan) }
    QuickConnectContent(
        selected = selected,
        onSelect = { selected = it },
        onClose = { navigator.goBack() },
        scan = { ScanRoute(source = source, onShowMyCode = { selected = QuickConnectView.MyCode }) },
        myCode = { MyCodeRoute() },
    )
}
