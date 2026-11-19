@file:Suppress("MatchingDeclarationName") // The file holds the key and its registration, named for the feature like TalksKeys.kt.

package ke.kotlinke.android254.feature.jobs.api

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.NavKeyRegistration
import kotlinx.serialization.Serializable

/** Opens the detail of the job posting [jobId]. It is a full-screen entry, not a pane. */
@Serializable data class JobDetailKey(
    val jobId: String,
) : NavKey

/** Registers the jobs keys for saved state. `jobsModule` contributes it to Koin under the name "jobs". */
val jobsKeyRegistration =
    NavKeyRegistration {
        subclass(JobDetailKey::class, JobDetailKey.serializer())
    }
