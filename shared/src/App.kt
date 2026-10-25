package ke.kotlinke.android254

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.ToastProvider
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.di.appModule
import ke.kotlinke.android254.resources.Res
import ke.kotlinke.android254.resources.compose_multiplatform
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App() {
    val appName = koinInject<String>(named("appName"))
    Android254Theme {
        ToastProvider {
            val toasts = rememberToastController()
            var showContent by remember { mutableStateOf(false) }
            Column(
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .safeContentPadding()
                        .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(appName, style = MaterialTheme.typography.headlineMedium)
                Button(onClick = {
                    showContent = !showContent
                    toasts.show(ToastMessage("Toggled"))
                }) {
                    Text("Click me!")
                }
                AnimatedVisibility(showContent) {
                    val greeting = remember { Greeting().greet() }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(painterResource(Res.drawable.compose_multiplatform), null)
                        Text("Compose: $greeting")
                    }
                }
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
