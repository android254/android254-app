package ke.kotlinke.android254.feature.home.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.home.api.HomeKey
import ke.kotlinke.android254.feature.home.api.homeKeyRegistration
import ke.kotlinke.android254.feature.home.impl.home.HomeRoute
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val homeModule =
    module {
        navigation<HomeKey> { HomeRoute() }
        // A lambda, because the defaulted time zone parameter has no binding.
        viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
        navKeys("home", homeKeyRegistration)
    }
