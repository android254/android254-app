package ke.kotlinke.android254.feature.events.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable
data class EventPlaceholderKey(
    val eventId: String,
) : NavKey

val eventsKeyRegistration =
    NavKeyRegistration {
        subclass(EventPlaceholderKey::class, EventPlaceholderKey.serializer())
    }
