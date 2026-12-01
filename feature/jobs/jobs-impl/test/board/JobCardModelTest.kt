package ke.kotlinke.android254.feature.jobs.impl.board

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobPlacement
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val now = Instant.parse("2026-11-01T12:00:00Z")

private val labels =
    JobLabels(
        onsite = "On-site",
        remote = "Remote",
        hybrid = "Hybrid",
        remoteOk = "Remote OK",
        onsiteInLine = "on-site",
        remoteInLine = "remote",
        hybridInLine = "hybrid",
        fullTime = "Full-time",
        partTime = "Part-time",
        contract = "Contract",
        internship = "Internship",
        competitive = "COMPETITIVE",
        today = "TODAY",
        hoursAgo = "{count}H AGO",
        daysAgo = "{count}D AGO",
        weeksAgo = "{count}W AGO",
    )

private fun Job.map(featured: Boolean = false) = toCardModel(now, featured, labels)

private fun Job.postedAgo(age: kotlin.time.Duration) = copy(postedAt = now - age).map().postedAge

class JobCardModelTest {
    @Test
    fun companyLineJoinsCompanyLocationAndWorkModeInFigmaCasing() {
        assertEquals("Kasha Health · Nairobi, on-site", Fixtures.kilimaniJob.map().companyLine)
        assertEquals("Twiga Cloud Services · Nairobi, hybrid", Fixtures.savannaJob.map().companyLine)
    }

    @Test
    fun remoteLocationThatNamesRemoteDoesNotRepeatWorkMode() {
        assertEquals("Pwani Studio · Remote, Kenya", Fixtures.pwaniJob.map().companyLine)
    }

    @Test
    fun remoteJobWhoseLocationDoesNotNameRemoteAddsLowercaseRemote() {
        val job = Fixtures.pwaniJob.copy(location = "Nairobi")

        assertEquals("Pwani Studio · Nairobi, remote", job.map().companyLine)
    }

    @Test
    fun locationThatNamesTheModeIgnoresCaseAndPunctuation() {
        val job = Fixtures.kilimaniJob.copy(location = "NAIROBI (on site)")

        assertEquals("Kasha Health · NAIROBI (on site)", job.map().companyLine)
    }

    @Test
    fun remoteJobTagsStartWithHighlightedRemoteOk() {
        val model = Fixtures.pwaniJob.map()

        assertEquals(
            listOf(
                "Remote OK",
                "Contract",
                Fixtures.pwaniJob.topics.items
                    .first()
                    .name,
            ),
            model.tags,
        )
        assertEquals("Remote OK", model.highlightedTag)
    }

    @Test
    fun hybridAndOnsiteJobsHaveNoHighlightedTag() {
        val hybrid = Fixtures.savannaJob.map()
        val onsite = Fixtures.kilimaniJob.map()

        assertEquals("Hybrid", hybrid.tags.first())
        assertEquals("On-site", onsite.tags.first())
        assertNull(hybrid.highlightedTag)
        assertNull(onsite.highlightedTag)
    }

    @Test
    fun noTopicsLeavesTwoTags() {
        val job = Fixtures.kilimaniJob.copy(topics = CappedList(emptyList(), 0))

        assertEquals(listOf("On-site", "Full-time"), job.map().tags)
    }

    @Test
    fun salaryShowsRangeInThousandsPerMonth() {
        assertEquals("KES 180K – 260K / MO", Fixtures.savannaJob.map().salary)
    }

    @Test
    fun noSalaryRangeIsCompetitive() {
        assertEquals("COMPETITIVE", Fixtures.kilimaniJob.map().salary)
    }

    @Test
    fun postedAgeCoversHoursDaysAndWeeks() {
        val job = Fixtures.savannaJob

        assertEquals("TODAY", job.postedAgo(10.minutes))
        assertEquals("3H AGO", job.postedAgo(3.hours))
        assertEquals("TODAY", job.postedAgo(0.hours))
        assertEquals("3D AGO", job.postedAgo(3.days))
        assertEquals("2W AGO", job.postedAgo(14.days))
    }

    @Test
    fun initialsComeFromCompanyName() {
        assertEquals("KH", Fixtures.kilimaniJob.map().logoInitials)
        assertEquals(
            "SA",
            Fixtures.savannaJob
                .copy(company = "Safaricom")
                .map()
                .logoInitials,
        )
    }

    @Test
    fun closedWhenPastClosesAtOrMarkedClosed() {
        val pastClose = Fixtures.kilimaniJob.copy(closesAt = now - 1.days)
        val marked = Fixtures.kilimaniJob.copy(status = JobStatus.Closed, closesAt = null)
        val open = Fixtures.kilimaniJob.copy(closesAt = now + 1.days)

        assertTrue(pastClose.map().closed)
        assertTrue(marked.map().closed)
        assertFalse(open.map().closed)
    }

    @Test
    fun verifiedOnlyForFeatured() {
        val featured = Fixtures.savannaJob.map(featured = true)
        val plain = Fixtures.savannaJob.map(featured = false)

        assertTrue(featured.featured && featured.verified)
        assertFalse(plain.featured || plain.verified)
    }

    @Test
    fun cardKeepsIdTitleAndLogo() {
        val model = Fixtures.pwaniJob.map()

        assertEquals(Fixtures.pwaniJob.id, model.id)
        assertEquals(Fixtures.pwaniJob.title, model.title)
        assertEquals(Fixtures.pwaniJob.companyLogoUrl, model.logoUrl)
        assertEquals(WorkMode.Remote, Fixtures.pwaniJob.workMode)
    }
}

class BoardItemsTest {
    private fun featuredJob(id: String) = Fixtures.savannaJob.copy(id = JobId(id))

    @Test
    fun onlyFirstTwoFeaturedJobsAreCapped() {
        val jobs = listOf(featuredJob("a"), Fixtures.kilimaniJob, featuredJob("b"), featuredJob("c"))

        assertEquals(setOf(JobId("a"), JobId("b")), featuredJobIds(jobs))
    }

    @Test
    fun standardJobsAreNeverFeatured() {
        assertTrue(Fixtures.kilimaniJob.placement is JobPlacement.Standard)
        assertEquals(emptySet(), featuredJobIds(listOf(Fixtures.kilimaniJob)))
    }

    @Test
    fun promoShowsAfterIndexTwoOnly() {
        assertEquals(listOf(2), (0..6).filter(::shouldShowPromoAfter))
    }
}
