package ke.kotlinke.android254.di

import ke.kotlinke.android254.analytics.NoOpAnalytics
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.appKeyRegistration
import ke.kotlinke.android254.navigation.placeholderNavigationModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule =
    module {
        includes(placeholderNavigationModule)
        includes(repositoryModule)
        single(named("appName")) { "Android254" }
        single { DeepLinkInbox() }
        // No-op until a platform module overrides it with the real implementation.
        single<Analytics> { NoOpAnalytics }
        navKeys("app", appKeyRegistration)
    }

/**
 * Starts Koin with [appModule], then [platformModules]. A platform module can override a binding
 * from [appModule], such as `Analytics`, because it is loaded later. Safe to call again: it only
 * starts Koin when it isn't running yet.
 */
fun initKoin(platformModules: List<Module> = emptyList()) {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin { modules(listOf(appModule) + platformModules) }
    }
}
