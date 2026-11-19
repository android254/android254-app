package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.data.events.toDomain
import ke.kotlinke.android254.core.data.events.toEntity
import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.SalaryRange
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.community.JobTopicCrossRef
import ke.kotlinke.android254.core.local.community.JobWithTopics
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.SponsorEntity
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobPlacementDto
import ke.kotlinke.android254.core.network.community.JobResponsibilityDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import ke.kotlinke.android254.core.network.community.EmploymentType as EmploymentTypeDto
import ke.kotlinke.android254.core.network.community.JobStatus as JobStatusDto
import ke.kotlinke.android254.core.network.community.Seniority as SeniorityDto
import ke.kotlinke.android254.core.network.community.WorkMode as WorkModeDto

// DTO → entity. Entities store the domain enum names (`Onsite`, `Open`, `FullTime`, `Senior`) and the placement names (`STANDARD`, `FEATURED`),
// which the read mapper parses back.

/**
 * Maps a job payload to the rows the job is stored as. A featured job's sponsor comes back as [JobGraph.sponsor] so the
 * caller stores it with the job. Topics keep their list order, and a standard job has no sponsor.
 */
internal fun JobDto.toEntities(): JobGraph {
    val featured = placement as? JobPlacementDto.Featured
    val salary = salaryRange
    return JobGraph(
        job =
            JobEntity(
                id = id,
                title = title,
                company = company,
                companyLogoUrl = companyLogoUrl,
                location = location,
                workMode = workMode.toDomain().name,
                placement =
                    if (featured != null) {
                        PLACEMENT_FEATURED
                    } else {
                        PLACEMENT_STANDARD
                    },
                sponsorId = featured?.sponsor?.id,
                salaryMinCents = salary?.min?.amountCents,
                salaryMaxCents = salary?.max?.amountCents,
                salaryCurrency = salary?.min?.currency,
                status = status.toDomain().name,
                postedAt = postedAt,
                closesAt = closesAt,
                applyUrl = applyUrl,
                description = description,
                employmentType = employmentType.toDomain().name,
                seniority = seniority?.toDomain()?.name,
                responsibilities = responsibilities.encode(),
                companyAbout = companyAbout,
            ),
        topicRefs = topicIds.mapIndexed { index, topicId -> JobTopicCrossRef(jobId = id, topicId = topicId, position = index) },
        sponsor = featured?.sponsor?.toEntity(),
    )
}

// Entity → domain.

/**
 * Maps a cached job with its topic links to the domain [Job]. [topics] are the cached topic rows by ID. A topic that
 * isn't cached yet is left out of the list, but still counts in the total.
 *
 * @throws IllegalStateException when the job is featured and [sponsor] is null.
 */
internal fun JobWithTopics.toDomain(
    topics: Map<String, TopicEntity>,
    sponsor: SponsorEntity?,
): Job {
    val row = job
    return Job(
        id = JobId(row.id),
        title = row.title,
        company = row.company,
        companyLogoUrl = row.companyLogoUrl,
        location = row.location,
        workMode = WorkMode.valueOf(row.workMode),
        placement = row.placement.toPlacement(sponsor),
        salaryRange = row.salaryRange(),
        status = JobStatus.valueOf(row.status),
        postedAt = row.postedAt,
        closesAt = row.closesAt,
        applyUrl = row.applyUrl,
        description = row.description,
        topics =
            CappedList(
                items = topicIds.mapNotNull { topics[it]?.toDomain() },
                totalCount = topicIds.size,
            ),
        employmentType = EmploymentType.valueOf(row.employmentType),
        seniority = row.seniority?.let { Seniority.valueOf(it) },
        responsibilities = row.responsibilities.decodeResponsibilities(),
        companyAbout = row.companyAbout,
    )
}

/**
 * Observes a cached job as a domain [Job], or null when it isn't cached. Each emission looks up the job's topics and
 * sponsor in their tables, so the topics and sponsor must be cached before the job reads as complete.
 */
