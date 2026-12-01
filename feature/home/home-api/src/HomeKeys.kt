@file:Suppress("MatchingDeclarationName")

package ke.kotlinke.android254.feature.home.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable data object HomeKey : NavKey

val homeKeyRegistration =
    NavKeyRegistration {
        subclass(HomeKey::class, HomeKey.serializer())
    }
