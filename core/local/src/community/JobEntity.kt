package ke.kotlinke.android254.core.local.community

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * A cached job posting, mirroring the domain `Job`.
 *
 * The domain's `JobPlacement` is flattened into [placement] and [sponsorId]. The `SalaryRange` is flattened into the three
 * salary columns, which are all null when no salary was given. Enums are stored by name. Topics are stored as
 * [JobTopicCrossRef] rows.
 *
 * @property id the job's identifier.
 * @property title the job title, such as "Android engineer".
 * @property company the name of the hiring company.
 * @property companyLogoUrl the URL of the company's logo, or null when there is none.
 * @property location where the job is based, such as "Nairobi".
 * @property workMode the job's work mode name: `Onsite`, `Remote` or `Hybrid`.
 * @property placement `STANDARD` for an ordinary listing, or `FEATURED` for a sponsor's listing.
 * @property sponsorId the sponsor who paid for a featured listing, or null for a standard listing.
 * @property salaryMinCents the lowest salary in cents, or null when none was given.
 * @property salaryMaxCents the highest salary in cents, or null when none was given.
 * @property salaryCurrency the salary's currency code, or null when none was given.
 * @property status the job's status name: `Open` or `Closed`.
 * @property postedAt when the job was posted.
 * @property closesAt when applications close, or null when there is no closing date.
 * @property applyUrl the link members follow to apply.
 * @property description what the job involves.
 * @property employmentType the job's employment type name: `FullTime`, `PartTime`, `Contract` or `Internship`.
 * @property seniority the job's seniority name (`Junior`, `Mid`, `Senior` or `Lead`), or null when not stated.
 * @property responsibilities the responsibilities as a JSON array of `{ "title", "detail" }` objects, `[]` when none.
 * @property companyAbout a short description of the company, or null when not provided.
 */
@Entity(tableName = "jobs", indices = [Index(value = ["sponsorId"])])
data class JobEntity(
    @PrimaryKey val id: String,
    val title: String,
    val company: String,
    val companyLogoUrl: String?,
    val location: String,
    val workMode: String,
    val placement: String,
    val sponsorId: String?,
    val salaryMinCents: Long?,
    val salaryMaxCents: Long?,
    val salaryCurrency: String?,
    val status: String,
    val postedAt: Instant,
    val closesAt: Instant?,
    val applyUrl: String,
    val description: String,
    val employmentType: String,
    val seniority: String?,
    val responsibilities: String,
    val companyAbout: String?,
)
