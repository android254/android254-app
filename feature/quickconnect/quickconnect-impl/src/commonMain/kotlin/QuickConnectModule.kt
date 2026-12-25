package ke.kotlinke.android254.feature.quickconnect.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectKey
import ke.kotlinke.android254.feature.quickconnect.api.quickConnectKeyRegistration
import org.koin.dsl.module

val quickConnectModule =
    module {
        navigation<QuickConnectKey> { key -> QuickConnectRoute(key.source) }
        navKeys("quickconnect", quickConnectKeyRegistration)
    }
