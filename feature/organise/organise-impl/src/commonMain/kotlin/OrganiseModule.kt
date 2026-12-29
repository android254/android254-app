package ke.kotlinke.android254.feature.organise.impl

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.organise.api.ManageMeetupKey
import ke.kotlinke.android254.feature.organise.api.MeetupFormKey
import ke.kotlinke.android254.feature.organise.api.MyMeetupsKey
import ke.kotlinke.android254.feature.organise.api.organiseKeyRegistration
import ke.kotlinke.android254.feature.organise.impl.form.MeetupFormRoute
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormViewModel
import ke.kotlinke.android254.feature.organise.impl.meetup.ManageMeetupRoute
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupViewModel
import ke.kotlinke.android254.feature.organise.impl.mymeetups.MyMeetupsRoute
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val organiseModule =
    module {
        navigation<MyMeetupsKey> { MyMeetupsRoute() }
        navigation<ManageMeetupKey> { key -> ManageMeetupRoute(eventId = EventId(key.eventId)) }
        navigation<MeetupFormKey> { key -> MeetupFormRoute(key) }
        viewModelOf(::MyMeetupsViewModel)
        // Lambdas: the meetup to open arrives with parametersOf, which the Koin compiler plugin can't resolve from a constructor reference.
        viewModel { params -> ManageMeetupViewModel(params.get(), get(), get()) }
        viewModel { params ->
            val key = params.get<MeetupFormKey>()
            MeetupFormViewModel(
                eventId = key.eventId?.let(::EventId),
                copiedFrom = key.copiedFromEventId?.let(::EventId),
                meetups = get(),
                choices = get(),
                members = get(),
                chapters = get(),
                topics = get(),
                clock = get(),
            )
        }
        navKeys("organise", organiseKeyRegistration)
    }
