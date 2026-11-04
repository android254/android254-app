package ke.kotlinke.android254.core.data.connectivity

import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor

/**
 * The [ConnectivityMonitor] for the current platform. Android reads `ConnectivityManager`; iOS watches `NWPathMonitor`.
 */
expect class PlatformConnectivityMonitor : ConnectivityMonitor
