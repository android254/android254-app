package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.data.connectionrequests.toDomain
import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.people.toSummaryEntity
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.community.Network
import ke.kotlinke.android254.core.domain.community.NetworkLink
import ke.kotlinke.android254.core.domain.community.NetworkMember
import ke.kotlinke.android254.core.domain.community.models.MemberFoundDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.community.ConnectionWithMember
import ke.kotlinke.android254.core.local.people.ChapterEntity
import ke.kotlinke.android254.core.local.people.MemberChapterCrossRef
import ke.kotlinke.android254.core.local.people.MemberTopicCrossRef
import ke.kotlinke.android254.core.local.people.MemberWithRelations
import ke.kotlinke.android254.core.local.people.TopicEntity
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto
import ke.kotlinke.android254.core.network.community.MemberFoundDto
import ke.kotlinke.android254.core.network.community.NetworkDto

// DTO → entity.

/**
 * Maps a connection payload to the rows it is stored as. The list position is not set here, because `ConnectionDao`
 * assigns it.
 */
internal fun ConnectionDto.toEntities(): ConnectionGraph =
    ConnectionGraph(
        connection = ConnectionEntity(memberId = member.id, connectedAt = connectedAt, position = 0),
        member = member.toEntities(),
        summary = member.toSummaryEntity(),
    )

// Entity → domain.

/** Maps a connection row, joined with the member's summary, to the domain [Connection]. */
internal fun ConnectionWithMember.toDomain(): Connection =
    Connection(
        member = member.toDomain(),
        connectedAt = connection.connectedAt,
    )

// DTO → domain.

/** Maps a connection payload to the domain [Connection], with the member as a summary. */
internal fun ConnectionDto.toConnection(): Connection =
    Connection(
        member = member.toSummaryEntity().toDomain().copy(tags = member.tags.map { it.toDomain() }),
        connectedAt = connectedAt,
    )

/** Maps the connection state payload to the domain [ConnectionState]. */
internal fun ConnectionStateDto.toDomain(): ConnectionState =
    when (this) {
        ConnectionStateDto.NotConnected -> ConnectionState.NotConnected
        is ConnectionStateDto.Connected -> ConnectionState.Connected(since)
        is ConnectionStateDto.RequestSent -> ConnectionState.RequestSent(sentAt)
        is ConnectionStateDto.RequestReceived -> ConnectionState.RequestReceived(request.toDomain())
    }

/** Maps the network payload to the domain [Network], keeping the server's order. */
internal fun NetworkDto.toDomain(): Network =
    Network(
        connectionCount = connectionCount,
        sharedTopicCount = sharedTopicCount,
        members = members.map { NetworkMember(member = it.member.toDomain(), sharedTopics = it.sharedTopics) },
        links = links.map { NetworkLink(a = MemberId(it.a), b = MemberId(it.b)) },
    )

internal fun MemberFoundDto.toDomain(
    chapters: Map<String, ChapterEntity>,
    topics: Map<String, TopicEntity>,
): MemberFoundDomain {
    val graph = member.toEntities()
    val relations =
        MemberWithRelations(
            member = graph.member,
            linkRows = graph.links,
            tagRows = graph.tags,
            chapterRows = graph.chapterIds.mapIndexed { index, id -> MemberChapterCrossRef(member.id, id, index) },
            topicRows = graph.topicIds.mapIndexed { index, id -> MemberTopicCrossRef(member.id, id, index) },
        )
    return MemberFoundDomain(
        member = relations.toDomain(chapters = chapters, topics = topics),
        connection = connection.toDomain(),
    )
}
