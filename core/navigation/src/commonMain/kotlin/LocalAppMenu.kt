package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

/** Opens the app-wide Notifications destination from a screen action. */
val LocalOpenNotifications = staticCompositionLocalOf<() -> Unit> { {} }

val LocalHasUnreadNotifications = compositionLocalOf { false }
