@file:Suppress("MatchingDeclarationName")

package ke.kotlinke.android254.feature.quickconnect.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

@Serializable enum class QuickConnectSource { People, Home }

@Serializable data class QuickConnectKey(
    val source: QuickConnectSource,
) : NavKey

val quickConnectKeyRegistration =
    NavKeyRegistration {
        subclass(QuickConnectKey::class, QuickConnectKey.serializer())
    }
