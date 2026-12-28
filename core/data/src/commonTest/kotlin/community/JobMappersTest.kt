package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobResponsibility
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.SalaryRange
import ke.kotlinke.android254.core.domain.community.Seniority
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.local.community.JobEntity
import ke.kotlinke.android254.core.local.community.JobTopicCrossRef
import ke.kotlinke.android254.core.local.community.JobWithTopics
import ke.kotlinke.android254.core.local.events.SponsorEntity
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.community.JobDto
import ke.kotlinke.android254.core.network.community.JobPlacementDto
import ke.kotlinke.android254.core.network.community.JobResponsibilityDto
import ke.kotlinke.android254.core.network.community.MoneyDto
import ke.kotlinke.android254.core.network.community.SalaryRangeDto
import ke.kotlinke.android254.core.network.events.SponsorDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.community.EmploymentType as EmploymentTypeDto
import ke.kotlinke.android254.core.network.community.JobStatus as JobStatusDto
import ke.kotlinke.android254.core.network.community.Seniority as SeniorityDto
import ke.kotlinke.android254.core.network.community.WorkMode as WorkModeDto

class JobMappersTest {
    private val postedAt = Instant.parse("2026-11-01T09:00:00Z")

    @Test
    fun aFeaturedDtoIsStoredWithItsSponsorAndTopicLinksInOrder() {
        val graph = featuredDto().toEntities()

        assertEquals(SponsorEntity("spn_acme", "Acme", LOGO, null, null), graph.sponsor)
        assertEquals("FEATURED", graph.job.placement)
        assertEquals("spn_acme", graph.job.sponsorId)
        assertEquals(
            listOf(JobTopicCrossRef("job_1", "top_kotlin", 0), JobTopicCrossRef("job_1", "top_compose", 1)),
            graph.topicRefs,
        )
    }

    @Test
    fun aStandardDtoHasNoSponsorRow() {
        val graph = standardDto().toEntities()

        assertEquals(null, graph.sponsor)
        assertEquals("STANDARD", graph.job.placement)
        assertEquals(null, graph.job.sponsorId)
    }

    @Test
    fun aFeaturedRowBuildsItsPlacementFromTheStoredSponsor() {
        val job = featuredRow().toDomain(topics = emptyMap(), sponsor = SponsorEntity("spn_acme", "Acme", LOGO, null, null))

        assertEquals(JobPlacement.Featured(Sponsor(SponsorId("spn_acme"), "Acme", LOGO, null, null)), job.placement)
        assertEquals(SalaryRange(Money(150_000_00), Money(200_000_00)), job.salaryRange)
        assertEquals(WorkMode.Hybrid, job.workMode)
        assertEquals(JobStatus.Closed, job.status)
    }

    @Test
    fun theNewFieldsRoundTripFromDtoThroughTheEntityToTheDomainJob() {
        val graph = featuredDto().toEntities()

        val job = JobWithTopics(job = graph.job, topicRows = graph.topicRefs).toDomain(topics = emptyMap(), sponsor = graph.sponsor)

        assertEquals(EmploymentType.PartTime, job.employmentType)
        assertEquals(Seniority.Lead, job.seniority)
        assertEquals(
            listOf(JobResponsibility("Own the app", "Ship it."), JobResponsibility("Review", null)),
            job.responsibilities,
        )
        assertEquals("Acme builds apps.", job.companyAbout)
    }

    @Test
    fun aJobWithNoSeniorityResponsibilitiesOrAboutRoundTripsAsEmpty() {
        val graph = standardDto().copy(seniority = null, responsibilities = emptyList(), companyAbout = null).toEntities()

        val job = JobWithTopics(job = graph.job, topicRows = emptyList()).toDomain(topics = emptyMap(), sponsor = null)

        assertEquals(null, job.seniority)
        assertEquals(emptyList(), job.responsibilities)
        assertEquals(null, job.companyAbout)
    }

    @Test
    fun aFeaturedRowWhoseSponsorIsMissingThrows() {
        assertFailsWith<IllegalStateException> {
            featuredRow().toDomain(topics = emptyMap(), sponsor = null)
        }
    }

    @Test
    fun topicsKeepTheirPositionAndUncachedOnesStillCountInTheTotal() {
        val row =
            JobWithTopics(
                job = standardRow(),
                topicRows =
                    listOf(
                        JobTopicCrossRef("job_2", "top_compose", 1),
                        JobTopicCrossRef("job_2", "top_kotlin", 0),
                        JobTopicCrossRef("job_2", "top_uncached", 2),
                    ),
            )

        val job = row.toDomain(topics = mapOf("top_kotlin" to TopicEntity("top_kotlin", "Kotlin"), "top_compose" to TopicEntity("top_compose", "Compose")), sponsor = null)

        assertEquals(
            CappedList(
                items = listOf(Topic(TopicId("top_kotlin"), "Kotlin"), Topic(TopicId("top_compose"), "Compose")),
                totalCount = 3,
            ),
            job.topics,
        )
    }

    private fun featuredDto() =
        JobDto(
            id = "job_1",
            title = "Android engineer",
            company = "Acme",
            companyLogoUrl = null,
            location = "Nairobi",
            workMode = WorkModeDto.ONSITE,
            placement = JobPlacementDto.Featured(SponsorDto("spn_acme", "Acme", LOGO, null, null)),
            salaryRange = SalaryRangeDto(MoneyDto(150_000_00, "KES"), MoneyDto(200_000_00, "KES")),
            status = JobStatusDto.OPEN,
            postedAt = postedAt,
            closesAt = null,
            applyUrl = "https://jobs.example.com/apply",
            description = "Build Android features.",
            topicIds = listOf("top_kotlin", "top_compose"),
            employmentType = EmploymentTypeDto.PART_TIME,
            seniority = SeniorityDto.LEAD,
            responsibilities = listOf(JobResponsibilityDto("Own the app", "Ship it."), JobResponsibilityDto("Review", null)),
            companyAbout = "Acme builds apps.",
        )

    private fun standardDto() = featuredDto().copy(placement = JobPlacementDto.Standard, salaryRange = null, topicIds = emptyList())

    private fun standardRow() = featuredRow().job.copy(placement = "STANDARD", sponsorId = null, salaryMinCents = null, salaryMaxCents = null, salaryCurrency = null)

    private fun featuredRow(): JobWithTopics =
        JobWithTopics(
            job =
                JobEntity(
                    id = "job_1",
                    title = "Android engineer",
                    company = "Acme",
                    companyLogoUrl = null,
                    location = "Nairobi",
                    workMode = "Hybrid",
                    placement = "FEATURED",
                    sponsorId = "spn_acme",
                    salaryMinCents = 150_000_00,
                    salaryMaxCents = 200_000_00,
                    salaryCurrency = "KES",
                    status = "Closed",
                    postedAt = postedAt,
                    closesAt = null,
                    applyUrl = "https://jobs.example.com/apply",
                    description = "Build Android features.",
                    employmentType = "FullTime",
                    seniority = null,
                    responsibilities = "[]",
                    companyAbout = null,
                ),
            topicRows = emptyList(),
        )

    private companion object {
        const val LOGO = "https://img.example.com/logo.png"
    }
}
