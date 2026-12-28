package ke.kotlinke.android254.core.testing.connectivity

import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * An in-memory [ConnectivityMonitor] that the test drives with [set]. Collectors get the current state first, then each
 * change; setting the same value twice emits once.
 *
 * @param initial whether the device starts online. Defaults to `true`.
 */
class FakeConnectivityMonitor(
    initial: Boolean = true,
) : ConnectivityMonitor {
    private val state = MutableStateFlow(initial)

    override val isOnline: Flow<Boolean> = state.asStateFlow()

    /**
     * Changes whether the device is online.
     *
     * @param online the new state.
     */
    fun set(online: Boolean) {
        state.value = online
    }
}
