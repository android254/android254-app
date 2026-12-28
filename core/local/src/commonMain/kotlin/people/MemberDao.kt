package ke.kotlinke.android254.core.local.people

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import ke.kotlinke.android254.core.local.events.MemberSummaryEntity
import kotlinx.coroutines.flow.Flow

/** Reads and writes member profiles, the signed-in viewer, and cached member previews. */
@Dao
abstract class MemberDao {
    /** Emits a member with their links, followed chapters and topics, or null when the member isn't cached. Re-emits on change. */
    @Transaction
    @Query("SELECT * FROM members WHERE id = :id")
    abstract fun observeMember(id: String): Flow<MemberWithRelations?>

    /** Emits the signed-in member with their relations, or null when no viewer is set or their profile isn't cached. */
    @Transaction
    @Query(
        "SELECT members.* FROM members " +
            "INNER JOIN viewer ON viewer.memberId = members.id " +
            "WHERE viewer.slot = 0",
    )
    abstract fun observeViewer(): Flow<MemberWithRelations?>

    /**
     * Replaces [member]'s profile with the given fields, links, tags and IDs in one transaction.
     *
     * Existing links, tags and followed chapters and topics for [member] are removed first. [chapterIds] and [topicIds] keep
     * their list order as their positions.
     */
    @Transaction
    open suspend fun upsertMember(
        member: MemberEntity,
        links: List<MemberLinkEntity>,
        tags: List<MemberTagEntity>,
        chapterIds: List<String>,
        topicIds: List<String>,
    ) {
        insertMember(member)
        deleteLinks(member.id)
        insertLinks(links)
        deleteTags(member.id)
        insertTags(tags)
        deleteChapters(member.id)
        insertChapters(
            chapterIds.mapIndexed { index, chapterId ->
                MemberChapterCrossRef(member.id, chapterId, index)
            },
        )
        deleteTopics(member.id)
        insertTopics(
            topicIds.mapIndexed { index, topicId ->
                MemberTopicCrossRef(member.id, topicId, index)
            },
        )
    }

    /** Emits a member's cached talks, newest `startsAt` first. Re-emits on change. */
    @Query("SELECT * FROM member_talks WHERE memberId = :memberId ORDER BY startsAt DESC, sessionId")
    abstract fun observeTalks(memberId: String): Flow<List<MemberTalkEntity>>

    /** Replaces [memberId]'s cached talks with [talks] in one transaction. */
    @Transaction
    open suspend fun replaceTalks(
        memberId: String,
        talks: List<MemberTalkEntity>,
    ) {
        deleteTalks(memberId)
        insertTalks(talks)
    }

    /** Deletes a member's cached talks. Used by [replaceTalks]. */
    @Query("DELETE FROM member_talks WHERE memberId = :memberId")
    protected abstract suspend fun deleteTalks(memberId: String)

    /** Inserts or replaces talk rows. Used by [replaceTalks]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTalks(talks: List<MemberTalkEntity>)

    /** Makes [memberId] the signed-in member, replacing any earlier viewer. */
    @Query("INSERT OR REPLACE INTO viewer (slot, memberId) VALUES (0, :memberId)")
    abstract suspend fun setViewer(memberId: String)

    /** Clears the signed-in member, so [observeViewer] emits null. */
    @Query("DELETE FROM viewer")
    abstract suspend fun clearViewer()

    @Transaction
    open suspend fun deleteMember(id: String) {
        deleteLinks(id)
        deleteTags(id)
        deleteChapters(id)
        deleteTopics(id)
        deleteTalks(id)
        deleteSummary(id)
        deleteProfile(id)
    }

    @Query("DELETE FROM member_summaries WHERE id = :id")
    protected abstract suspend fun deleteSummary(id: String)

    @Query("DELETE FROM members WHERE id = :id")
    protected abstract suspend fun deleteProfile(id: String)

    /** Inserts or replaces cached member previews. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertSummaries(list: List<MemberSummaryEntity>)

    /** Returns the cached member preview with the given ID, or null when it isn't cached. */
    @Query("SELECT * FROM member_summaries WHERE id = :id")
    abstract suspend fun summary(id: String): MemberSummaryEntity?

    /** Inserts or replaces a member profile. Used by [upsertMember]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertMember(member: MemberEntity)

    /** Deletes a member's links. Used by [upsertMember]. */
    @Query("DELETE FROM member_links WHERE memberId = :memberId")
    protected abstract suspend fun deleteLinks(memberId: String)

    /** Inserts or replaces link rows. Used by [upsertMember]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertLinks(links: List<MemberLinkEntity>)

    /** Deletes a member's tags. Used by [upsertMember]. */
    @Query("DELETE FROM member_tags WHERE memberId = :memberId")
    protected abstract suspend fun deleteTags(memberId: String)

    /** Inserts or replaces tag rows. Used by [upsertMember]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTags(tags: List<MemberTagEntity>)

    /** Deletes a member's followed-chapter rows. Used by [upsertMember]. */
    @Query("DELETE FROM member_chapters WHERE memberId = :memberId")
    protected abstract suspend fun deleteChapters(memberId: String)

    /** Inserts or replaces followed-chapter rows. Used by [upsertMember]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertChapters(chapters: List<MemberChapterCrossRef>)

    /** Deletes a member's topic rows. Used by [upsertMember]. */
    @Query("DELETE FROM member_topics WHERE memberId = :memberId")
    protected abstract suspend fun deleteTopics(memberId: String)

    /** Inserts or replaces topic rows. Used by [upsertMember]. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertTopics(topics: List<MemberTopicCrossRef>)
}
