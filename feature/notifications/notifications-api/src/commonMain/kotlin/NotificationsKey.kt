package ke.kotlinke.android254.feature.notifications.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable data object NotificationsKey : NavKey

val notificationsKeyRegistration =
    NavKeyRegistration {
        subclass(NotificationsKey::class, NotificationsKey.serializer())
    }
