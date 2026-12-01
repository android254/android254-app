package ke.kotlinke.android254.core.local.events

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * Reads and writes events with their venue, sponsors and attendee previews, and the per-chapter event lists that page
 * them.
 *
 * Write through [upsertEvent] or [upsertEvents] so an event's venue, sponsors and attendees change together. The
 * row-level functions below them are their building blocks.
 */
@Dao
abstract class EventDao {
    /**
     * Writes [graph] in one transaction: the venue (if any), the event, its sponsors and attendees, then replaces the
     * event's previous sponsor and attendee links with the ones in [graph], positioned by list index.
     */
    @Transaction
    open suspend fun upsertEvent(graph: EventGraph) {
        writeGraph(graph)
    }

    /** Writes every graph in [graphs] in one transaction, so a paging source is invalidated once. */
    @Transaction
    open suspend fun upsertEvents(graphs: List<EventGraph>) {
        graphs.forEach { writeGraph(it) }
    }

    /** Emits the event with [id] and its details, and re-emits on change, or `null` while no such event is cached. */
    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    abstract fun observeEvent(id: String): Flow<EventWithDetails?>

    /**
     * Pages the events of [chapterId] with their details, in the order of the chapter's event list (its `position`).
     * Events are not sorted by their start time here.
     */
    @Transaction
    @Query(
        "SELECT events.* FROM events " +
            "INNER JOIN chapter_event_list ON chapter_event_list.eventId = events.id " +
            "WHERE chapter_event_list.chapterId = :chapterId " +
            "ORDER BY chapter_event_list.position ASC",
    )
    abstract fun pagingSource(chapterId: String): PagingSource<Int, EventWithDetails>

    @Transaction
    @Query(
        "SELECT events.* FROM events " +
            "INNER JOIN chapter_event_list ON chapter_event_list.eventId = events.id " +
            "WHERE chapter_event_list.chapterId = :chapterId " +
            "AND events.status = 'Scheduled' AND events.endsAt > :now " +
            "ORDER BY events.startsAt ASC LIMIT 1",
    )
    abstract fun observeNextEvent(
        chapterId: String,
        now: Instant,
    ): Flow<EventWithDetails?>

    /**
     * Emits the events in [chapterId]'s event list whose `startsAt` is at or after [fromInclusive] and before
     * [toExclusive], ordered by `startsAt` then ID, and re-emits on change. Emits an empty list when none match.
     */
    @Transaction
    @Query(
        "SELECT events.* FROM events " +
            "INNER JOIN chapter_event_list ON chapter_event_list.eventId = events.id " +
            "WHERE chapter_event_list.chapterId = :chapterId " +
            "AND events.startsAt >= :fromInclusive AND events.startsAt < :toExclusive " +
            "ORDER BY events.startsAt ASC, events.id ASC",
    )
    abstract fun observeChapterEventsBetween(
        chapterId: String,
        fromInclusive: Instant,
        toExclusive: Instant,
    ): Flow<List<EventWithDetails>>

    /** Deletes the event with [id]. Its sponsor, attendee and chapter list links are removed with it. */
    @Query("DELETE FROM events WHERE id = :id")
    abstract suspend fun deleteEvent(id: String)

    /**
     * Deletes the events in [ids]. Their sponsor, attendee, chapter list and session rows are removed with them. IDs
     * that are not cached are ignored, and other events stay.
     */
    @Query("DELETE FROM events WHERE id IN (:ids)")
    abstract suspend fun deleteEventsByIds(ids: List<String>)

    /**
     * Returns the event IDs in [chapterId]'s event list, in `position` order. Returns an empty list when the chapter's
     * list is empty or was never synced.
     */
    @Query("SELECT eventId FROM chapter_event_list WHERE chapterId = :chapterId ORDER BY position ASC")
    abstract suspend fun chapterEventIds(chapterId: String): List<String>

    /**
     * Returns the IDs of every chapter that has a remote key, ordered by chapter ID. Each chapter appears once. A
     * chapter whose list was never synced is not included.
     */
    @Query("SELECT chapterId FROM event_remote_keys ORDER BY chapterId ASC")
    abstract suspend fun cachedChapterIds(): List<String>

    /**
     * Returns the distinct IDs from [ids] that any chapter's event list holds, in no particular order. IDs held by no
     * list are left out, and an empty [ids] returns an empty list.
     */
    @Query("SELECT DISTINCT eventId FROM chapter_event_list WHERE eventId IN (:ids)")
    abstract suspend fun listedEventIds(ids: List<String>): List<String>

    /**
     * Replaces [chapterId]'s event list in one transaction: its previous membership and remote key are removed, then
     * [eventIds] are placed at positions `0..n-1` and the key is stored with [nextCursor] and [syncedAt].
     */
    @Transaction
    open suspend fun replaceChapterList(
        chapterId: String,
        eventIds: List<String>,
        nextCursor: String?,
        syncedAt: Instant,
    ) {
        clearChapterList(chapterId)
        insertChapterEvents(
            eventIds.mapIndexed { index, eventId ->
                ChapterEventListEntity(chapterId = chapterId, eventId = eventId, position = index)
            },
        )
        upsertRemoteKey(EventRemoteKeyEntity(chapterId = chapterId, nextCursor = nextCursor, lastSyncedAt = syncedAt))
    }

