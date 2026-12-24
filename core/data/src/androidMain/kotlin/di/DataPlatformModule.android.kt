package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.data.cryptography.AndroidSecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.AndroidSha256Hasher
import ke.kotlinke.android254.core.data.cryptography.SecureRandomGenerator
import ke.kotlinke.android254.core.data.cryptography.Sha256Hasher
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Android bindings for [dataModule]. [PlatformConnectivityMonitor] takes the `Context` the app binds. */
actual val dataPlatformModule: Module =
    module {
        singleOf(::PlatformConnectivityMonitor) { bind<ConnectivityMonitor>() }
        singleOf(::AndroidSecureRandomGenerator) { bind<SecureRandomGenerator>() }
        singleOf(::AndroidSha256Hasher) { bind<Sha256Hasher>() }
    }
