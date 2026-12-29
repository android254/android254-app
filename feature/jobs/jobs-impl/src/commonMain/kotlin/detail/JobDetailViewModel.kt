package ke.kotlinke.android254.feature.jobs.impl.detail

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.jobs.impl.JobBoardFilterRequests
import ke.kotlinke.android254.feature.jobs.impl.board.JobLabels
import ke.kotlinke.android254.feature.jobs.impl.board.toCardModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.coroutines.Job as CoroutineJob

/**
 * Drives the Job detail screen: reads one job with the viewer's saved jobs, saves it, applies, and sends the viewer
 * back to the board to browse similar roles.
 *
 * The Route resolves the card strings and sends them in with [JobDetailEvent.LabelsResolved]. The screen stays
 * loading until it does.
 *
 * @param jobId the job to show.
 * @param jobRepository reads the job and saves it.
 * @param analytics records the open, save and apply events.
 * @param requests carries the topic filters Browse similar roles asks the board to apply.
 * @param clock tells the time the posted age and closing are counted from.
 */
class JobDetailViewModel(
    private val jobId: JobId,
    private val jobRepository: JobRepository,
    private val analytics: Analytics,
    private val requests: JobBoardFilterRequests,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<JobDetailUiState, JobDetailEvent, JobDetailEffect>(JobDetailUiState.Loading) {
    private val labels = MutableStateFlow<JobLabels?>(null)
    private var observeJob: CoroutineJob? = null
    private var openedLogged = false

    init {
        observe()
    }

    override fun onEvent(event: JobDetailEvent) {
        when (event) {
            JobDetailEvent.ToggleSave -> {
                toggleSave()
            }

            JobDetailEvent.Apply -> {
                apply()
            }

            JobDetailEvent.BrowseSimilar -> {
                browseSimilar()
            }

            JobDetailEvent.Retry -> {
                setState { JobDetailUiState.Loading }
                observe()
            }

            is JobDetailEvent.LabelsResolved -> {
                labels.value = event.labels
            }
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob =
            viewModelScope.launch {
                combine(
                    jobRepository.observeJob(jobId),
                    jobRepository.observeSavedJobIds(),
                    labels.filterNotNull(),
                ) { job, saved, labels -> Triple(job, saved, labels) }
                    .collect { (job, saved, labels) ->
                        when (job) {
                            is DomainResult.Success -> {
                                logOpenedOnce(job.value)
                                setState { loaded(job.value, jobId in saved, labels) }
                            }

                            is DomainResult.Failure -> {
                                setState { JobDetailUiState.Error(offline = job.error == DomainError.Network) }
                            }
                        }
                    }
            }
    }

    private fun loaded(
        job: Job,
        saved: Boolean,
        labels: JobLabels,
    ): JobDetailUiState.Loaded {
        val now = clock.now()
        val placement = job.placement
        val card = job.toCardModel(now, featured = placement is JobPlacement.Featured, labels = labels)
        return JobDetailUiState.Loaded(
            card = card,
            seniority = job.seniority,
            description = job.description,
            responsibilities = job.responsibilities,
            topics = job.topics.items,
            companyAbout = job.companyAbout,
            sponsor = (placement as? JobPlacement.Featured)?.let { SponsorRow(it.sponsor.name, it.sponsor.websiteUrl) },
            closedOn = job.closesAt?.toEatDateTime()?.date,
            closed = card.closed,
            saved = saved,
            applyUrl = job.applyUrl,
        )
    }

    private fun logOpenedOnce(job: Job) {
        if (openedLogged) {
            return
        }
        openedLogged = true
        analytics.track("job_opened", job.analyticsProperties())
    }

    private fun toggleSave() {
        val current = loadedState() ?: return
        viewModelScope.launch {
            val save = !current.saved
            when (val result = jobRepository.setSaved(jobId, save)) {
                is DomainResult.Success -> {
                    val event =
                        if (save) {
                            "job_saved"
                        } else {
                            "job_unsaved"
                        }
                    analytics.track(event, current.analyticsProperties())
                }

                is DomainResult.Failure -> {
                    val effect =
                        if (result.error == DomainError.Unauthorized) {
                            JobDetailEffect.SignInToSave
                        } else {
                            JobDetailEffect.SaveFailed
                        }
                    sendEffect(effect)
                }
            }
        }
    }

    private fun apply() {
        val current = loadedState() ?: return
        if (current.closed) {
            return
        }
        analytics.track("job_apply_tapped", current.analyticsProperties())
        sendEffect(JobDetailEffect.OpenUrl(current.applyUrl))
    }

    private fun browseSimilar() {
        val current = loadedState() ?: return
        requests.pending.value = JobFilters(topics = current.topics.map { it.id }.toSet())
        sendEffect(JobDetailEffect.GoBack)
    }

    private fun loadedState(): JobDetailUiState.Loaded? = state.value as? JobDetailUiState.Loaded

    private fun Job.analyticsProperties(): Map<String, Any> = mapOf("job_id" to id.value, "featured" to (placement is JobPlacement.Featured))

    private fun JobDetailUiState.Loaded.analyticsProperties(): Map<String, Any> = mapOf("job_id" to jobId.value, "featured" to card.featured)
}
