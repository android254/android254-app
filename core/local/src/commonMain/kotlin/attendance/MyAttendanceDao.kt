package ke.kotlinke.android254.core.local.attendance

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Reads and writes the signed-in member's RSVPs and tickets. */
@Dao
abstract class MyAttendanceDao {
    /** Inserts the RSVP, or replaces the existing one for the same event. */
    @Upsert
    abstract suspend fun upsertRsvp(rsvp: MyRsvpEntity)

    /** Emits the RSVP for [eventId] and re-emits on change, or `null` while there is none. */
    @Query("SELECT * FROM my_rsvps WHERE eventId = :eventId")
    abstract fun observeRsvp(eventId: String): Flow<MyRsvpEntity?>

    /**
     * Stores the ticket, replacing any existing ticket with the same ID or for the same event, since a member holds
     * one ticket per event.
     *
     * Must stay `REPLACE`, not `@Upsert`: `my_tickets` has a unique index on `eventId`, so a reissued ticket (new ID,
     * same event) would fail an upsert keyed on the primary key. Guarded by
     * `MyAttendanceDaoTest.reissuedTicketReplacesOldTicketForSameEvent`.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertTicket(ticket: MyTicketEntity)

    /** Emits the ticket for [eventId] and re-emits on change, or `null` while there is none. */
    @Query("SELECT * FROM my_tickets WHERE eventId = :eventId")
    abstract fun observeTicket(eventId: String): Flow<MyTicketEntity?>

    /** Deletes the ticket for [eventId], leaving other events' tickets and every RSVP in place. */
    @Query("DELETE FROM my_tickets WHERE eventId = :eventId")
    abstract suspend fun deleteTicket(eventId: String)

    /** Deletes every RSVP and ticket, for sign-out. */
    @Transaction
    open suspend fun clearMine() {
        deleteAllRsvps()
        deleteAllTickets()
    }

    /** Deletes every RSVP. Used by [clearMine]. */
    @Query("DELETE FROM my_rsvps")
    protected abstract suspend fun deleteAllRsvps()

    /** Deletes every ticket. Used by [clearMine]. */
    @Query("DELETE FROM my_tickets")
    protected abstract suspend fun deleteAllTickets()
}
