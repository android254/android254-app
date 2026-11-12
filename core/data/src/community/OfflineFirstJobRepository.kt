package ke.kotlinke.android254.core.data.community

import androidx.paging.PagingData
import ke.kotlinke.android254.core.data.error.toDomainError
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
import kotlinx.coroutines.flow.map

/**
 * The offline-first [JobRepository]. Reads come from the cache first, then from [JobsApi], and fresh replies are stored in
 * the cache that the observe functions read.
 *
 * [setSaved] is a Persistent write: the saved row changes only after the server confirms it. [refresh] re-reads the
 * saved IDs; a guest's `Unauthorized` counts as success, since a guest has no saved jobs to refresh.
 *
 * [observeJobs] is not implemented yet and is left for the search task.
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
    ): Flow<PagingData<Job>> = TODO("Task 17")

    override fun observeJob(id: JobId): Flow<DomainResult<Job>> =
        cacheThenFetch(
            cached = observeJobDomain(jobDao.observeJob(id.value), chapterTopicDao, eventDao).distinctUntilChanged(),
            fetch = { jobsApi.getJob(id.value) },
            store = { storeJob(it) },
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

    override suspend fun refresh(): DomainResult<Unit> =
        when (val result = jobsApi.getSavedJobs()) {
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

    /** Stores [dto] as its job row, plus its sponsor row when it is featured, in one transaction. */
    private suspend fun storeJob(dto: JobDto) {
        val graph = dto.toEntities()
        transactionRunner.inTransaction {
            graph.sponsor?.let { eventDao.upsertSponsors(listOf(it)) }
            jobDao.upsertJobs(listOf(graph.job), graph.topicRefs)
        }
    }
}
