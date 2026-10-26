package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.savedStateConfigurationOf
import kotlinx.serialization.Serializable

/**
 * The navigation keys the app shell owns. AppKey holds only placeholder tab roots plus app-level non-feature keys.
 * Every feature owns its keys and its [NavKeyRegistration], root included, in the feature's `:api` module. Each
 * subclass must be registered in [appKeyRegistration].
 */
@Serializable
sealed interface AppKey : NavKey

@Serializable data object HomeRoot : AppKey

@Serializable data object EventsRoot : AppKey

@Serializable data object CommunityRoot : AppKey

@Serializable data object ProfileRoot : AppKey

@Serializable data class PlaceholderDetail(
    val tab: TopLevelDestination,
    val depth: Int,
) : AppKey

/** The first key of each tab's back stack. */
val appRootKeys: Map<TopLevelDestination, NavKey> =
    mapOf(
        TopLevelDestination.Home to HomeRoot,
        TopLevelDestination.Events to EventsRoot,
        TopLevelDestination.Community to CommunityRoot,
        TopLevelDestination.Profile to ProfileRoot,
    )

/**
 * Registers [AppKey]'s subclasses for saved state. It covers only the placeholder tab roots and app-level non-feature
 * keys. Features register their own keys from their `:api` module, and `appModule` contributes this registration to
 * Koin under the name "app".
 */
val appKeyRegistration =
    NavKeyRegistration {
        subclass(HomeRoot::class, HomeRoot.serializer())
        subclass(EventsRoot::class, EventsRoot.serializer())
        subclass(CommunityRoot::class, CommunityRoot.serializer())
        subclass(ProfileRoot::class, ProfileRoot.serializer())
        subclass(PlaceholderDetail::class, PlaceholderDetail.serializer())
    }

val appSavedStateConfiguration = savedStateConfigurationOf(listOf(appKeyRegistration))
