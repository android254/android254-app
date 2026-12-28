package ke.kotlinke.android254.core.domain.community

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.domain.people.Topic
import kotlin.time.Instant

/**
 * A job posting shared with the community.
 *
 * @property id the job's identifier.
 * @property title the job title, such as "Android engineer".
 * @property company the name of the hiring company.
 * @property companyLogoUrl the URL of the company's logo, or null when there is none.
 * @property location where the job is based, such as "Nairobi".
 * @property workMode whether the job is onsite, remote or hybrid.
 * @property placement whether the job is a standard listing or a sponsor's featured listing.
 * @property salaryRange the advertised salary, or null when it was not provided.
 * @property status whether the job is still open for applications.
 * @property postedAt when the job was posted.
 * @property closesAt when applications close, or null when there is no closing date.
 * @property applyUrl the link members follow to apply.
 * @property description what the job involves.
 * @property topics the topics the job is tagged with, with only the first few loaded.
 * @property employmentType whether the job is full-time, part-time, a contract or an internship.
 * @property seniority the level the job is pitched at, or null when it does not say.
 * @property responsibilities what the person in the role is expected to do, in the order the poster listed them. Empty
 * when none were given.
 * @property companyAbout a short description of the company, or null when it was not provided.
 * @throws IllegalArgumentException when [placement] is [JobPlacement.Featured] and [salaryRange] is null.
 */
data class Job(
    val id: JobId,
    val title: String,
    val company: String,
    val companyLogoUrl: String?,
    val location: String,
    val workMode: WorkMode,
    val placement: JobPlacement,
    val salaryRange: SalaryRange?,
    val status: JobStatus,
    val postedAt: Instant,
    val closesAt: Instant?,
    val applyUrl: String,
    val description: String,
    val topics: CappedList<Topic>,
    val employmentType: EmploymentType,
    val seniority: Seniority?,
    val responsibilities: List<JobResponsibility>,
    val companyAbout: String?,
) {
    init {
        require(placement !is JobPlacement.Featured || salaryRange != null) {
            "A featured job must have a salary range"
        }
    }
}

/**
 * The advertised salary for a job, in KES.
 *
 * @property min the lowest salary on offer.
 * @property max the highest salary on offer. Never below [min].
 * @throws IllegalArgumentException when [min] is greater than [max].
 */
data class SalaryRange(
    val min: Money,
    val max: Money,
) {
    init {
        require(min <= max) { "A salary range cannot start above its maximum" }
    }
}

/**
 * One responsibility of a [Job].
 *
 * @property title the short heading, such as "Own the Android app".
 * @property detail a sentence or two expanding on the title, or null when there is nothing more to say.
 */
data class JobResponsibility(
    val title: String,
    val detail: String?,
)

/** How much of the working week a [Job] asks for, and on what terms. */
enum class EmploymentType {
    /** A permanent, full-time role. */
    FullTime,

    /** A permanent role for fewer hours than full-time. */
    PartTime,

    /** A fixed-term or freelance engagement. */
    Contract,

    /** A role for someone starting out, usually fixed-term. */
    Internship,
}

/** The level a [Job] is pitched at. */
enum class Seniority {
    /** Early career. */
    Junior,

    /** Some years of experience. */
    Mid,

    /** Experienced; works with little guidance. */
    Senior,

    /** Leads a team or an area. */
    Lead,
}

/** Where a [Job] is worked from. */
enum class WorkMode {
    /** The job is worked from the office. */
    Onsite,

    /** The job is worked from anywhere. */
    Remote,

    /** The job mixes office and remote work. */
    Hybrid,
}

/** Whether a [Job] is still taking applications. */
enum class JobStatus {
    /** Applications are open. */
    Open,

    /** Applications have closed. */
    Closed,
}

/** How a [Job] is listed. */
sealed interface JobPlacement {
    /** An ordinary listing. */
    data object Standard : JobPlacement

    /**
     * A listing paid for by a sponsor, shown first.
     *
     * @property sponsor the sponsor who paid for the listing.
     */
    data class Featured(
        val sponsor: Sponsor,
    ) : JobPlacement
}
