@file:Suppress("MatchingDeclarationName") // The file holds the key and its registration, named for the feature like TalksKeys.kt.

package ke.kotlinke.android254.feature.events.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable
data class EventDetailKey(
    val eventId: String,
) : NavKey

@Serializable
data class SessionDetailKey(
    val sessionId: String,
) : NavKey

@Serializable
data class TicketKey(
    val eventId: String,
) : NavKey

val eventsKeyRegistration =
    NavKeyRegistration {
        subclass(EventDetailKey::class, EventDetailKey.serializer())
        subclass(SessionDetailKey::class, SessionDetailKey.serializer())
        subclass(TicketKey::class, TicketKey.serializer())
    }
