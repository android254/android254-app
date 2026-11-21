package ke.kotlinke.android254.core.data.di

import ke.kotlinke.android254.core.data.auth.pkce.AndroidPkceCrypto
import ke.kotlinke.android254.core.data.auth.pkce.PkceCrypto
import ke.kotlinke.android254.core.data.connectivity.PlatformConnectivityMonitor
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Android bindings for [dataModule]. [PlatformConnectivityMonitor] takes the `Context` the app binds. */
actual val dataPlatformModule: Module =
    module {
        singleOf(::PlatformConnectivityMonitor) { bind<ConnectivityMonitor>() }
        singleOf(::AndroidPkceCrypto) { bind<PkceCrypto>() }
    }
