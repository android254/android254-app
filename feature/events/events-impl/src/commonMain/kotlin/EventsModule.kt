package ke.kotlinke.android254.feature.events.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.events.api.eventsKeyRegistration
import ke.kotlinke.android254.feature.events.impl.detail.EventDetailRoute
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventUpdatesViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.RsvpSignInViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.SavedSessionsViewModel
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import ke.kotlinke.android254.feature.events.impl.session.SessionDetailRoute
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailViewModel
import ke.kotlinke.android254.feature.events.impl.ticket.TicketRoute
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val eventsModule =
    module {
        navigation<EventDetailKey> { key -> EventDetailRoute(key.eventId) }
        // The event ID arrives as a parameter, so a constructor reference cannot resolve it.
        viewModel { params -> EventDetailViewModel(get(), get(), get(), get(), get(), get(), get(), params.get(), get()) }
        viewModel { params -> EventUpdatesViewModel(params.get(), get()) }
        viewModelOf(::SavedSessionsViewModel)
        viewModelOf(::RsvpSignInViewModel)
        navigation<SessionDetailKey> { key -> SessionDetailRoute(key.sessionId) }
        viewModel { params -> SessionDetailViewModel(get(), get(), get(), get(), get(), params.get()) }
        navigation<TicketKey> { key -> TicketRoute(key.eventId) }
        viewModel { params -> TicketViewModel(get(), get(), get(), get(), get(), params.get()) }
        viewModelOf(::EventsViewModel)
        navKeys("events", eventsKeyRegistration)
    }
