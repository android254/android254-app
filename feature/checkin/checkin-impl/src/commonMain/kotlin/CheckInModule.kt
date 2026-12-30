package ke.kotlinke.android254.feature.checkin.impl

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.checkin.api.checkInKeyRegistration
import ke.kotlinke.android254.feature.checkin.impl.scanner.CheckInScannerRoute
import ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel.CheckInScannerViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val checkInModule =
    module {
        navigation<CheckInKey> { key ->
            val navigator = LocalNavigator.current
            CheckInScannerRoute(key = key, onBack = { navigator.goBack() })
        }
        // The ViewModel takes the event id from its parameters, which Koin can't resolve from a constructor reference.
        viewModel { params -> CheckInScannerViewModel(params.get<EventId>(), get(), get(), get(), get(), get(), get()) }
        navKeys("checkin", checkInKeyRegistration)
    }
