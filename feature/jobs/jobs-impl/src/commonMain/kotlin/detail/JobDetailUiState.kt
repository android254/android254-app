package ke.kotlinke.android254.feature.jobs.impl.detail

import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.feature.jobs.impl.board.JobCardModel
import ke.kotlinke.android254.feature.jobs.impl.board.JobLabels
import kotlinx.datetime.LocalDate

/** The sponsor row on a featured job's detail. */
data class SponsorRow(
    val name: String,
    val websiteUrl: String?,
)

/** What the Job detail screen shows. */
sealed interface JobDetailUiState {
    /** The job is being read. */
    data object Loading : JobDetailUiState

    /** The job could not be read, or doesn't exist. Retry reads it again. */
    data class Error(
        val offline: Boolean,
    ) : JobDetailUiState

    /**
     * The job, read-only apart from the saved state.
     *
     * @property card the header text, tags and meta line, mapped as on the board. Its `featured` is true for any
     * featured job, since the board's cap of two doesn't apply here.
     * @property seniority the level the job is pitched at, or null when it doesn't say.
     * @property description what the job involves.
     * @property responsibilities what the person in the role does. Empty hides the section.
     * @property topics the job's stack. Empty hides the section.
     * @property companyAbout a short description of the company, or null to hide the section.
     * @property sponsor the sponsor row for a featured job, or null.
     * @property closedOn the day applications closed or close, in Nairobi time, or null when there is no closing date.
     * @property closed whether applications have closed.
     * @property saved whether the viewer has saved the job.
     * @property applyUrl the link Apply opens.
     */
    data class Loaded(
        val card: JobCardModel,
        val seniority: Seniority?,
        val description: String,
        val responsibilities: List<JobResponsibility>,
        val topics: List<Topic>,
        val companyAbout: String?,
        val sponsor: SponsorRow?,
        val closedOn: LocalDate?,
        val closed: Boolean,
        val saved: Boolean,
        val applyUrl: String,
    ) : JobDetailUiState
}

/** What the Job detail screen sends in. */
sealed interface JobDetailEvent {
    /** Save or Saved was tapped. */
    data object ToggleSave : JobDetailEvent

    /** Apply on company site was tapped. Ignored once applications have closed. */
    data object Apply : JobDetailEvent

    /** Browse similar roles was tapped. */
    data object BrowseSimilar : JobDetailEvent

    /** Try again was tapped on the error state. */
    data object Retry : JobDetailEvent

    /** The Route resolved the card strings, which the header needs before it can show. */
    data class LabelsResolved(
        val labels: JobLabels,
    ) : JobDetailEvent
}

/** What the Job detail screen does once. */
sealed interface JobDetailEffect {
    /** Opens [url] in the browser. */
    data class OpenUrl(
        val url: String,
    ) : JobDetailEffect

    /** Goes back to the board. */
    data object GoBack : JobDetailEffect

    /** A guest tried to save the job. */
    data object SignInToSave : JobDetailEffect

    /** Saving failed. */
    data object SaveFailed : JobDetailEffect
}
