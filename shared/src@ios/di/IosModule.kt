package ke.kotlinke.android254.di

import ke.kotlinke.android254.config.BundleSupabaseConfigSource
import ke.kotlinke.android254.config.SupabaseConfigSource
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val iosModule: Module =
    module {
        singleOf(::BundleSupabaseConfigSource) { bind<SupabaseConfigSource>() }
    }

/** Starts Koin with the iOS bindings. iosApp calls only this, so it doesn't need to see Koin. */
fun initKoinForIos() {
    initKoin(listOf(iosModule))
}
