package ke.kotlinke.android254.core.data.community

import ke.kotlinke.android254.core.data.people.toDomain
import ke.kotlinke.android254.core.data.people.toEntities
import ke.kotlinke.android254.core.data.people.toSummaryEntity
import ke.kotlinke.android254.core.domain.community.Connection
import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.local.community.ConnectionEntity
import ke.kotlinke.android254.core.local.community.ConnectionWithMember
import ke.kotlinke.android254.core.network.community.ConnectionDto
import ke.kotlinke.android254.core.network.community.ConnectionStateDto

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
        member = member.toSummaryEntity().toDomain(),
        connectedAt = connectedAt,
    )

/** Maps the connection state payload to the domain [ConnectionState]. */
internal fun ConnectionStateDto.toDomain(): ConnectionState =
    when (this) {
        ConnectionStateDto.NotConnected -> ConnectionState.NotConnected
        is ConnectionStateDto.Connected -> ConnectionState.Connected(since)
    }
