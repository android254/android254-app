package ke.kotlinke.android254.feature.notifications.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.notifications.api.NotificationsKey
import ke.kotlinke.android254.feature.notifications.api.notificationsKeyRegistration
import ke.kotlinke.android254.feature.notifications.impl.inbox.NotificationsRoute
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val notificationsModule =
    module {
        navigation<NotificationsKey> { NotificationsRoute() }
        viewModelOf(::NotificationsViewModel)
        navKeys("notifications", notificationsKeyRegistration)
    }
