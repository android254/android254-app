package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.ids.ChapterId

/**
 * A local or online community that members belong to and follow. Events are grouped by chapter.
 *
 * @property id the chapter's identifier.
 * @property name the display name, such as "Nairobi" or "Online".
 * @property city the city the chapter meets in, or null for an [ChapterKind.Online] chapter that has none.
 * @property kind whether the chapter meets in person in a city or is online.
 * @property memberCount the number of members who belong to the chapter.
 */
data class Chapter(
    val id: ChapterId,
    val name: String,
    val city: String?,
    val kind: ChapterKind,
    val memberCount: Int,
)

/** Whether a [Chapter] meets in person in a city or only online. */
enum class ChapterKind {
    /** The chapter meets in person in a city. */
    City,

    /** The chapter meets online and has no city. */
    Online,
}
