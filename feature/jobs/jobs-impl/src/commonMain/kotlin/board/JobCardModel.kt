package ke.kotlinke.android254.feature.jobs.impl.board

import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.Job
import ke.kotlinke.android254.core.domain.community.JobStatus
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.money.Money
import ke.kotlinke.android254.core.domain.rules.jobStatus
import kotlin.time.Instant

private const val CURRENCY = "KES"
private const val CENTS_PER_THOUSAND_SHILLINGS = 100_000L
private const val HOURS_PER_DAY = 24
private const val DAYS_PER_WEEK = 7

/**
 * The text a [Job] card shows, as plain values ready for `JobCard`.
 *
 * @property id the job the card opens.
 * @property title the job title.
 * @property companyLine the company, location and work mode, such as "Kasha Health · Nairobi, hybrid". The work mode is
 *   left out when the location already names it, as in "Pwani Studio · Remote, Kenya".
 * @property tags the work mode, the employment type, then the first topic when there is one.
 * @property highlightedTag the tag drawn highlighted, or null when none is.
 * @property salary the salary text, or the competitive label when there is no range.
 * @property postedAge how long ago the job was posted, such as "2D AGO".
 * @property logoUrl the company logo's URL, or null when there is none.
 * @property logoInitials the initials shown when there is no logo.
 * @property featured whether the card carries the featured label.
 * @property verified whether the card shows the Verified check. True only for featured cards.
 * @property closed whether applications have closed.
 */
data class JobCardModel(
    val id: JobId,
    val title: String,
    val companyLine: String,
    val tags: List<String>,
    val highlightedTag: String?,
    val salary: String,
    val postedAge: String,
    val logoUrl: String?,
    val logoInitials: String,
    val featured: Boolean,
    val verified: Boolean,
    val closed: Boolean,
)

/**
 * The resolved strings the card mapping needs, so [toCardModel] stays pure. The three age templates hold
 * [COUNT_TOKEN] where the number goes, such as `"{count}D AGO"`.
 */
data class JobLabels(
    val onsite: String,
    val remote: String,
    val hybrid: String,
    val remoteOk: String,
    /** The work mode as the company line writes it, in lowercase: "on-site", "remote" or "hybrid". */
    val onsiteInLine: String,
    val remoteInLine: String,
    val hybridInLine: String,
    val fullTime: String,
    val partTime: String,
    val contract: String,
    val internship: String,
    val competitive: String,
    val today: String,
    val hoursAgo: String,
    val daysAgo: String,
    val weeksAgo: String,
) {
    companion object {
        /** The placeholder the age templates carry for the number. */
        const val COUNT_TOKEN = "{count}"
    }
}

/**
 * Maps this job to the text its card shows.
 *
 * @param now the current instant, used for the posted age and whether applications have closed.
 * @param featured whether this job is one of the featured listings the board labels.
 * @param labels the resolved strings.
 */
fun Job.toCardModel(
    now: Instant,
    featured: Boolean,
    labels: JobLabels,
): JobCardModel {
    val modeLabel =
        when (workMode) {
            WorkMode.Onsite -> labels.onsite
            WorkMode.Remote -> labels.remote
            WorkMode.Hybrid -> labels.hybrid
        }
    val modeInLine =
        when (workMode) {
            WorkMode.Onsite -> labels.onsiteInLine
            WorkMode.Remote -> labels.remoteInLine
            WorkMode.Hybrid -> labels.hybridInLine
        }
    val remoteOk = labels.remoteOk.takeIf { workMode == WorkMode.Remote }
    val companyLine =
        if (location.namesMode(modeLabel)) {
            "$company · $location"
        } else {
            "$company · $location, $modeInLine"
        }
    return JobCardModel(
        id = id,
        title = title,
        companyLine = companyLine,
        tags = listOfNotNull(remoteOk ?: modeLabel, employmentType.label(labels), topics.items.firstOrNull()?.name),
        highlightedTag = remoteOk,
        salary = salaryRange?.let { "$CURRENCY ${it.min.inThousands()}K – ${it.max.inThousands()}K / MO" } ?: labels.competitive,
        postedAge = postedAge(postedAt, now, labels),
        logoUrl = companyLogoUrl,
        logoInitials = initials(company),
        featured = featured,
        verified = featured,
        closed = jobStatus(this, now) == JobStatus.Closed,
    )
}

/** Whether this text already says [mode], ignoring case and punctuation, so "Remote, Kenya" names "Remote". */
private fun String.namesMode(mode: String): Boolean = plainLetters().contains(mode.plainLetters())

private fun String.plainLetters(): String = filter { it.isLetterOrDigit() }.lowercase()

private fun Money.inThousands(): Long = cents / CENTS_PER_THOUSAND_SHILLINGS

private fun EmploymentType.label(labels: JobLabels): String =
    when (this) {
        EmploymentType.FullTime -> labels.fullTime
        EmploymentType.PartTime -> labels.partTime
        EmploymentType.Contract -> labels.contract
        EmploymentType.Internship -> labels.internship
    }

/** Under an hour is today, under a day is hours, under a week is days, then weeks. */
private fun postedAge(
    postedAt: Instant,
    now: Instant,
    labels: JobLabels,
): String {
    val hours = (now - postedAt).inWholeHours
    return when {
        hours < 1 -> labels.today
        hours < HOURS_PER_DAY -> labels.hoursAgo.withCount(hours)
        hours / HOURS_PER_DAY < DAYS_PER_WEEK -> labels.daysAgo.withCount(hours / HOURS_PER_DAY)
        else -> labels.weeksAgo.withCount(hours / HOURS_PER_DAY / DAYS_PER_WEEK)
    }
}

private fun String.withCount(count: Long): String = replace(JobLabels.COUNT_TOKEN, count.toString())

/** The first letters of the first two words, or the first two letters of a single word, in capitals. */
private fun initials(company: String): String {
    val words = company.trim().split(' ').filter { it.isNotEmpty() }
    val letters =
        when {
            words.size >= 2 -> "${words[0].first()}${words[1].first()}"
            words.size == 1 -> words[0].take(2)
            else -> ""
        }
    return letters.uppercase()
}
