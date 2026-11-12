package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached topic, mirroring the domain topic.
 *
 * @property id the topic's identifier.
 * @property name the topic's display name.
 */
@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val name: String,
)
