package ke.kotlinke.android254.core.ui.motion

import androidx.compose.runtime.Composable
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberReduceMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()
