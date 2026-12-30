package ke.kotlinke.android254.feature.ratings.impl

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import ke.kotlinke.android254.feature.ratings.api.ratingsKeyRegistration
import ke.kotlinke.android254.feature.ratings.impl.feedback.FeedbackRoute
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackViewModel
import ke.kotlinke.android254.feature.ratings.impl.rate.RateMeetupRoute
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val ratingsModule =
    module {
        navigation<RateMeetupKey> { key -> RateMeetupRoute(eventId = EventId(key.eventId)) }
        navigation<FeedbackKey> { key -> FeedbackRoute(key) }
        // Lambdas: the meetup and the talk arrive with parametersOf, which the Koin compiler plugin can't resolve from a constructor reference.
        viewModel { params -> RateMeetupViewModel(params.get(), get(), get()) }
        viewModel { params ->
            val key = params.get<FeedbackKey>()
            FeedbackViewModel(
                eventId = EventId(key.eventId),
                sessionId = key.sessionId?.let(::SessionId),
                ratings = get(),
                events = get(),
            )
        }
        navKeys("ratings", ratingsKeyRegistration)
    }
