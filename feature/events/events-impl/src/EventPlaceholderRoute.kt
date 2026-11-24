package ke.kotlinke.android254.feature.events.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper

@Composable
internal fun EventPlaceholderRoute() {
    val navigator = LocalNavigator.current
    EventPlaceholderContent(onBack = { navigator.goBack() })
}

@Composable
private fun EventPlaceholderContent(onBack: () -> Unit) {
    Android254Scaffold(topBar = { TopBar(title = "Event details", onBack = onBack) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            StateMessage(type = StateMessageType.Empty, title = "Event details", body = "Event details will be available soon.")
        }
    }
}

@Android254ScreenPreviews
@Composable
private fun EventPlaceholderContentPreview() {
    ScreenPreviewWrapper { EventPlaceholderContent(onBack = {}) }
}
