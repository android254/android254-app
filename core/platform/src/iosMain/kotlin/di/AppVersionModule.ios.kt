package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.appversion.AppVersionReader
import ke.kotlinke.android254.core.platform.appversion.IosAppVersionReader
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal actual fun appVersionModule(): Module =
    module {
        singleOf(::IosAppVersionReader) { bind<AppVersionReader>() }
    }
