package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached chapter, mirroring the domain chapter.
 *
 * @property id the chapter's identifier.
 * @property name the chapter's display name.
 * @property city the city the chapter meets in, or null when it has none.
 * @property kind the chapter's kind, stored as its name.
 * @property memberCount the number of members in the chapter.
 */
@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val city: String?,
    val kind: String,
    val memberCount: Int,
)
