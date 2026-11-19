@file:Suppress("MatchingDeclarationName") // The file holds the key and its registration, named for the feature like TalksKeys.kt.

package ke.kotlinke.android254.feature.jobs.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.DetailPaneKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

/** Opens the detail of the job posting [jobId]. It is the detail pane of a list-detail scene with the Community board: beside the board from 600dp, full screen below. */
@Serializable data class JobDetailKey(
    val jobId: String,
) : NavKey,
    DetailPaneKey

/** Registers the jobs keys for saved state. `jobsModule` contributes it to Koin under the name "jobs". */
val jobsKeyRegistration =
    NavKeyRegistration {
        subclass(JobDetailKey::class, JobDetailKey.serializer())
    }
