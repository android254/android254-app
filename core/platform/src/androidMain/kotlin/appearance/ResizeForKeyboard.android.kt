package ke.kotlinke.android254.core.platform.appearance

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Suppress("DEPRECATION")
@Composable
actual fun ResizeForKeyboard() {
    val window = LocalActivity.current?.window
    DisposableEffect(window) {
        if (window == null) {
            return@DisposableEffect onDispose {}
        }
        val previous = window.attributes.softInputMode
        val resize = Runnable { window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE) }
        resize.run()
        // Android drops a change made while the window first appears, such as after a rotation, so ask again after it.
        window.decorView.post(resize)
        onDispose {
            window.decorView.removeCallbacks(resize)
            // Android ignores a return to "unspecified" and would keep resizing, so ask for its default, pan.
            val isUnspecified = previous and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST == 0
            window.setSoftInputMode(
                if (isUnspecified) {
                    previous or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
                } else {
                    previous
                },
            )
        }
    }
}
