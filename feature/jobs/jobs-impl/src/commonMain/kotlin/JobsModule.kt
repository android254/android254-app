package ke.kotlinke.android254.feature.jobs.impl

import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.navigation.navigation
import ke.kotlinke.android254.feature.community.api.CommunityTab
import ke.kotlinke.android254.feature.jobs.api.JobDetailKey
import ke.kotlinke.android254.feature.jobs.api.jobsKeyRegistration
import ke.kotlinke.android254.feature.jobs.impl.board.JobBoardViewModel
import ke.kotlinke.android254.feature.jobs.impl.detail.JobDetailRoute
import ke.kotlinke.android254.feature.jobs.impl.detail.JobDetailViewModel
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

// TODO(maintainer): confirm URL

/** Where the Post a role action sends people. */
const val POST_A_ROLE_URL = "https://android254.com/jobs/post"

/** The jobs feature's Community tab, filter requests, entries and saved-state keys. */
val jobsModule =
    module {
        singleOf(::JobsCommunityTab) { bind<CommunityTab>() }
        singleOf(::JobBoardFilterRequests)
        // A lambda, because the defaulted clock parameter has no binding.
        viewModel { JobBoardViewModel(get(), get(), get(), get(), get()) }
        // A lambda, because jobId arrives with parametersOf and the clock is defaulted.
        viewModel { params -> JobDetailViewModel(params.get(), get(), get(), get()) }
        navigation<JobDetailKey> { key -> JobDetailRoute(JobId(key.jobId)) }
        navKeys("jobs", jobsKeyRegistration)
    }
