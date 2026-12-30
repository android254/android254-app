package ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.MeetupRatingsDomain
import ke.kotlinke.android254.core.domain.ratings.models.RatingFormDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkRatingDomain
import ke.kotlinke.android254.core.domain.ratings.models.TalkToRateDomain
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import kotlin.time.Instant

internal fun RateMeetupUiState.toForm(): RatingFormDomain =
    RatingFormDomain(
        meetup = meetup.copy(comment = meetup.comment.orNullIfBlank()),
        talks =
            talks
                .mapNotNull { row ->
                    row.stars?.let { SessionId(row.sessionId) to TalkRatingDomain(stars = it, comment = row.comment.orNullIfBlank()) }
                }.toMap(),
    )

internal fun RateMeetupUiState.showing(ratings: MeetupRatingsDomain): RateMeetupUiState {
    val filled =
        copy(
            phase =
                when {
                    ratings.canRate -> RateMeetupPhase.Form
                    else -> RateMeetupPhase.Closed
                },
            eventTitle = ratings.eventTitle,
            talks = ratings.talks.map { it.toRow() },
            meetup = ratings.rating ?: MeetupRatingDomain(),
        )
    return filled.copy(saved = filled.toForm())
}

private fun TalkToRateDomain.toRow(): TalkRow =
    TalkRow(
        sessionId = sessionId.value,
        time = startsAt.clockLabel(),
        speakerNames = speakerNames,
        title = title,
        stars = rating?.stars,
        comment = rating?.comment.orEmpty(),
    )

private fun Instant.clockLabel(): String {
    val time = toEatDateTime().time
    return "${time.hour.twoDigits()}:${time.minute.twoDigits()}"
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')

private fun String?.orNullIfBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
