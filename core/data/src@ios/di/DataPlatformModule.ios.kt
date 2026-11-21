package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.auth.pkce.IosPkceCrypto
import ke.kotlinke.android254.core.data.auth.pkce.PkceCrypto
import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/**
 * iOS bindings for [dataModule]. [PlatformConnectivityMonitor] takes no arguments.
 *
 * Unverified: not built or run on iOS, since Xcode is uninstalled on this machine.
 */
actual val dataPlatformModule: Module =
    module {
        singleOf(::PlatformConnectivityMonitor) { bind<ConnectivityMonitor>() }
        singleOf(::IosPkceCrypto) { bind<PkceCrypto>() }
    }
