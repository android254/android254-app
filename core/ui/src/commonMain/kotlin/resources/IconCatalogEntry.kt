package ke.kotlinke.android254.core.ui.resources

import org.jetbrains.compose.resources.DrawableResource

/** One icon in the catalog: its Figma name and its resource. */
data class IconCatalogEntry(
    val name: String,
    val icon: DrawableResource,
)
