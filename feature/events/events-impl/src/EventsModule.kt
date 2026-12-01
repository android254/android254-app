package ke.kotlinke.android254.feature.events.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.events.api.EventPlaceholderKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.events.impl.detail.EventDetailRoute
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailViewModel
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Clock

val eventsModule =
    module {
        navigation<EventPlaceholderKey> { key -> EventDetailRoute(key.eventId) }
        single<Clock> { Clock.System }
        viewModel { params -> EventDetailViewModel(get(), get(), params.get()) }
        viewModelOf(::EventsViewModel)
        navKeys("events", eventsKeyRegistration)
    }
