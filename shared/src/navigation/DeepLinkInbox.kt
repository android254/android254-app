package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.ui.effects.Effects
import org.koin.mp.KoinPlatformTools

/**
 * Receives raw `android254://` URIs from the platform entry points. [AppNavigation] collects [effects] and parses each
 * URI into a navigation request. A URI sent before the navigation UI is composed waits in [effects] until it is.
 */
class DeepLinkInbox {
    val effects = Effects<String>()

    fun send(uri: String) = effects.send(uri)
}

/** Passes a raw deep link URI from the platform to the [DeepLinkInbox] in Koin. Call after `initKoin()`. */
fun handleDeepLink(uri: String) {
    KoinPlatformTools
        .defaultContext()
        .get()
        .get<DeepLinkInbox>()
        .send(uri)
}
