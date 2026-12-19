package ke.kotlinke.android254.core.platform.appearance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow

@Composable
actual fun SystemAppearance(
    darkTheme: Boolean,
    followsSystem: Boolean,
) {
    LaunchedEffect(darkTheme, followsSystem) {
        val style =
            when {
                followsSystem -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
                darkTheme -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
                else -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            }
        UIApplication.sharedApplication.windows
            .filterIsInstance<UIWindow>()
            .forEach { it.overrideUserInterfaceStyle = style }
    }
}
