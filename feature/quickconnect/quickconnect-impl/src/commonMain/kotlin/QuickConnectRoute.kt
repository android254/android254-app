package ke.kotlinke.android254.feature.quickconnect.impl

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import ke.kotlinke.android254.feature.quickconnect.impl.scan.ScanRoute
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun QuickConnectRoute(source: QuickConnectSource) {
    val navigator = LocalNavigator.current
    Android254Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.HomeQuickConnect),
                onBack = { navigator.goBack() },
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
    ) { padding ->
        ScanRoute(source = source, onShowMyCode = {}, modifier = Modifier.padding(padding))
    }
}
