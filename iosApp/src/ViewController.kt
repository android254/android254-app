package ke.kotlinke.android254

import androidx.compose.ui.window.ComposeUIViewController
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import ke.kotlinke.android254.di.initKoin
import ke.kotlinke.android254.monitoring.initSentry
import ke.kotlinke.android254.monitoring.sentryRelease
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController
import kotlin.native.Platform
import ke.kotlinke.android254.navigation.handleDeepLink as routeDeepLink

fun viewController(): UIViewController {
    val bundle = NSBundle.mainBundle
    val versionName = (bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String).orEmpty()
    val versionCode = (bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String).orEmpty()
    initSentry(
        isDebug = Platform.isDebugBinary,
        release = sentryRelease(versionName = versionName, versionCode = versionCode),
    )
    initKoin()
    return ComposeUIViewController {
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context).components { add(KtorNetworkFetcherFactory()) }.build()
        }
        App()
    }
}

/** Forwards an `android254://` URL from SwiftUI. Starts Koin first, so it is safe before [viewController] runs. */
fun handleDeepLink(url: String) {
    initKoin()
    routeDeepLink(url)
}
