package ke.kotlinke.android254.core.ui.components

import org.jetbrains.compose.resources.DrawableResource

/**
 * One secondary action in a navigation rail's footer, such as Submit or Settings: its [label] and its [icon]. Unlike a
 * [NavigationItem], it's an action, not a destination, so it never shows as selected.
 */
data class NavigationRailSecondaryItem(
    val label: String,
    val icon: DrawableResource,
)
