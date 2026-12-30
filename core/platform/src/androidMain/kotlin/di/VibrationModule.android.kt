package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.vibration.AndroidVibrationService
import ke.kotlinke.android254.core.platform.vibration.VibrationService
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal actual fun vibrationModule(): Module =
    module {
        singleOf(::AndroidVibrationService) { bind<VibrationService>() }
    }
