package ke.kotlinke.android254.core.local.attendance

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * The signed-in member's RSVP to an event, mirroring the domain `Rsvp`.
 *
 * The domain's sealed `RsvpStatus` is stored as its name in [status]. Only `Waitlisted` has a [waitlistPosition].
 * There is no foreign key to `events`, because an RSVP can arrive before its event is cached.
 *
 * @property eventId the event the RSVP is for. One RSVP per event.
 * @property status the RSVP status name, such as `Going` or `Waitlisted`.
 * @property waitlistPosition the member's place on the waiting list, or null when they are not waitlisted.
 * @property updatedAt when the RSVP last changed.
 */
@Entity(tableName = "my_rsvps")
data class MyRsvpEntity(
    @PrimaryKey val eventId: String,
    val status: String,
    val waitlistPosition: Int?,
    val updatedAt: Instant,
)
