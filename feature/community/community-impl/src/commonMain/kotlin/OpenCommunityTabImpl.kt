package ke.kotlinke.android254.feature.community.impl

import ke.kotlinke.android254.feature.community.api.OpenCommunityTab

internal class OpenCommunityTabImpl(
    private val selection: CommunitySelection,
) : OpenCommunityTab {
    override fun invoke(order: Int) {
        selection.request(order)
    }
}
