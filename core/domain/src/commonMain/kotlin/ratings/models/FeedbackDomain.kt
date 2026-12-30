package ke.kotlinke.android254.core.domain.ratings.models

sealed interface FeedbackDomain {
    data object NotEnoughRatings : FeedbackDomain

    data class Ready(
        val average: Double,
        val ratingCount: Int,
        val attendedCount: Int,
        val firstMeetupCount: Int?,
        val countByStars: Map<Int, Int>,
        val comments: List<FeedbackCommentDomain>,
    ) : FeedbackDomain
}

data class FeedbackCommentDomain(
    val id: String,
    val text: String,
    val status: CommentStatusDomain?,
)

enum class CommentStatusDomain { Pending, Approved, Hidden }
