package ke.kotlinke.android254.core.local.community

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Reads and writes cached jobs and the signed-in member's saved jobs. */
@Dao
abstract class JobDao {
    /** Emits a job with its topic links, or null when the job isn't cached. Re-emits on change. */
    @Transaction
    @Query("SELECT * FROM jobs WHERE id = :id")
    abstract fun observeJob(id: String): Flow<JobWithTopics?>

    /**
     * Inserts or replaces [jobs] and replaces each job's topic links with [topicRefs] in one transaction.
     *
     * Every row in [topicRefs] should belong to a job in [jobs]. Topic links for jobs not in [jobs] are left alone.
     */
    @Transaction
    open suspend fun upsertJobs(
        jobs: List<JobEntity>,
        topicRefs: List<JobTopicCrossRef>,
    ) {
        insertJobs(jobs)
        deleteTopicsForJobs(jobs.map { it.id })
        insertTopicRefs(topicRefs)
    }

    /** Emits the IDs of the saved jobs, sorted by ID, and re-emits on change. */
    @Query("SELECT jobId FROM saved_jobs ORDER BY jobId ASC")
    abstract fun observeSavedJobIds(): Flow<List<String>>

    /** Replaces the saved job IDs with [ids] in one transaction. */
    @Transaction
    open suspend fun replaceSavedJobIds(ids: List<String>) {
        clearMine()
        insertSavedJobs(ids.map { SavedJobEntity(jobId = it) })
    }

    /** Saves the job with [id]. Saving a job that is already saved changes nothing. */
    @Query("INSERT OR REPLACE INTO saved_jobs (jobId) VALUES (:id)")
    abstract suspend fun addSavedJob(id: String)

    /** Removes the job with [id] from the saved jobs. Removing a job that isn't saved changes nothing. */
    @Query("DELETE FROM saved_jobs WHERE jobId = :id")
    abstract suspend fun removeSavedJob(id: String)

    /** Deletes every saved job, keeping the cached jobs. Also used on sign-out. */
    @Query("DELETE FROM saved_jobs")
    abstract suspend fun clearMine()

    /** Inserts or replaces job rows. Used by [upsertJobs]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertJobs(jobs: List<JobEntity>)

    /** Deletes the topic links of the given jobs. Used by [upsertJobs]. */
    @Query("DELETE FROM job_topics WHERE jobId IN (:jobIds)")
    protected abstract suspend fun deleteTopicsForJobs(jobIds: List<String>)

    /** Inserts or replaces topic link rows. Used by [upsertJobs]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTopicRefs(refs: List<JobTopicCrossRef>)

    /** Inserts or replaces saved-job rows. Used by [replaceSavedJobIds]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertSavedJobs(jobs: List<SavedJobEntity>)
}
