package ke.kotlinke.android254.feature.notifications.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.notifications.NotificationTarget

interface NotificationDestinations {
    fun keyFor(target: NotificationTarget): NavKey?
}
