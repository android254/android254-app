package ke.kotlinke.android254.analytics

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.navigation.screenName

/**
 * Reports screen views to [analytics]. [onVisible] records a screen only when its name differs from the last one
 * recorded, so the same destination shown twice in a row (recomposition, rotation) is not tracked twice.
 */
class ScreenTracker(
    private val analytics: Analytics,
) {
    private var lastName: String? = null

    /** Records the screen for [key] if it is a different screen from the last one recorded. */
    fun onVisible(key: NavKey) {
        val name = screenName(key)
        if (name == lastName) {
            return
        }
        lastName = name
        analytics.screen(name)
    }
}
