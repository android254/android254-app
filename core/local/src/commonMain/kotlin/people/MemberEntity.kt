package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached member profile, mirroring the domain member.
 *
 * @property id the member's identifier.
 * @property displayName the name shown on the profile.
 * @property githubHandle the member's GitHub username, without the `@`.
 * @property avatarUrl the URL of the member's avatar, or null when they have none.
 * @property headline the member's one-line headline, or null when they have none.
 * @property bio the member's longer bio, or null when they have none.
 * @property homeChapterId the member's home chapter, or null when they haven't set one.
 * @property openToWork whether the member is open to work.
 * @property acceptsMentees whether the member takes mentorship requests.
 * @property joinedOn the date the member joined, as ISO `LocalDate` text.
 * @property isOrganiser whether the member can check people in at events.
 * @property location where the member is based, or null when they haven't said.
 * @property showInNetwork whether others can find the member in search.
 * @property openToCollaborate whether the member shows as open to collaborate.
 */
@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
    val headline: String?,
    val bio: String?,
    val homeChapterId: String?,
    val openToWork: Boolean,
    val acceptsMentees: Boolean,
    val joinedOn: String,
    val isOrganiser: Boolean,
    val location: String? = null,
    val showInNetwork: Boolean = true,
    val openToCollaborate: Boolean = false,
)
