package ke.kotlinke.android254.core.data.community

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.paging.NetworkPagingSource
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.read.cacheThenFetchList
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.community.JobDao
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobsApi
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * The offline-first [JobRepository]. Reads come from the cache first, then from [JobsApi], and fresh replies are stored in
 * the cache that the observe functions read.
 *
 * Search ([observeJobs]) pages from the network, not the cache (architecture.md, "Search reads from the network"). Each
 * loaded job, its topic links and its sponsor are stored as their page loads, so their detail screens open from the
 * cache later. [observeJobCount] reads the first page's `totalCount` for the same query and filters, and stores nothing.
 *
 * [setSaved] is a Persistent write: the saved row changes only after the server confirms it. [refresh] re-reads the
 * first page of public postings and the saved IDs; a guest's `Unauthorized` on the saved IDs counts as success, since a
 * guest has no saved jobs to refresh.
 */
class OfflineFirstJobRepository(
    private val jobsApi: JobsApi,
    private val jobDao: JobDao,
    private val eventDao: EventDao,
    private val chapterTopicDao: ChapterTopicDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : JobRepository {
    override fun observeJobs(
        query: String,
        filters: JobFilters,
    ): Flow<PagingData<Job>> =
        Pager(PagingConfig(pageSize = SEARCH_PAGE_SIZE)) {
            NetworkPagingSource(
                fetch = { cursor, limit ->
                    jobsApi.searchJobs(
                        query = query.ifBlank { null },
                        workMode = filters.workModes.map { it.toDto() },
                        employmentType = filters.employmentTypes.map { it.toDto() },
                        topic = filters.topics.map { it.value },
                        featuredOnly = filters.featuredOnly.takeIf { it },
                        cursor = cursor,
                        limit = limit,
                    )
                },
                onPage = { items -> storeJobPage(items) },
            )
        }.flow

    override fun observeJobCount(
        query: String,
        filters: JobFilters,
    ): Flow<Int?> =
        flow {
            // One item is enough: only the reply's totalCount is read, and the page isn't stored.
            val result =
                jobsApi.searchJobs(
                    query = query.ifBlank { null },
                    workMode = filters.workModes.map { it.toDto() },
                    employmentType = filters.employmentTypes.map { it.toDto() },
                    topic = filters.topics.map { it.value },
                    featuredOnly = filters.featuredOnly.takeIf { it },
                    cursor = null,
                    limit = 1,
                )
            emit((result as? NetworkResult.Success)?.value?.totalCount)
        }

    override fun observeJob(id: JobId): Flow<DomainResult<Job>> =
        cacheThenFetch(
            cached = observeJobDomain(jobDao.observeJob(id.value), chapterTopicDao, eventDao).distinctUntilChanged(),
            fetch = { jobsApi.getJob(id.value) },
            store = { storeJobPage(listOf(it)) },
        )

    override fun observeSavedJobIds(): Flow<List<JobId>> =
        cacheThenFetchList(
            cached = jobDao.observeSavedJobIds().map { ids -> ids.map(::JobId) },
            fetch = { jobsApi.getSavedJobs() },
            store = { page -> jobDao.replaceSavedJobIds(page.items) },
        )

    override suspend fun setSaved(
        id: JobId,
        saved: Boolean,
    ): DomainResult<Unit> =
        write(
            strategy = WriteStrategy.Persistent,
            remotePush = {
                if (saved) {
                    jobsApi.saveJob(id.value)
                } else {
                    jobsApi.unsaveJob(id.value)
                }
            },
            onSynced = {
                if (saved) {
                    jobDao.addSavedJob(id.value)
                } else {
                    jobDao.removeSavedJob(id.value)
                }
            },
            onNeedsAttention = {},
        ).toDomainResult()

    override suspend fun refresh(): DomainResult<Unit> {
        when (val postings = jobsApi.searchJobs(query = null, featuredOnly = null, cursor = null, limit = null)) {
            is NetworkResult.Success -> storeJobPage(postings.value.items)
            is NetworkResult.Failure -> return DomainResult.Failure(postings.error.toDomainError())
        }
        return when (val result = jobsApi.getSavedJobs()) {
            is NetworkResult.Success -> {
                jobDao.replaceSavedJobIds(result.value.items)
                DomainResult.Success(Unit)
            }

            is NetworkResult.Failure -> {
                val error = result.error.toDomainError()
                if (result.error == NetworkError.Unauthorized) {
                    DomainResult.Success(Unit)
                } else {
                    DomainResult.Failure(error)
                }
            }
        }
    }

    /**
     * Stores [items] as their job rows, topic links and the sponsor rows of the featured ones, all in one transaction,
     * then returns them as domain jobs.
     */
    private suspend fun storeJobPage(items: List<JobDto>): List<Job> {
        val graphs = items.map { it.toEntities() }
        transactionRunner.inTransaction {
            eventDao.upsertSponsors(graphs.mapNotNull { it.sponsor })
            jobDao.upsertJobs(graphs.map { it.job }, graphs.flatMap { it.topicRefs })
        }
        return items.map { loadJob(it.id) }
    }

    /** Reads a stored job back as the domain [Job], with its topics and sponsor cached so far. */
    private suspend fun loadJob(id: String): Job =
        requireNotNull(observeJobDomain(jobDao.observeJob(id), chapterTopicDao, eventDao).first()) {
            "Job $id was just stored"
        }

    private companion object {
        const val SEARCH_PAGE_SIZE = 20
    }
}
