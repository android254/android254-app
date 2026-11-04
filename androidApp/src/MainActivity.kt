package ke.kotlinke.android254

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.pm.PackageInfoCompat
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import ke.kotlinke.android254.analytics.initKoinWithPostHog
import ke.kotlinke.android254.analytics.initPostHog
import ke.kotlinke.android254.di.initKoinWithContext
import ke.kotlinke.android254.monitoring.initSentry
import ke.kotlinke.android254.monitoring.sentryRelease
import ke.kotlinke.android254.navigation.handleDeepLink

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val packageInfo: PackageInfo = packageManager.getPackageInfo(packageName, 0)
        initSentry(
            isDebug = isDebug,
            release =
                sentryRelease(
                    versionName = packageInfo.versionName.orEmpty(),
                    versionCode = PackageInfoCompat.getLongVersionCode(packageInfo).toString(),
                ),
        )
        val posthogStarted = initPostHog(applicationContext, isDebug)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (posthogStarted) {
            initKoinWithPostHog(applicationContext)
        } else {
            initKoinWithContext(applicationContext)
        }
        if (savedInstanceState == null) {
            intent.data?.toString()?.let(::handleDeepLink)
        }
        setContent {
            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context).components { add(KtorNetworkFetcherFactory()) }.build()
            }
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let(::handleDeepLink)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    AppPreview()
}
