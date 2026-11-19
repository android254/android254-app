package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.debug.DebugMenuRoute
import ke.kotlinke.android254.feature.community.impl.CommunityDetailPlaceholder
import ke.kotlinke.android254.feature.community.impl.CommunityRoute
import org.koin.dsl.module

/**
 * The placeholder screens, registered the way a feature's impl module registers its entries. `appModule` includes it
 * and contributes the keys in [appKeyRegistration] separately.
 */
val placeholderNavigationModule =
    module {
        navigation<HomeRoot> { PlaceholderRootRoute(TopLevelDestination.Home) }
        navigation<EventsRoot> { PlaceholderListRoute() }
        navigation<CommunityRoot>(detailPlaceholder = { CommunityDetailPlaceholder() }) { CommunityRoute() }
        navigation<ProfileRoot> { PlaceholderRootRoute(TopLevelDestination.Profile) }
        navigation<PlaceholderDetail> { PlaceholderDetailRoute(it) }
        navigation<PlaceholderItem> { PlaceholderItemRoute(it) }
        navigation<PlaceholderSupporting> { PlaceholderSupportingRoute() }
        navigation<PlaceholderSheet> { PlaceholderSheetRoute(it) }
        navigation<DebugMenuKey> { DebugMenuRoute() }
    }
