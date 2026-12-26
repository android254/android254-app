package ke.kotlinke.android254.di

import ke.kotlinke.android254.config.BundleSupabaseConfigSource
import ke.kotlinke.android254.config.BundleWebsiteConfigSource
import ke.kotlinke.android254.config.SupabaseConfigSource
import ke.kotlinke.android254.config.WebsiteConfigSource
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val iosModule: Module =
    module {
        singleOf(::BundleSupabaseConfigSource) { bind<SupabaseConfigSource>() }
        singleOf(::BundleWebsiteConfigSource) { bind<WebsiteConfigSource>() }
    }

fun initKoinForIos() {
    initKoin(listOf(iosModule))
}
