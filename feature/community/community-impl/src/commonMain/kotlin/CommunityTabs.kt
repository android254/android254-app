package ke.kotlinke.android254.feature.community.impl

import ke.kotlinke.android254.feature.community.api.CommunityTab

/** [tabs] sorted by [CommunityTab.order]. The sort is stable, so tabs with equal order keep their input order. */
internal fun orderedTabs(tabs: List<CommunityTab>): List<CommunityTab> = tabs.sortedBy { it.order }

internal fun tabIndexForOrder(
    tabs: List<CommunityTab>,
    order: Int,
): Int? = tabs.indexOfFirst { it.order == order }.takeIf { it >= 0 }
