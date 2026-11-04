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
     * Writes [sessions] for [eventId] in one transaction. Sessions already cached keep their rows and are updated in
     * place; sessions of [eventId] missing from [sessions] are deleted. The speaker links of the sessions in [sessions]
     * are replaced, positioned by list index. An empty [sessions] deletes all of the event's sessions.
     */
    @Transaction
    open suspend fun upsertSessions(
        eventId: String,
        sessions: List<Pair<SessionEntity, List<SpeakerEntity>>>,
    ) {
        val ids = sessions.map { it.first.id }
        // An empty IN list would match nothing, so an empty payload needs the unconditional delete.
        if (ids.isEmpty()) {
            deleteSessionsOf(eventId)
        } else {
            deleteSessionsOfExcept(eventId, ids)
            deleteSpeakerLinksOf(ids)
        }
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
     * Writes one session with its [speakers] in one transaction. A cached session keeps its row and is updated in place,
     * and its speaker links are replaced, positioned by list index. The event's other sessions are left alone. The
     * session's event must already be cached.
     */
    @Transaction
    open suspend fun upsertSession(
        session: SessionEntity,
        speakers: List<SpeakerEntity>,
    ) {
        deleteSpeakerLinksOf(listOf(session.id))
        upsertSessionRows(listOf(session))
        upsertSpeakerRows(speakers.distinctBy { it.id })
        insertSpeakerLinks(
            speakers.mapIndexed { index, speaker ->
                SessionSpeakerCrossRef(sessionId = session.id, speakerId = speaker.id, position = index)
            },
        )
    }

    /** Deletes the session with [id]. Its speaker links are removed with it. Other sessions are left alone. */
    @Query("DELETE FROM sessions WHERE id = :id")
    abstract suspend fun deleteSession(id: String)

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

    /**
     * Deletes the sessions of [eventId] whose IDs aren't in [ids]. Their speaker links are removed with them. Used by
     * [upsertSessions]; [ids] must not be empty.
     */
    @Query("DELETE FROM sessions WHERE eventId = :eventId AND id NOT IN (:ids)")
    protected abstract suspend fun deleteSessionsOfExcept(
        eventId: String,
        ids: List<String>,
    )

    /** Deletes the speaker links of the sessions in [sessionIds]. Used by [upsertSessions]; [sessionIds] must not be empty. */
    @Query("DELETE FROM session_speakers WHERE sessionId IN (:sessionIds)")
    protected abstract suspend fun deleteSpeakerLinksOf(sessionIds: List<String>)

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
