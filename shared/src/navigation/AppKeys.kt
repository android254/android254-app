package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import kotlinx.serialization.Serializable

/** Every navigation key the app shell owns. Each subclass must be registered in [appKeyRegistration]. */
@Serializable
sealed interface AppKey : NavKey

@Serializable data object HomeRoot : AppKey

@Serializable data object EventsRoot : AppKey

@Serializable data object CommunityRoot : AppKey

@Serializable data object ProfileRoot : AppKey

@Serializable data class PlaceholderDetail(val tab: TopLevelDestination, val depth: Int) : AppKey

/** The first key of each tab's back stack. */
val appRootKeys: Map<TopLevelDestination, NavKey> =
    mapOf(
        TopLevelDestination.Home to HomeRoot,
        TopLevelDestination.Events to EventsRoot,
        TopLevelDestination.Community to CommunityRoot,
        TopLevelDestination.Profile to ProfileRoot,
    )

val appKeyRegistration =
    NavKeyRegistration {
        subclass(HomeRoot::class, HomeRoot.serializer())
        subclass(EventsRoot::class, EventsRoot.serializer())
        subclass(CommunityRoot::class, CommunityRoot.serializer())
        subclass(ProfileRoot::class, ProfileRoot.serializer())
        subclass(PlaceholderDetail::class, PlaceholderDetail.serializer())
    }

val appSavedStateConfiguration = savedStateConfigurationOf(listOf(appKeyRegistration))
