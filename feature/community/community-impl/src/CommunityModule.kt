package ke.kotlinke.android254.feature.community.impl

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** The Community root's own tab. Feature modules contribute theirs with `bind<CommunityTab>()`. */
val communityModule =
    module {
        singleOf(::CommunitySelection)
    }
