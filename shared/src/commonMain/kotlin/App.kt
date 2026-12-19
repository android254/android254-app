package ke.kotlinke.android254

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.setSingletonImageLoaderFactory
import ke.kotlinke.android254.core.platform.image.newImageLoader
import ke.kotlinke.android254.core.ui.effects.ToastProvider
import ke.kotlinke.android254.di.appModule
import ke.kotlinke.android254.monitoring.reportError
import ke.kotlinke.android254.navigation.root.RootGate
import ke.kotlinke.android254.theme.AppTheme
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App() {
    setSingletonImageLoaderFactory { context -> newImageLoader(context) }
    AppTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ToastProvider(onActionError = ::reportError) {
                RootGate()
            }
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
