package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.ui.effects.Events
import org.koin.mp.KoinPlatformTools

/**
 * Receives raw `android254://` URIs from the platform entry points. [AppNavigation] collects [events] and parses each
 * URI into a navigation request. A URI sent before the navigation UI is composed waits in [events] until it is.
 */
class DeepLinkInbox {
    val events = Events<String>()

    fun send(uri: String) = events.send(uri)
}

/** Passes a raw deep link URI from the platform to the [DeepLinkInbox] in Koin. Call after `initKoin()`. */
fun handleDeepLink(uri: String) {
    KoinPlatformTools
        .defaultContext()
        .get()
        .get<DeepLinkInbox>()
        .send(uri)
}
