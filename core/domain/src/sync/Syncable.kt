package ke.kotlinke.android254.core.domain.sync

/**
 * A model that can bring its local copy up to date with the server.
 *
 * [syncWith] returns true when the sync succeeded. A failed sync returns false and must not throw.
 */
interface Syncable {
    suspend fun syncWith(synchronizer: Synchronizer): Boolean
}
