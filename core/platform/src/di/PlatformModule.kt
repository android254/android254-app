package ke.kotlinke.android254.core.platform.di

import org.koin.dsl.module

/**
 * Koin bindings for `core/platform`. Empty for now. Later tasks bind the app-wide Coil `ImageLoader` factory, the QR
 * scanner, the camera permission hook and the push token source here, using constructor references (`singleOf`, `factoryOf`).
 */
val platformModule =
    module {
    }
