package ke.kotlinke.android254.feature.community.api

import androidx.compose.runtime.Composable

/**
 * A tab on the Community root. The root shows every [CommunityTab] in Koin, sorted by [order].
 *
 * To contribute one, implement this interface in your feature and bind it in your feature's Koin module:
 * `singleOf(::JobsCommunityTab) { bind<CommunityTab>() }`. Pick an [order] that places it among the others.
 */
interface CommunityTab {
    /** Where the tab sits: lower comes first. Tabs with the same order keep the order Koin returned them in. */
    val order: Int

    /** The tab's label in the tab row. */
    @Composable
    fun label(): String

    /** The tab's body, shown under the tab row while the tab is selected. */
    @Composable
    fun Content()

    /**
     * The detail pane's content while this tab is selected and no detail is open at two-pane width. Say what to pick,
     * for example with `DetailPlaceholder(title, body)` from core/ui.
     */
    @Composable
    fun DetailPlaceholder()
}