internal fun observeJobDomain(
    jobFlow: Flow<JobWithTopics?>,
    chapterTopicDao: ChapterTopicDao,
    eventDao: EventDao,
): Flow<Job?> =
    jobFlow.map { row ->
        row?.let { relations ->
            val topics = chapterTopicDao.topicsByIds(relations.topicIds).associateBy { it.id }
            val sponsor = relations.job.sponsorId?.let { eventDao.sponsorById(it) }
            relations.toDomain(topics = topics, sponsor = sponsor)
        }
    }

// Helpers.

private const val PLACEMENT_STANDARD = "STANDARD"
private const val PLACEMENT_FEATURED = "FEATURED"

private fun String.toPlacement(sponsor: SponsorEntity?): JobPlacement =
    when (this) {
        PLACEMENT_FEATURED -> JobPlacement.Featured(checkNotNull(sponsor) { "Featured job has no sponsor row" }.toDomain())
        else -> JobPlacement.Standard
    }

/** The salary band, or null when any of its three columns is missing. */
private fun JobEntity.salaryRange(): SalaryRange? {
    val min = salaryMinCents
    val max = salaryMaxCents
    return if (min != null && max != null && salaryCurrency != null) {
        SalaryRange(min = Money(min), max = Money(max))
    } else {
        null
    }
}

/** The network employment type for a domain [EmploymentType], as the search filter sends it. */
internal fun EmploymentType.toDto(): EmploymentTypeDto =
    when (this) {
        EmploymentType.FullTime -> EmploymentTypeDto.FULL_TIME
        EmploymentType.PartTime -> EmploymentTypeDto.PART_TIME
        EmploymentType.Contract -> EmploymentTypeDto.CONTRACT
        EmploymentType.Internship -> EmploymentTypeDto.INTERNSHIP
    }

private fun EmploymentTypeDto.toDomain(): EmploymentType =
    when (this) {
        EmploymentTypeDto.FULL_TIME -> EmploymentType.FullTime
        EmploymentTypeDto.PART_TIME -> EmploymentType.PartTime
        EmploymentTypeDto.CONTRACT -> EmploymentType.Contract
        EmploymentTypeDto.INTERNSHIP -> EmploymentType.Internship
    }

private fun SeniorityDto.toDomain(): Seniority =
    when (this) {
        SeniorityDto.JUNIOR -> Seniority.Junior
        SeniorityDto.MID -> Seniority.Mid
        SeniorityDto.SENIOR -> Seniority.Senior
        SeniorityDto.LEAD -> Seniority.Lead
    }

/** Responsibilities are stored as one JSON array, because they are only ever read and written with their job. */
private fun List<JobResponsibilityDto>.encode(): String = Json.encodeToString(ListSerializer(JobResponsibilityDto.serializer()), this)

private fun String.decodeResponsibilities(): List<JobResponsibility> =
    Json
        .decodeFromString(ListSerializer(JobResponsibilityDto.serializer()), this)
        .map { JobResponsibility(title = it.title, detail = it.detail) }

/** The network work mode for a domain [WorkMode], as the search filter sends it. */
internal fun WorkMode.toDto(): WorkModeDto =
    when (this) {
        WorkMode.Onsite -> WorkModeDto.ONSITE
        WorkMode.Remote -> WorkModeDto.REMOTE
        WorkMode.Hybrid -> WorkModeDto.HYBRID
    }

private fun WorkModeDto.toDomain(): WorkMode =
    when (this) {
        WorkModeDto.ONSITE -> WorkMode.Onsite
        WorkModeDto.REMOTE -> WorkMode.Remote
        WorkModeDto.HYBRID -> WorkMode.Hybrid
    }

private fun JobStatusDto.toDomain(): JobStatus =
    when (this) {
        JobStatusDto.OPEN -> JobStatus.Open
        JobStatusDto.CLOSED -> JobStatus.Closed
    }
