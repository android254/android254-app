package ke.kotlinke.android254.core.local.community

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class JobDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.jobDao()

    private val postedAt = Instant.parse("2026-11-01T09:00:00Z")
    private val androidJob = jobEntity(id = "job-android", title = "Android engineer")
    private val backendJob = jobEntity(id = "job-backend", title = "Backend engineer")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertThenObserveReturnsTopicIdsInPositionOrder() =
        runTest {
            dao.upsertJobs(
                listOf(androidJob),
                listOf(
                    JobTopicCrossRef(androidJob.id, "topic-compose", position = 2),
                    JobTopicCrossRef(androidJob.id, "topic-kotlin", position = 0),
                    JobTopicCrossRef(androidJob.id, "topic-android", position = 1),
                ),
            )

            val job = dao.observeJob(androidJob.id).first()

            assertEquals(androidJob, job?.job)
            assertEquals(listOf("topic-kotlin", "topic-android", "topic-compose"), job?.topicIds)
        }

    @Test
    fun observeJobIsNullForUnknownJob() =
        runTest {
            assertEquals(null, dao.observeJob("job-missing").first())
        }

    @Test
    fun reUpsertUpdatesTheRowAndReplacesTopicLinks() =
        runTest {
            dao.upsertJobs(
                listOf(androidJob),
                listOf(
                    JobTopicCrossRef(androidJob.id, "topic-kotlin", position = 0),
                    JobTopicCrossRef(androidJob.id, "topic-compose", position = 1),
                ),
            )
            val updated = androidJob.copy(title = "Senior Android engineer", status = "Closed")

            dao.upsertJobs(
                listOf(updated),
                listOf(JobTopicCrossRef(androidJob.id, "topic-android", position = 0)),
            )

            val job = dao.observeJob(androidJob.id).first()
            assertEquals(updated, job?.job)
            assertEquals(listOf("topic-android"), job?.topicIds)
        }

    @Test
    fun upsertLeavesTopicLinksOfOtherJobsAlone() =
        runTest {
            dao.upsertJobs(
                listOf(androidJob, backendJob),
                listOf(
                    JobTopicCrossRef(androidJob.id, "topic-kotlin", position = 0),
                    JobTopicCrossRef(backendJob.id, "topic-go", position = 0),
                ),
            )

            dao.upsertJobs(listOf(androidJob), emptyList())

            assertEquals(emptyList(), dao.observeJob(androidJob.id).first()?.topicIds)
            assertEquals(listOf("topic-go"), dao.observeJob(backendJob.id).first()?.topicIds)
        }

    @Test
    fun addSavedJobAddsIdsSortedByJobId() =
        runTest {
            dao.addSavedJob(backendJob.id)
            dao.addSavedJob(androidJob.id)

            assertEquals(listOf(androidJob.id, backendJob.id), dao.observeSavedJobIds().first())
        }

    @Test
    fun addingAnAlreadySavedJobKeepsOneEntry() =
        runTest {
            dao.addSavedJob(androidJob.id)

            dao.addSavedJob(androidJob.id)

            assertEquals(listOf(androidJob.id), dao.observeSavedJobIds().first())
        }

    @Test
    fun removeSavedJobDropsOnlyThatId() =
        runTest {
            dao.replaceSavedJobIds(listOf(androidJob.id, backendJob.id))

            dao.removeSavedJob(androidJob.id)

            assertEquals(listOf(backendJob.id), dao.observeSavedJobIds().first())
        }

    @Test
    fun replaceSavedJobIdsSetsExactlyTheGivenIds() =
        runTest {
            dao.replaceSavedJobIds(listOf(androidJob.id, backendJob.id))

            dao.replaceSavedJobIds(listOf(backendJob.id, "job-design"))

            assertEquals(listOf(backendJob.id, "job-design"), dao.observeSavedJobIds().first())
        }

    @Test
    fun clearMineEmptiesSavedJobsAndKeepsJobs() =
        runTest {
            dao.upsertJobs(listOf(androidJob), listOf(JobTopicCrossRef(androidJob.id, "topic-kotlin", position = 0)))
            dao.replaceSavedJobIds(listOf(androidJob.id))

            dao.clearMine()

            assertEquals(emptyList(), dao.observeSavedJobIds().first())
            assertEquals(androidJob, dao.observeJob(androidJob.id).first()?.job)
            assertEquals(listOf("topic-kotlin"), dao.observeJob(androidJob.id).first()?.topicIds)
        }

    private fun jobEntity(
        id: String,
        title: String,
    ) = JobEntity(
        id = id,
        title = title,
        company = "Kasha Health",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = "Hybrid",
        placement = "STANDARD",
        sponsorId = null,
        salaryMinCents = 150_000_00L,
        salaryMaxCents = 250_000_00L,
        salaryCurrency = "KES",
        status = "Open",
        postedAt = postedAt,
        closesAt = null,
        applyUrl = "https://example.com/apply/$id",
        description = "Build the member app.",
        employmentType = "FullTime",
        seniority = "Senior",
        responsibilities = "[]",
        companyAbout = null,
    )
}
