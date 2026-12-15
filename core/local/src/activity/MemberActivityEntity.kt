package ke.kotlinke.android254.core.local.activity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "member_activity")
data class MemberActivityEntity(
    @PrimaryKey val memberId: String,
    val payload: String,
)
