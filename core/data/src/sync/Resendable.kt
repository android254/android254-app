package ke.kotlinke.android254.core.data.sync

/**
 * A feature whose unsynced writes can be sent again. A feature joins the outbox by binding one `Resendable` in Koin.
 *
 * [resendUnsynced] loads the feature's unsynced rows and sends each one through `resendWrite`, with the row's stored
 * `Idempotency-Key`, so a re-send is the same write to the server. A row that gets `Synced` is marked synced. A
 * `Pending` row stays unsynced for the next run. A permanent failure stops retrying and reaches the feature's
 * `onNeedsAttention`.
 */
interface Resendable {
    /** Re-sends every unsynced row of this feature. Throws only for a cancelled coroutine. */
    suspend fun resendUnsynced()
}
