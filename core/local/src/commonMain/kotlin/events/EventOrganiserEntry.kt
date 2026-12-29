package ke.kotlinke.android254.core.local.events

import kotlinx.serialization.Serializable

@Serializable
data class EventOrganiserEntry(
    val memberId: String,
    val displayName: String,
    val githubHandle: String,
    val avatarUrl: String?,
)
