package ke.kotlinke.android254.core.network.ratings.models

import kotlinx.serialization.Serializable

@Serializable
data class FeedbackDto(
    val ready: Boolean,
    val average: Double?,
    val ratingCount: Int?,
    val attendedCount: Int?,
    val firstMeetupCount: Int?,
    val distribution: List<StarCountDto>,
    val comments: List<FeedbackCommentDto>,
)

@Serializable
data class StarCountDto(
    val stars: Int,
    val count: Int,
)

@Serializable
data class FeedbackCommentDto(
    val id: String,
    val text: String,
    val status: CommentStatusDto?,
)

@Serializable
enum class CommentStatusDto { PENDING, APPROVED, HIDDEN }

@Serializable
data class CommentScreeningDto(
    val status: CommentStatusDto,
)
