package ke.kotlinke.android254.core.domain.common

import ke.kotlinke.android254.core.domain.result.DomainError

/**
 * Whether a change made on this device has reached the server yet. The user sees it as a small label on the item.
 */
sealed interface SyncStatus {
    /** The change has reached the server. The user sees it as sent. */
    data object Synced : SyncStatus

    /** The change is stored on this device and waits to be sent. The user sees it as waiting to send. */
    data object Pending : SyncStatus

    /**
     * The server rejected a change that was waiting to be sent. The user sees it as rejected, with the reason.
     *
     * @property error why the server rejected the change.
     */
    data class Failed(
        val error: DomainError,
    ) : SyncStatus
}
