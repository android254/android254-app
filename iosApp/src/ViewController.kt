package ke.kotlinke.android254

import androidx.compose.ui.window.ComposeUIViewController
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import ke.kotlinke.android254.di.initKoin
import ke.kotlinke.android254.navigation.handleDeepLink as routeDeepLink
import platform.UIKit.UIViewController

fun viewController(): UIViewController {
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
