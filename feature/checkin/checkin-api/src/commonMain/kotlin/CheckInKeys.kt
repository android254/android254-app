@file:Suppress("MatchingDeclarationName")

package ke.kotlinke.android254.feature.checkin.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable
data class CheckInKey(
    val eventId: String,
) : NavKey

val checkInKeyRegistration =
    NavKeyRegistration {
        subclass(CheckInKey::class, CheckInKey.serializer())
    }
