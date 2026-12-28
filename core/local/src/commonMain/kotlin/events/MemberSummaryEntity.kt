package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached member preview, mirroring the domain `MemberSummary`.
 *
 * @property id the member's identifier.
 * @property displayName the name shown in lists.
 * @property githubHandle the member's GitHub username, without the `@`.
 * @property avatarUrl the URL of the member's avatar, or null when they have none.
 * @property tags the member's tags in display order, stored on the summary row. They are independent of `member_tags`, so a
 * summary write never changes a full profile's tags and a profile write never changes a summary's.
 */
@Entity(tableName = "member_summaries")
data class MemberSummaryEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val tags: List<MemberSummaryTag> = emptyList(),
)
