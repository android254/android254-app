package ke.kotlinke.android254.feature.events.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.events.api.EventPlaceholderKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Clock

val eventsModule =
    module {
        navigation<EventPlaceholderKey> { EventPlaceholderRoute() }
        single<Clock> { Clock.System }
        viewModelOf(::EventsViewModel)
        navKeys("events", eventsKeyRegistration)
    }
