package ke.kotlinke.android254.feature.jobs.impl.board

import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.repository.JobFilters

/** The "For your topics" section. */
sealed interface ForYouState {
    /** The viewer is a guest or has no topics, so the section isn't shown. */
    data object Hidden : ForYouState

    /** The matches are loading. */
    data object Loading : ForYouState

    /** Up to two jobs that match the search, the filters and the member's topics. */
    data class Jobs(
        val jobs: List<JobCardModel>,
    ) : ForYouState

    /** Nothing matches this week. */
    data object NoMatches : ForYouState
}

/**
 * What the Job board shows besides the job list, which is the ViewModel's `jobs` flow.
 *
 * @property query the text in the search field.
 * @property filters the applied filters.
 * @property savedIds the jobs the viewer has saved.
 * @property myTopics the member's topics. Empty for a guest.
 * @property forYou the "For your topics" section.
 * @property openRolesCount how many jobs match the search and filters, or null while it's unknown.
 * @property offline whether the device is offline.
 */
data class JobBoardUiState(
    val query: String = "",
    val filters: JobFilters = JobFilters(),
    val savedIds: Set<JobId> = emptySet(),
    val myTopics: List<Topic> = emptyList(),
    val forYou: ForYouState = ForYouState.Hidden,
    val openRolesCount: Int? = null,
    val offline: Boolean = false,
) {
    /** How many filters are applied, for the Filters toggle. */
    val filterCount: Int =
        filters.employmentTypes.size +
            filters.workModes.size +
            filters.topics.size +
            if (filters.featuredOnly) {
                1
            } else {
                0
            }
}

/** What the screen sends in. */
sealed interface JobBoardEvent {
    /** The search text changed. Results follow after a short pause in typing. */
    data class QueryChanged(
        val query: String,
    ) : JobBoardEvent

    data class ToggleEmploymentType(
        val type: EmploymentType,
    ) : JobBoardEvent

    data class ToggleWorkMode(
        val mode: WorkMode,
    ) : JobBoardEvent

    data object ClearSearchAndFilters : JobBoardEvent

    /** Adds the member's topics to the filters. */
    data object SeeAllForYou : JobBoardEvent

    data object UpdateTopics : JobBoardEvent

    data class ToggleSave(
        val jobId: JobId,
    ) : JobBoardEvent

    data class OpenJob(
        val jobId: JobId,
    ) : JobBoardEvent

    data object PostRole : JobBoardEvent

    data object Retry : JobBoardEvent

    /** The Route's resolved card strings, which the cards can't be built without. */
    data class LabelsResolved(
        val labels: JobLabels,
    ) : JobBoardEvent
}

/** What the screen does once, in response. */
sealed interface JobBoardEffect {
    data class NavigateToJob(
        val jobId: JobId,
    ) : JobBoardEffect

    /** Selects the Profile tab, where the member edits their topics. */
    data object SelectProfileTab : JobBoardEffect

    data class OpenUrl(
        val url: String,
    ) : JobBoardEffect

    /** A guest tried to save a job. */
    data object SignInToSave : JobBoardEffect

    /** Saving failed. */
    data object SaveFailed : JobBoardEffect
}
