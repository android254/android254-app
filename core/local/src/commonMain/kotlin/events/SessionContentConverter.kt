package ke.kotlinke.android254.core.local.events

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SessionContentConverter {
    @TypeConverter
    fun fromTopics(topics: List<SessionTopicEntry>): String = Json.encodeToString(topics)

    @TypeConverter
    fun toTopics(value: String): List<SessionTopicEntry> = decode(value)

    @TypeConverter
    fun fromTakeaways(takeaways: List<SessionTakeawayEntry>): String = Json.encodeToString(takeaways)

    @TypeConverter
    fun toTakeaways(value: String): List<SessionTakeawayEntry> = decode(value)

    @TypeConverter
    fun fromResources(resources: List<SessionResourceEntry>): String = Json.encodeToString(resources)

    @TypeConverter
    fun toResources(value: String): List<SessionResourceEntry> = decode(value)

    @TypeConverter
    fun fromOrganisers(organisers: List<EventOrganiserEntry>): String = Json.encodeToString(organisers)

    @TypeConverter
    fun toOrganisers(value: String): List<EventOrganiserEntry> = decode(value)

    private inline fun <reified T> decode(value: String): List<T> =
        try {
            Json.decodeFromString<List<T>>(value)
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
}
