package ke.kotlinke.android254.core.local.talks

import androidx.room.Embedded
import androidx.room.Relation
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity

/**
 * A talk submission read with its topic links and its panelists.
 *
 * The relation lists come back in no particular order. [topicIds] and [panelists] sort them by position.
 *
 * @property submission the submission row.
 * @property topicRefs the topic links, in any order.
 * @property panelistLinks the panelists with their member summaries, in any order.
 */
data class TalkSubmissionWithRelations(
    @Embedded val submission: TalkSubmissionEntity,
    @Relation(parentColumn = "id", entityColumn = "submissionId", entity = TalkTopicCrossRef::class)
    val topicRefs: List<TalkTopicCrossRef>,
    @Relation(parentColumn = "id", entityColumn = "submissionId", entity = PanelistEntity::class)
    val panelistLinks: List<PanelistWithMember>,
) {
    /** The IDs of the submission's topics, sorted by position. */
    val topicIds: List<String>
        get() = topicRefs.sortedBy { it.position }.map { it.topicId }

    /** The submission's panelists, sorted by position. */
    val panelists: List<PanelistWithMember>
        get() = panelistLinks.sortedBy { it.panelist.position }
}

/**
 * A panelist row read with the invited member's cached summary.
 *
 * @property panelist the panelist row.
 * @property member the invited member's summary.
 */
data class PanelistWithMember(
    @Embedded val panelist: PanelistEntity,
    @Relation(parentColumn = "memberId", entityColumn = "id")
    val member: MemberSummaryEntity,
)
