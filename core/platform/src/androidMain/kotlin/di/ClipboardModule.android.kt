package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.clipboard.AndroidClipboardService
import ke.kotlinke.android254.core.platform.clipboard.ClipboardService
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal actual fun clipboardModule(): Module =
    module {
        singleOf(::AndroidClipboardService) { bind<ClipboardService>() }
    }
