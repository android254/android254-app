package ke.kotlinke.android254.core.navigation

import kotlinx.serialization.Serializable

/**
 * The top-level tabs. Holds no navigation keys: a tab's root is the first key in its back stack,
 * and the app supplies those keys.
 */
@Serializable
enum class TopLevelDestination { Home, Events, Community, Profile }
