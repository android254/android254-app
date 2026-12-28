package ke.kotlinke.android254.core.domain.community

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class JobTest {
    @Test
    fun `a featured job without a salary range is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            job(placement = JobPlacement.Featured(kasha), salaryRange = null)
        }
    }

    @Test
    fun `a featured job with a salary range is accepted`() {
        val job = job(placement = JobPlacement.Featured(kasha), salaryRange = range(150_000, 250_000))
        assertEquals(JobPlacement.Featured(kasha), job.placement)
    }

    @Test
    fun `a standard job without a salary range is accepted`() {
        val job = job(placement = JobPlacement.Standard, salaryRange = null)
        assertEquals(null, job.salaryRange)
    }

    @Test
    fun `a salary range whose minimum is above its maximum is rejected`() {
        assertFailsWith<IllegalArgumentException> { range(250_000, 150_000) }
    }

    private val kasha =
        Sponsor(
            id = SponsorId("spn_kasha"),
            name = "Kasha Health",
            logoUrl = "https://cdn.example.com/kasha.png",
            websiteUrl = null,
            description = null,
        )

    private fun range(
        min: Long,
        max: Long,
    ) = SalaryRange(min = Money.ofShillings(min), max = Money.ofShillings(max))

    private fun job(
        placement: JobPlacement,
        salaryRange: SalaryRange?,
    ) = Job(
        id = JobId("job_12"),
        title = "Android engineer",
        company = "Kasha Health",
        companyLogoUrl = null,
        location = "Nairobi",
        workMode = WorkMode.Hybrid,
        placement = placement,
        salaryRange = salaryRange,
        status = JobStatus.Open,
        postedAt = Instant.parse("2027-01-05T08:00:00Z"),
        closesAt = null,
        applyUrl = "https://kasha.example.com/careers/android",
        description = "Build the Kasha patient app in Compose.",
        topics = CappedList(items = emptyList(), totalCount = 0),
        employmentType = EmploymentType.FullTime,
        seniority = null,
        responsibilities = emptyList(),
        companyAbout = null,
    )
}
