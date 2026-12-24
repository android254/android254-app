package ke.kotlinke.android254.debug

import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * A [ConnectivityMonitor] that reports the [delegate]'s state, except that it reports offline while [conditions] is
 * offline. The debug menu's Offline switch then takes the app offline as well as the fake repositories.
 *
 * With default conditions it reports exactly what [delegate] reports.
 *
 * @param delegate the real monitor, used whenever the conditions are online.
 * @param conditions the switchboard whose `offline` flag overrides the delegate.
 */
class DebugConnectivityMonitor(
    private val delegate: ConnectivityMonitor,
    private val conditions: FakeConditions,
) : ConnectivityMonitor {
    override val isOnline: Flow<Boolean> =
        combine(delegate.isOnline, conditions.state) { online, current -> online && !current.offline }
            .distinctUntilChanged()
}
