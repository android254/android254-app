package ke.kotlinke.android254.core.platform.appearance

import android.graphics.Color
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import kotlinx.coroutines.awaitCancellation

@Suppress("DEPRECATION")
@Composable
actual fun LightSystemBarIcons(navigationBar: Boolean) {
    val window = LocalActivity.current?.window
    LaunchedEffect(window, navigationBar) {
        if (window == null) {
            return@LaunchedEffect
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val lightStatusBars = controller.isAppearanceLightStatusBars
        val lightNavigationBars = controller.isAppearanceLightNavigationBars
        val navigationBarColor = window.navigationBarColor
        val contrastEnforced = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && window.isNavigationBarContrastEnforced
        controller.isAppearanceLightStatusBars = false
        if (navigationBar) {
            controller.isAppearanceLightNavigationBars = false
        }
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        try {
            awaitCancellation()
        } finally {
            controller.isAppearanceLightStatusBars = lightStatusBars
            controller.isAppearanceLightNavigationBars = lightNavigationBars
            window.navigationBarColor = navigationBarColor
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = contrastEnforced
            }
        }
    }
}
