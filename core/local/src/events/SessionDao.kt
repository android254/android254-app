package ke.kotlinke.android254.core.local.events

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Reads and writes sessions with their speakers and poll sponsors. */
@Dao
abstract class SessionDao {
    /**
     * Replaces the sessions of [eventId] in one transaction. Its previous sessions and their speaker links are removed,
     * then [sessions] are written with their speakers, positioned by list index.
     */
    @Transaction
    open suspend fun upsertSessions(
        eventId: String,
        sessions: List<Pair<SessionEntity, List<SpeakerEntity>>>,
    ) {
        deleteSessionsOf(eventId)
        upsertSessionRows(sessions.map { it.first })
        upsertSpeakerRows(sessions.flatMap { it.second }.distinctBy { it.id })
        insertSpeakerLinks(
            sessions.flatMap { (session, speakers) ->
                speakers.mapIndexed { index, speaker ->
                    SessionSpeakerCrossRef(sessionId = session.id, speakerId = speaker.id, position = index)
                }
            },
        )
    }

    /**
     * Emits the sessions of [eventId] with their speakers, ordered by start time then ID so sessions that start
     * together keep a stable order.
     */
    @Transaction
    @Query("SELECT * FROM sessions WHERE eventId = :eventId ORDER BY startsAt ASC, id ASC")
    abstract fun observeSessions(eventId: String): Flow<List<SessionWithSpeakers>>

    /** Emits the session with [id] and its speakers, or `null` while no such session is cached. */
    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    abstract fun observeSession(id: String): Flow<SessionWithSpeakers?>

    /** Deletes the sessions of [eventId]. Their speaker links are removed with them. Used by [upsertSessions]. */
    @Query("DELETE FROM sessions WHERE eventId = :eventId")
    protected abstract suspend fun deleteSessionsOf(eventId: String)

    /** Inserts or replaces session rows. Used by [upsertSessions]. */
    @Upsert
    protected abstract suspend fun upsertSessionRows(sessions: List<SessionEntity>)

    /** Inserts or replaces speaker rows. Used by [upsertSessions]. */
    @Upsert
    protected abstract suspend fun upsertSpeakerRows(speakers: List<SpeakerEntity>)

    /** Inserts speaker links. Used by [upsertSessions]. */
    @Insert
    protected abstract suspend fun insertSpeakerLinks(links: List<SessionSpeakerCrossRef>)
}
