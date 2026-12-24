package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached topic, mirroring the domain topic.
 *
 * @property id the topic's identifier.
 * @property name the topic's display name.
 * @property category the contract's category value as the backend sent it, or null.
 * @property description the topic's one-line summary, or null.
 * @property isCustom whether a member created the topic, so it isn't in the public list.
 */
@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String? = null,
    val description: String? = null,
    val isCustom: Boolean = false,
)
