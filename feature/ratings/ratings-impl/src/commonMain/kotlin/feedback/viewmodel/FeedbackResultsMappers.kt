package ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlin.math.roundToInt

private const val TENTHS = 10

private val starsByAnswer =
    listOf(
        FeedbackAnswer.LovedIt to listOf(5),
        FeedbackAnswer.Good to listOf(4),
        FeedbackAnswer.Okay to listOf(3),
        FeedbackAnswer.Meh to listOf(2, 1),
    )

internal fun FeedbackDomain.Ready.toResults(): FeedbackResults =
    FeedbackResults(
        average = oneDecimal(average),
        ratingCount = ratingCount,
        attendedCount = attendedCount,
        firstMeetupCount = firstMeetupCount,
        bars =
            starsByAnswer.map { (answer, stars) ->
                val people = stars.sumOf { countByStars[it] ?: 0 }
                FeedbackBar(answer = answer, people = people, share = people.toFloat() / ratingCount.coerceAtLeast(1))
            },
        comments = comments.map { FeedbackComment(id = it.id, text = it.text, status = it.status) },
    )

internal fun Session.toFeedbackHeader(): FeedbackHeader = FeedbackHeader(title = title, date = startsAt.toEatDate(), minutes = (endsAt - startsAt).inWholeMinutes.toInt())

internal fun Event.toFeedbackHeader(): FeedbackHeader = FeedbackHeader(title = title, date = startsAt.toEatDate(), minutes = null)

internal fun List<Session>.toFeedbackTalks(): List<FeedbackTalk> =
    filter { it.format != SessionFormat.Break }
        .sortedBy { it.startsAt }
        .map { session -> FeedbackTalk(sessionId = session.id.value, title = session.title, speakers = session.speakers.joinToString { it.name }) }

private fun oneDecimal(value: Double): String {
    val tenths = (value * TENTHS).roundToInt()
    return "${tenths / TENTHS}.${tenths % TENTHS}"
}
