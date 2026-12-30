package ke.kotlinke.android254.feature.organise.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable
data object MyMeetupsKey : NavKey

@Serializable
data class ManageMeetupKey(
    val eventId: String,
) : NavKey

@Serializable
data class MeetupFormKey(
    val eventId: String? = null,
    val copiedFromEventId: String? = null,
) : NavKey

@Serializable
data class MeetupUpdatesKey(
    val eventId: String,
) : NavKey

val organiseKeyRegistration =
    NavKeyRegistration {
        subclass(MeetupUpdatesKey::class, MeetupUpdatesKey.serializer())
        subclass(MyMeetupsKey::class, MyMeetupsKey.serializer())
        subclass(ManageMeetupKey::class, ManageMeetupKey.serializer())
        subclass(MeetupFormKey::class, MeetupFormKey.serializer())
    }
