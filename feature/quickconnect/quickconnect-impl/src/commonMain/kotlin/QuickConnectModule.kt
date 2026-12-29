package ke.kotlinke.android254.feature.quickconnect.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectKey
import ke.kotlinke.android254.feature.quickconnect.api.quickConnectKeyRegistration
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeViewModel
import ke.kotlinke.android254.feature.quickconnect.impl.scan.viewmodel.ScanViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val quickConnectModule =
    module {
        navigation<QuickConnectKey> { key -> QuickConnectRoute(key.source) }
        // The source comes from the navigation key as a parameter, which a constructor reference can't take.
        viewModel { params -> ScanViewModel(get(), get(), get(), get(), get(), params.get()) }
        viewModelOf(::MyCodeViewModel)
        navKeys("quickconnect", quickConnectKeyRegistration)
    }
