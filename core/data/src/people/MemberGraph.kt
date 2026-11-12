package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.local.people.MemberEntity
import ke.kotlinke.android254.core.local.people.MemberLinkEntity

/**
 * The rows `MemberDao.upsertMember` takes for one member payload.
 *
 * @property member the member's profile row.
 * @property links the member's link rows, positioned by their list index.
 * @property chapterIds the followed chapters' IDs, in order.
 * @property topicIds the topics' IDs, in order.
 */
internal data class MemberGraph(
    val member: MemberEntity,
    val links: List<MemberLinkEntity>,
    val chapterIds: List<String>,
    val topicIds: List<String>,
)
