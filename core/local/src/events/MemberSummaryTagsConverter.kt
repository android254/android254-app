package ke.kotlinke.android254.core.local.events

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Stores a summary's tags as one text column, keeping their order.
 *
 * Tags are encoded as a JSON array, so any tag id or label text is safe. A stored value that can't be decoded reads
 * as no tags rather than failing the row. Register it with `@TypeConverters(MemberSummaryTagsConverter::class)`.
 */
class MemberSummaryTagsConverter {
    /** Encodes [tags] as JSON text, in order. */
    @TypeConverter
    fun fromTags(tags: List<MemberSummaryTag>): String = Json.encodeToString(tags)

    /** Decodes text written by [fromTags] back to tags, in order; malformed or legacy text gives an empty list. */
    @TypeConverter
    fun toTags(value: String): List<MemberSummaryTag> =
        try {
            Json.decodeFromString<List<MemberSummaryTag>>(value)
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
}
