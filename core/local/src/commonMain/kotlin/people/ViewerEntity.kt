package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The signed-in member. The table holds at most one row, in [slot] 0.
 *
 * There is no foreign key to `members`, because the viewer can be set before their profile is cached.
 *
 * @property slot the row's slot, always 0.
 * @property memberId the signed-in member.
 */
@Entity(tableName = "viewer")
data class ViewerEntity(
    @PrimaryKey val slot: Int = 0,
    val memberId: String,
)
