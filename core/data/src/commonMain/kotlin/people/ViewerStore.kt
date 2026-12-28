package ke.kotlinke.android254.core.data.people

import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.people.MemberDto

/**
 * Stores [dto] as the signed-in member and marks it as the viewer. Callers run it inside a transaction, so it commits
 * with their other writes (for example the viewer's topics).
 */
internal suspend fun upsertViewer(
    memberDao: MemberDao,
    chapterTopicDao: ChapterTopicDao,
    dto: MemberDto,
) {
    upsertMember(memberDao, chapterTopicDao, dto)
    memberDao.setViewer(dto.id)
}

internal suspend fun upsertMember(
    memberDao: MemberDao,
    chapterTopicDao: ChapterTopicDao,
    dto: MemberDto,
) {
    val graph = dto.toEntities()
    chapterTopicDao.upsertTopics(dto.customTopics.map { it.toEntity() })
    memberDao.upsertMember(graph.member, graph.links, graph.tags, graph.chapterIds, graph.topicIds)
}
