package ke.kotlinke.android254.core.network.people

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A member, from `docs/api/contract.md` → People and topics → Models. Returned by `GET /v1/me`, `GET /v1/members/{id}`,
 * the member search and the topic and chapter writes.
 *
 * @property id the member's ID, for example `mem_01`.
 * @property displayName the name shown in the app.
 * @property githubHandle the GitHub login.
 * @property avatarUrl the avatar image URL, or null when the member has none.
 * @property headline a short line under the name, or null when unset.
 * @property bio the longer profile text, or null when unset.
 * @property homeChapterId the home chapter's ID, or null when unset.
 * @property followedChapterIds the IDs of the chapters the member follows.
 * @property topicIds the IDs of the topics the member picked.
 * @property links the profile links.
 * @property openToWork whether the member shows as open to work.
 * @property joinedOn the date the member joined.
 * @property onboardingCompletedAt when the member finished onboarding, or null while they haven't.
 */
@Serializable
data class MemberDto(
    val id: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val headline: String?,
    val bio: String?,
    val homeChapterId: String?,
    val followedChapterIds: List<String>,
    val topicIds: List<String>,
    val links: List<ProfileLinkDto>,
    val openToWork: Boolean,
    val joinedOn: LocalDate,
    val onboardingCompletedAt: Instant? = null,
)

/**
 * A member as a short reference, used where the full profile isn't needed, for example in connections and panel
 * invites.
 *
 * @property id the member's ID.
 * @property displayName the name shown in the app.
 * @property githubHandle the GitHub login.
 * @property avatarUrl the avatar image URL, or null when the member has none.
 */
@Serializable
data class MemberSummaryDto(
    val id: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
)

/**
 * A link on a member's profile.
 *
 * @property type the kind of link.
 * @property url the link target.
 */
@Serializable
data class ProfileLinkDto(
    val type: ProfileLinkType,
    val url: String,
)

/** The kind of a [ProfileLinkDto]. The names are the contract's values. */
@Serializable
enum class ProfileLinkType {
    GITHUB,
    LINKEDIN,
    X,
    WEBSITE,
    OTHER,
}

/**
 * The body of `PUT /v1/me`: the editable profile fields.
 *
 * @property displayName the name shown in the app.
 * @property headline a short line under the name. A null is sent as an absent field (see `NetworkJson`).
 * @property bio the longer profile text. A null is sent as an absent field (see `NetworkJson`).
 * @property links the profile links, replacing the current list.
 * @property openToWork whether the member shows as open to work.
 */
@Serializable
data class ProfileUpdateDto(
    val displayName: String,
    val headline: String?,
    val bio: String?,
    val links: List<ProfileLinkDto>,
    val openToWork: Boolean,
)
