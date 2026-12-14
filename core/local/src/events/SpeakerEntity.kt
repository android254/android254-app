package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached speaker, mirroring the domain `Speaker`.
 *
 * @property id the speaker's identifier.
 * @property name the speaker's name.
 * @property headline a short line under the name, or null.
 * @property company the company the speaker works for, or null.
 * @property avatarUrl the URL of the speaker's photo, or null.
 * @property bio a longer description of the speaker, or null.
 * @property memberId the speaker's member profile, or null when they are not a member.
 * @property tag a short badge shown with the speaker, such as `Google Developer Expert`, or null.
 */
@Entity(tableName = "speakers")
data class SpeakerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val headline: String?,
    val company: String?,
    val avatarUrl: String?,
    val bio: String?,
    val memberId: String?,
    val tag: String? = null,
)
