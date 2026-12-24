package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.data.cryptography.IosSecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.IosSha256Hasher
import ke.kotlinke.android254.core.data.cryptography.SecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.Sha256Hasher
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
        singleOf(::IosSecureRandomGenerator) { bind<SecureRandomGenerator>() }
        singleOf(::IosSha256Hasher) { bind<Sha256Hasher>() }
    }
