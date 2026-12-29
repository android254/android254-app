package ke.kotlinke.android254.core.platform.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.awaitCancellation
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow

@Composable
actual fun LightSystemBarIcons(navigationBar: Boolean) {
    LaunchedEffect(Unit) {
        val previous =
            UIApplication.sharedApplication.windows
                .filterIsInstance<UIWindow>()
                .map { it to it.overrideUserInterfaceStyle }
        previous.forEach { (window, _) -> window.overrideUserInterfaceStyle = UIUserInterfaceStyle.UIUserInterfaceStyleDark }
        try {
            awaitCancellation()
        } finally {
            previous.forEach { (window, style) -> window.overrideUserInterfaceStyle = style }
        }
    }
}
