package ke.kotlinke.android254.feature.checkin.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.feature.checkin.api.checkInKeyRegistration
import org.koin.dsl.module

val checkInModule =
    module {
        navKeys("checkin", checkInKeyRegistration)
    }
