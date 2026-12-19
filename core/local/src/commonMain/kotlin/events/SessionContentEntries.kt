package ke.kotlinke.android254.core.local.events

import kotlinx.serialization.Serializable

@Serializable
data class SessionTopicEntry(
    val topicId: String,
    val name: String,
    val category: String?,
    val description: String?,
)

@Serializable
data class SessionTakeawayEntry(
    val title: String,
    val description: String?,
)

@Serializable
data class SessionResourceEntry(
    val kind: String,
    val url: String?,
    val detail: String?,
)
