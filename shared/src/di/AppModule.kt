package ke.kotlinke.android254.di

import ke.kotlinke.android254.analytics.NoOpAnalytics
import ke.kotlinke.android254.core.data.di.dataModule
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.sync.SyncManager
import ke.kotlinke.android254.core.local.di.localModule
import ke.kotlinke.android254.core.navigation.navKeys
import ke.kotlinke.android254.core.network.NetworkConfig
import ke.kotlinke.android254.core.network.di.networkModule
import ke.kotlinke.android254.core.platform.di.platformModule
import ke.kotlinke.android254.navigation.DeepLinkInbox
import ke.kotlinke.android254.navigation.appKeyRegistration
import ke.kotlinke.android254.navigation.placeholderNavigationModule
import ke.kotlinke.android254.sync.NoOpSyncManager
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule =
    module {
        includes(placeholderNavigationModule)
        includes(networkModule, localModule, dataModule, platformModule())
        includes(repositoryModule)
        // Lambda: the base URL is a constant, not a graph type, so no reference can supply it.
        single { NetworkConfig(baseUrl = BackendConfig.BASE_URL) }
        single(named("appName")) { "Android254" }
        single { DeepLinkInbox() }
        // Lambda: a constant, so no reference can supply it. Platform modules override it with the real flag.
        single { BuildFlags(isDebug = false) }
        // No-op until a platform module overrides it with the real implementation.
        single<Analytics> { NoOpAnalytics }
        // No-op until a platform module overrides it with the background sync.
        singleOf(::NoOpSyncManager) { bind<SyncManager>() }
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
