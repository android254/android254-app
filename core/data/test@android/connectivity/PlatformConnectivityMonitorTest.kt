package ke.kotlinke.android254.core.data.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.data.support.RobolectricTests
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowNetworkInfo
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Without a manifest Robolectric runs an old SDK that lacks registerDefaultNetworkCallback (API 24+), so pin a current one.
@Config(sdk = [36])
class PlatformConnectivityMonitorTest : RobolectricTests() {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val connectivityShadow =
        shadowOf(context.getSystemService(ConnectivityManager::class.java))

    @Test
    fun `with no active network the first emission is false`() =
        runTest {
            val first = PlatformConnectivityMonitor(context).isOnline.first()

            assertFalse(first)
        }

    @Test
    fun `with a connected network that has internet the first emission is true`() =
        runTest {
            // The shadow finds the active network by its NetworkInfo type, so the network's id is that type.
            val network = ShadowNetwork.newInstance(ConnectivityManager.TYPE_WIFI)
            val info =
                ShadowNetworkInfo.newInstance(
                    NetworkInfo.DetailedState.CONNECTED,
                    ConnectivityManager.TYPE_WIFI,
                    0,
                    true,
                    NetworkInfo.State.CONNECTED,
                )
            connectivityShadow.setDefaultNetworkActive(true)
            connectivityShadow.setActiveNetworkInfo(info)
            connectivityShadow.addNetwork(network, info)
            // addCapability is hidden from the public SDK, so the shadow adds the capability.
            val capabilities = NetworkCapabilities()
            Shadow
                .extract<ShadowNetworkCapabilities>(capabilities)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            connectivityShadow.setNetworkCapabilities(network, capabilities)

            val first = PlatformConnectivityMonitor(context).isOnline.first()

            assertTrue(first)
        }
}
