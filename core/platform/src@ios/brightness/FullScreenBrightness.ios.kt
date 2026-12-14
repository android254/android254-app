package ke.kotlinke.android254.core.platform.brightness

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIScreen

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun FullScreenBrightness() {
    DisposableEffect(Unit) {
        val screen = UIScreen.mainScreen
        val previous = screen.brightness
        screen.brightness = 1.0
        onDispose {
            screen.brightness = previous
        }
    }
}
