package ke.kotlinke.android254.core.local.talks

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the signed-in member's talk submissions, with their topics, panelists and pending writes.
 *
 * App writes go through [upsertLocal]. Server writes ([upsertFromServer], [replaceFirstPageFromServer] and
 * [appendPageFromServer]) skip any submission whose row is not [TalkSubmissionEntity.synced], so a change waiting to be
 * sent keeps its local values.
 */
@Dao
abstract class TalkSubmissionDao {
    /**
     * Pages the submissions with their topics and panelists, grouped by status: Drafts, Submitted, Accepted, then Declined.
     * With [decidedFirst], the groups are Accepted, Declined, Submitted, then Drafts. Each group is in `position` order, and
     * an unsynced row keeps its place in its group.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM talk_submissions ORDER BY
            CASE statusType
                WHEN 'Draft' THEN CASE WHEN :decidedFirst THEN 3 ELSE 0 END
                WHEN 'Submitted' THEN CASE WHEN :decidedFirst THEN 2 ELSE 1 END
                WHEN 'Accepted' THEN CASE WHEN :decidedFirst THEN 0 ELSE 2 END
                ELSE CASE WHEN :decidedFirst THEN 1 ELSE 3 END
            END ASC,
            position ASC
        """,
    )
    abstract fun pagingSource(decidedFirst: Boolean): PagingSource<Int, TalkSubmissionWithRelations>

    /** Emits the submission with [id] and its topics and panelists, or `null` while none is cached. Re-emits on change. */
    @Transaction
    @Query("SELECT * FROM talk_submissions WHERE id = :id")
    abstract fun observeSubmission(id: String): Flow<TalkSubmissionWithRelations?>

    /** Returns the submission with [id] and its topics and panelists, or `null` while none is cached. */
    @Transaction
    @Query("SELECT * FROM talk_submissions WHERE id = :id")
    abstract suspend fun submission(id: String): TalkSubmissionWithRelations?

    /** Returns every unsynced submission with its topics and panelists, ordered by `position`. */
    @Transaction
    @Query("SELECT * FROM talk_submissions WHERE synced = 0 ORDER BY position ASC")
    abstract suspend fun unsynced(): List<TalkSubmissionWithRelations>

    /**
     * Writes an app change to [entity] in one transaction, replacing its topic links with [topicIds] (stored at positions
     * `0..n-1`) and its panelists with [panelists]. Local writes are not skipped, even when the row is unsynced.
     */
    @Transaction
    open suspend fun upsertLocal(
        entity: TalkSubmissionEntity,
        topicIds: List<String>,
        panelists: List<PanelistEntity>,
    ) {
        writeGraph(TalkSubmissionGraph(entity, topicIds, panelists))
    }

    /**
     * Writes [rows] from the server in one transaction. A submission whose stored row is unsynced is left unchanged.
     * Other rows are replaced with the server's values, including their topics and panelists.
     */
    @Transaction
    open suspend fun upsertFromServer(rows: List<TalkSubmissionGraph>) {
        writeServerRows(rows)
    }

    /**
     * Replaces the first page of the list with [rows] in one transaction. Only synced rows are deleted first, so an
     * unsynced row and its local values stay. A row in [rows] whose stored row is unsynced is skipped.
     */
    @Transaction
    open suspend fun replaceFirstPageFromServer(rows: List<TalkSubmissionGraph>) {
        deleteSynced()
        writeServerRows(rows)
    }

    /**
     * Appends [rows] from the server to the list in one transaction. Existing rows are kept. A row in [rows] whose stored
     * row is unsynced is skipped.
     */
    @Transaction
    open suspend fun appendPageFromServer(rows: List<TalkSubmissionGraph>) {
        writeServerRows(rows)
    }

    /** Deletes the submission with [id], with its topic links and panelists. Other submissions stay. */
    @Query("DELETE FROM talk_submissions WHERE id = :id")
    abstract suspend fun delete(id: String)

    /**
     * Returns every submission with its topics and panelists, in `position` order, so the first row is the newest. Used to
     * find the viewer's newest draft and newest submitted talk without paging.
     */
    @Transaction
    @Query("SELECT * FROM talk_submissions ORDER BY position ASC")
    abstract suspend fun allByPosition(): List<TalkSubmissionWithRelations>

    /** Returns the lowest `position` in the list, or `null` when the list is empty. */
    @Query("SELECT MIN(position) FROM talk_submissions")
    abstract suspend fun minPosition(): Int?

    /** Returns the highest `position` in the list, or `null` when the list is empty. Used to place appended pages after it. */
    @Query("SELECT MAX(position) FROM talk_submissions")
    abstract suspend fun maxPosition(): Int?

    /**
     * Deletes every submission, synced or not, with its topic links and panelists. Used on sign-out, so a queued change
     * isn't sent for a different member.
     */
    @Query("DELETE FROM talk_submissions")
    abstract suspend fun clearMine()

    /** Writes [graphs] in the caller's transaction, skipping the rows that are unsynced. */
    protected suspend fun writeServerRows(graphs: List<TalkSubmissionGraph>) {
        if (graphs.isEmpty()) {
            return
        }
        val unsyncedIds = unsyncedIdsOf(graphs.map { it.submission.id }).toSet()
        graphs
            .filter { it.submission.id !in unsyncedIds }
            .forEach { writeGraph(it) }
    }

    /**
     * Writes one submission without a transaction of its own: its row, then its topic links and panelists replaced with
     * the ones in [graph]. Used by the writers above.
     */
    protected suspend fun writeGraph(graph: TalkSubmissionGraph) {
        val id = graph.submission.id
        upsertRow(graph.submission)
        deleteTopicLinksOf(id)
        deletePanelistsOf(id)
        insertTopicRefs(
            graph.topicIds.mapIndexed { index, topicId ->
                TalkTopicCrossRef(submissionId = id, topicId = topicId, position = index)
            },
        )
        insertPanelists(graph.panelists)
    }

    /** Returns the IDs from [ids] whose stored row is unsynced. Used by the server writers. */
    @Query("SELECT id FROM talk_submissions WHERE synced = 0 AND id IN (:ids)")
    protected abstract suspend fun unsyncedIdsOf(ids: List<String>): List<String>

    /** Deletes the synced rows. Their topic links and panelists are removed with them. Used by [replaceFirstPageFromServer]. */
    @Query("DELETE FROM talk_submissions WHERE synced = 1")
    protected abstract suspend fun deleteSynced()

    /** Inserts or updates a submission row. Used by [writeGraph]. */
    @Upsert
    protected abstract suspend fun upsertRow(submission: TalkSubmissionEntity)

    /** Deletes the topic links of [submissionId]. Used by [writeGraph]. */
    @Query("DELETE FROM talk_topics WHERE submissionId = :submissionId")
    protected abstract suspend fun deleteTopicLinksOf(submissionId: String)

    /** Deletes the panelist rows of [submissionId]. Used by [writeGraph]. */
    @Query("DELETE FROM talk_panelists WHERE submissionId = :submissionId")
    protected abstract suspend fun deletePanelistsOf(submissionId: String)

    /** Inserts topic links. Used by [writeGraph]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTopicRefs(refs: List<TalkTopicCrossRef>)

    /** Inserts panelist rows. Used by [writeGraph]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertPanelists(panelists: List<PanelistEntity>)
}
