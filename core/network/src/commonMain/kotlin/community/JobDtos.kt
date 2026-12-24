package ke.kotlinke.android254.core.network.community

import ke.kotlinke.android254.core.network.events.SponsorDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A job listing, from `docs/api/contract.md` → Community → Models. Returned by `GET /v1/jobs` (inside the page) and
 * `GET /v1/jobs/{id}`.
 *
 * @property id the job's ID, for example `job_12`.
 * @property title the job title.
 * @property company the company name.
 * @property companyLogoUrl the company logo URL, or null when there is none.
 * @property location the place the job is based.
 * @property workMode where the job is done.
 * @property placement whether the job is a standard listing or a featured one.
 * @property salaryRange the salary band, or null when the posting doesn't give one.
 * @property status whether the job is still open.
 * @property postedAt when the job was posted.
 * @property closesAt when applications close, or null when there is no deadline.
 * @property applyUrl the link to apply on the company's site.
 * @property description the job description.
 * @property topicIds the IDs of the topics the job is tagged with.
 * @property employmentType whether the job is full-time, part-time, a contract or an internship.
 * @property seniority the level the job is pitched at, or null when it does not say.
 * @property responsibilities what the role involves, in the poster's order; empty when none were given.
 * @property companyAbout a short description of the company, or null when not provided.
 */
@Serializable
data class JobDto(
    val id: String,
    val title: String,
    val company: String,
    val companyLogoUrl: String?,
    val location: String,
    val workMode: WorkMode,
    val placement: JobPlacementDto,
    val salaryRange: SalaryRangeDto?,
    val status: JobStatus,
    val postedAt: Instant,
    val closesAt: Instant?,
    val applyUrl: String,
    val description: String,
    val topicIds: List<String>,
    val employmentType: EmploymentType,
    val seniority: Seniority?,
    val responsibilities: List<JobResponsibilityDto>,
    val companyAbout: String?,
)

/**
 * One responsibility of a job, from `docs/api/contract.md` → Community → Models.
 *
 * @property title the short heading.
 * @property detail a sentence or two expanding on the title, or null when not provided.
 */
@Serializable
data class JobResponsibilityDto(
    val title: String,
    val detail: String?,
)

/** The terms a job is offered on. The names are the contract's values. */
@Serializable
enum class EmploymentType {
    FULL_TIME,
    PART_TIME,
    CONTRACT,
    INTERNSHIP,
}

/** The level a job is pitched at. The names are the contract's values. */
@Serializable
enum class Seniority {
    JUNIOR,
    MID,
    SENIOR,
    LEAD,
}

/**
 * Where a job is done. The names are the contract's values.
 */
@Serializable
enum class WorkMode {
    ONSITE,
    REMOTE,
    HYBRID,
}

/** Whether a job still takes applications. The names are the contract's values. */
@Serializable
enum class JobStatus {
    OPEN,
    CLOSED,
}

/**
 * How a job is placed in the listing. The `type` discriminator picks the case: `STANDARD` or `FEATURED` (with a
 * [Featured.sponsor]).
 */
@Serializable
sealed interface JobPlacementDto {
    /** An ordinary listing. */
    @Serializable
    @SerialName("STANDARD")
    data object Standard : JobPlacementDto

    /**
     * A featured listing, paid for by a sponsor.
     *
     * @property sponsor the sponsor, embedded in full so the app can show a sponsor that no cached event lists.
     */
    @Serializable
    @SerialName("FEATURED")
    data class Featured(
        val sponsor: SponsorDto,
    ) : JobPlacementDto
}

/**
 * The salary band of a job, from `docs/api/contract.md` → Community → Models. [min] is less than or equal to [max].
 *
 * @property min the lowest salary in the band.
 * @property max the highest salary in the band.
 */
@Serializable
data class SalaryRangeDto(
    val min: MoneyDto,
    val max: MoneyDto,
)

/**
 * An amount of money in minor units, from `docs/api/contract.md` → Conventions → Money. `{ "amountCents": 150000,
 * "currency": "KES" }` is KES 1,500.
 *
 * @property amountCents the amount in minor units (cents).
 * @property currency the currency code. The backend always sends `"KES"`.
 */
@Serializable
data class MoneyDto(
    val amountCents: Long,
    val currency: String,
)
