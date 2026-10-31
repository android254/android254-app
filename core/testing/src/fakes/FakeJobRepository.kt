package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

/**
 * An in-memory [JobRepository]. Job postings are public, so a guest sees the same list as a member. Saving a job
 * needs a signed-in viewer, so a guest sees no saved jobs and cannot save one.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param jobs the job postings to start with. Defaults to [Fixtures.jobs].
 * @param savedIds the jobs the signed-in member has saved. Defaults to none.
 */
class FakeJobRepository(
    private val session: FakeSession,
    private val jobs: List<Job> = Fixtures.jobs,
    savedIds: Set<JobId> = emptySet(),
) : JobRepository {
    private val savedJobIds = MutableStateFlow(savedIds)

    override fun observeJobs(
        query: String,
        filters: JobFilters,
    ): Flow<PagingData<Job>> {
        val needle = query.trim()
        val matches =
            jobs
                .filter { needle.isEmpty() || matches(it, needle) }
                .filter { filters.workModes.isEmpty() || it.workMode in filters.workModes }
                .filter { filters.topics.isEmpty() || it.topics.items.any { topic -> topic.id in filters.topics } }
                .filter { !filters.featuredOnly || it.placement is JobPlacement.Featured }
                .sortedWith(
                    compareBy<Job> { it.placement !is JobPlacement.Featured }
                        .thenByDescending { it.postedAt },
                )
        return Pager(
            config = PagingConfig(pageSize = PAGE_SIZE),
            pagingSourceFactory = { JobPagingSource(matches) },
        ).flow
    }

    override fun observeJob(id: JobId): Flow<DomainResult<Job>> =
        flowOf(
            jobs
                .firstOrNull { it.id == id }
                ?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(DomainError.NotFound),
        )

    override fun observeSavedJobIds(): Flow<List<JobId>> =
        combine(session.state, savedJobIds) { state, ids ->
            if (state is AuthState.SignedIn) {
                ids.toList()
            } else {
                emptyList()
            }
        }

    override suspend fun setSaved(
        id: JobId,
        saved: Boolean,
    ): DomainResult<Unit> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (jobs.none { it.id == id }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        savedJobIds.update { ids ->
            if (saved) {
                ids + id
            } else {
                ids - id
            }
        }
        return DomainResult.Success(Unit)
    }

    override suspend fun refresh(): DomainResult<Unit> = DomainResult.Success(Unit)

    private fun matches(
        job: Job,
        needle: String,
    ): Boolean = job.title.contains(needle, ignoreCase = true) || job.company.contains(needle, ignoreCase = true)

    private companion object {
        const val PAGE_SIZE = 50
    }
}

/** Serves the matching jobs in a single page, so the list never loads more as it is read. */
private class JobPagingSource(
    private val matches: List<Job>,
) : PagingSource<Int, Job>() {
    override fun getRefreshKey(state: PagingState<Int, Job>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Job> = LoadResult.Page(data = matches, prevKey = null, nextKey = null)
}
