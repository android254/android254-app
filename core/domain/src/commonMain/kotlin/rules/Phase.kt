package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlin.time.Instant

/** Where an [Event] or a [Session] stands in time, computed from its start and end and the current time. */
enum class Phase {
    /** Not started yet. */
    Upcoming,

    /** Started and not yet ended. */
    Live,

    /** Ended. */
    Ended,

    /** The event has been cancelled. Only an event can be cancelled. */
    Cancelled,
}

/**
 * Works out the [Phase] of [event] at [now]. A cancelled event is [Phase.Cancelled] whatever the time.
 *
 * Otherwise the event is [Phase.Upcoming] before its start, [Phase.Live] from its start up to but not including its
 * end, and [Phase.Ended] from its end onwards.
 *
 * @param event the event to place in time.
 * @param now the current instant.
 * @return the event's phase at [now].
 */
fun eventPhase(
    event: Event,
    now: Instant,
): Phase =
    when {
        event.status == EventStatus.Cancelled -> Phase.Cancelled
        else -> phaseBetween(start = event.startsAt, end = event.endsAt, now = now)
    }

/**
 * Works out the [Phase] of [session] at [now]: [Phase.Upcoming] before its start, [Phase.Live] from its start up to
 * but not including its end, and [Phase.Ended] from its end onwards. A session has no status of its own, so it is
 * never [Phase.Cancelled]; its event's cancellation is checked with [eventPhase].
 *
 * When an organiser picked what's on now, [Session.pickedPhase] wins over the planned times on the session's own EAT
 * day.
 *
 * @param session the session to place in time.
 * @param now the current instant.
 * @return the session's phase at [now].
 */
fun sessionPhase(
    session: Session,
    now: Instant,
): Phase =
    session.pickedPhase?.takeIf { now.toEatDate() == session.startsAt.toEatDate() }
        ?: phaseBetween(start = session.startsAt, end = session.endsAt, now = now)

private fun phaseBetween(
    start: Instant,
    end: Instant,
    now: Instant,
): Phase =
    when {
        now < start -> Phase.Upcoming
        now < end -> Phase.Live
        else -> Phase.Ended
    }
