package ke.kotlinke.android254.feature.ratings.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable
data class RateMeetupKey(
    val eventId: String,
) : NavKey

@Serializable
data class FeedbackKey(
    val eventId: String,
    val sessionId: String? = null,
) : NavKey

val ratingsKeyRegistration =
    NavKeyRegistration {
        subclass(RateMeetupKey::class, RateMeetupKey.serializer())
        subclass(FeedbackKey::class, FeedbackKey.serializer())
    }
