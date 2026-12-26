package ke.kotlinke.android254.core.network.connectionrequests.models

import ke.kotlinke.android254.core.network.people.MemberDto
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class ConnectionRequestDto(
    val member: MemberDto,
    val note: String? = null,
    val sentAt: Instant,
    val sharedTopics: List<String> = emptyList(),
)

@Serializable
data class ConnectionRequestsDto(
    val received: List<ConnectionRequestDto>,
    val sentCount: Int,
)

@Serializable
data class SendConnectionRequestBodyDto(
    val note: String? = null,
)
