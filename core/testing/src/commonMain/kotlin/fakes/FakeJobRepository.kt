package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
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
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 */
class FakeJobRepository(
    private val session: FakeSession,
    private val jobs: List<Job> = Fixtures.jobs,
    savedIds: Set<JobId> = emptySet(),
    private val conditions: FakeConditions = FakeConditions(),
) : JobRepository {
    private val savedJobIds = MutableStateFlow(savedIds)

    override fun observeJobs(
        query: String,
        filters: JobFilters,
    ): Flow<PagingData<Job>> {
        val matches =
            matching(query, filters)
                .sortedWith(
                    compareBy<Job> { it.placement !is JobPlacement.Featured }
                        .thenByDescending { it.postedAt },
                )
        return conditions.pager(items = { matches })
    }

    override fun observeJobCount(
        query: String,
        filters: JobFilters,
    ): Flow<Int?> = flowOf(matching(query, filters).size)

    override fun observeJob(id: JobId): Flow<DomainResult<Job>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                flowOf(
                    jobs
                        .firstOrNull { it.id == id }
                        ?.let { DomainResult.Success(it) }
                        ?: DomainResult.Failure(DomainError.NotFound),
                ),
        )

    override fun observeSavedJobIds(): Flow<List<JobId>> =
        conditions.read(
            // A failed read keeps the cached IDs, as the interface's KDoc says.
            whenFailed = { savedIdsFor(session.state.value, savedJobIds.value) },
            source = combine(session.state, savedJobIds) { state, ids -> savedIdsFor(state, ids) },
        )

    override suspend fun setSaved(
        id: JobId,
        saved: Boolean,
    ): DomainResult<Unit> = conditions.call { setSavedIfAllowed(id, saved) }

    override suspend fun refresh(): DomainResult<Unit> = conditions.call { DomainResult.Success(Unit) }

    private fun setSavedIfAllowed(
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

    private fun savedIdsFor(
        state: AuthDomain,
        ids: Set<JobId>,
    ): List<JobId> {
        if (state is AuthDomain.SignedIn) {
            return ids.toList()
        }
        return emptyList()
    }

    private fun matching(
        query: String,
        filters: JobFilters,
    ): List<Job> {
        val needle = query.trim()
        return jobs
            .filter { needle.isEmpty() || matches(it, needle) }
            .filter { filters.workModes.isEmpty() || it.workMode in filters.workModes }
            .filter { filters.employmentTypes.isEmpty() || it.employmentType in filters.employmentTypes }
            .filter { filters.topics.isEmpty() || it.topics.items.any { topic -> topic.id in filters.topics } }
            .filter { !filters.featuredOnly || it.placement is JobPlacement.Featured }
    }

    private fun matches(
        job: Job,
        needle: String,
    ): Boolean = job.title.contains(needle, ignoreCase = true) || job.company.contains(needle, ignoreCase = true)
}
