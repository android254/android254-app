package ke.kotlinke.android254.core.domain.connectivity

import kotlinx.coroutines.flow.Flow

/** Reports whether the device can reach the internet. */
interface ConnectivityMonitor {
    /**
     * Whether the device is online.
     *
     * Emits: the current state on collect, then each change. Repeated states are not emitted, so two `true` values in a
     * row emit once. Collecting keeps the monitor running; cancelling the collection stops it.
     */
    val isOnline: Flow<Boolean>
}
