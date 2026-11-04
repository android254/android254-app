package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.attendance.NetworkCheckInRepository
import ke.kotlinke.android254.core.data.attendance.OfflineFirstRsvpRepository
import ke.kotlinke.android254.core.data.auth.SecureTokenStore
import ke.kotlinke.android254.core.data.events.OfflineFirstEventRepository
import ke.kotlinke.android254.core.data.sync.ResendRunner
import ke.kotlinke.android254.core.network.auth.TokenStore
import ke.kotlinke.android254.core.network.di.networkModule
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * Koin bindings for the data layer: [SecureTokenStore] as the [TokenStore], the three real repositories by their concrete
 * classes, and the platform [ConnectivityMonitor][ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor]
 * from [dataPlatformModule].
 *
 * The repositories are bound by class, not by their domain interface, so `shared` can switch one line at a time from its
 * fake to the real implementation. This module needs `networkModule` and `localModule` in the graph, and the app binds a
 * `NetworkConfig` and, on Android, a `Context`.
 */
val dataModule: Module =
    module {
        includes(dataPlatformModule, networkModule)

        singleOf(::SecureTokenStore) { bind<TokenStore>() }
        singleOf(::OfflineFirstEventRepository)
        singleOf(::OfflineFirstRsvpRepository)
        singleOf(::NetworkCheckInRepository)

        // A constructor reference can't collect multibound types, so getAll() gathers every bound Resendable here.
        single { ResendRunner(getAll()) }
    }

/**
 * The platform bindings that [dataModule] includes: the [ConnectivityMonitor][ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor]
 * for the current platform. Android reads `ConnectivityManager` and needs a `Context`; iOS watches `NWPathMonitor`.
 */
expect val dataPlatformModule: Module
