package ke.kotlinke.android254.core.local.community

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the signed-in member's connections and their connection code.
 *
 * Every write sets `position` itself, so callers pass rows whose `position` is ignored.
 */
@Dao
abstract class ConnectionDao {
    /** Pages the connections with their member summaries, ordered by `position` ascending. */
    @Query(
        "SELECT connections.*, member_summaries.* FROM connections " +
            "INNER JOIN member_summaries ON member_summaries.id = connections.memberId " +
            "ORDER BY connections.position ASC",
    )
    abstract fun pagingSource(): PagingSource<Int, ConnectionWithMember>

    /**
     * Deletes every connection, then inserts [rows] in list order, so `position` is their index. Member summaries are
     * kept. Runs in one transaction.
     */
    @Transaction
    open suspend fun replaceFirstPage(rows: List<ConnectionEntity>) {
        deleteAll()
        insertAll(rows.mapIndexed { index, row -> row.copy(position = index) })
    }

    /**
     * Inserts [rows] after the last connection, so their positions continue after the current maximum, in list order.
     * Runs in one transaction.
     */
    @Transaction
    open suspend fun appendPage(rows: List<ConnectionEntity>) {
        val base = (maxPosition() ?: -1) + 1
        insertAll(rows.mapIndexed { index, row -> row.copy(position = base + index) })
    }

    /** Emits the connection with [memberId], or null when they aren't connected. Re-emits on change. */
    @Query("SELECT * FROM connections WHERE memberId = :memberId")
    abstract fun observeConnection(memberId: String): Flow<ConnectionEntity?>

    /**
     * Puts [row] at the top of the list, with a position one below the current minimum. Runs in one transaction.
     * [row]'s own `position` is ignored.
     */
    @Transaction
    open suspend fun insertAtTop(row: ConnectionEntity) {
        val top = (minPosition() ?: 0) - 1
        insertAll(listOf(row.copy(position = top)))
    }

    /** Deletes the connection with [memberId]. Other connections stay. */
    @Query("DELETE FROM connections WHERE memberId = :memberId")
    abstract suspend fun delete(memberId: String)

    /** Emits the connection code, or null when none is set. Re-emits on change. */
    @Query("SELECT * FROM connection_code WHERE slot = 0")
    abstract fun observeCode(): Flow<ConnectionCodeEntity?>

    /** Sets the connection code to [qrPayload], replacing any earlier one. */
    @Query("INSERT OR REPLACE INTO connection_code (slot, qrPayload) VALUES (0, :qrPayload)")
    abstract suspend fun setCode(qrPayload: String)

    /** Deletes every connection and the connection code, keeping member summaries. Used on sign-out. */
    @Transaction
    open suspend fun clearMine() {
        deleteAll()
        deleteCode()
    }

    /** Returns the lowest connection position, or null when there are no connections. */
    @Query("SELECT MIN(position) FROM connections")
    protected abstract suspend fun minPosition(): Int?

    /** Returns the highest connection position, or null when there are no connections. */
    @Query("SELECT MAX(position) FROM connections")
    protected abstract suspend fun maxPosition(): Int?

    /** Inserts or replaces connection rows. Used by the writes above. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertAll(rows: List<ConnectionEntity>)

    /** Deletes every connection. Used by the writes above. */
    @Query("DELETE FROM connections")
    protected abstract suspend fun deleteAll()

    /** Deletes the connection code. Used by [clearMine]. */
    @Query("DELETE FROM connection_code")
    protected abstract suspend fun deleteCode()
}
