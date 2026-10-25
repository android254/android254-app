package ke.kotlinke.android254.core.domain.rules

import ke.kotlinke.android254.core.domain.events.Event

/** How many seats are left at an [Event], and whether members should be warned or waitlisted. */
sealed interface SeatStatus {
    /**
     * Seats are free and there are plenty of them.
     *
     * @property seatsLeft the number of seats still free. Always above 0.
     */
    data class Available(
        val seatsLeft: Int,
    ) : SeatStatus

    /**
     * Seats are free, but fewer than 15% of the capacity is left.
     *
     * @property seatsLeft the number of seats still free. Always above 0.
     */
    data class FewLeft(
        val seatsLeft: Int,
    ) : SeatStatus

    /** No seats are left. New RSVPs go to the waiting list. */
    data object Full : SeatStatus

    /** The event has no capacity limit, so there is no seat count to show. */
    data object Unlimited : SeatStatus
}

/**
 * Works out how many seats are left at [event]: its capacity minus the members going, never below 0.
 *
 * An event with no capacity is [SeatStatus.Unlimited]. Otherwise the status is [SeatStatus.FewLeft] when the seats
 * left are below 15% of the capacity, computed with integer maths so that exactly 15% still counts as
 * [SeatStatus.Available].
 *
 * @param event the event whose seats are counted.
 * @return [SeatStatus.Unlimited] when the event has no capacity, [SeatStatus.Full] when no seats are left,
 *   [SeatStatus.FewLeft] when fewer than 15% are left, and [SeatStatus.Available] otherwise.
 */
fun seatStatus(event: Event): SeatStatus {
    val capacity = event.capacity ?: return SeatStatus.Unlimited
    val seatsLeft = (capacity - event.attendees.totalCount).coerceAtLeast(0)
    return when {
        seatsLeft == 0 -> SeatStatus.Full
        seatsLeft.toLong() * 100L < capacity.toLong() * 15L -> SeatStatus.FewLeft(seatsLeft)
        else -> SeatStatus.Available(seatsLeft)
    }
}
