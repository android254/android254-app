package ke.kotlinke.android254.feature.checkin.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.feature.checkin.api.checkInKeyRegistration
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val checkInModule =
    module {
        navKeys("checkin", checkInKeyRegistration)
        viewModelOf(::CheckInScannerViewModel)
    }
