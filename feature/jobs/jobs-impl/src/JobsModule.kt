package ke.kotlinke.android254.feature.jobs.impl

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import ke.kotlinke.android254.feature.jobs.api.jobsKeyRegistration
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// TODO(maintainer): confirm URL

/** Where the Post a role action sends people. */
const val POST_A_ROLE_URL = "https://android254.com/jobs/post"

/** The jobs feature's Community tab, filter requests, entries and saved-state keys. The detail screen is a placeholder until its task lands. */
val jobsModule =
    module {
        singleOf(::JobsCommunityTab) { bind<CommunityTab>() }
        singleOf(::JobBoardFilterRequests)
        navigation<JobDetailKey> { JobDetailPlaceholder() }
        navKeys("jobs", jobsKeyRegistration)
    }
