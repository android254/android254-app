package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.ui.effects.EffectFlow
import ke.kotlinke.android254.core.ui.effects.Effects
import org.koin.mp.KoinPlatformTools

/**
 * Receives raw `android254://` URIs from the platform entry points. [AppNavigation] collects [effects] and parses each
 * URI into a navigation request. A URI sent before the navigation UI is composed waits in [effects] until it is.
 */
class DeepLinkInbox {
    private val mutableEffects = Effects<String>()

    /** The URIs sent so far that no collector has taken yet. Read-only: only [send] adds to it. */
    val effects: EffectFlow<String> = mutableEffects

    fun send(uri: String) = mutableEffects.send(uri)
}

/** Passes a raw deep link URI from the platform to the [DeepLinkInbox] in Koin. Call after `initKoin()`. */
fun handleDeepLink(uri: String) {
    KoinPlatformTools
        .defaultContext()
        .get()
        .get<DeepLinkInbox>()
        .send(uri)
}
