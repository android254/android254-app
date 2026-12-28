package ke.kotlinke.android254.core.local.people

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A member read with their links, tags, followed chapters and topics.
 *
 * The relation lists come back in no particular order, so [links], [tags], [chapterIds] and [topicIds] sort them by position.
 *
 * @property member the member's profile.
 * @property linkRows the member's link rows, in any order.
 * @property tagRows the member's tag rows, in any order.
 * @property chapterRows the member's followed-chapter rows, in any order.
 * @property topicRows the member's topic rows, in any order.
 */
data class MemberWithRelations(
    @Embedded val member: MemberEntity,
    @Relation(parentColumn = "id", entityColumn = "memberId")
    val linkRows: List<MemberLinkEntity>,
    @Relation(parentColumn = "id", entityColumn = "memberId")
    val tagRows: List<MemberTagEntity>,
    @Relation(parentColumn = "id", entityColumn = "memberId")
    val chapterRows: List<MemberChapterCrossRef>,
    @Relation(parentColumn = "id", entityColumn = "memberId")
    val topicRows: List<MemberTopicCrossRef>,
) {
    /** The member's links, sorted by position. */
    val links: List<MemberLinkEntity>
        get() = linkRows.sortedBy { it.position }

    /** The member's tags, sorted by position. */
    val tags: List<MemberTagEntity>
        get() = tagRows.sortedBy { it.position }

    /** The IDs of the chapters the member follows, sorted by position. */
    val chapterIds: List<String>
        get() = chapterRows.sortedBy { it.position }.map { it.chapterId }

    /** The IDs of the topics on the member's profile, sorted by position. */
    val topicIds: List<String>
        get() = topicRows.sortedBy { it.position }.map { it.topicId }
}
