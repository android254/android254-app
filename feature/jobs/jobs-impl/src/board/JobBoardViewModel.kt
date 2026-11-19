package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.paging.cachedIn
import androidx.paging.map
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.jobs.impl.JobBoardFilterRequests
import ke.kotlinke.android254.feature.jobs.impl.POST_A_ROLE_URL
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val FOR_YOU_MAX = 2
private const val MAX_FEATURED = 2

/**
 * Drives the Job board: the search and filter chips, the "For your topics" section, the full list, saving jobs and
 * the open roles count.
 *
 * The Route resolves the card strings and sends them in with [JobBoardEvent.LabelsResolved]. The list and the
 * "For your topics" section stay empty until it does.
 *
 * @param jobRepository reads the jobs and saves them.
 * @param topics reads the member's topics.
 * @param analytics records saves and the Post a role tap.
 * @param connectivity tells whether the device is offline.
 * @param requests carries filters another screen asks the board to apply.
 * @param clock tells the time the posted age and closing are counted from.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class JobBoardViewModel(
    private val jobRepository: JobRepository,
    private val topics: TopicRepository,
    private val analytics: Analytics,
    connectivity: ConnectivityMonitor,
    private val requests: JobBoardFilterRequests,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<JobBoardUiState, JobBoardEvent, JobBoardEffect>(JobBoardUiState()) {
    /** The query the lists use, which follows the typed query after a pause. */
    private val searchQuery = MutableStateFlow("")
    private val labels = MutableStateFlow<JobLabels?>(null)

    /** Bumped by Retry so the lists and the count read again. */
    private val retries = MutableStateFlow(0)

    private val appliedFilters = state.map { it.filters }.distinctUntilChanged()

    /** The full list, featured jobs first, with at most two carrying the featured label. */
    val jobs: Flow<PagingData<JobCardModel>> =
        combine(searchQuery, appliedFilters, labels.filterNotNull(), retries) { query, filters, labels, _ ->
            Search(query, filters, labels)
        }.flatMapLatest { search ->
            jobRepository.observeJobs(search.query, search.filters).map { page -> page.toCards(search.labels) }
        }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            state
                .map { it.query }
                .distinctUntilChanged()
                .debounce(SEARCH_DEBOUNCE_MILLIS)
                .collect { searchQuery.value = it }
        }
        viewModelScope.launch {
            requests.pending.filterNotNull().collect { requested ->
                setState { copy(filters = requested) }
                requests.pending.value = null
            }
        }
        viewModelScope.launch {
            jobRepository.observeSavedJobIds().collect { ids -> setState { copy(savedIds = ids.toSet()) } }
        }
        viewModelScope.launch {
            connectivity.isOnline.collect { online -> setState { copy(offline = !online) } }
        }
        viewModelScope.launch {
            topics.observeMyTopics().collect { mine -> setState { copy(myTopics = mine) } }
        }
        viewModelScope.launch {
            combine(searchQuery, appliedFilters, retries) { query, filters, _ -> query to filters }
                .flatMapLatest { (query, filters) -> jobRepository.observeJobCount(query, filters) }
                .collect { count -> setState { copy(openRolesCount = count) } }
        }
        viewModelScope.launch { observeForYou() }
    }

    override fun onEvent(event: JobBoardEvent) {
        when (event) {
            is JobBoardEvent.QueryChanged -> {
                setState { copy(query = event.query) }
            }

            is JobBoardEvent.ToggleEmploymentType -> {
                setState { copy(filters = filters.copy(employmentTypes = filters.employmentTypes.toggled(event.type))) }
            }

            is JobBoardEvent.ToggleWorkMode -> {
                setState { copy(filters = filters.copy(workModes = filters.workModes.toggled(event.mode))) }
            }

            JobBoardEvent.ClearSearchAndFilters -> {
                searchQuery.value = ""
                setState { copy(query = "", filters = JobFilters()) }
            }

            JobBoardEvent.SeeAllForYou -> {
                setState { copy(filters = filters.copy(topics = myTopics.map { it.id }.toSet())) }
            }

            JobBoardEvent.UpdateTopics -> {
                sendEffect(JobBoardEffect.SelectProfileTab)
            }

            is JobBoardEvent.ToggleSave -> {
                toggleSave(event.jobId)
            }

            is JobBoardEvent.OpenJob -> {
                sendEffect(JobBoardEffect.NavigateToJob(event.jobId))
            }

            JobBoardEvent.PostRole -> {
                analytics.track(EVENT_POST_ROLE_TAPPED)
                sendEffect(JobBoardEffect.OpenUrl(POST_A_ROLE_URL))
            }

            JobBoardEvent.Retry -> {
                retries.update { it + 1 }
            }

            is JobBoardEvent.LabelsResolved -> {
                labels.value = event.labels
            }
        }
    }

    private suspend fun observeForYou() {
        combine(topics.observeMyTopics(), searchQuery, appliedFilters, labels.filterNotNull(), retries) { mine, query, filters, labels, _ ->
            ForYouSearch(mine.map { it.id }.toSet(), Search(query, filters, labels))
        }.flatMapLatest { forYou ->
            if (forYou.topicIds.isEmpty()) {
                flowOf(ForYouState.Hidden)
            } else {
                val search = forYou.search
                jobRepository
                    .observeJobs(search.query, search.filters.copy(topics = forYou.topicIds))
                    .firstJobs(FOR_YOU_MAX)
                    .map { head -> head.toState(search.labels) }
                    .onStart { emit(ForYouState.Loading) }
            }
        }.collect { forYou -> setState { copy(forYou = forYou) } }
    }

    private fun toggleSave(jobId: JobId) {
        viewModelScope.launch {
            val save = jobId !in state.value.savedIds
            when (val result = jobRepository.setSaved(jobId, save)) {
                is DomainResult.Success -> {
                    val featured = isFeatured(jobId)
                    val event =
                        if (save) {
                            EVENT_JOB_SAVED
                        } else {
                            EVENT_JOB_UNSAVED
                        }
                    analytics.track(
                        event,
                        mapOf("job_id" to jobId.value, "featured" to featured),
                    )
                }

                is DomainResult.Failure -> {
                    val effect =
                        if (result.error == DomainError.Unauthorized) {
                            JobBoardEffect.SignInToSave
                        } else {
                            JobBoardEffect.SaveFailed
                        }
                    sendEffect(effect)
                }
            }
        }
    }

    private suspend fun isFeatured(jobId: JobId): Boolean = (jobRepository.observeJob(jobId).first() as? DomainResult.Success)?.value?.placement is JobPlacement.Featured

    /** The first [MAX_FEATURED] featured jobs, in the order they load, keep the label. */
    private fun PagingData<Job>.toCards(labels: JobLabels): PagingData<JobCardModel> {
        var featuredSoFar = 0
        return map { job ->
            val featured = job.placement is JobPlacement.Featured && featuredSoFar < MAX_FEATURED
            if (featured) {
                featuredSoFar++
            }
            job.toCardModel(clock.now(), featured, labels)
        }
    }

    private fun ForYouHead.toState(labels: JobLabels): ForYouState =
        when (this) {
            ForYouHead.Loading -> {
                ForYouState.Loading
            }

            ForYouHead.Failed -> {
                ForYouState.Hidden
            }

            is ForYouHead.Loaded -> {
                if (jobs.isEmpty()) {
                    ForYouState.NoMatches
                } else {
                    val featured = featuredJobIds(jobs)
                    ForYouState.Jobs(jobs.map { it.toCardModel(clock.now(), it.id in featured, labels) })
                }
            }
        }

    private data class Search(
        val query: String,
        val filters: JobFilters,
        val labels: JobLabels,
    )

    private data class ForYouSearch(
        val topicIds: Set<TopicId>,
        val search: Search,
    )

    private companion object {
        const val EVENT_JOB_SAVED = "job_saved"
        const val EVENT_JOB_UNSAVED = "job_unsaved"
        const val EVENT_POST_ROLE_TAPPED = "job_post_role_tapped"
    }
}

private fun <T> Set<T>.toggled(item: T): Set<T> =
    if (item in this) {
        this - item
    } else {
        this + item
    }

private sealed interface ForYouHead {
    data object Loading : ForYouHead

    data object Failed : ForYouHead

    data class Loaded(
        val jobs: List<Job>,
    ) : ForYouHead
}

/** Reads the first [count] jobs of each [PagingData] this flow emits, without a list to attach it to. */
private fun Flow<PagingData<Job>>.firstJobs(count: Int): Flow<ForYouHead> =
    callbackFlow {
        val presenter =
            object : PagingDataPresenter<Job>() {
                override suspend fun presentPagingDataEvent(event: PagingDataEvent<Job>) = Unit
            }
        val watcher =
            launch {
                presenter.loadStateFlow.filterNotNull().collect { states ->
                    trySend(
                        when (states.refresh) {
                            is LoadState.Loading -> ForYouHead.Loading
                            is LoadState.Error -> ForYouHead.Failed
                            is LoadState.NotLoading -> ForYouHead.Loaded(presenter.snapshot().items.take(count))
                        },
                    )
                }
            }
        val collector = launch { collectLatest { presenter.collectFrom(it) } }
        awaitClose {
            watcher.cancel()
            collector.cancel()
        }
    }
