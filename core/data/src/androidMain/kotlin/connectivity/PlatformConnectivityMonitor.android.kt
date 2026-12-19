package ke.kotlinke.android254.core.data.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Reports online when the default network has internet capability. Starts with the state of the active network, so a
 * device with no network emits `false` even though no callback fires. Later changes come from a default network
 * callback, and when the default network is lost the state is re-read with that network excluded, because Android can
 * still report it as active at that moment.
 *
 * @param context the application context, used to reach `ConnectivityManager`.
 */
actual class PlatformConnectivityMonitor(
    context: Context,
) : ConnectivityMonitor {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    override val isOnline: Flow<Boolean> =
        callbackFlow {
            trySend(isInternetReachable())

            val callback =
                object : ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities,
                    ) {
                        trySend(networkCapabilities.hasInternet())
                    }

                    override fun onLost(network: Network) {
                        trySend(isInternetReachable(excluding = network))
                    }
                }

            connectivityManager.registerDefaultNetworkCallback(callback)
            awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged()

    private fun isInternetReachable(excluding: Network? = null): Boolean {
        val network = connectivityManager.activeNetwork?.takeIf { it != excluding } ?: return false
        return connectivityManager.getNetworkCapabilities(network)?.hasInternet() == true
    }

    private fun NetworkCapabilities.hasInternet(): Boolean = hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
