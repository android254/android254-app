package ke.kotlinke.android254.core.domain.connectionrequests.models

import ke.kotlinke.android254.core.domain.people.Member
import kotlin.time.Instant

data class ConnectionRequestDomain(
    val member: Member,
    val note: String?,
    val sentAt: Instant,
    val sharedTopics: List<String>,
)

data class ConnectionRequestsDomain(
    val received: List<ConnectionRequestDomain>,
    val sentCount: Int,
)
