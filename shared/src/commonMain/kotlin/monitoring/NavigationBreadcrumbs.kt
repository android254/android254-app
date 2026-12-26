package ke.kotlinke.android254.monitoring

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.navigation.screenName

class NavigationBreadcrumbs(
    private val recorder: BreadcrumbRecorder,
) {
    private var lastName: String? = null

    fun onVisible(key: NavKey) {
        val name = screenName(key)
        if (name == lastName) {
            return
        }
        recorder.navigation(from = lastName, to = name)
        lastName = name
    }
}
