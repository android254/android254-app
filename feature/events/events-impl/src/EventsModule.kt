package ke.kotlinke.android254.feature.events.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.events.impl.detail.EventDetailRoute
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailViewModel
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val eventsModule =
    module {
        navigation<EventDetailKey> { key -> EventDetailRoute(key.eventId) }
        viewModel { params -> EventDetailViewModel(get(), get(), get(), params.get()) }
        viewModelOf(::EventsViewModel)
        navKeys("events", eventsKeyRegistration)
    }
