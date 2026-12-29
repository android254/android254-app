package ke.kotlinke.android254.core.domain.community.models

import ke.kotlinke.android254.core.domain.community.ConnectionState
import ke.kotlinke.android254.core.domain.people.Member

data class MemberFoundDomain(
    val member: Member,
    val connection: ConnectionState,
)
