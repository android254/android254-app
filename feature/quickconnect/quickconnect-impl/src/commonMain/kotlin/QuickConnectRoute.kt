package ke.kotlinke.android254.feature.quickconnect.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import org.jetbrains.compose.resources.stringResource

@Composable
@Suppress("UnusedParameter")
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
    ) {}
}
