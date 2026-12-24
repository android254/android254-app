package ke.kotlinke.android254.core.local.events

import kotlinx.serialization.Serializable

/**
 * A tag stored on a [MemberSummaryEntity].
 *
 * Tags are server-defined, so [tagId] and [label] are stored as given.
 *
 * @property tagId the tag's identifier.
 * @property label the text shown for the tag.
 */
@Serializable
data class MemberSummaryTag(
    val tagId: String,
    val label: String,
)
