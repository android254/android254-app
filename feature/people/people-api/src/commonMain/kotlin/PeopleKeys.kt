@file:Suppress("MatchingDeclarationName") // The file holds the key and its registration, named for the feature like JobsKeys.kt.

package ke.kotlinke.android254.feature.people.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.DetailPaneKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

/** Opens the profile of the member [memberId]. It is the detail pane of a list-detail scene with the Community People tab: beside the tab from 600dp, full screen below. */
@Serializable data class MemberProfileKey(
    val memberId: String,
) : NavKey,
    DetailPaneKey

@Serializable data object ConnectionRequestsKey : NavKey

@Serializable data object ConnectionsKey : NavKey

@Serializable data object BlockedMembersKey : NavKey

/** Registers the people keys for saved state. `peopleModule` contributes it to Koin under the name "people". */
val peopleKeyRegistration =
    NavKeyRegistration {
        subclass(MemberProfileKey::class, MemberProfileKey.serializer())
        subclass(ConnectionRequestsKey::class, ConnectionRequestsKey.serializer())
        subclass(ConnectionsKey::class, ConnectionsKey.serializer())
        subclass(BlockedMembersKey::class, BlockedMembersKey.serializer())
    }
