package ke.kotlinke.android254.feature.community.impl

import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** The Community root's own tab. Feature modules contribute theirs with `bind<CommunityTab>()`. */
val communityModule =
    module {
        singleOf(::CommunitySelection)
        singleOf(::OpenCommunityTabImpl) { bind<OpenCommunityTab>() }
        singleOf(::PeoplePlaceholderTab) { bind<CommunityTab>() }
    }
