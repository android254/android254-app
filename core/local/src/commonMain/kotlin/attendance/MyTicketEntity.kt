package ke.kotlinke.android254.core.local.attendance

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * The signed-in member's entry ticket, mirroring the domain `Ticket`.
 *
 * The domain's `EntryType` is stored as its name in [entryType]. There is no foreign key to `events`, because a
 * ticket can arrive before its event is cached. [eventId] is unique: a member holds one ticket per event.
 *
 * @property id the ticket's identifier.
 * @property eventId the event the ticket is for.
 * @property attendeeName the name printed on the ticket.
 * @property entryType the entry type name, such as `General` or `Speaker`.
 * @property hall the hall the attendee should go to, or null when none is assigned.
 * @property floor the floor the hall is on, or null when none is assigned.
 * @property qrPayload the content of the ticket's QR code.
 * @property shortCode the six-character code organisers can type when a scan fails.
 * @property checkedInAt when the attendee was checked in at the door, or null when they haven't been.
 */
@Entity(
    tableName = "my_tickets",
    indices = [Index(value = ["eventId"], unique = true)],
)
data class MyTicketEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val attendeeName: String,
    val entryType: String,
    val hall: String?,
    val floor: String?,
    val qrPayload: String,
    val shortCode: String,
    val checkedInAt: Instant? = null,
)
