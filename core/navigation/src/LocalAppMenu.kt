package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/** Opens the app-level navigation drawer from a destination header. */
val LocalOpenAppMenu = staticCompositionLocalOf<() -> Unit> { {} }

/** Opens the app-wide Notifications destination from a screen action. */
val LocalOpenNotifications = staticCompositionLocalOf<() -> Unit> { {} }
