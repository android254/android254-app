package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.share.AndroidShareService
import ke.kotlinke.android254.core.platform.share.ShareService
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal actual fun shareModule(): Module =
    module {
        singleOf(::AndroidShareService) { bind<ShareService>() }
    }
