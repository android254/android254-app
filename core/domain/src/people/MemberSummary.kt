package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.ids.MemberId

/**
 * The part of a [Member] that lists and related objects need: enough to show a name and avatar.
 *
 * @property id the member's identifier.
 * @property displayName the name shown in lists.
 * @property githubHandle the member's GitHub username, without the `@`.
 * @property avatarUrl the URL of the member's avatar, or null when they have none.
 * @property tags the member's tags, in display order.
 */
data class MemberSummary(
    val id: MemberId,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val tags: List<MemberTag>,
)
