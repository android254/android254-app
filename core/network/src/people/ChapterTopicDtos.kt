package ke.kotlinke.android254.core.network.people

import kotlinx.serialization.Serializable

/**
 * A chapter, from `docs/api/contract.md` → People and topics → Models. Returned by `GET /v1/chapters`.
 *
 * @property id the chapter's ID, for example `chp_nairobi`.
 * @property name the chapter's name.
 * @property city the city, or null for an online chapter that has none.
 * @property kind whether the chapter is a city chapter or an online one.
 * @property memberCount the number of members in the chapter.
 */
@Serializable
data class ChapterDto(
    val id: String,
    val name: String,
    val city: String?,
    val kind: ChapterKind,
    val memberCount: Int,
)

/** The kind of a [ChapterDto]. The names are the contract's values. */
@Serializable
enum class ChapterKind {
    CITY,
    ONLINE,
}

/**
 * A topic, from `docs/api/contract.md` → People and topics → Models. Returned by `GET /v1/topics` and
 * `GET /v1/me/topics`.
 *
 * @property id the topic's ID, for example `top_compose`.
 * @property name the topic's name.
 * @property category `STACK`, `ARCHITECTURE` or `EMERGING`, or null when the backend sends none. Kept as a string so
 * an unknown value doesn't fail decoding.
 * @property description the topic's one-line summary, or null when the backend sends none.
 * @property isCustom whether a member created the topic. False when the payload omits it.
 */
@Serializable
data class TopicDto(
    val id: String,
    val name: String,
    val category: String? = null,
    val description: String? = null,
    val isCustom: Boolean = false,
)

/**
 * A topic that is trending in a chapter, from `GET /v1/chapters/{chapterId}/trending-topics`.
 *
 * @property topic the topic.
 * @property count the count the backend reports for the topic in the chapter. The list is ordered by it, highest first.
 */
@Serializable
data class TrendingTopicDto(
    val topic: TopicDto,
    val count: Int,
)

/**
 * The body of `PUT /v1/me/home-chapter`.
 *
 * @property chapterId the chapter to set as the home chapter.
 */
@Serializable
data class SetHomeChapterRequestDto(
    val chapterId: String,
)

/**
 * The body of `PUT /v1/me/topics`. It replaces the member's topics.
 *
 * @property topicIds the IDs of the topics the member picked.
 * @property newTopics names the member typed. Absent when there are none.
 */
@Serializable
data class SetMyTopicsRequestDto(
    val topicIds: List<String>,
    val newTopics: List<String> = emptyList(),
)
