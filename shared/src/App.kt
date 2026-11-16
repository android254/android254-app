package ke.kotlinke.android254

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.setSingletonImageLoaderFactory
import ke.kotlinke.android254.core.platform.image.newImageLoader
import ke.kotlinke.android254.core.ui.effects.ToastProvider
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.di.appModule
import ke.kotlinke.android254.monitoring.reportError
import ke.kotlinke.android254.navigation.AppNavigation
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App() {
    setSingletonImageLoaderFactory { context -> newImageLoader(context) }
    Android254Theme {
        ToastProvider(onActionError = ::reportError) {
            AppNavigation()
        }
    }
}

@Preview
@Composable
fun AppPreview() {
    KoinApplication(koinConfiguration { modules(appModule) }) {
        App()
    }
}
