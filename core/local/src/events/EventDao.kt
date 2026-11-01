package ke.kotlinke.android254.core.local.events

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes events with their venue, sponsors and attendee previews.
 *
 * Write through [upsertEvent] so an event's venue, sponsors and attendees change together. The row-level functions
 * below it are its building blocks.
 */
@Dao
abstract class EventDao {
    /**
     * Writes [graph] in one transaction: the venue (if any), the event, its sponsors and attendees, then replaces the
     * event's previous sponsor and attendee links with the ones in [graph], positioned by list index.
     */
    @Transaction
    open suspend fun upsertEvent(graph: EventGraph) {
        val eventId = graph.event.id
        graph.venue?.let { upsertVenueRow(it) }
        upsertEventRow(graph.event)
        upsertSponsorRows(graph.sponsors.map { it.first })
        upsertMemberRows(graph.attendees)
        deleteSponsorLinks(eventId)
        deleteAttendeeLinks(eventId)
        insertSponsorLinks(
            graph.sponsors.mapIndexed { index, (sponsor, role) ->
                EventSponsorCrossRef(eventId = eventId, sponsorId = sponsor.id, role = role, position = index)
            },
        )
        insertAttendeeLinks(
            graph.attendees.mapIndexed { index, member ->
                EventAttendeeCrossRef(eventId = eventId, memberId = member.id, position = index)
            },
        )
    }

    /** Emits the event with [id] and its details, and re-emits on change, or `null` while no such event is cached. */
    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    abstract fun observeEvent(id: String): Flow<EventWithDetails?>

    /**
     * Pages the events of [chapterId] with their details, ordered by start time then ID so events that start together
     * keep a stable order.
     */
    @Transaction
    @Query("SELECT * FROM events WHERE chapterId = :chapterId ORDER BY startsAt ASC, id ASC")
    abstract fun pagingSource(chapterId: String): PagingSource<Int, EventWithDetails>

    /** Deletes the event with [id]. Its sponsor and attendee links are removed with it. */
    @Query("DELETE FROM events WHERE id = :id")
    abstract suspend fun deleteEvent(id: String)

    /** Deletes every event. Their sponsor and attendee links are removed with them. */
    @Query("DELETE FROM events")
    abstract suspend fun clearEvents()

    /** Inserts or replaces the venue row. Used by [upsertEvent]. */
    @Upsert
    protected abstract suspend fun upsertVenueRow(venue: VenueEntity)

    /** Inserts or replaces the event row. Used by [upsertEvent]. */
    @Upsert
    protected abstract suspend fun upsertEventRow(event: EventEntity)

    /** Inserts or replaces sponsor rows. Used by [upsertEvent]. */
    @Upsert
    protected abstract suspend fun upsertSponsorRows(sponsors: List<SponsorEntity>)

    /** Inserts or replaces member preview rows. Used by [upsertEvent]. */
    @Upsert
    protected abstract suspend fun upsertMemberRows(members: List<MemberSummaryEntity>)

    /** Removes the sponsor links of [eventId]. Used by [upsertEvent]. */
    @Query("DELETE FROM event_sponsors WHERE eventId = :eventId")
    protected abstract suspend fun deleteSponsorLinks(eventId: String)

    /** Removes the attendee links of [eventId]. Used by [upsertEvent]. */
    @Query("DELETE FROM event_attendees WHERE eventId = :eventId")
    protected abstract suspend fun deleteAttendeeLinks(eventId: String)

    /** Inserts sponsor links. Used by [upsertEvent]. */
    @Insert
    protected abstract suspend fun insertSponsorLinks(links: List<EventSponsorCrossRef>)

    /** Inserts attendee links. Used by [upsertEvent]. */
    @Insert
    protected abstract suspend fun insertAttendeeLinks(links: List<EventAttendeeCrossRef>)
}
