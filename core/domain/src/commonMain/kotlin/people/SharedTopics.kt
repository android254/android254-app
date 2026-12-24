package ke.kotlinke.android254.core.domain.people

/**
 * The topics [member] lists that are also in [myTopics], matched by topic ID.
 *
 * Returns them in the member's order. The result is empty when nothing is shared or [myTopics] is empty.
 *
 * @param member the member to compare with.
 * @param myTopics the viewer's own topics.
 */
fun sharedTopics(
    member: Member,
    myTopics: List<Topic>,
): List<Topic> {
    val mine = myTopics.mapTo(HashSet()) { it.id }
    return member.topics.items.filter { it.id in mine }
}