    /**
     * Appends [eventIds] to the end of [chapterId]'s event list in one transaction, continuing after the current last
     * position, and stores [nextCursor] as the chapter's cursor. The key's `lastSyncedAt` is kept.
     */
    @Transaction
    open suspend fun appendToChapterList(
        chapterId: String,
        eventIds: List<String>,
        nextCursor: String?,
    ) {
        val start = (maxChapterPosition(chapterId) ?: -1) + 1
        insertChapterEvents(
            eventIds.mapIndexed { index, eventId ->
                ChapterEventListEntity(chapterId = chapterId, eventId = eventId, position = start + index)
            },
        )
        upsertRemoteKey(
            EventRemoteKeyEntity(
                chapterId = chapterId,
                nextCursor = nextCursor,
                lastSyncedAt = remoteKey(chapterId)?.lastSyncedAt,
            ),
        )
    }

    /** Returns the remote key of [chapterId], or `null` when the chapter's list has never been synced. */
    @Query("SELECT * FROM event_remote_keys WHERE chapterId = :chapterId")
    abstract suspend fun remoteKey(chapterId: String): EventRemoteKeyEntity?

    /**
     * Removes [chapterId]'s event list membership and its remote key in one transaction. The events themselves and
     * their sessions stay cached.
     */
    @Transaction
    open suspend fun clearChapterList(chapterId: String) {
        deleteChapterEvents(chapterId)
        deleteRemoteKey(chapterId)
    }

    /**
     * Writes [graph] without a transaction of its own: the venue (if any), the event, its sponsors and attendees, then
     * replaces the event's previous sponsor and attendee links. Used by [upsertEvent] and [upsertEvents].
     */
    protected suspend fun writeGraph(graph: EventGraph) {
        val eventId = graph.event.id
        graph.venue?.let { upsertVenueRow(it) }
        upsertEventRow(graph.event)
        upsertSponsors(graph.sponsors.map { it.first })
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

    /** Inserts or replaces the venue row. Used by [writeGraph]. */
    @Upsert
    protected abstract suspend fun upsertVenueRow(venue: VenueEntity)

    /** Inserts or replaces the event row. Used by [writeGraph]. */
    @Upsert
    protected abstract suspend fun upsertEventRow(event: EventEntity)

    /** Inserts or replaces sponsor rows. Used by [writeGraph] and by the job repository's featured-job writes. */
    @Upsert
    abstract suspend fun upsertSponsors(sponsors: List<SponsorEntity>)

    /** Returns the sponsor with [id], or null when it isn't cached. */
    @Query("SELECT * FROM sponsors WHERE id = :id")
    abstract suspend fun sponsorById(id: String): SponsorEntity?

    /** Inserts or replaces member preview rows. Used by [writeGraph]. */
    @Upsert
    protected abstract suspend fun upsertMemberRows(members: List<MemberSummaryEntity>)

    /** Removes the sponsor links of [eventId]. Used by [writeGraph]. */
    @Query("DELETE FROM event_sponsors WHERE eventId = :eventId")
    protected abstract suspend fun deleteSponsorLinks(eventId: String)

    /** Removes the attendee links of [eventId]. Used by [writeGraph]. */
    @Query("DELETE FROM event_attendees WHERE eventId = :eventId")
    protected abstract suspend fun deleteAttendeeLinks(eventId: String)

    /** Inserts sponsor links. Used by [writeGraph]. */
    @Insert
    protected abstract suspend fun insertSponsorLinks(links: List<EventSponsorCrossRef>)

    /** Inserts attendee links. Used by [writeGraph]. */
    @Insert
    protected abstract suspend fun insertAttendeeLinks(links: List<EventAttendeeCrossRef>)

    /** Inserts chapter list memberships. Used by [replaceChapterList] and [appendToChapterList]. */
    @Insert
    protected abstract suspend fun insertChapterEvents(events: List<ChapterEventListEntity>)

    /** Returns the highest position in [chapterId]'s list, or `null` when the list is empty. */
    @Query("SELECT MAX(position) FROM chapter_event_list WHERE chapterId = :chapterId")
    protected abstract suspend fun maxChapterPosition(chapterId: String): Int?

    /** Inserts or replaces the remote key. Used by [replaceChapterList] and [appendToChapterList]. */
    @Upsert
    protected abstract suspend fun upsertRemoteKey(key: EventRemoteKeyEntity)

    /** Removes the memberships of [chapterId]. Used by [clearChapterList] and [replaceChapterList]. */
    @Query("DELETE FROM chapter_event_list WHERE chapterId = :chapterId")
    protected abstract suspend fun deleteChapterEvents(chapterId: String)

    /** Removes the remote key of [chapterId]. Used by [clearChapterList] and [replaceChapterList]. */
    @Query("DELETE FROM event_remote_keys WHERE chapterId = :chapterId")
    protected abstract suspend fun deleteRemoteKey(chapterId: String)
}
