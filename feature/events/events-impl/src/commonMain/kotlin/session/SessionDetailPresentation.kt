@file:Suppress("MatchingDeclarationName")

package ke.kotlinke.android254.feature.events.impl.session

import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDateTime
import ke.kotlinke.android254.feature.events.impl.month
import ke.kotlinke.android254.feature.events.impl.weekday
import kotlinx.datetime.isoDayNumber
import kotlin.time.Instant

internal enum class SessionBadge { Cancelled, Upcoming, Live, Ended }

internal fun sessionBadge(
    phase: Phase,
    eventCancelled: Boolean,
): SessionBadge =
    when {
        eventCancelled || phase == Phase.Cancelled -> SessionBadge.Cancelled
        phase == Phase.Upcoming -> SessionBadge.Upcoming
        phase == Phase.Live -> SessionBadge.Live
        else -> SessionBadge.Ended
    }

internal fun sessionNumber(
    id: SessionId,
    sessions: List<Session>,
): Int? {
    val ordered =
        sessions
            .filter { it.format != SessionFormat.Break }
            .sortedWith(compareBy({ it.startsAt }, { it.id.value }))
    val index = ordered.indexOfFirst { it.id == id }
    return index.takeIf { it >= 0 }?.plus(1)
}

internal fun sessionTimeRange(
    startsAt: Instant,
    endsAt: Instant,
): String {
    val start = startsAt.formatEatClockTime()
    val end = endsAt.formatEatClockTime()
    val startPeriod = start.substringAfterLast(' ')
    val endPeriod = end.substringAfterLast(' ')
    val startText =
        when (startPeriod) {
            endPeriod -> start.substringBeforeLast(' ')
            else -> start
        }
    return "$startText – $end EAT"
}

internal fun readyCount(resources: List<SessionResourceDomain>): Int = resources.count { !it.url.isNullOrBlank() }

internal fun sessionShareText(session: Session): String {
    val start = session.startsAt.toEatDateTime()
    val date = "${weekday(start.date.dayOfWeek.isoDayNumber)}, ${start.date.day} ${month(start.date.month)} ${start.date.year}"
    return listOfNotNull(
        session.title,
        "$date, ${session.startsAt.formatEatClockTime()} EAT",
        session.room?.takeIf(String::isNotBlank),
        "Android254",
    ).joinToString(" · ")
}
