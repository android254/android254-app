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
 * @property tags the server-defined tags, in display order. Empty when the payload has none.
 * @property acceptsMentees whether the member accepts mentees. False when the payload omits it.
 * @property openToWork whether the member shows as open to work.
 * @property joinedOn the date the member joined.
 * @property onboardingCompletedAt when the member finished onboarding, or null while they haven't.
 * @property isOrganiser whether the member can check people in at events. False when the payload omits it.
 * @property customTopics the full topic for each ID in [topicIds] that a member created.
 * @property location where the member is based, or null when unset.
 * @property showInNetwork whether others can find the member in search. True when the payload omits it.
 * @property openToCollaborate whether the member shows as open to collaborate. False when the payload omits it.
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
    val tags: List<TagDto> = emptyList(),
    val acceptsMentees: Boolean = false,
    val openToWork: Boolean,
    val joinedOn: LocalDate,
    val onboardingCompletedAt: Instant? = null,
    val isOrganiser: Boolean = false,
    val customTopics: List<TopicDto> = emptyList(),
    val location: String? = null,
    val showInNetwork: Boolean = true,
    val openToCollaborate: Boolean = false,
)

/**
 * A member as a short reference, used where the full profile isn't needed, for example in connections and panel
 * invites.
 *
 * @property id the member's ID.
 * @property displayName the name shown in the app.
 * @property githubHandle the GitHub login.
 * @property avatarUrl the avatar image URL, or null when the member has none.
 * @property tags the server-defined tags, in display order. Empty when the payload has none.
 */
@Serializable
data class MemberSummaryDto(
    val id: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val tags: List<TagDto> = emptyList(),
)

/**
 * A server-defined member tag, such as Mentor or Writer. The app shows [label] and never switches on [id].
 *
 * @property id the tag's ID, for example `mentor`. Used as the `tag` filter value.
 * @property label the name shown in the app.
 */
@Serializable
data class TagDto(
    val id: String,
    val label: String,
)

/**
 * A talk a member gave, from `docs/api/contract.md` → People and topics → Models. Returned inside
 * `GET /v1/members/{id}/talks`.
 *
 * @property sessionId the session's ID.
 * @property eventId the event's ID.
 * @property title the talk's title.
 * @property eventTitle the event's title.
 * @property startsAt when the session starts.
 * @property minutes the talk's length in minutes.
 */
@Serializable
data class MemberTalkDto(
    val sessionId: String,
    val eventId: String,
    val title: String,
    val eventTitle: String,
    val startsAt: Instant,
    val minutes: Int,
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
 * @property location where the member is based. Absent leaves it unchanged, and an empty string clears it.
 * @property showInNetwork whether others can find the member in search. Absent leaves it unchanged.
 * @property openToCollaborate whether the member shows as open to collaborate. Absent leaves it unchanged.
 * @property acceptsMentees whether the member accepts mentees. Absent leaves it unchanged.
 */
@Serializable
data class ProfileUpdateDto(
    val displayName: String,
    val headline: String?,
    val bio: String?,
    val links: List<ProfileLinkDto>,
    val openToWork: Boolean,
    val location: String? = null,
    val showInNetwork: Boolean? = null,
    val openToCollaborate: Boolean? = null,
    val acceptsMentees: Boolean? = null,
)
