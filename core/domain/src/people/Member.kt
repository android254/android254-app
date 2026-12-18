package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.MemberId
import kotlinx.datetime.LocalDate

/**
 * A person in the community. The signed-in member's own profile is a [Member] too.
 *
 * Related objects are joined from the local database for display. Their `totalCount`s come from Room.
 *
 * @property id the member's identifier.
 * @property displayName the name shown on the profile and in lists.
 * @property githubHandle the member's GitHub username, without the `@`.
 * @property avatarUrl the URL of the member's avatar, or null when they have none.
 * @property headline a short line under the name, such as "Android engineer", or null.
 * @property bio a longer description of the member, or null.
 * @property homeChapter the chapter the member mainly attends, or null when the member hasn't set a home chapter yet.
 * @property followedChapters the chapters the member follows, including the home chapter if followed.
 * @property topics the topics the member lists as interests.
 * @property links the member's external profile links.
 * @property tags the member's tags, in display order. See [MemberTag].
 * @property acceptsMentees whether the member takes mentorship requests.
 * @property openToWork whether the member is looking for work, which shows on their profile.
 * @property joinedOn the date the member joined, in EAT.
 * @property isOrganiser whether the member can check people in at events.
 * @property location where the member is based, in their own words, or null.
 * @property showInNetwork whether others can find the member in search.
 * @property openToCollaborate whether the member shows as open to collaborate.
 */
data class Member(
    val id: MemberId,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val headline: String?,
    val bio: String?,
    val homeChapter: Chapter?,
    val followedChapters: CappedList<Chapter>,
    val topics: CappedList<Topic>,
    val links: List<ProfileLink>,
    val tags: List<MemberTag>,
    val acceptsMentees: Boolean,
    val openToWork: Boolean,
    val joinedOn: LocalDate,
    val isOrganiser: Boolean = false,
    val location: String? = null,
    val showInNetwork: Boolean = true,
    val openToCollaborate: Boolean = false,
)

/**
 * A link on a member's profile to a site outside the app.
 *
 * @property type which site the link points to.
 * @property url the full address of the link, starting with `https://`.
 */
data class ProfileLink(
    val type: ProfileLinkType,
    val url: String,
)

/** The kind of site a [ProfileLink] points to. */
enum class ProfileLinkType {
    /** A GitHub profile. */
    GitHub,

    /** A LinkedIn profile. */
    LinkedIn,

    /** An X (formerly Twitter) profile. */
    X,

    /** A personal website or blog. */
    Website,

    /** Any other site. */
    Other,
}

/** The short form of this member, as event attendees and connections hold it. */
fun Member.summary(): MemberSummary =
    MemberSummary(
        id = id,
        displayName = displayName,
        githubHandle = githubHandle,
        avatarUrl = avatarUrl,
        tags = tags,
    )

/**
 * The member's first name: the first word of [Member.displayName], so "Amina Yusuf" gives "Amina". The name is trimmed first,
 * so extra spaces don't change the result. A blank name gives an empty string.
 */
val Member.firstName: String
    get() = displayName.trim().split(WHITESPACE).first()

private val WHITESPACE = Regex("\\s+")
