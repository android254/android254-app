package ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel

import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import kotlinx.datetime.DayOfWeek

internal data class RateMeetupUiState(
    val phase: RateMeetupPhase = RateMeetupPhase.Loading,
    val offline: Boolean = false,
    val eventTitle: String = "",
    val talks: List<TalkRow> = emptyList(),
    val meetup: MeetupRatingDomain = MeetupRatingDomain(),
    val saved: RatingFormDomain = RatingFormDomain(),
    val sending: Boolean = false,
    val firstName: String? = null,
) {
    val ratingCount: Int get() = talks.count { it.stars != null } + listOfNotNull(meetup.stars).size

    val canSend: Boolean get() = !sending && toForm() != saved

    val thankedSpeakers: List<String> get() = talks.filter { it.stars != null }.flatMap { it.speakerNames }.distinct()
}

internal enum class RateMeetupPhase { Loading, Failed, Closed, Form, Thanks }

internal data class TalkRow(
    val sessionId: String,
    val time: String,
    val speakerNames: List<String>,
    val title: String,
    val stars: Int?,
    val comment: String,
)

internal sealed interface RateMeetupEvent {
    data object RetryClicked : RateMeetupEvent

    data class TalkRated(
        val sessionId: String,
        val stars: Int?,
    ) : RateMeetupEvent

    data class TalkCommentChanged(
        val sessionId: String,
        val comment: String,
    ) : RateMeetupEvent

    data class MeetupRated(
        val stars: Int?,
    ) : RateMeetupEvent

    data class CommentChanged(
        val comment: String,
    ) : RateMeetupEvent

    data class FirstMeetupAnswered(
        val firstMeetup: Boolean,
    ) : RateMeetupEvent

    data object SkipClicked : RateMeetupEvent

    data object SendClicked : RateMeetupEvent
}

internal sealed interface RateMeetupEffect {
    data class Skipped(
        val closesOn: DayOfWeek,
    ) : RateMeetupEffect

    data class SendFailed(
        val offline: Boolean,
    ) : RateMeetupEffect
}
