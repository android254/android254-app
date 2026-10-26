package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.appKeyRegistration
import ke.kotlinke.android254.navigation.placeholderNavigationModule
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule =
    module {
        includes(placeholderNavigationModule)
        single(named("appName")) { "Android254" }
        single { DeepLinkInbox() }
        navKeys("app", appKeyRegistration)
    }

/** Starts Koin with [appModule]. Safe to call again: it only starts Koin when it isn't running yet. */
fun initKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin { modules(appModule) }
    }
}
